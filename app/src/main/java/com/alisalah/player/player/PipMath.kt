package com.alisalah.player.player

/**
 * حسابات نقية لنسبة أبعاد نافذة صورة داخل صورة (PiP) ضمن الحدود المسموحة في أندرويد (1/2.39 .. 2.39).
 */
object PipMath {
    private const val MIN_RATIO = 1f / 2.38f
    private const val MAX_RATIO = 2.38f

    /** يرجع زوج (numerator, denominator) متوافق مع `Rational` وضمن حدود أندرويد. */
    fun clampedAspectRatio(videoWidth: Int, videoHeight: Int): Pair<Int, Int> {
        if (videoWidth <= 0 || videoHeight <= 0) return 16 to 9
        val ratio = videoWidth.toFloat() / videoHeight.toFloat()
        val clamped = ratio.coerceIn(MIN_RATIO, MAX_RATIO)
        val base = 1000
        return (clamped * base).toInt().coerceAtLeast(1) to base
    }
}
