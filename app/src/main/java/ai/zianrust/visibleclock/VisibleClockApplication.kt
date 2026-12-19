package ai.zianrust.visibleclock

import android.app.Application

class VisibleClockApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        OverlayController.appContext = applicationContext
        VisibleClockLog.configure(
            Prefs(this).getBoolean(Prefs.KEY_LOGGING, BuildConfig.DEV_LOGGING_DEFAULT),
        )
        VisibleClockLog.d("Visible Clock ${BuildConfig.VERSION_NAME} starting")

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            VisibleClockLog.e("Uncaught exception on ${thread.name}", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }
}
