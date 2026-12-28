package com.example.form.ui.preview

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.form.data.FieldAdjustment
import com.example.form.pdf.DrawnElementKind
import com.example.form.pdf.DrawnElementMeta
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark
import com.example.form.util.SignatureSizeHelper
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Computes a clean, element-aware focus zoom level so small checkmarks/strikethroughs zoom in
 * tightly while wider lines/signatures keep surrounding form context clearly visible.
 */
fun computeFocusZoom(el: DrawnElementMeta): Float {
    val wN = (el.rightN - el.leftN).coerceAtLeast(0.01f)
    return when {
        el.kind == DrawnElementKind.CHECK -> 3.6f
        el.isBoxedDigits -> (0.58f / wN).coerceIn(2.2f, 3.6f)
        el.kind == DrawnElementKind.SIGNATURE -> (0.68f / wN).coerceIn(1.9f, 3.0f)
        else -> (0.54f / wN).coerceIn(2.3f, 3.6f)
    }
}

/**
 * Produces human-friendly unique chip labels (e.g. "Centang #1", "Centang #2") when multiple
 * identical marks exist on the same page.
 */
private fun buildDisplayLabels(elements: List<DrawnElementMeta>): Map<String, String> {
    val totals = mutableMapOf<String, Int>()
    elements.forEach { el ->
        val base = el.label.trim()
        totals[base] = (totals[base] ?: 0) + 1
    }
    val seen = mutableMapOf<String, Int>()
    return elements.associate { el ->
        val base = el.label.trim()
        if ((totals[base] ?: 0) > 1) {
            val idx = (seen[base] ?: 0) + 1
            seen[base] = idx
            el.key to "$base #$idx"
        } else {
            el.key to base
        }
    }
}

/**
 * Interactive overlay placed directly on top of the A4 preview page.
 * Shows bounding boxes for every drawn element, allows tap-to-select and finger drag-to-move,
 * and renders a real-time live preview glyph (strikethrough, checkmark, text, or boxed digits)
 * moving immediately across the static PDF background before saving.
 */
