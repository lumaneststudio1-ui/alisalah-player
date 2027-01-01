package com.alisalah.player

import com.alisalah.player.data.db.PlaybackHistoryEntity
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.BackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadTest {
    @Test
    fun roundTripPreservesSettingsAndHistory() {
        val payload = BackupPayload(
            settings = AppSettings(skipIntroSeconds = 40, audioDelayMs = 150),
            history = listOf(
                PlaybackHistoryEntity(
                    uri = "content://media/external/video/media/42",
                    displayName = "Ep01.mkv",
                    folderPath = "/sdcard/Series",
                    positionMs = 123_456L,
                    durationMs = 1_500_000L,
                    watched = false,
                    lastPlayedAt = 999L,
                    audioLanguage = "ar",
                    playbackSpeed = 1.25f,
                    isAudio = false
                )
            ),
            includesHistory = true
        )
        val restored = BackupPayload.fromJson(payload.toJson())
        assertTrue(restored.includesHistory)
        assertEquals(40, restored.settings.skipIntroSeconds)
        assertEquals(150, restored.settings.audioDelayMs)
        assertEquals(1, restored.history.size)
        assertEquals("ar", restored.history.first().audioLanguage)
        assertEquals(123_456L, restored.history.first().positionMs)
        assertEquals(1.25f, restored.history.first().playbackSpeed, 0.001f)
    }

    @Test
    fun legacySettingsOnlyJsonIsSupported() {
        val legacy = AppSettings(skipIntroSeconds = 55).toJson()
        val restored = BackupPayload.fromJson(legacy)
        assertFalse(restored.includesHistory)
        assertEquals(55, restored.settings.skipIntroSeconds)
        assertTrue(restored.history.isEmpty())
    }
}
