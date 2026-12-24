package ai.zianrust.visibleclock

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBoolean(key: String, def: Boolean): Boolean = sp.getBoolean(key, def)

    fun setBoolean(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).apply()
    }

    /** Synchronous write for state that must survive an abrupt reboot. */
    @SuppressLint("ApplySharedPref")
    fun setBooleanNow(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).commit()
    }

    fun getInt(key: String, def: Int): Int = sp.getInt(key, def)

    fun getFloat(key: String, def: Float): Float = sp.getFloat(key, def)

    fun setFloat(key: String, value: Float) {
        sp.edit().putFloat(key, value).apply()
    }

    /** Clears every stored setting, returning the app to its defaults. */
    fun reset() {
        sp.edit().clear().apply()
    }

    /**
     * Clock text scale. Migrates the retired window width the first time:
     * a 320 dp wide overlay was the old default and maps to 1x.
     */
    fun getClockScale(): Float =
        getFloat(KEY_CLOCK_SCALE, -1f).takeIf { it > 0f }
            ?: (getInt(OverlayService.KEY_SIZE_WIDTH, OverlayService.DEFAULT_WIDTH_DP).toFloat() /
                OverlayService.DEFAULT_WIDTH_DP)
                .coerceIn(OverlayService.MIN_SCALE, OverlayService.MAX_SCALE)

    /** All settings as JSON, for the backup action. */
    fun exportJson(): String = BackupCodec.format(sp.all)

    /** Applies a whole backup made by [exportJson]; returns how many settings were restored. */
    fun importJson(raw: String): Int {
        val entries = BackupCodec.parse(raw)
        return applyBackup(entries, entries.map { it.key }.toSet(), resetMissing = true)
    }

    /**
     * Replaces all stored settings in one transaction: keys in [selectedKeys]
     * take the value from the backup, other backup keys keep their current
     * device value, and keys absent from the backup are dropped when
     * [resetMissing] is true. Returns how many settings were restored.
     */
    fun applyBackup(
        entries: List<BackupCodec.Entry>,
        selectedKeys: Set<String>,
        resetMissing: Boolean,
    ): Int {
        val next = BackupCodec.merge(sp.all, entries, selectedKeys, resetMissing)
        val editor = sp.edit().clear()
        next.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Long -> editor.putLong(key, value)
            }
        }
        editor.apply()
        return next.count { it.key in selectedKeys }
    }

    fun setInt(key: String, value: Int) {
        sp.edit().putInt(key, value).apply()
    }

    fun getString(key: String, def: String): String = sp.getString(key, def) ?: def

    fun setString(key: String, value: String) {
        sp.edit().putString(key, value).apply()
    }

    /** Overlay text color, migrating the old white-text switch on first read. */
    fun getOverlayTextColor(): Int {
        if (sp.contains(KEY_TEXT_COLOR)) return sp.getInt(KEY_TEXT_COLOR, Color.BLACK)
        return if (sp.getBoolean(KEY_WHITE_TEXT, false)) Color.WHITE else Color.BLACK
    }

    fun setOverlayTextColor(color: Int) {
        sp.edit().putInt(KEY_TEXT_COLOR, color).remove(KEY_WHITE_TEXT).apply()
    }

    fun isOverlayTextColorAuto(): Boolean = sp.getBoolean(KEY_TEXT_COLOR_AUTO, false)

    fun setOverlayTextColorAuto(auto: Boolean) {
        sp.edit().putBoolean(KEY_TEXT_COLOR_AUTO, auto).apply()
    }

    fun getCustomTextColor(): Int = sp.getInt(KEY_TEXT_COLOR_CUSTOM, DEFAULT_CUSTOM_TEXT_COLOR)

    fun setCustomTextColor(color: Int) {
        sp.edit().putInt(KEY_TEXT_COLOR_CUSTOM, color).apply()
    }

    /** The last few applied colors, newest first, for the picker's shortcuts. */
    fun getRecentTextColors(): List<Int> =
        ColorHistory.parse(sp.getString(KEY_RECENT_TEXT_COLORS, null))

    fun addRecentTextColor(color: Int) {
        val updated = ColorHistory.add(getRecentTextColors(), color)
        sp.edit().putString(KEY_RECENT_TEXT_COLORS, ColorHistory.format(updated)).apply()
    }

    /** Whether the time, weekday and date use their own colors instead of one shared color. */
    fun areLineColorsSeparate(): Boolean = sp.getBoolean(KEY_LINE_COLORS_SEPARATE, false)

    fun setLineColorsSeparate(separate: Boolean) {
        sp.edit().putBoolean(KEY_LINE_COLORS_SEPARATE, separate).apply()
    }

    fun contains(key: String): Boolean = sp.contains(key)

    /** Top-to-bottom order of the clock lines. */
    fun getLineOrder(): List<String> = LineOrder.parse(sp.getString(KEY_LINE_ORDER, null))

    fun setLineOrder(order: List<String>) {
        sp.edit().putString(KEY_LINE_ORDER, LineOrder.format(order)).apply()
    }

    fun areLineSizesSeparate(): Boolean = sp.getBoolean(KEY_LINE_SIZES_SEPARATE, false)

    fun setLineSizesSeparate(separate: Boolean) {
        sp.edit().putBoolean(KEY_LINE_SIZES_SEPARATE, separate).apply()
    }

    fun getLineSize(key: String): Float = sp.getFloat(key, 1f)

    fun setLineSize(key: String, scale: Float) {
        sp.edit().putFloat(key, scale).apply()
    }

    companion object {
        const val PREFS_NAME = "visibleclock"
        const val KEY_LOGGING = "loggingEnabled"
        const val KEY_WHITE_TEXT = "whiteText"
        const val KEY_AUTO_RESTORE = "autoRestore"
        const val KEY_AUTOBOOT = "autoBootEnabled"
        const val KEY_WAS_RUNNING = "overlayWasRunning"
        const val KEY_OVERLAY_EXPANDED = "overlayExpanded"
        const val KEY_APPEARANCE_EXPANDED = "appearanceExpanded"
        const val KEY_LINES_EXPANDED = "linesExpanded"
        const val KEY_CLOCK_GROUP_EXPANDED = "clockGroupExpanded"
        const val KEY_APP_SETTINGS_EXPANDED = "appSettingsExpanded"
        const val KEY_THEME = "themeMode"
        const val KEY_TEXT_COLOR = "overlayTextColor"
        const val KEY_TEXT_COLOR_CUSTOM = "overlayTextColorCustom"
        const val KEY_TEXT_COLOR_AUTO = "overlayTextColorAuto"
        const val KEY_RECENT_TEXT_COLORS = "recentTextColors"
        const val KEY_LINE_COLORS_SEPARATE = "separateLineColors"
        const val KEY_TEXT_COLOR_TIME = "overlayTextColorTime"
        const val KEY_TEXT_COLOR_WEEKDAY = "overlayTextColorWeekday"
        const val KEY_TEXT_COLOR_DATE = "overlayTextColorDate"
        const val KEY_LINE_ORDER = "lineOrder"
        const val KEY_LINE_SIZES_SEPARATE = "separateLineSizes"
        const val KEY_LINE_SIZE_TIME = "lineSizeTime"
        const val KEY_LINE_SIZE_WEEKDAY = "lineSizeWeekday"
        const val KEY_LINE_SIZE_DATE = "lineSizeDate"
        const val KEY_LINE_VISIBLE_TIME = "lineVisibleTime"
        const val KEY_LINE_VISIBLE_WEEKDAY = "lineVisibleWeekday"
        const val KEY_LINE_VISIBLE_DATE = "lineVisibleDate"
        const val KEY_SECOND_LINE = "secondLine"
        const val KEY_CLOCK_SCALE = "clockScale"
        const val KEY_CLOCK_ALIGN = "clockAlign"
        const val KEY_EDGE_SNAP = "edgeSnap"
        const val KEY_SHOW_MERIDIEM = "showMeridiem"

        val DEFAULT_CUSTOM_TEXT_COLOR = 0xFF10FE06.toInt()
    }
}