@Composable
fun PdfElementsOverlay(
    elements: List<DrawnElementMeta>,
    selectedKey: String?,
    initialAdjustments: Map<String, FieldAdjustment>,
    pendingAdjustments: Map<String, FieldAdjustment>,
    onSelectElement: (String) -> Unit,
    onUpdateAdjustment: (String, FieldAdjustment) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentElements by rememberUpdatedState(elements)
    val currentSelectedKey by rememberUpdatedState(selectedKey)
    val currentInitial by rememberUpdatedState(initialAdjustments)
    val currentPending by rememberUpdatedState(pendingAdjustments)
    val currentOnSelect by rememberUpdatedState(onSelectElement)
    val currentOnUpdate by rememberUpdatedState(onUpdateAdjustment)

    val normalLiveTypeface = remember { Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
    val boldLiveTypeface = remember { Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    val liveTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PosOrangeDark.toArgb()
            typeface = boldLiveTypeface
            textAlign = Paint.Align.LEFT
        }
    }
    val liveBoxPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PosOrangeDark.toArgb()
            typeface = boldLiveTypeface
            textAlign = Paint.Align.CENTER
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("pdf_elements_overlay")
                .pointerInput(widthPx, heightPx) {
                    detectTapGestures { tapOffset ->
                        val nx = tapOffset.x / widthPx
                        val ny = tapOffset.y / heightPx
                        val hit = findBestHitElement(
                            elements = currentElements,
                            nx = nx,
                            ny = ny,
                            initialAdjustments = currentInitial,
                            pendingAdjustments = currentPending
                        )
                        if (hit != null) {
                            currentOnSelect(hit.key)
                        }
                    }
                }
                .pointerInput(widthPx, heightPx) {
                    var dragTargetKey: String? = null
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val nx = startOffset.x / widthPx
                            val ny = startOffset.y / heightPx
                            val curKey = currentSelectedKey
                            val curEl = currentElements.firstOrNull { it.key == curKey }
                            val hitSelected = curEl != null && isInsideVisualBox(
                                el = curEl,
                                nx = nx,
                                ny = ny,
                                pad = 0.045f,
                                saved = currentInitial[curEl.key] ?: FieldAdjustment(),
                                cur = currentPending[curEl.key] ?: FieldAdjustment()
                            )
                            val target = if (hitSelected) {
                                curEl
                            } else {
                                findBestHitElement(
                                    elements = currentElements,
                                    nx = nx,
                                    ny = ny,
                                    initialAdjustments = currentInitial,
                                    pendingAdjustments = currentPending
                                )
                            }
                            dragTargetKey = target?.key
                            if (target != null && target.key != currentSelectedKey) {
                                currentOnSelect(target.key)
                            }
                        },
                        onDragEnd = { dragTargetKey = null },
                        onDragCancel = { dragTargetKey = null },
                        onDrag = { change, dragAmount ->
                            val key = dragTargetKey ?: currentSelectedKey ?: return@detectDragGestures
                            change.consume()
                            val prev = currentPending[key] ?: FieldAdjustment()
                            val next = prev.copy(
                                dxN = (prev.dxN + dragAmount.x / widthPx).coerceIn(-0.25f, 0.25f),
                                dyN = (prev.dyN + dragAmount.y / heightPx).coerceIn(-0.25f, 0.25f)
                            )
                            currentOnUpdate(key, next)
                        }
                    )
                }
        ) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            val guideEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)

            // Draw unselected elements lightly so the selected target stands out cleanly
            elements.forEach { el ->
                if (el.key == selectedKey) return@forEach
                val saved = initialAdjustments[el.key] ?: FieldAdjustment()
                val cur = pendingAdjustments[el.key] ?: FieldAdjustment()
                val rect = computeVisualRect(el, saved, cur)
                val isModified = !cur.isDefault()

                val left = rect.left * size.width
                val top = rect.top * size.height
                val boxW = ((rect.right - rect.left) * size.width).coerceAtLeast(3f)
                val boxH = ((rect.bottom - rect.top) * size.height).coerceAtLeast(3f)

                drawRect(
                    color = if (isModified) PosOrange.copy(alpha = 0.14f) else KopnusNavy.copy(alpha = 0.04f),
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH)
                )
                drawRect(
                    color = if (isModified) PosOrange.copy(alpha = 0.72f) else KopnusNavy.copy(alpha = 0.30f),
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH),
                    style = Stroke(width = if (isModified) 1.6f else 1.0f, pathEffect = if (isModified) null else dashEffect)
                )
            }

            // Draw selected element on top with real-time live preview & alignment guides
            val sel = elements.firstOrNull { it.key == selectedKey }
            if (sel != null) {
                val saved = initialAdjustments[sel.key] ?: FieldAdjustment()
                val cur = pendingAdjustments[sel.key] ?: FieldAdjustment()
                val rect = computeVisualRect(sel, saved, cur)

                val left = rect.left * size.width
                val top = rect.top * size.height
                val boxW = ((rect.right - rect.left) * size.width).coerceAtLeast(5f)
                val boxH = ((rect.bottom - rect.top) * size.height).coerceAtLeast(5f)
                val cx = left + boxW / 2f
                val cy = top + boxH / 2f

                val hasDelta = abs(cur.dxN - saved.dxN) > 0.00015f ||
                    abs(cur.dyN - saved.dyN) > 0.00015f ||
                    abs(cur.sizeScale - saved.sizeScale) > 0.005f ||
                    abs(cur.stepScale - saved.stepScale) > 0.005f ||
                    cur.boldOverride != saved.boldOverride ||
                    cur.italic != saved.italic

                // Mask original baked bitmap mark when moved so the live preview feels truly real-time
                if (hasDelta) {
                    val oL = sel.leftN * size.width
                    val oT = sel.topN * size.height
                    val oW = ((sel.rightN - sel.leftN) * size.width).coerceAtLeast(4f)
                    val oH = ((sel.bottomN - sel.topN) * size.height).coerceAtLeast(4f)
                    drawRect(
                        color = Color.White.copy(alpha = 0.80f),
                        topLeft = Offset(oL - 1f, oT - 1f),
                        size = Size(oW + 2f, oH + 2f)
                    )
                    drawRect(
                        color = KopnusNavy.copy(alpha = 0.42f),
                        topLeft = Offset(oL, oT),
                        size = Size(oW, oH),
                        style = Stroke(width = 0.9f, pathEffect = guideEffect)
                    )
                    drawLine(
                        color = PosOrange.copy(alpha = 0.65f),
                        start = Offset(oL + oW / 2f, oT + oH / 2f),
                        end = Offset(cx, cy),
                        strokeWidth = 1.0f,
                        pathEffect = guideEffect
                    )
                }

                // Extended alignment crosshairs to line up with printed form lines/boxes
                val extX = minOf(size.width * 0.16f, 80f)
                val extY = minOf(size.height * 0.06f, 50f)
                drawLine(
                    color = PosOrange.copy(alpha = 0.45f),
                    start = Offset((left - extX).coerceAtLeast(0f), cy),
                    end = Offset((left + boxW + extX).coerceAtMost(size.width), cy),
                    strokeWidth = 0.8f,
                    pathEffect = guideEffect
                )
                drawLine(
                    color = PosOrange.copy(alpha = 0.45f),
                    start = Offset(cx, (top - extY).coerceAtLeast(0f)),
                    end = Offset(cx, (top + boxH + extY).coerceAtMost(size.height)),
                    strokeWidth = 0.8f,
                    pathEffect = guideEffect
                )

                // Active highlight fill & crisp ring around the moving element
                drawRoundRect(
                    color = PosOrange.copy(alpha = 0.16f),
                    topLeft = Offset(left - 1.5f, top - 1.5f),
                    size = Size(boxW + 3f, boxH + 3f),
                    cornerRadius = CornerRadius(boxH * 0.45f, boxH * 0.45f)
                )
                drawRoundRect(
                    color = PosOrange,
                    topLeft = Offset(left - 1.5f, top - 1.5f),
                    size = Size(boxW + 3f, boxH + 3f),
                    cornerRadius = CornerRadius(boxH * 0.45f, boxH * 0.45f),
                    style = Stroke(width = 1.6f)
                )

                // Live real-time glyph preview so the user sees the actual mark/text moving left/right/up/down
                if (hasDelta) {
                    when {
                        sel.kind == DrawnElementKind.CHECK && sel.label.startsWith("Coret", ignoreCase = true) -> {
                            drawLine(
                                color = PosOrangeDark,
                                start = Offset(left + 1f, cy),
                                end = Offset(left + boxW - 1f, cy),
                                strokeWidth = (boxH * 0.22f).coerceIn(1.2f, 3.2f),
                                cap = StrokeCap.Round
                            )
                        }
                        sel.kind == DrawnElementKind.CHECK -> {
                            val sz = minOf(boxW, boxH) * 0.72f
                            val strokeW = (sz * 0.18f).coerceIn(1.2f, 3.0f)
                            drawLine(
                                color = PosOrangeDark,
                                start = Offset(cx - sz * 0.35f, cy),
                                end = Offset(cx - sz * 0.08f, cy + sz * 0.30f),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = PosOrangeDark,
                                start = Offset(cx - sz * 0.08f, cy + sz * 0.30f),
                                end = Offset(cx + sz * 0.42f, cy - sz * 0.36f),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                        sel.isBoxedDigits -> {
                            val liveWantBold = when (cur.boldOverride) {
                                1 -> true
                                -1 -> false
                                else -> sel.defaultBold
                            }
                            liveBoxPaint.typeface = if (liveWantBold) boldLiveTypeface else normalLiveTypeface
                            liveBoxPaint.isFakeBoldText = false
                            liveBoxPaint.textSkewX = if (cur.italic) -0.22f else 0f
                            val digitsText = sel.label.substringAfterLast(":").trim()
                            val count = digitsText.length.coerceAtLeast(1)
                            val cellW = boxW / count
                            var txtSz = (boxH * 0.80f).coerceAtLeast(4f)
                            liveBoxPaint.textSize = txtSz
                            while (txtSz > 3.5f && liveBoxPaint.measureText("W") > cellW * 0.88f) {
                                txtSz -= 0.4f
                                liveBoxPaint.textSize = txtSz
                            }
                            val fm = liveBoxPaint.fontMetrics
                            val baseline = cy - (fm.ascent + fm.descent) / 2f
                            val nc = drawContext.canvas.nativeCanvas
                            digitsText.forEachIndexed { idx, ch ->
                                val cellCx = left + (idx + 0.5f) * cellW
                                nc.drawText(ch.toString(), cellCx, baseline, liveBoxPaint)
                            }
                            liveBoxPaint.textSkewX = 0f
                        }
                        sel.kind == DrawnElementKind.TEXT -> {
                            val liveWantBold = when (cur.boldOverride) {
                                1 -> true
                                -1 -> false
                                else -> sel.defaultBold
                            }
                            liveTextPaint.typeface = if (liveWantBold) boldLiveTypeface else normalLiveTypeface
                            liveTextPaint.isFakeBoldText = false
                            liveTextPaint.textSkewX = if (cur.italic) -0.22f else 0f
                            val previewText = sel.label
                            var txtSz = (boxH * 0.78f).coerceAtLeast(4f)
                            liveTextPaint.textSize = txtSz
                            liveTextPaint.textScaleX = 1f
                            val measured = liveTextPaint.measureText(previewText)
                            if (measured > boxW && measured > 0f) {
                                liveTextPaint.textScaleX = (boxW / measured).coerceIn(0.62f, 1f)
                            }
                            val fm = liveTextPaint.fontMetrics
                            val baseline = cy - (fm.ascent + fm.descent) / 2f
                            drawContext.canvas.nativeCanvas.drawText(previewText, left + 1f, baseline, liveTextPaint)
                            liveTextPaint.textScaleX = 1f
                            liveTextPaint.textSkewX = 0f
                        }
                        else -> Unit
                    }
                }

                // Boxed-digit spacing tick preview
                if (sel.isBoxedDigits) {
                    val digitsText = sel.label.substringAfterLast(":").trim()
                    val count = digitsText.length.coerceAtLeast(2)
                    val tickStep = boxW / count
                    for (i in 1 until count) {
                        val tx = left + i * tickStep
                        drawLine(
                            color = PosOrangeDark.copy(alpha = 0.55f),
                            start = Offset(tx, top),
                            end = Offset(tx, top + boxH),
                            strokeWidth = 0.7f
                        )
                    }
                }

                // Subtle corner grip dots sized proportionally for zoomed view
                val dotR = 2.4f
                listOf(
                    Offset(left, top),
                    Offset(left + boxW, top),
                    Offset(left, top + boxH),
                    Offset(left + boxW, top + boxH)
                ).forEach { corner ->
                    drawCircle(color = Color.White, radius = dotR + 0.9f, center = corner)
                    drawCircle(color = PosOrangeDark, radius = dotR, center = corner)
                }
            }
        }
    }
}

