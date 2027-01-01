package com.alisalah.player

import com.alisalah.player.player.PipMath
import org.junit.Assert.assertEquals
import org.junit.Test

class PipMathTest {
    @Test
    fun fallsBackToSixteenByNineWhenUnknown() {
        assertEquals(16 to 9, PipMath.clampedAspectRatio(0, 0))
        assertEquals(16 to 9, PipMath.clampedAspectRatio(-1, 1080))
    }

    @Test
    fun clampsUltraWideAndTallRatiosToAndroidBounds() {
        val (wideNum, wideDen) = PipMath.clampedAspectRatio(4000, 1000)
        assertEquals(2.38f, wideNum.toFloat() / wideDen, 0.01f)

        val (tallNum, tallDen) = PipMath.clampedAspectRatio(500, 4000)
        assertEquals(1f / 2.38f, tallNum.toFloat() / tallDen, 0.01f)

        val (normalNum, normalDen) = PipMath.clampedAspectRatio(1920, 1080)
        assertEquals(16f / 9f, normalNum.toFloat() / normalDen, 0.01f)
    }
}
