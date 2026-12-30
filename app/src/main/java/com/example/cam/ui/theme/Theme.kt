package com.example.cam.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppThemeConfig
import com.example.ui.theme.palette
import com.example.ui.theme.toColorScheme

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
    val globalStyle = LocalAppThemeConfig.current.style
    val colorScheme = remember(globalStyle, darkTheme) {
        globalStyle.palette(dark = darkTheme).toColorScheme()
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
