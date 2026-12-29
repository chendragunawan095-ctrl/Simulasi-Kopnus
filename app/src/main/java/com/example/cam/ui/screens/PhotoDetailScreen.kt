package com.example.cam.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.cam.data.local.PhotoRecordEntity
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.DeepObsidian
import com.example.cam.ui.theme.GpsCoral
import com.example.cam.ui.theme.GpsEmerald
import com.example.cam.ui.theme.JetBrainsMonoFamily
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted
import java.util.Locale

@Composable
fun PhotoDetailScreen(
    record: PhotoRecordEntity,
    onClose: () -> Unit,
    onDelete: (PhotoRecordEntity) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("detail_back_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_close),
                    tint = PureIvory,
                )
            }
            Text(
                text = stringResource(R.string.detail_title),
                style = MaterialTheme.typography.titleLarge,
                color = PureIvory,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.testTag("detail_delete_button"),
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = GpsCoral,
                )
            }
        }

        // Zoomable photo preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CorporateNavy)
                .transformable(state = transformState),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = Uri.parse(record.mediaUri),
                contentDescription = record.fileName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
            )
        }

        // Metadata card
        Surface(
            color = CorporateNavy,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailInfoRow(
                    icon = Icons.Rounded.Badge,
                    tint = PosOrange,
                    label = "Pegawai & Kegiatan",
                    value = listOfNotNull(
                        record.employeeName,
                        record.employeeNip.takeIf { it.isNotBlank() }?.let { "NIP $it" },
                        record.branchName.takeIf { it.isNotBlank() },
                        record.activityNote.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                )
                DetailInfoRow(
                    icon = Icons.Rounded.Schedule,
                    tint = PosOrange,
                    label = "Tanggal & Waktu",
                    value = "${IndonesianTimeFormatter.formatDate(record.timestampMillis)} — ${
                        IndonesianTimeFormatter.formatTime(record.timestampMillis, showSeconds = true)
                    }",
                )
                if (record.customerName.isNotBlank() || record.visitStatus.isNotBlank() || record.visitNote.isNotBlank()) {
                    DetailInfoRow(
                        icon = Icons.Rounded.Badge,
                        tint = PosOrange,
                        label = "Data Kunjungan",
                        value = listOf(
                            record.customerName.takeIf { it.isNotBlank() }?.let { "Nasabah: $it" },
                            record.visitStatus.takeIf { it.isNotBlank() },
                            record.visitNote.takeIf { it.isNotBlank() },
                        ).filterNotNull().joinToString(" • "),
                    )
                }
                DetailInfoRow(
                    icon = Icons.Rounded.LocationOn,
                    tint = GpsEmerald,
                    label = "Posisi GPS & Alamat",
                    value = buildString {
                        if (record.latitude != null && record.longitude != null) {
                            append(String.format(Locale.US, "%.6f, %.6f", record.latitude, record.longitude))
                            record.accuracyMeters?.let { append(" • ±${it.toInt()}m") }
                            record.altitude?.let { append(" • ${it.toInt()} mdpl") }
                            if (record.compassLabel.isNotBlank()) append(" • ${record.compassLabel}")
                            if (record.fullAddress.isNotBlank()) append("\n${record.fullAddress}")
                            else if (record.addressPending) append("\nAlamat menunggu koneksi internet…")
                            if (record.geofenceStatus.isNotBlank()) append("\n◎ ${record.geofenceStatus}")
                        } else {
                            append("Koordinat GPS tidak tersedia saat foto diambil")
                        }
                    },
                    useMono = true,
                )
                DetailInfoRow(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = PosOrange,
                    label = "Efek Wajah & Stamp",
                    value = "${record.beautyPreset} (${record.beautyPercent}%) • ${record.stampStyle}",
                )
                if (record.verificationCode.isNotBlank()) {
                    DetailInfoRow(
                        icon = Icons.Rounded.Badge,
                        tint = GpsEmerald,
                        label = "Integritas & Kode Verifikasi",
                        value = "${record.securityLevel} (Skor ${record.trustScore}/100) • ${record.verificationCode}",
                        useMono = true,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (record.latitude != null && record.longitude != null) {
                        val coords = String.format(Locale.US, "%.6f, %.6f", record.latitude, record.longitude)
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("GPS Kopnuspos", coords))
                                onNotify("Koordinat GPS disalin")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_copy_gps_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureIvory)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_copy_gps), color = PureIvory)
                        }
                        OutlinedButton(
                            onClick = {
                                val geoUri = Uri.parse("geo:${record.latitude},${record.longitude}?q=${record.latitude},${record.longitude}(${Uri.encode(record.employeeName)})")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                }.onFailure {
                                    onNotify("Aplikasi peta tidak ditemukan")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_open_map_button"),
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureIvory)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_map), color = PureIvory)
                        }
                    }
                }

                Button(
                    onClick = {
                        val uri = Uri.parse(record.mediaUri)
                        val shareText = buildString {
                            append("Kopnuspos Cam — ${record.employeeName}\n")
                            if (record.activityNote.isNotBlank()) append("Kegiatan: ${record.activityNote}\n")
                            append("Waktu: ${IndonesianTimeFormatter.formatDate(record.timestampMillis)} ${
                                IndonesianTimeFormatter.formatTime(record.timestampMillis)
                            }\n")
                            if (record.latitude != null && record.longitude != null) {
                                append("GPS: ${String.format(Locale.US, "%.6f, %.6f", record.latitude, record.longitude)}\n")
                            }
                            if (record.customerName.isNotBlank()) append("Nasabah: ${record.customerName}\n")
                            if (record.visitStatus.isNotBlank()) append("Status: ${record.visitStatus}\n")
                            if (record.geofenceStatus.isNotBlank()) append("Area: ${record.geofenceStatus}\n")
                            if (record.fullAddress.isNotBlank()) append("Alamat: ${record.fullAddress}\n")
                            if (record.verificationCode.isNotBlank()) {
                                append("Verifikasi: ${record.securityLevel} • ${record.verificationCode}")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/jpeg"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Bagikan Foto Kopnuspos"))
                        }.onFailure {
                            onNotify("Tidak dapat membuka menu bagikan")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_share), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = CorporateNavy,
            titleContentColor = PureIvory,
            textContentColor = SlateMuted,
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_desc)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(record)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GpsCoral),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = PureIvory)
                }
            },
        )
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    useMono: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (useMono) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                color = PureIvory,
            )
        }
    }
}
