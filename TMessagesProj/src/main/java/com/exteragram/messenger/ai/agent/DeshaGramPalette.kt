/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.Theme

object DeshaGramPalette {

    val isDark: Boolean
        get() = Theme.isCurrentThemeDark()

    // Liquid-glass themes get translucent frosted surfaces instead of flat ones.
    val isGlass: Boolean
        get() = Theme.getCurrentTheme()?.name?.contains("Glass", ignoreCase = true) == true

    val accent: Int
        get() = if (isDark) 0xFF0A84FF.toInt() else 0xFF007AFF.toInt()
    val accentDeep: Int
        get() = if (isDark) 0xFF0066CC.toInt() else 0xFF0062CC.toInt()
    val violet: Int
        get() = if (isDark) 0xFF5E5CE6.toInt() else 0xFF5856D6.toInt()
    val backgroundTop: Int
        get() = when {
            isGlass && isDark -> 0xFF000000.toInt()
            isGlass -> 0xFFF2F2F7.toInt()
            isDark -> 0xFF000000.toInt()
            else -> 0xFFF2F2F7.toInt()
        }
    val backgroundBottom: Int
        get() = when {
            isDark -> 0xFF000000.toInt()
            else -> 0xFFF2F2F7.toInt()
        }
    val surface: Int
        get() = when {
            isGlass && isDark -> 0xD91C1C1E.toInt()
            isGlass -> 0xD9FFFFFF.toInt()
            isDark -> 0xFF1C1C1E.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
    val surfaceHigh: Int
        get() = when {
            isGlass && isDark -> 0xE62C2C2E.toInt()
            isGlass -> 0xE6FFFFFF.toInt()
            isDark -> 0xFF2C2C2E.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
    val surfaceUser: Int
        get() = when {
            isGlass && isDark -> 0xE63A3A3C.toInt()
            isGlass -> 0xE6E9E9EE.toInt()
            isDark -> 0xFF3A3A3C.toInt()
            else -> 0xFFE9E9EB.toInt()
        }
    val border: Int
        get() = when {
            isDark -> 0x4D545458.toInt()
            else -> 0x293C3C43.toInt()
        }
    val textPrimary: Int
        get() = if (isDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
    val textSecondary: Int
        get() = if (isDark) 0xFF98989F.toInt() else 0xFF8A8A8E.toInt()
    val codeBackground: Int
        get() = when {
            isDark -> 0xFF1C1C1E.toInt()
            else -> 0xFFEFEFF4.toInt()
        }
    val codeText: Int
        get() = if (isDark) 0xFFF2F2F7.toInt() else 0xFF1C1C1E.toInt()
    val danger: Int
        get() = if (isDark) 0xFFFF453A.toInt() else 0xFFFF3B30.toInt()
    fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())

    fun background(): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(backgroundTop, backgroundBottom))

    fun rounded(color: Int, radius: Int, stroke: Int = 0, strokeColor: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(radius).toFloat() * 1.25f
            setColor(color)
            if (stroke > 0) setStroke(dp(stroke), strokeColor)
        }
    }

    fun showDialog(context: Context, title: String, message: String) {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(14))
            background = rounded(surface, 22, 1, border)
        }
        val titleView = TextView(context).apply {
            text = title
            textSize = 17f
            setTextColor(textPrimary)
            setTypeface(AndroidUtilities.bold())
        }
        card.addView(titleView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val messageView = TextView(context).apply {
            this.text = message
            textSize = 14f
            setTextColor(textSecondary)
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        card.addView(messageView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })

        val dialog = AlertDialog.Builder(context).setView(card).create()
        val ok = TextView(context).apply {
            text = "حسنًا"
            textSize = 14f
            setTextColor(accent)
            setTypeface(AndroidUtilities.bold())
            setPadding(dp(14), dp(10), dp(14), dp(6))
            gravity = Gravity.END
            setOnClickListener { dialog.dismiss() }
        }
        card.addView(ok, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) })
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.window?.setLayout(
                (AndroidUtilities.displaySize.x * 0.88f).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.show()
    }

    fun showToast(context: Context, text: String) {
        val view = TextView(context).apply {
            this.text = text
            textSize = 13f
            setTextColor(textPrimary)
            setPadding(dp(18), dp(11), dp(18), dp(11))
            background = rounded(surfaceHigh, 18, 1, border)
            elevation = dp(6).toFloat()
        }
        val toast = Toast(context)
        toast.duration = Toast.LENGTH_SHORT
        toast.view = view
        toast.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, dp(120))
        toast.show()
    }

    fun divider(context: Context, paddingV: Int = 8): View {
        val line = View(context)
        line.setBackgroundColor(border)
        return line
    }
}