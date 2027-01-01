package com.example.form.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.form.ui.theme.PosOrange
import com.example.form.util.NormalizedCropRect
import com.example.form.util.SignatureBgRemover
import com.example.form.util.SignatureCleanOptions
import com.example.form.util.SignatureEraserStroke
import com.example.form.util.SignatureInkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CleanerTab(val label: String) {
    AUTO("Otomatis"),
    CROP("Potong"),
    ERASE("Hapus Kuas")
}

private enum class BrushPreset(val label: String, val radiusFraction: Float) {
    SMALL("Kecil", 0.042f),
    MEDIUM("Sedang", 0.075f),
    LARGE("Besar", 0.125f)
}

private enum class CropHandle {
    NONE, TL, TR, BL, BR, MOVE
}

/**
 * 100% offline interactive signature cleaner dialog shared by all signature slots
 * (AO, Admin, Kepala Cabang, CCO, Nasabah, Ahli Waris).
 *
 * Includes:
 * - Pre-crop frame to exclude names, numbers, dates, and stamps before cleaning.
 * - Crossing-safe ruled/form line removal & connected-component speckle cleanup.
 * - Separable anti-aliased edge smoothing for crisp realistic pen strokes.
 * - Freehand transparent eraser brush with undo & auto-trim.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignatureBgRemoverDialog(
    title: String,
    imageUri: Uri,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBmp by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var processedBmp by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var activeTab by remember { mutableStateOf(CleanerTab.AUTO) }
    var showWhitePaper by remember { mutableStateOf(false) }

    var sensitivity by remember { mutableFloatStateOf(0.45f) }
    var inkBoost by remember { mutableFloatStateOf(0.65f) }
    var inkMode by remember { mutableStateOf(SignatureInkMode.NAVY) }
    var removeRuledLines by remember { mutableStateOf(true) }
    var cleanSpeckles by remember { mutableStateOf(true) }
    var smoothEdges by remember { mutableStateOf(true) }
    var cropRect by remember { mutableStateOf(NormalizedCropRect()) }

    var brushPreset by remember { mutableStateOf(BrushPreset.MEDIUM) }
    val eraserStrokes = remember { mutableStateListOf<SignatureEraserStroke>() }

    LaunchedEffect(imageUri) {
        isProcessing = true
        loadError = null
        val loaded = SignatureBgRemover.loadNormalizedSource(context, imageUri, maxDimPx = 1200)
        if (loaded == null) {
            loadError = "Gagal membaca gambar. Coba pilih foto tanda tangan lain."
            isProcessing = false
        } else {
            sourceBmp = loaded
        }
    }

    LaunchedEffect(
        sourceBmp,
        sensitivity,
        inkBoost,
        inkMode,
        removeRuledLines,
        cleanSpeckles,
        smoothEdges,
        cropRect
    ) {
        val src = sourceBmp ?: return@LaunchedEffect
        isProcessing = true
        delay(65L)
        val options = SignatureCleanOptions(
            sensitivity = sensitivity,
            inkBoost = inkBoost,
            inkMode = inkMode,
            removeRuledLines = removeRuledLines,
            cleanSpeckles = cleanSpeckles,
            smoothEdges = smoothEdges,
            cropRect = cropRect
        )
        val cleaned = withContext(Dispatchers.Default) {
            SignatureBgRemover.removeBackground(src, options)
        }
        processedBmp = cleaned
        isProcessing = false
    }

    val accentColor = PosOrange
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (activeTab) {
                                CleanerTab.AUTO -> "100% offline • Keaslian goresan tetap terjaga."
                                CleanerTab.CROP -> "Geser sudut kotak agar hanya tanda tangan yang masuk."
                                CleanerTab.ERASE -> "Usap sisa huruf, angka, atau garis yang ikut terbawa."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                // Mode switcher tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CleanerTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) primaryColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sig_cleaner_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = when (tab) {
                                        CleanerTab.AUTO -> Icons.Rounded.AutoFixHigh
                                        CleanerTab.CROP -> Icons.Rounded.Crop
                                        CleanerTab.ERASE -> Icons.Rounded.CleaningServices
                                    },
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Interactive preview stage
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (activeTab == CleanerTab.AUTO) 190.dp else 245.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (loadError != null) {
                            Text(
                                text = loadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            )
                        } else when (activeTab) {
                            CleanerTab.CROP -> {
                                val src = sourceBmp
                                if (src != null) {
                                    SignatureCropCanvas(
                                        source = src,
                                        cropRect = cropRect,
                                        onCropChange = { newRect ->
                                            cropRect = newRect
                                            // Reset eraser strokes because cropped geometry changed
                                            if (eraserStrokes.isNotEmpty()) eraserStrokes.clear()
                                        },
                                        accentColor = accentColor,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            CleanerTab.AUTO, CleanerTab.ERASE -> {
                                if (showWhitePaper) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.White)
                                    )
                                } else {
                                    CheckerboardCanvas(
                                        modifier = Modifier.fillMaxSize(),
                                        cellDp = 11f
                                    )
                                }

                                val bmp = processedBmp
                                if (bmp != null) {
                                    if (activeTab == CleanerTab.ERASE) {
                                        SignatureEraserCanvas(
                                            bitmap = bmp,
                                            eraserStrokes = eraserStrokes,
                                            brushRadiusFraction = brushPreset.radiusFraction,
                                            onAddStroke = { eraserStrokes.add(it) },
                                            accentColor = accentColor,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        // Read-only preview with any applied eraser strokes rendered live
                                        SignatureCompositedPreview(
                                            bitmap = bmp,
                                            eraserStrokes = eraserStrokes,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp)
                                        )
                                    }
                                }

                                // Toggle checkerboard vs white paper
                                Surface(
                                    onClick = { showWhitePaper = !showWhitePaper },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF0B2447).copy(alpha = 0.86f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = if (showWhitePaper) "Transparan" else "Uji Kertas Putih",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }

                                if (eraserStrokes.isNotEmpty() && activeTab == CleanerTab.AUTO) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accentColor.copy(alpha = 0.92f),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = "${eraserStrokes.size} usapan kuas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (isProcessing || isSaving) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.58f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = accentColor,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                    }
                }

                // Controls specific to active tab
                when (activeTab) {
                    CleanerTab.AUTO -> {
                        // Smart cleanup switches
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = smoothEdges,
                                onClick = { smoothEdges = !smoothEdges },
                                label = { Text("Haluskan Garis", maxLines = 1) },
                                leadingIcon = if (smoothEdges) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("sig_toggle_smooth")
                            )
                            FilterChip(
                                selected = removeRuledLines,
                                onClick = { removeRuledLines = !removeRuledLines },
                                label = { Text("Hapus Garis Kertas", maxLines = 1) },
                                leadingIcon = if (removeRuledLines) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("sig_toggle_lines")
                            )
                            FilterChip(
                                selected = cleanSpeckles,
                                onClick = { cleanSpeckles = !cleanSpeckles },
                                label = { Text("Bersih Titik", maxLines = 1) },
                                leadingIcon = if (cleanSpeckles) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("sig_toggle_speckles")
                            )
                        }

                        // Ink mode selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SignatureInkMode.entries.forEach { mode ->
                                val active = inkMode == mode
                                FilterChip(
                                    selected = active,
                                    onClick = { inkMode = mode },
                                    label = { Text(mode.label, maxLines = 1) },
                                    leadingIcon = if (active) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = primaryColor,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Sensitivity slider
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Bersihkan Latar / Bayangan",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface
                                )
                                Text(
                                    text = "${(sensitivity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = sensitivity,
                                onValueChange = { sensitivity = it },
                                valueRange = 0.08f..0.90f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentColor,
                                    activeTrackColor = accentColor
                                )
                            )
                        }

                        // Ink boost slider
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ketegasan Tinta",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface
                                )
                                Text(
                                    text = "${(inkBoost * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primaryColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = inkBoost,
                                onValueChange = { inkBoost = it },
                                valueRange = 0.10f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = primaryColor,
                                    activeTrackColor = primaryColor
                                )
                            )
                        }
                    }

                    CleanerTab.CROP -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (cropRect.isFull) {
                                        "Tips: Potong ketat agar nama, angka & garis kotak terbuang."
                                    } else {
                                        "Area potong aktif. Kembali ke Otomatis untuk melihat hasil."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        cropRect = NormalizedCropRect()
                                        eraserStrokes.clear()
                                    },
                                    enabled = !cropRect.isFull,
                                    modifier = Modifier.testTag("sig_reset_crop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }

                    CleanerTab.ERASE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BrushPreset.entries.forEach { preset ->
                                    val selected = brushPreset == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { brushPreset = preset },
                                        label = { Text("Kuas ${preset.label}", maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accentColor,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sig_brush_${preset.name.lowercase()}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (eraserStrokes.isNotEmpty()) {
                                            eraserStrokes.removeAt(eraserStrokes.lastIndex)
                                        }
                                    },
                                    enabled = eraserStrokes.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sig_undo_erase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Urungkan")
                                }
                                OutlinedButton(
                                    onClick = { eraserStrokes.clear() },
                                    enabled = eraserStrokes.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sig_reset_erase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset Kuas")
                                }
                            }
                        }
                    }
                }

                // Bottom action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        enabled = processedBmp != null && !isProcessing && !isSaving && loadError == null,
                        onClick = {
                            val bmp = processedBmp ?: return@Button
                            val strokesSnapshot = eraserStrokes.toList()
                            isSaving = true
                            scope.launch {
                                val encoded = withContext(Dispatchers.Default) {
                                    val finalBmp = SignatureBgRemover.applyEraserStrokesAndTrim(
                                        bitmap = bmp,
                                        strokes = strokesSnapshot
                                    )
                                    val res = SignatureBgRemover.encodeToSignatureString(finalBmp)
                                    if (finalBmp !== bmp && !finalBmp.isRecycled) {
                                        finalBmp.recycle()
                                    }
                                    res
                                }
                                isSaving = false
                                onSave(encoded)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_cleaned_signature_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Pakai TTD Ini")
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckerboardCanvas(
    modifier: Modifier = Modifier,
    cellDp: Float = 10f,
    colorLight: Color = Color.White,
    colorDark: Color = Color(0xFFE5ECF3)
) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(12.dp))) {
        val cellPx = cellDp * density
        val cols = ceil(size.width / cellPx).toInt()
        val rows = ceil(size.height / cellPx).toInt()
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) colorLight else colorDark,
                    topLeft = Offset(c * cellPx, r * cellPx),
                    size = Size(cellPx, cellPx)
                )
            }
        }
    }
}

/**
 * Renders the cleaned signature bitmap with live BlendMode.Clear eraser strokes layered cleanly.
 */
