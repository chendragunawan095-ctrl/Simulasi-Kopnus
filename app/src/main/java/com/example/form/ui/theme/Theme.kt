package com.example.form.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = KopnusNavy,
    onPrimary = PureWhite,
    primaryContainer = KopnusNavyContainer,
    onPrimaryContainer = KopnusNavyDark,
    secondary = PosOrange,
    onSecondary = PureWhite,
    secondaryContainer = PosOrangeContainer,
    onSecondaryContainer = PosOrangeDark,
    tertiary = EmeraldReady,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldReady,
    background = PaperSurface,
    onBackground = TextPrimary,
    surface = PureWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFECF1F8),
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = HairlineSubtle,
    error = ErrorRed,
    errorContainer = ErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = KopnusNavyDark,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkOnSurface,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF3E1800),
    secondaryContainer = Color(0xFF562300),
    onSecondaryContainer = Color(0xFFFFDCC4),
    tertiary = Color(0xFF7ADFB5),
    onTertiary = Color(0xFF003823),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = Color(0xFF2B4361),
    outlineVariant = Color(0xFF1F334C)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KopnusFormTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
