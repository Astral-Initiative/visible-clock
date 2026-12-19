package ai.zianrust.visibleclock

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService

object OverlayController {

    var moveMode: Boolean = false
    var service: OverlayService? = null
    var appContext: Context? = null

    private val moveModeListeners = mutableListOf<(Boolean, Boolean) -> Unit>()

    fun addMoveModeListener(listener: (Boolean, Boolean) -> Unit) {
        if (listener !in moveModeListeners) moveModeListeners.add(listener)
    }

    fun removeMoveModeListener(listener: (Boolean, Boolean) -> Unit) {
        moveModeListeners.remove(listener)
    }

    fun setMoveModeEnabled(enabled: Boolean, fromOverlay: Boolean = false) {
        moveMode = enabled
        // Persist first: the tile refresh reads this value back from preferences.
        appContext?.let { Prefs(it).setBoolean(OverlayService.KEY_MOVE_MODE, enabled) }
        service?.setMoveMode(enabled)
        refreshTile()
        moveModeListeners.toList().forEach { listener ->
            runCatching { listener(enabled, fromOverlay) }
                .onFailure { VisibleClockLog.e("Move mode UI listener failed", it) }
        }
    }

    private fun refreshTile() {
        val context = appContext ?: return
        runCatching {
            TileService.requestListeningState(
                context,
                ComponentName(context, MoveModeTileService::class.java),
            )
        }.onFailure { VisibleClockLog.e("Could not refresh move mode tile", it) }
    }
}
