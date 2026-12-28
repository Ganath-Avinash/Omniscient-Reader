package com.omniscientreader.reader

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.theme.inkFor

/** Colours, text sizes and small building blocks for the overlay, all taken from the reader's settings. */
class ReaderUi(val context: Context, val settings: AppSettings) {
    private val colors = inkFor(settings.theme, settings.accent)
    val ink = colors.ink.toArgb()
    val panel = colors.panel.toArgb()
    val accent = colors.accent.toArgb()
    val accentText = colors.accentText.toArgb()
    val onAccent = 0xFF1A1A1A.toInt()
    val reduced = settings.reducedMotion || !ValueAnimator.areAnimatorsEnabled()

    fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

    fun card(fill: Int, line: Int = ink) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(16).toFloat(); setStroke(dp(2), line) }

    fun text(value: CharSequence, sp: Float, bold: Boolean = false, color: Int = ink) = TextView(context).apply {
        text = value
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * settings.textScale)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    fun button(label: String, filled: Boolean = false, onClick: () -> Unit) =
        text(label, 16f, bold = true, color = if (filled) onAccent else ink).apply {
            background = card(if (filled) accent else panel); gravity = Gravity.CENTER
            minHeight = dp(48); minWidth = dp(64); setPadding(dp(12), dp(8), dp(12), dp(8))
            asButton(this, onClick)
        }

    /** Screen readers announce it as a button. */
    fun asButton(view: View, onClick: () -> Unit) {
        view.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info); info.className = "android.widget.Button"
            }
        }
        view.setOnClickListener { onClick() }
    }
}

/** A card whose middle scrolls and whose buttons always stay visible, never taller than [maxHeight]. */
@SuppressLint("ViewConstructor")
class CardFrame(context: Context, private val body: View, private val footer: View, private val maxHeight: Int, private val pad: Int) : ViewGroup(context) {
    init { addView(body); addView(footer); isClickable = true }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        val inner = MeasureSpec.makeMeasureSpec(w - 2 * pad, MeasureSpec.EXACTLY)
        footer.measure(inner, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        val limit = if (MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED) maxHeight else minOf(maxHeight, MeasureSpec.getSize(heightSpec))
        body.measure(inner, MeasureSpec.makeMeasureSpec((limit - footer.measuredHeight - 3 * pad).coerceAtLeast(0), MeasureSpec.AT_MOST))
        setMeasuredDimension(w, body.measuredHeight + footer.measuredHeight + 3 * pad)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        body.layout(pad, pad, pad + body.measuredWidth, pad + body.measuredHeight)
        val top = 2 * pad + body.measuredHeight
        footer.layout(pad, top, pad + footer.measuredWidth, top + footer.measuredHeight)
    }
}
