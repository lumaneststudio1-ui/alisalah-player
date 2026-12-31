package com.alisalah.player.player

/**
 * حسابات نقية لسحب التقديم (يسهّل اختبارها وضمان ثبات النتائج).
 */
object SeekMath {
    const val HORIZONTAL_SEEK_RANGE_SEC_CALM = 60f
    const val HORIZONTAL_SEEK_RANGE_SEC_NORMAL = 110f
    const val HORIZONTAL_SEEK_RANGE_SEC_FAST = 180f

    fun seekRangeSeconds(sensitivity: Int): Float = when (sensitivity) {
        1 -> HORIZONTAL_SEEK_RANGE_SEC_CALM
        3 -> HORIZONTAL_SEEK_RANGE_SEC_FAST
        else -> HORIZONTAL_SEEK_RANGE_SEC_NORMAL
    }

    /** إزاحة التقديم بالمللي ثانية مقابل نسبة السحب من عرض الشاشة. */
    fun gestureSeekDeltaMs(dxFraction: Float, sensitivity: Int): Long {
        return (dxFraction * seekRangeSeconds(sensitivity) * 1000f).toLong()
    }

    /** الهدف النهائي للسحب مع تقييده بين بداية الفيديو ونهايته. */
    fun gestureSeekTarget(startPosMs: Long, dxFraction: Float, sensitivity: Int, durationMs: Long): Long {
        val maxDur = durationMs.coerceAtLeast(0L)
        return (startPosMs.coerceAtLeast(0L) + gestureSeekDeltaMs(dxFraction, sensitivity))
            .coerceIn(0L, maxDur)
    }

    /** هدف شريط التقديم السفلي انطلاقاً من النسبة (0..1). */
    fun sliderTarget(fraction: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return (fraction.coerceIn(0f, 1f) * durationMs.toFloat()).toLong()
    }
}
