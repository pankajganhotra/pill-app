package dev.tvc.pill

import android.graphics.drawable.GradientDrawable
import android.widget.TextView

fun styleDrawable(t: PillTheme) = GradientDrawable().apply { setColor(t.bg); cornerRadius = 200f; setStroke(2, t.accent) }
fun stylePill(v: TextView, t: PillTheme, text: String, expanded: Boolean) {
  v.background = styleDrawable(t); v.setTextColor(t.fg); v.textSize = 14f
  v.text = if (expanded) text else ""
  if (expanded) v.setPadding(40, 14, 40, 14) else v.setPadding(60, 10, 60, 10)
  v.minWidth = if (expanded) 0 else 120 }
