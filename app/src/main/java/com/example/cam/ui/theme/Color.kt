package com.example.cam.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalAppPalette

// Static brand colors strictly reserved for exported photo stamp previews (must match StampRenderer JPEG output).
val StampPosOrange = Color(0xFFFF6B1A)
val StampPosOrangeSoft = Color(0xFFFFE6D6)
val StampCorporateNavy = Color(0xFF0B2244)
val StampGlassDark = Color(0xCC06152B)
val StampGlassDarkStrong = Color(0xEA0A1F3D)
val StampGlassBorder = Color(0x66FF6B1A)

// Dynamic theme-synchronized UI tokens for KopnusCam screens, bars, sheets, and controls.
// Dark hero surfaces keep white text crisp and legible across all 7 global themes.
val PosOrange: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accent

val PosOrangeBright: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright

val PosOrangeSoft: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentGlow

val PosOrangeContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentDeep.copy(alpha = 0.52f)

val CorporateNavy: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroMid

val DeepObsidian: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroDark

val NavySurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroLight

val NavySurfaceHigh: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroLight.copy(alpha = 0.88f)

val NavyOutline: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentGlow.copy(alpha = 0.30f)

val CobaltBlue: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroLight

val CobaltSky: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accentBright

val CobaltContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroMid

val GpsEmerald = Color(0xFF10B981)
val GpsEmeraldContainer = Color(0xFF063A29)
val GpsAmber = Color(0xFFF59E0B)
val GpsCoral = Color(0xFFEF4444)

val PureIvory = Color(0xFFF8FAFC)
val SoftFrost = Color(0xFFE2ECFA)
val SlateMuted = Color(0xFFB6C6DB)
val SlateDark = Color(0xFF475569)

// Light mode complementary surfaces
val LightBackground: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.background

val LightSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surface

val LightSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surfaceVariant

val LightOutline: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.outline

val LightOnSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onSurface

val LightOnSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onSurfaceVariant

// Translucent viewfinder glass tokens synced to active theme hero & accent colors
val GlassDark: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroDark.copy(alpha = 0.82f)

val GlassDarkStrong: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroMid.copy(alpha = 0.92f)

val GlassBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.accent.copy(alpha = 0.45f)

val ScrimOverlay: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroDark.copy(alpha = 0.68f)
