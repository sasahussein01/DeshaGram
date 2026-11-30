/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.FileLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.SendMessagesHelper
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.RequestDelegate
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object DeshaGramAgentTools {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val messageCache = HashMap<Long, MessageObject>()

    fun execute(account: Int, tool: String, args: JSONObject): String {
        return try {
            when (tool) {
                "send_message" -> sendMessage(account, args)
                "read_chat" -> readChat(account, args)
                "search_messages" -> searchMessages(account, args)
                "forward_message" -> forwardMessage(account, args)
                "fetch_file" -> fetchFile(account, args)
                "read_file" -> readFile(account, args)
                "send_photo" -> sendPhoto(account, args)
                "publish_post" -> publishPost(account, args)
                "who_read" -> whoRead(account, args)
                "list_chats" -> listChats(account, args)
                "search_web" -> searchWeb(args)
                "search_public" -> searchPublic(account, args)
                "chat_info" -> chatInfo(account, args)
                "fetch_url" -> fetchUrl(args)
                "join_chat" -> joinChat(account, args)
                "mark_read" -> markRead(account, args)
                "pin_message" -> pinMessage(account, args)
                else -> "أداة غير معروفة: $tool"
            }
        } catch (e: Exception) {
            FileLog.e(e)
            "فشل تنفيذ الأداة $tool: ${e.message}"
        }
    }

    fun resolveDialogId(account: Int, raw: String?): Long? {
        var input = raw?.trim().orEmpty()
        if (input.isEmpty()) return null
        val controller = MessagesController.getInstance(account)

        if (input.contains("t.me/")) {
            val path = input.substringAfter("t.me/").trim('/').substringBefore('/')
            if (path == "c" && input.contains("/c/")) {
                val internal = input.substringAfter("/c/", "").substringBefore('/').toLongOrNull()
                if (internal != null) {
                    val dialogId = -internal
                    if (controller.getInputPeer(dialogId) != null) return dialogId
                }
            } else if (path.isNotEmpty()) {
                input = path
            }
        }

        val selfId = UserConfig.getInstance(account).clientUserId
        if (selfId != 0L && input.lowercase() in arrayOf("me", "self", "saved", "أنا", "نفسي", "المحفوظة", "المحفوظات")) {
            return selfId
        }

        if (input.matches(Regex("-?\\d+"))) {
            val id = input.toLongOrNull() ?: return null
            return if (controller.getInputPeer(id) != null) id else null
        }

        val username = input.removePrefix("@")
        if (username.isNotEmpty() && !username.contains(" ")) {
            controller.getUser(username)?.let { return it.id.toLong() }
            val request = TLRPC.TL_contacts_resolveUsername()
            request.username = username
            val response = requestSync(account, request)
            if (response is TLRPC.TL_contacts_resolvedPeer) {
                val peerId = DialogObject.getPeerDialogId(response.peer)
                if (peerId != 0L) return peerId
            }
        }

        val lower = input.lowercase()
        val dialogs = controller.allDialogs
        if (dialogs != null) {
            for (dialog in dialogs) {
                if (dialog is TLRPC.TL_dialogFolder) continue
                var dialogId = dialog.id
                if (dialogId == 0L) dialogId = DialogObject.getPeerDialogId(dialog.peer)
                if (dialogId == 0L) continue
                val title = DialogObject.getName(account, dialogId) ?: continue
                if (title.lowercase().contains(lower)) {
                    return dialogId
                }
            }
        }
        return null
    }

    private fun sendMessage(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "to", "peer", "target")
        val text = arg(args, "text", "message", "content")
        if (text.isEmpty()) return "النص فارغ."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد المحادثة: $target"
        val params = SendMessagesHelper.SendMessageParams()
        params.peer = dialogId
        params.message = text
        params.notify = true
        val replyTo = args.optInt("reply_to", 0)
        if (replyTo != 0) {
            params.replyToMsg = messageCache[dialogIdKey(dialogId, replyTo)]
        }
        AndroidUtilities.runOnUIThread {
            SendMessagesHelper.getInstance(account).sendMessage(params)
        }
        val title = DialogObject.getName(account, dialogId) ?: dialogId.toString()
        return "تم إرسال الرسالة إلى $title."
    }

    private fun publishPost(account: Int, args: JSONObject): String {
        val target = arg(args, "channel", "chat", "to", "peer")
        val text = arg(args, "text", "post", "content", "message")
        if (text.isEmpty()) return "لا يوجد نص للنشر."
        if (text.length > 4096) return "النص أطول من حد تيليجرام (4096 حرفًا) — اختصره."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد الوجهة: $target"
        val chat = MessagesController.getInstance(account).getChat(-dialogId)
        if (chat == null || !ChatObject.isChannel(chat)) return "الوجهة ليست قناة/مجموعة خارقة."
        val params = SendMessagesHelper.SendMessageParams()
        params.peer = dialogId
        params.message = text
        params.notify = true
        AndroidUtilities.runOnUIThread {
            SendMessagesHelper.getInstance(account).sendMessage(params)
        }
        val title = DialogObject.getName(account, dialogId) ?: dialogId.toString()
        return "تم نشر المنشور في «$title» (${text.length} حرفًا)."
    }

    private fun whoRead(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "peer", "channel", "target")
        var messageId = arg(args, 0, "message_id", "msg", "id")
        val dialogId = resolveDialogId(account, target)

        if (dialogId != null) {
            if (messageId <= 0) messageId = lastOutgoingId(account, dialogId) ?: 0
            if (messageId <= 0) return "لم أجد رسالة صادرة في هذه المحادثة. حدد رقم الرسالة (message_id)."
            val readers = fetchReaders(account, dialogId, messageId)
                ?: return "لا تتوفر بيانات قراءة لهذه الرسالة (قد تكون قديمة أو المحادثة غير مدعومة)."
            if (readers.isEmpty()) return emptyReadersExplanation(account, dialogId)
            return formatReaders(account, messageId, readers)
        }

        // No chat given: search the newest outgoing messages across recent chats for one with readers.
        val controller = MessagesController.getInstance(account)
        val dialogs = controller.allDialogs?.filterIsInstance<TLRPC.TL_dialog>()?.take(6).orEmpty()
        if (messageId > 0 && dialogs.isEmpty()) return "حدد المحادثة أيضًا (chat) مع رقم الرسالة."
        for (dialog in dialogs) {
            val id = dialog.id
            if (id == 0L) continue
            val msgId = if (messageId > 0 && dialogs.size == 1) messageId else lastOutgoingId(account, id) ?: continue
            val readers = fetchReaders(account, id, msgId) ?: continue
            if (readers.isNotEmpty()) {
                val title = DialogObject.getName(account, id) ?: id.toString()
                return "آخر رسالة صادرة في «$title» (#$msgId):\n" + formatReaders(account, msgId, readers)
            }
        }
        return "لم أجد رسالة صادرة حديثة لها قرّاء معروفون في تيليجرام. حدد المحادثة ورقم الرسالة لتجربة أدق."
    }

    private fun lastOutgoingId(account: Int, dialogId: Long): Int? {
        val controller = MessagesController.getInstance(account)
        val peer = controller.getInputPeer(dialogId) ?: return null
        val request = TLRPC.TL_messages_getHistory()
        request.peer = peer
        request.limit = 30
        val response = requestSync(account, request) as? TLRPC.messages_Messages ?: return null
        for (message in response.messages) {
            if (message is TLRPC.TL_message && message.out && !message.post && message.id > 0) return message.id
        }
        return null
    }

    private fun fetchReaders(account: Int, dialogId: Long, messageId: Int): List<Pair<Long, Int>>? {
        val controller = MessagesController.getInstance(account)
        val peer = controller.getInputPeer(dialogId) ?: return null
        val request = TLRPC.TL_messages_getMessageReadParticipants()
        request.peer = peer
        request.msg_id = messageId
        val response = requestSync(account, request) as? org.telegram.tgnet.Vector<*> ?: return null
        val readers = ArrayList<Pair<Long, Int>>()
        for (item in response.objects) {
            when (item) {
                is TLRPC.TL_readParticipantDate ->
                    if (item.user_id > 0) readers.add(Pair(item.user_id, item.date))
                is Long ->
                    if (item > 0) readers.add(Pair(item, 0))
            }
        }
        return readers
    }

    private fun emptyReadersExplanation(account: Int, dialogId: Long): String {
        val controller = MessagesController.getInstance(account)
        val chat = if (dialogId < 0) controller.getChat(-dialogId) else null
        if (chat != null && ChatObject.isChannel(chat) &&
            chat.participants_count > controller.chatReadMarkSizeThreshold) {
            return "تيليجرام لا يعرض قائمة المشاهدين في المجموعات/القنوات الكبيرة (أكثر من ${controller.chatReadMarkSizeThreshold} عضو)."
        }
        return "لم يقرأ رسالتك أحد بعد حتى الآن، أو مرّ أكثر من 7 أيام على إرسالها (حدّ تيليجرام لعرض المشاهدين)."
    }

    private fun formatReaders(account: Int, messageId: Int, readers: List<Pair<Long, Int>>): String {
        val builder = StringBuilder()
        var count = 0
        for ((userId, date) in readers) {
            val name = DialogObject.getName(account, userId) ?: "مستخدم $userId"
            builder.append("• ").append(name)
            if (date > 0) {
                val formatted = android.text.format.DateFormat.format("dd/MM HH:mm", date * 1000L)
                builder.append(" — ").append(formatted)
            }
            builder.append('\n')
            count++
            if (count >= 100) break
        }
        if (count == 0) return "لم أستطع استخراج أسماء القرّاء لهذه الرسالة."
        return "قرأ رسالة #$messageId عدد $count:\n$builder"
    }

    private fun readChat(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "peer", "target", "chat_id")
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد المحادثة: $target"
        val count = arg(args, 15, "count", "limit").coerceIn(1, 60)
        val controller = MessagesController.getInstance(account)
        val peer = controller.getInputPeer(dialogId) ?: return "لا يمكن الوصول إلى المحادثة."
        val request = TLRPC.TL_messages_getHistory()
        request.peer = peer
        request.limit = count
        val response = requestSync(account, request) as? TLRPC.messages_Messages
            ?: return "لم يصل أي تاريخ لهذه المحادثة."
        val builder = StringBuilder()
        val title = DialogObject.getName(account, dialogId) ?: dialogId.toString()
        builder.append("آخر ${response.messages.size} رسالة في «$title»:\n")
        val ordered = response.messages.filterIsInstance<TLRPC.TL_message>().sortedBy { it.id }
        for (message in ordered) {
            val messageObject = MessageObject(account, message, false, false)
            messageCache[dialogIdKey(dialogId, message.id)] = messageObject
            val fromName = message.from_id?.let { DialogObject.getName(account, DialogObject.getPeerDialogId(it)) }
            builder.append("#")
                .append(message.id)
                .append(if (message.out) " (أنا)" else if (!fromName.isNullOrBlank()) " ($fromName)" else "")
                .append(": ")
                .append(describeMessage(message))
                .append('\n')
        }
        if (ordered.isEmpty()) builder.append("(لا رسائل نصية)")
        return builder.toString()
    }

    private fun searchMessages(account: Int, args: JSONObject): String {
        val query = arg(args, "query", "q", "text", "keyword", "term")
        if (query.isEmpty()) return "حدد نص البحث."
        val scope = arg(args, "chat", "peer", "channel", "in")
        val where = arg(args, "where", "scope", "mode").lowercase()
        val controller = MessagesController.getInstance(account)
        val limit = arg(args, 20, "count", "limit").coerceIn(1, 40)
        val response: TLRPC.messages_Messages? = if (scope.isNotEmpty()) {
            val dialogId = resolveDialogId(account, scope) ?: return "تعذر تحديد المحادثة: $scope"
            val peer = controller.getInputPeer(dialogId) ?: return "لا يمكن الوصول إلى المحادثة."
            val request = TLRPC.TL_messages_search()
            request.peer = peer
            request.q = query
            request.filter = TLRPC.TL_inputMessagesFilterEmpty()
            request.limit = limit
            requestSync(account, request) as? TLRPC.messages_Messages
        } else {
            val request = TLRPC.TL_messages_searchGlobal()
            request.q = query
            request.limit = limit
            request.offset_peer = TLRPC.TL_inputPeerEmpty()
            request.filter = TLRPC.TL_inputMessagesFilterEmpty()
            when (where) {
                "public", "channels", "posts", "قنوات", "عام" -> request.broadcasts_only = true
                "groups", "مجموعات" -> request.groups_only = true
                "users", "private", "مستخدمون" -> request.users_only = true
            }
            requestSync(account, request) as? TLRPC.messages_Messages
        }
        if (response == null) return "لا نتائج."
        val builder = StringBuilder()
        var found = 0
        for (message in response.messages.filterIsInstance<TLRPC.TL_message>()) {
            val peerId = DialogObject.getPeerDialogId(message.peer_id)
            val messageObject = MessageObject(account, message, false, false)
            messageCache[dialogIdKey(peerId, message.id)] = messageObject
            val chatName = DialogObject.getName(account, peerId) ?: peerId.toString()
            builder.append("[").append(chatName).append(" | chat=").append(peerId)
                .append(" | msg=").append(message.id).append("] ")
                .append(describeMessage(message)).append('\n')
            found++
        }
        if (found == 0) return "لا نتائج لـ «$query»."
        return builder.toString()
    }

    private fun forwardMessage(account: Int, args: JSONObject): String {
        val toId = resolveDialogId(account, arg(args, "to", "target", "destination")) ?: return "تعذر تحديد الوجهة."
        val fromId = resolveDialogId(account, arg(args, "from", "source")) ?: return "تعذر تحديد المصدر."
        val ids = ArrayList<Int>()
        val array = args.optJSONArray("message_ids")
        if (array != null) {
            for (i in 0 until array.length()) ids.add(array.optInt(i))
        } else if (args.has("message_id")) {
            ids.add(args.optInt("message_id"))
        }
        if (ids.isEmpty()) return "حدد معرف الرسالة (message_id)."
        val controller = MessagesController.getInstance(account)
        val fromPeer = controller.getInputPeer(fromId) ?: return "لا يمكن الوصول إلى المصدر."
        val toPeer = controller.getInputPeer(toId) ?: return "لا يمكن الوصول إلى الوجهة."
        val request = TLRPC.TL_messages_forwardMessages()
        request.from_peer = fromPeer
        request.to_peer = toPeer
        val random = java.util.Random()
        for (id in ids) {
            request.id.add(id)
            request.random_id.add(random.nextLong())
        }
        val response = requestSync(account, request)
        return if (response != null) "تم توجيه ${ids.size} رسالة." else "فشل التوجيه."
    }

    private fun fetchFile(account: Int, args: JSONObject): String {
        val query = arg(args, "query", "name", "file", "filename", "q")
        if (query.isEmpty()) return "حدد اسم الملف."
        val destRaw = arg(args, "to", "destination")
        val destination = if (destRaw.isEmpty()) {
            UserConfig.getInstance(account).clientUserId
        } else {
            resolveDialogId(account, destRaw) ?: return "تعذر تحديد وجهة الإرسال."
        }
        val message = findDocumentMessage(account, query, arg(args, "from", "source", "channel"))
            ?: return "لم أجد ملفًا مطابقًا لـ «$query»."
        val media = message.media as? TLRPC.TL_messageMediaDocument ?: return "لم أجد ملفًا."
        val doc = media.document ?: return "لم أجد ملفًا."
        val fileName = FileLoader.getDocumentFileName(doc)
        val localPath = downloadDocument(account, doc) ?: return "فشل تنزيل الملف «$fileName»."
        val params = SendMessagesHelper.SendMessageParams()
        params.peer = destination
        params.path = localPath.absolutePath
        params.message = arg(args, "caption", "text")
        params.notify = true
        AndroidUtilities.runOnUIThread {
            SendMessagesHelper.getInstance(account).sendMessage(params)
        }
        return "تم جلب «$fileName» وإرساله."
    }

    private fun readFile(account: Int, args: JSONObject): String {
        val query = arg(args, "query", "name", "file", "filename", "q")
        if (query.isEmpty()) return "حدد اسم الملف."
        val message = findDocumentMessage(account, query, arg(args, "from", "source", "channel"))
            ?: return "لم أجد ملفًا مطابقًا لـ «$query»."
        val media = message.media as? TLRPC.TL_messageMediaDocument ?: return "لم أجد ملفًا."
        val doc = media.document ?: return "لم أجد ملفًا."
        val fileName = FileLoader.getDocumentFileName(doc)
        val localPath = downloadDocument(account, doc) ?: return "فشل تنزيل «$fileName»."
        val text = DeshaGramFileReader.extractText(localPath)
        if (text.isNullOrBlank()) {
            val kind = when {
                DeshaGramFileReader.isImage(fileName) -> "صورة"
                DeshaGramFileReader.isMedia(fileName) -> "ملف وسائط"
                fileName.endsWith(".pdf", true) -> "ملف PDF"
                else -> "ملف ثنائي"
            }
            return "الملف «$fileName» ($kind) لا يحتوي نصًا قابلًا للقراءة. يمكنني إرساله لك عبر fetch_file لكن لا أستطيع تحليل صورته أو صوته."
        }
        return "محتوى «$fileName» (${text.length} حرفًا):\n$text"
    }

    private fun sendPhoto(account: Int, args: JSONObject): String {
        val toRaw = arg(args, "to", "destination", "target")
        val destination = if (toRaw.isEmpty()) {
            UserConfig.getInstance(account).clientUserId
        } else {
            resolveDialogId(account, toRaw) ?: return "تعذر تحديد الوجهة."
        }
        val query = arg(args, "query", "caption", "q", "text")
        val fromRaw = arg(args, "from", "source", "channel")
        val controller = MessagesController.getInstance(account)
        val limit = arg(args, 20, "count", "limit").coerceIn(1, 40)
        val response: TLRPC.messages_Messages? = if (fromRaw.isNotEmpty()) {
            val sourceId = resolveDialogId(account, fromRaw) ?: return "تعذر تحديد المصدر."
            val peer = controller.getInputPeer(sourceId) ?: return "لا يمكن الوصول إلى المصدر."
            val request = TLRPC.TL_messages_search()
            request.peer = peer
            request.q = query
            request.filter = TLRPC.TL_inputMessagesFilterPhotos()
            request.limit = limit
            requestSync(account, request) as? TLRPC.messages_Messages
        } else {
            val request = TLRPC.TL_messages_searchGlobal()
            request.q = query
            request.limit = limit
            request.offset_peer = TLRPC.TL_inputPeerEmpty()
            request.filter = TLRPC.TL_inputMessagesFilterPhotos()
            requestSync(account, request) as? TLRPC.messages_Messages
        }
        val photo = response?.messages?.filterIsInstance<TLRPC.TL_message>()
            ?.firstOrNull { it.media is TLRPC.TL_messageMediaPhoto }
            ?: return "لم أجد صورة مطابقة."
        val fromId = DialogObject.getPeerDialogId(photo.peer_id)
        val fromPeer = controller.getInputPeer(fromId) ?: return "لا يمكن الوصول إلى المصدر."
        val toPeer = controller.getInputPeer(destination) ?: return "لا يمكن الوصول إلى الوجهة."
        val request = TLRPC.TL_messages_forwardMessages()
        request.from_peer = fromPeer
        request.to_peer = toPeer
        request.id.add(photo.id)
        request.random_id.add(java.util.Random().nextLong())
        val response2 = requestSync(account, request)
        return if (response2 != null) {
            "تم إرسال الصورة إلى ${DialogObject.getName(account, destination) ?: "المحفوظات"}."
        } else {
            "فشل إرسال الصورة."
        }
    }

    private fun findDocumentMessage(account: Int, query: String, fromRaw: String): TLRPC.TL_message? {
        val controller = MessagesController.getInstance(account)
        val limit = 30
        val response: TLRPC.messages_Messages? = if (fromRaw.isNotEmpty()) {
            val sourceId = resolveDialogId(account, fromRaw) ?: return null
            val peer = controller.getInputPeer(sourceId) ?: return null
            val request = TLRPC.TL_messages_search()
            request.peer = peer
            request.q = query
            request.filter = TLRPC.TL_inputMessagesFilterDocument()
            request.limit = limit
            requestSync(account, request) as? TLRPC.messages_Messages
        } else {
            val request = TLRPC.TL_messages_searchGlobal()
            request.q = query
            request.limit = limit
            request.offset_peer = TLRPC.TL_inputPeerEmpty()
            request.filter = TLRPC.TL_inputMessagesFilterDocument()
            requestSync(account, request) as? TLRPC.messages_Messages
        }
        return response?.messages?.filterIsInstance<TLRPC.TL_message>()
            ?.firstOrNull { it.media is TLRPC.TL_messageMediaDocument }
    }

    private fun downloadDocument(account: Int, doc: TLRPC.Document): File? {
        val loader = FileLoader.getInstance(account)
        AndroidUtilities.runOnUIThread { loader.loadFile(doc, null, 1, 0) }
        val localPath = loader.getPathToAttach(doc, true)
        var waited = 0
        while (!localPath.exists() && waited < 180_000) {
            Thread.sleep(500)
            waited += 500
        }
        return if (localPath.exists()) localPath else null
    }

    private fun listChats(account: Int, args: JSONObject): String {
        val controller = MessagesController.getInstance(account)
        val dialogs = controller.allDialogs ?: return "قائمة المحادثات غير متاحة بعد."
        val limit = arg(args, 25, "count", "limit").coerceIn(1, 50)
        val builder = StringBuilder()
        var added = 0
        for (dialog in dialogs) {
            if (added >= limit) break
            if (dialog.isFolder || dialog is TLRPC.TL_dialogFolder) continue
            var dialogId = dialog.id
            if (dialogId == 0L) dialogId = DialogObject.getPeerDialogId(dialog.peer)
            if (dialogId == 0L) continue
            val name = DialogObject.getName(account, dialogId)
            val title = if (name.isNullOrBlank()) dialogId.toString() else name
            val type = when {
                DialogObject.isUserDialog(dialogId) -> "مستخدم"
                DialogObject.isChatDialog(dialogId) -> "مجموعة/قناة"
                else -> "أخرى"
            }
            val username = if (dialogId > 0) {
                controller.getUser(dialogId)?.username
            } else {
                controller.getChat(-dialogId)?.username
            }
            builder.append("- ").append(title)
            if (!username.isNullOrEmpty()) builder.append(" (@").append(username).append(")")
            builder.append(" | ").append(type).append(" | id=").append(dialogId).append('\n')
            added++
        }
        return if (added == 0) "قائمة المحادثات لم تُحمَّل بعد — أعد المحاولة بعد لحظات." else builder.toString()
    }

    private fun searchPublic(account: Int, args: JSONObject): String {
        val query = arg(args, "query", "q", "text", "term", "name")
        if (query.isEmpty()) return "حدد نص البحث."
        val request = TLRPC.TL_contacts_search()
        request.q = query
        request.limit = arg(args, 20, "count", "limit").coerceIn(1, 50)
        val found = requestSync(account, request) as? TLRPC.TL_contacts_found
            ?: return "لا نتائج لـ «$query»."
        val controller = MessagesController.getInstance(account)
        for (user in found.users) controller.putUser(user, false)
        for (chat in found.chats) controller.putChat(chat, false)
        val builder = StringBuilder()
        var count = 0
        for (peer in found.results) {
            val dialogId = DialogObject.getPeerDialogId(peer)
            if (dialogId == 0L) continue
            val name = DialogObject.getName(account, dialogId) ?: dialogId.toString()
            builder.append("- ").append(name)
            if (dialogId > 0) {
                val user = controller.getUser(dialogId)
                if (!user?.username.isNullOrEmpty()) builder.append(" (@").append(user?.username).append(")")
                builder.append(" | مستخدم | id=").append(dialogId)
            } else {
                val chat = controller.getChat(-dialogId)
                if (!chat?.username.isNullOrEmpty()) builder.append(" (@").append(chat?.username).append(")")
                val type = when {
                    chat == null -> "مجموعة/قناة"
                    ChatObject.isChannel(chat) && !chat.megagroup -> "قناة"
                    else -> "مجموعة"
                }
                builder.append(" | ").append(type)
                if ((chat?.participants_count ?: 0) > 0) builder.append(" | ").append(chat?.participants_count).append(" عضو")
                builder.append(" | id=").append(dialogId)
            }
            builder.append('\n')
            count++
        }
        return if (count == 0) "لا نتائج عامة لـ «$query»." else "نتائج البحث العام في تيليجرام عن «$query»:\n$builder"
    }

    private fun chatInfo(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "peer", "channel", "target", "username")
        if (target.isEmpty()) return "حدد المحادثة."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد المحادثة: $target"
        val controller = MessagesController.getInstance(account)
        val builder = StringBuilder()
        if (dialogId > 0) {
            val user = controller.getUser(dialogId) ?: return "لا بيانات عن المستخدم."
            builder.append("مستخدم: ").append(DialogObject.getName(account, dialogId) ?: "مستخدم $dialogId").append('\n')
            if (!user.username.isNullOrEmpty()) builder.append("@").append(user.username).append('\n')
            builder.append("id=").append(dialogId).append('\n')
            if (user.bot) builder.append("بوت: نعم\n")
            if (user.verified) builder.append("موثّق: نعم\n")
            if (user.restricted) builder.append("مقيّد: نعم\n")
            return builder.toString()
        }
        val chat = controller.getChat(-dialogId) ?: return "لا بيانات عن المحادثة."
        val isChannel = ChatObject.isChannel(chat)
        builder.append(if (isChannel && !chat.megagroup) "قناة: " else "مجموعة: ").append(chat.title).append('\n')
        if (!chat.username.isNullOrEmpty()) builder.append("@").append(chat.username).append('\n')
        builder.append("id=").append(-dialogId).append('\n')
        if (chat.participants_count > 0) builder.append("الأعضاء: ").append(chat.participants_count).append('\n')
        if (chat.restricted) builder.append("محمية (تقييد المحتوى): نعم\n")
        if (chat.left) builder.append("أنت غادرتها (يمكن الانضمام مجددًا).\n")
        if (chat.kicked) builder.append("أنت محظور منها.\n")
        val full = if (isChannel) {
            val request = TLRPC.TL_channels_getFullChannel()
            request.channel = controller.getInputChannel(chat.id)
            requestSync(account, request)
        } else {
            val request = TLRPC.TL_messages_getFullChat()
            request.chat_id = chat.id
            requestSync(account, request)
        }
        val chatFull = (full as? TLRPC.TL_messages_chatFull)?.full_chat
        if (!chatFull?.about.isNullOrEmpty()) builder.append("الوصف: ").append(chatFull?.about?.take(500)).append('\n')
        if (chatFull != null && chatFull.pinned_msg_id > 0) builder.append("رسالة مثبتة: #").append(chatFull.pinned_msg_id).append('\n')
        if (chatFull != null && chatFull.slowmode_seconds > 0) builder.append("الوضع البطيء: ").append(chatFull.slowmode_seconds).append(" ثانية.\n")
        return builder.toString()
    }

    private fun fetchUrl(args: JSONObject): String {
        val raw = arg(args, "url", "link", "href")
        if (raw.isEmpty()) return "حدد رابطًا."
        val url = if (raw.startsWith("http")) raw else "https://$raw"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131 Mobile Safari/537.36")
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val html = response.body?.string().orEmpty()
                if (html.isEmpty()) return "تعذّر جلب الصفحة."
                var text = html
                    .replace(Regex("(?is)<script.*?</script>"), " ")
                    .replace(Regex("(?is)<style.*?</style>"), " ")
                    .replace(Regex("(?is)<noscript.*?</noscript>"), " ")
                    .replace(Regex("(?s)<!--.*?-->"), " ")
                    .replace(Regex("(?i)<br\\s*/?>"), "\n")
                    .replace(Regex("(?i)</p>|</div>|</li>|</h[1-6]>"), "\n")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n\\s*\\n+"), "\n\n")
                    .trim()
                if (text.isEmpty()) return "لا نص مقروء في الصفحة."
                if (text.length > 6000) text = text.substring(0, 6000) + "…"
                "محتوى $url:\n$text"
            }
        } catch (e: Exception) {
            FileLog.e(e)
            "تعذّر فتح الرابط: $url"
        }
    }

    private fun joinChat(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "channel", "peer", "username", "target")
        if (target.isEmpty()) return "حدد القناة أو المجموعة."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد القناة: $target"
        val controller = MessagesController.getInstance(account)
        val chat = controller.getChat(-dialogId) ?: return "لا يمكن الوصول إلى هذه المحادثة."
        if (chat.kicked) return "لا يمكن الانضمام: حسابك محظور من «${chat.title}»."
        if (!chat.left && !chat.kicked) return "أنت عضو في «${chat.title}» بالفعل."
        val request = TLRPC.TL_channels_joinChannel()
        request.channel = controller.getInputChannel(chat.id)
        val result = requestSync(account, request)
        return if (result != null) "تم الانضمام إلى «${chat.title}»." else "فشل الانضمام — قد تتطلب القناة دعوة أو طلب موافقة."
    }

    private fun markRead(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "peer", "target", "channel")
        if (target.isEmpty()) return "حدد المحادثة."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد المحادثة: $target"
        val controller = MessagesController.getInstance(account)
        AndroidUtilities.runOnUIThread { controller.markDialogAsReadNow(dialogId, 0) }
        val title = DialogObject.getName(account, dialogId) ?: dialogId.toString()
        return "تم تعليم «$title» كمقروءة."
    }

    private fun pinMessage(account: Int, args: JSONObject): String {
        val target = arg(args, "chat", "peer", "target", "channel")
        val messageId = arg(args, 0, "message_id", "msg", "id")
        if (messageId <= 0) return "حدد رقم الرسالة."
        val dialogId = resolveDialogId(account, target) ?: return "تعذر تحديد المحادثة: $target"
        val controller = MessagesController.getInstance(account)
        val unpin = args.optBoolean("unpin", false) || args.optBoolean("remove", false)
        AndroidUtilities.runOnUIThread {
            if (dialogId < 0) {
                val chat = controller.getChat(-dialogId)
                if (chat != null) controller.pinMessage(chat, null, messageId, unpin, false, true)
            } else {
                val user = controller.getUser(dialogId)
                if (user != null) controller.pinMessage(null, user, messageId, unpin, false, true)
            }
        }
        val title = DialogObject.getName(account, dialogId) ?: dialogId.toString()
        return if (unpin) "تم إلغاء تثبيت الرسالة #$messageId في «$title»." else "تم تثبيت الرسالة #$messageId في «$title»."
    }

    private fun arg(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val value = obj.optString(key, "")
            if (value.isNotEmpty()) return value
        }
        return ""
    }

    private fun arg(obj: JSONObject, def: Int, vararg keys: String): Int {
        for (key in keys) {
            if (obj.has(key)) return obj.optInt(key, def)
        }
        return def
    }

    private fun searchWeb(args: JSONObject): String {
        val query = arg(args, "query", "q", "text", "term")
        if (query.isEmpty()) return "حدد نص البحث."
        val encoded = URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url("https://html.duckduckgo.com/html/?q=$encoded")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131 Mobile Safari/537.36")
            .build()
        http.newCall(request).execute().use { response ->
            val html = response.body?.string().orEmpty()
            if (html.isEmpty()) return "لا نتائج."
            val results = ArrayList<String>()
            val linkRegex = Regex("class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)
            val snippetRegex = Regex("class=\"result__snippet\"[^>]*>(.*?)</(?:a|td|div)>", RegexOption.DOT_MATCHES_ALL)
            val links = linkRegex.findAll(html).toList()
            val snippets = snippetRegex.findAll(html).toList()
            for (i in 0 until minOf(links.size, 5)) {
                var url = links[i].groupValues[1]
                val uddg = url.substringAfter("uddg=", "")
                if (uddg.isNotEmpty()) url = java.net.URLDecoder.decode(uddg.substringBefore("&"), "UTF-8")
                val title = links[i].groupValues[2].replace(Regex("<[^>]+>"), "").trim()
                val snippet = snippets.getOrNull(i)?.groupValues?.get(1)
                    ?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
                results.add("${i + 1}) $title\n$url\n$snippet")
            }
            return if (results.isEmpty()) "لا نتائج لـ «$query»." else results.joinToString("\n\n")
        }
    }

    private fun describeMessage(message: TLRPC.TL_message): String {
        val text = message.message.orEmpty()
        val media = message.media
        val suffix = when {
            media is TLRPC.TL_messageMediaDocument && media.document != null ->
                "\n[ملف: ${FileLoader.getDocumentFileName(media.document)}]"
            media is TLRPC.TL_messageMediaPhoto -> "\n[صورة]"
            media is TLRPC.TL_messageMediaGeo || media is TLRPC.TL_messageMediaGeoLive -> "\n[موقع]"
            else -> ""
        }
        return if (text.isEmpty() && suffix.isEmpty()) "[رسالة بدون نص]" else text + suffix
    }

    private fun dialogIdKey(dialogId: Long, messageId: Int): Long =
        dialogId * 1_000_000L + messageId

    private fun requestSync(account: Int, request: TLObject): Any? {
        val latch = CountDownLatch(1)
        val result = arrayOfNulls<Any>(1)
        ConnectionsManager.getInstance(account).sendRequest(request, object : RequestDelegate {
            override fun run(response: TLObject?, error: TLRPC.TL_error?) {
                if (error != null) {
                    FileLog.e("DeshaGramAgent TL error: " + error.text)
                }
                result[0] = response
                latch.countDown()
            }
        })
        if (!latch.await(30, TimeUnit.SECONDS)) {
            return null
        }
        return result[0]
    }
}