package com.alisalah.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Luxury monochrome Black & White brand palette
val BrandWhite = Color(0xFFFFFFFF)
val BrandPlatinum = Color(0xFFD4D4D8)
val BrandSilver = Color(0xFFA1A1AA)
val BrandGraphite = Color(0xFF27272A)
val BrandObsidian = Color(0xFF0A0A0C)

private val AmoledColorScheme = darkColorScheme(
    primary = BrandWhite,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1F1F23),
    onPrimaryContainer = BrandWhite,
    secondary = BrandPlatinum,
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF18181B),
    onSecondaryContainer = BrandWhite,
    background = Color(0xFF000000),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF0A0A0C),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF18181B),
    onSurfaceVariant = BrandSilver,
    outline = Color(0xFF2E2E33),
    outlineVariant = Color(0xFF1F1F23),
    error = Color(0xFFE4E4E7),
    onError = Color(0xFF000000)
)

private val CharcoalColorScheme = darkColorScheme(
    primary = BrandWhite,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF26262A),
    onPrimaryContainer = BrandWhite,
    secondary = BrandPlatinum,
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF202024),
    onSecondaryContainer = BrandWhite,
    background = Color(0xFF0C0C0E),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF141417),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF1E1E22),
    onSurfaceVariant = BrandSilver,
    outline = Color(0xFF323238),
    outlineVariant = Color(0xFF242429),
    error = Color(0xFFE4E4E7),
    onError = Color(0xFF000000)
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