private data class NormRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

private fun computeVisualRect(
    el: DrawnElementMeta,
    saved: FieldAdjustment,
    cur: FieldAdjustment
): NormRect {
    val dDx = cur.dxN - saved.dxN
    val dDy = cur.dyN - saved.dyN
    val ratioSize = (cur.sizeScale / saved.sizeScale.coerceAtLeast(0.1f)).coerceIn(0.4f, 2.5f)
    val ratioStep = if (el.isBoxedDigits) {
        (cur.stepScale / saved.stepScale.coerceAtLeast(0.1f)).coerceIn(0.5f, 2.0f)
    } else {
        1f
    }

    return if (el.isBoxedDigits) {
        val baseW = (el.rightN - el.leftN).coerceAtLeast(0.01f)
        val newW = baseW * ratioStep
        val cy = (el.topN + el.bottomN) / 2f + dDy
        val halfH = ((el.bottomN - el.topN) / 2f) * ratioSize
        val left = el.leftN + dDx
        NormRect(left = left, top = cy - halfH, right = left + newW, bottom = cy + halfH)
    } else if (el.kind == DrawnElementKind.SIGNATURE || el.kind == DrawnElementKind.CHECK) {
        val cx = (el.leftN + el.rightN) / 2f + dDx
        val cy = (el.topN + el.bottomN) / 2f + dDy
        val halfW = ((el.rightN - el.leftN) / 2f) * ratioSize
        val halfH = ((el.bottomN - el.topN) / 2f) * ratioSize
        NormRect(left = cx - halfW, top = cy - halfH, right = cx + halfW, bottom = cy + halfH)
    } else {
        val h = (el.bottomN - el.topN) * ratioSize
        val w = (el.rightN - el.leftN) * ratioSize
        val left = el.leftN + dDx
        val bottom = el.bottomN + dDy
        NormRect(left = left, top = bottom - h, right = left + w, bottom = bottom)
    }
}

