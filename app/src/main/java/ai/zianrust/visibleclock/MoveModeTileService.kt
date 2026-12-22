package ai.zianrust.visibleclock

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class MoveModeTileService : TileService() {

    override fun onClick() {
        val enabled = !Prefs(this).getBoolean(OverlayService.KEY_MOVE_MODE, false)
        VisibleClockLog.d("Move mode tile clicked: $enabled")
        Prefs(this).setBoolean(OverlayService.KEY_MOVE_MODE, enabled)
        OverlayController.setMoveModeEnabled(enabled)
        updateTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        OverlayController.tileRefresh = { updateTile() }
        updateTile()
    }

    override fun onStopListening() {
        OverlayController.tileRefresh = null
        super.onStopListening()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val enabled = Prefs(this).getBoolean(OverlayService.KEY_MOVE_MODE, OverlayController.moveMode)
        VisibleClockLog.d("Tile update: move mode enabled=$enabled")
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
