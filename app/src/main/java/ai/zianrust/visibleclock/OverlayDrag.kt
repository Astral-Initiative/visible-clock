package ai.zianrust.visibleclock

object OverlayDrag {

    fun applyX(x: Int, dx: Int): Int = x - dx

    fun applyY(y: Int, dy: Int): Int = y + dy
}
