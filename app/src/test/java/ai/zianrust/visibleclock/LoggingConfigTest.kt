package ai.zianrust.visibleclock

import org.junit.Assert.assertTrue
import org.junit.Test

class LoggingConfigTest {

    @Test
    fun devBuildEnablesLoggingByDefault() {
        assertTrue(BuildConfig.VERSION_NAME.contains("-dev"))
        assertTrue(BuildConfig.DEV_LOGGING_DEFAULT)
    }
}
