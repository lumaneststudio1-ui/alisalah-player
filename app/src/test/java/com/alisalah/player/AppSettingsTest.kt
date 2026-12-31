package com.alisalah.player

import com.alisalah.player.data.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {
    @Test
    fun roundTripKeepsFoldersAndPlaybackSettings() {
        val original = AppSettings(
            hiddenFolders = setOf("/storage/emulated/0/Private"),
            lockedFolders = setOf("/storage/emulated/0/Videos/Series", "/storage/emulated/0/DCIM"),
            autoPlayNext = false,
            skipIntroSeconds = 60
        )
        val restored = AppSettings.fromJson(original.toJson())
        assertEquals(original.lockedFolders, restored.lockedFolders)
        assertEquals(original.hiddenFolders, restored.hiddenFolders)
        assertEquals(60, restored.skipIntroSeconds)
        assertFalse(restored.autoPlayNext)
    }

    @Test
    fun subtitleSettingsAreGoneFromExportedJson() {
        val json = AppSettings().toJson()
        assertFalse(json.contains("subtitle", ignoreCase = true))
    }

    @Test
    fun legacyJsonWithSubtitleKeysStillLoads() {
        val legacy = """{"version":1,"subtitleEnabled":true,"subtitleFontSizeSp":28.0,"skipIntroSeconds":45,"lockedFolders":["/a/b"],"unknownKey":123}"""
        val parsed = AppSettings.fromJson(legacy)
        assertEquals(45, parsed.skipIntroSeconds)
        assertEquals(setOf("/a/b"), parsed.lockedFolders)
        assertTrue(parsed.autoResume)
    }
}
