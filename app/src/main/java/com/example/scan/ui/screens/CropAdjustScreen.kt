package com.example.scan.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.scan.scanner.DocumentEnhancer
import com.example.scan.scanner.DocumentQuad
import com.example.scan.scanner.DraftPage
import com.example.scan.scanner.NormPoint
import com.example.scan.ui.theme.BrandHeroBottom
import com.example.scan.ui.theme.BrandHeroTop
import com.example.scan.ui.theme.BrandOrangeAccent
import com.example.scan.ui.theme.BrandOrangeGlow
import com.example.scan.ui.theme.OrangeVibrant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private val CORNER_LABELS = listOf("Kiri Atas", "Kanan Atas", "Kanan Bawah", "Kiri Bawah")

@Composable
fun CropAdjustScreen(
    page: DraftPage?,
    isBusy: Boolean,
    onQuadChange: (DocumentQuad) -> Unit,
    onAutoDetect: () -> Unit,
    onRotate: () -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var baseBitmap by remember(page?.originalPath) { mutableStateOf<Bitmap?>(null) }
    val rotationDeg = ((page?.rotationDegrees ?: 0) % 360 + 360) % 360

    val displayBitmap = remember(baseBitmap, rotationDeg) {
        val src = baseBitmap ?: return@remember null
        if (rotationDeg == 0) src else DocumentEnhancer.rotateBitmap(src, rotationDeg)
    }

    val initialQuad = remember(page?.id) { page?.quad ?: DocumentQuad.fullFrame(0.02f) }
    var workingQuad by remember(page?.id, page?.quad) {
        mutableStateOf(page?.quad ?: DocumentQuad.fullFrame(0.02f))
    }
    // 0..3 = corner handles (TL, TR, BR, BL), 4..7 = edge midpoint handles (Top, Right, Bottom, Left)
    var activeHandle by remember { mutableIntStateOf(-1) }

    LaunchedEffect(page?.originalPath) {
        val path = page?.originalPath ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            DocumentEnhancer.loadOrientedBitmap(File(path), maxLongEdge = 1800)
        }
        baseBitmap = loaded
    }

    DisposableEffect(Unit) {
        onDispose {
            baseBitmap?.recycle()
            baseBitmap = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF061121)),
    ) {
        // Corporate Kopnuspos Navy Header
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
                    modifier = Modifier.testTag("crop_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KOPNUSPOS • PRESISI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            fontSize = 10.sp,
                        ),
                        color = BrandOrangeGlow,
                    )
                    Text(
                        text = "Crop Sudut Manual",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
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

        // Subtle instruction badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
            ) {
                val hintText = when {
                    activeHandle in 0..3 -> "Mengatur sudut: ${CORNER_LABELS[activeHandle]}"
                    activeHandle in 4..7 -> "Menggeser sisi kertas"
                    else -> "Geser 4 titik sudut atau tengah sisi agar pas"
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activeHandle >= 0) BrandOrangeGlow else Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // Interactive Crop Canvas with 8 handles + 2.6x Loupe Magnifier
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = displayBitmap
            if (bmp == null) {
                CircularProgressIndicator(color = OrangeVibrant)
            } else {
                val density = LocalDensity.current
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }
                val scale = min(boxW / bmp.width.toFloat(), boxH / bmp.height.toFloat())
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val offsetX = (boxW - drawW) * 0.5f
                val offsetY = (boxH - drawH) * 0.5f
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                val cornerTouchRadius = with(density) { 48.dp.toPx() }
                val edgeTouchRadius = with(density) { 38.dp.toPx() }

                val displayedQuad = quadToDisplay(workingQuad, rotationDeg)

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("crop_canvas")
                        .pointerInput(drawW, drawH, offsetX, offsetY, rotationDeg) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val dq = quadToDisplay(workingQuad, rotationDeg)
                                    val corners = dq.asList().map {
                                        Offset(offsetX + it.x * drawW, offsetY + it.y * drawH)
                                    }
                                    var best = -1
                                    var bestDist = cornerTouchRadius
                                    corners.forEachIndexed { idx, p ->
                                        val d = hypot(start.x - p.x, start.y - p.y)
                                        if (d < bestDist) {
                                            bestDist = d
                                            best = idx
                                        }
                                    }
                                    // If no corner grabbed, check the 4 edge midpoint pills
                                    if (best == -1) {
                                        val mids = listOf(
                                            mid(corners[0], corners[1]),
                                            mid(corners[1], corners[2]),
                                            mid(corners[2], corners[3]),
                                            mid(corners[3], corners[0]),
                                        )
                                        var bestEdgeDist = edgeTouchRadius
                                        mids.forEachIndexed { idx, p ->
                                            val d = hypot(start.x - p.x, start.y - p.y)
                                            if (d < bestEdgeDist) {
                                                bestEdgeDist = d
                                                best = 4 + idx
                                            }
                                        }
                                    }
                                    activeHandle = best
                                },
                                onDragEnd = {
                                    if (activeHandle >= 0) {
                                        onQuadChange(workingQuad)
                                    }
                                    activeHandle = -1
                                },
                                onDragCancel = {
                                    activeHandle = -1
                                },
                                onDrag = { change, dragAmount ->
                                    if (activeHandle < 0) return@detectDragGestures
                                    change.consume()
                                    val dq = quadToDisplay(workingQuad, rotationDeg)
                                    val updatedDisplay: DocumentQuad = when (activeHandle) {
                                        in 0..3 -> {
                                            val pos = change.position
                                            val nx = ((pos.x - offsetX) / drawW).coerceIn(0.01f, 0.99f)
                                            val ny = ((pos.y - offsetY) / drawH).coerceIn(0.01f, 0.99f)
                                            val np = NormPoint(nx, ny)
                                            when (activeHandle) {
                                                0 -> dq.copy(topLeft = np)
                                                1 -> dq.copy(topRight = np)
                                                2 -> dq.copy(bottomRight = np)
                                                else -> dq.copy(bottomLeft = np)
                                            }
                                        }
                                        else -> {
                                            val dx = dragAmount.x / drawW
                                            val dy = dragAmount.y / drawH
                                            fun shift(p: NormPoint) = NormPoint(p.x + dx, p.y + dy).clamped()
                                            when (activeHandle) {
                                                4 -> dq.copy(topLeft = shift(dq.topLeft), topRight = shift(dq.topRight))
                                                5 -> dq.copy(topRight = shift(dq.topRight), bottomRight = shift(dq.bottomRight))
                                                6 -> dq.copy(bottomRight = shift(dq.bottomRight), bottomLeft = shift(dq.bottomLeft))
                                                else -> dq.copy(bottomLeft = shift(dq.bottomLeft), topLeft = shift(dq.topLeft))
                                            }
                                        }
                                    }
                                    if (isManualQuadValid(updatedDisplay)) {
                                        workingQuad = quadFromDisplay(updatedDisplay, rotationDeg)
                                    }
                                },
                            )
                        },
                ) {
                    // Draw oriented document photo
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    )

                    val tl = Offset(offsetX + displayedQuad.topLeft.x * drawW, offsetY + displayedQuad.topLeft.y * drawH)
                    val tr = Offset(offsetX + displayedQuad.topRight.x * drawW, offsetY + displayedQuad.topRight.y * drawH)
                    val br = Offset(offsetX + displayedQuad.bottomRight.x * drawW, offsetY + displayedQuad.bottomRight.y * drawH)
                    val bl = Offset(offsetX + displayedQuad.bottomLeft.x * drawW, offsetY + displayedQuad.bottomLeft.y * drawH)

                    val quadPath = Path().apply {
                        moveTo(tl.x, tl.y)
                        lineTo(tr.x, tr.y)
                        lineTo(br.x, br.y)
                        lineTo(bl.x, bl.y)
                        close()
                    }

                    // Dim outside region
                    val outsidePath = Path().apply {
                        addRect(Rect(offsetX, offsetY, offsetX + drawW, offsetY + drawH))
                        addPath(quadPath)
                        fillType = PathFillType.EvenOdd
                    }
                    drawPath(outsidePath, Color.Black.copy(alpha = 0.58f))

                    // Subtle rule-of-thirds perspective guide grid
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    val gridColor = Color.White.copy(alpha = 0.30f)
                    for (frac in listOf(1f / 3f, 2f / 3f)) {
                        drawLine(
                            gridColor,
                            Offset(tl.x + (tr.x - tl.x) * frac, tl.y + (tr.y - tl.y) * frac),
                            Offset(bl.x + (br.x - bl.x) * frac, bl.y + (br.y - bl.y) * frac),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash,
                        )
                        drawLine(
                            gridColor,
                            Offset(tl.x + (bl.x - tl.x) * frac, tl.y + (bl.y - tl.y) * frac),
                            Offset(tr.x + (br.x - tr.x) * frac, tr.y + (br.y - tr.y) * frac),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash,
                        )
                    }

                    // Quad border
                    drawPath(
                        quadPath,
                        color = OrangeVibrant,
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Edge midpoint pill handles (slide entire side cleanly)
                    val edgeMids = listOf(mid(tl, tr), mid(tr, br), mid(br, bl), mid(bl, tl))
                    edgeMids.forEachIndexed { idx, mp ->
                        val isActive = activeHandle == (4 + idx)
                        val isHorizontal = idx == 0 || idx == 2
                        val pw = (if (isHorizontal) 26.dp else 9.dp).toPx()
                        val ph = (if (isHorizontal) 9.dp else 26.dp).toPx()
                        drawRoundRect(
                            color = if (isActive) OrangeVibrant else Color.White,
                            topLeft = Offset(mp.x - pw * 0.5f, mp.y - ph * 0.5f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                        drawRoundRect(
                            color = if (isActive) Color.White else BrandHeroTop.copy(alpha = 0.7f),
                            topLeft = Offset(mp.x - pw * 0.5f, mp.y - ph * 0.5f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    // 4 Corner handles (high-contrast white + Kopnuspos orange)
                    val handleR = 13.dp.toPx()
                    listOf(tl, tr, br, bl).forEachIndexed { idx, pt ->
                        val isActive = idx == activeHandle
                        val r = if (isActive) handleR * 1.25f else handleR
                        drawCircle(Color.Black.copy(alpha = 0.42f), radius = r + 3.dp.toPx(), center = pt)
                        drawCircle(Color.White, radius = r, center = pt)
                        drawCircle(if (isActive) BrandHeroTop else OrangeVibrant, radius = r * 0.55f, center = pt)
                    }

                    // High-precision 2.6x Magnifier Loupe when dragging any corner
                    if (activeHandle in 0..3) {
                        val ptNorm = displayedQuad.asList()[activeHandle]
                        val ptScreen = Offset(offsetX + ptNorm.x * drawW, offsetY + ptNorm.y * drawH)
                        val loupeRadius = 50.dp.toPx()
                        val loupeCenter = Offset(
                            x = ptScreen.x.coerceIn(loupeRadius + 8f, size.width - loupeRadius - 8f),
                            y = if (ptScreen.y > loupeRadius * 2.5f) {
                                ptScreen.y - loupeRadius * 1.9f
                            } else {
                                ptScreen.y + loupeRadius * 1.9f
                            },
                        )
                        val loupePath = Path().apply {
                            addOval(
                                Rect(
                                    loupeCenter.x - loupeRadius,
                                    loupeCenter.y - loupeRadius,
                                    loupeCenter.x + loupeRadius,
                                    loupeCenter.y + loupeRadius,
                                ),
                            )
                        }
                        val zoom = 2.6f
                        val dstW = drawW * zoom
                        val dstH = drawH * zoom
                        val dstLeft = loupeCenter.x - ptNorm.x * dstW
                        val dstTop = loupeCenter.y - ptNorm.y * dstH

                        drawCircle(Color.Black.copy(alpha = 0.55f), radius = loupeRadius + 4.dp.toPx(), center = loupeCenter)
                        clipPath(loupePath) {
                            drawImage(
                                image = imageBitmap,
                                dstOffset = IntOffset(dstLeft.roundToInt(), dstTop.roundToInt()),
                                dstSize = IntSize(dstW.roundToInt(), dstH.roundToInt()),
                            )
                            val cross = 14.dp.toPx()
                            drawLine(
                                OrangeVibrant,
                                Offset(loupeCenter.x - cross, loupeCenter.y),
                                Offset(loupeCenter.x + cross, loupeCenter.y),
                                strokeWidth = 2.2.dp.toPx(),
                            )
                            drawLine(
                                OrangeVibrant,
                                Offset(loupeCenter.x, loupeCenter.y - cross),
                                Offset(loupeCenter.x, loupeCenter.y + cross),
                                strokeWidth = 2.2.dp.toPx(),
                            )
                        }
                        drawCircle(
                            OrangeVibrant,
                            radius = loupeRadius,
                            center = loupeCenter,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Bottom Controls Bar
        Surface(
            color = Color(0xFF0D1E36),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CropToolButton(
                        icon = Icons.Rounded.AutoFixHigh,
                        label = "Otomatis",
                        onClick = onAutoDetect,
                        tag = "crop_auto_detect_button",
                    )
                    CropToolButton(
                        icon = Icons.Rounded.SelectAll,
                        label = "Penuh",
                        onClick = {
                            val full = DocumentQuad.fullFrame(inset = 0.015f)
                            workingQuad = full
                            onQuadChange(full)
                        },
                        tag = "crop_select_all_button",
                    )
                    CropToolButton(
                        icon = Icons.AutoMirrored.Rounded.RotateRight,
                        label = stringResource(R.string.action_rotate),
                        onClick = onRotate,
                        tag = "crop_rotate_button",
                    )
                    CropToolButton(
                        icon = Icons.Rounded.RestartAlt,
                        label = "Reset",
                        onClick = {
                            workingQuad = initialQuad
                            onQuadChange(initialQuad)
                        },
                        tag = "crop_reset_button",
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onQuadChange(workingQuad)
                        onApply()
                    },
                    enabled = !isBusy && page != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandOrangeAccent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("crop_apply_button"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Terapkan Crop Manual",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun CropToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

private fun mid(a: Offset, b: Offset): Offset = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)

private fun isManualQuadValid(q: DocumentQuad): Boolean {
    val area = q.area()
    if (area < 0.025f || area > 0.99f) return false
    val pts = q.asList()
    var sign = 0f
    for (i in pts.indices) {
        val p0 = pts[i]
        val p1 = pts[(i + 1) % 4]
        val p2 = pts[(i + 2) % 4]
        val cross = (p1.x - p0.x) * (p2.y - p1.y) - (p1.y - p0.y) * (p2.x - p1.x)
        if (abs(cross) > 1e-5f) {
            if (sign == 0f) sign = cross else if (sign * cross < 0f) return false
        }
    }
    return true
}

private fun rotatePointCW(p: NormPoint, degrees: Int): NormPoint = when (degrees) {
    90 -> NormPoint(1f - p.y, p.x)
    180 -> NormPoint(1f - p.x, 1f - p.y)
    270 -> NormPoint(p.y, 1f - p.x)
    else -> p
}

private fun rotatePointCCW(p: NormPoint, degrees: Int): NormPoint = when (degrees) {
    90 -> NormPoint(p.y, 1f - p.x)
    180 -> NormPoint(1f - p.x, 1f - p.y)
    270 -> NormPoint(1f - p.y, p.x)
    else -> p
}

private fun quadToDisplay(q: DocumentQuad, rotationDeg: Int): DocumentQuad = when (rotationDeg) {
    90 -> DocumentQuad(
        topLeft = rotatePointCW(q.bottomLeft, 90),
        topRight = rotatePointCW(q.topLeft, 90),
        bottomRight = rotatePointCW(q.topRight, 90),
        bottomLeft = rotatePointCW(q.bottomRight, 90),
        confidence = q.confidence,
    )
    180 -> DocumentQuad(
        topLeft = rotatePointCW(q.bottomRight, 180),
        topRight = rotatePointCW(q.bottomLeft, 180),
        bottomRight = rotatePointCW(q.topLeft, 180),
        bottomLeft = rotatePointCW(q.topRight, 180),
        confidence = q.confidence,
    )
    270 -> DocumentQuad(
        topLeft = rotatePointCW(q.topRight, 270),
        topRight = rotatePointCW(q.bottomRight, 270),
        bottomRight = rotatePointCW(q.bottomLeft, 270),
        bottomLeft = rotatePointCW(q.topLeft, 270),
        confidence = q.confidence,
    )
    else -> q
}

private fun quadFromDisplay(d: DocumentQuad, rotationDeg: Int): DocumentQuad = when (rotationDeg) {
    90 -> DocumentQuad(
        topLeft = rotatePointCCW(d.topRight, 90),
        topRight = rotatePointCCW(d.bottomRight, 90),
        bottomRight = rotatePointCCW(d.bottomLeft, 90),
        bottomLeft = rotatePointCCW(d.topLeft, 90),
        confidence = d.confidence,
    )
    180 -> DocumentQuad(
        topLeft = rotatePointCCW(d.bottomRight, 180),
        topRight = rotatePointCCW(d.bottomLeft, 180),
        bottomRight = rotatePointCCW(d.topLeft, 180),
        bottomLeft = rotatePointCCW(d.topRight, 180),
        confidence = d.confidence,
    )
    270 -> DocumentQuad(
        topLeft = rotatePointCCW(d.bottomLeft, 270),
        topRight = rotatePointCCW(d.topLeft, 270),
        bottomRight = rotatePointCCW(d.topRight, 270),
        bottomLeft = rotatePointCCW(d.bottomRight, 270),
        confidence = d.confidence,
    )
    else -> d
}
