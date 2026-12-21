package ai.zianrust.visibleclock

/**
 * Decision logic for restoring the overlay after a device restart.
 *
 * Deliberately free of Android framework calls so it can be unit tested without
 * an emulator. The boot receiver feeds it the saved state and the current
 * permission result; [shouldRestore] is the single place that decides whether the
 * overlay service should be started again.
 */
object BootRestore {

    const val ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"
    const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"
    const val ACTION_MY_PACKAGE_REPLACED = "android.intent.action.MY_PACKAGE_REPLACED"

    private val restoreActions = setOf(
        ACTION_BOOT_COMPLETED,
        ACTION_QUICKBOOT_POWERON,
        ACTION_HTC_QUICKBOOT_POWERON,
    )

    fun shouldRestore(
        action: String?,
        wasRunning: Boolean,
        canDrawOverlays: Boolean,
        autoBootEnabled: Boolean = true,
    ): Boolean {
        if (action == null || !wasRunning || !canDrawOverlays) return false
        // Updating the app kills it; bring the overlay back even when the
        // reboot toggle is off, since an update is not an intentional stop.
        if (action == ACTION_MY_PACKAGE_REPLACED) return true
        return autoBootEnabled && action in restoreActions
    }
}
