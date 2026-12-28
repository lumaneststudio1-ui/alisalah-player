package com.alisalah.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CyanPrimary = Color(0xFF22D3EE)
val CyanSecondary = Color(0xFF38BDF8)
val EmeraldSuccess = Color(0xFF34D399)
val AmberBoost = Color(0xFFFBBF24)
val CoralDanger = Color(0xFFFB7185)

private val AmoledColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = Color(0xFF02161B),
    primaryContainer = Color(0xFF0E3A47),
    onPrimaryContainer = Color(0xFF9AF0FF),
    secondary = CyanSecondary,
    onSecondary = Color(0xFF062030),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF07090D),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF141820),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF252C38),
    error = CoralDanger
)

private val CharcoalColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = Color(0xFF02161B),
    primaryContainer = Color(0xFF113F4E),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = CyanSecondary,
    onSecondary = Color(0xFF062030),
    background = Color(0xFF0E1117),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF151922),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF1E2430),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF2D3545),
    error = CoralDanger
)

@Composable
fun AliSalahPlayerTheme(
    amoledDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (amoledDark) AmoledColorScheme else CharcoalColorScheme
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
