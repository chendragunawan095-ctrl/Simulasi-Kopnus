package com.example.cam.ui

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.cam.ui.components.ActivityNoteSheet
import com.example.cam.ui.components.BeautyBottomSheet
import com.example.cam.ui.components.ExportReportSheet
import com.example.cam.ui.components.FakeGpsBlockedDialog
import com.example.cam.ui.components.SecurityInspectorSheet
import com.example.cam.ui.components.StampStyleBottomSheet
import com.example.cam.ui.components.VisitFormSheet
import com.example.cam.ui.components.WelcomeProfileDialog
import com.example.cam.ui.screens.CameraScreen
import com.example.cam.ui.screens.GalleryScreen
import com.example.cam.ui.screens.PhotoDetailScreen
import com.example.cam.ui.screens.ProfileScreen
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.DeepObsidian
import com.example.cam.ui.theme.GpsCoral
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PosOrangeContainer
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navDestinations = listOf(
    NavDestination(
        tab = AppTab.CAMERA,
        labelRes = R.string.nav_camera,
        selectedIcon = Icons.Rounded.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_tab_camera",
    ),
    NavDestination(
        tab = AppTab.GALLERY,
        labelRes = R.string.nav_gallery,
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_tab_gallery",
    ),
    NavDestination(
        tab = AppTab.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Badge,
        unselectedIcon = Icons.Outlined.Badge,
        testTag = "nav_tab_profile",
    ),
)

