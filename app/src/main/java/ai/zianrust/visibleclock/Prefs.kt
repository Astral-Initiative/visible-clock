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

    /**
     * Clock text scale. Migrates the retired window width the first time:
     * a 320 dp wide overlay was the old default and maps to 1x.
     */
    fun getClockScale(): Float =
        getFloat(KEY_CLOCK_SCALE, -1f).takeIf { it > 0f }
            ?: (getInt(OverlayService.KEY_SIZE_WIDTH, OverlayService.DEFAULT_WIDTH_DP).toFloat() /
                OverlayService.DEFAULT_WIDTH_DP)
                .coerceIn(OverlayService.MIN_SCALE, OverlayService.MAX_SCALE)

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

    companion object {
        const val PREFS_NAME = "visibleclock"
        const val KEY_LOGGING = "loggingEnabled"
        const val KEY_WHITE_TEXT = "whiteText"
        const val KEY_AUTO_RESTORE = "autoRestore"
        const val KEY_AUTOBOOT = "autoBootEnabled"
        const val KEY_WAS_RUNNING = "overlayWasRunning"
        const val KEY_ABOUT_EXPANDED = "aboutExpanded"
        const val KEY_DEVELOPER_EXPANDED = "developerExpanded"
        const val KEY_THEME = "themeMode"
        const val KEY_TEXT_COLOR = "overlayTextColor"
        const val KEY_TEXT_COLOR_CUSTOM = "overlayTextColorCustom"
        const val KEY_TEXT_COLOR_AUTO = "overlayTextColorAuto"
        const val KEY_CLOCK_SCALE = "clockScale"
        const val KEY_CLOCK_ALIGN = "clockAlign"
        const val KEY_EDGE_SNAP = "edgeSnap"
        const val KEY_SHOW_MERIDIEM = "showMeridiem"

        val DEFAULT_CUSTOM_TEXT_COLOR = 0xFFD60000.toInt()
    }
}
