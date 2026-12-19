package ai.zianrust.visibleclock

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import android.widget.Toast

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
        service?.setMoveMode(enabled)
        refreshTile()
        moveModeListeners.toList().forEach { listener ->
            runCatching { listener(enabled, fromOverlay) }
                .onFailure { VisibleClockLog.e("Move mode UI listener failed", it) }
        }
        if (fromOverlay && !enabled) {
            appContext?.let {
                Toast.makeText(it, "Move mode off", Toast.LENGTH_SHORT).show()
            }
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
