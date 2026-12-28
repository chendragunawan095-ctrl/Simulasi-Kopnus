package com.example.form.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.form.ui.theme.EmeraldContainer
import com.example.form.ui.theme.EmeraldReady
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark
import com.example.form.util.SignatureBgRemover
import com.example.form.util.SignatureCodec
import com.example.form.util.SignatureInkMode
import com.example.form.util.SignatureSizeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Self-contained signature slot supporting BOTH finger-drawing AND zero-permission
 * gallery import with automatic offline paper/background removal.
 */
@Composable
fun SignatureSlotCard(
    label: String,
    subtitle: String? = null,
    encoded: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "sig",
    enabled: Boolean = true,
    disabledMessage: String? = null,
    sizeLevel: Int? = null,
    onSizeLevelChange: ((Int) -> Unit)? = null
) {
    var showPad by remember { mutableStateOf(false) }
    var pendingGalleryUri by remember { mutableStateOf<Uri?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingGalleryUri = uri
        }
    }

    val isImage = remember(encoded) { SignatureCodec.isImageSignature(encoded) }
    val previewBmp = remember(encoded) {
        if (isImage) SignatureCodec.decodeBitmap(encoded) else null
    }
    DisposableEffect(previewBmp) {
        onDispose {
            // Keep GC safe: do not recycle if recomposition still holds reference on Compose draw
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (enabled && encoded.isNotBlank()) 1.5.dp else 1.dp,
            color = when {
                !enabled -> MaterialTheme.colorScheme.outlineVariant
                encoded.isNotBlank() -> KopnusNavy.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val infoText = if (!enabled && !disabledMessage.isNullOrBlank()) disabledMessage else subtitle
                    if (!infoText.isNullOrBlank()) {
                        Text(
                            text = infoText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (enabled && encoded.isNotBlank()) {
                    Surface(
                        color = if (isImage) EmeraldContainer else PosOrangeContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (isImage) "Foto Bersih" else "Goresan",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isImage) EmeraldReady else PosOrangeDark,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (enabled) {
                // Preview box (checkerboard when image is present so transparency is visible)
                Surface(
                    onClick = { showPad = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .testTag("${testTagPrefix}_preview"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color.White
                ) {
                    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))) {
                        val safeLevel = SignatureSizeHelper.clamp(sizeLevel ?: SignatureSizeHelper.DEFAULT_LEVEL)
                        val previewScale = SignatureSizeHelper.levelToScale(safeLevel).coerceIn(0.45f, 1.55f)
                        if (encoded.isNotBlank()) {
                            if (isImage && previewBmp != null) {
                                CheckerboardBackground(
                                    modifier = Modifier.fillMaxSize(),
                                    cellDp = 8f,
                                    colorLight = Color.White,
                                    colorDark = Color(0xFFF1F5F9)
                                )
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = "Pratinjau $label",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .graphicsLayer(
                                            scaleX = previewScale,
                                            scaleY = previewScale
                                        )
                                )
                            } else {
                                val strokes = remember(encoded) { SignatureCodec.decode(encoded) }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .graphicsLayer(
                                            scaleX = previewScale,
                                            scaleY = previewScale
                                        )
                                ) {
                                    val strokeStyle = Stroke(
                                        width = 3.5f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    strokes.forEach { pts ->
                                        if (pts.size >= 2) {
                                            val p = Path().apply {
                                                moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                                for (i in 1 until pts.size) {
                                                    lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                                }
                                            }
                                            drawPath(p, color = Color(0xFF0B2447), style = strokeStyle)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Draw,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Belum ada tanda tangan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Size stepper (default 0, range -10..+15) when signature exists
                if (encoded.isNotBlank() && sizeLevel != null && onSizeLevelChange != null) {
                    val safeLevel = SignatureSizeHelper.clamp(sizeLevel)
                    Surface(
                        color = KopnusNavyContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ukuran TTD",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KopnusNavy,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (safeLevel == 0) "Default (0)" else "Ketuk angka untuk reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSizeLevelChange(SignatureSizeHelper.clamp(safeLevel - 1)) },
                                    enabled = safeLevel > SignatureSizeHelper.MIN_LEVEL,
                                    modifier = Modifier.testTag("${testTagPrefix}_size_dec")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Perkecil ukuran $label",
                                        tint = if (safeLevel > SignatureSizeHelper.MIN_LEVEL) KopnusNavy else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onSizeLevelChange(SignatureSizeHelper.DEFAULT_LEVEL) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (safeLevel == 0) Color.White else PosOrangeContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (safeLevel == 0) MaterialTheme.colorScheme.outlineVariant else PosOrange
                                    ),
                                    modifier = Modifier
                                        .testTag("${testTagPrefix}_size_val")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .height(20.dp)
                                    ) {
                                        Text(
                                            text = SignatureSizeHelper.formatLevel(safeLevel),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            color = if (safeLevel == 0) KopnusNavy else PosOrangeDark,
                                            maxLines = 1
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onSizeLevelChange(SignatureSizeHelper.clamp(safeLevel + 1)) },
                                    enabled = safeLevel < SignatureSizeHelper.MAX_LEVEL,
                                    modifier = Modifier.testTag("${testTagPrefix}_size_inc")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Perbesar ukuran $label",
                                        tint = if (safeLevel < SignatureSizeHelper.MAX_LEVEL) KopnusNavy else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action row: Gallery (auto bg removal) + Draw + Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            pickImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PosOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Galeri (Bersih)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { showPad = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTagPrefix}_draw_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Gambar")
                    }

                    if (encoded.isNotBlank()) {
                        IconButton(
                            onClick = { onSave("") },
                            modifier = Modifier.testTag("${testTagPrefix}_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus $label",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPad) {
        SignaturePadDialog(
            title = label,
            initialEncoded = encoded,
            onDismiss = { showPad = false },
            onPickFromGallery = {
                showPad = false
                pickImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSave = { saved ->
                showPad = false
                onSave(saved)
            }
        )
    }

    pendingGalleryUri?.let { uri ->
        SignatureBgRemoverDialog(
            title = "Bersihkan Latar — $label",
            imageUri = uri,
            onDismiss = { pendingGalleryUri = null },
            onSave = { pngEncoded ->
                pendingGalleryUri = null
                onSave(pngEncoded)
            }
        )
    }
}

/**
 * Interactive offline background remover dialog for gallery signature photos.
 */
@Composable
fun SignatureBgRemoverDialog(
    title: String,
    imageUri: Uri,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    var sourceBmp by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var processedBmp by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(true) }

    var sensitivity by remember { mutableFloatStateOf(0.45f) }
    var inkBoost by remember { mutableFloatStateOf(0.65f) }
    var inkMode by remember { mutableStateOf(SignatureInkMode.NAVY) }
    var showWhitePaper by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        isProcessing = true
        loadError = null
        val loaded = SignatureBgRemover.loadNormalizedSource(context, imageUri, maxDimPx = 920)
        if (loaded == null) {
            loadError = "Gagal membaca gambar. Coba pilih foto tanda tangan lain."
            isProcessing = false
        } else {
            sourceBmp = loaded
        }
    }

    LaunchedEffect(sourceBmp, sensitivity, inkBoost, inkMode) {
        val src = sourceBmp ?: return@LaunchedEffect
        isProcessing = true
        delay(65L) // smooth debounce while dragging sliders
        val cleaned = withContext(Dispatchers.Default) {
            SignatureBgRemover.removeBackground(
                source = src,
                sensitivity = sensitivity,
                inkBoost = inkBoost,
                inkMode = inkMode
            )
        }
        processedBmp = cleaned
        isProcessing = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = PosOrangeContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = PosOrangeDark,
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Latar kertas otomatis dihapus agar rapi saat ditempel di formulir A4.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Preview with checkerboard or white paper toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, KopnusNavy.copy(alpha = 0.28f)),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (showWhitePaper) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White)
                            )
                        } else {
                            CheckerboardBackground(
                                modifier = Modifier.fillMaxSize(),
                                cellDp = 12f,
                                colorLight = Color.White,
                                colorDark = Color(0xFFE6ECF3)
                            )
                        }

                        val bmp = processedBmp
                        if (loadError != null) {
                            Text(
                                text = loadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            )
                        } else if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Hasil hapus latar tanda tangan",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                            )
                        }

                        if (isProcessing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = PosOrange,
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 3.dp
                                )
                            }
                        }

                        // Background preview toggle pill
                        Surface(
                            onClick = { showWhitePaper = !showWhitePaper },
                            shape = RoundedCornerShape(999.dp),
                            color = KopnusNavy.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (showWhitePaper) "Lihat Transparan" else "Uji di Kertas Putih",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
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
                                selectedContainerColor = KopnusNavy,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Sensitivity slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bersihkan Latar / Bayangan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(sensitivity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = PosOrangeDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        valueRange = 0.08f..0.90f,
                        colors = SliderDefaults.colors(
                            thumbColor = PosOrange,
                            activeTrackColor = PosOrange
                        )
                    )
                }

                // Ink darkness boost slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ketegasan Tinta",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(inkBoost * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = KopnusNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = inkBoost,
                        onValueChange = { inkBoost = it },
                        valueRange = 0.10f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = KopnusNavy,
                            activeTrackColor = KopnusNavy
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        enabled = processedBmp != null && !isProcessing && loadError == null,
                        onClick = {
                            processedBmp?.let { bmp ->
                                val encoded = SignatureBgRemover.encodeToSignatureString(bmp)
                                onSave(encoded)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PosOrange,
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
private fun CheckerboardBackground(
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
                val color = if ((r + c) % 2 == 0) colorLight else colorDark
                drawRect(
                    color = color,
                    topLeft = Offset(c * cellPx, r * cellPx),
                    size = Size(cellPx, cellPx)
                )
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    title: String,
    initialEncoded: String,
    onDismiss: () -> Unit,
    onPickFromGallery: (() -> Unit)? = null,
    onSave: (String) -> Unit
) {
    val strokes = remember {
        mutableStateListOf<List<Pair<Float, Float>>>().apply {
            addAll(SignatureCodec.decode(initialEncoded))
        }
    }
    var activeStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (onPickFromGallery != null) {
                        TextButton(onClick = onPickFromGallery) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = PosOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Galeri", color = PosOrangeDark, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Text(
                    text = "Goreskan tanda tangan dengan jari di kotak bawah, atau ambil foto tanda tangan dari galeri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, KopnusNavy.copy(alpha = 0.35f)),
                    color = Color.White
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            activeStroke = listOf(nx to ny)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            activeStroke = activeStroke + (nx to ny)
                                        },
                                        onDragEnd = {
                                            if (activeStroke.size >= 2) {
                                                strokes.add(activeStroke)
                                            }
                                            activeStroke = emptyList()
                                        }
                                    )
                                }
                        ) {
                            val baselineY = size.height * 0.78f
                            drawLine(
                                color = Color(0xFFDCE4EE),
                                start = Offset(24f, baselineY),
                                end = Offset(size.width - 24f, baselineY),
                                strokeWidth = 2f
                            )

                            val ink = Color(0xFF0B2447)
                            val strokeStyle = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            fun drawNormStroke(pts: List<Pair<Float, Float>>) {
                                if (pts.size < 2) return
                                val p = Path().apply {
                                    moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                    }
                                }
                                drawPath(p, color = ink, style = strokeStyle)
                            }
                            strokes.forEach { drawNormStroke(it) }
                            drawNormStroke(activeStroke)
                        }
                        if (strokes.isEmpty() && activeStroke.isEmpty()) {
                            Text(
                                text = "Goreskan tanda tangan di sini",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        strokes.clear()
                        activeStroke = emptyList()
                    }) {
                        Text("Hapus")
                    }
                    Row {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Batal")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onSave(SignatureCodec.encode(strokes.toList())) },
                            colors = ButtonDefaults.buttonColors(containerColor = KopnusNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_signature_button")
                        ) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible wrapper kept in case any caller still uses SignaturePreviewBox.
 */
@Composable
fun SignaturePreviewBox(
    label: String,
    encoded: String,
    onTapEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onTapEdit,
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (encoded.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        color = Color.White
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(8.dp)
        ) {
            if (encoded.isNotBlank()) {
                if (SignatureCodec.isImageSignature(encoded)) {
                    val bmp = remember(encoded) { SignatureCodec.decodeBitmap(encoded) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(top = 14.dp)
                        )
                    }
                } else {
                    val strokes = remember(encoded) { SignatureCodec.decode(encoded) }
                    Canvas(modifier = Modifier.fillMaxSize().padding(top = 14.dp)) {
                        val strokeStyle = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        strokes.forEach { pts ->
                            if (pts.size >= 2) {
                                val p = Path().apply {
                                    moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                    }
                                }
                                drawPath(p, color = Color(0xFF0B2447), style = strokeStyle)
                            }
                        }
                    }
                }
                Text(
                    text = "$label • Ketuk ubah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Ketuk untuk tanda tangan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
