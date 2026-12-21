package ai.zianrust.visibleclock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BootRestoreTest {

    @Test
    fun restoresAfterBootWhenOverlayWasRunningAndPermissionIsGranted() {
        assertTrue(BootRestore.shouldRestore(BootRestore.ACTION_BOOT_COMPLETED, true, true))
    }

    @Test
    fun restoresAfterQuickBootEvents() {
        assertTrue(BootRestore.shouldRestore(BootRestore.ACTION_QUICKBOOT_POWERON, true, true))
        assertTrue(
            BootRestore.shouldRestore(BootRestore.ACTION_HTC_QUICKBOOT_POWERON, true, true),
        )
    }

    @Test
    fun doesNotRestoreWhenOverlayWasStoppedBeforeReboot() {
        assertFalse(BootRestore.shouldRestore(BootRestore.ACTION_BOOT_COMPLETED, false, true))
    }

    @Test
    fun doesNotRestoreWhenOverlayPermissionWasRevoked() {
        assertFalse(BootRestore.shouldRestore(BootRestore.ACTION_BOOT_COMPLETED, true, false))
    }

    @Test
    fun ignoresUnrelatedOrMissingActions() {
        assertFalse(BootRestore.shouldRestore("android.intent.action.TIME_SET", true, true))
        assertFalse(BootRestore.shouldRestore(null, true, true))
    }

    @Test
    fun doesNotRestoreWhenAutoBootToggleIsDisabled() {
        assertFalse(BootRestore.shouldRestore(BootRestore.ACTION_BOOT_COMPLETED, true, true, false))
    }

    @Test
    fun restoresAfterAppUpdateWhenOverlayWasRunning() {
        assertTrue(BootRestore.shouldRestore(BootRestore.ACTION_MY_PACKAGE_REPLACED, true, true))
    }

    @Test
    fun restoresAfterAppUpdateEvenWhenAutoBootToggleIsDisabled() {
        assertTrue(BootRestore.shouldRestore(BootRestore.ACTION_MY_PACKAGE_REPLACED, true, true, false))
    }

    @Test
    fun doesNotRestoreAfterAppUpdateWhenOverlayWasStopped() {
        assertFalse(BootRestore.shouldRestore(BootRestore.ACTION_MY_PACKAGE_REPLACED, false, true))
    }

    @Test
    fun doesNotRestoreAfterAppUpdateWithoutOverlayPermission() {
        assertFalse(BootRestore.shouldRestore(BootRestore.ACTION_MY_PACKAGE_REPLACED, true, false))
    }
}
