package com.example.scan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KopnusLightScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavySoft,
    onPrimaryContainer = NavyDeep,
    secondary = OrangePrimary,
    onSecondary = Color.White,
    secondaryContainer = OrangeSoft,
    onSecondaryContainer = OrangeDark,
    tertiary = OrangeDeep,
    onTertiary = Color.White,
    tertiaryContainer = OrangeSoft,
    onTertiaryContainer = OrangeDark,
    background = PaperCanvas,
    onBackground = InkPrimary,
    surface = PaperWhite,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = DividerSubtle,
    outlineVariant = DividerSubtle,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonError,
)

private val KopnusDarkScheme = darkColorScheme(
    primary = NavyBright,
    onPrimary = Color.White,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = ChalkText,
    secondary = OrangePrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A2208),
    onSecondaryContainer = OrangeSoft,
    tertiary = OrangeVibrant,
    onTertiary = Color(0xFF2B1100),
    tertiaryContainer = Color(0xFF4A2208),
    onTertiaryContainer = OrangeSoft,
    background = ObsidianCanvas,
    onBackground = ChalkText,
    surface = ObsidianSurface,
    onSurface = ChalkText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ChalkSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF451616),
    onErrorContainer = Color(0xFFFECACA),
)

val KopnusShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KopnusScanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KopnusDarkScheme else KopnusLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KopnusTypography,
        shapes = KopnusShapes,
        content = content,
    )
}
