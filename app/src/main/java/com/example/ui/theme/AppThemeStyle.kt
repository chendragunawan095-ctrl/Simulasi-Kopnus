package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Subtle Indonesian Batik shadow/watermark motifs drawn purely via Canvas
 * (zero external image assets, crisp at any density, 100% offline).
 */
enum class BatikMotif(
    val id: String,
    val label: String,
    val shortDesc: String
) {
    NONE("none", "Polos", "Tanpa bayang batik"),
    KAWUNG("kawung", "Kawung", "4 kelopak klasik Jawa"),
    PARANG("parang", "Parang", "Gelombang diagonal tegas"),
    MEGA_MENDUNG("mega_mendung", "Mega Mendung", "Lapisan awan Cirebon"),
    KAWUNG_PARANG("kawung_parang", "Kawung & Parang", "Paduan elegan Nusantara");

    companion object {
        fun fromId(id: String?): BatikMotif =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KAWUNG
    }
}

/**
 * Global theme styles synchronized across the main app AND all 3 sub-apps
 * (KopnusForm, KopnusCam, Kopnus Scan).
 */
enum class AppThemeStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val defaultBatik: BatikMotif
) {
    CURVED_DYNAMIC(
        id = "curved_dynamic",
        displayName = "Curved Dynamic",
        subtitle = "Navy & Oranye Kopnuspos modern",
        defaultBatik = BatikMotif.KAWUNG
    ),
    BATIK_NUSANTARA(
        id = "batik_nusantara",
        displayName = "Batik Nusantara",
        subtitle = "Sogan hangat, emas & Kawung-Parang",
        defaultBatik = BatikMotif.KAWUNG_PARANG
    ),
    EXECUTIVE_GLASS(
        id = "executive_glass",
        displayName = "Executive Glass",
        subtitle = "Biru tua elektrik & kilau elegan",
        defaultBatik = BatikMotif.NONE
    ),
    ROYAL_EMERALD(
        id = "royal_emerald",
        displayName = "Royal Emerald",
        subtitle = "Hijau zamrud & aksen emas hangat",
        defaultBatik = BatikMotif.MEGA_MENDUNG
    ),
    SOFT_CLAY(
        id = "soft_clay",
        displayName = "Soft Clay",
        subtitle = "Putih lapang & oranye pastel lembut",
        defaultBatik = BatikMotif.NONE
    ),
    MIDNIGHT_GOLD(
        id = "midnight_gold",
        displayName = "Midnight Gold",
        subtitle = "Hitam kebiruan & emas sampanye",
        defaultBatik = BatikMotif.KAWUNG
    ),
    AURORA_OCEAN(
        id = "aurora_ocean",
        displayName = "Aurora Ocean",
        subtitle = "Biru safir, toska & gelombang awan",
        defaultBatik = BatikMotif.MEGA_MENDUNG
    );

    companion object {
        fun fromId(id: String?): AppThemeStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CURVED_DYNAMIC
    }
}

data class AppPalette(
    val style: AppThemeStyle,
    val isDark: Boolean,
    val heroDark: Color,
    val heroMid: Color,
    val heroLight: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentBright: Color,
    val accentGlow: Color,
    val accentContainer: Color,
    val primaryContainer: Color,
    val secondaryCardStart: Color,
    val secondaryCardEnd: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val batikColor: Color,
    val batikHeaderColor: Color,
    val isSoftClay: Boolean = false
)

data class ThemeConfig(
    val style: AppThemeStyle = AppThemeStyle.CURVED_DYNAMIC,
    val batikMotif: BatikMotif = BatikMotif.KAWUNG,
    val darkMode: Boolean = false
)

val LocalAppThemeConfig = staticCompositionLocalOf { ThemeConfig() }
val LocalAppPalette = staticCompositionLocalOf { AppThemeStyle.CURVED_DYNAMIC.palette(dark = false) }

