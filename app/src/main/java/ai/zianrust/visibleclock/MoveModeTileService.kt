package ai.zianrust.visibleclock

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class MoveModeTileService : TileService() {

    override fun onClick() {
        OverlayController.setMoveModeEnabled(!OverlayController.moveMode)
        updateTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        tile.state = if (OverlayController.moveMode) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