@Composable
private fun SignatureCompositedPreview(
    bitmap: Bitmap,
    eraserStrokes: List<SignatureEraserStroke>,
    modifier: Modifier = Modifier
) {
    val imgBmp = remember(bitmap) { bitmap.asImageBitmap() }
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val fit = computeFitRect(bitmap.width, bitmap.height, size.width, size.height)
        drawImage(
            image = imgBmp,
            dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()),
            dstSize = IntSize(fit.width.roundToInt().coerceAtLeast(1), fit.height.roundToInt().coerceAtLeast(1))
        )
        val minDim = min(fit.width, fit.height).coerceAtLeast(1f)
        eraserStrokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val rPx = (stroke.radiusFraction * minDim).coerceAtLeast(3f)
            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                drawCircle(
                    color = Color.Transparent,
                    radius = rPx,
                    center = Offset(fit.left + p.first * fit.width, fit.top + p.second * fit.height),
                    blendMode = BlendMode.Clear
                )
            } else {
                val path = Path().apply {
                    val f = stroke.points.first()
                    moveTo(fit.left + f.first * fit.width, fit.top + f.second * fit.height)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(fit.left + pt.first * fit.width, fit.top + pt.second * fit.height)
                    }
                }
                drawPath(
                    path = path,
                    color = Color.Transparent,
                    style = Stroke(width = rPx * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    blendMode = BlendMode.Clear
                )
            }
        }
    }
}