@Composable
fun KopnusposAppRoot(
    viewModel: MainViewModel,
    onExitCam: (() -> Unit)? = null,
    onProfileSaved: ((com.example.cam.data.model.EmployeeProfile) -> Unit)? = null,
    onOpenCentralSettings: (() -> Unit)? = null,
) {
    val activeDestinations = remember(onOpenCentralSettings) {
        if (onOpenCentralSettings != null) {
            navDestinations.filter { it.tab != AppTab.PROFILE }
        } else {
            navDestinations
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var captureFlashTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val caps = com.example.cam.engine.DeviceCameraQualityHelper.queryCapabilities(context)
        viewModel.setDeviceCameraCapabilities(caps)
    }

    // Automatically remove in-app records whenever a photo is deleted in the system Gallery
    DisposableEffect(lifecycleOwner, context) {
        val resolver = context.applicationContext.contentResolver
        val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                viewModel.scheduleGallerySync()
            }
        }
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver,
            )
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncDeletedGalleryPhotos(notifyIfRemoved = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching { resolver.unregisterContentObserver(mediaObserver) }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.CaptureFlash -> {
                    captureFlashTrigger++
                }
            }
        }
    }

    // Back returns directly to main menu when no photo detail is open
    if (uiState.selectedPhoto == null && onExitCam != null) {
        BackHandler {
            onExitCam()
        }
    } else if (uiState.selectedTab != AppTab.CAMERA && uiState.selectedPhoto == null) {
        BackHandler {
            viewModel.selectTab(AppTab.CAMERA)
        }
    }

    val detailPhoto = uiState.selectedPhoto
    if (detailPhoto != null) {
        PhotoDetailScreen(
            record = detailPhoto,
            onClose = viewModel::closePhotoDetail,
            onDelete = viewModel::deletePhoto,
            onNotify = { viewModel.notifyMessage(it) },
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepObsidian),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = DeepObsidian,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CorporateNavy,
                        contentColor = PureIvory,
                        actionColor = PosOrange,
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    val navAccentLine = PosOrange.copy(alpha = 0.55f)
                    NavigationBar(
                        containerColor = CorporateNavy,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.drawBehind {
                            drawLine(
                                color = navAccentLine,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 2.dp.toPx(),
                            )
                        },
                    ) {
                        activeDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureIvory,
                                    selectedTextColor = com.example.cam.ui.theme.PosOrangeBright,
                                    indicatorColor = PosOrange,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    val railAccentLine = PosOrange.copy(alpha = 0.55f)
                    NavigationRail(
                        containerColor = CorporateNavy,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .drawBehind {
                                drawLine(
                                    color = railAccentLine,
                                    start = Offset(size.width, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 2.dp.toPx(),
                                )
                            },
                    ) {
                        activeDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureIvory,
                                    selectedTextColor = com.example.cam.ui.theme.PosOrangeBright,
                                    indicatorColor = PosOrange,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = uiState.selectedTab,
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.CAMERA -> CameraScreen(
                                uiState = uiState,
                                captureFlashTrigger = captureFlashTrigger,
                                onStartLocation = viewModel::startLocationTracking,
                                onStopLocation = viewModel::stopLocationTracking,
                                onRefreshLocation = viewModel::refreshLocation,
                                onFlipCamera = viewModel::toggleCameraFacing,
                                onCycleFlash = viewModel::cycleFlashMode,
                                onCycleTimer = viewModel::cycleTimerOption,
                                onToggleGrid = viewModel::toggleGrid,
                                onOpenBeautySheet = { viewModel.setBeautySheetVisible(true) },
                                onOpenStampSheet = { viewModel.setStampSheetVisible(true) },
                                onSelectBeautyPreset = viewModel::selectBeautyPreset,
                                onSelectStampStyle = viewModel::updateStampStyle,
                                onOpenActivitySheet = { viewModel.setActivitySheetVisible(true) },
                                onOpenVisitSheet = { viewModel.setVisitSheetVisible(true) },
                                onOpenSecuritySheet = { viewModel.setSecuritySheetVisible(true) },
                                onSelectActivity = viewModel::selectActivityNote,
                                onOpenProfileTab = {
                                    if (onOpenCentralSettings != null) {
                                        onOpenCentralSettings()
                                    } else {
                                        viewModel.selectTab(AppTab.PROFILE)
                                    }
                                },
                                onOpenLatestPhoto = {
                                    val latest = uiState.latestPhoto
                                    if (latest != null) {
                                        viewModel.openPhotoDetail(latest)
                                    } else {
                                        viewModel.selectTab(AppTab.GALLERY)
                                    }
                                },
                                onPhotoCaptured = viewModel::processCapturedPhoto,
                                onCameraError = { msg -> viewModel.notifyMessage(msg, isError = true) },
                                onExitCam = onExitCam,
                            )
                            AppTab.GALLERY -> GalleryScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::updateGalleryQuery,
                                onFilterChange = viewModel::updateGalleryFilter,
                                onPhotoClick = viewModel::openPhotoDetail,
                                onOpenCamera = { viewModel.selectTab(AppTab.CAMERA) },
                                onOpenExportSheet = { viewModel.setExportSheetVisible(true) },
                                onSyncAddresses = viewModel::triggerPendingAddressSync,
                                onExitCam = onExitCam,
                            )
                            AppTab.PROFILE -> ProfileScreen(
                                uiState = uiState,
                                onSaveProfile = { profile ->
                                    viewModel.saveEmployeeProfile(profile, onSaved = onProfileSaved)
                                },
                                onSaveGeofence = viewModel::saveGeofenceConfig,
                                onUpdateStampPrefs = viewModel::updateStampPreferences,
                                onUpdatePhotoResolution = viewModel::updatePhotoResolution,
                                onUpdateJpegQuality = viewModel::updateJpegQuality,
                                onOpenBeautySheet = { viewModel.setBeautySheetVisible(true) },
                                onOpenStampSheet = { viewModel.setStampSheetVisible(true) },
                                onOpenSecuritySheet = { viewModel.setSecuritySheetVisible(true) },
                                onExitCam = onExitCam,
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showBeautySheet) {
        BeautyBottomSheet(
            beauty = uiState.beauty,
            onSelectPreset = viewModel::selectBeautyPreset,
            onResetPreset = viewModel::resetBeautyToPreset,
            onUpdateSliders = viewModel::updateBeautySliders,
            onDismiss = { viewModel.setBeautySheetVisible(false) },
        )
    }

    if (uiState.showStampSheet) {
        StampStyleBottomSheet(
            stamp = uiState.stamp,
            onSelectStyle = viewModel::updateStampStyle,
            onSelectPosition = viewModel::updateStampPosition,
            onUpdatePrefs = viewModel::updateStampPreferences,
            onDismiss = { viewModel.setStampSheetVisible(false) },
        )
    }

    if (uiState.showActivitySheet) {
        ActivityNoteSheet(
            currentNote = uiState.activeActivityNote,
            onSelectNote = viewModel::selectActivityNote,
            onDismiss = { viewModel.setActivitySheetVisible(false) },
        )
    }

    if (uiState.showWelcomeDialog) {
        WelcomeProfileDialog(
            initialProfile = uiState.profile,
            onSave = { profile ->
                viewModel.saveEmployeeProfile(profile, onSaved = onProfileSaved)
            },
            onSkip = viewModel::dismissWelcomeDialog,
        )
    }

    if (uiState.showFakeGpsDialog) {
        FakeGpsBlockedDialog(
            report = uiState.gps.security,
            onRefreshGps = viewModel::refreshLocation,
            onDismiss = { viewModel.setFakeGpsDialogVisible(false) },
        )
    }

    if (uiState.showSecuritySheet) {
        SecurityInspectorSheet(
            report = uiState.gps.security,
            onRefreshGps = viewModel::refreshLocation,
            onDismiss = { viewModel.setSecuritySheetVisible(false) },
        )
    }

    if (uiState.showVisitSheet) {
        VisitFormSheet(
            initial = uiState.visitInfo,
            onSave = viewModel::updateVisitInfo,
            onDismiss = { viewModel.setVisitSheetVisible(false) },
        )
    }

    if (uiState.showExportSheet) {
        ExportReportSheet(
            todayCount = uiState.todayPhotos.size,
            totalCount = uiState.photos.size,
            onExport = { todayOnly, asPdf ->
                viewModel.exportAndShareReport(context, todayOnly = todayOnly, asPdf = asPdf)
            },
            onDismiss = { viewModel.setExportSheetVisible(false) },
        )
    }
}
