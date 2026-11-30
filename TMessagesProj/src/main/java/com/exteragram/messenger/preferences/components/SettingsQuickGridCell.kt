/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.preferences.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.exteragram.messenger.ai.agent.DeshaGramPalette
import org.telegram.messenger.AndroidUtilities

// Quick-access tiles under the settings hero: quiet glass cards with one accent.
@SuppressLint("ViewConstructor")
class SettingsQuickGridCell(context: Context) : FrameLayout(context) {

    var onStudio: (() -> Unit)? = null
    var onPro: (() -> Unit)? = null
    var onAppearance: (() -> Unit)? = null
    var onChats: (() -> Unit)? = null

    init {
        setPadding(dp(16), dp(12), dp(16), 0)

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        addView(grid, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val firstRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val secondRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        grid.addView(firstRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        grid.addView(secondRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(8)
        })

        firstRow.addView(tile("✨", "استوديو الثيمات", "ثيم بالذكاء الاصطناعي") { onStudio?.invoke() },
            LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))

        firstRow.addView(tile("🛡️", "DeshaGram Pro", "خصوصية وتحكّم") { onPro?.invoke() },
            LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(8) })

        secondRow.addView(tile("🎨", "المظهر", "ثيمات وألوان وخطوط") { onAppearance?.invoke() },
            LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))

        secondRow.addView(tile("💬", "المحادثات", "سلوك الدردشة والوسائط") { onChats?.invoke() },
            LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(8) })
    }

    private fun tile(
        emoji: String,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ): LinearLayout {
        val palette = DeshaGramPalette
        val cardColor = if (palette.isDark) 0xFF1A1728.toInt() else 0xFFFFFFFF.toInt()
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            gravity = Gravity.BOTTOM
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(cardColor)
                setStroke(dp(1), palette.border)
            }
            elevation = dp(1).toFloat()
            setOnClickListener { onClick() }
        }
        val chip = TextView(context).apply {
            text = emoji
            textSize = 15f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(9).toFloat()
                setColor(withAlpha(palette.accent, 0.14f))
            }
        }
        card.addView(chip, LinearLayout.LayoutParams(dp(28), dp(28)))
        val titleView = TextView(context).apply {
            text = title
            textSize = 13f
            setTextColor(palette.textPrimary)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
        }
        card.addView(titleView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
        val subView = TextView(context).apply {
            text = subtitle
            textSize = 10.5f
            setTextColor(palette.textSecondary)
            maxLines = 1
        }
        card.addView(subView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(1)
        })
        return card
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24)

    private fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())
}
