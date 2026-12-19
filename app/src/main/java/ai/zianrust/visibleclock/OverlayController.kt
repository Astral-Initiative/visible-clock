package ai.zianrust.visibleclock

object OverlayController {

    var moveMode: Boolean = false
    var service: OverlayService? = null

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
        moveModeListeners.toList().forEach { listener ->
            runCatching { listener(enabled) }
                .onFailure { VisibleClockLog.e("Move mode UI listener failed", it) }
        }
    }
}
