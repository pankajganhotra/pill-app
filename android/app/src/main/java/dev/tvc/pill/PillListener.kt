package dev.tvc.pill

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView

/** Live pill: NotificationListenerService + TYPE_APPLICATION_OVERLAY only. No accessibility. Parsing on-device only. */
class PillListener : NotificationListenerService() {
  private var pill: TextView? = null
  private lateinit var wm: WindowManager
  private lateinit var store: Store
  private val h = Handler(Looper.getMainLooper())
  private val collapse = Runnable { render("", false) }
  private val onPrefs = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> h.post(collapse) } // new theme or refund

  private fun parse(t: String): String? {
    Regex("""(?i)(?:rs\.?|inr|₹)\s?([\d,]+(?:\.\d+)?).*(?:received|credited)""").find(t)?.let { return "₹${it.groupValues[1]} received" }
    Regex("""\b(\d{1,3}/\d{1,2})\b.*\b(?:overs?|ov)\b""", RegexOption.IGNORE_CASE).find(t)?.let { return "🏏 ${it.groupValues[1]}" }
    return null }

  override fun onListenerConnected() { store = Store(this); store.listen(onPrefs); h.post { render("", false) } }
  override fun onListenerDisconnected() { if (::store.isInitialized) store.unlisten(onPrefs); h.removeCallbacks(collapse); h.post { pill?.let { runCatching { wm.removeView(it) } }; pill = null } }

  override fun onNotificationPosted(sbn: StatusBarNotification) {
    val e = sbn.notification.extras
    val text = "${e.getCharSequence("android.title") ?: ""} ${e.getCharSequence("android.text") ?: ""}"
    parse(text)?.let { s -> h.post { render(s, true); h.removeCallbacks(collapse); h.postDelayed(collapse, 6000) } } }

  private fun ensurePill(): TextView {
    pill?.let { return it }
    wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val v = TextView(this)
    val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT)
    lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
    val ins = wm.currentWindowMetrics.windowInsets
    val bars = ins.getInsets(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()).top
    val cut = ins.displayCutout?.boundingRects?.maxOfOrNull { it.bottom } ?: 0
    lp.y = maxOf(bars, cut) + 4
    wm.addView(v, lp); pill = v; return v }

  private fun render(s: String, expanded: Boolean) {
    if (!Settings.canDrawOverlays(this)) return // addView would crash the service
    if (!::store.isInitialized) store = Store(this)
    val v = ensurePill(); stylePill(v, store.activeTheme(), s, expanded)
    if (expanded) { v.scaleX = .6f; v.animate().scaleX(1f).setDuration(320).setInterpolator(android.view.animation.DecelerateInterpolator(2f)).start() } }
}
