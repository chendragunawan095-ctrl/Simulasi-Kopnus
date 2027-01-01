package com.example.cam.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Size
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Timer3
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.cam.data.model.ActivityPresets
import com.example.cam.data.model.BeautyPreset
import com.example.cam.data.model.GpsStatus
import com.example.cam.data.model.StampStyle
import com.example.cam.ui.FlashOption
import com.example.cam.ui.MainUiState
import com.example.cam.ui.components.BeautyCameraPreview
import com.example.cam.ui.components.GpsStatusChip
import com.example.cam.ui.components.KopnusposEmblemBadge
import com.example.cam.ui.components.LiveStampOverlay
import com.example.cam.ui.components.stampStyleSwatch
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.DeepObsidian
import com.example.cam.ui.theme.GlassBorder
import com.example.cam.ui.theme.GlassDark
import com.example.cam.ui.theme.GpsAmber
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PosOrangeSoft
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun CameraScreen(
    uiState: MainUiState,
    captureFlashTrigger: Int,
    onStartLocation: () -> Unit,
    onStopLocation: () -> Unit,
    onRefreshLocation: () -> Unit,
    onFlipCamera: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onToggleGrid: () -> Unit,
    onOpenBeautySheet: () -> Unit,
    onOpenStampSheet: () -> Unit,
    onSelectBeautyPreset: (BeautyPreset) -> Unit,
    onSelectStampStyle: (StampStyle) -> Unit,
    onOpenActivitySheet: () -> Unit,
    onOpenVisitSheet: () -> Unit,
    onOpenSecuritySheet: () -> Unit,
    onSelectActivity: (String) -> Unit,
    onOpenProfileTab: () -> Unit,
    onOpenLatestPhoto: () -> Unit,
    onPhotoCaptured: (jpegBytes: ByteArray, rotationDegrees: Int, mirrorHorizontally: Boolean) -> Unit,
    onCameraError: (String) -> Unit,
    onExitCam: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            onStartLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasLocationPermission) {
            val missing = buildList {
                if (!hasCameraPermission) add(Manifest.permission.CAMERA)
                if (!hasLocationPermission) {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            }
            permissionsLauncher.launch(missing.toTypedArray())
        } else {
            onStartLocation()
        }
    }

    DisposableEffect(lifecycleOwner, hasLocationPermission) {
        if (hasLocationPermission) onStartLocation()
        onDispose { onStopLocation() }
    }

    if (!hasCameraPermission) {
        CameraPermissionGate(
            onRequestPermissions = {
                permissionsLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            onOpenSettings = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ),
                )
            },
            modifier = modifier,
        )
        return
    }

    // Live camera state (real-time GPU shader via SurfaceProvider)
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var glSurfaceProvider by remember { mutableStateOf<Preview.SurfaceProvider?>(null) }
    var previewWidthPx by remember { mutableStateOf(1) }
    var previewHeightPx by remember { mutableStateOf(1) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var focusTapPoint by remember { mutableStateOf<Offset?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableStateOf(0) }
    var previewScaleMode by remember { mutableStateOf(StampPreviewScaleMode.MINI) }
    var quickDockMode by remember { mutableStateOf(QuickDockMode.BEAUTY) }
    var isShutterPending by remember { mutableStateOf(false) }
    val isCaptureBusy = isShutterPending || uiState.isCapturing
    val isDispatchingCapture = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val captureExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread {
                Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
                runnable.run()
            }.apply {
                name = "KopnusCamCapture"
                isDaemon = true
            }
        }
    }

    // Pre-warm bundled ML Kit face detector once in the background after preview opens
    // so the very first shutter tap never stalls loading native models, without competing
    // against initial CameraX bind and EGL shader compilation.
    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            delay(900L)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                com.example.cam.engine.FaceMaskEngine.warmUp()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            captureExecutor.shutdown()
        }
    }

    LaunchedEffect(captureFlashTrigger) {
        if (captureFlashTrigger > 0) {
            showShutterFlash = true
            delay(130L)
            showShutterFlash = false
        }
    }

    LaunchedEffect(focusTapPoint) {
        if (focusTapPoint != null) {
            delay(900L)
            focusTapPoint = null
        }
    }

    val performCapture: () -> Unit = {
        val cap = imageCapture
        if (cap != null && !isCaptureBusy && !cameraUnavailable && isDispatchingCapture.compareAndSet(false, true)) {
            isShutterPending = true
            if (uiState.stamp.shutterFeedback) {
                val hapticConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
                view.performHapticFeedback(hapticConst)
                vibrateShort(context)
            }
            cap.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val rotation = image.imageInfo.rotationDegrees
                        image.close()
                        isDispatchingCapture.set(false)
                        onPhotoCaptured(bytes, rotation, uiState.isFrontCamera)
                        mainExecutor.execute { isShutterPending = false }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isDispatchingCapture.set(false)
                        mainExecutor.execute { isShutterPending = false }
                        onCameraError(exception.localizedMessage ?: "Gagal mengambil foto")
                    }
                },
            )
        }
    }

    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            delay(1_000L)
            val next = countdownRemaining - 1
            countdownRemaining = next
            if (next == 0) {
                performCapture()
            } else if (uiState.stamp.shutterFeedback) {
                vibrateShort(context)
            }
        }
    }

    // Keep flash mode synced
    LaunchedEffect(uiState.flashMode, imageCapture) {
        imageCapture?.flashMode = when (uiState.flashMode) {
            FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }
    }

    // Bind / rebind CameraX when facing, resolution, or GPU SurfaceProvider changes
    LaunchedEffect(glSurfaceProvider, uiState.isFrontCamera, uiState.photoQuality.resolution) {
        val surfaceProvider = glSurfaceProvider ?: return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                try {
                    val provider = providerFuture.get()
                    val preferred = if (uiState.isFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val fallback = if (uiState.isFrontCamera) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    val selector = when {
                        provider.hasCamera(preferred) -> preferred
                        provider.hasCamera(fallback) -> fallback
                        else -> {
                            cameraUnavailable = true
                            return@addListener
                        }
                    }

                    val previewResolutionSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(960, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                            ),
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(previewResolutionSelector)
                        .build()
                        .also {
                            it.surfaceProvider = surfaceProvider
                        }

                    val captureStrategy = if (uiState.photoQuality.resolution == com.example.cam.data.model.PhotoResolutionOption.MAX_DEVICE) {
                        ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                    } else {
                        val edge = uiState.photoQuality.resolution.maxEdgePx
                        ResolutionStrategy(
                            Size(edge, edge),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                        )
                    }
                    val captureResolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(captureStrategy)
                        .build()

                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setResolutionSelector(captureResolutionSelector)
                        .setJpegQuality(uiState.photoQuality.safeJpegQuality)
                        .setFlashMode(
                            when (uiState.flashMode) {
                                FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
                                FlashOption.ON -> ImageCapture.FLASH_MODE_ON
                                FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
                            },
                        )
                        .build()

                    provider.unbindAll()
                    boundCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        capture,
                    )
                    imageCapture = capture
                    cameraUnavailable = false
                } catch (e: Exception) {
                    cameraUnavailable = true
                    onCameraError(e.localizedMessage ?: "Kamera tidak dapat dimulai")
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian),
    ) {
        if (onExitCam != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                Surface(
                    onClick = onExitCam,
                    shape = RoundedCornerShape(50),
                    color = PosOrange,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cam_exit_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Menu Utama",
                            tint = PureIvory,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Kembali ke Menu Utama",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureIvory,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        // Top HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (onExitCam == null) it.statusBarsPadding() else it }
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            if (uiState.gps.status == GpsStatus.LOCATION_DISABLED) {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            } else if (!hasLocationPermission) {
                                permissionsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            } else {
                                onOpenSecuritySheet()
                            }
                        }
                        .testTag("gps_status_pill"),
                ) {
                    GpsStatusChip(gps = uiState.gps)
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.gps_refresh_cd),
                        tint = PureIvory.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCycleTimer,
                    modifier = Modifier.testTag("timer_toggle_button"),
                ) {
                    val tIcon = when (uiState.timerOption) {
                        com.example.cam.data.model.TimerOption.OFF -> Icons.Rounded.TimerOff
                        com.example.cam.data.model.TimerOption.THREE -> Icons.Rounded.Timer3
                        com.example.cam.data.model.TimerOption.FIVE -> Icons.Rounded.Timer
                    }
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tIcon,
                            contentDescription = "Timer kamera",
                            tint = if (uiState.timerOption == com.example.cam.data.model.TimerOption.OFF) PureIvory else PosOrange,
                        )
                        if (uiState.timerOption == com.example.cam.data.model.TimerOption.FIVE) {
                            Text(
                                text = "5",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = PureIvory,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(PosOrange)
                                    .padding(horizontal = 3.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onCycleFlash,
                    modifier = Modifier.testTag("flash_toggle_button"),
                ) {
                    val icon = when (uiState.flashMode) {
                        FlashOption.OFF -> Icons.Rounded.FlashOff
                        FlashOption.ON -> Icons.Rounded.FlashOn
                        FlashOption.AUTO -> Icons.Rounded.FlashAuto
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.action_flash),
                        tint = if (uiState.flashMode == FlashOption.OFF) PureIvory else PosOrange,
                    )
                }
                IconButton(
                    onClick = onToggleGrid,
                    modifier = Modifier.testTag("grid_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.stamp.showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        contentDescription = stringResource(R.string.action_grid),
                        tint = if (uiState.stamp.showGrid) PosOrange else PureIvory,
                    )
                }
                IconButton(
                    onClick = onOpenStampSheet,
                    modifier = Modifier.testTag("stamp_style_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = stringResource(R.string.action_stamp_style),
                        tint = PureIvory,
                    )
                }
            }
        }

        // Camera Viewfinder frame (maximized width & height for unobstructed framing)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CorporateNavy)
                .border(1.5.dp, PosOrange.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
                .pointerInput(boundCamera, previewWidthPx, previewHeightPx) {
                    detectTapGestures { offset ->
                        val cam = boundCamera ?: return@detectTapGestures
                        focusTapPoint = offset
                        val factory = SurfaceOrientedMeteringPointFactory(
                            previewWidthPx.toFloat().coerceAtLeast(1f),
                            previewHeightPx.toFloat().coerceAtLeast(1f),
                        )
                        val point = factory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point).build()
                        cam.cameraControl.startFocusAndMetering(action)
                    }
                },
        ) {
            if (cameraUnavailable) {
                CameraUnavailableCard(
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                BeautyCameraPreview(
                    beauty = uiState.beauty,
                    isComparingOriginal = isComparingOriginal,
                    onSurfaceProviderReady = { provider -> glSurfaceProvider = provider },
                    onFrameGeometryChanged = { w, h ->
                        previewWidthPx = w
                        previewHeightPx = h
                    },
                    isPaused = isCaptureBusy,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Optional 3x3 Rule-of-thirds grid
            if (uiState.stamp.showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeColor = Color.White.copy(alpha = 0.28f)
                    val w = size.width
                    val h = size.height
                    drawLine(strokeColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
                    drawLine(strokeColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.dp.toPx())
                    drawLine(strokeColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
                    drawLine(strokeColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.dp.toPx())
                }
            }

            // Tap focus indicator ring
            focusTapPoint?.let { pt ->
                val focusRingColor = PosOrange
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = focusRingColor,
                        radius = 30.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            val stampHasOwnBrand = uiState.stamp.style in setOf(
                com.example.cam.data.model.StampStyle.FROST_STAMP,
                com.example.cam.data.model.StampStyle.SLIM_RIBBON,
                com.example.cam.data.model.StampStyle.TACTICAL_HUD,
                com.example.cam.data.model.StampStyle.CORP_FRAME,
                com.example.cam.data.model.StampStyle.MAP_MODERN,
                com.example.cam.data.model.StampStyle.POS_OFFICIAL,
                com.example.cam.data.model.StampStyle.POLAROID,
                com.example.cam.data.model.StampStyle.BADGE_SEAL,
            )
            // Official Kopnuspos top-left corner badge when not overlapping stamp
            if (uiState.stamp.showLogo && uiState.stamp.position != com.example.cam.data.model.StampPosition.TOP_LEFT && !stampHasOwnBrand) {
                com.example.cam.ui.components.KopnusposWordmark(
                    height = 13.dp,
                    onDarkBackground = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                )
            }

            // Top-right compact camera overlay controls: Stamp Preview toggle + Hold-to-Compare
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (previewScaleMode == StampPreviewScaleMode.HIDDEN) PosOrange.copy(alpha = 0.85f) else GlassDark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, GlassBorder, CircleShape)
                        .clip(CircleShape)
                        .clickable {
                            previewScaleMode = when (previewScaleMode) {
                                StampPreviewScaleMode.MINI -> StampPreviewScaleMode.HIDDEN
                                StampPreviewScaleMode.HIDDEN -> StampPreviewScaleMode.FULL
                                StampPreviewScaleMode.FULL -> StampPreviewScaleMode.MINI
                            }
                        }
                        .testTag("stamp_preview_size_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (previewScaleMode == StampPreviewScaleMode.HIDDEN) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = "Ukuran pratinjau watermark",
                            tint = PureIvory,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = previewScaleMode.label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PureIvory,
                        )
                    }
                }

                if (uiState.beauty.isEnabled) {
                    Surface(
                        shape = CircleShape,
                        color = if (isComparingOriginal) PosOrange else GlassDark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, GlassBorder, CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isComparingOriginal = true
                                        tryAwaitRelease()
                                        isComparingOriginal = false
                                    },
                                )
                            }
                            .testTag("beauty_compare_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = stringResource(R.string.action_hold_compare),
                                tint = PureIvory,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (isComparingOriginal) "Asli" else "Tahan: Asli",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PureIvory,
                            )
                        }
                    }
                }
            }

            // Live Kopnuspos Timestamp + GPS + Employee Stamp Overlay
            // Defaults to compact MINI scale (66%) anchored at the edge so full face stays visible.
            // Saved JPEG photos always receive the crisp full-resolution stamp.
            if (previewScaleMode != StampPreviewScaleMode.HIDDEN) {
                val previewScale = if (previewScaleMode == StampPreviewScaleMode.MINI) 0.66f else 1f
                val origin = when (uiState.stamp.position) {
                    com.example.cam.data.model.StampPosition.TOP_LEFT -> TransformOrigin(0.5f, 0f)
                    com.example.cam.data.model.StampPosition.BOTTOM_LEFT -> TransformOrigin(0f, 1f)
                    com.example.cam.data.model.StampPosition.BOTTOM_RIGHT -> TransformOrigin(1f, 1f)
                    com.example.cam.data.model.StampPosition.BOTTOM_FULL -> TransformOrigin(0.5f, 1f)
                }
                LiveStampOverlay(
                    timestampMillis = uiState.currentTimeMillis,
                    gps = uiState.gps,
                    profile = uiState.profile,
                    activityNote = uiState.activeActivityNote,
                    visitInfo = uiState.visitInfo,
                    geofence = uiState.geofenceEvaluation,
                    preferences = uiState.stamp,
                    onEditProfileClick = onOpenProfileTab,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = previewScale
                            scaleY = previewScale
                            transformOrigin = origin
                        },
                )
            }

            // Animated countdown overlay when timer active
            if (countdownRemaining > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepObsidian.copy(alpha = 0.45f))
                        .clickable { countdownRemaining = 0 }
                        .testTag("timer_countdown_overlay"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$countdownRemaining",
                            fontSize = 86.sp,
                            fontWeight = FontWeight.Bold,
                            color = PosOrange,
                        )
                        Text(
                            text = "Ketuk untuk batal",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureIvory,
                        )
                    }
                }
            }

            // Capture flash overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showShutterFlash,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.78f)),
                )
            }

            // Processing overlay shown immediately on shutter tap until save completes
            if (isCaptureBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepObsidian.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CorporateNavy,
                        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = PosOrange,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (uiState.isCapturing) {
                                    stringResource(R.string.processing_photo)
                                } else {
                                    "Mengambil foto…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureIvory,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls Dock — quick on-screen pickers right next to the viewfinder
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Compact Mode Tabs right below the live viewfinder: Efek Wajah | Watermark | Kegiatan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickDockModeTab(
                    label = if (uiState.beauty.isEnabled) "Wajah • ${uiState.beauty.preset.label}" else "Wajah • Asli",
                    icon = Icons.Rounded.AutoAwesome,
                    selected = quickDockMode == QuickDockMode.BEAUTY,
                    onClick = { quickDockMode = QuickDockMode.BEAUTY },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_tab_beauty"),
                )
                QuickDockModeTab(
                    label = "Stamp • ${uiState.stamp.style.label}",
                    icon = Icons.Rounded.Layers,
                    selected = quickDockMode == QuickDockMode.STAMP,
                    onClick = { quickDockMode = QuickDockMode.STAMP },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_tab_stamp"),
                )
                QuickDockModeTab(
                    label = "Kegiatan",
                    icon = Icons.Rounded.Edit,
                    selected = quickDockMode == QuickDockMode.ACTIVITY,
                    onClick = { quickDockMode = QuickDockMode.ACTIVITY },
                    modifier = Modifier.testTag("quick_tab_activity"),
                )
            }

            // One-tap inline carousel matching the active quick mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (quickDockMode) {
                    QuickDockMode.BEAUTY -> {
                        Surface(
                            shape = CircleShape,
                            color = CorporateNavy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .border(1.dp, PosOrange.copy(alpha = 0.7f), CircleShape)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenBeautySheet)
                                .testTag("open_beauty_sheet_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Atur detail wajah", tint = PosOrange, modifier = Modifier.size(14.dp))
                                Text("Atur", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PosOrangeSoft)
                            }
                        }
                        BeautyPreset.entries.forEach { preset ->
                            val active = uiState.beauty.preset == preset
                            Surface(
                                shape = CircleShape,
                                color = if (active) PosOrange else CorporateNavy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .border(1.dp, if (active) PosOrange else GlassBorder, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { onSelectBeautyPreset(preset) }
                                    .testTag("quick_beauty_${preset.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = PureIvory,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    QuickDockMode.STAMP -> {
                        Surface(
                            shape = CircleShape,
                            color = CorporateNavy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .border(1.dp, PosOrange.copy(alpha = 0.7f), CircleShape)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenStampSheet)
                                .testTag("open_stamp_sheet_quick_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Atur posisi watermark", tint = PosOrange, modifier = Modifier.size(14.dp))
                                Text("Atur", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PosOrangeSoft)
                            }
                        }
                        StampStyle.entries.forEach { style ->
                            val active = uiState.stamp.style == style
                            val (swatchA, swatchB) = stampStyleSwatch(style)
                            Surface(
                                shape = CircleShape,
                                color = if (active) PosOrange else CorporateNavy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .border(1.dp, if (active) PosOrange else GlassBorder, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { onSelectStampStyle(style) }
                                    .testTag("quick_stamp_${style.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(swatchB)
                                            .border(2.dp, if (active) PureIvory else swatchA, CircleShape),
                                    )
                                    Text(
                                        text = style.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = PureIvory,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    QuickDockMode.ACTIVITY -> {
                        ActivityPresets.items.forEach { preset ->
                            val active = uiState.activeActivityNote == preset
                            Surface(
                                shape = CircleShape,
                                color = if (active) PosOrange else CorporateNavy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .border(1.dp, if (active) PosOrange else GlassBorder, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { onSelectActivity(preset) },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = preset,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = PureIvory,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = CorporateNavy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .border(1.dp, GlassBorder, CircleShape)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenActivitySheet)
                                .testTag("custom_activity_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Catatan khusus",
                                    tint = PosOrangeSoft,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Lainnya",
                                    fontSize = 11.5.sp,
                                    color = PureIvory,
                                )
                            }
                        }
                    }
                }
            }

            // Compact Visit + Employee Quick Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.visitInfo.hasContent) PosOrange.copy(alpha = 0.22f) else CorporateNavy,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .minimumInteractiveComponentSize()
                        .border(
                            1.dp,
                            if (uiState.visitInfo.hasContent) PosOrange else GlassBorder,
                            RoundedCornerShape(12.dp),
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenVisitSheet)
                        .testTag("open_visit_sheet_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assignment,
                            contentDescription = "Form Kunjungan",
                            tint = if (uiState.visitInfo.hasContent) PosOrange else SlateMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.visitInfo.customerName.isNotBlank()) {
                                uiState.visitInfo.customerName
                            } else if (uiState.visitInfo.hasContent) {
                                uiState.visitInfo.status.label
                            } else {
                                "Kunjungan"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PureIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.profile.hasValidName) CorporateNavy else GpsAmber.copy(alpha = 0.18f),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .minimumInteractiveComponentSize()
                        .border(
                            1.dp,
                            if (uiState.profile.hasValidName) GlassBorder else GpsAmber,
                            RoundedCornerShape(12.dp),
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfileTab)
                        .testTag("quick_profile_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (uiState.profile.hasValidName) {
                                uiState.profile.name
                            } else {
                                "Atur Nama"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (uiState.profile.hasValidName) PureIvory else GpsAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Shutter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Latest captured thumbnail
                val latest = uiState.latestPhoto
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CorporateNavy)
                        .border(1.5.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenLatestPhoto)
                        .testTag("latest_photo_thumbnail"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (latest != null) {
                        AsyncImage(
                            model = Uri.parse(latest.mediaUri),
                            contentDescription = "Foto terakhir",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = stringResource(R.string.nav_gallery),
                            tint = SlateMuted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Primary Shutter Button
                val shutterScale by animateFloatAsState(
                    targetValue = if (isCaptureBusy) 0.9f else 1f,
                    animationSpec = spring(dampingRatio = 0.6f),
                    label = "shutter_scale",
                )
                val isFakeBlocked = uiState.stamp.strictAntiFakeGps && uiState.gps.security.isBlocked
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .scale(shutterScale)
                        .clip(CircleShape)
                        .border(3.5.dp, if (isFakeBlocked) Color(0xFFEF4444) else PosOrange, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(if (isFakeBlocked) Color(0xFFEF4444).copy(alpha = 0.25f) else PureIvory)
                        .clickable(enabled = !isCaptureBusy && !cameraUnavailable) {
                            if (countdownRemaining > 0) {
                                countdownRemaining = 0
                            } else if (uiState.timerOption.seconds > 0) {
                                countdownRemaining = uiState.timerOption.seconds
                            } else {
                                performCapture()
                            }
                        }
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCaptureBusy) {
                        CircularProgressIndicator(
                            color = PosOrange,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                // Switch Camera button
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(CorporateNavy)
                        .border(1.5.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onFlipCamera)
                        .testTag("switch_camera_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.action_switch_camera),
                        tint = PureIvory,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionGate(
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_camera_permission_1798538806765)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_camera_permission_1798538806765,
            contentDescription = "Ilustrasi izin kamera dan GPS",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 220.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.perm_camera_title),
            style = MaterialTheme.typography.headlineSmall,
            color = PureIvory,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.perm_camera_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onRequestPermissions,
            colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .height(52.dp)
                .testTag("grant_permissions_button"),
        ) {
            Text(stringResource(R.string.perm_grant_button), fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .height(48.dp)
                .testTag("open_app_settings_button"),
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = PureIvory, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.perm_open_settings), color = PureIvory)
        }
    }
}

@Composable
private fun CameraUnavailableCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Cameraswitch,
            contentDescription = null,
            tint = SlateMuted,
            modifier = Modifier.size(44.dp),
        )
        Text(
            text = stringResource(R.string.camera_init_failed),
            style = MaterialTheme.typography.titleMedium,
            color = PureIvory,
            textAlign = TextAlign.Center,
        )
    }
}

private fun vibrateShort(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(35L)
            }
        }
    }
}

@Composable
private fun QuickDockModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PosOrange.copy(alpha = 0.24f) else CorporateNavy.copy(alpha = 0.85f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .border(
                width = 1.dp,
                color = if (selected) PosOrange else GlassBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PosOrange else SlateMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PureIvory else SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class QuickDockMode {
    BEAUTY,
    STAMP,
    ACTIVITY,
}

private enum class StampPreviewScaleMode(val label: String) {
    MINI("Mini"),
    HIDDEN("Sembunyi"),
    FULL("Penuh"),
}
