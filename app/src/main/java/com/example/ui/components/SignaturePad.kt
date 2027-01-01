package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File

private data class StrokeLine(val points: List<Offset>)

@Composable
fun SignaturePadCard(
    signaturePath: String,
    isLocked: Boolean,
    onSaveSignature: (Bitmap) -> Unit,
    onUnlock: () -> Unit,
    onClearSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
        var showDisabled by remember { mutableStateOf(false) }
        Surface(
            onClick = { showDisabled = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp)
                .testTag("signature_canvas_disabled")
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = com.example.form.util.SignatureFeaturePolicy.DISABLED_SHORT_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (showDisabled) {
            com.example.form.util.SignatureFeatureDisabledDialog(
                featureName = "Tanda Tangan AO",
                onDismiss = { showDisabled = false }
            )
        }
        return
    }

    val savedBitmap = remember(signaturePath, isLocked) {
        if (signaturePath.isNotBlank() && File(signaturePath).exists()) {
            BitmapFactory.decodeFile(signaturePath)
        } else null
    }

    val strokes = remember { mutableStateListOf<StrokeLine>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(600, 180)) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isLocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isLocked && savedBitmap != null) {
                    Image(
                        bitmap = savedBitmap.asImageBitmap(),
                        contentDescription = "Tanda tangan AO tersimpan",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Terkunci",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(isLocked) {
                                if (isLocked) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activePoints = listOf(offset)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activePoints = activePoints + change.position
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            strokes.add(StrokeLine(activePoints))
                                            activePoints = emptyList()
                                        }
                                    },
                                    onDragCancel = {
                                        activePoints = emptyList()
                                    }
                                )
                            }
                            .testTag("signature_canvas")
                    ) {
                        val inkColor = Color(0xFF102B58)
                        val strokeStyle = Stroke(
                            width = 6f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        (strokes + StrokeLine(activePoints)).forEach { line ->
                            if (line.points.size > 1) {
                                val path = Path().apply {
                                    moveTo(line.points.first().x, line.points.first().y)
                                    line.points.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path = path, color = inkColor, style = strokeStyle)
                            } else if (line.points.size == 1) {
                                drawCircle(color = inkColor, radius = 3f, center = line.points.first())
                            }
                        }
                    }
                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(
                            text = "Gambar tanda tangan AO di area ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF8A95A6),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }

        if (isLocked && savedBitmap != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        onUnlock()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signature_unlock_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Ubah", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        onClearSaved()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signature_delete_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(" Hapus", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        activePoints = emptyList()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signature_clear_button")
                ) {
                    Text("Hapus")
                }
                Button(
                    onClick = {
                        if (strokes.isNotEmpty() && canvasSize.width > 0 && canvasSize.height > 0) {
                            val bmp = renderStrokesToBitmap(strokes.toList(), canvasSize)
                            onSaveSignature(bmp)
                        }
                    },
                    enabled = strokes.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("signature_save_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Simpan & Kunci")
                }
            }
        }
    }
}

private fun renderStrokesToBitmap(strokes: List<StrokeLine>, size: IntSize): Bitmap {
    val targetW = 600
    val targetH = 180
    val scaleX = targetW.toFloat() / size.width.toFloat()
    val scaleY = targetH.toFloat() / size.height.toFloat()

    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(16, 43, 88)
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    strokes.forEach { line ->
        if (line.points.size > 1) {
            val path = AndroidPath().apply {
                moveTo(line.points.first().x * scaleX, line.points.first().y * scaleY)
                line.points.drop(1).forEach { lineTo(it.x * scaleX, it.y * scaleY) }
            }
            canvas.drawPath(path, paint)
        } else if (line.points.size == 1) {
            canvas.drawCircle(
                line.points.first().x * scaleX,
                line.points.first().y * scaleY,
                3f,
                paint
            )
        }
    }
    return bmp
}
