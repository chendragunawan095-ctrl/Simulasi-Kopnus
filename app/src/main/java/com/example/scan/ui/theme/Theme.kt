package com.example.scan.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig
import com.example.ui.theme.palette
import com.example.ui.theme.toColorScheme

val KopnusShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KopnusScanTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val config = LocalAppThemeConfig.current
    val effectiveDark = darkTheme ?: config.darkMode
    val effectivePalette = remember(config.style, effectiveDark) {
        config.style.palette(dark = effectiveDark)
    }
    val colorScheme = remember(effectivePalette) {
        effectivePalette.toColorScheme()
    }
    val effectiveConfig = remember(config.style, config.batikMotif, effectiveDark) {
        config.copy(darkMode = effectiveDark)
    }
    CompositionLocalProvider(
        LocalAppThemeConfig provides effectiveConfig,
        LocalAppPalette provides effectivePalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KopnusTypography,
            shapes = KopnusShapes,
            content = content,
        )
    }
}
