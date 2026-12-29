package com.example.scan.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.scan.scanner.DocNaming
import com.example.scan.scanner.DocumentEnhancer
import com.example.scan.scanner.DraftPage
import com.example.scan.scanner.FormatUtils
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.scanner.ScanFilter
import com.example.scan.scanner.SmartPdfGenerator
import com.example.scan.ui.DraftSessionState
import com.example.scan.ui.theme.BrandHeroBottom
import com.example.scan.ui.theme.BrandHeroTop
import com.example.scan.ui.theme.BrandOrangeAccent
import com.example.scan.ui.theme.BrandOrangeGlow
import com.example.scan.ui.theme.OrangeVibrant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhanceStudioScreen(
    draft: DraftSessionState,
    activeFolderName: String,
    initialDocType: String = "karip",
    existingFolders: List<String>,
    defaultPaperSize: PaperSize,
    defaultQuality: PdfQuality,
    defaultAutoSaveDownloads: Boolean,
    onSelectPage: (Int) -> Unit,
    onEditCrop: () -> Unit,
    onRotatePage: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onAddFromCamera: () -> Unit,
    onAddFromGallery: () -> Unit,
    onFilterChange: (ScanFilter, Boolean) -> Unit,
    onAdjustmentsChange: (Float, Float, Boolean) -> Unit,
    onExportPdf: (
        title: String,
        folderName: String,
        docType: String,
        paperSize: PaperSize,
        quality: PdfQuality,
        saveToDownloads: Boolean,
    ) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val activePage = draft.activePage
    var showAdjustments by remember { mutableStateOf(false) }
    var applyToAll by remember { mutableStateOf(true) }
    var showExportSheet by remember { mutableStateOf(false) }

    var warpedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var enhancedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    var localBrightness by remember(activePage?.id) {
        mutableFloatStateOf(activePage?.brightness ?: 0f)
    }
    var localContrast by remember(activePage?.id) {
        mutableFloatStateOf(activePage?.contrast ?: 1f)
    }

    // Recompute perspective-warped base image when page, quad, or rotation changes
    LaunchedEffect(activePage?.id, activePage?.quad, activePage?.rotationDegrees) {
        val page = activePage ?: return@LaunchedEffect
        isRendering = true
        val warped = withContext(Dispatchers.Default) {
            val loaded = DocumentEnhancer.loadOrientedBitmap(File(page.originalPath), maxLongEdge = 1150)
                ?: return@withContext null
            val result = DocumentEnhancer.warpPerspective(
                src = loaded,
                quad = page.quad,
                rotationDegrees = page.rotationDegrees,
                maxLongEdge = 1100,
            )
            if (result !== loaded) loaded.recycle()
            result
        }
        warpedBitmap = warped
        isRendering = false
    }

    // Recompute enhanced preview whenever warped base, filter, brightness, or contrast changes
    LaunchedEffect(warpedBitmap, activePage?.filter, activePage?.brightness, activePage?.contrast) {
        val base = warpedBitmap ?: return@LaunchedEffect
        val page = activePage ?: return@LaunchedEffect
        isRendering = true
        val enhanced = withContext(Dispatchers.Default) {
            DocumentEnhancer.enhance(
                src = base,
                filter = page.filter,
                brightness = page.brightness,
                contrast = page.contrast,
            )
        }
        enhancedBitmap = enhanced
        isRendering = false
    }

    DisposableEffect(Unit) {
        onDispose {
            warpedBitmap = null
            enhancedBitmap = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07111F)),
    ) {
        // Corporate Navy Header with Orange Accent Hairline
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
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("enhance_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.enhance_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    if (draft.pages.isNotEmpty()) {
                        Text(
                            text = "Halaman ${draft.activePageIndex + 1} dari ${draft.pages.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
                IconButton(
                    onClick = onEditCrop,
                    modifier = Modifier.testTag("enhance_crop_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Crop,
                        contentDescription = stringResource(R.string.action_edit_crop),
                        tint = BrandOrangeGlow,
                    )
                }
                IconButton(
                    onClick = onRotatePage,
                    modifier = Modifier.testTag("enhance_rotate_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                        contentDescription = stringResource(R.string.action_rotate),
                        tint = Color.White,
                    )
                }
                if (draft.pages.size > 1) {
                    IconButton(
                        onClick = { onDeletePage(draft.activePageIndex) },
                        modifier = Modifier.testTag("enhance_delete_page_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Hapus halaman",
                            tint = Color(0xFFFCA5A5),
                        )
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

        // Document Preview Stage with prominent Manual Crop Pill
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val preview = enhancedBitmap
                if (preview != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                    ) {
                        Image(
                            bitmap = remember(preview) { preview.asImageBitmap() },
                            contentDescription = "Pratinjau hasil scan",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(2.dp),
                        )
                    }
                }
                if (isRendering || preview == null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = OrangeVibrant,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onEditCrop,
                shape = RoundedCornerShape(16.dp),
                color = BrandHeroBottom.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, BrandOrangeGlow.copy(alpha = 0.7f)),
                modifier = Modifier.testTag("enhance_crop_manual_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Crop,
                        contentDescription = null,
                        tint = BrandOrangeGlow,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Crop Sudut Manual",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        // Bottom Studio Controls
        Surface(
            color = Color(0xFF0E1C30),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 12.dp, bottom = 12.dp),
            ) {
                // Multi-page thumbnail strip + quick Add Camera / Gallery
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(draft.pages, key = { _, p -> p.id }) { idx, p ->
                        val selected = idx == draft.activePageIndex
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) OrangeVibrant else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { onSelectPage(idx) }
                                .testTag("page_thumb_$idx"),
                        ) {
                            AsyncImage(
                                model = File(p.originalPath),
                                contentDescription = "Halaman ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = RoundedCornerShape(bottomEnd = 6.dp),
                                color = if (selected) OrangeVibrant else Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier.align(Alignment.TopStart),
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFF2B1000) else Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = onAddFromCamera,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF172B47),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(width = 52.dp, height = 60.dp)
                                .testTag("enhance_add_camera_button"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = "Tambah via kamera",
                                    tint = OrangeVibrant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Scan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = onAddFromGallery,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF172B47),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(width = 52.dp, height = 60.dp)
                                .testTag("enhance_add_gallery_button"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Tambah dari galeri",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Foto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Filter Chips Row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(ScanFilter.entries) { _, filter ->
                        val isSelected = activePage?.filter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFilterChange(filter, applyToAll) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangeVibrant,
                                selectedLabelColor = Color(0xFF2B1000),
                                containerColor = Color(0xFF172B47),
                                labelColor = Color.White.copy(alpha = 0.85f),
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = OrangeVibrant,
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.id}"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = showAdjustments,
                            onClick = { showAdjustments = !showAdjustments },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text("Atur") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF5A2606),
                                selectedLabelColor = OrangeVibrant,
                                selectedLeadingIconColor = OrangeVibrant,
                                containerColor = Color(0xFF172B47),
                                labelColor = Color.White.copy(alpha = 0.85f),
                                iconColor = Color.White.copy(alpha = 0.85f),
                            ),
                            modifier = Modifier.testTag("enhance_tune_toggle"),
                        )
                    }
                }

                // Manual Brightness & Contrast Sliders
                if (showAdjustments) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_brightness),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.width(86.dp),
                            )
                            Slider(
                                value = localBrightness,
                                onValueChange = { localBrightness = it },
                                onValueChangeFinished = {
                                    onAdjustmentsChange(localBrightness, localContrast, applyToAll)
                                },
                                valueRange = -0.35f..0.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = OrangeVibrant,
                                    activeTrackColor = OrangeVibrant,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_contrast),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.width(86.dp),
                            )
                            Slider(
                                value = localContrast,
                                onValueChange = { localContrast = it },
                                onValueChangeFinished = {
                                    onAdjustmentsChange(localBrightness, localContrast, applyToAll)
                                },
                                valueRange = 0.75f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = OrangeVibrant,
                                    activeTrackColor = OrangeVibrant,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (draft.pages.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_apply_all_pages),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        Switch(
                            checked = applyToAll,
                            onCheckedChange = { applyToAll = it },
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Primary Export PDF Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val estBytes = remember(draft.pages, defaultQuality) {
                        SmartPdfGenerator.estimatePdfSizeBytes(draft.pages, defaultQuality)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF172B47),
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "Estimasi PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                            Text(
                                text = "~${FormatUtils.formatBytes(estBytes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OrangeVibrant,
                            )
                        }
                    }
                    Button(
                        onClick = { showExportSheet = true },
                        enabled = draft.pages.isNotEmpty() && !draft.isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangeVibrant,
                            contentColor = Color(0xFF2B1000),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("enhance_save_pdf_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_pdf),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ExportPdfBottomSheet(
            pages = draft.pages,
            initialFolderName = activeFolderName,
            initialDocType = initialDocType,
            existingFolders = existingFolders,
            initialPaperSize = defaultPaperSize,
            initialQuality = defaultQuality,
            initialAutoSaveDownloads = defaultAutoSaveDownloads,
            sheetState = sheetState,
            onDismiss = { showExportSheet = false },
            onConfirm = { title, folder, docType, paper, quality, saveDownloads ->
                showExportSheet = false
                onExportPdf(title, folder, docType, paper, quality, saveDownloads)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportPdfBottomSheet(
    pages: List<DraftPage>,
    initialFolderName: String,
    initialDocType: String = "karip",
    existingFolders: List<String>,
    initialPaperSize: PaperSize,
    initialQuality: PdfQuality,
    initialAutoSaveDownloads: Boolean,
    sheetState: androidx.compose.material3.SheetState,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        folderName: String,
        docType: String,
        paperSize: PaperSize,
        quality: PdfQuality,
        saveToDownloads: Boolean,
    ) -> Unit,
) {
    val cleanInitialType = initialDocType.trim().lowercase().ifEmpty { "karip" }
    var personName by remember(initialFolderName) { mutableStateOf(initialFolderName) }
    var docType by remember(cleanInitialType) { mutableStateOf(cleanInitialType) }
    var manualOverride by remember { mutableStateOf(false) }
    var manualTitle by remember(initialFolderName, cleanInitialType) {
        mutableStateOf(DocNaming.composeDocumentTitle(initialFolderName, cleanInitialType))
    }
    var saveToDownloads by remember { mutableStateOf(initialAutoSaveDownloads) }

    val composedTitle = if (manualOverride) {
        manualTitle
    } else {
        DocNaming.composeDocumentTitle(personName, docType)
    }
    val folderPathPreview = DocNaming.displayFolderPath(personName, composedTitle)

    var paperSize by remember { mutableStateOf(initialPaperSize) }
    var quality by remember { mutableStateOf(initialQuality) }

    val rawTotalBytes = remember(pages) { pages.sumOf { it.rawSizeBytes }.coerceAtLeast(1L) }
    val estimatedBytes = remember(pages, quality) {
        SmartPdfGenerator.estimatePdfSizeBytes(pages, quality)
    }
    val savingsPct = FormatUtils.savingsPercent(rawTotalBytes, estimatedBytes)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.export_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Person / Folder Name Input
            OutlinedTextField(
                value = personName,
                onValueChange = {
                    personName = it
                    manualOverride = false
                },
                label = { Text("Nama Orang / Folder") },
                placeholder = { Text("Contoh: Kusyono") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_person_input"),
            )

            if (existingFolders.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(existingFolders) { name ->
                        val selected = personName.equals(name, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                personName = name
                                manualOverride = false
                            },
                            label = { Text(name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }

            // Document Type Quick Chips + Custom Input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Jenis Berkas",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DocNaming.PRESET_TYPES) { type ->
                        val selected = docType.equals(type, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                docType = type
                                manualOverride = false
                            },
                            label = { Text(type.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("doctype_chip_$type"),
                        )
                    }
                }
                OutlinedTextField(
                    value = docType,
                    onValueChange = {
                        docType = it
                        manualOverride = false
                    },
                    label = { Text("Atau ketik jenis berkas") },
                    placeholder = { Text("mis. karip, sk-pensiun, kk") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_doctype_input"),
                )
            }

            // Live Auto-Composed Filename Preview + Manual Edit
            OutlinedTextField(
                value = composedTitle,
                onValueChange = {
                    manualOverride = true
                    manualTitle = it
                },
                label = { Text("Nama File PDF (otomatis)") },
                suffix = { Text(".pdf") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_title_input"),
            )

            // Save to Phone Folder Preview & Switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simpan otomatis ke folder HP",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = folderPathPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = saveToDownloads,
                        onCheckedChange = { saveToDownloads = it },
                        modifier = Modifier.testTag("export_autosave_downloads_switch"),
                    )
                }
            }

            // Paper Size Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.export_paper_size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(PaperSize.entries) { _, size ->
                        val selected = paperSize == size
                        FilterChip(
                            selected = selected,
                            onClick = { paperSize = size },
                            label = { Text(size.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("paper_size_${size.id}"),
                        )
                    }
                }
            }

            // Compression Quality Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.export_compression_quality),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PdfQuality.entries.forEach { q ->
                    val selected = quality == q
                    val est = SmartPdfGenerator.estimatePdfSizeBytes(pages, q)
                    Surface(
                        onClick = { quality = q },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quality_option_${q.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = q.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = q.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "~${FormatUtils.formatBytes(est)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (savingsPct > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Estimasi ${FormatUtils.formatBytes(rawTotalBytes)} → ~${FormatUtils.formatBytes(estimatedBytes)} (hemat sekitar $savingsPct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        onConfirm(
                            composedTitle,
                            personName.trim(),
                            docType.trim(),
                            paperSize,
                            quality,
                            saveToDownloads,
                        )
                    },
                    enabled = composedTitle.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(50.dp)
                        .testTag("export_confirm_button"),
                ) {
                    Text(stringResource(R.string.action_save_pdf))
                }
            }
        }
    }
}
