package ai.zianrust.visibleclock

import android.util.Log

object VisibleClockLog {

    private const val TAG = "VisibleClock"

    @Volatile
    var enabled: Boolean = BuildConfig.DEV_LOGGING_DEFAULT
        private set

    fun configure(enabled: Boolean) {
        this.enabled = enabled
        d("Logging enabled=$enabled (default=${BuildConfig.DEV_LOGGING_DEFAULT})")
    }

    fun d(message: String) {
        if (enabled) Log.d(TAG, message)
    }

    fun w(message: String) {
        if (enabled) Log.w(TAG, message)
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (!enabled) return
        if (throwable != null) Log.e(TAG, message, throwable) else Log.e(TAG, message)
    }
}
