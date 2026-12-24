package ai.zianrust.visibleclock

import org.junit.Assert.assertEquals
import org.junit.Test

class LoggingConfigTest {

    @Test
    fun loggingDefaultFollowsVersionName() {
        val isDevBuild = BuildConfig.VERSION_NAME.contains("-dev")
        assertEquals(isDevBuild, BuildConfig.DEV_BUILD)
        assertEquals(isDevBuild, BuildConfig.DEV_LOGGING_DEFAULT)
    }
}
