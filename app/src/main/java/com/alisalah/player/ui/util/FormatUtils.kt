package com.alisalah.player.ui.util

import java.util.Locale

object FormatUtils {
    fun formatDuration(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalSec = safeMs / 1000L
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatSignedDuration(deltaMs: Long): String {
        val sign = if (deltaMs >= 0) "+" else "-"
        return "$sign${formatDuration(kotlin.math.abs(deltaMs))}"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 ب"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f ج.ب", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f م.ب", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f ك.ب", kb)
            else -> "$bytes ب"
        }
    }

    fun formatSpeed(speed: Float): String {
        val rounded = (speed * 100).toInt() / 100f
        return if (rounded % 1f == 0f) {
            String.format(Locale.US, "%.1f×", rounded)
        } else {
            String.format(Locale.US, "%.2f×", rounded).trimEnd('0').replace(".×", "×")
        }
    }
}
