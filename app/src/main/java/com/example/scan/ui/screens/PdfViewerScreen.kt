package com.example.scan.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scan.data.ScannedDocument
import com.example.scan.scanner.FormatUtils
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.ui.theme.BrandHeroBottom
import com.example.scan.ui.theme.BrandHeroTop
import com.example.scan.ui.theme.BrandOrangeAccent
import com.example.scan.ui.theme.BrandOrangeGlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PdfViewerScreen(
    document: ScannedDocument?,
    onShare: (ScannedDocument) -> Unit,
    onSendWhatsAppAdmin: (ScannedDocument) -> Unit,
    onEditPages: (ScannedDocument) -> Unit,
    onDownload: (ScannedDocument) -> Unit,
    onRename: (ScannedDocument, String) -> Unit,
    onDelete: (ScannedDocument) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(document?.pdfPath, document?.pdfSizeBytes, document?.pageCount, document?.thumbnailPath) {
        val path = document?.pdfPath ?: return@LaunchedEffect
        isLoading = true
        loadError = null
        val res = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) error("File PDF tidak ditemukan.")
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val pages = ArrayList<Bitmap>(renderer.pageCount)
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val targetW = 1180
                                val ratio = targetW.toFloat() / page.width.toFloat()
                                val targetH = (page.height * ratio).roundToInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pages.add(bmp)
                            }
                        }
                        pages
                    }
                }
            }
        }
        res.onSuccess { bitmaps ->
            renderedPages = bitmaps
        }.onFailure { err ->
            loadError = err.message ?: "Gagal membuka PDF."
        }
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedPages.forEach { it.recycle() }
            renderedPages = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Corporate Navy Header with Orange Accent Ribbon
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(BrandHeroTop, BrandHeroBottom),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("viewer_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document?.title ?: "Memuat…",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    document?.let { doc ->
                        val savings = FormatUtils.savingsPercent(doc.rawSizeBytes, doc.pdfSizeBytes)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${doc.pageCount} hal • ${FormatUtils.formatBytes(doc.pdfSizeBytes)} • ${PaperSize.fromId(doc.paperSizeId).label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                            if (savings > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = BrandOrangeAccent,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp),
                                        )
                                        Text(
                                            text = "-$savings%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(BrandOrangeAccent, BrandOrangeGlow),
                        ),
                    ),
            )
        }

        // PDF Page Stream with Pinch-to-Zoom
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = newScale
                        if (newScale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                loadError != null -> {
                    Text(
                        text = loadError ?: "Terjadi kesalahan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY,
                            ),
                    ) {
                        itemsIndexed(renderedPages) { idx, bmp ->
                            val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Image(
                                        bitmap = remember(bmp) { bmp.asImageBitmap() },
                                        contentDescription = "Halaman PDF ${idx + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(aspect),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Halaman ${idx + 1} / ${renderedPages.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        document?.let { doc ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Mode: ${PdfQuality.fromId(doc.qualityId).label}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "Asli ${FormatUtils.formatBytes(doc.rawSizeBytes)} → PDF ${FormatUtils.formatBytes(doc.pdfSizeBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (doc.devicePath.isNotBlank()) {
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = "Folder HP: ${doc.devicePath}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            if (doc.sentToWaAt > 0L) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DoneAll,
                                                        contentDescription = null,
                                                        tint = Color(0xFF1F8E5A),
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    val countSuffix = if (doc.sentCount > 1) " (×${doc.sentCount})" else ""
                                                    Text(
                                                        text = "Terkirim WA Admin • ${FormatUtils.formatDateId(doc.sentToWaAt)}$countSuffix",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFF1F8E5A),
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "Status WA Admin: Belum dikirim",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = FormatUtils.formatDateId(doc.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Action Bar
        document?.let { doc ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ViewerActionItem(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "WA",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onSendWhatsAppAdmin(doc) },
                        tag = "viewer_wa_admin_button",
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionItem(
                        icon = Icons.Rounded.Layers,
                        label = "Halaman",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onEditPages(doc) },
                        tag = "viewer_edit_pages_button",
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionItem(
                        icon = Icons.Rounded.Share,
                        label = "Bagikan",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onShare(doc) },
                        tag = "viewer_share_button",
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionItem(
                        icon = Icons.Rounded.Download,
                        label = "Unduh",
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { onDownload(doc) },
                        tag = "viewer_download_button",
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionItem(
                        icon = Icons.Outlined.DriveFileRenameOutline,
                        label = "Nama",
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { showRename = true },
                        tag = "viewer_rename_button",
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionItem(
                        icon = Icons.Outlined.Delete,
                        label = "Hapus",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showDelete = true },
                        tag = "viewer_delete_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showRename && document != null) {
        RenameDocumentDialog(
            initialName = document.title,
            onDismiss = { showRename = false },
            onConfirm = { newTitle ->
                onRename(document, newTitle)
                showRename = false
            },
        )
    }

    if (showDelete && document != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.scan_delete_confirm_title)) },
            text = { Text("${document.title}.pdf — ${stringResource(R.string.delete_confirm_body)}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDelete = false
                        onDelete(document)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ViewerActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
