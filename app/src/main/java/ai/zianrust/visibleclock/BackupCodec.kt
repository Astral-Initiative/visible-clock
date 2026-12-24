package ai.zianrust.visibleclock

import org.json.JSONObject
import java.util.Locale

/**
 * Pure backup-file logic shared by export, selective restore and unit tests.
 * Backup files are flat JSON objects holding SharedPreferences entries.
 */
object BackupCodec {

    /** Display grouping for the restore selection dialog. */
    enum class Group(val titleRes: Int) {
        OVERLAY(R.string.restore_group_overlay),
        THEME(R.string.restore_group_theme),
        LINES(R.string.restore_group_lines),
        SIZE(R.string.restore_group_size),
        SCREEN(R.string.restore_group_screen),
        OTHER(R.string.restore_group_other),
    }

    data class Entry(
        val key: String,
        val value: Any,
        val group: Group,
        /** String resource for a translated label, or null to use [fallbackLabel]. */
        val labelRes: Int?,
        /** Human-readable key name used when no string resource exists. */
        val fallbackLabel: String,
    )

    private data class Meta(val group: Group, val labelRes: Int? = null)

    private val KNOWN: Map<String, Meta> = mapOf(
        OverlayService.KEY_MOVE_MODE to Meta(Group.OVERLAY, R.string.move_mode),
        Prefs.KEY_AUTO_RESTORE to Meta(Group.OVERLAY, R.string.restore_after_secure_apps),
        Prefs.KEY_AUTOBOOT to Meta(Group.OVERLAY, R.string.start_after_reboot),
        Prefs.KEY_WAS_RUNNING to Meta(Group.OVERLAY, R.string.restore_item_overlay_running),
        Prefs.KEY_LOGGING to Meta(Group.OVERLAY, R.string.enable_logging),

        Prefs.KEY_THEME to Meta(Group.THEME, R.string.theme),
        Prefs.KEY_WHITE_TEXT to Meta(Group.THEME, R.string.restore_item_legacy_white_text),
        Prefs.KEY_TEXT_COLOR to Meta(Group.THEME, R.string.text_color),
        Prefs.KEY_TEXT_COLOR_AUTO to Meta(Group.THEME),
        Prefs.KEY_TEXT_COLOR_CUSTOM to Meta(Group.THEME),
        Prefs.KEY_RECENT_TEXT_COLORS to Meta(Group.THEME),
        Prefs.KEY_LINE_COLORS_SEPARATE to Meta(Group.THEME, R.string.separate_line_colors),
        Prefs.KEY_TEXT_COLOR_TIME to Meta(Group.THEME, R.string.line_color_time),
        Prefs.KEY_TEXT_COLOR_WEEKDAY to Meta(Group.THEME, R.string.line_color_weekday),
        Prefs.KEY_TEXT_COLOR_DATE to Meta(Group.THEME, R.string.line_color_date),

        OverlayService.KEY_CLOCK_FORMAT to Meta(Group.LINES, R.string.clock_format),
        Prefs.KEY_SHOW_MERIDIEM to Meta(Group.LINES, R.string.meridiem_marker),
        Prefs.KEY_SECOND_LINE to Meta(Group.LINES, R.string.second_line),
        Prefs.KEY_LINE_ORDER to Meta(Group.LINES, R.string.line_order),
        Prefs.KEY_LINE_SIZES_SEPARATE to Meta(Group.LINES, R.string.separate_line_sizes),
        Prefs.KEY_LINE_SIZE_TIME to Meta(Group.LINES),
        Prefs.KEY_LINE_SIZE_WEEKDAY to Meta(Group.LINES),
        Prefs.KEY_LINE_SIZE_DATE to Meta(Group.LINES),
        Prefs.KEY_LINE_VISIBLE_TIME to Meta(Group.LINES),
        Prefs.KEY_LINE_VISIBLE_WEEKDAY to Meta(Group.LINES),
        Prefs.KEY_LINE_VISIBLE_DATE to Meta(Group.LINES),

        Prefs.KEY_CLOCK_SCALE to Meta(Group.SIZE, R.string.clock_size),
        Prefs.KEY_CLOCK_ALIGN to Meta(Group.SIZE, R.string.text_alignment),
        Prefs.KEY_EDGE_SNAP to Meta(Group.SIZE, R.string.snap_to_edges),
        OverlayService.KEY_POS_X to Meta(Group.SIZE, R.string.restore_item_pos_x),
        OverlayService.KEY_POS_Y to Meta(Group.SIZE, R.string.restore_item_pos_y),
        OverlayService.KEY_SIZE_WIDTH to Meta(Group.SIZE, R.string.restore_item_legacy_width),
        OverlayService.KEY_SIZE_HEIGHT to Meta(Group.SIZE, R.string.restore_item_legacy_height),

        Prefs.KEY_OVERLAY_EXPANDED to Meta(Group.SCREEN),
        Prefs.KEY_APPEARANCE_EXPANDED to Meta(Group.SCREEN),
        Prefs.KEY_LINES_EXPANDED to Meta(Group.SCREEN),
        Prefs.KEY_CLOCK_GROUP_EXPANDED to Meta(Group.SCREEN),
        Prefs.KEY_APP_SETTINGS_EXPANDED to Meta(Group.SCREEN),
        "aboutExpanded" to Meta(Group.SCREEN),
        "developerExpanded" to Meta(Group.SCREEN),
    )

