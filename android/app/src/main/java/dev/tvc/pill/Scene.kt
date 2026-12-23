package dev.tvc.pill

import android.content.Context
import android.graphics.*
import android.view.View

/** The landscape behind the pill: sky [top] to [low], a sun or moon, three ridges, then [ground] for the rest of the page. */
class Scene(val top: Int, val low: Int, val sun: Int, val far: Int, val mid: Int, val near: Int, val ground: Int)

private fun c(v: Long) = v.toInt()
private val SCENES = mapOf(
  "obsidian" to Scene(c(0xFF2A2F70), c(0xFFF2A677), c(0xFFFFE3B8), c(0xFF9A5C83), c(0xFF5F3C74), c(0xFF3A2759), c(0xFF241A40)),
  "chai" to Scene(c(0xFF9A4A1E), c(0xFFF8CE86), c(0xFFFFF1C9), c(0xFFC97B3C), c(0xFF8E4A1F), c(0xFF5C2C12), c(0xFF3B1B0B)),
  "monsoon" to Scene(c(0xFF0C4357), c(0xFFA6DDDD), c(0xFFF0FFFB), c(0xFF4F9EA6), c(0xFF256F7C), c(0xFF124B59), c(0xFF0A303B)),
  "mint" to Scene(c(0xFF0E6A5A), c(0xFFD3F7DF), c(0xFFFFFFF0), c(0xFF62BD9A), c(0xFF2F8C72), c(0xFF175F4F), c(0xFF0B3C34)),
  "gulal" to Scene(c(0xFF7B1671), c(0xFFFFA658), c(0xFFFFE680), c(0xFFDD4478), c(0xFFA82470), c(0xFF6F1759), c(0xFF45103F)),
  "arcade" to Scene(c(0xFF1C1058), c(0xFFFF5B94), c(0xFFFFD84A), c(0xFF9A2FA6), c(0xFF5D1F93), c(0xFF38156D), c(0xFF1F0C48)),
)
fun sceneOf(t: PillTheme) = SCENES.getValue(t.id)

/** Halfway colours, so one theme's weather turns into the next. */
fun blend(a: Scene, b: Scene, f: Float): Scene {
  fun m(x: Int, y: Int) = Color.rgb((Color.red(x) + (Color.red(y) - Color.red(x)) * f).toInt(), (Color.green(x) + (Color.green(y) - Color.green(x)) * f).toInt(), (Color.blue(x) + (Color.blue(y) - Color.blue(x)) * f).toInt())
  return Scene(m(a.top, b.top), m(a.low, b.low), m(a.sun, b.sun), m(a.far, b.far), m(a.mid, b.mid), m(a.near, b.near), m(a.ground, b.ground))
}

class SceneView(ctx: Context) : View(ctx) {
  var scene = sceneOf(DEFAULT_THEME); set(v) { field = v; shade(); invalidate() }
  private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG); private val path = Path()
  private var sky: Shader? = null; private var halo: Shader? = null
  init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
  override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = shade()

  private fun shade() { if (width == 0) return; val w = width.toFloat(); val h = height.toFloat()
    sky = LinearGradient(0f, 0f, 0f, h * .74f, scene.top, scene.low, Shader.TileMode.CLAMP)
    halo = RadialGradient(w * .5f, h * .56f, w * .62f, (scene.sun and 0xFFFFFF) or (0xB0 shl 24), scene.sun and 0xFFFFFF, Shader.TileMode.CLAMP) }

  override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat()
    p.shader = sky; cv.drawRect(0f, 0f, w, h, p); p.shader = halo; cv.drawCircle(w * .5f, h * .56f, w * .62f, p); p.shader = null
    p.color = scene.sun; cv.drawCircle(w * .5f, h * .56f, w * .155f, p)
    ridge(cv, scene.far, h * .62f, h * .070f, .2f); ridge(cv, scene.mid, h * .72f, h * .085f, .62f); ridge(cv, scene.near, h * .82f, h * .080f, .05f); ridge(cv, scene.ground, h * .93f, h * .050f, .45f) }

  private fun ridge(cv: Canvas, color: Int, y: Float, a: Float, phase: Float) { val w = width.toFloat(); val s = w * .5f; var x = -s * 2 * phase
    path.rewind(); path.moveTo(x, y); while (x < w) { path.cubicTo(x + s * .4f, y - a, x + s * .6f, y - a, x + s, y); path.cubicTo(x + s * 1.4f, y + a * .7f, x + s * 1.6f, y + a * .7f, x + s * 2, y); x += s * 2 }
    path.lineTo(w, height.toFloat()); path.lineTo(0f, height.toFloat()); path.close(); p.color = color; cv.drawPath(path, p) }
}

