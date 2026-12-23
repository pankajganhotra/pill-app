package dev.tvc.pill

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Pill on/off from Quick Settings. */
class PillTile : TileService() {
  override fun onStartListening() = show()
  override fun onClick() { Store(this).run { on = !on }; show() }
  private fun show() { qsTile?.run { state = if (Store(this@PillTile).on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; updateTile() } }
}
