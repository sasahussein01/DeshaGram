/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.preferences

import android.content.Context
import android.view.View
import com.exteragram.messenger.alwaysShowProxy
import com.exteragram.messenger.hidePinnedBanner
import com.exteragram.messenger.hideSeenChats
import com.exteragram.messenger.hideSeenPrivate
import com.exteragram.messenger.hideStoryRead
import com.exteragram.messenger.hideTyping
import com.exteragram.messenger.markReadAfterSend
import com.exteragram.messenger.preferences.components.ProHeroCell
import com.exteragram.messenger.showMessageId
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class DeshaGramProActivity : BasePreferencesActivity() {

    enum class ProItem {
        HIDE_SEEN_PRIVATE,
        HIDE_SEEN_CHATS,
        HIDE_TYPING,
        HIDE_STORY_READ,
        MARK_READ_AFTER_SEND,
        HIDE_PINNED_BANNER,
        SHOW_MESSAGE_ID,
        ALWAYS_SHOW_PROXY;

        val id: Int = ordinal + 1
    }

    private val heroCell by lazy { ProHeroCell(context) }

    override fun getTitle(): String = "DeshaGram Pro"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asCustomShadow(heroCell, 150))

        items.add(uButton(100, "✨ صانع الثيمات بالذكاء الاصطناعي",
            icon = R.drawable.msg_palette,
            subtext = "اوصف مزاجًا أو ألوانًا، ويتولّد الثيم ويُعاين ويُطبَّق فورًا.",
            linkAlias = "aiThemeStudio", accent = true))

        items.add(UItem.asHeader("🍏 أسلوب iPhone الزجاجي"))
        items.add(uButton(97, "تطبيق Liquid Glass (فاتح)",
            icon = R.drawable.msg_theme,
            subtext = "أسطح شفافة، حبر داكن، ولمسة أزرق-نيليّ واحدة.",
            linkAlias = "glassLight", accent = true))
        items.add(uButton(98, "تطبيق Liquid Glass Dark (داكن)",
            icon = R.drawable.msg_palette,
            subtext = "زجاج دخاني داكن بنفس اللون المميّز.",
            linkAlias = "glassDark"))
        items.add(UItem.asShadow("مظهر موحّد بضغطة؛ ويمكنك الرجوع لأي ثيم من المظهر ← الثيمات."))

        items.add(UItem.asHeader("👻 الوضع الخفي"))
        items.add(uButton(99, "تنشيط الوضع الخفي كاملًا",
            subtext = "بضغطة واحدة: إخفاء «شوهد» في الخاص والمجموعات، ومؤشر الكتابة، ومشاهدة القصص.",
            linkAlias = "ghostMode", accent = true))
        items.add(uCheck(ProItem.HIDE_SEEN_PRIVATE, "إخفاء «شوهد» في الخاص", hideSeenPrivate,
            subtext = "لن يعرف الطرف الآخر أنك قرأت رسائله. تُحدَّث حالتك محليًا فقط.", linkAlias = "hideSeenPrivate"))
        items.add(uCheck(ProItem.HIDE_SEEN_CHATS, "إخفاء «شوهد» في المجموعات والقنوات", hideSeenChats,
            subtext = "لن تُرسَل علامات القراءة إلى المجموعات والقنوات.", linkAlias = "hideSeenChats"))
        items.add(uCheck(ProItem.HIDE_TYPING, "إخفاء «يكتب…»", hideTyping,
            subtext = "لن يرى الآخرون مؤشر الكتابة أثناء ردّك.", linkAlias = "hideTyping"))
        items.add(uCheck(ProItem.HIDE_STORY_READ, "إخفاء مشاهدة القصص", hideStoryRead,
            subtext = "تفتح القصص وتحدّث حالتها محليًا، دون إرسال إشعار المشاهدة لصاحبها.", linkAlias = "hideStoryRead"))
        items.add(uCheck(ProItem.MARK_READ_AFTER_SEND, "تعليم المحادثة كمقروءة بعد الإرسال", markReadAfterSend,
            subtext = "يمسح شارة غير المقروء فور إرسال رسالة في المحادثة المفتوحة.", linkAlias = "markReadAfterSend"))

        items.add(UItem.asHeader("✨ تحكّم الواجهة"))
        items.add(uCheck(ProItem.HIDE_PINNED_BANNER, "إخفاء شريط الرسالة المثبتة", hidePinnedBanner,
            subtext = "يبقى الوصول إلى الرسائل المثبتة من قائمة المحادثة.", linkAlias = "hidePinnedBanner"))
        items.add(uCheck(ProItem.SHOW_MESSAGE_ID, "عرض معرّف الرسالة بجانب الوقت", showMessageId,
            subtext = "مثال: #12345 · 12:30 — مفيد للقنوات والإدارة.", linkAlias = "showMessageId"))
        items.add(uCheck(ProItem.ALWAYS_SHOW_PROXY, "إظهار زر البروكسي دائمًا", alwaysShowProxy,
            subtext = "أضف/بدّل البروكسي من قائمة الإعدادات حتى لو لم تضف بروكسيًا بعد.", linkAlias = "alwaysShowProxy"))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == 100) {
            presentFragment(com.exteragram.messenger.ai.agent.DeshaGramThemeStudioActivity())
            return
        }
        if (item.id == 97) {
            applyGlassTheme("DeshaGram Glass", view)
            return
        }
        if (item.id == 98) {
            applyGlassTheme("DeshaGram Glass Dark", view)
            return
        }
        if (item.id == 99) {
            val enable = !(hideSeenPrivate && hideSeenChats && hideTyping && hideStoryRead)
            hideSeenPrivate = enable
            hideSeenChats = enable
            hideTyping = enable
            hideStoryRead = enable
            listView.adapter?.update(true)
            return
        }
        if (item.id <= 0 || item.id > ProItem.entries.size) return
        when (ProItem.entries[item.id - 1]) {
            ProItem.HIDE_SEEN_PRIVATE -> toggleBooleanSettingAndRefresh(item) { hideSeenPrivate = it }
            ProItem.HIDE_SEEN_CHATS -> toggleBooleanSettingAndRefresh(item) { hideSeenChats = it }
            ProItem.HIDE_TYPING -> toggleBooleanSettingAndRefresh(item) { hideTyping = it }
            ProItem.HIDE_STORY_READ -> toggleBooleanSettingAndRefresh(item) { hideStoryRead = it }
            ProItem.MARK_READ_AFTER_SEND -> toggleBooleanSettingAndRefresh(item) { markReadAfterSend = it }
            ProItem.HIDE_PINNED_BANNER -> {
                toggleBooleanSettingAndRefresh(item) { hidePinnedBanner = it }
                AndroidUtilities.runOnUIThread {
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, 0)
                }
            }
            ProItem.SHOW_MESSAGE_ID -> toggleBooleanSettingAndRefresh(item) { showMessageId = it }
            ProItem.ALWAYS_SHOW_PROXY -> {
                toggleBooleanSettingAndRefresh(item) { alwaysShowProxy = it }
                AndroidUtilities.runOnUIThread {
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, 0)
                }
            }
        }
    }

    private fun applyGlassTheme(name: String, from: View) {
        val info = Theme.getTheme(name) ?: return
        runCatching {
            val prefs = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Context.MODE_PRIVATE)
            prefs.edit().putString(if (info.isDark) "lastDarkTheme" else "lastDayTheme", info.key).apply()
        }
        // One official switch: saves the theme, recolors once and reveals from the tapped row.
        Theme.switchThemeWithReveal(info, false, -1, from)
        com.exteragram.messenger.ai.agent.DeshaGramPalette.showToast(context, "تم تطبيق $name ✨")
    }
}
