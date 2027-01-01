package com.alisalah.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.data.settings.ThemeMode

// One UI / Samsung palette
val OneUiBlue = Color(0xFF0381FE)
val OneUiBlueDark = Color(0xFF4C9AFF)
val OneUiLightBackground = Color(0xFFF2F2F7)
val OneUiDarkBackground = Color(0xFF000000)
val OneUiDarkSurface = Color(0xFF1C1C1E)
val OneUiDarkSurfaceHigh = Color(0xFF2C2C2E)
val OneUiLightText = Color(0xFF111417)
val OneUiSecondaryTextLight = Color(0xFF6B7280)
val OneUiSecondaryTextDark = Color(0xFFA1A1A6)
val OneUiPositive = Color(0xFF138A36)
val OneUiPositiveContainer = Color(0xFFE2F5E7)

// Kept for overlays / player compatibility
val BrandWhite = Color(0xFFFFFFFF)
val BrandPlatinum = Color(0xFFC7CCD4)

val OneUiCardShape = RoundedCornerShape(26.dp)
val OneUiMediumCardShape = RoundedCornerShape(22.dp)
val OneUiSmallShape = RoundedCornerShape(14.dp)

val LocalOneUiDark = staticCompositionLocalOf { false }

private val OneUiLightColors = lightColorScheme(
    primary = OneUiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E9FF),
    onPrimaryContainer = Color(0xFF00315F),
    inversePrimary = Color(0xFF7EB8FF),
    secondary = Color(0xFF5E6B7B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EDF5),
    onSecondaryContainer = Color(0xFF1A2735),
    tertiary = Color(0xFF2E6CB5),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD9E8FF),
    onTertiaryContainer = Color(0xFF001D36),
    background = OneUiLightBackground,
    onBackground = OneUiLightText,
    surface = Color.White,
    onSurface = OneUiLightText,
    surfaceVariant = Color(0xFFEDF0F4),
    onSurfaceVariant = OneUiSecondaryTextLight,
    surfaceTint = Color.Transparent,
    inverseSurface = OneUiDarkSurfaceHigh,
    inverseOnSurface = Color(0xFFF2F2F7),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFC9D0DA),
    outlineVariant = Color(0xFFE7EBF0),
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE9EDF2),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerLowest = Color.White
)

private val OneUiDarkColors = darkColorScheme(
    primary = OneUiBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF173A63),
    onPrimaryContainer = Color(0xFFD6E8FF),
    inversePrimary = Color(0xFF3D82F0),
    secondary = Color(0xFFA0A8B4),
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFE5E5EA),
    tertiary = Color(0xFF7DB7FF),
    onTertiary = Color(0xFF002F5F),
    tertiaryContainer = Color(0xFF1F3B5C),
    onTertiaryContainer = Color(0xFFD6E8FF),
    background = OneUiDarkBackground,
    onBackground = Color.White,
    surface = OneUiDarkSurface,
    onSurface = Color.White,
    surfaceVariant = OneUiDarkSurfaceHigh,
    onSurfaceVariant = OneUiSecondaryTextDark,
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = OneUiDarkSurface,
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF5A1A16),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF3A3A3C),
    outlineVariant = Color(0xFF2C2C2E),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2C2C2E),
    surfaceDim = Color(0xFF000000),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainerLowest = Color(0xFF000000)
)

private val OneUiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 54.sp,
        lineHeight = 62.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun isOneUiDark(themeMode: ThemeMode, systemDark: Boolean): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

private val OneUiDarkSoftColors = OneUiDarkColors.copy(
    background = Color(0xFF121214),
    surface = Color(0xFF1E1E22),
    surfaceVariant = Color(0xFF2C2C32),
    surfaceDim = Color(0xFF121214),
    surfaceContainer = Color(0xFF1E1E22),
    surfaceContainerLow = Color(0xFF1A1A1E),
    surfaceContainerLowest = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF26262C),
    surfaceContainerHighest = Color(0xFF2E2E35)
)

@Composable
fun AliSalahPlayerTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    amoledDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = isOneUiDark(themeMode, systemDark)
    val darkScheme = if (amoledDark) OneUiDarkColors else OneUiDarkSoftColors
    androidx.compose.runtime.CompositionLocalProvider(LocalOneUiDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme else OneUiLightColors,
            typography = OneUiTypography,
            shapes = OneUiShapes,
            content = content
        )
    }
}
