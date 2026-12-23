package ai.zianrust.visibleclock

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ClockFormatTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun clockTimeUses24HourFormat() {
        val now = Instant.parse("2026-04-06T15:49:00Z")
        assertEquals("15:49", ClockFormat.clockTime(now, utc))
    }

    @Test
    fun clockTimeShowsMidnightAndNoMeridiem() {
        val midnight = Instant.parse("2026-04-07T00:10:00Z")
        assertEquals("00:10", ClockFormat.clockTime(midnight, utc))
    }

    @Test
    fun clockTimeUses12HourFormatWithMeridiem() {
        val now = Instant.parse("2026-04-06T15:49:00Z")
        assertEquals("3:49 PM", ClockFormat.clockTime(now, utc, use24Hour = false))
    }

    @Test
    fun clockTimeUses12HourFormatAtMidnight() {
        val midnight = Instant.parse("2026-04-07T00:10:00Z")
        assertEquals("12:10 AM", ClockFormat.clockTime(midnight, utc, use24Hour = false))
    }

    @Test
    fun clockTimeCanHideTheMeridiem() {
        val now = Instant.parse("2026-04-06T15:49:00Z")
        assertEquals("3:49", ClockFormat.clockTime(now, utc, use24Hour = false, showMeridiem = false))
    }

    @Test
    fun weekdayAbbreviationIsUppercase() {
        val now = Instant.parse("2026-04-06T12:00:00Z")
        assertEquals("MON", ClockFormat.weekdayAbbr(now, utc))
    }

    @Test
    fun dateLineMatchesExpectedFormat() {
        val now = Instant.parse("2026-04-06T00:00:00Z")
        assertEquals("6 Apr 26", ClockFormat.dateLine(now, utc))
    }

    @Test
    fun dayAndDateCombinesWeekdayAndDayOfMonth() {
        val now = Instant.parse("2026-04-06T12:00:00Z")
        assertEquals("MON 6", ClockFormat.dayAndDate(now, utc))
    }

    @Test
    fun dayDateMonthAddsTheUppercaseMonth() {
        val now = Instant.parse("2026-04-06T12:00:00Z")
        assertEquals("MON 6 APR", ClockFormat.dayDateMonth(now, utc))
    }
}
