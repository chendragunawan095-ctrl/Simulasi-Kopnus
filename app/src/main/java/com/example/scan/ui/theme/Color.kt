package com.example.scan.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalAppPalette

// Dynamic theme-synchronized tokens: every Kopnus Scan screen follows the global app theme & light/dark mode.
val NavyDeep: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroDark

val NavyPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroMid

val NavyMid: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroLight

val NavyBright: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright

val NavySoft: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.primaryContainer

val NavyMist: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surfaceVariant

val OrangePrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accent

val OrangeVibrant: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright

val OrangeDeep: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentDeep

val OrangeSoft: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentContainer

val OrangeDark = Color(0xFF7A2D03)

// Shared Hero / Corporate Header tokens (synchronized with active global theme)
val BrandHeroTop: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroDark

val BrandHeroBottom: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroMid

val BrandOrangeAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accent

val BrandOrangeGlow: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright

// Light Neutrals
val PaperCanvas: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.background

val PaperWhite: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surface

val PaperSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surfaceVariant

val InkPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onBackground

val InkSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onSurfaceVariant

val InkMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onSurfaceVariant.copy(alpha = 0.78f)

val DividerSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.outlineVariant

// Dark Neutrals
val ObsidianCanvas: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.background

val ObsidianSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surface

val ObsidianSurfaceHigh: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surfaceVariant

val ObsidianOutline: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.outline

val ChalkText: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onBackground

val ChalkSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onSurfaceVariant

// Semantic
val CrimsonError = Color(0xFFDC2626)
val CrimsonSoft = Color(0xFFFEE2E2)

// Scanner overlay accent
val ScanAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright
