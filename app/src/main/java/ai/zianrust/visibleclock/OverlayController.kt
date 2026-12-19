package ai.zianrust.visibleclock

object OverlayController {

    var moveMode: Boolean = false
    var service: OverlayService? = null

    fun setMoveModeEnabled(enabled: Boolean) {
        moveMode = enabled
        service?.setMoveMode(enabled)
    }
}
