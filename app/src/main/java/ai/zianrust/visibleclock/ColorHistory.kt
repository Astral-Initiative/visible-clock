package ai.zianrust.visibleclock

/** Keeps the short list of recently used colors, newest first. */
object ColorHistory {
    const val MAX = 4

    /** Reads the stored list, skipping anything malformed. */
    fun parse(raw: String?): List<Int> =
        raw.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.distinct().take(MAX)

    fun format(colors: List<Int>): String = colors.take(MAX).joinToString(",")

    /** Moves [color] to the front, de-duplicating and keeping at most [MAX] entries. */
    fun add(colors: List<Int>, color: Int): List<Int> =
        (listOf(color) + colors.filter { it != color }).take(MAX)
}
