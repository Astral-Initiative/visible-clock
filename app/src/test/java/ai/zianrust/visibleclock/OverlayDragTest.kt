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

    @Test
    fun endOffsetStaysWithinScreenBounds() {
        // Screen 1000 wide, window 200: offsets may range from 0 to 800.
        assertEquals(0, OverlayDrag.clampEndOffset(-50, 200, 1000))
        assertEquals(800, OverlayDrag.clampEndOffset(900, 200, 1000))
        assertEquals(300, OverlayDrag.clampEndOffset(300, 200, 1000))
    }

    @Test
    fun endOffsetCollapsesToZeroWhenWindowIsWiderThanScreen() {
        assertEquals(0, OverlayDrag.clampEndOffset(-100, 1200, 1000))
        assertEquals(0, OverlayDrag.clampEndOffset(100, 1200, 1000))
    }

    @Test
    fun topOffsetStaysWithinScreenBounds() {
        assertEquals(0, OverlayDrag.clampTopOffset(-40, 200, 1000))
        assertEquals(800, OverlayDrag.clampTopOffset(900, 200, 1000))
        assertEquals(120, OverlayDrag.clampTopOffset(120, 200, 1000))
    }

    @Test
    fun topOffsetCollapsesToZeroWhenWindowIsTallerThanScreen() {
        assertEquals(0, OverlayDrag.clampTopOffset(300, 1200, 1000))
    }

    @Test
    fun snapTargetPullsToTheNearEdgeOnlyWithinThreshold() {
        // Range 0..800, threshold 40.
        assertEquals(0, OverlayDrag.snapTarget(30, 800, 40))
        assertEquals(800, OverlayDrag.snapTarget(770, 800, 40))
        assertEquals(400, OverlayDrag.snapTarget(400, 800, 40))
    }

    @Test
    fun snapTargetClampsFirst() {
        assertEquals(0, OverlayDrag.snapTarget(-100, 800, 40))
        assertEquals(800, OverlayDrag.snapTarget(1000, 800, 40))
    }

    @Test
    fun snapTargetHandlesTinyRange() {
        assertEquals(0, OverlayDrag.snapTarget(10, 20, 40))
    }

    @Test
    fun autoAlignmentFollowsTheClockPosition() {
        // Fully right, middle and fully left for a 900 px wide range.
        assertEquals(OverlayDrag.Alignment.RIGHT, OverlayDrag.autoAlignment(0, 900))
        assertEquals(OverlayDrag.Alignment.RIGHT, OverlayDrag.autoAlignment(299, 900))
        assertEquals(OverlayDrag.Alignment.CENTER, OverlayDrag.autoAlignment(450, 900))
        assertEquals(OverlayDrag.Alignment.LEFT, OverlayDrag.autoAlignment(601, 900))
        assertEquals(OverlayDrag.Alignment.LEFT, OverlayDrag.autoAlignment(900, 900))
    }

    @Test
    fun autoAlignmentHandlesNoRoom() {
        assertEquals(OverlayDrag.Alignment.RIGHT, OverlayDrag.autoAlignment(0, 0))
    }
}
