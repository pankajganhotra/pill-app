package dev.tvc.pill

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.style.ReplacementSpan
import android.view.Gravity
import android.widget.TextView

// Pill geometry (TVC-194 spec, dp): collapsed 104 x 30, expanded height 36, side padding 14, mark 8, gap 8, text 15sp.
fun styleDrawable(t: PillTheme, dp: Float) = GradientDrawable().apply {
  if (t.bg2 != null) {
    orientation = if (t.across) GradientDrawable.Orientation.LEFT_RIGHT else GradientDrawable.Orientation.TOP_BOTTOM
    colors = intArrayOf(t.bg, t.bg2)
  } else setColor(t.bg)
  cornerRadius = 100 * dp
  if (t.stroke != 0) setStroke(maxOf(1, (if (t.mono) 2 else 1) * dp.toInt()), t.stroke)
}

fun markDrawable(t: PillTheme, dp: Float): GradientDrawable? {
  if (t.mark == Mark.NONE) return null
  val s = (8 * dp).toInt()
  return GradientDrawable().apply {
    shape = if (t.mark == Mark.SQUARE) GradientDrawable.RECTANGLE else GradientDrawable.OVAL
    if (t.mark == Mark.RING) setStroke(maxOf(1, (1.5f * dp).toInt()), t.accent) else setColor(t.accent)
    setSize(s, s); setBounds(0, 0, s, s)
  }
}

/** An empty stretch in the text where the camera is. */
class Gap(private val w: Int) : ReplacementSpan() {
  override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, m: Paint.FontMetricsInt?) = w
  override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) {}
}

/** Side padding that puts the gap in the middle: the shorter side gets the difference. */
fun sidePads(left: Int, right: Int, base: Int) = maxOf(left, right).let { base + it - left to base + it - right }

/** [hole] = camera width in px to keep clear, 0 for none. */
fun stylePill(v: TextView, t: PillTheme, text: String, expanded: Boolean, size: Float = 1f, hole: Int = 0) {
  val dp = v.resources.displayMetrics.density * size
  fun px(x: Int) = (x * dp).toInt()
  v.background = styleDrawable(t, dp); v.setTextColor(t.fg); v.textSize = 15f * size
  v.typeface = if (t.mono) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.create("sans-serif-medium", Typeface.NORMAL)
  v.includeFontPadding = false; v.maxLines = 1
  val mark = markDrawable(t, dp)
  v.compoundDrawablePadding = px(8)
  if (expanded) {
    v.text = text; v.gravity = Gravity.CENTER_VERTICAL
    v.setCompoundDrawablesRelative(mark, null, null, null)
    v.minWidth = 0; v.minHeight = px(36); v.setPadding(px(14), 0, px(16), 0)
    val cut = text.indexOf(' ')
    if (hole > 0 && cut > 0) {
      val (l, r) = sidePads((if (mark != null) px(16) else 0) + v.paint.measureText(text, 0, cut).toInt(), v.paint.measureText(text, cut + 1, text.length).toInt(), px(14))
      v.text = SpannableString(text).apply { setSpan(Gap(hole + px(14)), cut, cut + 1, 0) }; v.setPaddingRelative(l, 0, r, 0)
    }
  } else {
    v.text = ""; v.gravity = Gravity.CENTER_VERTICAL or Gravity.END
    v.setCompoundDrawablesRelative(null, null, mark, null)
    v.minWidth = px(104); v.minHeight = px(30); v.setPadding(px(14), 0, px(12), 0)
  }
}
