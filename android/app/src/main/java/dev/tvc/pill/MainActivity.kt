package dev.tvc.pill

import android.animation.ValueAnimator
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.transition.ChangeBounds
import android.transition.TransitionManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog

private const val WHITE = 0xFFFFFFFF.toInt()
private const val SOFT = 0xE0FFFFFF.toInt()
/** What the big pill acts out: words from real alerts it can read. Empty = resting. */
private val EVENTS = listOf("₹500 received", "", "🏏 142/3", "")

class MainActivity : Activity() {
  private lateinit var store: Store
  private lateinit var billing: BillingManager
  private val display by lazy { Typeface.Builder(assets, "unbounded.ttf").setFontVariationSettings("'wght' 620").build() ?: Typeface.DEFAULT_BOLD }
  private var shown = DEFAULT_THEME      // theme on the stage, locked or not
  private var skipped = false            // "Look around first" on the setup steps
  private var beat = 0
  // the current screen
  private var step = -1                  // 0, 1 = setup steps; 2 = home
  private lateinit var page: ScrollView
  private lateinit var scene: SceneView
  private lateinit var sky: FrameLayout
  private lateinit var big: TextView
  private var home: Home? = null

  override fun onCreate(b: Bundle?) { super.onCreate(b)
    WindowCompat.setDecorFitsSystemWindows(window, false); window.isNavigationBarContrastEnforced = false
    store = Store(this); shown = store.activeTheme(); skipped = b?.getBoolean("skipped") ?: false
    billing = BillingManager(this, store) { home?.refresh() } }
  override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putBoolean("skipped", skipped) }
  override fun onStart() { super.onStart(); billing.start() }  // queryPurchasesAsync on every start
  override fun onResume() { super.onResume(); store.poke(); show(); page.postDelayed(tick, 1200) }
  override fun onPause() { page.removeCallbacks(tick); super.onPause() }
  override fun onDestroy() { billing.end(); super.onDestroy() }

  private val overlayOk get() = Settings.canDrawOverlays(this)
  private val listener get() = ComponentName(this, PillListener::class.java)
  private val readingOk get() = getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(listener)

  /** First missing permission first, then home. Runs again each time the user comes back from Settings. */
  private fun show() {
    val want = when { skipped || (overlayOk && readingOk) -> 2; !overlayOk -> 0; else -> 1 }
    if (want == step) { home?.refresh(); return }
    step = want; if (want == 2) home = Home() else { home = null; setup(want) } }

  // ---- pieces ----
  private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
  private fun words(s: String, size: Float = 17f, color: Int = SOFT, face: Typeface? = null) = TextView(this).apply {
    text = s; textSize = size; setTextColor(color); setLineSpacing(0f, if (face == null) 1.32f else 1.08f); face?.let { typeface = it } }
  private fun lp(w: Int, top: Int = 0) = LinearLayout.LayoutParams(w, -2).apply { topMargin = dp(top) }
  /** Capsule button. [fill] 0 = outline only. */
  private fun press(s: String, fill: Int, ink: Int, go: () -> Unit) = Button(this).apply {
    text = s; isAllCaps = false; textSize = 17f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setTextColor(ink); stateListAnimator = null
    minHeight = dp(58); setPadding(dp(26), dp(14), dp(26), dp(14))
    fun shape(c: Int) = GradientDrawable().apply { cornerRadius = 999f * resources.displayMetrics.density; setColor(c) }
    background = RippleDrawable(ColorStateList.valueOf(0x33808080), shape(fill).apply { if (fill == 0) setStroke(dp(1), 0x8CFFFFFF.toInt()) }, shape(WHITE))
    setOnClickListener { go() } }

  /** Landscape on top with the live pill in its sky; [body] continues on the same ground. */
  private fun screen(share: Float, body: LinearLayout) {
    scene = SceneView(this).apply { scene = sceneOf(shown) }
    big = TextView(this); stylePill(big, shown, EVENTS[0], true)
    sky = FrameLayout(this).apply { addView(scene, FrameLayout.LayoutParams(-1, -1))
      addView(big, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL)) }
    big.scaleX = 1.55f; big.scaleY = 1.55f; big.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    val tall = (resources.displayMetrics.heightPixels * share).toInt()
    (big.layoutParams as FrameLayout.LayoutParams).topMargin = (tall * .33f).toInt()
    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(sky, LinearLayout.LayoutParams(-1, tall)); addView(body, LinearLayout.LayoutParams(-1, -2)) }
    page = ScrollView(this).apply { addView(col); isFillViewport = true; setBackgroundColor(scene.scene.ground); isVerticalScrollBarEnabled = false }
    ViewCompat.setOnApplyWindowInsetsListener(page) { _, i -> val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
      body.setPadding(0, 0, 0, s.bottom + dp(28)); i }
    setContentView(page) }

  private val still get() = !ValueAnimator.areAnimatorsEnabled()
  private val tick = object : Runnable { override fun run() { if (still) return
    beat = (beat + 1) % EVENTS.size
    TransitionManager.beginDelayedTransition(sky, ChangeBounds().apply { duration = 420; interpolator = OvershootInterpolator(1.1f) })
    stylePill(big, shown, EVENTS[beat], EVENTS[beat].isNotEmpty()); page.postDelayed(this, if (EVENTS[beat].isEmpty()) 1100 else 2600) } }

  // ---- first run: one permission per screen, said plainly before Android asks ----
  private fun setup(n: Int) {
    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val side = dp(26); fun add(v: View, top: Int, w: Int = -1) = col.addView(v, lp(w, top).apply { marginStart = side; marginEnd = side })
    add(words(if (n == 0) "Let Pill sit on top" else "Let Pill read alerts", 28f, WHITE, display).apply { ViewCompat.setAccessibilityHeading(this, true) }, 0)
    add(words(if (n == 0) "Pill lives beside your camera, above whatever app is open. Android calls this “Display over other apps”."
      else "Pill reads your notifications to spot payments and live scores. Everything is read on this phone. Nothing is saved, sent or shared."), 12)
    add(press(if (n == 0) "Allow display over apps" else "Allow notification access", WHITE, 0xFF1A1430.toInt()) { ask(n) }, 24)
    if (!fromPlay) add(press("Switch greyed out?", 0, WHITE) { help() }, 12)
    add(press("Look around first", Color.TRANSPARENT, SOFT) { skipped = true; show() }.apply { background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null) }, 4)
    screen(.55f, col) }

  private fun ask(n: Int) {
    val exact = if (n == 0) Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
      else Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())
    runCatching { startActivity(exact) }.onFailure { // some phones only have the list screens
      runCatching { startActivity(Intent(if (n == 0) Settings.ACTION_MANAGE_OVERLAY_PERMISSION else Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } } }

  private val fromPlay get() = runCatching { packageManager.getInstallSourceInfo(packageName).installingPackageName }.getOrNull() == "com.android.vending"

  /** Android locks both switches for apps installed from a file until the user allows "restricted settings". */
  private fun help() = sheet("Unlock the switch") { d, add ->
    add(words("Android locks this switch when an app was installed from a file instead of the Play Store. To unlock it:"), 12)
    add(words("1.  Tap the greyed-out switch once\n2.  Open Pill’s app info below\n3.  Tap ⋮ at the top right\n4.  Choose “Allow restricted settings”", 17f, WHITE), 14)
    add(words("Then come back and try again."), 14)
    add(press("Open app info", WHITE, 0xFF1A1430.toInt()) { d.dismiss(); startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }, 22) }

  // ---- home ----
  private inner class Home {
    val name = words("", 32f, WHITE, display).apply { gravity = Gravity.CENTER; ViewCompat.setAccessibilityHeading(this, true) }
    val state = words("").apply { gravity = Gravity.CENTER }
    val use = press("", WHITE, 0xFF1A1430.toInt()) { apply(shown) }
    val power = toggle("Pill is on", store.on) { store.on = it; refresh() }
    val tools = press("Position, size and alerts", 0, WHITE) { settings() }
    val finish = press("Finish setup to see your pill", 0, WHITE) { skipped = false; show() }
    val caps = THEMES.map { t -> CapsuleView(this@MainActivity, t).apply { isClickable = true; isFocusable = true; setOnClickListener { stage(t) } } }
    val prices = THEMES.map { words("", 16f).apply { gravity = Gravity.CENTER; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO } }
    val proLine = words("").apply { gravity = Gravity.CENTER }
    val pro = press("", 0xFFFFD27A.toInt(), 0xFF2B1A00.toInt()) { billing.buy(this@MainActivity, PRO_ID) }
    val note = words("", 16f, 0xFFFFE0A3.toInt()).apply { gravity = Gravity.CENTER; accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
    init {
      val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }; val side = dp(26)
      fun add(v: View, top: Int) = col.addView(v, lp(-1, top).apply { marginStart = side; marginEnd = side })
      add(name, 0); add(state, 6); add(use, 20); add(finish, 12); add(power, 18); add(tools, 10)
      val row = LinearLayout(this@MainActivity).apply { setPadding(dp(18), 0, dp(18), 0) }
      THEMES.forEachIndexed { i, t -> row.addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(6), 0, dp(6), 0)
        addView(caps[i], lp(-2)); addView(words(t.name, 16f, WHITE).apply { gravity = Gravity.CENTER; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, lp(-2, 8)); addView(prices[i]) }) }
      col.addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(row) }, lp(-1, 34))
      add(words("Pill Pro", 24f, WHITE, display).apply { gravity = Gravity.CENTER }, 40); add(proLine, 8); add(pro, 18); add(note, 14)
      add(press("Restore purchases", 0, WHITE) { billing.sync(); Toast.makeText(this@MainActivity, "Checking Google Play…", Toast.LENGTH_SHORT).show() }, 14)
      screen(.52f, col); refresh() }

    fun refresh() { val e = store.entitlement
      name.text = shown.name; val on = store.activeTheme().id == shown.id; val live = overlayOk && readingOk
      power.text = if (store.on) "Pill is on" else "Pill is off"; power.isChecked = store.on; power.visibility = if (live) View.VISIBLE else View.GONE; tools.visibility = power.visibility
      state.text = when { on && live && !store.on -> "Switched off"; on && live -> "On your screen now"; on -> "Chosen for your pill"; e.canUse(shown) -> "Ready to use"; else -> "Part of the ${PACK_NAMES[shown.packId]}" }
      use.text = if (e.canUse(shown)) "Use ${shown.name}" else "Unlock ${shown.name}"; use.visibility = if (on) View.GONE else View.VISIBLE
      finish.visibility = if (live) View.GONE else View.VISIBLE
      THEMES.forEachIndexed { i, t -> val cost = when { t.packId == null -> "Free"; e.canUse(t) -> "Yours"; else -> billing.price(t.packId) ?: "₹99" }
        prices[i].text = cost; caps[i].picked = t.id == shown.id; caps[i].locked = !e.canUse(t); caps[i].contentDescription = "${t.name} theme, $cost" }
      proLine.text = if (e.pro) "You have Pro. Every theme is yours." else "Every theme, now and later. Pay once, keep it forever."
      pro.text = "Get Pro for ${billing.price(PRO_ID) ?: "₹199"}"; pro.visibility = if (e.pro) View.GONE else View.VISIBLE
      note.text = billing.message.orEmpty(); note.visibility = if (billing.message == null) View.GONE else View.VISIBLE }
  }

  private fun toggle(s: String, start: Boolean, go: (Boolean) -> Unit) = Switch(this).apply { text = s; textSize = 18f; setTextColor(WHITE); isChecked = start; minHeight = dp(52)
    setOnCheckedChangeListener { v, c -> if (v.isPressed || v.isAccessibilityFocused) go(c) } }

  /** Every change shows on the real pill at once. */
  private fun settings() = sheet("Your pill") { _, add ->
    fun slide(label: String, from: Int, to: Int, now: Int, left: String, right: String, go: (Int) -> Unit) {
      add(words(label, 17f, WHITE), 18)
      val bar = SeekBar(this).apply { max = to - from; progress = now - from; contentDescription = "$label, $left to $right"; minimumHeight = dp(48)
        progressTintList = ColorStateList.valueOf(WHITE); thumbTintList = ColorStateList.valueOf(WHITE); progressBackgroundTintList = ColorStateList.valueOf(SOFT)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(b: SeekBar, v: Int, user: Boolean) { if (user) go(v + from) }
          override fun onStartTrackingTouch(b: SeekBar) {}; override fun onStopTrackingTouch(b: SeekBar) {} }) }
      add(bar, 0) }
    slide("Up and down", -30, 60, store.dy, "higher", "lower") { store.dy = it }
    slide("Left and right", -120, 120, store.dx, "left", "right") { store.dx = it }
    slide("Size", 80, 130, store.size, "smaller", "bigger") { store.size = it }
    add(toggle("Payments received", store.payments) { store.payments = it }, 14)
    add(toggle("Live cricket scores", store.scores) { store.scores = it }, 4)
    add(press("Try it", WHITE, 0xFF1A1430.toInt()) { store.on = true; home?.refresh(); store.tryIt() }, 18)
    add(press("Back to the camera", 0, WHITE) { store.dx = 0; store.dy = 0; store.size = 100; Toast.makeText(this, "Position and size reset", Toast.LENGTH_SHORT).show() }, 10) }

  /** Put a theme on the stage: the weather changes with it. */
  private fun stage(t: PillTheme) { if (t.id == shown.id) return
    val from = scene.scene; val to = sceneOf(t); shown = t; stylePill(big, t, EVENTS[beat], EVENTS[beat].isNotEmpty()); home?.refresh(); page.smoothScrollTo(0, 0)
    ValueAnimator.ofFloat(0f, 1f).apply { duration = 520; addUpdateListener { val s = blend(from, to, it.animatedValue as Float); scene.scene = s; page.setBackgroundColor(s.ground) }; start() } }

  private fun apply(t: PillTheme) { if (store.entitlement.canUse(t)) { store.selectedId = t.id; home?.refresh() } else paywall(t) }

  private fun paywall(t: PillTheme) = sheet(t.name) { d, add ->
    add(words("Unlock it with its pack, or get Pro for every theme."), 10)
    t.packId?.let { id -> add(press("${PACK_NAMES[id]} for ${billing.price(id) ?: "₹99"}", WHITE, 0xFF1A1430.toInt()) { d.dismiss(); billing.buy(this, id) }, 22) }
    add(press("Pro, every theme, for ${billing.price(PRO_ID) ?: "₹199"}", 0xFFFFD27A.toInt(), 0xFF2B1A00.toInt()) { d.dismiss(); billing.buy(this, PRO_ID) }, 12) }

  private fun sheet(title: String, fill: (BottomSheetDialog, (View, Int) -> Unit) -> Unit) {
    val d = BottomSheetDialog(this); val g = sceneOf(shown)
    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(26), dp(34), dp(26), dp(34))
      background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(g.near, g.ground)).apply { val r = dp(40).toFloat(); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) } }
    col.addView(words(title, 24f, WHITE, display).apply { ViewCompat.setAccessibilityHeading(this, true) }); fill(d) { v, top -> col.addView(v, lp(-1, top)) }
    d.setContentView(ScrollView(this).apply { addView(col) }); (d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet))?.setBackgroundColor(Color.TRANSPARENT)
    d.window?.setDimAmount(.25f); d.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED; d.show() }
}
