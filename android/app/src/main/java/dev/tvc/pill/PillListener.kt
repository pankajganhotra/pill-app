package dev.tvc.pill

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

/** Live pill: NotificationListenerService + TYPE_APPLICATION_OVERLAY only. No accessibility. Parsing on-device only. */
class PillListener : NotificationListenerService() {
  private var pill: TextView? = null
  private lateinit var wm: WindowManager
  private lateinit var store: Store
  private val h = Handler(Looper.getMainLooper())
  private val collapse = Runnable { render("", false) }
  private val onPrefs = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, k -> if (k == Store.TRY) h.post { flash("₹500 received") } else h.post(collapse) } // theme, position, on/off, refund

  private fun parse(t: String): String? {
    if (store.payments) Regex("""(?i)(?:rs\.?|inr|₹)\s?([\d,]+(?:\.\d+)?).*(?:received|credited)""").find(t)?.let { return "₹${it.groupValues[1]} received" }
    if (store.scores) Regex("""\b(\d{1,3}/\d{1,2})\b.*\b(?:overs?|ov)\b""", RegexOption.IGNORE_CASE).find(t)?.let { return "🏏 ${it.groupValues[1]}" }
    return null }

  override fun onListenerConnected() { store = Store(this); store.listen(onPrefs); h.post { render("", false) } }
  override fun onListenerDisconnected() { if (::store.isInitialized) store.unlisten(onPrefs); h.removeCallbacks(collapse); h.post(::remove) }
  override fun onConfigurationChanged(c: android.content.res.Configuration) { super.onConfigurationChanged(c); h.post { remove(); render("", false) } }
  private fun remove() { pill?.let { runCatching { wm.removeView(it) } }; pill = null }
  private fun flash(s: String) { render(s, true); h.removeCallbacks(collapse); h.postDelayed(collapse, 6000) }

  override fun onNotificationPosted(sbn: StatusBarNotification) {
    val e = sbn.notification.extras
    val text = "${e.getCharSequence("android.title") ?: ""} ${e.getCharSequence("android.text") ?: ""}"
    if (::store.isInitialized) parse(text)?.let { s -> h.post { flash(s) } } }

  private fun ensurePill(): TextView {
    pill?.let { return it }
    val v = TextView(this)
    val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT)
    // Not FLAG_NOT_TOUCHABLE: Android fades such overlays to 80%, and the pill must be as black as the camera.
    lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
    lp.fitInsetsTypes = 0 // default keeps overlays below the status bar; the camera is inside it
    lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    wm.addView(v, lp); pill = v; return v }

  /** The camera in the top middle, if there is one. Corner cameras are left alone: a pill there would cover the clock. */
  private fun camera(): Rect? { val m = wm.currentWindowMetrics; val w = m.bounds.width()
    return m.windowInsets.displayCutout?.boundingRectTop?.takeIf { !it.isEmpty && abs(it.exactCenterX() - w / 2f) < w * .15f } }

  private fun render(s: String, expanded: Boolean) {
    if (!::store.isInitialized) store = Store(this)
    if (!::wm.isInitialized) wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val wide = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE // out of the way of videos and games
    if (!store.on || wide || !Settings.canDrawOverlays(this)) { remove(); return } // addView would crash without the permission
    val v = ensurePill(); val dp = resources.displayMetrics.density; val k = store.size / 100f; val cam = camera()
    // A wide notch has no room for words beside it: keep the text whole and sit just under it.
    val notch = cam != null && cam.width() > 80 * dp
    stylePill(v, store.activeTheme(), s, expanded, k, if (cam == null || notch) 0 else cam.width())
    val high = (if (expanded) 36 else 30) * dp * k
    val bar = wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
    val y = when { cam == null -> (bar - high) / 2; notch -> cam.bottom + 2 * dp; else -> cam.exactCenterY() - high / 2 }
    val lp = v.layoutParams as WindowManager.LayoutParams
    lp.x = ((cam?.let { it.exactCenterX() - wm.currentWindowMetrics.bounds.width() / 2f } ?: 0f) + store.dx * dp).toInt()
    lp.y = maxOf(0f, y + store.dy * dp).toInt(); wm.updateViewLayout(v, lp)
    if (expanded) { v.scaleX = .6f; v.animate().scaleX(1f).setDuration(320).setInterpolator(android.view.animation.DecelerateInterpolator(2f)).start() } }
}
