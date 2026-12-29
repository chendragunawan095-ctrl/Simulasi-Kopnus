package com.example.scan.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import java.util.concurrent.TimeUnit
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.scan.scanner.DocumentEdgeDetector
import com.example.scan.scanner.DocumentQuad
import com.example.scan.scanner.DraftPage
import com.example.scan.scanner.NormPoint
import com.example.scan.ui.theme.OrangeVibrant
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors

private enum class CapturePhase {
    SEARCHING,
    STABILIZING,
    WAITING_PAPER_CHANGE,
}

private val TARGET_PAGE_OPTIONS = listOf(0, 5, 7, 10, 15)

@Composable
fun CameraScanScreen(
    draftPages: List<DraftPage>,
    activeFolderName: String,
    defaultAutoCapture: Boolean,
    isProcessing: Boolean,
    createCaptureFile: () -> File,
    onCaptured: (File, DocumentQuad?) -> Unit,
    onImportGallery: () -> Unit,
    onOpenReview: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060A08)),
    ) {
        if (!hasCameraPermission) {
            CameraPermissionFallback(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onImportGallery = onImportGallery,
                onBack = onBack,
            )
        } else {
            LiveDocumentCameraContent(
                draftPages = draftPages,
                activeFolderName = activeFolderName,
                defaultAutoCapture = defaultAutoCapture,
                isProcessing = isProcessing,
                createCaptureFile = createCaptureFile,
                onCaptured = onCaptured,
                onImportGallery = onImportGallery,
                onOpenReview = onOpenReview,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun LiveDocumentCameraContent(
    draftPages: List<DraftPage>,
    activeFolderName: String,
    defaultAutoCapture: Boolean,
    isProcessing: Boolean,
    createCaptureFile: () -> File,
    onCaptured: (File, DocumentQuad?) -> Unit,
    onImportGallery: () -> Unit,
    onOpenReview: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showGrid by remember { mutableStateOf(false) }
    var autoCapture by remember(defaultAutoCapture) { mutableStateOf(defaultAutoCapture) }
    var targetPages by remember { mutableIntStateOf(0) } // 0 = Bebas
    var isTakingPhoto by remember { mutableStateOf(false) }
    var flashFeedback by remember { mutableStateOf(false) }

    var detectedQuad by remember { mutableStateOf<DocumentQuad?>(null) }
    var capturePhase by remember { mutableStateOf(CapturePhase.SEARCHING) }
    var latestFrameHash by remember { mutableLongStateOf(0L) }
    var lastCapturedHash by remember { mutableStateOf<Long?>(null) }
    var paperRemovedSinceMs by remember { mutableLongStateOf(0L) }
    var stableSinceMs by remember { mutableLongStateOf(0L) }
    var stableProgress by remember { mutableStateOf(0f) }
    var lastFrameTime by remember { mutableLongStateOf(0L) }

    // Track idle time after at least 1 page captured for gentle auto-stop countdown
    var lastActivityMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var idleCountdownSec by remember { mutableStateOf<Int?>(null) }

    var captureResolutionLabel by remember { mutableStateOf<String?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var focusRingPoint by remember { mutableStateOf<Offset?>(null) }

    val highResCaptureSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
            .build()
    }

    val imageCapture = remember(highResCaptureSelector) {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setJpegQuality(98)
            .setResolutionSelector(highResCaptureSelector)
            .build()
    }

    LaunchedEffect(focusRingPoint) {
        if (focusRingPoint != null) {
            delay(850)
            focusRingPoint = null
        }
    }

    LaunchedEffect(flashMode) {
        imageCapture.flashMode = flashMode
    }

    LaunchedEffect(flashFeedback) {
        if (flashFeedback) {
            delay(140)
            flashFeedback = false
        }
    }

    // Idle auto-stop countdown (only when Auto mode ON, >= 1 page captured, target is Bebas, and no paper locked)
    LaunchedEffect(autoCapture, draftPages.size, targetPages, isTakingPhoto, isProcessing) {
        if (!autoCapture || draftPages.isEmpty() || targetPages > 0) {
            idleCountdownSec = null
            return@LaunchedEffect
        }
        while (true) {
            delay(500)
            if (isTakingPhoto || isProcessing || capturePhase == CapturePhase.STABILIZING) {
                lastActivityMs = System.currentTimeMillis()
                idleCountdownSec = null
                continue
            }
            val idleMs = System.currentTimeMillis() - lastActivityMs
            when {
                idleMs >= 13_000L -> {
                    idleCountdownSec = null
                    onOpenReview()
                    break
                }
                idleMs >= 8_000L -> {
                    idleCountdownSec = ((13_000L - idleMs) / 1000L).toInt().coerceIn(1, 5)
                }
                else -> {
                    idleCountdownSec = null
                }
            }
        }
    }

    // Auto-stop immediately when target page count is reached
    LaunchedEffect(draftPages.size, targetPages) {
        if (targetPages > 0 && draftPages.size >= targetPages && !isTakingPhoto && !isProcessing) {
            delay(280)
            onOpenReview()
        }
    }

    fun triggerCapture() {
        if (isTakingPhoto || isProcessing) return
        isTakingPhoto = true
        flashFeedback = true
        idleCountdownSec = null
        lastActivityMs = System.currentTimeMillis()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        val outFile = createCaptureFile()
        val quadSnapshot = detectedQuad?.takeIf { it.confidence >= 0.42f && it.isReasonable() }
        val hashSnapshot = latestFrameHash
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    isTakingPhoto = false
                    lastCapturedHash = hashSnapshot
                    capturePhase = CapturePhase.WAITING_PAPER_CHANGE
                    paperRemovedSinceMs = 0L
                    stableSinceMs = 0L
                    stableProgress = 0f
                    lastActivityMs = System.currentTimeMillis()
                    onCaptured(outFile, quadSnapshot)
                }

                override fun onError(exception: ImageCaptureException) {
                    isTakingPhoto = false
                }
            },
        )
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            val cameraProvider = runCatching { providerFuture.get() }.getOrNull() ?: return@Runnable
            val previewSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                .build()
            val preview = Preview.Builder()
                .setResolutionSelector(previewSelector)
                .build()
                .also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
            val analysisSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1280, 960),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                    ),
                )
                .build()
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(analysisSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analyzer ->
                    analyzer.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val now = System.currentTimeMillis()
                            if (now - lastFrameTime >= 115L) {
                                lastFrameTime = now
                                val yPlane = imageProxy.planes[0]
                                val rawQuad = DocumentEdgeDetector.detectFromYPlane(
                                    yBuffer = yPlane.buffer,
                                    rowStride = yPlane.rowStride,
                                    pixelStride = yPlane.pixelStride,
                                    imageWidth = imageProxy.width,
                                    imageHeight = imageProxy.height,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                )
                                val frameHash = DocumentEdgeDetector.computeDHashFromYPlane(
                                    yBuffer = yPlane.buffer,
                                    rowStride = yPlane.rowStride,
                                    pixelStride = yPlane.pixelStride,
                                    imageWidth = imageProxy.width,
                                    imageHeight = imageProxy.height,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                )
                                val hasPaper = rawQuad.confidence >= 0.42f && rawQuad.isReasonable()

                                ContextCompat.getMainExecutor(context).execute {
                                    latestFrameHash = frameHash

                                    if (!hasPaper) {
                                        detectedQuad = null
                                        stableSinceMs = 0L
                                        stableProgress = 0f
                                        if (capturePhase == CapturePhase.WAITING_PAPER_CHANGE) {
                                            if (paperRemovedSinceMs == 0L) paperRemovedSinceMs = now
                                            if (now - paperRemovedSinceMs >= 420L) {
                                                // Paper lifted -> ready for next sheet!
                                                lastCapturedHash = null
                                                capturePhase = CapturePhase.SEARCHING
                                                paperRemovedSinceMs = 0L
                                            }
                                        } else {
                                            capturePhase = CapturePhase.SEARCHING
                                        }
                                        return@execute
                                    }

                                    // Paper IS visible in frame
                                    paperRemovedSinceMs = 0L
                                    val prev = detectedQuad
                                    val smoothed = if (prev != null && prev.confidence >= 0.42f) {
                                        smoothQuad(prev, rawQuad, alpha = 0.35f)
                                    } else {
                                        rawQuad
                                    }
                                    detectedQuad = smoothed

                                    // Check anti-duplicate fingerprint lock
                                    val capturedHash = lastCapturedHash
                                    if (capturePhase == CapturePhase.WAITING_PAPER_CHANGE && capturedHash != null) {
                                        val diff = DocumentEdgeDetector.hammingDistance(capturedHash, frameHash)
                                        if (diff < 12) {
                                            // Still the same sheet! Keep waiting so it won't double-scan.
                                            stableSinceMs = 0L
                                            stableProgress = 0f
                                            return@execute
                                        } else {
                                            // Brand-new sheet detected!
                                            lastCapturedHash = null
                                            capturePhase = CapturePhase.STABILIZING
                                            lastActivityMs = now
                                        }
                                    }

                                    lastActivityMs = now
                                    val isSteady = prev != null && prev.averageCornerDelta(rawQuad) < 0.036f
                                    if (isSteady && autoCapture && !isTakingPhoto && !isProcessing) {
                                        capturePhase = CapturePhase.STABILIZING
                                        if (stableSinceMs == 0L) stableSinceMs = now
                                        val elapsed = now - stableSinceMs
                                        val prog = (elapsed / 1150f).coerceIn(0f, 1f)
                                        stableProgress = prog
                                        if (prog >= 1f) {
                                            stableSinceMs = 0L
                                            stableProgress = 0f
                                            triggerCapture()
                                        }
                                    } else {
                                        if (capturePhase != CapturePhase.WAITING_PAPER_CHANGE) {
                                            capturePhase = CapturePhase.SEARCHING
                                        }
                                        stableSinceMs = 0L
                                        stableProgress = 0f
                                    }
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

            runCatching {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                    analysis,
                )
                activeCamera = camera
                val resInfo = imageCapture.resolutionInfo
                if (resInfo != null) {
                    val rw = resInfo.resolution.width
                    val rh = resInfo.resolution.height
                    val mp = ((rw.toLong() * rh.toLong()) / 100_000L) / 10.0
                    captureResolutionLabel = if (mp >= 1.0) {
                        "${rw}×${rh} • ${String.format(java.util.Locale.US, "%.1f", mp).replace('.', ',')} MP"
                    } else {
                        "${rw}×${rh}"
                    }
                }
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            activeCamera = null
            runCatching { providerFuture.get().unbindAll() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060E1A))
            .pointerInput(activeCamera) {
                detectTapGestures { offset ->
                    val cam = activeCamera ?: return@detectTapGestures
                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                    val action = FocusMeteringAction.Builder(
                        point,
                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                    )
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    runCatching { cam.cameraControl.startFocusAndMetering(action) }
                    focusRingPoint = offset
                }
            },
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        LiveEdgeOverlay(
            quad = detectedQuad,
            isWaitingChange = capturePhase == CapturePhase.WAITING_PAPER_CHANGE,
            showGrid = showGrid,
            stableProgress = stableProgress,
            modifier = Modifier.fillMaxSize(),
        )

        focusRingPoint?.let { pt ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = OrangeVibrant,
                    radius = 28.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        if (flashFeedback) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.65f)),
            )
        }

        // Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.46f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("camera_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White,
                        )
                    }
                }

                // Auto/Manual toggle
                Surface(
                    onClick = {
                        autoCapture = !autoCapture
                        lastActivityMs = System.currentTimeMillis()
                        idleCountdownSec = null
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = if (autoCapture) OrangeVibrant.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (autoCapture) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.testTag("camera_auto_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (autoCapture) Color(0xFF2B1000) else Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(
                                if (autoCapture) R.string.camera_auto_mode else R.string.camera_manual_mode,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (autoCapture) Color(0xFF2B1000) else Color.White,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (showGrid) OrangeVibrant.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.46f),
                    ) {
                        IconButton(
                            onClick = { showGrid = !showGrid },
                            modifier = Modifier.testTag("camera_grid_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridOn,
                                contentDescription = "Tampilkan garis bantu",
                                tint = if (showGrid) Color(0xFF2B1000) else Color.White,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.46f),
                    ) {
                        IconButton(
                            onClick = {
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            },
                            modifier = Modifier.testTag("camera_flash_button"),
                        ) {
                            Icon(
                                imageVector = when (flashMode) {
                                    ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                                    ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                                    else -> Icons.Rounded.FlashAuto
                                },
                                contentDescription = "Mode lampu kilat",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Active folder badge + Max resolution badge + Target page pills
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeFolderName.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, OrangeVibrant.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = OrangeVibrant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = activeFolderName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
                captureResolutionLabel?.let { resLabel ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF081E3E).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.testTag("camera_resolution_badge"),
                        ) {
                            Text(
                                text = "MAX • $resLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (targetPages > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0B1F3A).copy(alpha = 0.9f),
                        ) {
                            Text(
                                text = "Target: ${draftPages.size}/$targetPages hal",
                                style = MaterialTheme.typography.labelMedium,
                                color = OrangeVibrant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Smart Edge & Anti-Duplicate Status Pill
            val statusText = when {
                capturePhase == CapturePhase.WAITING_PAPER_CHANGE ->
                    "Halaman ${draftPages.size} tersimpan — ganti kertas"
                stableProgress > 0.15f ->
                    stringResource(R.string.camera_status_auto_capturing)
                detectedQuad != null ->
                    stringResource(R.string.camera_status_detected)
                else ->
                    stringResource(R.string.camera_status_searching)
            }
            AnimatedContent(targetState = statusText, label = "scan_status") { label ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = when {
                        capturePhase == CapturePhase.WAITING_PAPER_CHANGE -> Color(0xFFD97706).copy(alpha = 0.92f)
                        detectedQuad != null -> Color(0xFF0B1F3A).copy(alpha = 0.88f)
                        else -> Color.Black.copy(alpha = 0.56f)
                    },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            capturePhase == CapturePhase.WAITING_PAPER_CHANGE -> Color.White
                            detectedQuad != null -> OrangeVibrant
                            else -> Color.White
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Bottom Area: Idle auto-stop banner + Target selector + Shutter Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            AnimatedVisibility(visible = idleCountdownSec != null) {
                Surface(
                    color = Color(0xFF0B1F3A).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, OrangeVibrant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tidak ada kertas baru — selesai dalam ${idleCountdownSec ?: 0}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                lastActivityMs = System.currentTimeMillis()
                                idleCountdownSec = null
                            },
                        ) {
                            Text("Tetap Lanjut", color = OrangeVibrant)
                        }
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.66f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(top = 10.dp, bottom = 14.dp),
                ) {
                    // Quick Target Page Selector (Bebas / 5 / 7 / 10 / 15 hal)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            Text(
                                text = "Batas:",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        }
                        items(TARGET_PAGE_OPTIONS) { count ->
                            val selected = targetPages == count
                            Surface(
                                onClick = {
                                    targetPages = count
                                    lastActivityMs = System.currentTimeMillis()
                                    idleCountdownSec = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) OrangeVibrant else Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("camera_target_$count"),
                            ) {
                                Text(
                                    text = if (count == 0) "Bebas" else "$count hal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFF2B1000) else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Gallery Import
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onImportGallery)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("camera_gallery_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.action_import_gallery),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.action_import_gallery),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }

                        // Shutter Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(82.dp)
                                .testTag("camera_shutter_button"),
                        ) {
                            if (stableProgress > 0f) {
                                CircularProgressIndicator(
                                    progress = { stableProgress },
                                    strokeWidth = 4.dp,
                                    color = OrangeVibrant,
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(80.dp),
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, Color.White, CircleShape)
                                    .clickable(enabled = !isTakingPhoto && !isProcessing) { triggerCapture() }
                                    .padding(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                capturePhase == CapturePhase.WAITING_PAPER_CHANGE -> Color(0xFFFBBF24)
                                                detectedQuad != null -> OrangeVibrant
                                                else -> Color.White
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isTakingPhoto || isProcessing) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.5.dp,
                                            color = Color(0xFF2B1000),
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Multi-page preview / Done button
                        if (draftPages.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(OrangeVibrant)
                                    .clickable(onClick = onOpenReview)
                                    .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("camera_done_button"),
                            ) {
                                Box {
                                    AsyncImage(
                                        model = File(draftPages.last().originalPath),
                                        contentDescription = "Pratinjau halaman",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF2B1000),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${draftPages.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.action_done),
                                    tint = Color(0xFF2B1000),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveEdgeOverlay(
    quad: DocumentQuad?,
    isWaitingChange: Boolean,
    showGrid: Boolean,
    stableProgress: Float,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isWaitingChange) Color(0xFFFBBF24) else OrangeVibrant
    val glowAlpha by animateFloatAsState(
        targetValue = if (quad != null) 0.20f + stableProgress * 0.16f else 0f,
        animationSpec = spring(),
        label = "quad_glow",
    )

    Canvas(modifier = modifier) {
        val cw = size.width
        val ch = size.height
        val targetAspect = if (ch >= cw) 3f / 4f else 4f / 3f
        val vpW: Float
        val vpH: Float
        val left: Float
        val top: Float
        if (cw / ch > targetAspect) {
            vpH = ch
            vpW = ch * targetAspect
            left = (cw - vpW) * 0.5f
            top = 0f
        } else {
            vpW = cw
            vpH = cw / targetAspect
            left = 0f
            top = (ch - vpH) * 0.5f
        }

        if (showGrid) {
            val gridColor = Color.White.copy(alpha = 0.25f)
            drawLine(gridColor, Offset(left + vpW / 3f, top), Offset(left + vpW / 3f, top + vpH), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(left + 2f * vpW / 3f, top), Offset(left + 2f * vpW / 3f, top + vpH), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(left, top + vpH / 3f), Offset(left + vpW, top + vpH / 3f), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(left, top + 2f * vpH / 3f), Offset(left + vpW, top + 2f * vpH / 3f), strokeWidth = 1.dp.toPx())
        }

        if (quad != null) {
            val tl = Offset(left + quad.topLeft.x * vpW, top + quad.topLeft.y * vpH)
            val tr = Offset(left + quad.topRight.x * vpW, top + quad.topRight.y * vpH)
            val br = Offset(left + quad.bottomRight.x * vpW, top + quad.bottomRight.y * vpH)
            val bl = Offset(left + quad.bottomLeft.x * vpW, top + quad.bottomLeft.y * vpH)

            val path = Path().apply {
                moveTo(tl.x, tl.y)
                lineTo(tr.x, tr.y)
                lineTo(br.x, br.y)
                lineTo(bl.x, bl.y)
                close()
            }
            drawPath(path, color = lineColor.copy(alpha = glowAlpha))
            drawPath(
                path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val dotRadius = 7.dp.toPx()
            listOf(tl, tr, br, bl).forEach { pt ->
                drawCircle(Color.White, radius = dotRadius, center = pt)
                drawCircle(lineColor, radius = dotRadius * 0.55f, center = pt)
            }
        } else {
            val padX = vpW * 0.08f
            val padY = vpH * 0.10f
            val arm = 28.dp.toPx()
            val guideColor = Color.White.copy(alpha = 0.55f)
            val stroke = 3.dp.toPx()
            val gx0 = left + padX
            val gy0 = top + padY
            val gx1 = left + vpW - padX
            val gy1 = top + vpH - padY
            drawLine(guideColor, Offset(gx0, gy0), Offset(gx0 + arm, gy0), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx0, gy0), Offset(gx0, gy0 + arm), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx1, gy0), Offset(gx1 - arm, gy0), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx1, gy0), Offset(gx1, gy0 + arm), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx0, gy1), Offset(gx0 + arm, gy1), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx0, gy1), Offset(gx0, gy1 - arm), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx1, gy1), Offset(gx1 - arm, gy1), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(guideColor, Offset(gx1, gy1), Offset(gx1, gy1 - arm), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    onImportGallery: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = Color.White,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Surface(
            shape = CircleShape,
            color = OrangeVibrant.copy(alpha = 0.16f),
            modifier = Modifier.size(84.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = OrangeVibrant,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.camera_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.camera_permission_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(
                containerColor = OrangeVibrant,
                contentColor = Color(0xFF2B1000),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera_grant_permission_button"),
        ) {
            Text(stringResource(R.string.camera_grant_permission))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onImportGallery,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera_fallback_gallery_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Pilih Foto dari Galeri")
        }
        Spacer(Modifier.weight(1f))
    }
}

private fun smoothQuad(prev: DocumentQuad, next: DocumentQuad, alpha: Float): DocumentQuad {
    fun lerp(a: Float, b: Float) = a + (b - a) * alpha
    return DocumentQuad(
        topLeft = NormPoint(lerp(prev.topLeft.x, next.topLeft.x), lerp(prev.topLeft.y, next.topLeft.y)),
        topRight = NormPoint(lerp(prev.topRight.x, next.topRight.x), lerp(prev.topRight.y, next.topRight.y)),
        bottomRight = NormPoint(lerp(prev.bottomRight.x, next.bottomRight.x), lerp(prev.bottomRight.y, next.bottomRight.y)),
        bottomLeft = NormPoint(lerp(prev.bottomLeft.x, next.bottomLeft.x), lerp(prev.bottomLeft.y, next.bottomLeft.y)),
        confidence = next.confidence,
    )
}
