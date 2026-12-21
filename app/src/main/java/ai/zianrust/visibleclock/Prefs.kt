package ai.zianrust.visibleclock

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBoolean(key: String, def: Boolean): Boolean = sp.getBoolean(key, def)

    fun setBoolean(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).apply()
    }

    /** Synchronous write for state that must survive an abrupt reboot. */
    fun setBooleanNow(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).commit()
    }

    fun getInt(key: String, def: Int): Int = sp.getInt(key, def)

    fun setInt(key: String, value: Int) {
        sp.edit().putInt(key, value).apply()
    }

    fun getString(key: String, def: String): String = sp.getString(key, def) ?: def

    fun setString(key: String, value: String) {
        sp.edit().putString(key, value).apply()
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
    }
}
