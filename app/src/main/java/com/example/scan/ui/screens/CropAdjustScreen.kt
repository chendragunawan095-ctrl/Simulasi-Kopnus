package com.example.scan.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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

    val haptic = LocalHapticFeedback.current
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
    var grabOffset by remember { mutableStateOf(Offset.Zero) }

    val currentWorkingQuad by rememberUpdatedState(workingQuad)
    val currentRotationDeg by rememberUpdatedState(rotationDeg)
    val currentOnQuadChange by rememberUpdatedState(onQuadChange)

    LaunchedEffect(page?.originalPath) {
        val path = page?.originalPath ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            DocumentEnhancer.loadOrientedBitmap(File(path), maxLongEdge = 1600)
        }
        baseBitmap = loaded
    }

    DisposableEffect(Unit) {
        onDispose {
            // Release references without synchronous recycle() to avoid draw-frame crashes.
            baseBitmap = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandHeroTop),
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

        // Layered Interactive Crop Viewport:
        // 1) Static Photo Canvas (drawn once, never invalidated while dragging)
        // 2) Lightweight Overlay Canvas (handles, dim mask, grid - zero full-photo redraw)
        // 3) Hardware-clipped Sub-region Loupe (blits only tiny pixels around the corner)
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
                val cornerTouchRadius = with(density) { 54.dp.toPx() }
                val edgeTouchRadius = with(density) { 42.dp.toPx() }

                val displayedQuad = quadToDisplay(workingQuad, rotationDeg)

                // Reusable paths & path effect to avoid GC churn during 60fps+ dragging.
                val reusableQuadPath = remember { Path() }
                val reusableOutsidePath = remember { Path() }
                val gridDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) }
                val themeAccent = OrangeVibrant
                val themeHeroTop = BrandHeroTop

                Box(modifier = Modifier.fillMaxSize()) {
                    // Layer 1: Static document photo (not invalidated when handles move)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawImage(
                            image = imageBitmap,
                            dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                            dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                        )
                    }

                    // Layer 2: Interactive overlay + relative-offset drag gestures
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("crop_canvas")
                            .pointerInput(drawW, drawH, offsetX, offsetY) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val dq = quadToDisplay(currentWorkingQuad, currentRotationDeg)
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
                                        if (best in 0..3) {
                                            // Keep finger-to-handle delta so the dot never jumps on grab.
                                            grabOffset = corners[best] - start
                                        } else {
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
                                            grabOffset = Offset.Zero
                                        }
                                        activeHandle = best
                                        if (best >= 0) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDragEnd = {
                                        if (activeHandle >= 0) {
                                            currentOnQuadChange(currentWorkingQuad)
                                        }
                                        activeHandle = -1
                                        grabOffset = Offset.Zero
                                    },
                                    onDragCancel = {
                                        activeHandle = -1
                                        grabOffset = Offset.Zero
                                    },
                                    onDrag = { change, dragAmount ->
                                        val handle = activeHandle
                                        if (handle < 0) return@detectDragGestures
                                        change.consume()

                                        val rot = currentRotationDeg
                                        val dq = quadToDisplay(currentWorkingQuad, rot)

                                        val updatedDisplay: DocumentQuad = when (handle) {
                                            in 0..3 -> {
                                                val adjusted = change.position + grabOffset
                                                val nx = ((adjusted.x - offsetX) / drawW).coerceIn(0f, 1f)
                                                val ny = ((adjusted.y - offsetY) / drawH).coerceIn(0f, 1f)
                                                resolveSmoothCornerUpdate(dq, handle, NormPoint(nx, ny))
                                            }
                                            else -> {
                                                val dx = dragAmount.x / drawW
                                                val dy = dragAmount.y / drawH
                                                resolveSmoothEdgeShift(dq, handle - 4, dx, dy)
                                            }
                                        }

                                        workingQuad = quadFromDisplay(updatedDisplay, rot)
                                    },
                                )
                            },
                    ) {
                        val tl = Offset(offsetX + displayedQuad.topLeft.x * drawW, offsetY + displayedQuad.topLeft.y * drawH)
                        val tr = Offset(offsetX + displayedQuad.topRight.x * drawW, offsetY + displayedQuad.topRight.y * drawH)
                        val br = Offset(offsetX + displayedQuad.bottomRight.x * drawW, offsetY + displayedQuad.bottomRight.y * drawH)
                        val bl = Offset(offsetX + displayedQuad.bottomLeft.x * drawW, offsetY + displayedQuad.bottomLeft.y * drawH)

                        reusableQuadPath.reset()
                        reusableQuadPath.moveTo(tl.x, tl.y)
                        reusableQuadPath.lineTo(tr.x, tr.y)
                        reusableQuadPath.lineTo(br.x, br.y)
                        reusableQuadPath.lineTo(bl.x, bl.y)
                        reusableQuadPath.close()

                        // Dim outside region
                        reusableOutsidePath.reset()
                        reusableOutsidePath.addRect(Rect(offsetX, offsetY, offsetX + drawW, offsetY + drawH))
                        reusableOutsidePath.addPath(reusableQuadPath)
                        reusableOutsidePath.fillType = PathFillType.EvenOdd
                        drawPath(reusableOutsidePath, Color.Black.copy(alpha = 0.56f))

                        // Perspective rule-of-thirds guide grid
                        val gridColor = Color.White.copy(alpha = 0.28f)
                        val gridStroke = 1.dp.toPx()
                        for (frac in THIRD_FRACS) {
                            drawLine(
                                gridColor,
                                Offset(tl.x + (tr.x - tl.x) * frac, tl.y + (tr.y - tl.y) * frac),
                                Offset(bl.x + (br.x - bl.x) * frac, bl.y + (br.y - bl.y) * frac),
                                strokeWidth = gridStroke,
                                pathEffect = gridDashEffect,
                            )
                            drawLine(
                                gridColor,
                                Offset(tl.x + (bl.x - tl.x) * frac, tl.y + (bl.y - tl.y) * frac),
                                Offset(tr.x + (br.x - tr.x) * frac, tr.y + (br.y - tr.y) * frac),
                                strokeWidth = gridStroke,
                                pathEffect = gridDashEffect,
                            )
                        }

                        // Quad border
                        drawPath(
                            reusableQuadPath,
                            color = themeAccent,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )

                        // Edge midpoint pill handles
                        val mTop = mid(tl, tr)
                        val mRight = mid(tr, br)
                        val mBottom = mid(br, bl)
                        val mLeft = mid(bl, tl)
                        val pillCorner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        val pillStroke = Stroke(width = 1.5.dp.toPx())
                        val longSide = 26.dp.toPx()
                        val shortSide = 9.dp.toPx()

                        for (idx in 0 until 4) {
                            val mp = when (idx) {
                                0 -> mTop
                                1 -> mRight
                                2 -> mBottom
                                else -> mLeft
                            }
                            val isActive = activeHandle == (4 + idx)
                            val isHorizontal = idx == 0 || idx == 2
                            val pw = if (isHorizontal) longSide else shortSide
                            val ph = if (isHorizontal) shortSide else longSide
                            val pillTopLeft = Offset(mp.x - pw * 0.5f, mp.y - ph * 0.5f)
                            val pillSize = Size(pw, ph)
                            drawRoundRect(
                                color = if (isActive) themeAccent else Color.White,
                                topLeft = pillTopLeft,
                                size = pillSize,
                                cornerRadius = pillCorner,
                            )
                            drawRoundRect(
                                color = if (isActive) Color.White else themeHeroTop.copy(alpha = 0.7f),
                                topLeft = pillTopLeft,
                                size = pillSize,
                                cornerRadius = pillCorner,
                                style = pillStroke,
                            )
                        }

                        // 4 Corner handles
                        val handleR = 13.dp.toPx()
                        val shadowPad = 3.dp.toPx()
                        val shadowColor = Color.Black.copy(alpha = 0.42f)
                        for (idx in 0 until 4) {
                            val pt = when (idx) {
                                0 -> tl
                                1 -> tr
                                2 -> br
                                else -> bl
                            }
                            val isActive = idx == activeHandle
                            val r = if (isActive) handleR * 1.22f else handleR
                            drawCircle(shadowColor, radius = r + shadowPad, center = pt)
                            drawCircle(Color.White, radius = r, center = pt)
                            drawCircle(if (isActive) themeHeroTop else themeAccent, radius = r * 0.55f, center = pt)
                        }
                    }

                    // Layer 3: Ultra-light hardware-clipped Corner Loupe (docked opposite the dragged side)
                    if (activeHandle in 0..3) {
                        val pts = displayedQuad.asList()
                        val cornerIdx = activeHandle
                        val ptNorm = pts[cornerIdx]
                        val prevNorm = pts[(cornerIdx + 3) % 4]
                        val nextNorm = pts[(cornerIdx + 1) % 4]

                        val dockRight = ptNorm.x < 0.5f
                        val loupeSize = 104.dp
                        val loupeAlignment = if (dockRight) Alignment.TopEnd else Alignment.TopStart

                        Box(
                            modifier = Modifier
                                .align(loupeAlignment)
                                .padding(10.dp)
                                .size(loupeSize)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(themeHeroTop)
                                .border(2.5.dp, themeAccent, CircleShape),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val srcW = imageBitmap.width.toFloat()
                                val srcH = imageBitmap.height.toFloat()
                                val centerSrcX = ptNorm.x * srcW
                                val centerSrcY = ptNorm.y * srcH

                                // Sample only a small square region directly around the active corner.
                                val srcSpan = (min(srcW, srcH) * 0.19f).coerceIn(96f, 260f)
                                val halfSpan = srcSpan * 0.5f

                                val rawLeft = centerSrcX - halfSpan
                                val rawTop = centerSrcY - halfSpan
                                val rawRight = centerSrcX + halfSpan
                                val rawBottom = centerSrcY + halfSpan

                                val srcLeft = rawLeft.coerceIn(0f, srcW)
                                val srcTop = rawTop.coerceIn(0f, srcH)
                                val srcRight = rawRight.coerceIn(0f, srcW)
                                val srcBottom = rawBottom.coerceIn(0f, srcH)

                                val srcCropW = (srcRight - srcLeft).roundToInt()
                                val srcCropH = (srcBottom - srcTop).roundToInt()

                                if (srcCropW > 0 && srcCropH > 0) {
                                    val iSrcLeft = srcLeft.roundToInt().coerceIn(0, (imageBitmap.width - 1).coerceAtLeast(0))
                                    val iSrcTop = srcTop.roundToInt().coerceIn(0, (imageBitmap.height - 1).coerceAtLeast(0))
                                    val iSrcW = srcCropW.coerceIn(1, (imageBitmap.width - iSrcLeft).coerceAtLeast(1))
                                    val iSrcH = srcCropH.coerceIn(1, (imageBitmap.height - iSrcTop).coerceAtLeast(1))

                                    val pxPerSrc = size.width / srcSpan
                                    val dstLeft = (iSrcLeft - rawLeft) * pxPerSrc
                                    val dstTop = (iSrcTop - rawTop) * pxPerSrc
                                    val dstW = iSrcW * pxPerSrc
                                    val dstH = iSrcH * pxPerSrc

                                    drawImage(
                                        image = imageBitmap,
                                        srcOffset = IntOffset(iSrcLeft, iSrcTop),
                                        srcSize = IntSize(iSrcW, iSrcH),
                                        dstOffset = IntOffset(dstLeft.roundToInt(), dstTop.roundToInt()),
                                        dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
                                    )
                                }

                                // Draw exact scaled edge preview lines converging at the corner crosshair
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.5f
                                val edgeStroke = 2.dp.toPx()
                                val scaleToLoupe = size.width / srcSpan

                                val vPrev = Offset(
                                    (prevNorm.x - ptNorm.x) * srcW * scaleToLoupe,
                                    (prevNorm.y - ptNorm.y) * srcH * scaleToLoupe,
                                )
                                val vNext = Offset(
                                    (nextNorm.x - ptNorm.x) * srcW * scaleToLoupe,
                                    (nextNorm.y - ptNorm.y) * srcH * scaleToLoupe,
                                )
                                drawLine(
                                    color = themeAccent.copy(alpha = 0.85f),
                                    start = Offset(cx, cy),
                                    end = Offset(cx + vPrev.x, cy + vPrev.y),
                                    strokeWidth = edgeStroke,
                                )
                                drawLine(
                                    color = themeAccent.copy(alpha = 0.85f),
                                    start = Offset(cx, cy),
                                    end = Offset(cx + vNext.x, cy + vNext.y),
                                    strokeWidth = edgeStroke,
                                )

                                // Center precision crosshair
                                val arm = 13.dp.toPx()
                                val crossStroke = 2.dp.toPx()
                                drawLine(Color.Black.copy(alpha = 0.55f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = crossStroke + 2f)
                                drawLine(Color.Black.copy(alpha = 0.55f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = crossStroke + 2f)
                                drawLine(themeAccent, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = crossStroke)
                                drawLine(themeAccent, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = crossStroke)
                                drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls Bar
        Surface(
            color = BrandHeroBottom,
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

private val THIRD_FRACS = floatArrayOf(1f / 3f, 2f / 3f)

private fun mid(a: Offset, b: Offset): Offset = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)

private fun withCorner(dq: DocumentQuad, cornerIdx: Int, p: NormPoint): DocumentQuad = when (cornerIdx) {
    0 -> dq.copy(topLeft = p)
    1 -> dq.copy(topRight = p)
    2 -> dq.copy(bottomRight = p)
    else -> dq.copy(bottomLeft = p)
}

/**
 * Slides a corner smoothly without silently freezing when approaching a concave edge or minimum area:
 * 1) Try full (x, y) target.
 * 2) If invalid, try sliding independently along X or Y axis so motion hugs the legal boundary.
 * 3) If still invalid, binary-search along the segment from old corner to target to land cleanly at the boundary.
 */
private fun resolveSmoothCornerUpdate(
    dq: DocumentQuad,
    cornerIdx: Int,
    target: NormPoint,
): DocumentQuad {
    val full = withCorner(dq, cornerIdx, target)
    if (isManualQuadValid(full)) return full

    val old = dq.asList()[cornerIdx]
    val xOnly = withCorner(dq, cornerIdx, NormPoint(target.x, old.y))
    val yOnly = withCorner(dq, cornerIdx, NormPoint(old.x, target.y))
    val xOk = isManualQuadValid(xOnly)
    val yOk = isManualQuadValid(yOnly)
    if (xOk && yOk) {
        return if (abs(target.x - old.x) >= abs(target.y - old.y)) xOnly else yOnly
    }
    if (xOk) return xOnly
    if (yOk) return yOnly

    var low = 0f
    var high = 1f
    var best = dq
    repeat(6) {
        val midT = (low + high) * 0.5f
        val candidate = withCorner(
            dq,
            cornerIdx,
            NormPoint(
                old.x + (target.x - old.x) * midT,
                old.y + (target.y - old.y) * midT,
            ),
        )
        if (isManualQuadValid(candidate)) {
            best = candidate
            low = midT
        } else {
            high = midT
        }
    }
    return best
}

private fun resolveSmoothEdgeShift(
    dq: DocumentQuad,
    edgeIdx: Int,
    dx: Float,
    dy: Float,
): DocumentQuad {
    fun build(sx: Float, sy: Float): DocumentQuad {
        fun shift(p: NormPoint) = NormPoint((p.x + sx).coerceIn(0f, 1f), (p.y + sy).coerceIn(0f, 1f))
        return when (edgeIdx) {
            0 -> dq.copy(topLeft = shift(dq.topLeft), topRight = shift(dq.topRight))
            1 -> dq.copy(topRight = shift(dq.topRight), bottomRight = shift(dq.bottomRight))
            2 -> dq.copy(bottomRight = shift(dq.bottomRight), bottomLeft = shift(dq.bottomLeft))
            else -> dq.copy(bottomLeft = shift(dq.bottomLeft), topLeft = shift(dq.topLeft))
        }
    }

    val full = build(dx, dy)
    if (isManualQuadValid(full)) return full

    val xOnly = build(dx, 0f)
    if (isManualQuadValid(xOnly)) return xOnly

    val yOnly = build(0f, dy)
    if (isManualQuadValid(yOnly)) return yOnly

    var low = 0f
    var high = 1f
    var best = dq
    repeat(5) {
        val midT = (low + high) * 0.5f
        val candidate = build(dx * midT, dy * midT)
        if (isManualQuadValid(candidate)) {
            best = candidate
            low = midT
        } else {
            high = midT
        }
    }
    return best
}

private fun isManualQuadValid(q: DocumentQuad): Boolean {
    val area = q.area()
    if (area < 0.02f || area > 1.001f) return false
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
