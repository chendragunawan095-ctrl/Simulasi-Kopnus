package com.example.ui.components

import android.net.Uri
import android.view.MotionEvent
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.VideocamOff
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.KtpCropSpec
import com.example.data.KtpOcrScanner
import com.example.ui.theme.KopOrange
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val KTP_ASPECT_RATIO = 1.586f // ISO/IEC 7810 ID-1 (85.6mm x 53.98mm)

@Composable
fun KtpCameraScreen(
    onCaptured: (uri: Uri, tempFile: File, cropSpec: KtpCropSpec) -> Unit,
    onGallerySelected: (uri: Uri) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var hasFlash by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var focusIndicatorPos by remember { mutableStateOf<Offset?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onGallerySelected(uri)
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Auto-hide tap-to-focus ring after 900ms
    LaunchedEffect(focusIndicatorPos) {
        if (focusIndicatorPos != null) {
            delay(900)
            focusIndicatorPos = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = providerFuture.get()
                val rotation = view.display?.rotation ?: Surface.ROTATION_0
                val preview = Preview.Builder()
                    .setTargetRotation(rotation)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setTargetRotation(rotation)
                    .build()

                val selector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                boundCamera = camera
                hasFlash = camera.cameraInfo.hasFlashUnit()
                cameraError = null
            }.onFailure { err ->
                cameraError = err.message ?: "Kamera tidak dapat diakses di perangkat ini."
            }
        }
        providerFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching {
                val provider = providerFuture.get()
                provider.unbindAll()
            }
            cameraExecutor.shutdown()
        }
    }

    // Enable tap-to-focus on the PreviewView
    LaunchedEffect(previewView, boundCamera) {
        previewView.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val camera = boundCamera ?: return@setOnTouchListener false
                val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build()
                camera.cameraControl.startFocusAndMetering(action)
                focusIndicatorPos = Offset(event.x, event.y)
                true
            } else {
                event.action == MotionEvent.ACTION_DOWN
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val totalHeightPx = with(density) { maxHeight.toPx() }

        // Compute ideal centered e-KTP frame (ID-1: 1.586:1) leaving clear space for top & bottom bars
        val sideMarginPx = with(density) { 24.dp.toPx() }
        val maxFrameWidth = (totalWidthPx - sideMarginPx * 2f).coerceAtLeast(100f)
        val maxFrameHeight = (totalHeightPx * 0.44f).coerceAtLeast(100f)

        val frameWidthPx: Float
        val frameHeightPx: Float
        if (maxFrameWidth / maxFrameHeight > KTP_ASPECT_RATIO) {
            frameHeightPx = maxFrameHeight
            frameWidthPx = frameHeightPx * KTP_ASPECT_RATIO
        } else {
            frameWidthPx = maxFrameWidth
            frameHeightPx = frameWidthPx / KTP_ASPECT_RATIO
        }

        val frameLeftPx = (totalWidthPx - frameWidthPx) / 2f
        val frameTopPx = (totalHeightPx - frameHeightPx) / 2f - with(density) { 18.dp.toPx() }
        val frameRect = Rect(
            left = frameLeftPx,
            top = frameTopPx,
            right = frameLeftPx + frameWidthPx,
            bottom = frameTopPx + frameHeightPx
        )

        val frameWidthDp = with(density) { frameWidthPx.toDp() }
        val frameHeightDp = with(density) { frameHeightPx.toDp() }
        val frameTopDp = with(density) { frameTopPx.toDp() }

        // Layer 1: Live Camera Preview
        if (cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CameraUnavailableFallback(
                message = cameraError.orEmpty(),
                onPickGallery = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClose = onClose
            )
            return@BoxWithConstraints
        }

        // Layer 2: Translucent Scrim with Cutout + KTP Alignment Guide & Corner Brackets
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            val cornerRadiusPx = 16.dp.toPx()
            val cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)

            // Dim outside area
            drawRect(color = Color.Black.copy(alpha = 0.62f))

            // Punch transparent KTP cutout window
            drawRoundRect(
                color = Color.Transparent,
                topLeft = frameRect.topLeft,
                size = Size(frameRect.width, frameRect.height),
                cornerRadius = cornerRadius,
                blendMode = BlendMode.Clear
            )

            // Subtle white outline around the whole KTP rectangle
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = frameRect.topLeft,
                size = Size(frameRect.width, frameRect.height),
                cornerRadius = cornerRadius,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Internal pattern guide: dashed line separating header (Provinsi/NIK) and text/photo area
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            val headerBottomY = frameRect.top + frameRect.height * 0.25f
            val inset = frameRect.width * 0.045f
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(frameRect.left + inset, headerBottomY),
                end = Offset(frameRect.right - inset, headerBottomY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )

            // Internal pattern guide: right-side photo box (shows exact card orientation!)
            val photoLeft = frameRect.left + frameRect.width * 0.72f
            val photoTop = frameRect.top + frameRect.height * 0.29f
            val photoWidth = frameRect.width * 0.22f
            val photoHeight = frameRect.height * 0.52f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(photoLeft, photoTop),
                size = Size(photoWidth, photoHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = dashEffect)
            )

            // Midpoint leveling ticks on top, bottom, left, right edges
            val tickLen = 8.dp.toPx()
            val midX = frameRect.center.x
            val midY = frameRect.center.y
            drawLine(Color.White.copy(alpha = 0.65f), Offset(midX, frameRect.top - tickLen / 2f), Offset(midX, frameRect.top + tickLen), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.65f), Offset(midX, frameRect.bottom - tickLen), Offset(midX, frameRect.bottom + tickLen / 2f), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.65f), Offset(frameRect.left - tickLen / 2f, midY), Offset(frameRect.left + tickLen, midY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.65f), Offset(frameRect.right - tickLen, midY), Offset(frameRect.right + tickLen / 2f, midY), 2.dp.toPx())

            // Bold Kopnuspos Orange corner brackets framing the card
            val bracketLen = 30.dp.toPx()
            val strokeWidth = 4.dp.toPx()
            val l = frameRect.left
            val t = frameRect.top
            val r = frameRect.right
            val b = frameRect.bottom

            // Top-Left
            drawLine(KopOrange, Offset(l, t + cornerRadiusPx), Offset(l, t + bracketLen), strokeWidth, StrokeCap.Round)
            drawLine(KopOrange, Offset(l + cornerRadiusPx, t), Offset(l + bracketLen, t), strokeWidth, StrokeCap.Round)
            // Top-Right
            drawLine(KopOrange, Offset(r, t + cornerRadiusPx), Offset(r, t + bracketLen), strokeWidth, StrokeCap.Round)
            drawLine(KopOrange, Offset(r - cornerRadiusPx, t), Offset(r - bracketLen, t), strokeWidth, StrokeCap.Round)
            // Bottom-Left
            drawLine(KopOrange, Offset(l, b - cornerRadiusPx), Offset(l, b - bracketLen), strokeWidth, StrokeCap.Round)
            drawLine(KopOrange, Offset(l + cornerRadiusPx, b), Offset(l + bracketLen, b), strokeWidth, StrokeCap.Round)
            // Bottom-Right
            drawLine(KopOrange, Offset(r, b - cornerRadiusPx), Offset(r, b - bracketLen), strokeWidth, StrokeCap.Round)
            drawLine(KopOrange, Offset(r - cornerRadiusPx, b), Offset(r - bracketLen, b), strokeWidth, StrokeCap.Round)
        }

        // Layer 3: Subtle Guide Labels inside the KTP Cutout (helps orientation & distance)
        Box(
            modifier = Modifier
                .padding(top = frameTopDp)
                .align(Alignment.TopCenter)
                .width(frameWidthDp)
                .height(frameHeightDp)
        ) {
            Text(
                text = "NIK • Nama • Tempat/Tgl Lahir",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = 8.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = frameWidthDp * 0.085f, top = frameHeightDp * 0.07f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "FOTO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        // Layer 4: Tap-to-focus animated ring
        AnimatedVisibility(
            visible = focusIndicatorPos != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            focusIndicatorPos?.let { pos ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = KopOrange,
                        radius = 28.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Layer 5: Top Bar (Close, Title, Torch toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .testTag("ktp_camera_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup kamera",
                    tint = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Scan e-KTP",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Mode Offline • Akurat & Cepat",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            if (hasFlash) {
                IconButton(
                    onClick = {
                        val next = !torchEnabled
                        boundCamera?.cameraControl?.enableTorch(next)
                        torchEnabled = next
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (torchEnabled) KopOrange else Color.Black.copy(alpha = 0.45f))
                        .testTag("ktp_camera_flash_button")
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = if (torchEnabled) "Matikan lampu flash" else "Nyalakan lampu flash",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        // Distance guidance pill directly above the frame
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, KopOrange.copy(alpha = 0.65f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (frameTopDp - 48.dp).coerceAtLeast(80.dp))
        ) {
            Text(
                text = "Sejajarkan e-KTP memenuhi bingkai (±15–20 cm)",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        // Checklist tips directly below the frame
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = frameTopDp + frameHeightDp + 16.dp, start = 24.dp, end = 24.dp)
        ) {
            Text(
                text = "Ketuk layar untuk fokus • Hindari pantulan cahaya",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Pastikan posisi pas foto ada di kotak kanan",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }

        // Layer 6: Bottom Controls (Gallery, Shutter, Spacer/Status)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 22.dp)
                .align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isCapturing) {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("ktp_camera_gallery_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Pilih foto dari galeri",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Galeri",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            // Large Circular Shutter Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(if (isCapturing) KopOrange.copy(alpha = 0.6f) else KopOrange)
                    .clickable(enabled = !isCapturing && imageCapture != null) {
                        val capture = imageCapture ?: return@clickable
                        isCapturing = true
                        val (file, uri) = KtpOcrScanner.createTempCaptureFile(context)
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                        val cropSpec = KtpCropSpec(
                            leftFraction = (frameRect.left / totalWidthPx).coerceIn(0f, 1f),
                            topFraction = (frameRect.top / totalHeightPx).coerceIn(0f, 1f),
                            widthFraction = (frameRect.width / totalWidthPx).coerceIn(0.1f, 1f),
                            heightFraction = (frameRect.height / totalHeightPx).coerceIn(0.1f, 1f),
                            viewWidth = previewView.width.takeIf { it > 0 } ?: totalWidthPx.toInt(),
                            viewHeight = previewView.height.takeIf { it > 0 } ?: totalHeightPx.toInt()
                        )
                        capture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    isCapturing = false
                                    onCaptured(uri, file, cropSpec)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    isCapturing = false
                                    runCatching { file.delete() }
                                    cameraError = "Gagal mengambil foto: ${exception.message ?: "coba lagi"}"
                                }
                            }
                        )
                    }
                    .testTag("ktp_shutter_button")
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }
            }

            // Symmetric right slot balancing shutter button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(68.dp)
            ) {
                Text(
                    text = "ID-1",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KopOrange
                )
                Text(
                    text = "Rasio KTP",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun CameraUnavailableFallback(
    message: String,
    onPickGallery: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1624))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VideocamOff,
                contentDescription = null,
                tint = KopOrange,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Kamera Tidak Tersedia",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message.ifBlank { "Perangkat tidak dapat membuka kamera saat ini. Anda tetap bisa memilih foto e-KTP dari galeri." },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPickGallery,
                colors = ButtonDefaults.buttonColors(containerColor = KopOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ktp_fallback_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pilih Foto dari Galeri")
            }
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ktp_fallback_close_button")
            ) {
                Text("Kembali", color = Color.White)
            }
        }
    }
}
