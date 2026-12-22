package ai.zianrust.visibleclock

/**
 * Pure geometry for dragging the overlay window.
 *
 * The window is anchored to the top end edge, so [applyX] works on an offset
 * measured from that edge (a larger offset moves the window further inwards)
 * while [applyY] is measured from the top.
 */
object OverlayDrag {

    fun applyX(x: Int, dx: Int): Int = x - dx

    fun applyY(y: Int, dy: Int): Int = y + dy

    /** Keeps a window anchored to the end edge fully on screen. */
    fun clampEndOffset(x: Int, windowWidth: Int, screenWidth: Int): Int {
        val maxOffset = (screenWidth - windowWidth).coerceAtLeast(0)
        return x.coerceIn(0, maxOffset)
    }

    /** Keeps a window anchored to the top edge fully on screen. */
    fun clampTopOffset(y: Int, windowHeight: Int, screenHeight: Int): Int =
        y.coerceIn(0, (screenHeight - windowHeight).coerceAtLeast(0))

    /** Nearest edge for an offset, or the offset itself when no edge is close. */
    fun snapTarget(offset: Int, maxOffset: Int, threshold: Int): Int {
        val max = maxOffset.coerceAtLeast(0)
        val clamped = offset.coerceIn(0, max)
        return when {
            clamped <= threshold -> 0
            max - clamped <= threshold -> max
            else -> clamped
        }
    }
}
