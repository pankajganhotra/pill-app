package dev.tvc.pill

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.android.material.bottomsheet.BottomSheetDialog

class MainActivity : Activity() {
  private lateinit var store: Store
  private lateinit var billing: BillingManager
  private lateinit var root: LinearLayout
  private var previewId: String? = null   // locked or unlocked theme being previewed

  override fun onCreate(b: Bundle?) { super.onCreate(b)
    store = Store(this); previewId = store.selectedId
    billing = BillingManager(this, store) { render() }
    render() }
  override fun onStart() { super.onStart(); billing.start() }  // queryPurchasesAsync on every start
  override fun onResume() { super.onResume(); render() }
  override fun onDestroy() { billing.end(); super.onDestroy() }

  private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
  private fun text(s: String, size: Float = 16f, color: Int = 0xFFE8E9EE.toInt(), bold: Boolean = false) =
    TextView(this).apply { text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD); setLineSpacing(0f, 1.3f) }
  private fun button(s: String, onClick: () -> Unit) = Button(this).apply { text = s; isAllCaps = false; textSize = 16f; minHeight = dp(48); setOnClickListener { onClick() } }
  private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
    background = GradientDrawable().apply { setColor(0xFF191B22.toInt()); cornerRadius = dp(16).toFloat() }
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }

  private fun render() {
    val ent = store.entitlement
    val sv = ScrollView(this).apply { fitsSystemWindows = true }; root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(32), dp(20), dp(32)) }
    sv.addView(root); setContentView(sv)
    root.addView(text("Pill", 32f, bold = true))
    root.addView(text("Live notification pill under your camera. Scores, UPI and more, parsed on your phone.", 16f, 0xFFB4B7C2.toInt()))

    val setup = card()
    if (!Settings.canDrawOverlays(this)) setup.addView(button("1. Allow display over other apps") {
      startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) })
    setup.addView(button("Allow notification access") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
    root.addView(setup)

    // Both states side by side: resting (collapsed) and with a live event (expanded).
    val pt = themeById(previewId)
    root.addView(text("Preview: ${pt.name}", 16f, bold = true).apply { setPadding(0, dp(20), 0, dp(8)) })
    root.addView(LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
      addView(TextView(context).also { stylePill(it, pt, "", false) })
      addView(TextView(context).also { stylePill(it, pt, "₹500 received", true) }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12) })
    }, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
    root.addView(button(if (store.selectedId == pt.id) "Applied" else "Apply theme") { apply(pt) }.apply { isEnabled = store.selectedId != pt.id })

    root.addView(text("Themes", 20f, bold = true).apply { setPadding(0, dp(24), 0, 0) })
    THEMES.forEach { t -> root.addView(card().apply {
      val state = when { t.packId == null -> "Free"; ent.canUse(t) -> "Unlocked"; else -> "${PACK_NAMES[t.packId]} · ${billing.price(t.packId) ?: "₹99"}" }
      addView(text(t.name, 18f, bold = true)); addView(text(state, 16f, if (ent.canUse(t)) 0xFF5EE6B8.toInt() else 0xFFB4B7C2.toInt()))
      setOnClickListener { previewId = t.id; render() } }) }

    root.addView(card().apply {
      addView(text("Pro", 20f, bold = true))
      addView(text(if (ent.pro) "You have Pro. Everything is unlocked." else "One-time ${billing.price(PRO_ID) ?: "₹199"}. All themes, forever. No subscription.", 16f, 0xFFB4B7C2.toInt()))
      if (!ent.pro) addView(button("Get Pro") { billing.buy(this@MainActivity, PRO_ID) }) })
    root.addView(button("Restore purchases") { billing.sync(); Toast.makeText(this, "Checking Google Play…", Toast.LENGTH_SHORT).show() }.apply {
      (layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(10) })
    billing.message?.let { root.addView(text(it, 16f, 0xFFFFC857.toInt()).apply { setPadding(0, dp(12), 0, 0) }) } }

  /** Locked theme: preview allowed, apply blocked with paywall. */
  private fun apply(t: PillTheme) { if (store.entitlement.canUse(t)) { store.selectedId = t.id; render() } else paywall(t) }

  private fun paywall(t: PillTheme) {
    val d = BottomSheetDialog(this); val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(24), dp(24), dp(32)) }
    c.addView(text("${t.name} is locked", 22f, bold = true))
    c.addView(text("Unlock it with its pack, or get Pro for every theme.", 16f, 0xFFB4B7C2.toInt()))
    t.packId?.let { id -> c.addView(button("${PACK_NAMES[id]} · ${billing.price(id) ?: "₹99"}") { d.dismiss(); billing.buy(this, id) }) }
    c.addView(button("Pro, all themes · ${billing.price(PRO_ID) ?: "₹199"}") { d.dismiss(); billing.buy(this, PRO_ID) })
    c.addView(button("Restore purchases") { d.dismiss(); billing.sync() })
    d.setContentView(c); d.show() }
}
