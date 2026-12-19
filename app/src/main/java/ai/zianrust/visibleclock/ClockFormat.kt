package ai.zianrust.visibleclock

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object ClockFormat {

    private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yy", Locale.US)

    fun clockTime(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        return LocalTime.ofInstant(now, zone).format(TIME_FORMAT)
    }

    fun weekdayAbbr(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val day = LocalDate.ofInstant(now, zone).dayOfWeek
        return day.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()
    }

    fun dateLine(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        return LocalDate.ofInstant(now, zone).format(DATE_FORMAT)
    }
}
