package dev.tvc.pill

import android.content.Context

/** Offline cache of last known entitlement + selected theme. No server, no accounts. */
class Store(ctx: Context) {
  private val p = ctx.applicationContext.getSharedPreferences("pill", Context.MODE_PRIVATE)
  var entitlement: Entitlement
    get() = Entitlement(p.getStringSet("owned", emptySet())!!.toSet())
    set(v) { p.edit().putStringSet("owned", v.owned).apply() }
  var selectedId: String
    get() = p.getString("theme", DEFAULT_THEME.id)!!
    set(v) { p.edit().putString("theme", v).apply() }
  var on: Boolean get() = p.getBoolean("on", true); set(v) { p.edit().putBoolean("on", v).apply() }
  var payments: Boolean get() = p.getBoolean("payments", true); set(v) { p.edit().putBoolean("payments", v).apply() }
  var scores: Boolean get() = p.getBoolean("scores", true); set(v) { p.edit().putBoolean("scores", v).apply() }
  /** Nudge from the camera in dp, and size in percent. */
  var dx: Int get() = p.getInt("dx", 0); set(v) { p.edit().putInt("dx", v).apply() }
  var dy: Int get() = p.getInt("dy", 0); set(v) { p.edit().putInt("dy", v).apply() }
  var size: Int get() = p.getInt("size", 100); set(v) { p.edit().putInt("size", v).apply() }
  fun tryIt() = p.edit().putLong(TRY, System.currentTimeMillis()).apply()
  companion object { const val TRY = "try" }
  /** Wakes the running pill after a permission changes. */
  fun poke() = p.edit().putLong("poke", System.currentTimeMillis()).apply()
  fun listen(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = p.registerOnSharedPreferenceChangeListener(l)
  fun unlisten(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = p.unregisterOnSharedPreferenceChangeListener(l)
  /** Selected theme, falling back to the default if no longer entitled (e.g. refund). */
  fun activeTheme(): PillTheme = themeById(selectedId).let { if (entitlement.canUse(it)) it else DEFAULT_THEME }
}
