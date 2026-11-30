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

@SuppressLint("ViewConstructor")
class ProHeroCell(context: Context) : FrameLayout(context) {

    init {
        setPadding(dp(16), dp(10), dp(16), 0)

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(DeshaGramPalette.accent, DeshaGramPalette.accentDeep)
            ).apply { cornerRadius = dp(20).toFloat() }
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }

        val badge = TextView(context).apply {
            text = "PRO"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(0x33FFFFFF)
            }
        }

        val title = TextView(context).apply {
            text = "DeshaGram Pro"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 23f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }

        val subtitle = TextView(context).apply {
            text = "خصوصية خفية · معرّف الرسائل · تحكّم كامل بالواجهة"
            setTextColor(0xF2FFFFFF.toInt())
            textSize = 13f
            setLineSpacing(dp(2).toFloat(), 1f)
        }

        card.addView(badge, LinearLayout.LayoutParams(dp(46), dp(22)))
        card.addView(title, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })
        card.addView(subtitle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })

        addView(card, LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })
    }

    private fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())
}