/** One theme as a two-part capsule: its colours on top, its landscape below. */
class CapsuleView(ctx: Context, private val t: PillTheme) : View(ctx) {
  var picked = false; set(v) { field = v; isSelected = v; invalidate() }
  var locked = false; set(v) { field = v; invalidate() }
  private val d = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
  private val clip = Path(); private val r = RectF(); private val s = sceneOf(t)
  override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((92 * d).toInt(), (176 * d).toInt())
  override fun onDraw(cv: Canvas) { val i = 7 * d; r.set(i, i, width - i, height - i); val rad = r.width() / 2; val cut = r.top + r.height() * .54f
    clip.rewind(); clip.addRoundRect(r, rad, rad, Path.Direction.CW); cv.save(); cv.clipPath(clip)
    p.style = Paint.Style.FILL; p.shader = LinearGradient(r.left, r.top, if (t.across) r.right else r.left, if (t.across) r.top else cut, t.bg or 0xFF000000.toInt(), (t.bg2 ?: t.bg) or 0xFF000000.toInt(), Shader.TileMode.CLAMP)
    cv.drawRect(r.left, r.top, r.right, cut, p)
    p.shader = LinearGradient(0f, cut, 0f, r.bottom, s.low, s.mid, Shader.TileMode.CLAMP); cv.drawRect(r.left, cut, r.right, r.bottom, p); p.shader = null
    p.color = 0x38000000; cv.drawRect(r.left, cut, r.right, cut + 2 * d, p)
    p.color = 0x2EFFFFFF; cv.drawRoundRect(r.left + 13 * d, r.top + 22 * d, r.left + 20 * d, r.bottom - 34 * d, 4 * d, 4 * d, p); cv.restore()
    val cx = r.centerX(); val y = r.top + 44 * d; p.color = t.accent
    when (t.mark) { Mark.SQUARE -> cv.drawRect(cx - 7 * d, y - 7 * d, cx + 7 * d, y + 7 * d, p); Mark.RING -> { p.style = Paint.Style.STROKE; p.strokeWidth = 3 * d; cv.drawCircle(cx, y, 7 * d, p) }; Mark.DOT -> cv.drawCircle(cx, y, 8 * d, p); Mark.NONE -> {} }
    if (locked) { val ly = r.bottom - 32 * d; p.style = Paint.Style.FILL; p.color = 0xFFFFFFFF.toInt(); cv.drawRoundRect(cx - 9 * d, ly - 4 * d, cx + 9 * d, ly + 10 * d, 4 * d, 4 * d, p)
      p.style = Paint.Style.STROKE; p.strokeWidth = 2.6f * d; cv.drawArc(cx - 5.5f * d, ly - 13 * d, cx + 5.5f * d, ly + 1 * d, 180f, 180f, false, p) }
    if (picked) { p.style = Paint.Style.STROKE; p.strokeWidth = 3 * d; p.color = 0xFFFFFFFF.toInt(); val o = 2 * d; cv.drawRoundRect(o, o, width - o, height - o, width / 2f, width / 2f, p) } }
}