private fun isInsideVisualBox(
    el: DrawnElementMeta,
    nx: Float,
    ny: Float,
    pad: Float,
    saved: FieldAdjustment,
    cur: FieldAdjustment
): Boolean {
    val r = computeVisualRect(el, saved, cur)
    return nx >= (r.left - pad) && nx <= (r.right + pad) && ny >= (r.top - pad) && ny <= (r.bottom + pad)
}

private fun findBestHitElement(
    elements: List<DrawnElementMeta>,
    nx: Float,
    ny: Float,
    initialAdjustments: Map<String, FieldAdjustment>,
    pendingAdjustments: Map<String, FieldAdjustment>
): DrawnElementMeta? {
    val candidates = elements.filter { el ->
        isInsideVisualBox(
            el = el,
            nx = nx,
            ny = ny,
            pad = 0.020f,
            saved = initialAdjustments[el.key] ?: FieldAdjustment(),
            cur = pendingAdjustments[el.key] ?: FieldAdjustment()
        )
    }
    if (candidates.isEmpty()) return null
    return candidates.minByOrNull { el ->
        max(el.rightN - el.leftN, 0.005f) * max(el.bottomN - el.topN, 0.005f)
    }
}

/**
 * Compact docked bottom panel for fine-tuning the selected element's position (D-pad 0.2 mm / 1.0 mm),
 * size scale, and boxed-digit spacing, then saving permanently for all future reports.
 */
