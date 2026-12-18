package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BenkanLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SahelEmerald,
    onSecondary = Color.White,
    secondaryContainer = SahelEmeraldContainer,
    onSecondaryContainer = OnSahelEmeraldContainer,
    tertiary = MaliGold,
    onTertiary = Color.White,
    tertiaryContainer = MaliGoldContainer,
    onTertiaryContainer = OnMaliGoldContainer,
    background = WarmIvoryBackground,
    onBackground = EspressoOnBackground,
    surface = WarmIvoryBackground,
    onSurface = EspressoOnBackground,
    surfaceVariant = WarmSandSurface,
    onSurfaceVariant = MutedEarthText,
    surfaceContainerLowest = WarmCardSurface,
    surfaceContainerLow = WarmIvoryBackground,
    surfaceContainer = WarmSandSurface,
    surfaceContainerHigh = Color(0xFFEDE1D4),
    outline = WarmOutline,
    outlineVariant = Color(0xFFEBE1D7),
    error = StatusDanger,
    onError = Color.White
)

private val BenkanDarkColorScheme = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = Color(0xFF5D1900),
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = DarkEmerald,
    onSecondary = Color(0xFF00382B),
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = SahelEmeraldContainer,
    tertiary = DarkGold,
    onTertiary = Color(0xFF422B00),
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = MaliGoldContainer,
    background = DarkEspressoBackground,
    onBackground = WarmLightText,
    surface = DarkSurface,
    onSurface = WarmLightText,
    surfaceVariant = DarkCardSurface,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = Color(0xFF100D0B),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkCardSurface,
    surfaceContainerHigh = Color(0xFF332A25),
    outline = DarkOutline,
    outlineVariant = Color(0xFF362D28),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val BenkanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BenkanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BenkanDarkColorScheme else BenkanLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BenkanTypography,
        shapes = BenkanShapes,
        content = content
    )
}
