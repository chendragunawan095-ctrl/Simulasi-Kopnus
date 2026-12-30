package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KopnusposTheme(
    darkTheme: Boolean = false,
    themeStyle: AppThemeStyle = AppThemeStyle.CURVED_DYNAMIC,
    batikMotif: BatikMotif = BatikMotif.KAWUNG,
    content: @Composable () -> Unit
) {
    val palette = remember(themeStyle, darkTheme) { themeStyle.palette(dark = darkTheme) }
    val colorScheme = remember(palette) { palette.toColorScheme() }
    val config = remember(themeStyle, batikMotif, darkTheme) {
        ThemeConfig(style = themeStyle, batikMotif = batikMotif, darkMode = darkTheme)
    }

    CompositionLocalProvider(
        LocalAppThemeConfig provides config,
        LocalAppPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
