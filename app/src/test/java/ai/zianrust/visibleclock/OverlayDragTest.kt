package ai.zianrust.visibleclock

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayDragTest {

    @Test
    fun applyXMovesRightWhenWindowMovesLeft() {
        assertEquals(70, OverlayDrag.applyX(100, 30))
    }

    @Test
    fun applyYMovesDownWhenWindowMovesDown() {
        assertEquals(70, OverlayDrag.applyY(50, 20))
    }
}
