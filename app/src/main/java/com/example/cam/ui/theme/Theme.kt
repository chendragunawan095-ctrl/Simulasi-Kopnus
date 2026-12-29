package com.example.cam.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixNavy = androidx.compose.ui.graphics.Color(0xFF1F4B85)

private val KopnusposDarkColorScheme = darkColorScheme(
    primary = PosOrange,
    onPrimary = PureIvory,
    primaryContainer = PosOrangeContainer,
    onPrimaryContainer = PosOrangeSoft,
    secondary = CobaltSky,
    onSecondary = DeepObsidian,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = PureIvory,
    tertiary = GpsEmerald,
    onTertiary = DeepObsidian,
    tertiaryContainer = GpsEmeraldContainer,
    onTertiaryContainer = PureIvory,
    background = DeepObsidian,
    onBackground = PureIvory,
    surface = CorporateNavy,
    onSurface = PureIvory,
    surfaceVariant = NavySurface,
    onSurfaceVariant = SoftFrost,
    surfaceContainerLowest = DeepObsidian,
    surfaceContainerLow = CorporateNavy,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = ColorMixNavy,
    outline = NavyOutline,
    outlineVariant = NavySurfaceHigh,
    error = GpsCoral,
    onError = PureIvory,
)

private val KopnusposLightColorScheme = lightColorScheme(
    primary = PosOrange,
    onPrimary = LightSurface,
    primaryContainer = PosOrangeSoft,
    onPrimaryContainer = PosOrangeContainer,
    secondary = CobaltBlue,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = CorporateNavy,
    tertiary = GpsEmerald,
    onTertiary = LightSurface,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant,
    error = GpsCoral,
    onError = LightSurface,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KopnusposCamTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KopnusposDarkColorScheme else KopnusposLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