@Composable
fun PdfPositionControlPanel(
    elements: List<DrawnElementMeta>,
    selectedKey: String?,
    pendingAdjustments: Map<String, FieldAdjustment>,
    isLandscape: Boolean,
    stepMm: Float,
    isZoomedEdit: Boolean,
    hasUnsavedChanges: Boolean,
    onSelectElement: (String) -> Unit,
    onToggleStepMm: () -> Unit,
    onToggleZoomEdit: () -> Unit,
    onUpdateAdjustment: (String, FieldAdjustment) -> Unit,
    onResetElement: (String) -> Unit,
    onResetPage: () -> Unit,
    onSaveAndApply: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onExitEditMode: () -> Unit
) {
    val pageWidthMm = if (isLandscape) 297f else 210f
    val pageHeightMm = if (isLandscape) 210f else 297f
    val selectedElement = elements.firstOrNull { it.key == selectedKey }
    val selectedAdj = selectedElement?.let { pendingAdjustments[it.key] } ?: FieldAdjustment()
    val hasAnyPageOverride = pendingAdjustments.values.any { !it.isDefault() }
    val displayLabels = remember(elements) { buildDisplayLabels(elements) }

    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header row: active field info or instruction + compact backup icons + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (selectedElement != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = PosOrangeContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = selectedElement.kind.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PosOrangeDark,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = displayLabels[selectedElement.key] ?: selectedElement.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KopnusNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val dxMm = formatSignedMm(selectedAdj.dxN * pageWidthMm)
                        val dyMm = formatSignedMm(selectedAdj.dyN * pageHeightMm)
                        val ptSummary = if (selectedElement.baseSizePt > 0f) {
                            val effectiveBold = when (selectedAdj.boldOverride) {
                                1 -> true
                                -1 -> false
                                else -> selectedElement.defaultBold
                            }
                            val styleSuffix = buildList {
                                if (effectiveBold) add("Tebal") else if (selectedAdj.boldOverride == -1) add("Tipis")
                                if (selectedAdj.italic) add("Miring")
                            }.joinToString(" ")
                            val stylePart = if (styleSuffix.isNotEmpty()) " • $styleSuffix" else ""
                            " • Font: ${formatPt(selectedElement.baseSizePt * selectedAdj.sizeScale)}$stylePart"
                        } else if (selectedElement.kind == DrawnElementKind.SIGNATURE) {
                            " • Ukuran: ${SignatureSizeHelper.formatLevel(SignatureSizeHelper.scaleToLevel(selectedAdj.sizeScale))}"
                        } else ""
                        Text(
                            text = "X: $dxMm • Y: $dyMm$ptSummary",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Atur Posisi Satu per Satu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KopnusNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (elements.isEmpty()) {
                                "Tidak ada isian tergambar pada halaman ini."
                            } else {
                                "Pilih satu kolom di bawah atau ketuk di kertas untuk zoom fokus."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportBackup,
                        modifier = Modifier.testTag("editor_export_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Export setelan posisi",
                            tint = KopnusNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onImportBackup,
                        modifier = Modifier.testTag("editor_import_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Upload setelan posisi",
                            tint = PosOrangeDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onExitEditMode,
                        modifier = Modifier.testTag("exit_position_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup mode atur posisi",
                            tint = KopnusNavy
                        )
                    }
                }
            }

            // Quick-select chips for all elements on the current page
            if (elements.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    elements.forEach { el ->
                        val isSel = el.key == selectedKey
                        val isMod = pendingAdjustments[el.key]?.isDefault() == false
                        val chipTitle = displayLabels[el.key] ?: el.label
                        FilterChip(
                            selected = isSel,
                            onClick = { onSelectElement(el.key) },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isMod) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSel) Color.White else PosOrange)
                                        )
                                    }
                                    Text(
                                        text = chipTitle.take(20),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KopnusNavy,
                                selectedLabelColor = Color.White,
                                containerColor = KopnusNavyContainer.copy(alpha = 0.6f),
                                labelColor = KopnusNavy
                            )
                        )
                    }
                }
            }

            // Fine-tune controls when an element is selected
            AnimatedVisibility(visible = selectedElement != null) {
                if (selectedElement != null) {
                    val stepDxN = stepMm / pageWidthMm
                    val stepDyN = stepMm / pageHeightMm

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // D-Pad + Step toggle + Zoom Fokus toggle + Reset Element
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NudgeButton(
                                    icon = Icons.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Geser kiri",
                                    tag = "nudge_left_button",
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(dxN = (selectedAdj.dxN - stepDxN).coerceIn(-0.25f, 0.25f))
                                        )
                                    }
                                )
                                NudgeButton(
                                    icon = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Geser atas",
                                    tag = "nudge_up_button",
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(dyN = (selectedAdj.dyN - stepDyN).coerceIn(-0.25f, 0.25f))
                                        )
                                    }
                                )
                                NudgeButton(
                                    icon = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Geser bawah",
                                    tag = "nudge_down_button",
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(dyN = (selectedAdj.dyN + stepDyN).coerceIn(-0.25f, 0.25f))
                                        )
                                    }
                                )
                                NudgeButton(
                                    icon = Icons.Rounded.KeyboardArrowRight,
                                    contentDescription = "Geser kanan",
                                    tag = "nudge_right_button",
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(dxN = (selectedAdj.dxN + stepDxN).coerceIn(-0.25f, 0.25f))
                                        )
                                    }
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onToggleStepMm,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PosOrange.copy(alpha = 0.6f)),
                                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("toggle_nudge_step_button")
                                ) {
                                    Text(
                                        text = if (stepMm <= 0.3f) "0.2" else "1.0",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = PosOrangeDark,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = onToggleZoomEdit,
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = if (isZoomedEdit) KopnusNavy else KopnusNavyContainer,
                                        contentColor = if (isZoomedEdit) Color.White else KopnusNavy
                                    ),
                                    modifier = Modifier.testTag("toggle_edit_zoom_button")
                                ) {
                                    Icon(
                                        imageVector = if (isZoomedEdit) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                                        contentDescription = if (isZoomedEdit) "Lihat halaman penuh" else "Zoom fokus kolom",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onResetElement(selectedElement.key) },
                                    enabled = !selectedAdj.isDefault(),
                                    modifier = Modifier.testTag("reset_element_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = "Reset posisi elemen ini",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Font size (exact pt + -/+ 1 pt steppers for text/boxed digits) or percentage scale (check/signature)
                        if (selectedElement.baseSizePt > 0f) {
                            val basePt = selectedElement.baseSizePt
                            val currentPt = basePt * selectedAdj.sizeScale
                            val minScale = 0.50f
                            val maxScale = 2.20f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Font",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(38.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val targetPt = (currentPt - 1f).coerceAtLeast(basePt * minScale)
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = (targetPt / basePt).coerceIn(minScale, maxScale))
                                        )
                                    },
                                    enabled = selectedAdj.sizeScale > minScale + 0.01f,
                                    modifier = Modifier.testTag("font_size_decrease_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Perkecil ukuran font",
                                        tint = KopnusNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Slider(
                                    value = selectedAdj.sizeScale.coerceIn(minScale, maxScale),
                                    onValueChange = { newVal ->
                                        onUpdateAdjustment(selectedElement.key, selectedAdj.copy(sizeScale = newVal))
                                    },
                                    valueRange = minScale..maxScale,
                                    colors = SliderDefaults.colors(
                                        thumbColor = PosOrange,
                                        activeTrackColor = PosOrange
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("font_size_slider")
                                )
                                IconButton(
                                    onClick = {
                                        val targetPt = (currentPt + 1f).coerceAtMost(basePt * maxScale)
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = (targetPt / basePt).coerceIn(minScale, maxScale))
                                        )
                                    },
                                    enabled = selectedAdj.sizeScale < maxScale - 0.01f,
                                    modifier = Modifier.testTag("font_size_increase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Perbesar ukuran font",
                                        tint = PosOrangeDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = formatPt(currentPt),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(48.dp)
                                )
                            }

                            val effectiveBold = when (selectedAdj.boldOverride) {
                                1 -> true
                                -1 -> false
                                else -> selectedElement.defaultBold
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Gaya",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(38.dp)
                                )
                                FilterChip(
                                    selected = !effectiveBold,
                                    onClick = {
                                        val nextBoldOverride = if (selectedElement.defaultBold) -1 else 0
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(boldOverride = nextBoldOverride)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Tipis",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Normal,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KopnusNavy,
                                        selectedLabelColor = Color.White,
                                        containerColor = KopnusNavyContainer.copy(alpha = 0.55f),
                                        labelColor = KopnusNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("font_style_thin_chip")
                                )
                                FilterChip(
                                    selected = effectiveBold,
                                    onClick = {
                                        val nextBoldOverride = if (!selectedElement.defaultBold) 1 else 0
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(boldOverride = nextBoldOverride)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Tebal",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KopnusNavy,
                                        selectedLabelColor = Color.White,
                                        containerColor = KopnusNavyContainer.copy(alpha = 0.55f),
                                        labelColor = KopnusNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("font_style_bold_chip")
                                )
                                FilterChip(
                                    selected = selectedAdj.italic,
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(italic = !selectedAdj.italic)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Miring",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontStyle = FontStyle.Italic,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PosOrangeDark,
                                        selectedLabelColor = Color.White,
                                        containerColor = PosOrangeContainer.copy(alpha = 0.65f),
                                        labelColor = PosOrangeDark
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("font_style_italic_chip")
                                )
                            }
                        } else if (selectedElement.kind == DrawnElementKind.SIGNATURE) {
                            val currentLevel = SignatureSizeHelper.scaleToLevel(selectedAdj.sizeScale)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Ukuran",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(46.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val nextLevel = SignatureSizeHelper.clamp(currentLevel - 1)
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = SignatureSizeHelper.levelToScale(nextLevel))
                                        )
                                    },
                                    enabled = currentLevel > SignatureSizeHelper.MIN_LEVEL,
                                    modifier = Modifier.testTag("sig_size_decrease_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Perkecil ukuran tanda tangan",
                                        tint = KopnusNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Slider(
                                    value = currentLevel.toFloat(),
                                    onValueChange = { newVal ->
                                        val lvl = SignatureSizeHelper.clamp(newVal.roundToInt())
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = SignatureSizeHelper.levelToScale(lvl))
                                        )
                                    },
                                    valueRange = SignatureSizeHelper.MIN_LEVEL.toFloat()..SignatureSizeHelper.MAX_LEVEL.toFloat(),
                                    steps = SignatureSizeHelper.MAX_LEVEL - SignatureSizeHelper.MIN_LEVEL - 1,
                                    colors = SliderDefaults.colors(
                                        thumbColor = PosOrange,
                                        activeTrackColor = PosOrange
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sig_size_slider")
                                )
                                IconButton(
                                    onClick = {
                                        val nextLevel = SignatureSizeHelper.clamp(currentLevel + 1)
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = SignatureSizeHelper.levelToScale(nextLevel))
                                        )
                                    },
                                    enabled = currentLevel < SignatureSizeHelper.MAX_LEVEL,
                                    modifier = Modifier.testTag("sig_size_increase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Perbesar ukuran tanda tangan",
                                        tint = KopnusNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        onUpdateAdjustment(
                                            selectedElement.key,
                                            selectedAdj.copy(sizeScale = SignatureSizeHelper.levelToScale(SignatureSizeHelper.DEFAULT_LEVEL))
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (currentLevel == 0) KopnusNavyContainer.copy(alpha = 0.4f) else PosOrangeContainer,
                                    modifier = Modifier.testTag("sig_size_reset_value")
                                ) {
                                    Text(
                                        text = SignatureSizeHelper.formatLevel(currentLevel),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = if (currentLevel == 0) KopnusNavy else PosOrangeDark,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Ukuran",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(64.dp)
                                )
                                Slider(
                                    value = selectedAdj.sizeScale.coerceIn(0.50f, 2.20f),
                                    onValueChange = { newVal ->
                                        onUpdateAdjustment(selectedElement.key, selectedAdj.copy(sizeScale = newVal))
                                    },
                                    valueRange = 0.50f..2.20f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = PosOrange,
                                        activeTrackColor = PosOrange
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(selectedAdj.sizeScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = KopnusNavy,
                                    maxLines = 1,
                                    modifier = Modifier.width(42.dp)
                                )
                            }
                        }

                        // Boxed-digit spacing slider (only shown for DD MM YYYY, NIK, NPWP, etc.)
                        if (selectedElement.isBoxedDigits) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Spasi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PosOrangeDark,
                                    maxLines = 1,
                                    modifier = Modifier.width(64.dp)
                                )
                                Slider(
                                    value = selectedAdj.stepScale,
                                    onValueChange = { newVal ->
                                        onUpdateAdjustment(selectedElement.key, selectedAdj.copy(stepScale = newVal))
                                    },
                                    valueRange = 0.70f..1.40f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = KopnusNavy,
                                        activeTrackColor = KopnusNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("boxed_step_scale_slider")
                                )
                                Text(
                                    text = "${(selectedAdj.stepScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = PosOrangeDark,
                                    maxLines = 1,
                                    modifier = Modifier.width(42.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Footer save / reset page row (concise labels so large system fonts never truncate)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onResetPage,
                    enabled = hasAnyPageOverride,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reset_page_positions_button")
                ) {
                    Text("Reset", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onSaveAndApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PosOrange,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_page_positions_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasUnsavedChanges) "Simpan*" else "Simpan",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun NudgeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = KopnusNavyContainer,
            contentColor = KopnusNavy
        ),
        modifier = Modifier.testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun formatSignedMm(mm: Float): String {
    val rounded = (mm * 10f).roundToInt() / 10f
    val prefix = if (rounded > 0f) "+" else ""
    return "$prefix${rounded} mm"
}

private fun formatPt(pt: Float): String {
    val half = (pt * 2f).roundToInt() / 2f
    return if (abs(half - half.roundToInt()) < 0.05f) {
        "${half.roundToInt()}pt"
    } else {
        "${half}pt"
    }
}