fun AppThemeStyle.palette(dark: Boolean): AppPalette = when (this) {
    AppThemeStyle.CURVED_DYNAMIC -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = KopNavyDark,
            heroMid = KopNavy,
            heroLight = KopNavyRoyal,
            accent = KopOrange,
            accentDeep = KopOrangeDeep,
            accentBright = KopOrangeBright,
            accentGlow = KopOrangeGlow,
            accentContainer = KopOrangeContainer,
            primaryContainer = KopNavyContainer,
            secondaryCardStart = KopOrange,
            secondaryCardEnd = Color(0xFFD45200),
            background = KopLightBg,
            surface = KopLightSurface,
            surfaceVariant = KopLightSurfaceAlt,
            onBackground = KopLightText,
            onSurface = KopLightText,
            onSurfaceVariant = KopLightTextMuted,
            outline = KopLightOutline,
            outlineVariant = Color(0xFFE3E9F3),
            batikColor = KopNavy,
            batikHeaderColor = Color.White
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF051229),
            heroMid = KopNavyDark,
            heroLight = KopNavy,
            accent = KopOrange,
            accentDeep = KopOrangeDeep,
            accentBright = KopOrangeBright,
            accentGlow = KopOrangeGlow,
            accentContainer = Color(0xFF472508),
            primaryContainer = KopDarkSurfaceAlt,
            secondaryCardStart = KopOrangeDeep,
            secondaryCardEnd = KopOrange,
            background = KopDarkBg,
            surface = KopDarkSurface,
            surfaceVariant = KopDarkSurfaceAlt,
            onBackground = KopDarkText,
            onSurface = KopDarkText,
            onSurfaceVariant = KopDarkTextMuted,
            outline = KopDarkOutline,
            outlineVariant = Color(0xFF1F324F),
            batikColor = KopOrangeGlow,
            batikHeaderColor = KopOrangeGlow
        )
    }

    AppThemeStyle.BATIK_NUSANTARA -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF2B1810),
            heroMid = Color(0xFF4A2C1D),
            heroLight = Color(0xFF6B4128),
            accent = Color(0xFFC68A2E),
            accentDeep = Color(0xFF9A6619),
            accentBright = Color(0xFFE3AE52),
            accentGlow = Color(0xFFF3CF82),
            accentContainer = Color(0xFFFBF0D9),
            primaryContainer = Color(0xFFEFE4D6),
            secondaryCardStart = Color(0xFFB57B22),
            secondaryCardEnd = Color(0xFF7B4D10),
            background = Color(0xFFFAF6F0),
            surface = Color(0xFFFFFDF9),
            surfaceVariant = Color(0xFFF2EBE0),
            onBackground = Color(0xFF24160F),
            onSurface = Color(0xFF24160F),
            onSurfaceVariant = Color(0xFF6B5748),
            outline = Color(0xFFDCCBB8),
            outlineVariant = Color(0xFFE9DCCB),
            batikColor = Color(0xFF7A4E2A),
            batikHeaderColor = Color(0xFFF3CF82)
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF170D08),
            heroMid = Color(0xFF2A180F),
            heroLight = Color(0xFF462819),
            accent = Color(0xFFD99F3D),
            accentDeep = Color(0xFFA9741D),
            accentBright = Color(0xFFF0BE62),
            accentGlow = Color(0xFFF9D996),
            accentContainer = Color(0xFF3E2B0E),
            primaryContainer = Color(0xFF2F2018),
            secondaryCardStart = Color(0xFF9B6816),
            secondaryCardEnd = Color(0xFFD99F3D),
            background = Color(0xFF120C08),
            surface = Color(0xFF1E1510),
            surfaceVariant = Color(0xFF2C1F17),
            onBackground = Color(0xFFF9F1E7),
            onSurface = Color(0xFFF9F1E7),
            onSurfaceVariant = Color(0xFFCBB6A2),
            outline = Color(0xFF4B3729),
            outlineVariant = Color(0xFF38281D),
            batikColor = Color(0xFFE3AE52),
            batikHeaderColor = Color(0xFFF3CF82)
        )
    }

    AppThemeStyle.EXECUTIVE_GLASS -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF0A192F),
            heroMid = Color(0xFF112C54),
            heroLight = Color(0xFF1E497E),
            accent = Color(0xFF2E86DE),
            accentDeep = Color(0xFF185EA8),
            accentBright = Color(0xFF54A0FF),
            accentGlow = Color(0xFF8CC5FF),
            accentContainer = Color(0xFFDCEEFF),
            primaryContainer = Color(0xFFE2ECF8),
            secondaryCardStart = Color(0xFF1B6EC2),
            secondaryCardEnd = Color(0xFF0D4480),
            background = Color(0xFFF1F5FB),
            surface = Color(0xFAFFFFFF),
            surfaceVariant = Color(0xFFE5EEF8),
            onBackground = Color(0xFF0B192C),
            onSurface = Color(0xFF0B192C),
            onSurfaceVariant = Color(0xFF4A607A),
            outline = Color(0xFFCAD8EB),
            outlineVariant = Color(0xFFDCE6F4),
            batikColor = Color(0xFF1D4E89),
            batikHeaderColor = Color(0xFF9ED0FF)
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF060E1C),
            heroMid = Color(0xFF0E203C),
            heroLight = Color(0xFF183663),
            accent = Color(0xFF4CA3FF),
            accentDeep = Color(0xFF2074CC),
            accentBright = Color(0xFF7BC0FF),
            accentGlow = Color(0xFFAAD6FF),
            accentContainer = Color(0xFF123254),
            primaryContainer = Color(0xFF182A44),
            secondaryCardStart = Color(0xFF1A5494),
            secondaryCardEnd = Color(0xFF2E86DE),
            background = Color(0xFF070F1C),
            surface = Color(0xFF0F1D32),
            surfaceVariant = Color(0xFF182B46),
            onBackground = Color(0xFFEDF4FF),
            onSurface = Color(0xFFEDF4FF),
            onSurfaceVariant = Color(0xFF9CB4D4),
            outline = Color(0xFF284266),
            outlineVariant = Color(0xFF1E324F),
            batikColor = Color(0xFF7BC0FF),
            batikHeaderColor = Color(0xFFAAD6FF)
        )
    }

    AppThemeStyle.ROYAL_EMERALD -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF063126),
            heroMid = Color(0xFF0B4F3D),
            heroLight = Color(0xFF146F56),
            accent = Color(0xFFC9972C),
            accentDeep = Color(0xFF9A7116),
            accentBright = Color(0xFFE6B74E),
            accentGlow = Color(0xFFF5D88D),
            accentContainer = Color(0xFFFBF1D6),
            primaryContainer = Color(0xFFD7EFE7),
            secondaryCardStart = Color(0xFF0E6E54),
            secondaryCardEnd = Color(0xFF064433),
            background = Color(0xFFF2F7F5),
            surface = Color(0xFFFCFEFD),
            surfaceVariant = Color(0xFFE4EFEA),
            onBackground = Color(0xFF0A241C),
            onSurface = Color(0xFF0A241C),
            onSurfaceVariant = Color(0xFF476359),
            outline = Color(0xFFC2D9D0),
            outlineVariant = Color(0xFFD8E8E2),
            batikColor = Color(0xFF0F6B52),
            batikHeaderColor = Color(0xFFF5D88D)
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF041A14),
            heroMid = Color(0xFF082E24),
            heroLight = Color(0xFF0F4A3A),
            accent = Color(0xFFE0B046),
            accentDeep = Color(0xFFAE8220),
            accentBright = Color(0xFFF4CA6B),
            accentGlow = Color(0xFFFAE2A4),
            accentContainer = Color(0xFF3E3010),
            primaryContainer = Color(0xFF133329),
            secondaryCardStart = Color(0xFF0C5B45),
            secondaryCardEnd = Color(0xFF168265),
            background = Color(0xFF06130F),
            surface = Color(0xFF0E211B),
            surfaceVariant = Color(0xFF163229),
            onBackground = Color(0xFFECF7F3),
            onSurface = Color(0xFFECF7F3),
            onSurfaceVariant = Color(0xFF9EC2B5),
            outline = Color(0xFF234D40),
            outlineVariant = Color(0xFF1A3A30),
            batikColor = Color(0xFFE6B74E),
            batikHeaderColor = Color(0xFFF5D88D)
        )
    }

    AppThemeStyle.SOFT_CLAY -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF2E3A4E),
            heroMid = Color(0xFF42526D),
            heroLight = Color(0xFF5A6E8F),
            accent = Color(0xFFEF7E32),
            accentDeep = Color(0xFFC95E16),
            accentBright = Color(0xFFFF9C5A),
            accentGlow = Color(0xFFFFC194),
            accentContainer = Color(0xFFFFEAE0),
            primaryContainer = Color(0xFFE5EAF3),
            secondaryCardStart = Color(0xFFF28B44),
            secondaryCardEnd = Color(0xFFD6651A),
            background = Color(0xFFF7F8FA),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEDF0F5),
            onBackground = Color(0xFF1F2735),
            onSurface = Color(0xFF1F2735),
            onSurfaceVariant = Color(0xFF636F82),
            outline = Color(0xFFDCE1EA),
            outlineVariant = Color(0xFFEAECEF),
            batikColor = Color(0xFF6B7C96),
            batikHeaderColor = Color(0xFFFFD8BD),
            isSoftClay = true
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF171C24),
            heroMid = Color(0xFF232B38),
            heroLight = Color(0xFF344052),
            accent = Color(0xFFF59352),
            accentDeep = Color(0xFFC96828),
            accentBright = Color(0xFFFFB07C),
            accentGlow = Color(0xFFFFCEAC),
            accentContainer = Color(0xFF452816),
            primaryContainer = Color(0xFF28303E),
            secondaryCardStart = Color(0xFFCC6C2C),
            secondaryCardEnd = Color(0xFFF59352),
            background = Color(0xFF101318),
            surface = Color(0xFF1A1F28),
            surfaceVariant = Color(0xFF252C38),
            onBackground = Color(0xFFF2F4F8),
            onSurface = Color(0xFFF2F4F8),
            onSurfaceVariant = Color(0xFFA6B0C2),
            outline = Color(0xFF343D4D),
            outlineVariant = Color(0xFF262D3A),
            batikColor = Color(0xFFA6B0C2),
            batikHeaderColor = Color(0xFFFFCEAC),
            isSoftClay = true
        )
    }

    AppThemeStyle.MIDNIGHT_GOLD -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF0E121B),
            heroMid = Color(0xFF1B2336),
            heroLight = Color(0xFF2C3752),
            accent = Color(0xFFC59B3B),
            accentDeep = Color(0xFF997422),
            accentBright = Color(0xFFE5BE5E),
            accentGlow = Color(0xFFF6DD95),
            accentContainer = Color(0xFFFAF0D4),
            primaryContainer = Color(0xFFE3E7F0),
            secondaryCardStart = Color(0xFFBC9230),
            secondaryCardEnd = Color(0xFF836115),
            background = Color(0xFFF4F5F7),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE9ECF2),
            onBackground = Color(0xFF111622),
            onSurface = Color(0xFF111622),
            onSurfaceVariant = Color(0xFF566075),
            outline = Color(0xFFCED4E0),
            outlineVariant = Color(0xFFE0E5EE),
            batikColor = Color(0xFF1B2336),
            batikHeaderColor = Color(0xFFF6DD95)
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF06090F),
            heroMid = Color(0xFF101624),
            heroLight = Color(0xFF1D263B),
            accent = Color(0xFFE2BC61),
            accentDeep = Color(0xFFAC882E),
            accentBright = Color(0xFFF5D582),
            accentGlow = Color(0xFFFCE6A8),
            accentContainer = Color(0xFF3A2F13),
            primaryContainer = Color(0xFF1D263B),
            secondaryCardStart = Color(0xFFA88329),
            secondaryCardEnd = Color(0xFFE2BC61),
            background = Color(0xFF070A10),
            surface = Color(0xFF101520),
            surfaceVariant = Color(0xFF1A2233),
            onBackground = Color(0xFFF6F2E7),
            onSurface = Color(0xFFF6F2E7),
            onSurfaceVariant = Color(0xFFB5BAC7),
            outline = Color(0xFF313A4D),
            outlineVariant = Color(0xFF21293A),
            batikColor = Color(0xFFE2BC61),
            batikHeaderColor = Color(0xFFF6DD95)
        )
    }

    AppThemeStyle.AURORA_OCEAN -> if (!dark) {
        AppPalette(
            style = this,
            isDark = false,
            heroDark = Color(0xFF062A40),
            heroMid = Color(0xFF0B4F6C),
            heroLight = Color(0xFF127C8F),
            accent = Color(0xFFF47712),
            accentDeep = Color(0xFFD45A00),
            accentBright = Color(0xFFFF9642),
            accentGlow = Color(0xFFFFBC80),
            accentContainer = Color(0xFFFFE9D6),
            primaryContainer = Color(0xFFD6EEF4),
            secondaryCardStart = Color(0xFF0B8A9E),
            secondaryCardEnd = Color(0xFF065A70),
            background = Color(0xFFF0F7FA),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE2EFF4),
            onBackground = Color(0xFF082230),
            onSurface = Color(0xFF082230),
            onSurfaceVariant = Color(0xFF476473),
            outline = Color(0xFFC2DBE3),
            outlineVariant = Color(0xFFD6E8EE),
            batikColor = Color(0xFF0B627D),
            batikHeaderColor = Color(0xFF9EEBF2)
        )
    } else {
        AppPalette(
            style = this,
            isDark = true,
            heroDark = Color(0xFF041724),
            heroMid = Color(0xFF082E42),
            heroLight = Color(0xFF0F4C61),
            accent = Color(0xFFFF8F36),
            accentDeep = Color(0xFFC9600E),
            accentBright = Color(0xFFFFAE6B),
            accentGlow = Color(0xFFFFCCA0),
            accentContainer = Color(0xFF44260E),
            primaryContainer = Color(0xFF123647),
            secondaryCardStart = Color(0xFF0A6678),
            secondaryCardEnd = Color(0xFF149CB0),
            background = Color(0xFF05111A),
            surface = Color(0xFF0D202E),
            surfaceVariant = Color(0xFF153144),
            onBackground = Color(0xFFEBF7FC),
            onSurface = Color(0xFFEBF7FC),
            onSurfaceVariant = Color(0xFF99BECD),
            outline = Color(0xFF214A61),
            outlineVariant = Color(0xFF183647),
            batikColor = Color(0xFF56D4E3),
            batikHeaderColor = Color(0xFF9EEBF2)
        )
    }
}

fun AppPalette.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accentBright,
        onPrimary = Color(0xFF1A1208),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onBackground,
        secondary = accent,
        onSecondary = Color.White,
        secondaryContainer = accentContainer,
        onSecondaryContainer = accentGlow,
        tertiary = Color(0xFF5CE0A2),
        onTertiary = Color(0xFF052E1B),
        tertiaryContainer = Color(0xFF0D452B),
        onTertiaryContainer = Color(0xFFBDF7DA),
        error = Color(0xFFFF897D),
        onError = Color(0xFF4A0A05),
        errorContainer = Color(0xFF5E1610),
        onErrorContainer = Color(0xFFFFDAD6),
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant
    )
} else {
    lightColorScheme(
        primary = heroMid,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = heroDark,
        secondary = accent,
        onSecondary = Color.White,
        secondaryContainer = accentContainer,
        onSecondaryContainer = accentDeep,
        tertiary = KopSuccess,
        onTertiary = Color.White,
        tertiaryContainer = KopSuccessContainer,
        onTertiaryContainer = Color(0xFF064228),
        error = KopDanger,
        onError = Color.White,
        errorContainer = KopDangerContainer,
        onErrorContainer = Color(0xFF7A150E),
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant
    )
}
