package com.alisalah.player.player

/**
 * حسابات نقية لسحب التقديم (يسهّل اختبارها وضمان ثبات النتائج).
 * تحاكي XPlayer: 22 ثانية لكل بوصة واحدة من حركة الإصبع.
 */
object SeekMath {
    const val MS_PER_INCH = 22_000f

    /** إزاحة التقديم بالمللي ثانية مقابل مسافة حركة الإصبع بالبكسل وكثافة الشاشة (dpi). */
    fun gestureSeekDeltaMs(dxPx: Float, dpi: Float): Long {
        if (dpi <= 0f) return 0L
        return (dxPx / dpi * MS_PER_INCH).toLong()
    }

    /** الهدف النهائي للسحب مع تقييده بين بداية الفيديو ونهايته. */
    fun gestureSeekTarget(startPosMs: Long, dxPx: Float, dpi: Float, durationMs: Long): Long {
        val maxDur = durationMs.coerceAtLeast(0L)
        return (startPosMs.coerceAtLeast(0L) + gestureSeekDeltaMs(dxPx, dpi))
            .coerceIn(0L, maxDur)
    }

    /** هدف شريط التقديم السفلي انطلاقاً من النسبة (0..1). */
    fun sliderTarget(fraction: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return (fraction.coerceIn(0f, 1f) * durationMs.toFloat()).toLong()
    }
}
