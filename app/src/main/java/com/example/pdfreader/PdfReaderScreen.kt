package com.example.pdfreader

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

sealed class PdfViewerUiState {
    data object Loading : PdfViewerUiState()
    data class Ready(
        val documentName: String,
        val fileSizeBytes: Long?,
        val pageCount: Int,
        val defaultAspectRatio: Float
    ) : PdfViewerUiState()

    data class Error(val kind: PdfErrorKind) : PdfViewerUiState()
}

@Composable
fun PdfReaderScreen(
    uiState: PdfViewerUiState,
    engine: PdfDocumentEngine,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminanceApprox() < 0.45f
    val backdropColor = if (isDark) colorScheme.surfaceContainerLowest else Color(0xFFE7ECF2)

    var showChrome by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val currentPageIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) return@derivedStateOf 0
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            visible.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: listState.firstVisibleItemIndex
        }
    }

    // Tracks a single high-resolution bitmap override for the active page when zoomed in.
    var hiResPageIndex by remember { mutableIntStateOf(-1) }
    var hiResBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pdf_zoom_scale"
    )

    val pageCount = (uiState as? PdfViewerUiState.Ready)?.pageCount ?: 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val horizontalPaddingPx = with(density) { 12.dp.toPx() }
        val basePageWidthPx = (containerWidthPx - horizontalPaddingPx * 2f).roundToInt().coerceIn(320, 1080)

        fun clampOffset(targetScale: Float, x: Float, y: Float): Pair<Float, Float> {
            val maxX = ((targetScale - 1f) * containerWidthPx) / 2f
            val maxY = ((targetScale - 1f) * containerHeightPx) / 2f
            return x.coerceIn(-maxX, maxX) to y.coerceIn(-maxY, maxY)
        }

        fun setZoom(newScale: Float) {
            val clamped = newScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
            scale = clamped
            if (clamped <= 1.02f) {
                offsetX = 0f
                offsetY = 0f
            } else {
                val (cx, cy) = clampOffset(clamped, offsetX, offsetY)
                offsetX = cx
                offsetY = cy
            }
        }

        // Refresh crisp hi-res bitmap only for the single active page when zoomed in.
        LaunchedEffect(uiState, scale, currentPageIndex, basePageWidthPx) {
            if (uiState !is PdfViewerUiState.Ready) return@LaunchedEffect
            if (scale < HI_RES_TRIGGER_SCALE) {
                if (hiResBitmap != null) {
                    hiResBitmap = null
                    hiResPageIndex = -1
                    engine.clearHiResPage()
                }
                return@LaunchedEffect
            }
            delay(200L)
            val targetW = (basePageWidthPx * scale).roundToInt()
            val bmp = engine.renderHiResPage(currentPageIndex, targetW)
            if (bmp != null) {
                hiResPageIndex = currentPageIndex
                hiResBitmap = bmp
            }
        }

        when (uiState) {
            PdfViewerUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.pdf_reader_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            is PdfViewerUiState.Error -> {
                ErrorView(
                    kind = uiState.kind,
                    onClose = onClose
                )
            }

            is PdfViewerUiState.Ready -> {
                // Viewport supporting pinch-to-zoom, pan when zoomed, double-tap zoom, and tap to toggle chrome.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showChrome = !showChrome },
                                onDoubleTap = { tapOffset ->
                                    if (scale > 1.15f) {
                                        setZoom(1f)
                                    } else {
                                        val target = DOUBLE_TAP_ZOOM
                                        val dx = (containerWidthPx / 2f - tapOffset.x) * (target - 1f)
                                        val dy = (containerHeightPx / 2f - tapOffset.y) * (target - 1f)
                                        val (cx, cy) = clampOffset(target, dx, dy)
                                        scale = target
                                        offsetX = cx
                                        offsetY = cy
                                    }
                                }
                            )
                        }
                        .pointerInput(containerWidthPx, containerHeightPx) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        val zoomFactor = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val newScale = (scale * zoomFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
                                        if (newScale <= 1.02f) {
                                            scale = 1f
                                            offsetX = 0f
                                            offsetY = 0f
                                        } else {
                                            val (cx, cy) = clampOffset(
                                                newScale,
                                                offsetX + pan.x,
                                                offsetY + pan.y
                                            )
                                            scale = newScale
                                            offsetX = cx
                                            offsetY = cy
                                        }
                                        event.changes.forEach { it.consume() }
                                    } else if (pressedCount == 1 && scale > 1.02f) {
                                        val pan = event.calculatePan()
                                        if (abs(pan.x) > 0.5f || abs(pan.y) > 0.5f) {
                                            val (cx, cy) = clampOffset(
                                                scale,
                                                offsetX + pan.x,
                                                offsetY + pan.y
                                            )
                                            offsetX = cx
                                            offsetY = cy
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = scale <= 1.02f,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 80.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    ) {
                        items(
                            count = uiState.pageCount,
                            key = { index -> index }
                        ) { index ->
                            val overrideBmp = if (hiResPageIndex == index) hiResBitmap else null
                            PdfPageItem(
                                pageIndex = index,
                                totalPages = uiState.pageCount,
                                targetWidthPx = basePageWidthPx,
                                fallbackAspectRatio = uiState.defaultAspectRatio,
                                engine = engine,
                                hiResOverride = overrideBmp
                            )
                        }
                    }
                }
            }
        }

        // Top Bar
        AnimatedVisibility(
            visible = showChrome || uiState !is PdfViewerUiState.Ready,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("pdf_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        val title = when (uiState) {
                            is PdfViewerUiState.Ready -> uiState.documentName
                            else -> stringResource(R.string.pdf_reader_label)
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState is PdfViewerUiState.Ready) {
                            val pageText = stringResource(
                                R.string.pdf_reader_page_format,
                                currentPageIndex + 1,
                                uiState.pageCount
                            )
                            val sizeText = uiState.fileSizeBytes?.let { " • ${formatBytes(it)}" }.orEmpty()
                            Text(
                                text = "$pageText$sizeText",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState is PdfViewerUiState.Ready) {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("pdf_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.pdf_reader_share),
                                tint = colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onPrint,
                            modifier = Modifier.testTag("pdf_print_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = stringResource(R.string.pdf_reader_print),
                                tint = colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Bottom Floating Control Pill (Page indicator + Quick Zoom buttons)
        AnimatedVisibility(
            visible = showChrome && uiState is PdfViewerUiState.Ready,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(28.dp)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = pageCount > 1) { showJumpDialog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("pdf_page_indicator")
                    ) {
                        Text(
                            text = "${currentPageIndex + 1} / $pageCount",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(colorScheme.outlineVariant.copy(alpha = 0.6f))
                    )

                    IconButton(
                        onClick = { setZoom(scale - ZOOM_STEP) },
                        enabled = scale > MIN_ZOOM + 0.01f,
                        modifier = Modifier.testTag("pdf_zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.pdf_reader_zoom_out),
                            tint = if (scale > MIN_ZOOM + 0.01f) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { setZoom(1f) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("pdf_zoom_reset_button")
                    ) {
                        Text(
                            text = "${(scale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = if (scale > 1.02f) colorScheme.primary else colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { setZoom(scale + ZOOM_STEP) },
                        enabled = scale < MAX_ZOOM - 0.01f,
                        modifier = Modifier.testTag("pdf_zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.pdf_reader_zoom_in),
                            tint = if (scale < MAX_ZOOM - 0.01f) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }

    if (showJumpDialog && pageCount > 1) {
        var input by remember(currentPageIndex) { mutableStateOf((currentPageIndex + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(stringResource(R.string.pdf_reader_jump_title)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 5) input = value
                    },
                    label = { Text(stringResource(R.string.pdf_reader_jump_hint, pageCount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_jump_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = input.toIntOrNull()?.coerceIn(1, pageCount)
                        showJumpDialog = false
                        if (target != null) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                            scope.launch { listState.scrollToItem(target - 1) }
                        }
                    },
                    modifier = Modifier.testTag("pdf_jump_confirm")
                ) {
                    Text(stringResource(R.string.pdf_reader_jump_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PdfPageItem(
    pageIndex: Int,
    totalPages: Int,
    targetWidthPx: Int,
    fallbackAspectRatio: Float,
    engine: PdfDocumentEngine,
    hiResOverride: Bitmap?
) {
    var baseBitmap by remember(pageIndex, targetWidthPx) {
        mutableStateOf(engine.getCachedBasePage(pageIndex, targetWidthPx))
    }
    var aspectRatio by remember(pageIndex) {
        mutableFloatStateOf(engine.getAspectRatio(pageIndex, fallbackAspectRatio))
    }

    LaunchedEffect(pageIndex, targetWidthPx) {
        if (baseBitmap == null) {
            val (bmp, ratio) = engine.renderBasePage(pageIndex, targetWidthPx)
            aspectRatio = ratio
            baseBitmap = bmp
        }
    }

    val displayBitmap = hiResOverride ?: baseBitmap

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .aspectRatio(aspectRatio.coerceIn(0.35f, 3.0f)),
        contentAlignment = Alignment.Center
    ) {
        if (displayBitmap != null) {
            Image(
                bitmap = displayBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.pdf_reader_page_format, pageIndex + 1, totalPages),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ErrorView(
    kind: PdfErrorKind,
    onClose: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val icon = when (kind) {
        PdfErrorKind.PASSWORD_PROTECTED -> Icons.Rounded.Lock
        PdfErrorKind.EMPTY_URI -> Icons.Rounded.PictureAsPdf
        else -> Icons.Rounded.ErrorOutline
    }
    val messageRes = when (kind) {
        PdfErrorKind.EMPTY_URI -> R.string.pdf_reader_error_empty
        PdfErrorKind.PERMISSION_DENIED -> R.string.pdf_reader_error_permission
        PdfErrorKind.PASSWORD_PROTECTED -> R.string.pdf_reader_error_password
        PdfErrorKind.CORRUPT_OR_UNSUPPORTED -> R.string.pdf_reader_error_corrupt
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colorScheme.errorContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.onErrorContainer,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.pdf_reader_error_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onClose,
            modifier = Modifier.testTag("pdf_error_close_button")
        ) {
            Text(stringResource(R.string.action_close))
        }
    }
}

private fun Color.luminanceApprox(): Float {
    return 0.299f * red + 0.587f * green + 0.114f * blue
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024.0).roundToInt()} KB"
        else -> String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 3.5f
private const val DOUBLE_TAP_ZOOM = 2.2f
private const val ZOOM_STEP = 0.5f
private const val HI_RES_TRIGGER_SCALE = 1.55f
