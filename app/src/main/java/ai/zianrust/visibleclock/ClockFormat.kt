package ai.zianrust.visibleclock

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object ClockFormat {

    private val TIME_FORMAT_24H = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val TIME_FORMAT_12H = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val TIME_FORMAT_12H_NO_MERIDIEM = DateTimeFormatter.ofPattern("h:mm", Locale.US)
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yy", Locale.US)
    private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun clockTime(
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        use24Hour: Boolean = true,
        showMeridiem: Boolean = true,
    ): String {
        // Avoid java.time.*#ofInstant(Instant,ZoneId) (Java 9); not present on Android 13.
        val format = when {
            use24Hour -> TIME_FORMAT_24H
            showMeridiem -> TIME_FORMAT_12H
            else -> TIME_FORMAT_12H_NO_MERIDIEM
        }
        return now.atZone(zone).toLocalTime().format(format)
    }

    fun weekdayAbbr(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val day = now.atZone(zone).toLocalDate().dayOfWeek
        return day.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()
    }

    fun dateLine(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        return now.atZone(zone).toLocalDate().format(DATE_FORMAT)
    }

    /** "MON 6": weekday and day of month, for one compact line. */
    fun dayAndDate(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val date = now.atZone(zone).toLocalDate()
        return "${weekdayAbbr(now, zone)} ${date.dayOfMonth}"
    }

    /** "MON 6 APR": weekday, day of month and month, without the year. */
    fun dayDateMonth(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val date = now.atZone(zone).toLocalDate()
        return "${dayAndDate(now, zone)} ${date.format(MONTH_FORMAT).uppercase(Locale.US)}"
    }
}
