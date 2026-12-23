package ai.zianrust.visibleclock

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorHistoryTest {

    @Test
    fun addPutsNewestColorFirst() {
        assertEquals(listOf(3, 1, 2), ColorHistory.add(listOf(1, 2), 3))
    }

    @Test
    fun addMovesAnExistingColorToTheFront() {
        assertEquals(listOf(2, 1, 3), ColorHistory.add(listOf(1, 2, 3), 2))
    }

    @Test
    fun addKeepsAtMostFourColors() {
        assertEquals(listOf(5, 1, 2, 3), ColorHistory.add(listOf(1, 2, 3, 4), 5))
    }

    @Test
    fun parseSkipsMalformedEntriesAndDuplicates() {
        assertEquals(listOf(1, 2), ColorHistory.parse("1, nope ,2,1,"))
    }

    @Test
    fun parseOfEmptyValueIsEmpty() {
        assertEquals(emptyList<Int>(), ColorHistory.parse(null))
        assertEquals(emptyList<Int>(), ColorHistory.parse(""))
    }

    @Test
    fun formatRoundTripsThroughParse() {
        val colors = listOf(-16711681, -1, 0)
        assertEquals(colors, ColorHistory.parse(ColorHistory.format(colors)))
    }
}
