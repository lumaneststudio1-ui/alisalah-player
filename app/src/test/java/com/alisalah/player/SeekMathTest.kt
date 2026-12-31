package com.alisalah.player

import com.alisalah.player.player.SeekMath
import org.junit.Assert.assertEquals
import org.junit.Test

class SeekMathTest {
    @Test
    fun gestureDeltaUsesXPlayerPace() {
        // 400 بكسل على شاشة 400dpi = بوصة واحدة = 22 ثانية
        assertEquals(22_000L, SeekMath.gestureSeekDeltaMs(400f, 400f))
        assertEquals(-11_000L, SeekMath.gestureSeekDeltaMs(-200f, 400f))
        assertEquals(0L, SeekMath.gestureSeekDeltaMs(100f, 0f))
    }

    @Test
    fun gestureTargetClampsToVideoBounds() {
        assertEquals(0L, SeekMath.gestureSeekTarget(10_000L, -400f, 400f, 100_000L))
        assertEquals(100_000L, SeekMath.gestureSeekTarget(90_000L, 400f, 400f, 100_000L))
        assertEquals(31_000L, SeekMath.gestureSeekTarget(20_000L, 200f, 400f, 100_000L))
    }

    @Test
    fun gestureTargetHandlesUnknownDuration() {
        assertEquals(0L, SeekMath.gestureSeekTarget(5_000L, 100f, 400f, 0L))
    }

    @Test
    fun sliderTargetClampsFraction() {
        assertEquals(50_000L, SeekMath.sliderTarget(0.5f, 100_000L))
        assertEquals(0L, SeekMath.sliderTarget(-1f, 100_000L))
        assertEquals(100_000L, SeekMath.sliderTarget(2f, 100_000L))
        assertEquals(0L, SeekMath.sliderTarget(0.5f, 0L))
    }
}
