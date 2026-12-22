package ai.zianrust.visibleclock

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService

object OverlayController {

    var moveMode: Boolean = false

    // Held for the app's lifetime and cleared in OverlayService.onDestroy.
    @SuppressLint("StaticFieldLeak")
    var service: OverlayService? = null
        set(value) {
            field = value
            notifyRunningChanged()
        }
    var appContext: Context? = null

    /** Set while the quick-settings tile is listening, so it can refresh immediately. */
    var tileRefresh: (() -> Unit)? = null

    private val moveModeListeners = mutableListOf<(Boolean, Boolean) -> Unit>()
    private val runningListeners = mutableListOf<(Boolean) -> Unit>()

    /** Whether the overlay service is currently running. */
    val isRunning: Boolean
        get() = service != null

    fun addRunningListener(listener: (Boolean) -> Unit) {
        if (listener !in runningListeners) runningListeners.add(listener)
        listener(isRunning)
    }

    fun removeRunningListener(listener: (Boolean) -> Unit) {
        runningListeners.remove(listener)
    }

    private fun notifyRunningChanged() {
        val running = isRunning
        runningListeners.toList().forEach { listener ->
            runCatching { listener(running) }
                .onFailure { VisibleClockLog.e("Running state UI listener failed", it) }
        }
    }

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
        tileRefresh?.invoke()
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
