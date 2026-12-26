package com.example.form.ui.preview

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive overlay placed directly on top of the A4 preview page.
 * Shows bounding boxes for every drawn element (text, checkmarks, boxed digits, signatures),
 * allows tap-to-select and finger drag-to-move, and renders a live preview outline
 * showing where the element will land relative to the currently rendered PDF bitmap.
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
                            // Prefer the currently selected element if the finger touches near it
                            val curKey = currentSelectedKey
                            val curEl = currentElements.firstOrNull { it.key == curKey }
                            val hitSelected = curEl != null && isInsideVisualBox(
                                el = curEl,
                                nx = nx,
                                ny = ny,
                                pad = 0.032f,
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
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            val guideEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

            // Draw unselected elements first
            elements.forEach { el ->
                if (el.key == selectedKey) return@forEach
                val saved = initialAdjustments[el.key] ?: FieldAdjustment()
                val cur = pendingAdjustments[el.key] ?: FieldAdjustment()
                val rect = computeVisualRect(el, saved, cur)
                val isModified = !cur.isDefault()

                val left = rect.left * size.width
                val top = rect.top * size.height
                val boxW = ((rect.right - rect.left) * size.width).coerceAtLeast(4f)
                val boxH = ((rect.bottom - rect.top) * size.height).coerceAtLeast(4f)

                drawRect(
                    color = if (isModified) PosOrange.copy(alpha = 0.14f) else KopnusNavy.copy(alpha = 0.06f),
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH)
                )
                drawRect(
                    color = if (isModified) PosOrange.copy(alpha = 0.72f) else KopnusNavy.copy(alpha = 0.42f),
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH),
                    style = Stroke(width = if (isModified) 2.2f else 1.4f, pathEffect = if (isModified) null else dashEffect)
                )
            }

            // Draw selected element on top with clear alignment guides
            val sel = elements.firstOrNull { it.key == selectedKey }
            if (sel != null) {
                val saved = initialAdjustments[sel.key] ?: FieldAdjustment()
                val cur = pendingAdjustments[sel.key] ?: FieldAdjustment()
                val rect = computeVisualRect(sel, saved, cur)

                val left = rect.left * size.width
                val top = rect.top * size.height
                val boxW = ((rect.right - rect.left) * size.width).coerceAtLeast(8f)
                val boxH = ((rect.bottom - rect.top) * size.height).coerceAtLeast(8f)
                val cx = left + boxW / 2f
                val cy = top + boxH / 2f

                val hasDelta = abs(cur.dxN - saved.dxN) > 0.0002f ||
                    abs(cur.dyN - saved.dyN) > 0.0002f ||
                    abs(cur.sizeScale - saved.sizeScale) > 0.005f ||
                    abs(cur.stepScale - saved.stepScale) > 0.005f

                // Ghost outline at original rendered location when shifted
                if (hasDelta) {
                    val oL = sel.leftN * size.width
                    val oT = sel.topN * size.height
                    val oW = ((sel.rightN - sel.leftN) * size.width).coerceAtLeast(6f)
                    val oH = ((sel.bottomN - sel.topN) * size.height).coerceAtLeast(6f)
                    drawRect(
                        color = KopnusNavy.copy(alpha = 0.45f),
                        topLeft = Offset(oL, oT),
                        size = Size(oW, oH),
                        style = Stroke(width = 1.6f, pathEffect = guideEffect)
                    )
                    drawLine(
                        color = PosOrange.copy(alpha = 0.65f),
                        start = Offset(oL + oW / 2f, oT + oH / 2f),
                        end = Offset(cx, cy),
                        strokeWidth = 1.8f,
                        pathEffect = guideEffect
                    )
                }

                // Subtle extended alignment crosshairs
                val extX = minOf(size.width * 0.14f, 90f)
                val extY = minOf(size.height * 0.06f, 60f)
                drawLine(
                    color = PosOrange.copy(alpha = 0.45f),
                    start = Offset((left - extX).coerceAtLeast(0f), cy),
                    end = Offset((left + boxW + extX).coerceAtMost(size.width), cy),
                    strokeWidth = 1.3f,
                    pathEffect = guideEffect
                )
                drawLine(
                    color = PosOrange.copy(alpha = 0.45f),
                    start = Offset(cx, (top - extY).coerceAtLeast(0f)),
                    end = Offset(cx, (top + boxH + extY).coerceAtMost(size.height)),
                    strokeWidth = 1.3f,
                    pathEffect = guideEffect
                )

                // Active highlight fill & crisp oval/rounded ring around the single selected field
                drawRoundRect(
                    color = PosOrange.copy(alpha = 0.20f),
                    topLeft = Offset(left - 3f, top - 3f),
                    size = Size(boxW + 6f, boxH + 6f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(boxH * 0.55f, boxH * 0.55f)
                )
                drawRoundRect(
                    color = PosOrange,
                    topLeft = Offset(left - 3f, top - 3f),
                    size = Size(boxW + 6f, boxH + 6f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(boxH * 0.55f, boxH * 0.55f),
                    style = Stroke(width = 3.2f)
                )

                // Boxed-digit spacing tick preview
                if (sel.isBoxedDigits) {
                    val digitsText = sel.label.substringAfterLast(":").trim()
                    val count = digitsText.length.coerceAtLeast(2)
                    val tickStep = boxW / count
                    for (i in 1 until count) {
                        val tx = left + i * tickStep
                        drawLine(
                            color = PosOrangeDark.copy(alpha = 0.65f),
                            start = Offset(tx, top),
                            end = Offset(tx, top + boxH),
                            strokeWidth = 1.2f
                        )
                    }
                }

                // Corner grip dots
                val dotR = 4.2f
                listOf(
                    Offset(left, top),
                    Offset(left + boxW, top),
                    Offset(left, top + boxH),
                    Offset(left + boxW, top + boxH)
                ).forEach { corner ->
                    drawCircle(color = Color.White, radius = dotR + 1.5f, center = corner)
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
            pad = 0.018f,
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: active field info or instruction + close button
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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = selectedElement.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KopnusNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val dxMm = formatSignedMm(selectedAdj.dxN * pageWidthMm)
                        val dyMm = formatSignedMm(selectedAdj.dyN * pageHeightMm)
                        Text(
                            text = "Geser X: $dxMm • Y: $dyMm • Seret di kertas atau pakai panah",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Mode Atur Posisi Satu per Satu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KopnusNavy
                        )
                        Text(
                            text = if (elements.isEmpty()) {
                                "Tidak ada isian tergambar pada halaman ini."
                            } else {
                                "Ketuk satu jawaban untuk melingkari & menggesernya sendiri (kiri/kanan/atas/bawah). Yang lain tetap diam."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedElement != null) {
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

            // Prominent Export / Upload row when browsing fields (before selecting a specific element)
            if (selectedElement == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KopnusNavy.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_export_backup_wide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            tint = KopnusNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Export Setelan", color = KopnusNavy, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PosOrange.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_import_backup_wide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            tint = PosOrangeDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Setelan", color = PosOrangeDark, maxLines = 1)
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
                                        text = el.label.take(18),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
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

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // D-Pad + Step toggle + Zoom + Reset Element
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
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onToggleStepMm,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PosOrange.copy(alpha = 0.6f)),
                                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                                    modifier = Modifier.testTag("toggle_nudge_step_button")
                                ) {
                                    Text(
                                        text = if (stepMm <= 0.3f) "0.2 mm" else "1.0 mm",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = PosOrangeDark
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
                                        contentDescription = if (isZoomedEdit) "Perkecil tampilan" else "Perbesar 2x",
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

                        // Size scale slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Ukuran",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = KopnusNavy,
                                modifier = Modifier.width(84.dp)
                            )
                            Slider(
                                value = selectedAdj.sizeScale,
                                onValueChange = { newVal ->
                                    onUpdateAdjustment(selectedElement.key, selectedAdj.copy(sizeScale = newVal))
                                },
                                valueRange = 0.60f..1.60f,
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
                                modifier = Modifier.width(42.dp)
                            )
                        }

                        // Boxed-digit spacing slider (only shown for DD MM YYYY, NIK, NPWP, etc.)
                        if (selectedElement.isBoxedDigits) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Spasi Kotak",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PosOrangeDark,
                                    modifier = Modifier.width(84.dp)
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
                                    modifier = Modifier.width(42.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Footer save / reset page row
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
                    Text("Reset Halaman", maxLines = 1)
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
                        text = if (hasUnsavedChanges) "Simpan & Terapkan*" else "Simpan & Terapkan",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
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
