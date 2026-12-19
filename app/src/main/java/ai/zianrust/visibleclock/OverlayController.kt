package ai.zianrust.visibleclock

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService

object OverlayController {

    var moveMode: Boolean = false
    var service: OverlayService? = null
    var appContext: Context? = null

    private val moveModeListeners = mutableListOf<(Boolean) -> Unit>()

    fun addMoveModeListener(listener: (Boolean) -> Unit) {
        if (listener !in moveModeListeners) moveModeListeners.add(listener)
    }

    fun removeMoveModeListener(listener: (Boolean) -> Unit) {
        moveModeListeners.remove(listener)
    }

    fun setMoveModeEnabled(enabled: Boolean) {
        moveMode = enabled
        service?.setMoveMode(enabled)
        refreshTile()
        moveModeListeners.toList().forEach { listener ->
            runCatching { listener(enabled) }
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
