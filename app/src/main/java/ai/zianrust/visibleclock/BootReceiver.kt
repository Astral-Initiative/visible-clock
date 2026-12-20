package ai.zianrust.visibleclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Restarts the overlay after a reboot when it was running before the restart.
 *
 * Declared in the manifest (not registered dynamically) so the system can deliver
 * BOOT_COMPLETED / quick-boot broadcasts before the app has been opened. If the
 * "Display over other apps" permission was revoked in the meantime, the overlay is
 * left off instead of launching permission settings at boot time.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val wasRunning = Prefs(appContext).getBoolean(Prefs.KEY_WAS_RUNNING, false)
        val canDraw = runCatching { Settings.canDrawOverlays(appContext) }.getOrDefault(false)

        if (!BootRestore.shouldRestore(intent.action, wasRunning, canDraw)) {
            VisibleClockLog.d(
                "Skipping reboot restore: action=${intent.action}, " +
                    "wasRunning=$wasRunning, canDraw=$canDraw",
            )
            return
        }

        VisibleClockLog.d("Restoring overlay after reboot")
        runCatching {
            appContext.startService(Intent(appContext, OverlayService::class.java))
        }.onFailure { VisibleClockLog.e("Could not restore overlay after reboot", it) }
    }
}