/**
 * Interactive freehand eraser canvas mapped strictly to the ContentScale.Fit bounds
 * of the cleaned signature bitmap.
 */
@Composable
private fun SignatureEraserCanvas(
    bitmap: Bitmap,
    eraserStrokes: List<SignatureEraserStroke>,
    brushRadiusFraction: Float,
    onAddStroke: (SignatureEraserStroke) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val imgBmp = remember(bitmap) { bitmap.asImageBitmap() }
    var activePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var cursorPos by remember { mutableStateOf<Offset?>(null) }
    var containerSize by remember { mutableStateOf(IntSize(1, 1)) }

    Box(
        modifier = modifier
            .padding(10.dp)
            .onSizeChanged { containerSize = it }
            .pointerInput(bitmap.width, bitmap.height, brushRadiusFraction) {
                detectTapGestures { pos ->
                    val fit = computeFitRect(
                        bitmap.width,
                        bitmap.height,
                        containerSize.width.toFloat(),
                        containerSize.height.toFloat()
                    )
                    val nx = ((pos.x - fit.left) / fit.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val ny = ((pos.y - fit.top) / fit.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onAddStroke(SignatureEraserStroke(listOf(nx to ny), brushRadiusFraction))
                }
            }
            .pointerInput(bitmap.width, bitmap.height, brushRadiusFraction) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val fit = computeFitRect(
                            bitmap.width,
                            bitmap.height,
                            containerSize.width.toFloat(),
                            containerSize.height.toFloat()
                        )
                        val nx = ((pos.x - fit.left) / fit.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val ny = ((pos.y - fit.top) / fit.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        cursorPos = pos
                        activePoints = listOf(nx to ny)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        val fit = computeFitRect(
                            bitmap.width,
                            bitmap.height,
                            containerSize.width.toFloat(),
                            containerSize.height.toFloat()
                        )
                        val nx = ((pos.x - fit.left) / fit.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val ny = ((pos.y - fit.top) / fit.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        cursorPos = pos
                        activePoints = activePoints + (nx to ny)
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            onAddStroke(SignatureEraserStroke(activePoints, brushRadiusFraction))
                        }
                        activePoints = emptyList()
                        cursorPos = null
                    },
                    onDragCancel = {
                        activePoints = emptyList()
                        cursorPos = null
                    }
                )
            }
    ) {
        // Offscreen composited bitmap + clear strokes
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val fit = computeFitRect(bitmap.width, bitmap.height, size.width, size.height)
            drawImage(
                image = imgBmp,
                dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()),
                dstSize = IntSize(fit.width.roundToInt().coerceAtLeast(1), fit.height.roundToInt().coerceAtLeast(1))
            )
            val minDim = min(fit.width, fit.height).coerceAtLeast(1f)

            fun clearStroke(points: List<Pair<Float, Float>>, radiusFrac: Float) {
                if (points.isEmpty()) return
                val rPx = (radiusFrac * minDim).coerceAtLeast(3f)
                if (points.size == 1) {
                    val p = points.first()
                    drawCircle(
                        color = Color.Transparent,
                        radius = rPx,
                        center = Offset(fit.left + p.first * fit.width, fit.top + p.second * fit.height),
                        blendMode = BlendMode.Clear
                    )
                } else {
                    val path = Path().apply {
                        val f = points.first()
                        moveTo(fit.left + f.first * fit.width, fit.top + f.second * fit.height)
                        for (i in 1 until points.size) {
                            val pt = points[i]
                            lineTo(fit.left + pt.first * fit.width, fit.top + pt.second * fit.height)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color.Transparent,
                        style = Stroke(width = rPx * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        blendMode = BlendMode.Clear
                    )
                }
            }

            eraserStrokes.forEach { clearStroke(it.points, it.radiusFraction) }
            clearStroke(activePoints, brushRadiusFraction)
        }

        // Visual brush cursor overlay
        cursorPos?.let { pos ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fit = computeFitRect(bitmap.width, bitmap.height, size.width, size.height)
                val rPx = (brushRadiusFraction * min(fit.width, fit.height).coerceAtLeast(1f)).coerceAtLeast(6f)
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = rPx,
                    center = pos
                )
                drawCircle(
                    color = accentColor,
                    radius = rPx,
                    center = pos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

/**
 * Interactive 4-corner crop frame overlay directly over the original signature photo.
 */
@Composable
private fun SignatureCropCanvas(
    source: Bitmap,
    cropRect: NormalizedCropRect,
    onCropChange: (NormalizedCropRect) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val imgBmp = remember(source) { source.asImageBitmap() }
    var containerSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }
    var latestCrop by remember(cropRect) { mutableStateOf(cropRect) }
    var lastDragPos by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .background(Color(0xFF0F172A))
            .onSizeChanged { containerSize = it }
            .pointerInput(source.width, source.height) {
                detectDragGestures(
                    onDragStart = { start ->
                        val fit = computeFitRect(
                            source.width,
                            source.height,
                            containerSize.width.toFloat(),
                            containerSize.height.toFloat()
                        )
                        val l = fit.left + latestCrop.left * fit.width
                        val t = fit.top + latestCrop.top * fit.height
                        val r = fit.left + latestCrop.right * fit.width
                        val b = fit.top + latestCrop.bottom * fit.height
                        val touchR = 36.dp.toPx()
                        activeHandle = when {
                            hypot(start.x - l, start.y - t) <= touchR -> CropHandle.TL
                            hypot(start.x - r, start.y - t) <= touchR -> CropHandle.TR
                            hypot(start.x - l, start.y - b) <= touchR -> CropHandle.BL
                            hypot(start.x - r, start.y - b) <= touchR -> CropHandle.BR
                            start.x in l..r && start.y in t..b -> CropHandle.MOVE
                            else -> CropHandle.NONE
                        }
                        lastDragPos = start
                    },
                    onDrag = { change, _ ->
                        if (activeHandle == CropHandle.NONE) return@detectDragGestures
                        change.consume()
                        val fit = computeFitRect(
                            source.width,
                            source.height,
                            containerSize.width.toFloat(),
                            containerSize.height.toFloat()
                        )
                        val fw = fit.width.coerceAtLeast(1f)
                        val fh = fit.height.coerceAtLeast(1f)
                        val dx = (change.position.x - lastDragPos.x) / fw
                        val dy = (change.position.y - lastDragPos.y) / fh
                        lastDragPos = change.position
                        val minSpan = 0.08f
                        val c = latestCrop
                        val updated = when (activeHandle) {
                            CropHandle.TL -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                top = (c.top + dy).coerceIn(0f, c.bottom - minSpan)
                            )
                            CropHandle.TR -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                top = (c.top + dy).coerceIn(0f, c.bottom - minSpan)
                            )
                            CropHandle.BL -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f)
                            )
                            CropHandle.BR -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f)
                            )
                            CropHandle.MOVE -> {
                                val w = c.right - c.left
                                val h = c.bottom - c.top
                                val nl = (c.left + dx).coerceIn(0f, 1f - w)
                                val nt = (c.top + dy).coerceIn(0f, 1f - h)
                                NormalizedCropRect(nl, nt, nl + w, nt + h)
                            }
                            CropHandle.NONE -> c
                        }.clamped(minSpan)
                        latestCrop = updated
                        onCropChange(updated)
                    },
                    onDragEnd = { activeHandle = CropHandle.NONE },
                    onDragCancel = { activeHandle = CropHandle.NONE }
                )
            }
    ) {
        Image(
            bitmap = imgBmp,
            contentDescription = "Foto tanda tangan untuk dipotong",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val fit = computeFitRect(source.width, source.height, size.width, size.height)
            val l = fit.left + latestCrop.left * fit.width
            val t = fit.top + latestCrop.top * fit.height
            val r = fit.left + latestCrop.right * fit.width
            val b = fit.top + latestCrop.bottom * fit.height

            // Dim outside crop bounds
            val maskColor = Color.Black.copy(alpha = 0.56f)
            drawRect(maskColor, Offset(fit.left, fit.top), Size(fit.width, (t - fit.top).coerceAtLeast(0f)))
            drawRect(maskColor, Offset(fit.left, b), Size(fit.width, (fit.bottom - b).coerceAtLeast(0f)))
            drawRect(maskColor, Offset(fit.left, t), Size((l - fit.left).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))
            drawRect(maskColor, Offset(r, t), Size((fit.right - r).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))

            // Crop border + subtle guides
            drawRect(
                color = accentColor,
                topLeft = Offset(l, t),
                size = Size((r - l).coerceAtLeast(1f), (b - t).coerceAtLeast(1f)),
                style = Stroke(width = 2.dp.toPx())
            )
            val guideColor = Color.White.copy(alpha = 0.35f)
            val gw = (r - l) / 3f
            val gh = (b - t) / 3f
            drawLine(guideColor, Offset(l + gw, t), Offset(l + gw, b), 1.dp.toPx())
            drawLine(guideColor, Offset(l + gw * 2f, t), Offset(l + gw * 2f, b), 1.dp.toPx())
            drawLine(guideColor, Offset(l, t + gh), Offset(r, t + gh), 1.dp.toPx())
            drawLine(guideColor, Offset(l, t + gh * 2f), Offset(r, t + gh * 2f), 1.dp.toPx())

            // Corner handles
            val handleR = 9.dp.toPx()
            val corners = listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
            corners.forEach { c ->
                drawCircle(color = Color.White, radius = handleR, center = c)
                drawCircle(
                    color = accentColor,
                    radius = handleR,
                    center = c,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}

private fun computeFitRect(imgW: Int, imgH: Int, boxW: Float, boxH: Float): Rect {
    if (imgW <= 0 || imgH <= 0 || boxW <= 0f || boxH <= 0f) {
        return Rect(0f, 0f, boxW.coerceAtLeast(1f), boxH.coerceAtLeast(1f))
    }
    val imgRatio = imgW.toFloat() / imgH.toFloat()
    val boxRatio = boxW / boxH
    val drawW: Float
    val drawH: Float
    if (imgRatio > boxRatio) {
        drawW = boxW
        drawH = boxW / imgRatio
    } else {
        drawH = boxH
        drawW = boxH * imgRatio
    }
    val left = (boxW - drawW) / 2f
    val top = (boxH - drawH) / 2f
    return Rect(left, top, left + drawW, top + drawH)
}
