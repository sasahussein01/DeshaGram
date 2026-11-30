/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import org.json.JSONObject
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import java.io.File

// AI theme studio: turns a short description into a real .attheme applied in-app.
object DeshaGramThemeStudio {

    data class Palette(
        val name: String,
        val dark: Boolean,
        val bg: Int,
        val surface: Int,
        val wallTop: Int,
        val wallBottom: Int,
        val inBubble: Int,
        val outBubble: Int,
        val inText: Int,
        val outText: Int,
        val accent: Int,
        val header: Int,
        val timeIn: Int,
        val timeOut: Int
    )

    private val HEX = Regex("^#?([0-9a-fA-F]{6})$")

    fun generate(description: String): Palette {
        val ai = runCatching { askModel(description) }.getOrNull()
        return ai ?: fallback(description)
    }

    private fun askModel(description: String): Palette? {
        val system = "You are a Telegram theme designer. Reply with ONE JSON object only, no prose. " +
                "Keys: name (short English slug), dark (true/false), bg, surface, wallTop, wallBottom, inBubble, outBubble, " +
                "inText, outText, accent, header, timeIn, timeOut. All colors must be #RRGGBB. " +
                "Keep bubbles readable: contrast ratio at least 4.5 for text on bubbles."
        val raw = DeshaGramQuickAi.ask(system, "Theme description: $description") ?: return null
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { parse(JSONObject(raw.substring(start, end + 1)), description) }.getOrNull()
    }

    private fun parse(json: JSONObject, description: String): Palette {
        val dark = json.optBoolean("dark", false)
        return Palette(
            name = json.optString("name", "ai").take(24).ifBlank { "ai" },
            dark = dark,
            bg = color(json.optString("bg"), if (dark) 0xFF0E1015.toInt() else 0xFFFFFFFF.toInt()),
            surface = color(json.optString("surface"), if (dark) 0xFF161922.toInt() else 0xFFF4F6FA.toInt()),
            wallTop = color(json.optString("wallTop"), if (dark) 0xFF10121A.toInt() else 0xFFEAF0F8.toInt()),
            wallBottom = color(json.optString("wallBottom"), if (dark) 0xFF171A24.toInt() else 0xFFF7FAFF.toInt()),
            inBubble = color(json.optString("inBubble"), if (dark) 0xFF1E222D.toInt() else 0xFFFFFFFF.toInt()),
            outBubble = color(json.optString("outBubble"), 0xFF3B57D6.toInt()),
            inText = color(json.optString("inText"), if (dark) 0xFFECEDF2.toInt() else 0xFF15171D.toInt()),
            outText = color(json.optString("outText"), 0xFFFFFFFF.toInt()),
            accent = color(json.optString("accent"), 0xFF3B57D6.toInt()),
            header = color(json.optString("header"), if (dark) 0xFF0E1015.toInt() else 0xFFFFFFFF.toInt()),
            timeIn = color(json.optString("timeIn"), if (dark) 0xFF8A90A0.toInt() else 0xFF6B7280.toInt()),
            timeOut = color(json.optString("timeOut"), 0xFFDCE3FF.toInt())
        )
    }

    private fun color(raw: String, fallback: Int): Int {
        val m = HEX.find(raw.trim()) ?: return fallback
        return (0xFF000000.toInt()) or m.groupValues[1].toInt(16)
    }

    // Works offline: keyword-driven palettes so the feature never dead-ends.
    private fun fallback(text: String): Palette {
        val t = text.lowercase()
        fun hit(vararg keys: String) = keys.any { t.contains(it) }
        return when {
            hit("غروب", "sunset", "برتقالي", "orange") -> Palette(
                "sunset", false, 0xFFFFF7EF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD9B0.toInt(), 0xFFFFB88C.toInt(),
                0xFFFFF3E8.toInt(), 0xFFFF8A5B.toInt(), 0xFF3A2418.toInt(), 0xFFFFFFFF.toInt(),
                0xFFFF7A45.toInt(), 0xFFFFE8D6.toInt(), 0xFF8A5A3C.toInt(), 0xFFFFE3D3.toInt()
            )
            hit("ليل", "بنفسجي", "violet", "purple", "night", "داكن", "dark") -> Palette(
                "violet", true, 0xFF0B0912.toInt(), 0xFF151022.toInt(), 0xFF120E1F.toInt(), 0xFF1B1430.toInt(),
                0xFF1D1830.toInt(), 0xFF5B3FD6.toInt(), 0xFFEDE9FF.toInt(), 0xFFFFFFFF.toInt(),
                0xFF8B5CF6.toInt(), 0xFF120E1F.toInt(), 0xFF8F87A8.toInt(), 0xFFE4DFFF.toInt()
            )
            hit("محيط", "فيروزي", "teal", "ocean", " blue", "أزرق", "azraq") -> Palette(
                "ocean", true, 0xFF06121A.toInt(), 0xFF0C1B26.toInt(), 0xFF08151F.toInt(), 0xFF0E2230.toInt(),
                0xFF102633.toInt(), 0xFF0E7490.toInt(), 0xFFE6F7FB.toInt(), 0xFFFFFFFF.toInt(),
                0xFF22D3EE.toInt(), 0xFF08151F.toInt(), 0xFF7FA6B5.toInt(), 0xFFD8F6FD.toInt()
            )
            hit("وردي", "pink", "rose") -> Palette(
                "rose", false, 0xFFFFF5F7.toInt(), 0xFFFFFFFF.toInt(), 0xFFFBD3DD.toInt(), 0xFFF8B8C8.toInt(),
                0xFFFFF0F3.toInt(), 0xFFE64A72.toInt(), 0xFF3B1B24.toInt(), 0xFFFFFFFF.toInt(),
                0xFFE64A72.toInt(), 0xFFFFE3EA.toInt(), 0xFF9B5C6B.toInt(), 0xFFFFDCE5.toInt()
            )
            hit("أخضر", "green", "nature", "طبيعة") -> Palette(
                "forest", true, 0xFF0A120D.toInt(), 0xFF121C15.toInt(), 0xFF0C1710.toInt(), 0xFF14241A.toInt(),
                0xFF18271E.toInt(), 0xFF2E7D4F.toInt(), 0xFFE9F7EE.toInt(), 0xFFFFFFFF.toInt(),
                0xFF4ADE80.toInt(), 0xFF0C1710.toInt(), 0xFF86A693.toInt(), 0xFFDAF7E5.toInt()
            )
            hit("ذهبي", "gold", "فخم", "luxury") -> Palette(
                "velvet", true, 0xFF120C10.toInt(), 0xFF1D141A.toInt(), 0xFF150D12.toInt(), 0xFF231820.toInt(),
                0xFF241A21.toInt(), 0xFF6B4A1F.toInt(), 0xFFF6EFE6.toInt(), 0xFFFFFFFF.toInt(),
                0xFFE3B872.toInt(), 0xFF150D12.toInt(), 0xFFA08A72.toInt(), 0xFFF3E3CB.toInt()
            )
            else -> Palette(
                "cloud", false, 0xFFF7F9FC.toInt(), 0xFFFFFFFF.toInt(), 0xFFE9EFF9.toInt(), 0xFFF2F7FE.toInt(),
                0xFFFFFFFF.toInt(), 0xFF3B57D6.toInt(), 0xFF15171D.toInt(), 0xFFFFFFFF.toInt(),
                0xFF3B57D6.toInt(), 0xFFFFFFFF.toInt(), 0xFF6B7280.toInt(), 0xFFDCE3FF.toInt()
            )
        }
    }

