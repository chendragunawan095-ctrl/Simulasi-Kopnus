package com.example.cam.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cam.engine.GpsSecurityReport
import com.example.cam.engine.SecurityLevel
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.GpsAmber
import com.example.cam.ui.theme.GpsCoral
import com.example.cam.ui.theme.GpsEmerald
import com.example.cam.ui.theme.JetBrainsMonoFamily
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.NavySurface
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted

@Composable
fun FakeGpsBlockedDialog(
    report: GpsSecurityReport,
    onRefreshGps: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CorporateNavy,
            modifier = Modifier.border(1.5.dp, GpsCoral.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(GpsCoral.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GppBad,
                            contentDescription = "Fake GPS Terdeteksi",
                            tint = GpsCoral,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengambilan Diblokir",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureIvory,
                        )
                        Text(
                            text = "Indikasi Fake GPS • Skor ${report.trustScore}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = GpsCoral,
                            fontSize = 11.sp,
                        )
                    }
                }

                Text(
                    text = "Sistem keamanan Kopnuspos mendeteksi ketidaksesuaian lokasi. Nonaktifkan aplikasi lokasi palsu atau sesuaikan waktu perangkat sebelum memotret.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.flags.forEach { flag ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (flag.isCritical) GpsCoral.copy(alpha = 0.14f) else GpsAmber.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (flag.isCritical) GpsCoral else GpsAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column {
                                    Text(
                                        text = flag.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureIvory,
                                    )
                                    Text(
                                        text = flag.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                            }.onFailure {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("fake_gps_open_settings"),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureIvory)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pengaturan", color = PureIvory, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onRefreshGps()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("fake_gps_retry_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Ulang")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityInspectorSheet(
    report: GpsSecurityReport,
    onRefreshGps: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = when (report.level) {
        SecurityLevel.VERIFIED -> GpsEmerald
        SecurityLevel.WARNING -> GpsAmber
        SecurityLevel.FAKE_DETECTED -> GpsCoral
    }
    val shieldIcon = when (report.level) {
        SecurityLevel.VERIFIED -> Icons.Rounded.GppGood
        SecurityLevel.WARNING -> Icons.Rounded.GppMaybe
        SecurityLevel.FAKE_DETECTED -> Icons.Rounded.GppBad
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CorporateNavy,
        contentColor = PureIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(shieldIcon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Proteksi Anti Fake GPS",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureIvory,
                    )
                    Text(
                        text = report.summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = "${report.trustScore}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Live metrics grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    icon = Icons.Rounded.SatelliteAlt,
                    label = "Satelit GNSS",
                    value = "${report.satellitesUsed}/${report.satellitesVisible}",
                    color = if (report.satellitesUsed >= 3) GpsEmerald else GpsAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Jam Otomatis",
                    value = if (report.autoTimeEnabled) "Aktif" else "Mati",
                    color = if (report.autoTimeEnabled) GpsEmerald else GpsAmber,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavySurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CheckItemRow("Deteksi Mock Location OS", report.flags.none { it.code == "OS_MOCK" })
                    HorizontalDivider(color = NavyOutline)
                    CheckItemRow("Cek Lompatan / Teleport GPS", report.flags.none { it.code == "TELEPORT_JUMP" })
                    HorizontalDivider(color = NavyOutline)
                    CheckItemRow("Validasi GPS vs Jaringan BTS", report.flags.none { it.code == "PROVIDER_MISMATCH" })
                    HorizontalDivider(color = NavyOutline)
                    CheckItemRow("Sinkronisasi Waktu Satelit", report.flags.none { it.code == "CLOCK_TAMPERED" })
                    HorizontalDivider(color = NavyOutline)
                    CheckItemRow("Opsi Pengembang Nonaktif", !report.developerOptionsEnabled)
                }
            }

            if (report.flags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.flags.forEach { flag ->
                        Text(
                            text = "• ${flag.title}: ${flag.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (flag.isCritical) GpsCoral else GpsAmber,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Setel Waktu", color = PureIvory)
                }
                Button(
                    onClick = {
                        onRefreshGps()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Verifikasi Ulang")
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavySurface,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                Text(value, style = MaterialTheme.typography.titleSmall, color = PureIvory)
            }
        }
    }
}

@Composable
private fun CheckItemRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PureIvory)
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = if (ok) "Aman" else "Peringatan",
            tint = if (ok) GpsEmerald else GpsCoral,
            modifier = Modifier.size(18.dp),
        )
    }
}
