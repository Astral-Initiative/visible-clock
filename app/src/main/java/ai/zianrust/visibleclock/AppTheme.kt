package ai.zianrust.visibleclock

import android.content.Context
import android.content.res.Configuration

/** Theme mode values shared by every screen, and their resolution to a style. */
object AppTheme {
    const val AUTO = "auto"
    const val AMOLED = "amoled"
    const val AMOLED_AUTO = "amoled_auto"
    const val DARK = "dark"
    const val LIGHT = "light"

    fun isSystemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun resolve(mode: String, systemDark: Boolean): Int = when (mode) {
        LIGHT -> R.style.Theme_VisibleClock_Light
        DARK -> R.style.Theme_VisibleClock_Dark
        AMOLED -> R.style.Theme_VisibleClock_Amoled
        AMOLED_AUTO -> if (systemDark) R.style.Theme_VisibleClock_Amoled else R.style.Theme_VisibleClock
        else -> R.style.Theme_VisibleClock
    }
}
