package com.example.cam.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.cam.data.local.PhotoRecordEntity
import com.example.cam.data.model.ActivityPresets
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.ui.MainUiState
import com.example.cam.ui.components.KopnusposEmblemBadge
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.DeepObsidian
import com.example.cam.ui.theme.GpsEmerald
import com.example.cam.ui.theme.JetBrainsMonoFamily
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.NavySurface
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PosOrangeSoft
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted

@Composable
fun GalleryScreen(
    uiState: MainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onPhotoClick: (PhotoRecordEntity) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onSyncAddresses: () -> Unit,
    onExitCam: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val photos = uiState.filteredPhotos
    val filters = listOf(stringResource(R.string.gallery_filter_all)) + ActivityPresets.items

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding(),
    ) {
        if (onExitCam != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onExitCam,
                    shape = RoundedCornerShape(50),
                    color = PosOrange,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cam_gallery_exit_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Menu Utama",
                            tint = PureIvory,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Kembali ke Menu Utama",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureIvory,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KopnusposEmblemBadge(sizeDp = 36)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gallery_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureIvory,
                )
                Text(
                    text = stringResource(R.string.gallery_count_format, uiState.photos.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
            }
            if (uiState.photos.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PosOrange,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !uiState.isExporting, onClick = onOpenExportSheet)
                        .testTag("gallery_export_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (uiState.isExporting) {
                            CircularProgressIndicator(color = PureIvory, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.FileDownload, contentDescription = "Ekspor laporan", tint = PureIvory, modifier = Modifier.size(18.dp))
                        }
                        Text("Ekspor", style = MaterialTheme.typography.labelMedium, color = PureIvory)
                    }
                }
            }
        }

        // Offline pending-address sync banner
        if (uiState.pendingAddressCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CorporateNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .border(1.dp, PosOrange.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !uiState.isSyncingAddresses, onClick = onSyncAddresses)
                    .testTag("gallery_sync_addresses_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = PosOrange, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.pendingAddressCount} foto menunggu alamat",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureIvory,
                        )
                        Text(
                            text = if (uiState.isOnline) "Ketuk untuk melengkapi alamat otomatis" else "Akan terisi otomatis saat kembali online",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                    if (uiState.isSyncingAddresses) {
                        CircularProgressIndicator(color = PosOrange, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = uiState.galleryQuery,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.gallery_search_hint), color = SlateMuted) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted)
            },
            trailingIcon = if (uiState.galleryQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = SlateMuted)
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CorporateNavy,
                unfocusedContainerColor = CorporateNavy,
                focusedBorderColor = PosOrange,
                unfocusedBorderColor = NavyOutline,
                focusedTextColor = PureIvory,
                unfocusedTextColor = PureIvory,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("gallery_search_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { filter ->
                val selected = uiState.galleryFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PosOrange,
                        selectedLabelColor = PureIvory,
                        containerColor = NavySurface,
                        labelColor = SlateMuted,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (photos.isEmpty()) {
            EmptyGalleryState(
                hasAnyPhotos = uiState.photos.isNotEmpty(),
                onOpenCamera = onOpenCamera,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(photos, key = { it.id }) { record ->
                    GalleryPhotoCard(
                        record = record,
                        onClick = { onPhotoClick(record) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryPhotoCard(
    record: PhotoRecordEntity,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CorporateNavy,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NavyOutline, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_photo_card_${record.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f),
            ) {
                AsyncImage(
                    model = Uri.parse(record.mediaUri),
                    contentDescription = "${record.employeeName} - ${record.activityNote}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.88f)),
                            ),
                        ),
                )
                Text(
                    text = record.activityNote,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PosOrangeSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PosOrange.copy(alpha = 0.9f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = record.employeeName,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (record.customerName.isNotBlank() || record.visitStatus.isNotBlank()) {
                    Text(
                        text = listOf(record.customerName, record.visitStatus)
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${IndonesianTimeFormatter.formatShortDate(record.timestampMillis)} • ${
                        IndonesianTimeFormatter.formatTime(record.timestampMillis, showSeconds = false)
                    }",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    color = SlateMuted,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = if (record.latitude != null) GpsEmerald else SlateMuted,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = record.fullAddress.ifBlank {
                            if (record.addressPending) "Menunggu alamat (online)…"
                            else if (record.latitude != null && record.longitude != null) {
                                String.format("%.4f, %.4f", record.latitude, record.longitude)
                            } else {
                                "Tanpa lokasi"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGalleryState(
    hasAnyPhotos: Boolean,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_gallery_1798538805420)
    } else null

    Column(
        modifier = modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_gallery_1798538805420,
            contentDescription = "Ilustrasi galeri kosong",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = if (hasAnyPhotos) "Tidak Ada Hasil Cocok" else stringResource(R.string.gallery_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = PureIvory,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasAnyPhotos) {
                "Coba ubah kata kunci pencarian atau pilih filter kegiatan lain."
            } else {
                stringResource(R.string.gallery_empty_desc)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        if (!hasAnyPhotos) {
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onOpenCamera,
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_gallery_open_camera"),
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.gallery_take_first), fontWeight = FontWeight.Bold)
            }
        }
    }
}
