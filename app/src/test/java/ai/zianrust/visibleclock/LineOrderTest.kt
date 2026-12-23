package ai.zianrust.visibleclock

import org.junit.Assert.assertEquals
import org.junit.Test

class LineOrderTest {

    @Test
    fun parseAcceptsACompletePermutation() {
        assertEquals(listOf("date", "time", "weekday"), LineOrder.parse("date,time,weekday"))
    }

    @Test
    fun parseFallsBackWhenAnEntryIsMissing() {
        assertEquals(LineOrder.DEFAULT, LineOrder.parse("time,date"))
    }

    @Test
    fun parseFallsBackOnDuplicatesOrJunk() {
        assertEquals(LineOrder.DEFAULT, LineOrder.parse("time,time,date"))
        assertEquals(LineOrder.DEFAULT, LineOrder.parse("time,bogus,date"))
        assertEquals(LineOrder.DEFAULT, LineOrder.parse(null))
    }

    @Test
    fun cycleSwapsTheLineWithItsNextSlot() {
        assertEquals(
            listOf("weekday", "time", "date"),
            LineOrder.cycle(listOf("time", "weekday", "date"), 0),
        )
    }

    @Test
    fun cycleWrapsFromDateBackToTime() {
        assertEquals(
            listOf("date", "weekday", "time"),
            LineOrder.cycle(listOf("time", "weekday", "date"), 2),
        )
    }

    @Test
    fun formatRoundTripsThroughParse() {
        val order = listOf("weekday", "date", "time")
        assertEquals(order, LineOrder.parse(LineOrder.format(order)))
    }
}