    fun buildThemeFile(p: Palette): File {
        val base = if (p.dark) "night.attheme" else "day.attheme"
        val out = File(ApplicationLoader.getFilesDirFixed(), "desha_ai_${System.currentTimeMillis()}.attheme")
        val sb = StringBuilder()
        runCatching { ApplicationLoader.applicationContext.assets.open(base).bufferedReader().use { sb.append(it.readText()) } }
        fun hex(c: Int) = String.format("#%08X", c)
        fun put(key: String, c: Int) { sb.append('\n').append(key).append('=').append(hex(c)) }
        put("windowBackgroundWhite", p.bg)
        put("windowBackgroundGray", p.surface)
        put("actionBarDefault", p.header)
        put("actionBarDefaultIcon", p.accent)
        put("actionBarDefaultTitle", p.inText)
        put("actionBarDefaultSubtitle", p.timeIn)
        put("actionBarDefaultSearch", p.inText)
        put("actionBarDefaultSearchPlaceholder", p.timeIn)
        put("actionBarDefaultSelector", blend(p.accent, p.header))
        put("chat_wallpaper", p.wallTop)
        put("chat_wallpaper_gradient_to", p.wallBottom)
        put("key_chat_wallpaper_gradient_to2", blend(p.wallTop, p.wallBottom))
        put("key_chat_wallpaper_gradient_to3", p.wallBottom)
        put("chat_inBubble", p.inBubble)
        put("chat_inBubbleSelected", blend(p.inBubble, p.accent))
        put("chat_outBubble", p.outBubble)
        put("chat_outBubbleSelected", blend(p.outBubble, p.accent))
        put("chat_messageTextIn", p.inText)
        put("chat_messageTextOut", p.outText)
        put("chat_messageLinkIn", p.accent)
        put("chat_messageLinkOut", p.outText)
        put("chat_inTimeText", p.timeIn)
        put("chat_outTimeText", p.timeOut)
        put("chat_mediaTimeText", 0xFFFFFFFF.toInt())
        put("chat_serviceText", p.timeIn)
        put("chat_serviceLink", p.accent)
        put("chat_messagePanelBackground", p.header)
        put("chat_messagePanelText", p.inText)
        put("chat_messagePanelHint", p.timeIn)
        put("chat_messagePanelSend", p.accent)
        put("chat_inFileNameText", p.inText)
        put("chat_outFileNameText", p.outText)
        put("chat_inFileInfoText", p.timeIn)
        put("chat_outFileInfoText", p.timeOut)
        put("chat_inFileProgress", p.accent)
        put("chat_outFileProgress", p.outText)
        put("switchTrackBlue", p.accent)
        put("switchTrackBlueChecked", p.accent)
        put("dialogButton", p.accent)
        put("link_text", p.accent)
        put("chats_unreadCounter", p.accent)
        put("chats_nameMessage", p.timeIn)
        put("chats_message", p.timeIn)
        put("windowBackgroundWhiteBlackText", p.inText)
        put("windowBackgroundWhiteGrayText", p.timeIn)
        put("windowBackgroundWhiteBlueHeader", p.accent)
        put("windowBackgroundWhiteValueText", p.accent)
        runCatching { out.writeText(sb.toString()) }.onFailure { FileLog.e(it) }
        return out
    }

    private fun blend(a: Int, b: Int): Int {
        fun ch(a: Int, s: Int) = (a shr s) and 0xFF
        val r = (ch(a, 16) + ch(b, 16)) / 2
        val g = (ch(a, 8) + ch(b, 8)) / 2
        val bl = (ch(a, 0) + ch(b, 0)) / 2
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }
}
