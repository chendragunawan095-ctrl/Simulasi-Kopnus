package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AoProfile
import com.example.ui.components.cardTopRightSwoosh
import com.example.ui.components.dynamicCardWaveOverlay
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig

/**
 * Executive hub tab giving 1-tap access to both KopnusCam and KopnusScan
 * while keeping the bottom NavigationBar at 5 crisp, non-truncating tabs.
 */
@Composable
fun ToolsHubScreen(
    aoProfile: AoProfile,
    camPhotoCount: Int,
    scanDocumentCount: Int,
    onOpenKopnusCam: () -> Unit,
    onOpenKopnusScan: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val hasName = aoProfile.name.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("tools_ao_summary_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cardTopRightSwoosh(
                                primaryColor = palette.accent,
                                secondaryColor = palette.accentGlow,
                                widthFraction = 0.56f,
                                heightFraction = 0.65f,
                                alphaScale = 0.72f
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(palette.heroDark, palette.heroLight)
                                    )
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = palette.accentGlow,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = aoProfile.name.ifBlank { "Profil AO Belum Diisi" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (hasName) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Tersinkron",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = buildString {
                                    append(aoProfile.role.ifBlank { "ACCOUNT OFFICER" })
                                    if (aoProfile.branch.isNotBlank()) {
                                        append(" • ${aoProfile.branch}")
                                    }
                                    if (aoProfile.nip.isNotBlank()) {
                                        append(" • NIP ${aoProfile.nip}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (hasName) {
                                    "Tersinkron ke Simulasi, Formulir, & KopnusCam"
                                } else {
                                    "Ketuk untuk melengkapi data AO satu kali"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }

            item {
                ToolFeatureCard(
                    title = "KopnusCam",
                    badge = "Foto Stamp & GPS",
                    description = "Kamera lapangan dengan stamp lokasi GPS, anti-fake GPS, filter wajah, galeri foto, dan ekspor laporan.",
                    statText = "$camPhotoCount foto tersimpan",
                    icon = Icons.Rounded.CameraAlt,
                    gradientColors = listOf(palette.heroDark, palette.heroMid),
                    accentColor = palette.accentGlow,
                    batikMotif = themeConfig.batikMotif,
                    onClick = onOpenKopnusCam,
                    testTag = "open_kopnus_cam_card",
                )
            }

            item {
                ToolFeatureCard(
                    title = "Kopnus Scan",
                    badge = "Scan Dokumen PDF",
                    description = "Pindai KTP, KK, SK, atau Karip dengan deteksi tepi otomatis, gabung kartu 2 sisi A4, kompres PDF, dan kirim ke WA Admin.",
                    statText = "$scanDocumentCount dokumen PDF",
                    icon = Icons.Rounded.DocumentScanner,
                    gradientColors = listOf(palette.secondaryCardStart, palette.secondaryCardEnd),
                    accentColor = Color.White,
                    batikMotif = themeConfig.batikMotif,
                    onClick = onOpenKopnusScan,
                    testTag = "open_kopnus_scan_card",
                )
            }
        }
    }
}

@Composable
private fun ToolFeatureCard(
    title: String,
    badge: String,
    description: String,
    statText: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    accentColor: Color,
    batikMotif: com.example.ui.theme.BatikMotif,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = gradientColors))
                .dynamicCardWaveOverlay(
                    accentColor = Color.White,
                    glowColor = accentColor,
                    strength = 1.1f,
                    batikMotif = batikMotif,
                    batikAlpha = 0.085f
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Buka $title",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f),
                )

                Surface(
                    color = Color.Black.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = statText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
