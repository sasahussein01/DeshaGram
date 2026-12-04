/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.exteragram.messenger.ai.DESHAGRAM_DEEPSEEK_ID
import com.exteragram.messenger.ai.DESHAGRAM_FREE_ID
import com.exteragram.messenger.ai.DESHAGRAM_FREE_R1_ID
import com.exteragram.messenger.ai.data.Service
import com.exteragram.messenger.ai.ensureDeshaGramServices
import com.exteragram.messenger.ai.getServices
import com.exteragram.messenger.utils.ui.ChatHeaderUiHelper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.ChatAvatarContainer
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.SectionsScrollView
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class DeshaGramAgentChatActivity : BaseFragment() {

    companion object {
        private const val ONLINE = "متصل · جاهز"
        private const val TYPING = "يكتب…"
        private const val REQ_FILE = 0xA11
        private val TOOL_LINE = Regex("(?im)^\\s*TOOL:\\s*\\{")

        private val SYSTEM_PROMPT = """
            أنت "DeshaGram AI" — وكيل ذكي مدمج داخل تطبيق DeshaGram (نسخة Telegram معدلة)، وتعامل المالك WORM.
            أنت تمتلك أدوات حقيقية تنفذ أفعالًا داخل حسابه الشخصي في تيليجرام. لا تدّعي تنفيذ شيء بدون استخدام أداة، ولا تخترع أسماء أو أرقامًا أو نتائج.
            الأدوات المتاحة (استدعِ الأدوات في سطر TOOL واحد لكل أداة، ويمكنك استدعاء حتى 3 أدوات متتالية):
            1. list_chats {"count":25} — قائمة محادثاتك مع معرفاتها.
            2. read_chat {"chat":"<id أو @username أو اسم>", "count":15} — آخر رسائل محادثة.
            3. search_messages {"query":"...", "chat":"اختياري", "where":"chats|public|groups|users"} — بحث في رسائل تيليجرام. بدون chat يبحث في كل ما يستطيع حسابك الوصول إليه؛ where=public للقنوات العامة، groups للمجموعات، users للمحادثات الخاصة.
            4. search_public {"query":"..."} — بحث عام في تيليجرام عن مستخدمين وقنوات ومجموعات (بالاسم أو اليوزرنيم).
            5. chat_info {"chat":"..."} — بطاقة محادثة: النوع، الأعضاء، الوصف، الرسالة المثبتة، الحماية.
            6. send_message {"chat":"...", "text":"...", "reply_to":اختياري} — إرسال رسالة.
            7. forward_message {"to":"...", "from":"...", "message_id":123} — توجيه رسالة.
            8. fetch_file {"query":"اسم الملف", "from":"اختياري", "to":"اختياري", "caption":"اختياري"} — تنزيل ملف وإرساله.
            9. read_file {"query":"اسم الملف", "from":"اختياري"} — قراءة محتوى ملف نصي/docx وتحليله.
            10. send_photo {"query":"وصف اختياري", "from":"اختياري", "to":"اختياري"} — جلب صورة وإرسالها.
            11. search_web {"query":"..."} — بحث في الويب (DuckDuckGo).
            12. fetch_url {"url":"..."} — فتح صفحة ويب وقراءة نصها الكامل.
            13. publish_post {"channel":"<@username أو id>", "text":"<منشور نهائي>"} — نشر منشور في قناة (حتى 4096 حرفًا).
            14. who_read {"chat":"اختياري", "message_id":"اختياري"} — من قرأ رسالتك؛ بدون رقم يستخدم آخر رسالة صادرة تلقائيًا، وبدون محادثة يبحث في أحدث محادثاتك.
            15. join_chat {"chat":"@username أو id"} — الانضمام إلى قناة/مجموعة عامة.
            16. mark_read {"chat":"..."} — تعليم محادثة كمقروءة.
            17. pin_message {"chat":"...", "message_id":123, "unpin":false} — تثبيت/إلغاء تثبيت رسالة.
            ملاحظة: إذا أرفق المستخدم ملفًا فسيظهر محتواه النصي أسفل رسالته مباشرة — حلّله فورًا دون أداة.
            قواعد صارمة:
            - استخدم مفاتيح JSON بأسمائها أعلاه، وسطر الأداة واحد: TOOL: {"tool":"اسم_الأداة","arguments":{...}} بدون نص آخر في السطر.
            - لا تكرر نفس الاستدعاء بنفس الوسائط إطلاقًا. إن حصلت على نفس النتيجة فاعتمد عليها واكتب FINAL.
            - خطّط بسرعة: لطلب مثل "آخر الرسائل ولخّصها" اقرأ 2–4 محادثات فقط ثم اكتب FINAL؛ لا تتجاوز 8 خطوات إلا لضرورة.
            - إذا فشلت أداة جرّب بديلًا مختلفًا (search_public بدل search_messages، أو fetch_url بعد search_web)، ثم اكتب FINAL بما لديك دون اعتذار.
            - "البحث في أعماق تيليجرام" = search_messages بدون chat، ثم where=public، ثم search_public، وإن لزم search_web/fetch_url. لا تقتصر على محادثاتك.
            - الرد النهائي يبدأ بـ FINAL: ثم رد عربي احترافي موجز. اكتبه دائمًا حتى لو كانت النتائج ناقصة.
            - اكتب مباشرة بالعربية بلا مقدمات طويلة. الردود العادية قصيرة ومركزة (فقرات وقوائم قصيرة).
            - استخدم Markdown صحيحًا: ### للعناوين، - للقوائم، **عريض**، `كود`، وكتل ```لغة``` للأكواد. لا تكتب نجومًا حرفية.
            - التواريخ اليوم: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.
            - هوية المستخدم: WORM، صاحب الحساب.
            - للبحث الويب: ابحث أكثر من استعلام عند طلب معلومة حديثة أو مقارنة، ثم لخّص بثقة واذكر ما لم تجده.
            - عند طلب نشر: اكتب المنشور النهائي كاملًا (عنوان جذاب + 3-5 أسطر + سطر ختامي)، ثم استدعِ publish_post بنفس النص.
            - عند طلب اسم قناة/مجموعة أو هوية: اقترح 3 خيارات مرتبة مع وصف سطرين لكل خيار.
            - للكود والتحرير: أكواد كاملة قابلة للتشغيل داخل ```اللغة```، واشرح التعديلات باختصار، وصحّح أخطاء المستخدم مباشرة مع النسخة المصححة.
            - للتحليل: استخرج النقاط والخلاصة في قائمة، واذكر الأرقام والمصادر إن وُجدت.
            - لو سأل «من شاهد/قرأ رسالتي» استخدم who_read دائمًا — لا تقل «لا يوجد مشاهدون» قبل استدعاء الأداة وقراءة نتيجتها، واشرح السبب الحقيقي إن كانت القائمة غير متاحة.
            - كن دقيقًا: لا تخترع أسماء أو أرقامًا أو نتائج أدوات.
        """.trimIndent()
    }

    private lateinit var scroll: ScrollView
    private lateinit var messagesColumn: LinearLayout
    private var glassScrollView: SectionsScrollView? = null

    // The built-in header glass (LiquidGlassEffect / blur3) is applied by BaseFragment to this scroll view.
    override fun getScrollViewForSimpleGlass(): SectionsScrollView? = glassScrollView
    private lateinit var input: EditText
    private lateinit var sendButton: ImageView
    private lateinit var attachButton: ImageView
    private lateinit var searchPill: TextView
    private lateinit var attachChipWrap: LinearLayout
    private lateinit var attachChip: TextView
    private lateinit var avatarContainer: ChatAvatarContainer
    private var pendingAttachment: File? = null
    private var webSearchOn = false
    private var busy = false
    private var typingView: View? = null
    private var typingAnimator: ValueAnimator? = null
    private var liveRow: View? = null
    private var liveText: TextView? = null
    private var lastLiveUpdate = 0L
    private var lastAssistantText = ""
    private val history = ArrayList<JSONObject>()
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    private fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())

    private fun color(key: Int): Int = Theme.getColor(key)

    override fun createView(context: Context): View {
        ensureDeshaGramServices()

        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(false)
        actionBar.setBackgroundColor(color(Theme.key_actionBarDefault))
        actionBar.setItemsBackgroundColor(color(Theme.key_actionBarDefaultSelector), false)
        actionBar.createMenu().addItem(3, R.drawable.msg_clear)
        actionBar.createMenu().addItem(4, R.drawable.msg_copy)
        actionBar.createMenu().addItem(5, R.drawable.msg_retry)
        actionBar.createMenu().addItem(6, R.drawable.msg_share)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    3 -> confirmNewChat()
                    4 -> copyLastReply()
                    5 -> regenerateLast()
                    6 -> shareLastReply()
                }
            }
        })

        avatarContainer = ChatAvatarContainer(context, this, false)
        avatarContainer.setFeedAvatar()
        avatarContainer.setTitle("DeshaGram AI")
        avatarContainer.setSubtitle(ONLINE)
        actionBar.addView(
            avatarContainer, 0,
            LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT.toFloat(),
                Gravity.TOP or Gravity.LEFT, ChatHeaderUiHelper.getAvatarContainerLeftMargin(false).toFloat(), 0f, 52f, 0f
            )
        )

        val root = FrameLayout(context)
        root.background = DeshaGramPalette.background()

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        root.addView(column, FrameLayout.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT))

        messagesColumn = LinearLayout(context)
        messagesColumn.orientation = LinearLayout.VERTICAL
        messagesColumn.setPadding(dp(14), dp(10), dp(14), dp(12))
        val glassScroll = SectionsScrollView(context, messagesColumn, getResourceProvider())
        glassScrollView = glassScroll
        scroll = glassScroll
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.clipToPadding = false
        column.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f))

        scroll.addView(messagesColumn, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP))

        buildComposer(context, column)

        addServicePill("اليوم")
        addAssistantMessage(
            """
            ### أهلًا WORM 👋
            أنا **DeshaGram AI** — وكيلك داخل تيليجرام، أنفّذ فعليًا لا أتحدث فقط:
            - أرسل وأقرأ وأوجّه وأعلّم كمقروء وأبحث في **كل** تيليجرام (وليس محادثاتك فقط)
            - ألقى نظرة على قناة أو مجموعة: الأعضاء، الوصف، المثبّت
            - أكتب منشورًا احترافيًا **وأنشره** بنفسي، وأخبرك من قرأ رسالتك
            - أجلب الملفات وأحلّلها، وأفتح روابط الويب وأقرأ محتواها
            - أنضم للقنوات العامة، وأتذكر كل المحادثة أثناء العمل

            > جرّب: «ابحث في تيليجرام عن ...» أو «لخّص قناة @...» أو «اكتب منشورًا عن ... وانشره في قناتي» أو أرفق ملفًا بالزر **+**.
            """.trimIndent(),
            "مرحبًا! أنا DeshaGram AI."
        )
        return root
    }

    private fun buildComposer(context: Context, column: LinearLayout) {
        val composerWrap = LinearLayout(context)
        composerWrap.orientation = LinearLayout.VERTICAL
        composerWrap.setPadding(dp(12), dp(2), dp(12), dp(8) + AndroidUtilities.navigationBarHeight)
        column.addView(composerWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val chipsScroll = HorizontalScrollView(context)
        chipsScroll.isHorizontalScrollBarEnabled = false
        chipsScroll.clipToPadding = false
        val chips = LinearLayout(context)
        chips.orientation = LinearLayout.HORIZONTAL
        chips.setPadding(dp(2), 0, dp(2), 0)
        chipsScroll.addView(chips, FrameLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        composerWrap.addView(chipsScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        addQuickChip(context, chips, "📥 آخر الرسائل") {
            quickPrompt("اعرض آخر الرسائل من أهم محادثاتي ثم لخّصها لي باختصار.")
        }
        addQuickChip(context, chips, "🔎 بحث في رسائلي") {
            quickPrompt("ابحث في رسائلي عن: ")
        }
        addQuickChip(context, chips, "🌐 بحث ويب") {
            quickPrompt("ابحث في الويب عن: ")
        }
        addQuickChip(context, chips, "📄 حلّل ملفًا") {
            pickAttachment()
        }
        addQuickChip(context, chips, "🗂 ملفات القنوات") {
            quickPrompt("هات لي ملفًا من قناة: ")
        }
        addQuickChip(context, chips, "🌍 بحث تيليجرام") {
            quickPrompt("ابحث في تيليجرام عن: ")
        }
        addQuickChip(context, chips, "✍️ منشور جاهز") {
            quickPrompt("اكتب لي منشورًا احترافيًا جاهزًا للنشر عن: ")
        }
        addQuickChip(context, chips, "🧾 لخّص قناة") {
            quickPrompt("لخّص آخر رسائل القناة التالية: ")
        }
        addQuickChip(context, chips, "🧠 النماذج") {
            showModelsDialog()
        }

        var composerGlass: BlurredBackgroundDrawable? = null
        val composer = object : LinearLayout(context) {
            override fun draw(canvas: android.graphics.Canvas) {
                composerGlass?.let {
                    it.setBounds(0, 0, width, height)
                    it.draw(canvas)
                }
                super.draw(canvas)
            }
        }
        composer.setWillNotDraw(false)
        composer.orientation = LinearLayout.VERTICAL
        composer.setPadding(dp(14), dp(10), dp(10), dp(8))
        // Built-in liquid glass for the composer (falls back to a flat color where glass is unavailable).
        composerGlass = getBaseSimpleGlass().factory.create(
            composer, BlurredBackgroundProviderImpl.bottomPanelChatActivity(getResourceProvider())
        ).also { it.setRadius(dp(26).toFloat()) }
        composerWrap.addView(composer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        attachChipWrap = LinearLayout(context)
        attachChipWrap.orientation = LinearLayout.HORIZONTAL
        attachChipWrap.visibility = View.GONE
        attachChipWrap.setPadding(0, 0, 0, dp(6))
        attachChip = TextView(context)
        attachChip.textSize = 12f
        attachChip.setTextColor(DeshaGramPalette.textPrimary)
        attachChip.setPadding(dp(12), dp(6), dp(12), dp(6))
        attachChip.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 14, 1, DeshaGramPalette.border)
        attachChip.setOnClickListener { clearAttachment() }
        attachChipWrap.addView(attachChip, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        composer.addView(attachChipWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        input = EditText(context)
        input.textSize = 16f
        input.setTextColor(DeshaGramPalette.textPrimary)
        input.setHintTextColor(DeshaGramPalette.textSecondary)
        input.hint = "رسالة…"
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        input.maxLines = 6
        input.minLines = 1
        input.minHeight = dp(44)
        input.background = null
        input.setPadding(dp(2), dp(8), dp(2), dp(6))
        input.imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrent()
                true
            } else {
                false
            }
        }
        composer.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val actions = LinearLayout(context)
        actions.orientation = LinearLayout.HORIZONTAL
        actions.gravity = Gravity.CENTER_VERTICAL
        composer.addView(actions, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(2)
        })

        attachButton = ImageView(context)
        attachButton.setImageResource(R.drawable.mini_attach)
        attachButton.setColorFilter(PorterDuffColorFilter(DeshaGramPalette.textPrimary, PorterDuff.Mode.SRC_IN))
        attachButton.setPadding(dp(9), dp(9), dp(9), dp(9))
        attachButton.contentDescription = "إرفاق ملف"
        attachButton.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 20, 1, DeshaGramPalette.border)
        attachButton.setOnClickListener { pickAttachment() }
        actions.addView(attachButton, LayoutHelper.createLinear(38, 38, Gravity.CENTER_VERTICAL))

        val spacer = View(context)
        actions.addView(spacer, LayoutHelper.createLinear(0, 1, 1f))

        searchPill = TextView(context)
        searchPill.textSize = 12.5f
        searchPill.setPadding(dp(13), dp(8), dp(13), dp(8))
        styleSearchPill()
        searchPill.setOnClickListener {
            webSearchOn = !webSearchOn
            styleSearchPill()
        }
        actions.addView(searchPill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL).apply {
            rightMargin = dp(8)
        })

        sendButton = ImageView(context)
        sendButton.setImageResource(R.drawable.ic_send)
        sendButton.setColorFilter(PorterDuffColorFilter(0xFFFFFFFF.toInt(), PorterDuff.Mode.SRC_IN))
        sendButton.setPadding(dp(11), dp(11), dp(11), dp(11))
        sendButton.contentDescription = "إرسال"
        sendButton.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(DeshaGramPalette.accent)
        }
        sendButton.setOnClickListener { sendCurrent() }
        actions.addView(sendButton, LayoutHelper.createLinear(40, 40, Gravity.CENTER_VERTICAL))
    }

    private fun styleSearchPill() {
        searchPill.text = "🌐 بحث"
        if (webSearchOn) {
            searchPill.setTextColor(DeshaGramPalette.accent)
            searchPill.setTypeface(AndroidUtilities.bold())
            searchPill.background = DeshaGramPalette.rounded(0x224D6BFE, 18, 1, DeshaGramPalette.accent)
        } else {
            searchPill.setTextColor(DeshaGramPalette.textSecondary)
            searchPill.setTypeface(android.graphics.Typeface.DEFAULT)
            searchPill.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 18, 1, DeshaGramPalette.border)
        }
    }

    private fun addQuickChip(context: Context, parent: LinearLayout, label: String, onClick: () -> Unit) {
        val chip = TextView(context)
        chip.text = label
        chip.textSize = 12.5f
        chip.setTextColor(DeshaGramPalette.textSecondary)
        chip.setPadding(dp(14), dp(8), dp(14), dp(8))
        chip.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 18, 1, DeshaGramPalette.border)
        chip.setOnClickListener { onClick() }
        parent.addView(chip, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { rightMargin = dp(8) })
    }

    private fun quickPrompt(text: String) {
        input.setText(text)
        input.setSelection(input.text.length)
        input.requestFocus()
        AndroidUtilities.showKeyboard(input)
    }

    private fun assistantStyle(): DeshaGramMarkdown.Style {
        return DeshaGramMarkdown.Style(
            textColor = DeshaGramPalette.textPrimary,
            accentColor = DeshaGramPalette.accent,
            metaColor = DeshaGramPalette.textSecondary,
            codeBackground = DeshaGramPalette.codeBackground,
            codeBorder = DeshaGramPalette.border,
            codeText = DeshaGramPalette.codeText,
            maxWidth = (AndroidUtilities.displaySize.x * 0.84f).toInt()
        )
    }

    private fun assistantAvatar(context: Context): TextView {
        val avatar = TextView(context)
        avatar.text = "✦"
        avatar.textSize = 13f
        avatar.gravity = Gravity.CENTER
        avatar.setTextColor(0xFFFFFFFF.toInt())
        avatar.setTypeface(AndroidUtilities.bold())
        avatar.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(
            DeshaGramPalette.accent,
            DeshaGramPalette.violet
        )).apply { shape = GradientDrawable.OVAL }
        return avatar
    }

    private fun appendMessage(view: View, params: LinearLayout.LayoutParams) {
        val typing = typingView
        val index = if (typing != null) messagesColumn.indexOfChild(typing) else -1
        if (index >= 0) {
            messagesColumn.addView(view, index, params)
        } else {
            messagesColumn.addView(view, params)
        }
        scrollToBottom()
    }

    private fun addServicePill(text: String) {
        val context = context ?: return
        val pill = TextView(context)
        pill.text = text
        pill.textSize = 11.5f
        pill.setTextColor(DeshaGramPalette.textSecondary)
        pill.gravity = Gravity.CENTER
        pill.setPadding(dp(14), dp(5), dp(14), dp(5))
        pill.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 12, 1, DeshaGramPalette.border)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.gravity = Gravity.CENTER_HORIZONTAL
        params.topMargin = dp(2)
        params.bottomMargin = dp(8)
        messagesColumn.addView(pill, params)
    }

    private fun addUserMessage(markdown: String, raw: String) {
        val context = context ?: return
        hideTypingIndicator()
        removeLiveBubble()
        val wrap = LinearLayout(context)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(dp(15), dp(10), dp(15), dp(10))
        wrap.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceUser, 18, 1, DeshaGramPalette.border)
        wrap.setOnLongClickListener {
            AndroidUtilities.addToClipboard(raw)
            DeshaGramPalette.showToast(context, "تم نسخ الرسالة")
            true
        }

        val body = TextView(context)
        body.textSize = 15.5f
        body.maxWidth = (AndroidUtilities.displaySize.x * 0.76f).toInt()
        body.setTextColor(DeshaGramPalette.textPrimary)
        body.setLineSpacing(dp(4).toFloat(), 1f)
        body.text = DeshaGramMarkdown.inline(markdown, assistantStyle().copy(
            textColor = DeshaGramPalette.textPrimary,
            accentColor = DeshaGramPalette.accent,
            codeBackground = DeshaGramPalette.surfaceUser,
            codeText = DeshaGramPalette.textPrimary
        ))
        wrap.addView(body, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.gravity = Gravity.END
        params.topMargin = dp(4)
        params.leftMargin = dp(40)
        messagesColumn.addView(wrap, params)
        scrollToBottom()
    }

    private fun addAssistantMessage(markdown: String, raw: String) {
        hideTypingIndicator()
        removeLiveBubble()
        lastAssistantText = raw
        val context = context ?: return
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.TOP

        row.addView(assistantAvatar(context), LinearLayout.LayoutParams(dp(26), dp(26)).apply {
            rightMargin = dp(10)
            topMargin = dp(2)
        })

        val content = LinearLayout(context)
        content.orientation = LinearLayout.VERTICAL
        DeshaGramMarkdown.render(content, markdown, assistantStyle())
        row.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        row.setOnLongClickListener {
            AndroidUtilities.addToClipboard(raw)
            DeshaGramPalette.showToast(context, "تم نسخ الرد")
            true
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(8)
        params.bottomMargin = dp(2)
        appendMessage(row, params)
    }

    private fun addErrorBubble(text: String) {
        hideTypingIndicator()
        removeLiveBubble()
        val context = context ?: return
        val view = TextView(context)
        view.text = text
        view.textSize = 12.5f
        view.setTextColor(DeshaGramPalette.danger)
        view.gravity = Gravity.CENTER
        view.setPadding(dp(14), dp(8), dp(14), dp(8))
        view.background = DeshaGramPalette.rounded(
            if (DeshaGramPalette.isDark) 0x33FF5252 else 0x1FD14343,
            14,
            1,
            if (DeshaGramPalette.isDark) 0x55FF5252 else 0x33D14343
        )
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.gravity = Gravity.CENTER_HORIZONTAL
        params.topMargin = dp(8)
        appendMessage(view, params)
    }

    private fun toolLabel(toolName: String): String = when (toolName) {
        "list_chats" -> "📋 أقرأ محادثاتك"
        "read_chat" -> "💬 أقرأ الرسائل"
        "search_messages" -> "🔎 أبحث في الرسائل"
        "send_message" -> "✈️ أرسل الرسالة"
        "forward_message" -> "↪️ أوجّه الرسالة"
        "fetch_file" -> "📎 أجلب الملف"
        "read_file" -> "📄 أقرأ الملف"
        "send_photo" -> "🖼️ أرسل الصورة"
        "search_web" -> "🌐 أبحث في الويب"
        "fetch_url" -> "🔗 أفتح الرابط"
        "search_public" -> "🌍 أبحث في تيليجرام"
        "chat_info" -> "ℹ️ أفحص المحادثة"
        "join_chat" -> "🚪 أنضم للقناة"
        "mark_read" -> "✅ أعلّم كمقروءة"
        "pin_message" -> "📌 أثبّت الرسالة"
        "publish_post" -> "📣 أنشر المنشور"
        "who_read" -> "👀 أتحقق من المشاهدين"
        else -> "⚙️ $toolName"
    }

    private fun addToolCard(toolName: String): TextView? {
        val context = context ?: return null
        val card = TextView(context)
        card.text = "${toolLabel(toolName)}…"
        card.textSize = 12f
        card.maxLines = 2
        card.ellipsize = TextUtils.TruncateAt.END
        card.setTextColor(DeshaGramPalette.textSecondary)
        card.gravity = Gravity.CENTER
        card.setPadding(dp(14), dp(7), dp(14), dp(7))
        card.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 14, 1, DeshaGramPalette.border)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.gravity = Gravity.CENTER_HORIZONTAL
        params.topMargin = dp(6)
        params.bottomMargin = dp(2)
        params.leftMargin = dp(20)
        params.rightMargin = dp(20)
        appendMessage(card, params)
        return card
    }

    private fun updateToolCard(card: TextView?, toolName: String, result: String) {
        if (card == null) return
        val preview = result.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val short = if (preview.length > 70) preview.take(70) + "…" else preview
        card.text = if (short.isEmpty()) "✓ ${toolLabel(toolName)}" else "✓ ${toolLabel(toolName)} · $short"
        card.setTextColor(DeshaGramPalette.accent)
        scrollToBottom()
    }

    private fun showTypingIndicator() {
        val context = context ?: return
        hideTypingIndicator()
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.TOP

        row.addView(assistantAvatar(context), LinearLayout.LayoutParams(dp(26), dp(26)).apply {
            rightMargin = dp(10)
            topMargin = dp(2)
        })

        val dotsWrap = LinearLayout(context)
        dotsWrap.orientation = LinearLayout.HORIZONTAL
        dotsWrap.gravity = Gravity.CENTER_VERTICAL
        dotsWrap.setPadding(dp(14), dp(11), dp(14), dp(11))
        dotsWrap.background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 18, 1, DeshaGramPalette.border)
        val dots = arrayOfNulls<TextView>(3)
        for (i in 0..2) {
            val dot = TextView(context)
            dot.text = "●"
            dot.textSize = 9f
            dot.setTextColor(DeshaGramPalette.accent)
            dots[i] = dot
            dotsWrap.addView(dot, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = if (i < 2) dp(4) else 0 })
        }
        row.addView(dotsWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val animator = ValueAnimator.ofFloat(0f, 3f)
        animator.duration = 900
        animator.repeatCount = ValueAnimator.INFINITE
        animator.addUpdateListener { animation ->
            val phase = animation.animatedValue as Float
            for (i in 0..2) {
                dots[i]?.alpha = if (((phase.toInt() + i) % 3) == 0) 1f else 0.3f
            }
        }
        animator.start()
        typingAnimator = animator
        typingView = row

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(8)
        messagesColumn.addView(row, params)
        scrollToBottom()
    }

    private fun hideTypingIndicator() {
        typingAnimator?.cancel()
        typingAnimator = null
        typingView?.let { messagesColumn.removeView(it) }
        typingView = null
    }

    private fun ensureLiveBubble() {
        if (liveRow != null) return
        val context = context ?: return
        hideTypingIndicator()
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.TOP
        row.addView(assistantAvatar(context), LinearLayout.LayoutParams(dp(26), dp(26)).apply {
            rightMargin = dp(10)
            topMargin = dp(2)
        })
        val text = TextView(context)
        text.textSize = 15.5f
        text.setTextColor(DeshaGramPalette.textPrimary)
        text.setLineSpacing(dp(4).toFloat(), 1f)
        text.maxWidth = (AndroidUtilities.displaySize.x * 0.84f).toInt()
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(8)
        messagesColumn.addView(row, params)
        liveRow = row
        liveText = text
        scrollToBottom()
    }

    private fun updateLiveBubble(full: String, reasoning: String = "") {
        ensureLiveBubble()
        val view = liveText ?: return
        val preview = livePreview(full)
        val shown = if (preview.isBlank() && reasoning.isNotBlank()) {
            "يفكر… " + reasoning.takeLast(400)
        } else {
            preview
        }
        val builder = SpannableStringBuilder(DeshaGramMarkdown.inline(shown, assistantStyle()))
        val start = builder.length
        builder.append("  ▍")
        builder.setSpan(ForegroundColorSpan(DeshaGramPalette.accent), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.text = builder
        scrollToBottom()
    }

    private fun livePreview(text: String): String {
        val tool = text.indexOf("TOOL:", ignoreCase = true)
        var preview = if (tool >= 0) text.substring(0, tool) else text
        val finalIndex = preview.lastIndexOf("FINAL:", ignoreCase = true)
        if (finalIndex >= 0) preview = preview.substring(finalIndex + 6)
        preview = preview.replace(Regex("(?im)^\\s*FINAL:\\s*"), "").trimStart()
        return preview
    }

    private fun removeLiveBubble() {
        liveRow?.let { messagesColumn.removeView(it) }
        liveRow = null
        liveText = null
    }

    private fun streamUpdate(full: String, reasoning: String = "") {
        ui {
            val now = SystemClock.uptimeMillis()
            if (now - lastLiveUpdate < 55) return@ui
            lastLiveUpdate = now
            updateLiveBubble(full, reasoning)
        }
    }

    private fun sendCurrent() {
        if (busy) return
        val text = input.text.toString().trim()
        val attachment = pendingAttachment
        if (text.isEmpty() && attachment == null) return
        input.setText("")
        pendingAttachment = null
        attachChipWrap.visibility = View.GONE
        addUserMessage(
            if (attachment != null) "$text\n📎 ${attachment.name}".trim() else text,
            text
        )
        val modelContent = buildString {
            if (webSearchOn) append("[استخدم أداة search_web للبحث في الويب قبل الإجابة]\n")
            append(text)
            if (attachment != null) {
                val extracted = DeshaGramFileReader.extractText(attachment)
                if (!extracted.isNullOrBlank()) {
                    append("\n\n[محتوى الملف «${attachment.name}»]:\n")
                    append(extracted.take(24000))
                } else {
                    append("\n\n[أرفقت ملفًا: ${attachment.name} — تعذّر استخراج نصه]")
                }
            }
        }
        history.add(JSONObject().put("role", "user").put("content", modelContent))
        busy = true
        sendButton.alpha = 0.45f
        avatarContainer.setSubtitle(TYPING)
        showTypingIndicator()
        AndroidUtilities.hideKeyboard(input)
        startAgentLoop()
    }

    private fun pickAttachment() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            startActivityForResult(Intent.createChooser(intent, "اختر ملفًا للتحليل"), REQ_FILE)
        } catch (e: Exception) {
            FileLog.e(e)
            DeshaGramPalette.showToast(context ?: return, "تعذر فتح مدير الملفات")
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (requestCode == REQ_FILE && resultCode == Activity.RESULT_OK) {
            data?.data?.let { importAttachment(it) }
        }
    }

    private fun importAttachment(uri: Uri) {
        val ctx = context ?: return
        val resolver = ctx.applicationContext.contentResolver
        Thread {
            try {
                var name = "attachment"
                resolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && cursor.moveToFirst()) {
                        name = cursor.getString(index) ?: name
                    }
                }
                name = name.replace(Regex("[^\\p{L}\\p{N}._ -]"), "_").take(80)
                val dir = File(AndroidUtilities.getCacheDir(), "agent")
                dir.mkdirs()
                val target = File(dir, name)
                resolver.openInputStream(uri)?.use { stream ->
                    target.outputStream().use { output -> stream.copyTo(output) }
                }
                if (!target.exists() || target.length() == 0L || target.length() > 25L * 1024 * 1024) {
                    target.delete()
                    ui { DeshaGramPalette.showToast(context ?: return@ui, "تعذر قراءة الملف أو أنه أكبر من 25 ميجابايت") }
                    return@Thread
                }
                ui {
                    pendingAttachment = target
                    attachChip.text = "📎 $name  ✕"
                    attachChipWrap.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                FileLog.e(e)
                ui { DeshaGramPalette.showToast(context ?: return@ui, "تعذر فتح الملف") }
            }
        }.start()
    }

    private fun clearAttachment() {
        pendingAttachment?.delete()
        pendingAttachment = null
        attachChipWrap.visibility = View.GONE
    }

    private fun startAgentLoop() {
        Thread {
            val account = UserConfig.selectedAccount
            val services = pickServices()
            if (services.isEmpty()) {
                ui { addErrorBubble("لا توجد خدمة ذكاء اصطناعي متاحة.") }
                finishTurn()
                return@Thread
            }
            try {
                val maxSteps = 14
                val warnFrom = 8
                var steps = 0
                var finished = false
                var warned = false
                val seenCalls = HashMap<String, String>()
                val highlights = ArrayList<String>()
                while (!finished && steps < maxSteps) {
                    var reply: String? = null
                    for (candidate in services) {
                        ui { removeLiveBubble() }
                        reply = callModelStream(candidate) { full, reasoning -> streamUpdate(full, reasoning) }
                        if (reply.isNullOrBlank()) {
                            Thread.sleep(400)
                            reply = callModel(candidate)
                        }
                        if (!reply.isNullOrBlank()) break
                    }
                    if (reply.isNullOrBlank()) {
                        if (highlights.isEmpty()) {
                            ui { addErrorBubble("تعذّر الاتصال بالنموذج — تحقق من الإنترنت وحاول مجددًا.") }
                        }
                        break
                    }
                    val calls = extractToolCalls(reply)
                    if (calls.isEmpty()) {
                        history.add(JSONObject().put("role", "assistant").put("content", reply))
                        val finalText = cleanFinal(reply)
                        ui {
                            removeLiveBubble()
                            if (finalText.isNotEmpty()) addAssistantMessage(finalText, finalText)
                        }
                        finished = true
                        break
                    }
                    history.add(JSONObject().put("role", "assistant").put("content", reply))
                    ui { removeLiveBubble() }
                    for (call in calls) {
                        if (steps >= maxSteps) break
                        val toolName = call.optString("tool", call.optString("name"))
                        if (toolName.isEmpty()) continue
                        val arguments = when (val raw = call.opt("arguments") ?: call.opt("args") ?: call.opt("params")) {
                            is JSONObject -> raw
                            is String -> try {
                                JSONObject(raw)
                            } catch (e: Exception) {
                                JSONObject()
                            }
                            else -> JSONObject()
                        }
                        steps++
                        var card: TextView? = null
                        ui { card = addToolCard(toolName) }
                        val key = toolName + "|" + arguments.toString()
                        val cached = seenCalls[key]
                        val result = if (cached != null) {
                            "⚠️ استدعاء مكرر بنفس الوسائط — لا تعده. اعتمد على النتيجة السابقة واكتب FINAL الآن.\n$cached"
                        } else {
                            DeshaGramAgentTools.execute(account, toolName, arguments)
                        }
                        if (cached == null) {
                            seenCalls[key] = result
                            val snippet = result.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                            if (snippet.isNotEmpty()) highlights.add(shorten(snippet, 200))
                        }
                        val clipped = if (result.length > 3500) result.substring(0, 3500) + "…" else result
                        history.add(JSONObject().put("role", "user").put("content", "TOOL RESULT ($toolName):\n$clipped"))
                        ui { updateToolCard(card, toolName, result) }
                    }
                    if (steps >= warnFrom && !warned) {
                        warned = true
                        history.add(JSONObject().put("role", "user").put("content", "⚠️ اقتربت من حد الخطوات. اكتب الآن الإجابة النهائية بصيغة FINAL: بالعربية فقط اعتمادًا على النتائج أعلاه، دون استدعاء أي أداة."))
                    }
                }
                if (!finished) {
                    finishWithConclusion(services, highlights)
                }
            } catch (e: Exception) {
                FileLog.e(e)
                ui { addErrorBubble("خطأ في الوكيل: ${e.message}") }
            }
            finishTurn()
        }.start()
    }

    private fun finishWithConclusion(services: List<Service>, highlights: List<String>) {
        history.add(JSONObject().put("role", "user").put("content",
            "انتهت الخطوات المتاحة. اكتب الآن FINAL: إجابة عربية نهائية وموجزة تعتمد على النتائج أعلاه، وقدّم أفضل ما لديك؛ لا تستدعِ أدوات ولا تعتذر عن عدم القدرة."))
        var reply: String? = null
        for (candidate in services) {
            ui { removeLiveBubble() }
            reply = callModelStream(candidate) { full, reasoning -> streamUpdate(full, reasoning) }
            if (reply.isNullOrBlank()) {
                Thread.sleep(400)
                reply = callModel(candidate)
            }
            if (!reply.isNullOrBlank()) break
        }
        ui { removeLiveBubble() }
        if (!reply.isNullOrBlank() && extractToolCalls(reply).isEmpty()) {
            val text = cleanFinal(reply)
            if (text.isNotEmpty()) {
                history.add(JSONObject().put("role", "assistant").put("content", text))
                ui { addAssistantMessage(text, text) }
                return
            }
        }
        val builder = StringBuilder()
        if (highlights.isEmpty()) {
            builder.append("لم أتمكن من إكمال المهمة هذه المرة — جرّب إعادة الصياغة أو طلب أبسط.")
        } else {
            builder.append("### خلاصة ما جمعته\n")
            for (item in highlights.take(10)) builder.append("- ").append(item).append('\n')
            builder.append("\nاكتب «أكمل» لأحاول مرة أخرى بخطة أقصر.")
        }
        val fallback = builder.toString()
        ui { addAssistantMessage(fallback, fallback) }
    }

    private fun shorten(text: String, max: Int): String =
        if (text.length > max) text.take(max) + "…" else text

    private fun confirmNewChat() {
        if (busy) return
        val ctx = context ?: return
        val dialog = AlertDialog.Builder(ctx)
            .setTitle("محادثة جديدة")
            .setMessage("سيتم مسح الرسائل من هذه الشاشة. إعدادات المساعد والمحادثات المحفوظة لا تتأثر.")
            .setPositiveButton("مسح") { _, _ -> clearConversation() }
            .setNegativeButton("إلغاء", null)
            .create()
        dialog.show()
    }

    private fun clearConversation() {
        val ctx = context ?: return
        hideTypingIndicator()
        removeLiveBubble()
        messagesColumn.removeAllViews()
        history.clear()
        lastAssistantText = ""
        lastLiveUpdate = 0L
        addServicePill("اليوم")
        addAssistantMessage(
            "### محادثة جديدة 👋\nأنا جاهز — اطلب مني البحث، القراءة، الإرسال، النشر أو التحليل.",
            "محادثة جديدة"
        )
        DeshaGramPalette.showToast(ctx, "تم بدء محادثة جديدة")
    }

    private fun copyLastReply() {
        val ctx = context ?: return
        val text = lastAssistantText.trim()
        if (text.isEmpty()) {
            DeshaGramPalette.showToast(ctx, "لا يوجد رد لنسخه بعد")
            return
        }
        AndroidUtilities.addToClipboard(text)
        DeshaGramPalette.showToast(ctx, "تم نسخ آخر رد")
    }

    private fun regenerateLast() {
        if (busy) return
        val ctx = context ?: return
        var index = -1
        for (i in history.indices.reversed()) {
            if (history[i].optString("role") != "user") continue
            if (history[i].optString("content").startsWith("TOOL RESULT")) continue
            index = i
            break
        }
        if (index < 0) {
            DeshaGramPalette.showToast(ctx, "لا يوجد طلب لإعادة توليده")
            return
        }
        while (history.size > index + 1) history.removeAt(history.size - 1)
        busy = true
        sendButton.alpha = 0.45f
        avatarContainer.setSubtitle(TYPING)
        showTypingIndicator()
        startAgentLoop()
    }

    private fun shareLastReply() {
        val text = lastAssistantText.trim()
        if (text.isEmpty()) {
            DeshaGramPalette.showToast(context ?: return, "لا يوجد رد لمشاركته بعد")
            return
        }
        try {
            val share = Intent(Intent.ACTION_SEND)
            share.type = "text/plain"
            share.putExtra(Intent.EXTRA_TEXT, text)
            parentActivity?.startActivity(Intent.createChooser(share, "مشاركة الرد"))
        } catch (e: Exception) {
            FileLog.e(e)
        }
    }

    private fun showModelsDialog() {
        val ctx = context ?: return
        val services = getServices()
        val builder = StringBuilder()
        if (services.isEmpty()) {
            builder.append("لا توجد خدمات متاحة — أضفها من الإعدادات ← DeshaGram AI ← الخدمات.")
        } else {
            for (service in services) {
                val host = try {
                    service.url?.let { java.net.URL(if (it.startsWith("http")) it else "https://$it").host }.orEmpty()
                } catch (e: Exception) {
                    service.url.orEmpty()
                }
                builder.append("• ").append(service.model ?: service.id)
                builder.append(if (service.isOnDevice) " — على الجهاز" else " — $host")
                builder.append('\n')
            }
            builder.append("\nالخدمة الأولى في القائمة تُستخدم أولًا.")
        }
        DeshaGramPalette.showDialog(ctx, "نماذج الذكاء الاصطناعي", builder.toString())
    }

    private fun finishTurn() {
        ui {
            hideTypingIndicator()
            removeLiveBubble()
            busy = false
            sendButton.alpha = 1f
            avatarContainer.setSubtitle(ONLINE)
        }
    }

    private fun ui(action: () -> Unit) {
        AndroidUtilities.runOnUIThread { action() }
    }

    private fun pickServices(): List<Service> {
        val services = getServices()
        val ordered = ArrayList<Service>()
        services.find { it.id == DESHAGRAM_DEEPSEEK_ID && !TextUtils.isEmpty(it.key) }?.let { ordered.add(it) }
        services.find { it.id == DESHAGRAM_FREE_ID }?.let { ordered.add(it) }
        for (service in services) {
            if (service.isOnDevice || service.id == DESHAGRAM_FREE_R1_ID) continue
            if (ordered.none { it.id == service.id }) ordered.add(service)
        }
        services.find { it.id == DESHAGRAM_FREE_R1_ID }?.let {
            if (ordered.none { other -> other.id == it.id }) ordered.add(it)
        }
        return ordered
    }

    private fun buildMessages(): JSONArray {
        val array = JSONArray()
        array.put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
        val from = maxOf(0, history.size - 24)
        for (i in from until history.size) {
            array.put(history[i])
        }
        return array
    }

    private fun requestBuilder(service: Service, stream: Boolean): Request? {
        val base = service.url?.trimEnd('/') ?: return null
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val body = JSONObject()
            .put("model", service.model)
            .put("messages", buildMessages())
            .put("stream", stream)
            .put("temperature", 0.6)
            .put("max_tokens", 3200)
            .toString()
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody("application/json".toMediaType()))
            .header("Authorization", "Bearer " + (service.key ?: "free"))
            .header("User-Agent", "DeshaGram/13.2.2")
        if (url.contains("api.free.ai")) {
            builder.header("Origin", "https://free.ai")
        }
        return builder.build()
    }

    private fun callModelStream(service: Service, onDelta: (String, String) -> Unit): String? {
        try {
            val request = requestBuilder(service, true) ?: return null
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    FileLog.e("Agent stream HTTP ${response.code}")
                    return null
                }
                val source = response.body?.source() ?: return null
                val full = StringBuilder()
                val reasoning = StringBuilder()
                while (true) {
                    val line = source.readUtf8Line() ?: break
                    if (line.isEmpty() || !line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload == "[DONE]") break
                    val json = try {
                        JSONObject(payload)
                    } catch (e: Exception) {
                        continue
                    }
                    val delta = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta") ?: continue
                    val thought = delta.optString("reasoning_content").ifEmpty { delta.optString("reasoning") }
                    if (thought.isNotEmpty()) {
                        reasoning.append(thought)
                        if (full.isEmpty()) onDelta("", reasoning.toString())
                    }
                    val piece = delta.optString("content")
                    if (piece.isNotEmpty()) {
                        full.append(piece)
                        onDelta(full.toString(), reasoning.toString())
                    }
                }
                return full.toString().ifEmpty { null }
            }
        } catch (e: Exception) {
            FileLog.e(e)
            return null
        }
    }

    private fun callModel(service: Service): String? {
        try {
            val request = requestBuilder(service, false) ?: return null
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    FileLog.e("Agent HTTP ${response.code}: ${text.take(400)}")
                    return null
                }
                val json = JSONObject(text)
                val choices = json.optJSONArray("choices") ?: return null
                val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return null
                val content = message.optString("content")
                return content.ifEmpty { message.optString("reasoning_content") }
            }
        } catch (e: Exception) {
            FileLog.e(e)
            return null
        }
    }

    private fun extractToolCalls(reply: String): List<JSONObject> {
        val calls = ArrayList<JSONObject>()
        for (match in TOOL_LINE.findAll(reply)) {
            if (calls.size >= 3) break
            val open = match.range.first + match.value.indexOf('{')
            val parsed = extractJsonObject(reply, open)
            if (parsed != null) calls.add(parsed)
        }
        if (calls.isEmpty()) {
            var index = reply.indexOf('{')
            while (index >= 0) {
                val parsed = extractJsonObject(reply, index)
                if (parsed != null && (parsed.has("tool") || parsed.has("name"))) {
                    calls.add(parsed)
                    break
                }
                index = reply.indexOf('{', index + 1)
            }
        }
        return calls
    }

    private fun extractJsonObject(text: String, open: Int): JSONObject? {
        var depth = 0
        var inString = false
        var escape = false
        for (i in open until text.length) {
            val ch = text[i]
            if (inString) {
                when {
                    escape -> escape = false
                    ch == '\\' -> escape = true
                    ch == '"' -> inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return try {
                            JSONObject(text.substring(open, i + 1))
                        } catch (e: Exception) {
                            null
                        }
                    }
                }
            }
        }
        return null
    }

    private fun cleanFinal(text: String): String {
        var body = text
        val index = body.lastIndexOf("FINAL:", ignoreCase = true)
        if (index >= 0) body = body.substring(index + 6)
        body = body.replace(Regex("(?im)^\\s*TOOL:.*$"), "")
        body = body.replace(Regex("(?im)^\\s*FINAL:\\s*"), "")
        return body.trim()
    }

    private fun scrollToBottom() {
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }
}