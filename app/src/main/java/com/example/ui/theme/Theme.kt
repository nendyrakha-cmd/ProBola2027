package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = Color(0xFF042218),
    primaryContainer = TurfEmeraldSoft,
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = SkyAway,
    onSecondary = Color(0xFF062333),
    secondaryContainer = SkyAwaySoft,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = StadiumLime,
    onTertiary = Color(0xFF1A2E05),
    tertiaryContainer = Color(0xFF283A10),
    onTertiaryContainer = Color(0xFFD9F99D),
    background = PitchObsidian,
    onBackground = TextPrimaryDark,
    surface = PitchSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = PitchCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = PitchObsidian,
    surfaceContainerLow = PitchNight,
    surfaceContainer = PitchSurface,
    surfaceContainerHigh = PitchCard,
    surfaceContainerHighest = PitchCardHigh,
    outline = PitchOutline,
    outlineVariant = PitchOutlineSoft,
    error = CrimsonLive,
    onError = Color.White,
    errorContainer = CrimsonLiveSoft,
    onErrorContainer = Color(0xFFFCA5A5),
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF65A30D),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val PitchShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PitchIQTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = PitchShapes,
        content = content
    )
}