    /** Serializes all stored settings to the flat backup JSON format. */
    fun format(settings: Map<String, *>): String {
        val json = JSONObject()
        settings.forEach { (key, value) ->
            value?.let { if (isSupported(it)) json.put(key, it) }
        }
        return json.toString(2)
    }

    /**
     * Parses a backup file into displayable entries, skipping unsupported value
     * types. Throws [org.json.JSONException] for malformed JSON.
     */
    fun parse(raw: String): List<Entry> {
        val json = JSONObject(raw)
        val entries = mutableListOf<Entry>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = normalize(json.get(key)) ?: continue
            val meta = KNOWN[key]
            entries += Entry(
                key = key,
                value = value,
                group = meta?.group ?: Group.OTHER,
                labelRes = meta?.labelRes,
                fallbackLabel = humanize(key),
            )
        }
        return entries.sortedWith(compareBy<Entry> { it.group.ordinal }.thenBy { it.key })
    }

    /**
     * Computes the complete next preferences map for a restore:
     * - selected backup keys take the backup value
     * - backup keys left unchecked keep their current device value
     * - when [resetMissing], device keys absent from the backup are dropped
     */
    fun merge(
        current: Map<String, *>,
        entries: List<Entry>,
        selectedKeys: Set<String>,
        resetMissing: Boolean,
    ): Map<String, Any> {
        val backupKeys = entries.mapTo(HashSet()) { it.key }
        val result = LinkedHashMap<String, Any>()
        current.forEach { (key, value) ->
            if (key in selectedKeys) return@forEach
            if (resetMissing && key !in backupKeys) return@forEach
            value?.let { if (isSupported(it)) result[key] = it }
        }
        entries.forEach { entry ->
            if (entry.key in selectedKeys) result[entry.key] = entry.value
        }
        return result
    }

    fun isSupported(value: Any?): Boolean =
        value is Boolean || value is Int || value is Float || value is String || value is Long

    /**
     * JSONObject reads decimal numbers as Double on Android and BigDecimal on
     * the JVM test library; SharedPreferences stores Float.
     */
    private fun normalize(value: Any?): Any? = when (value) {
        is Boolean, is Int, is Long, is String -> value
        is Number -> value.toFloat()
        else -> null
    }

    private fun humanize(key: String): String =
        key.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .replace('_', ' ')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
}
