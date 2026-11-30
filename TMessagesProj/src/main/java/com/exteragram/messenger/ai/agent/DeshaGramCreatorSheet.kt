/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.ui.ActionBar.BaseFragment
import java.io.File
import java.io.FileOutputStream

// AI assistant for the "new channel / new group" screens: proposes a professional
// name and description from a short brief and can render a ready avatar image.
object DeshaGramCreatorSheet {

    interface Callback {
        fun onApply(name: String, bio: String)
    }

    private val SYSTEM = """
        أنت خبير تسمية وهوية علامات على تيليجرام. تُعطى وصفًا قصيرًا لقناة أو مجموعة، فتقترح:
        - اسمًا عربيًا احترافيًا وجذابًا (بين 3 و5 كلمات، بدون رموز غريبة أو إيموجي داخل الاسم).
        - وصفًا تسويقيًا من سطرين يوضح القيمة للقارئ (حد أقصى 110 حرفًا).
        - إيموجي واحد يصلح كأيقونة للصورة الرمزية.
        أجب حصريًا بكائن JSON بالشكل: {"name":"...","bio":"...","emoji":"🚀"} بدون أي نص آخر.
    """.trimIndent()

    private val categories = listOf(
        "تقنية وذكاء اصطناعي",
        "أخبار وتحليلات",
        "تعليم ومهارات",
        "أعمال وتسويق",
        "ترفيه وثقافة",
        "رياضة ولياقة"
    )

