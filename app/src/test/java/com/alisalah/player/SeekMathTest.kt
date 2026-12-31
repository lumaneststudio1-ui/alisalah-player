package com.alisalah.player

import com.alisalah.player.player.SeekMath
import org.junit.Assert.assertEquals
import org.junit.Test

class SeekMathTest {
    @Test
    fun gestureDeltaUsesSensitivityRanges() {
        assertEquals(30_000L, SeekMath.gestureSeekDeltaMs(0.5f, 1))
        assertEquals(55_000L, SeekMath.gestureSeekDeltaMs(0.5f, 2))
        assertEquals(90_000L, SeekMath.gestureSeekDeltaMs(0.5f, 3))
    }

    @Test
    fun gestureTargetClampsToVideoBounds() {
        assertEquals(0L, SeekMath.gestureSeekTarget(10_000L, -1f, 2, 100_000L))
        assertEquals(100_000L, SeekMath.gestureSeekTarget(90_000L, 1f, 2, 100_000L))
        assertEquals(32_000L, SeekMath.gestureSeekTarget(20_000L, 0.2f, 1, 100_000L))
    }

    @Test
    fun gestureTargetHandlesUnknownDuration() {
        assertEquals(0L, SeekMath.gestureSeekTarget(5_000L, 0.5f, 2, 0L))
    }

    @Test
    fun sliderTargetClampsFraction() {
        assertEquals(50_000L, SeekMath.sliderTarget(0.5f, 100_000L))
        assertEquals(0L, SeekMath.sliderTarget(-1f, 100_000L))
        assertEquals(100_000L, SeekMath.sliderTarget(2f, 100_000L))
        assertEquals(0L, SeekMath.sliderTarget(0.5f, 0L))
    }
}
