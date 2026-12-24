package ai.zianrust.visibleclock

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun formatRoundTripsAllSupportedTypes() {
        val settings = mapOf<String, Any>(
            Prefs.KEY_AUTO_RESTORE to false,
            Prefs.KEY_CLOCK_SCALE to 1.25f,
            OverlayService.KEY_POS_X to 42,
            Prefs.KEY_THEME to "amoled",
            Prefs.KEY_TEXT_COLOR_CUSTOM to 0xFF10FE06.toInt(),
        )
        val entries = BackupCodec.parse(BackupCodec.format(settings))
        assertEquals(
            settings,
            entries.associate { it.key to it.value },
        )
    }

    @Test
    fun parseRejectsMalformedJson() {
        try {
            BackupCodec.parse("{not json")
            error("Expected JSONException")
        } catch (expected: JSONException) {
            // expected
        }
    }

    @Test
    fun parseSkipsUnsupportedValues() {
        val raw = """{"clockScale":1.5,"extra":[1,2],"nested":{"a":1},"themeMode":"dark"}"""
        val entries = BackupCodec.parse(raw)
        assertEquals(listOf("clockScale", "themeMode"), entries.map { it.key }.sorted())
    }

    @Test
    fun parseGroupsKnownKeysAndLabelsUnknownOnes() {
        val raw = """{"clockScale":1.5,"separateLineColors":true,"lineOrder":"time,weekday,date","customKey":7}"""
        val entries = BackupCodec.parse(raw)
        assertEquals(
            listOf(
                BackupCodec.Group.THEME,
                BackupCodec.Group.LINES,
                BackupCodec.Group.SIZE,
                BackupCodec.Group.OTHER,
            ),
            entries.map { it.group },
        )
        val clockScale = entries.first { it.key == Prefs.KEY_CLOCK_SCALE }
        assertEquals(R.string.clock_size, clockScale.labelRes)
        val unknown = entries.first { it.key == "customKey" }
        assertNull(unknown.labelRes)
        assertEquals("Custom Key", unknown.fallbackLabel)
    }

    @Test
    fun fullSelectionWithResetMissingDropsKeysAbsentFromBackup() {
        val current = mapOf<String, Any>(
            Prefs.KEY_THEME to "light",
            Prefs.KEY_CLOCK_SCALE to 2f,
            Prefs.KEY_SECOND_LINE to "dayDate",
        )
        val entries = BackupCodec.parse("""{"themeMode":"dark","clockScale":1.25}""")
        val merged = BackupCodec.merge(
            current,
            entries,
            entries.map { it.key }.toSet(),
            resetMissing = true,
        )
        assertEquals(
            mapOf<String, Any>(Prefs.KEY_THEME to "dark", Prefs.KEY_CLOCK_SCALE to 1.25f),
            merged,
        )
    }

    @Test
    fun partialSelectionKeepsCurrentValuesForIgnoredKeys() {
        val current = mapOf<String, Any>(
            Prefs.KEY_THEME to "light",
            Prefs.KEY_CLOCK_SCALE to 2f,
            Prefs.KEY_SECOND_LINE to "dayDate",
        )
        val entries = BackupCodec.parse("""{"themeMode":"dark","clockScale":1.25}""")
        val merged = BackupCodec.merge(
            current,
            entries,
            selectedKeys = setOf(Prefs.KEY_THEME),
            resetMissing = false,
        )
        assertEquals(
            mapOf<String, Any>(
                Prefs.KEY_THEME to "dark",
                Prefs.KEY_CLOCK_SCALE to 2f,
                Prefs.KEY_SECOND_LINE to "dayDate",
            ),
            merged,
        )
    }

    @Test
    fun partialSelectionWithResetMissingDropsOnlyKeysAbsentFromBackup() {
        val current = mapOf<String, Any>(
            Prefs.KEY_THEME to "light",
            Prefs.KEY_CLOCK_SCALE to 2f,
            Prefs.KEY_SECOND_LINE to "dayDate",
        )
        val entries = BackupCodec.parse("""{"themeMode":"dark","clockScale":1.25}""")
        val merged = BackupCodec.merge(
            current,
            entries,
            selectedKeys = setOf(Prefs.KEY_THEME),
            resetMissing = true,
        )
        assertEquals(
            mapOf<String, Any>(
                Prefs.KEY_THEME to "dark",
                Prefs.KEY_CLOCK_SCALE to 2f,
            ),
            merged,
        )
    }

    @Test
    fun partialSelectionWithoutResetMissingKeepsKeysAbsentFromBackup() {
        val current = mapOf<String, Any>(
            Prefs.KEY_THEME to "light",
            Prefs.KEY_SECOND_LINE to "dayDate",
        )
        val entries = BackupCodec.parse("""{"themeMode":"dark"}""")
        val merged = BackupCodec.merge(
            current,
            entries,
            selectedKeys = setOf(Prefs.KEY_THEME),
            resetMissing = false,
        )
        assertEquals(
            mapOf<String, Any>(
                Prefs.KEY_THEME to "dark",
                Prefs.KEY_SECOND_LINE to "dayDate",
            ),
            merged,
        )
    }

    @Test
    fun mergeAppliesSelectedEntriesEvenIfKeyWasNotInCurrentPrefs() {
        val entries = BackupCodec.parse("""{"separateLineSizes":true,"lineOrder":"date,time,weekday"}""")
        val merged = BackupCodec.merge(
            emptyMap<String, Any>(),
            entries,
            selectedKeys = setOf(Prefs.KEY_LINE_ORDER),
            resetMissing = true,
        )
        assertEquals(mapOf<String, Any>(Prefs.KEY_LINE_ORDER to "date,time,weekday"), merged)
        assertTrue(merged.size == 1)
    }
}
