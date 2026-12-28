package com.alisalah.player

import com.alisalah.player.ui.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("02:05", FormatUtils.formatDuration(125_000L))
    }

    @Test
    fun formatsHoursMinutesAndSeconds() {
        assertEquals("1:01:05", FormatUtils.formatDuration(3_665_000L))
    }

    @Test
    fun formatsSignedDuration() {
        assertEquals("+00:30", FormatUtils.formatSignedDuration(30_000L))
        assertEquals("-01:00", FormatUtils.formatSignedDuration(-60_000L))
    }

    @Test
    fun formatsSpeedCleanly() {
        assertEquals("2.0×", FormatUtils.formatSpeed(2.0f))
        assertEquals("1.25×", FormatUtils.formatSpeed(1.25f))
    }
}
