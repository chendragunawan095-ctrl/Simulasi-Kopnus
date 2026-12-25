package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = KopNavy,
    onPrimary = Color.White,
    primaryContainer = KopNavyContainer,
    onPrimaryContainer = KopNavyDark,
    secondary = KopOrange,
    onSecondary = Color.White,
    secondaryContainer = KopOrangeContainer,
    onSecondaryContainer = KopOrangeDeep,
    tertiary = KopSuccess,
    onTertiary = Color.White,
    tertiaryContainer = KopSuccessContainer,
    onTertiaryContainer = Color(0xFF064228),
    error = KopDanger,
    onError = Color.White,
    errorContainer = KopDangerContainer,
    onErrorContainer = Color(0xFF7A150E),
    background = KopLightBg,
    onBackground = KopLightText,
    surface = KopLightSurface,
    onSurface = KopLightText,
    surfaceVariant = KopLightSurfaceAlt,
    onSurfaceVariant = KopLightTextMuted,
    outline = KopLightOutline,
    outlineVariant = Color(0xFFE3E9F3)
)

private val DarkColors = darkColorScheme(
    primary = KopOrangeBright,
    onPrimary = Color(0xFF2B1200),
    primaryContainer = KopDarkSurfaceAlt,
    onPrimaryContainer = Color(0xFFDDE7F8),
    secondary = KopOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF472508),
    onSecondaryContainer = Color(0xFFFFD8B8),
    tertiary = Color(0xFF5CE0A2),
    onTertiary = Color(0xFF052E1B),
    tertiaryContainer = Color(0xFF0D452B),
    onTertiaryContainer = Color(0xFFBDF7DA),
    error = Color(0xFFFF897D),
    onError = Color(0xFF4A0A05),
    errorContainer = Color(0xFF5E1610),
    onErrorContainer = Color(0xFFFFDAD6),
    background = KopDarkBg,
    onBackground = KopDarkText,
    surface = KopDarkSurface,
    onSurface = KopDarkText,
    surfaceVariant = KopDarkSurfaceAlt,
    onSurfaceVariant = KopDarkTextMuted,
    outline = KopDarkOutline,
    outlineVariant = Color(0xFF1F324F)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KopnusposTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
