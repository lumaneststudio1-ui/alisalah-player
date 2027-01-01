package com.alisalah.player

import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.LibraryTab
import com.alisalah.player.data.settings.PlayerRepeatMode
import com.alisalah.player.data.settings.SystemBarsMode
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
            customRootFolders = setOf("/storage/emulated/0/Secret"),
            autoPlayNext = false,
            skipIntroSeconds = 60,
            seriesSkipIntroSeconds = mapOf("/videos/a|show" to 45),
            rememberSpeedPerFile = true,
            sleepFadeOutEnabled = false,
            repeatMode = PlayerRepeatMode.ALL,
            shuffleEnabled = true,
            systemBarsMode = SystemBarsMode.WITH_CONTROLS,
            audioDelayMs = 250,
            minVideoDurationSec = 15,
            defaultTab = LibraryTab.FOLDERS,
            amoledDark = false
        )
        val restored = AppSettings.fromJson(original.toJson())
        assertEquals(original.lockedFolders, restored.lockedFolders)
        assertEquals(original.hiddenFolders, restored.hiddenFolders)
        assertEquals(original.customRootFolders, restored.customRootFolders)
        assertEquals(60, restored.skipIntroSeconds)
        assertEquals(45, restored.effectiveSkipIntroSeconds("/videos/a|show"))
        assertEquals(60, restored.effectiveSkipIntroSeconds("/videos/other|show"))
        assertFalse(restored.autoPlayNext)
        assertTrue(restored.rememberSpeedPerFile)
        assertFalse(restored.sleepFadeOutEnabled)
        assertEquals(PlayerRepeatMode.ALL, restored.repeatMode)
        assertTrue(restored.shuffleEnabled)
        assertEquals(SystemBarsMode.WITH_CONTROLS, restored.systemBarsMode)
        assertEquals(250, restored.audioDelayMs)
        assertEquals(15, restored.minVideoDurationSec)
        assertEquals(LibraryTab.FOLDERS, restored.defaultTab)
        assertFalse(restored.amoledDark)
    }

    @Test
    fun defaultSystemBarsModeKeepsBarsVisible() {
        assertEquals(SystemBarsMode.ALWAYS_VISIBLE, AppSettings().systemBarsMode)
        assertTrue(AppSettings().backgroundPlayOnHome)
        assertFalse(AppSettings().autoPipOnExit)
    }

    @Test
    fun preV5JsonMigratesToBackgroundPlaybackByDefault() {
        val v4 = """{"version":4,"backgroundPlayOnHome":false,"autoPipOnExit":true,"skipIntroSeconds":45}"""
        val migrated = AppSettings.fromJson(v4)
        assertTrue(migrated.backgroundPlayOnHome)
        assertFalse(migrated.autoPipOnExit)
        assertEquals(45, migrated.skipIntroSeconds)

        val v5 = """{"version":5,"backgroundPlayOnHome":false,"autoPipOnExit":true}"""
        val kept = AppSettings.fromJson(v5)
        assertFalse(kept.backgroundPlayOnHome)
        assertTrue(kept.autoPipOnExit)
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
        assertEquals(SystemBarsMode.ALWAYS_VISIBLE, parsed.systemBarsMode)
    }
}