    fun show(fragment: BaseFragment, isChannel: Boolean, callback: Callback) {
        val context = fragment.parentActivity ?: fragment.context ?: return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(12))
            background = DeshaGramPalette.rounded(DeshaGramPalette.surface, 24, 1, DeshaGramPalette.border)
        }

        val title = TextView(context).apply {
            text = if (isChannel) "✦ مساعد إنشاء القناة" else "✦ مساعد إنشاء المجموعة"
            textSize = 18f
            setTextColor(DeshaGramPalette.textPrimary)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        card.addView(title)

        val subtitleView = TextView(context).apply {
            text = "اكتب فكرة موجزة عن المحتوى، وسأقترح اسمًا ووصفًا احترافيًا وصورة جاهزة."
            textSize = 12.5f
            setTextColor(DeshaGramPalette.textSecondary)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        card.addView(subtitleView, linearParams(top = 6))

        val brief = EditText(context).apply {
            hint = "مثال: قناة عن أخبار الذكاء الاصطناعي وتطبيقاته اليومية"
            textSize = 14.5f
            minLines = 2
            maxLines = 4
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setTextColor(DeshaGramPalette.textPrimary)
            setHintTextColor(DeshaGramPalette.textSecondary)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 14, 1, DeshaGramPalette.border)
        }
        card.addView(brief, linearParams(top = 12))

        val chipsWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val chipsRow1 = LinearLayout(context)
        val chipsRow2 = LinearLayout(context)
        chipsRow1.gravity = Gravity.CENTER_VERTICAL
        chipsRow2.gravity = Gravity.CENTER_VERTICAL
        chipsWrap.addView(chipsRow1)
        chipsWrap.addView(chipsRow2, linearParams(top = 8))
        categories.forEachIndexed { index, label ->
            val chip = TextView(context).apply {
                text = label
                textSize = 11.5f
                setTextColor(DeshaGramPalette.textSecondary)
                setPadding(dp(11), dp(6), dp(11), dp(6))
                background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 14, 1, DeshaGramPalette.border)
                setOnClickListener {
                    brief.setText("$label: محتوى منوع ومتجدد")
                    brief.setSelection(brief.text.length)
                }
            }
            val row = if (index < 3) chipsRow1 else chipsRow2
            row.addView(chip, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = dp(8) })
        }
        card.addView(chipsWrap, linearParams(top = 10))

        val status = TextView(context).apply {
            textSize = 12f
            setTextColor(DeshaGramPalette.textSecondary)
            visibility = View.GONE
        }
        card.addView(status, linearParams(top = 10))

        val resultCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 16, 1, DeshaGramPalette.border)
        }
        val resultName = TextView(context).apply {
            textSize = 16f
            setTextColor(DeshaGramPalette.textPrimary)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        val resultBio = TextView(context).apply {
            textSize = 12.5f
            setTextColor(DeshaGramPalette.textSecondary)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        resultCard.addView(resultName)
        resultCard.addView(resultBio, linearParams(top = 4))
        card.addView(resultCard, linearParams(top = 12))

        val imagePreview = ImageView(context).apply {
            visibility = View.GONE
        }
        card.addView(imagePreview, LinearLayout.LayoutParams(dp(96), dp(96)).apply {
            topMargin = dp(12)
            gravity = Gravity.CENTER_HORIZONTAL
        })

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val generate = TextView(context).apply {
            text = "✦ اقترح"
            textSize = 13f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(11), dp(16), dp(11))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(
                DeshaGramPalette.accent,
                DeshaGramPalette.violet
            )).apply { cornerRadius = dp(16).toFloat() }
        }
        val avatarButton = TextView(context).apply {
            text = "🖼 صورة"
            textSize = 13f
            setTextColor(DeshaGramPalette.textPrimary)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 16, 1, DeshaGramPalette.border)
        }
        actions.addView(generate, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(avatarButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { leftMargin = dp(8) })
        card.addView(actions, linearParams(top = 14))

        val applyButton = TextView(context).apply {
            text = if (isChannel) "استخدم الاسم والوصف" else "استخدم الاسم"
            textSize = 13.5f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(DeshaGramPalette.accent)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(4))
            visibility = View.GONE
        }
        card.addView(applyButton)

        val scroll = ScrollView(context)
        scroll.addView(card)

        val dialog = AlertDialog.Builder(context).create()
        dialog.setView(scroll)
        dialog.setCanceledOnTouchOutside(true)

        var proposedName = ""
        var proposedBio = ""
        var proposedEmoji = "✦"

        fun setLoading(loading: Boolean) {
            status.visibility = if (loading) View.VISIBLE else View.GONE
            status.text = "أفكر في أفضل اسم…"
            generate.isEnabled = !loading
            generate.alpha = if (loading) 0.5f else 1f
        }

        fun applyResult(name: String, bio: String, emoji: String) {
            proposedName = name
            proposedBio = bio
            proposedEmoji = emoji.ifBlank { "✦" }
            resultName.text = proposedName
            resultBio.text = proposedBio
            resultCard.visibility = View.VISIBLE
            applyButton.visibility = View.VISIBLE
            status.visibility = View.GONE
        }

        fun parse(raw: String) {
            try {
                val start = raw.indexOf('{')
                val end = raw.lastIndexOf('}')
                if (start >= 0 && end > start) {
                    val json = JSONObject(raw.substring(start, end + 1))
                    applyResult(
                        json.optString("name").trim(),
                        json.optString("bio").trim(),
                        json.optString("emoji").trim()
                    )
                    return
                }
            } catch (e: Exception) {
                FileLog.e(e)
            }
            val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val name = lines.firstOrNull()?.removePrefix("-")?.trim().orEmpty()
            val bio = lines.drop(1).joinToString(" ").take(140)
            if (name.isNotEmpty()) applyResult(name, bio, "✦") else {
                status.visibility = View.VISIBLE
                status.text = "تعذر فهم الاقتراح، جرّب مرة أخرى."
            }
        }

        fun generateNow() {
            val idea = brief.text.toString().trim()
            if (idea.isEmpty()) {
                brief.requestFocus()
                brief.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                return
            }
            setLoading(true)
            Thread {
                val reply = DeshaGramQuickAi.ask(
                    SYSTEM,
                    "فكرة ${if (isChannel) "القناة" else "المجموعة"}: $idea"
                )
                AndroidUtilities.runOnUIThread {
                    setLoading(false)
                    if (reply.isNullOrBlank()) {
                        status.visibility = View.VISIBLE
                        status.text = "تعذّر الاتصال بالمزوّد، تحقق من الإنترنت."
                    } else {
                        parse(reply)
                    }
                }
            }.start()
        }

        generate.setOnClickListener { generateNow() }
        brief.setOnEditorActionListener { _, _, _ -> generateNow(); false }

        avatarButton.setOnClickListener {
            if (proposedName.isEmpty()) {
                status.visibility = View.VISIBLE
                status.text = "اقترح اسمًا أولًا ثم أنشئ الصورة."
                return@setOnClickListener
            }
            val bitmap = renderAvatar(proposedName, proposedEmoji)
            imagePreview.setImageBitmap(bitmap)
            imagePreview.visibility = View.VISIBLE
            val path = saveAvatar(bitmap, proposedName)
            AndroidUtilities.addToClipboard(path)
            DeshaGramPalette.showToast(context, "حُفظت الصورة وتم نسخ مسارها 📋")
        }

        applyButton.setOnClickListener {
            callback.onApply(proposedName, proposedBio)
            dialog.dismiss()
        }

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.window?.setLayout(
                (AndroidUtilities.displaySize.x * 0.92f).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dialog.show()
    }

    private fun renderAvatar(name: String, emoji: String): Bitmap {
        val size = 640
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            DeshaGramPalette.accent, DeshaGramPalette.violet, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.isFakeBoldText = true
        val glyph = if (emoji.isNotBlank() && emoji != "✦") emoji else name.trim().firstOrNull()?.toString().orEmpty()
        paint.textSize = if (glyph.length <= 2) size * 0.42f else size * 0.30f
        val metrics = paint.fontMetrics
        val baseline = size / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(glyph.ifEmpty { "✦" }, size / 2f, baseline, paint)
        return bitmap
    }

    private fun saveAvatar(bitmap: Bitmap, name: String): String {
        return try {
            val dir = File(AndroidUtilities.getCacheDir(), "creator")
            dir.mkdirs()
            val safe = name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(40).ifEmpty { "deshagram" }
            val file = File(dir, "avatar_$safe.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        } catch (e: Exception) {
            FileLog.e(e)
            ""
        }
    }

    private fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())

    private fun linearParams(top: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }
}