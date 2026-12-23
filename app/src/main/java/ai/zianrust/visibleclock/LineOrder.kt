package ai.zianrust.visibleclock

/**
 * The top-to-bottom order of the clock lines. Only complete permutations of
 * the three lines are accepted, so a damaged setting can never hide a line.
 */
object LineOrder {
    const val TIME = "time"
    const val WEEKDAY = "weekday"
    const val DATE = "date"

    val DEFAULT = listOf(TIME, WEEKDAY, DATE)
    private val LINES = DEFAULT

    fun parse(raw: String?): List<String> {
        val parsed = raw.orEmpty().split(',').map { it.trim() }.filter { it in LINES }
        return if (parsed.size == LINES.size && parsed.toSet() == LINES.toSet()) parsed else DEFAULT
    }

    fun format(order: List<String>): String = order.joinToString(",")

    /**
     * Moves the line in [index] on to the next line, swapping it with the slot
     * that line occupies so the order stays a valid permutation.
     */
    fun cycle(order: List<String>, index: Int): List<String> {
        val current = order.getOrNull(index) ?: return order
        val next = LINES[(LINES.indexOf(current) + 1) % LINES.size]
        val target = order.indexOf(next)
        return order.toMutableList().apply {
            this[index] = next
            this[target] = current
        }
    }
}
