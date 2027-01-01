package com.alisalah.player

import com.alisalah.player.player.SleepTimerMath
import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerMathTest {
    @Test
    fun fadeOutScalesLinearlyInFinalWindow() {
        assertEquals(1f, SleepTimerMath.fadeVolumeMultiplier(60_000L), 0.001f)
        assertEquals(1f, SleepTimerMath.fadeVolumeMultiplier(30_000L), 0.001f)
        assertEquals(0.5f, SleepTimerMath.fadeVolumeMultiplier(15_000L), 0.001f)
        assertEquals(0f, SleepTimerMath.fadeVolumeMultiplier(0L), 0.001f)
    }

    @Test
    fun disabledFadeAlwaysReturnsFullVolume() {
        assertEquals(1f, SleepTimerMath.fadeVolumeMultiplier(5_000L, fadeEnabled = false), 0.001f)
        assertEquals(1f, SleepTimerMath.fadeVolumeMultiplier(1_000L, fadeEnabled = false), 0.001f)
    }
}
