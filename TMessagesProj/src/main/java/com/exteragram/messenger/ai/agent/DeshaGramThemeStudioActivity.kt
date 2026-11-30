/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeshaGramThemeStudioActivity : BaseFragment() {

    private var generatedPalette: DeshaGramThemeStudio.Palette? = null
    private var generatedFile: File? = null
    private var busy = false

    private lateinit var input: EditText
    private lateinit var generateButton: TextView
    private lateinit var applyButton: TextView
    private lateinit var previewCard: LinearLayout
    private lateinit var previewName: TextView
    private lateinit var previewBadge: TextView
    private lateinit var swatchRow: LinearLayout
    private lateinit var hexRow: LinearLayout
    private lateinit var miniChat: FrameLayout

    private fun dp(value: Int): Int = AndroidUtilities.dp(value.toFloat())

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("✨ صانع الثيمات الذكي")
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefault))
        actionBar.setTitleColor(Theme.getColor(Theme.key_actionBarDefaultTitle))
        actionBar.setItemsColor(Theme.getColor(Theme.key_actionBarDefaultIcon), false)
        actionBar.setItemsBackgroundColor(Theme.getColor(Theme.key_actionBarDefaultSelector), false)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val root = FrameLayout(context)
        root.background = DeshaGramPalette.background()

        val scroll = ScrollView(context)
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.clipToPadding = false
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))

        val content = LinearLayout(context)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(16), dp(10), dp(16), dp(28))
        scroll.addView(content, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP))

        content.addView(buildHero(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val label = TextView(context).apply {
            text = "اوصف المزاج أو الألوان… أي فكرة"
            textSize = 14f
            setTextColor(DeshaGramPalette.textPrimary)
            setTypeface(AndroidUtilities.bold())
        }
        content.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(18)
            bottomMargin = dp(8)
        })

        input = EditText(context).apply {
            hint = "مثال: ليل بنفسجي هادئ مع لمسة نيون فيروزية، أو غروب برتقالي دافئ للدردشة"
            setHintTextColor(DeshaGramPalette.textSecondary)
            setTextColor(DeshaGramPalette.textPrimary)
            textSize = 15f
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = DeshaGramPalette.rounded(DeshaGramPalette.surface, 18, 1, DeshaGramPalette.border)
        }
        content.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        content.addView(buildChips(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        generateButton = TextView(context).apply {
            text = "✨ أنشئ الثيم الآن"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(AndroidUtilities.bold())
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(DeshaGramPalette.accent, DeshaGramPalette.accentDeep)
            ).apply { cornerRadius = dp(18).toFloat() }
            elevation = dp(4).toFloat()
            setOnClickListener { generate(context) }
        }
        content.addView(generateButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(16)
        })

        previewCard = LinearLayout(context)
        previewCard.orientation = LinearLayout.VERTICAL
        previewCard.setPadding(dp(16), dp(16), dp(16), dp(16))
        previewCard.background = DeshaGramPalette.rounded(DeshaGramPalette.surface, 22, 1, DeshaGramPalette.border)
        previewCard.visibility = View.GONE
        content.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(18)
        })

        val headerRow = LinearLayout(context)
        headerRow.orientation = LinearLayout.HORIZONTAL
        headerRow.gravity = Gravity.CENTER_VERTICAL
        previewName = TextView(context).apply {
            textSize = 17f
            setTextColor(DeshaGramPalette.textPrimary)
            setTypeface(AndroidUtilities.bold())
        }
        headerRow.addView(previewName, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f))
        previewBadge = TextView(context).apply {
            textSize = 11f
            setTypeface(AndroidUtilities.bold())
            gravity = Gravity.CENTER
            setPadding(dp(9), dp(4), dp(9), dp(4))
            setTextColor(Color.WHITE)
            background = DeshaGramPalette.rounded(DeshaGramPalette.accent, 10)
        }
        headerRow.addView(previewBadge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        previewCard.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        swatchRow = LinearLayout(context)
        swatchRow.orientation = LinearLayout.HORIZONTAL
        previewCard.addView(swatchRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })

        hexRow = LinearLayout(context)
        hexRow.orientation = LinearLayout.HORIZONTAL
        previewCard.addView(hexRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })

        miniChat = FrameLayout(context)
        previewCard.addView(miniChat, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, dp(170)).apply {
            topMargin = dp(14)
        })

        applyButton = TextView(context).apply {
            text = "تطبيق الثيم على التطبيق"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(DeshaGramPalette.accent)
            setTypeface(AndroidUtilities.bold())
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = DeshaGramPalette.rounded(Color.TRANSPARENT, 18, 2, DeshaGramPalette.accent)
            setOnClickListener { applyTheme() }
        }
        content.addView(applyButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(12)
            bottomMargin = dp(8)
        })
        applyButton.visibility = View.GONE

        val footnote = TextView(context).apply {
            text = "الثيم يولَّد من ذكاء اصطناعي فوق ثيمي الفاتح والداكن، ثم يُضاف إلى قائمة ثيماتك ويمكن حذفه متى شئت. بلا إنترنت؟ سنستخدم وصفًا محليًا ذكيًا."
            textSize = 12f
            setTextColor(DeshaGramPalette.textSecondary)
            setLineSpacing(dp(3).toFloat(), 1f)
            gravity = Gravity.CENTER
        }
        content.addView(footnote, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        return root
    }

    private fun buildHero(context: Context): View {
        val hero = LinearLayout(context)
        hero.orientation = LinearLayout.VERTICAL
        hero.setPadding(dp(18), dp(18), dp(18), dp(18))
        hero.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(DeshaGramPalette.accent, DeshaGramPalette.accentDeep)
        ).apply { cornerRadius = dp(24).toFloat() }
        hero.elevation = dp(6).toFloat()

        val title = TextView(context).apply {
            text = "🎨 استوديو الثيمات"
            textSize = 21f
            setTextColor(Color.WHITE)
            setTypeface(AndroidUtilities.bold())
        }
        hero.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val sub = TextView(context).apply {
            text = "اكتب أي مزاج أو ألوان تحبها، وسنبني لك ثيمًا كاملًا على ذوقك: خلفية، فقاعات، شريط علوي، أزرار، وألوان نصوص متناسقة — معاينة مباشرة ثم تطبيق بضغطة."
            textSize = 13f
            setTextColor(0xFFF4F7FF.toInt())
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        hero.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
        return hero
    }

    private fun buildChips(context: Context): View {
        val scroll = HorizontalScrollView(context)
        scroll.isHorizontalScrollBarEnabled = false
        scroll.clipToPadding = false
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(0, 0, 0, 0)
        scroll.addView(row, FrameLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        val presets = listOf(
            "🌅 غروب برتقالي دافئ",
            "🌙 ليل بنفسجي بهالة نيون",
            "🌊 محيط فيروزي عميق",
            "🌹 وردي ناعم فاتح",
            "🌲 غابة خضراء داكنة",
            "💎 أزرق ملكي فخم"
        )
        for (preset in presets) {
            val chip = TextView(context).apply {
                text = preset
                textSize = 12.5f
                setTextColor(DeshaGramPalette.textPrimary)
                setPadding(dp(13), dp(8), dp(13), dp(8))
                background = DeshaGramPalette.rounded(DeshaGramPalette.surfaceHigh, 15, 1, DeshaGramPalette.border)
                setOnClickListener { input.setText(preset.substringAfter(' ')) }
            }
            row.addView(chip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT).apply {
                rightMargin = dp(8)
            })
        }
        return scroll
    }

    private fun generate(context: Context) {
        if (busy) return
        val description = input.text.toString().trim()
        if (description.length < 3) {
            DeshaGramPalette.showToast(context, "اكتب وصفًا قصيرًا للثيم أولًا")
            return
        }
        busy = true
        generateButton.text = "🎨 يبدع الآن…"
        generateButton.alpha = 0.75f
        applyButton.visibility = View.GONE
        Thread {
            try {
                val palette = DeshaGramThemeStudio.generate(description)
                val file = DeshaGramThemeStudio.buildThemeFile(palette)
                AndroidUtilities.runOnUIThread {
                    busy = false
                    generatedPalette = palette
                    generatedFile = file
                    renderPreview(palette)
                    generateButton.text = "🔁 أنشئ نسخة أخرى"
                    generateButton.alpha = 1f
                    applyButton.visibility = View.VISIBLE
                }
            } catch (e: Throwable) {
                FileLog.e(e)
                AndroidUtilities.runOnUIThread {
                    busy = false
                    generateButton.text = "✨ أنشئ الثيم الآن"
                    generateButton.alpha = 1f
                    DeshaGramPalette.showToast(context, "تعذّر توليد الثيم، جرّب وصفًا آخر")
                }
            }
        }.start()
    }

    private fun renderPreview(p: DeshaGramThemeStudio.Palette) {
        previewName.text = "DeshaGram AI · ${p.name}"
        previewBadge.text = if (p.dark) "داكن" else "فاتح"
        previewBadge.background = DeshaGramPalette.rounded(if (p.dark) 0xFF111827.toInt() else p.accent, 10)
        previewBadge.setTextColor(if (p.dark) 0xFFECEDF2.toInt() else Color.WHITE)

        val swatches = listOf(p.bg, p.surface, p.inBubble, p.outBubble, p.accent, p.wallBottom)
        val hexes = listOf("#${hex(p.bg)}", "#${hex(p.surface)}", "#${hex(p.inBubble)}", "#${hex(p.outBubble)}", "#${hex(p.accent)}", "#${hex(p.wallBottom)}")

        swatchRow.removeAllViews()
        hexRow.removeAllViews()
        for (i in swatches.indices) {
            val dot = View(context)
            dot.background = DeshaGramPalette.rounded(swatches[i], 12, 1, 0x33000000)
            swatchRow.addView(dot, LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                if (i > 0) marginStart = dp(8)
            })
            val hexView = TextView(context).apply {
                text = hexes[i]
                textSize = 8.5f
                gravity = Gravity.CENTER
                setTextColor(DeshaGramPalette.textSecondary)
                setTypeface(android.graphics.Typeface.MONOSPACE)
            }
            hexRow.addView(hexView, LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f).apply {
                if (i > 0) marginStart = dp(8)
            })
        }

        miniChat.removeAllViews()
        miniChat.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(p.wallTop, p.wallBottom)
        ).apply { cornerRadius = dp(16).toFloat() }
        miniChat.setPadding(dp(10), dp(10), dp(10), dp(10))

        fun bubble(text: String, time: String, incoming: Boolean): View {
            val bubbleWrap = LinearLayout(context)
            bubbleWrap.orientation = LinearLayout.VERTICAL
            bubbleWrap.gravity = if (incoming) Gravity.START else Gravity.END
            bubbleWrap.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (incoming) p.inBubble else p.outBubble)
            }
            bubbleWrap.setPadding(dp(11), dp(7), dp(11), dp(5))
            val body = TextView(context).apply {
                this.text = text
                textSize = 13f
                setTextColor(if (incoming) p.inText else p.outText)
            }
            bubbleWrap.addView(body)
            val timeView = TextView(context).apply {
                this.text = time
                textSize = 10f
                gravity = Gravity.END
                setTextColor(if (incoming) p.timeIn else p.timeOut)
            }
            bubbleWrap.addView(timeView)
            return bubbleWrap
        }

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        miniChat.addView(column, FrameLayout.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT))
        column.addView(bubble("أهلًا! كيف يبدو الثيم؟", "12:30", true), LinearLayout.LayoutParams(
            LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        column.addView(bubble("يبدو رائعًا ✨ سأطبّقه الآن.", "12:31", false), LinearLayout.LayoutParams(
            LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT
        ).apply {
            topMargin = dp(6)
            gravity = Gravity.END
        })

        previewCard.visibility = View.VISIBLE
    }

    private fun hex(c: Int): String = String.format(Locale.US, "%06X", c and 0xFFFFFF)

    private fun applyTheme() {
        val palette = generatedPalette ?: return
        val file = generatedFile ?: return
        val stamp = SimpleDateFormat("HHmm", Locale.US).format(Date())
        val name = "DeshaGram AI ${palette.name} $stamp"
        try {
            val info = Theme.applyThemeFile(file, name, null, false)
            if (info == null) {
                DeshaGramPalette.showToast(context, "تعذّر تطبيق الثيم")
                return
            }
            DeshaGramPalette.showToast(context, "تم تطبيق الثيم وإضافته إلى ثيماتك ✓")
            finishFragment()
        } catch (e: Throwable) {
            FileLog.e(e)
            DeshaGramPalette.showToast(context, "تعذّر تطبيق الثيم")
        }
    }

    override fun onFragmentDestroy() {
        super.onFragmentDestroy()
        generatedFile = null
    }
}
