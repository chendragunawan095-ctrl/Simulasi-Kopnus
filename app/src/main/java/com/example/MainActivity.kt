package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.LoanRepository
import com.example.data.PreferencesRepository
import com.example.form.ui.FormHostScreen
import com.example.form.ui.FormSubScreen
import com.example.form.ui.rememberKopnusFormViewModel
import com.example.ui.AppTab
import com.example.ui.AppViewModel
import com.example.ui.components.AuthGateScreen
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InsuranceMasterDialog
import com.example.ui.components.KtpCameraScreen
import com.example.ui.components.KtpReviewDialog
import com.example.ui.components.SimulationAlertDialog
import com.example.ui.components.TenorComparisonDialog
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.example.domain.ApkDownloadState
import com.example.domain.AppUpdateCheckState
import com.example.domain.AppUpdateChecker
import com.example.domain.AppUpdateInstaller
import com.example.domain.InstallProgressEvent
import com.example.domain.RemoteAppVersion
import com.example.ui.components.UpdateCompletedDialog
import com.example.ui.components.UpdateProcessModalOverlay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.KopnusposTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immediately purge any completed or stale temporary APKs in private cache.
        AppUpdateInstaller.cleanupCompletedOrStaleApks(applicationContext)

        val db = AppDatabase.getInstance(applicationContext)
        val loanRepo = LoanRepository(db.simulationDao(), db.insuranceRateDao())
        val prefsRepo = PreferencesRepository(applicationContext)
        val factory = AppViewModel.Factory(applicationContext, loanRepo, prefsRepo)

        setContent {
            val viewModel: AppViewModel = viewModel(factory = factory)
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()

            KopnusposTheme(darkTheme = darkMode) {
                KopnusposApp(
                    viewModel = viewModel,
                    darkMode = darkMode,
                    onFinishApp = { finish() }
                )
            }
        }
    }
}

@Composable
private fun KopnusposApp(
    viewModel: AppViewModel,
    darkMode: Boolean,
    onFinishApp: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aoProfile by viewModel.aoProfile.collectAsStateWithLifecycle()
    val accountInfo by viewModel.accountInfo.collectAsStateWithLifecycle()
    val insuranceTables by viewModel.insuranceTables.collectAsStateWithLifecycle()
    val currentRule by viewModel.currentRule.collectAsStateWithLifecycle()
    val livePreview by viewModel.livePreview.collectAsStateWithLifecycle()
    val adminRatePercent by viewModel.adminRatePercent.collectAsStateWithLifecycle()
    val savedSimulations by viewModel.savedSimulations.collectAsStateWithLifecycle()
    val filteredHistory by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val formVm = rememberKopnusFormViewModel()
    val formAppsState by formVm.appsState.collectAsStateWithLifecycle()
    val formBranchDefaults by formVm.branchDefaults.collectAsStateWithLifecycle()
    val savedFormCount = (formAppsState as? com.example.form.ui.AppsUiState.Success)?.items?.size ?: 0
    var formSubScreen by remember { mutableStateOf(FormSubScreen.HOME) }
    val appIdentity = remember(context) { AppUpdateChecker.getInstalledIdentity(context) }
    var updateState by remember { mutableStateOf<AppUpdateCheckState>(AppUpdateCheckState.Idle) }
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    val installEvent by AppUpdateInstaller.installEvents.collectAsStateWithLifecycle()
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var hasAutoCheckedUpdate by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showUpdateCompletedDialog by remember { mutableStateOf(false) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val ready = downloadState as? ApkDownloadState.ReadyToInstall
        if (ready != null && AppUpdateInstaller.canRequestPackageInstalls(context)) {
            coroutineScope.launch {
                AppUpdateInstaller.launchSessionInstaller(context, ready.apkFile)
            }
        }
    }

    fun startInAppDownload(remote: RemoteAppVersion) {
        if (downloadState is ApkDownloadState.Downloading) return
        AppUpdateInstaller.resetInstallEvent()
        showUpdateDialog = false
        downloadJob?.cancel()
        downloadState = ApkDownloadState.Downloading(progress = 0f, downloadedBytes = 0L, totalBytes = -1L)
        downloadJob = coroutineScope.launch {
            try {
                val result = AppUpdateInstaller.downloadApkInApp(context, remote) { progress ->
                    downloadState = progress
                }
                result.onSuccess { apkFile ->
                    downloadState = ApkDownloadState.ReadyToInstall(
                        remote = remote,
                        apkFile = apkFile,
                        sizeBytes = apkFile.length()
                    )
                    if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
                        AppUpdateInstaller.launchSessionInstaller(context, apkFile)
                    } else {
                        showUpdateDialog = true
                    }
                }.onFailure { err ->
                    downloadState = ApkDownloadState.Failed(
                        err.localizedMessage ?: "Gagal mengunduh pembaruan."
                    )
                    showUpdateDialog = true
                }
            } catch (_: CancellationException) {
                downloadState = ApkDownloadState.Idle
            } finally {
                downloadJob = null
            }
        }
    }

    fun cancelInAppDownload() {
        downloadJob?.cancel()
        downloadJob = null
        AppUpdateInstaller.resetInstallEvent()
        AppUpdateInstaller.cleanupDownloadedApks(context)
        downloadState = ApkDownloadState.Idle
    }

    fun installReadyApk(ready: ApkDownloadState.ReadyToInstall) {
        if (!ready.apkFile.exists()) {
            startInAppDownload(ready.remote)
            return
        }
        showUpdateDialog = false
        if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
            coroutineScope.launch {
                AppUpdateInstaller.launchSessionInstaller(context, ready.apkFile)
            }
        } else {
            unknownSourcesLauncher.launch(AppUpdateInstaller.createUnknownSourcesIntent(context))
        }
    }

    fun cleanupTempApk() {
        AppUpdateInstaller.resetInstallEvent()
        AppUpdateInstaller.cleanupDownloadedApks(context)
        downloadState = ApkDownloadState.Idle
        coroutineScope.launch {
            snackbarHostState.showSnackbar("File pembaruan sementara telah dihapus.")
        }
    }

    LaunchedEffect(Unit) {
        if (AppUpdateInstaller.consumeCleanedNotice(context)) {
            showUpdateCompletedDialog = true
        }
    }

    LaunchedEffect(installEvent) {
        if (installEvent is InstallProgressEvent.Success) {
            AppUpdateInstaller.resetInstallEvent()
            downloadState = ApkDownloadState.Idle
            showUpdateDialog = false
            showUpdateCompletedDialog = true
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        val currentMainAo = viewModel.getAoProfileOnce()
        formVm.syncInitialAoIfEmpty(
            aoName = currentMainAo.name,
            signaturePath = currentMainAo.signaturePath
        ) { fillName, fillSig ->
            viewModel.syncAoFromForm(
                name = fillName,
                encodedSignature = fillSig,
                previousFormSignature = ""
            )
        }
    }

    LaunchedEffect(uiState.isUnlocked) {
        if (uiState.isUnlocked && !hasAutoCheckedUpdate) {
            hasAutoCheckedUpdate = true
            val result = AppUpdateChecker.checkForUpdate(appIdentity.signingSha256)
            if (result !is AppUpdateCheckState.Error) {
                updateState = result
                AppUpdateChecker.markCheckedNow(context)
                if (result is AppUpdateCheckState.UpdateAvailable &&
                    AppUpdateChecker.shouldShowAutoDialog(context, result.remote.versionCode)
                ) {
                    showUpdateDialog = true
                }
            }
        }
    }

    LaunchedEffect(uiState.pendingFormPrefill) {
        val prefill = uiState.pendingFormPrefill
        if (prefill != null) {
            formVm.startNewApplicationWithPrefill(prefill)
            formSubScreen = FormSubScreen.WIZARD
            viewModel.consumePendingFormPrefill()
        }
    }

    // Show local AO Auth Gate when locked (either account exists or user tapped Log Out / "Atur Kunci")
    if (!uiState.isUnlocked) {
        BackHandler {
            viewModel.setExitConfirmVisible(true)
        }
        AuthGateScreen(
            accountInfo = accountInfo,
            errorText = uiState.authError,
            recoveryCode = uiState.authRecoveryCode,
            recoveryUser = uiState.authRecoveryUser,
            onLogin = viewModel::login,
            onRegister = viewModel::register,
            onRecover = viewModel::recoverPassword,
            onSaveRecoveryCard = viewModel::saveRecoveryCard,
            onDismissRecoveryCard = viewModel::dismissRecoveryCard,
            onContinueWithoutAccount = viewModel::dismissRecoveryCard,
            onExitApp = { viewModel.setExitConfirmVisible(true) },
            onClearError = viewModel::clearAuthError
        )
        if (uiState.showExitConfirm) {
            ConfirmActionDialog(
                title = "Keluar dari Aplikasi?",
                message = "Anda akan menutup aplikasi Kopnus Credit Assistant.",
                confirmLabel = "Keluar",
                dismissLabel = "Batal",
                isDestructive = true,
                onConfirm = onFinishApp,
                onDismiss = { viewModel.setExitConfirmVisible(false) }
            )
        }
        return
    }

    // Intercept ALL back presses inside the app so users never exit accidentally
    BackHandler(enabled = true) {
        if (uiState.activeTab != AppTab.CALCULATOR) {
            viewModel.selectTab(AppTab.CALCULATOR)
        } else {
            viewModel.notifyUseLogoutToExit()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val inFormTab = uiState.activeTab == AppTab.FORM
        val inFormSubpage = inFormTab && formSubScreen != FormSubScreen.HOME

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!inFormTab) {
                    KopnusposTopBar(
                        activeTab = uiState.activeTab,
                        darkMode = darkMode,
                        onToggleTheme = { viewModel.toggleDarkMode(!darkMode) },
                        onLogoutClick = { viewModel.setLogoutConfirmVisible(true) }
                    )
                }
            },
            bottomBar = {
                if (!useRail && !inFormSubpage) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 1.dp
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == uiState.activeTab
                                val showBadge = tab == AppTab.SETTINGS &&
                                    updateState is AppUpdateCheckState.UpdateAvailable
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (showBadge) {
                                                    Badge(containerColor = KopOrange)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = if (showBadge) "${tab.label} (pembaruan tersedia)" else tab.label
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = if (darkMode) MaterialTheme.colorScheme.secondary else KopNavy,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !inFormSubpage) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = tab == uiState.activeTab
                            val showBadge = tab == AppTab.SETTINGS &&
                                updateState is AppUpdateCheckState.UpdateAvailable
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (showBadge) {
                                                Badge(containerColor = KopOrange)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = if (showBadge) "${tab.label} (pembaruan tersedia)" else tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = if (darkMode) MaterialTheme.colorScheme.secondary else KopNavy,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        AppTab.CALCULATOR -> CalculatorScreen(
                            form = uiState.form,
                            rule = currentRule,
                            livePreview = livePreview,
                            adminRatePercent = adminRatePercent,
                            isScanningKtp = uiState.isScanningKtp,
                            onOpenKtpCamera = viewModel::openKtpCamera,
                            onCameraPermissionDenied = viewModel::notifyCameraPermissionDenied,
                            onScanKtpUri = { uri, file -> viewModel.scanKtpFromUri(uri, file, null) },
                            onUpdateForm = viewModel::updateForm,
                            onPensionTypeChange = viewModel::setPensionType,
                            onInputModeChange = viewModel::setInputMode,
                            onBlockModeChange = viewModel::setBlockMode,
                            onCalculateMaxPlafond = viewModel::applyMaxPlafond,
                            onCompareTenors = viewModel::openTenorComparison,
                            onCalculate = viewModel::calculateSimulation,
                            onReset = viewModel::requestResetForm
                        )
                        AppTab.REPORT -> ReportScreen(
                            result = uiState.latestResult,
                            aoProfile = aoProfile,
                            isExportingPdf = uiState.isExportingPdf,
                            onGoToCalculator = { viewModel.selectTab(AppTab.CALCULATOR) },
                            onSave = viewModel::saveCurrentSimulation,
                            onSavePdf = { viewModel.exportPdf(context, share = false) },
                            onSharePdf = { viewModel.exportPdf(context, share = true) },
                            onShareWhatsApp = { viewModel.shareWhatsApp(context) },
                            onContinueToForm = viewModel::openFormFromCurrentSimulation
                        )
                        AppTab.FORM -> FormHostScreen(
                            vm = formVm,
                            darkMode = darkMode,
                            currentSubScreen = formSubScreen,
                            onSubScreenChange = { formSubScreen = it },
                            onShowMessage = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onAoDefaultsSaved = { aoName, aoSig, prevSig ->
                                viewModel.syncAoFromForm(aoName, aoSig, prevSig)
                            }
                        )
                        AppTab.HISTORY -> HistoryScreen(
                            items = filteredHistory,
                            query = uiState.historyQuery,
                            totalSavedCount = savedSimulations.size,
                            onQueryChange = viewModel::updateHistoryQuery,
                            onOpen = viewModel::openSavedSimulation,
                            onOpenForm = { saved -> viewModel.openFormWithSimulation(saved.result) },
                            onDelete = viewModel::deleteSavedSimulation,
                            onExportToUri = { uri -> viewModel.exportSimulationsToUri(context, uri) },
                            onShareExport = { fileName -> viewModel.shareSimulationsBackup(context, fileName) },
                            onImportFromUri = { uri ->
                                viewModel.importBackupFromUri(context, uri) { rawJson ->
                                    formVm.importApplicationsRawJson(rawJson)
                                }
                            }
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            aoProfile = aoProfile,
                            accountInfo = accountInfo,
                            darkMode = darkMode,
                            adminRatePercent = adminRatePercent,
                            savedSimCount = savedSimulations.size,
                            savedFormCount = savedFormCount,
                            onSaveAoProfile = { name, phone ->
                                viewModel.saveAoProfile(name, phone)
                                if (name.trim().isNotEmpty()) {
                                    formVm.syncAoFromExternal(name = name)
                                }
                            },
                            aoSignatureEncoded = formBranchDefaults.aoSignature,
                            onSaveEncodedSignature = { encoded ->
                                viewModel.saveAoSignatureEncoded(encoded) { synced ->
                                    formVm.syncAoFromExternal(signature = synced)
                                }
                            },
                            onSaveSignature = viewModel::saveAoSignature,
                            onUnlockSignature = viewModel::unlockAoSignature,
                            onClearSignature = viewModel::clearAoSignature,
                            onSaveAdminRatePercent = viewModel::saveAdminRatePercent,
                            onOpenInsuranceMaster = { viewModel.setInsuranceMasterVisible(true) },
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onLockOrSetupAuth = viewModel::lockApp,
                            onExportFullBackupToUri = { uri ->
                                viewModel.exportFullBackupToUri(context, uri, formVm.getCurrentApplications())
                            },
                            onShareFullBackup = { fileName ->
                                viewModel.shareFullBackup(context, formVm.getCurrentApplications(), fileName)
                            },
                            onImportBackupFromUri = { uri ->
                                viewModel.importBackupFromUri(context, uri) { rawJson ->
                                    formVm.importApplicationsRawJson(rawJson)
                                }
                            },
                            sharedUpdateState = updateState,
                            onSharedUpdateStateChange = { updateState = it },
                            sharedDownloadState = downloadState,
                            onStartInAppDownload = ::startInAppDownload,
                            onCancelInAppDownload = ::cancelInAppDownload,
                            onInstallReadyApk = ::installReadyApk,
                            onCleanupTempApk = ::cleanupTempApk
                        )
                    }
                }
            }
        }
    }

    uiState.dialog?.let { dialogState ->
        SimulationAlertDialog(
            state = dialogState,
            onDismiss = viewModel::dismissDialog
        )
    }

    if (uiState.showResetConfirm) {
        ConfirmActionDialog(
            title = "Kosongkan Formulir?",
            message = "Seluruh kolom input dan pratinjau laporan saat ini akan direset.",
            confirmLabel = "Kosongkan",
            isDestructive = true,
            onConfirm = viewModel::confirmResetForm,
            onDismiss = viewModel::dismissResetForm
        )
    }

    if (uiState.showLogoutConfirm) {
        ConfirmActionDialog(
            title = "Log Out ke Halaman Login?",
            message = "Anda akan keluar ke halaman login. Data simulasi yang sudah disimpan tetap aman di perangkat.",
            confirmLabel = "Log Out",
            dismissLabel = "Batal",
            onConfirm = viewModel::confirmLogout,
            onDismiss = { viewModel.setLogoutConfirmVisible(false) }
        )
    }

    if (uiState.showInsuranceMaster) {
        InsuranceMasterDialog(
            initialTables = insuranceTables,
            onSave = viewModel::saveInsuranceTables,
            onResetToDefault = viewModel::resetInsuranceTables,
            onDismiss = { viewModel.setInsuranceMasterVisible(false) }
        )
    }

    uiState.ktpReviewResult?.let { scanResult ->
        KtpReviewDialog(
            result = scanResult,
            onApply = viewModel::applyKtpResult,
            onDismiss = viewModel::dismissKtpReview
        )
    }

    if (uiState.showTenorComparison) {
        TenorComparisonDialog(
            plafondDigits = uiState.form.plafondDigits,
            interestRateText = uiState.form.ratePercentText,
            scenarios = uiState.comparisonScenarios,
            onSelectScenario = viewModel::selectTenorScenario,
            onDismiss = viewModel::dismissTenorComparison
        )
    }

    if (uiState.showKtpCamera) {
        KtpCameraScreen(
            onCaptured = { uri, file, cropSpec ->
                viewModel.scanKtpFromUri(uri, file, cropSpec)
            },
            onGallerySelected = { uri ->
                viewModel.scanKtpFromUri(uri, null, null)
            },
            onClose = viewModel::closeKtpCamera
        )
    }

    val availableUpdate = updateState as? AppUpdateCheckState.UpdateAvailable
    val isOverlayActive = downloadState is ApkDownloadState.Downloading ||
        installEvent is InstallProgressEvent.PreparingSession ||
        installEvent is InstallProgressEvent.AwaitingConfirmation ||
        installEvent is InstallProgressEvent.Cancelled ||
        installEvent is InstallProgressEvent.Failed

    // Dedicated animated overlay while downloading, installing, or handling install feedback
    if (isOverlayActive) {
        UpdateProcessModalOverlay(
            targetVersionName = availableUpdate?.remote?.versionName,
            downloadState = downloadState,
            installEvent = installEvent,
            onCancelDownload = ::cancelInAppDownload,
            onRetryInstall = {
                AppUpdateInstaller.resetInstallEvent()
                val ready = downloadState as? ApkDownloadState.ReadyToInstall
                if (ready != null) {
                    installReadyApk(ready)
                } else if (availableUpdate != null) {
                    startInAppDownload(availableUpdate.remote)
                }
            },
            onDismissError = {
                AppUpdateInstaller.resetInstallEvent()
            }
        )
    }

    if (showUpdateDialog && availableUpdate != null && !isOverlayActive) {
        val remote = availableUpdate.remote
        val dl = downloadState
        val canInstallNow = AppUpdateInstaller.canRequestPackageInstalls(context)
        AlertDialog(
            onDismissRequest = {
                AppUpdateChecker.dismissVersionCode(context, remote.versionCode)
                showUpdateDialog = false
            },
            icon = {
                Icon(
                    imageVector = if (dl is ApkDownloadState.ReadyToInstall) {
                        Icons.Rounded.InstallMobile
                    } else {
                        Icons.Rounded.SystemUpdate
                    },
                    contentDescription = null,
                    tint = KopOrange,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Pembaruan Tersedia (v${remote.versionName})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Terpasang: v${appIdentity.versionName} (Build ${appIdentity.versionCode})\nTerbaru: v${remote.versionName} (Build ${remote.versionCode})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = remote.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (availableUpdate.isSignatureMismatch) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sidik kunci APK berbeda. Cadangkan data terlebih dahulu sebelum memperbarui.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    when (dl) {
                        is ApkDownloadState.ReadyToInstall -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (canInstallNow) {
                                        "Pembaruan siap dipasang (${AppUpdateInstaller.formatMegabytes(dl.sizeBytes)}). File sementara akan terhapus otomatis setelah selesai."
                                    } else {
                                        "Pembaruan siap (${AppUpdateInstaller.formatMegabytes(dl.sizeBytes)}). Aktifkan izin pemasangan sekali saja untuk langsung memperbarui."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        is ApkDownloadState.Failed -> {
                            Text(
                                text = dl.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                when (dl) {
                    is ApkDownloadState.ReadyToInstall -> {
                        Button(
                            onClick = { installReadyApk(dl) },
                            colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                            modifier = Modifier.testTag("update_dialog_install_button")
                        ) {
                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (canInstallNow) "Pasang Update" else "Izinkan & Pasang")
                        }
                    }
                    else -> {
                        Button(
                            onClick = { startInAppDownload(remote) },
                            colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                            modifier = Modifier.testTag("update_dialog_download_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (dl is ApkDownloadState.Failed) "Coba Lagi" else "Unduh & Update")
                        }
                    }
                }
            },
            dismissButton = {
                if (dl is ApkDownloadState.ReadyToInstall) {
                    TextButton(
                        onClick = {
                            cleanupTempApk()
                            showUpdateDialog = false
                        },
                        modifier = Modifier.testTag("update_dialog_delete_temp_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus File")
                    }
                } else {
                    TextButton(
                        onClick = {
                            AppUpdateChecker.dismissVersionCode(context, remote.versionCode)
                            showUpdateDialog = false
                        },
                        modifier = Modifier.testTag("update_dialog_later_button")
                    ) {
                        Text("Nanti")
                    }
                }
            }
        )
    }

    if (showUpdateCompletedDialog) {
        UpdateCompletedDialog(
            onDismiss = { showUpdateCompletedDialog = false }
        )
    }
}

@Composable
private fun KopnusposTopBar(
    activeTab: AppTab,
    darkMode: Boolean,
    onToggleTheme: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(KopNavyDark, KopNavy, KopNavyRoyal)
                )
            )
            .drawBehind {
                // Subtle executive banking geometric sheen arcs
                drawCircle(
                    color = Color.White.copy(alpha = 0.045f),
                    radius = size.height * 1.45f,
                    center = Offset(size.width * 0.92f, -size.height * 0.2f)
                )
                drawCircle(
                    color = KopOrange.copy(alpha = 0.08f),
                    radius = size.height * 0.9f,
                    center = Offset(size.width * 0.98f, size.height * 0.95f)
                )
            }
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(9.dp),
                        shadowElevation = 2.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_kopnuspos),
                            contentDescription = "Logo Kopnuspos",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(25.dp)
                                .width(172.dp)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = when (activeTab) {
                            AppTab.CALCULATOR -> "Simulasi Pinjaman Pensiunan"
                            AppTab.REPORT -> "Pratinjau Laporan Resmi"
                            AppTab.FORM -> "Formulir Pengajuan (14 PDF)"
                            AppTab.HISTORY -> "Arsip Simulasi Lokal"
                            AppTab.SETTINGS -> "Profil AO & Pengaturan"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("top_bar_theme_button")
                    ) {
                        Icon(
                            imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (darkMode) "Ganti ke mode terang" else "Ganti ke mode gelap",
                            tint = KopOrangeGlow
                        )
                    }
                    IconButton(
                        onClick = onLogoutClick,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("top_bar_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Log Out ke halaman login",
                            tint = Color.White
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(KopOrange, KopOrangeGlow, KopOrange)
                        )
                    )
            )
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALCULATOR -> if (selected) Icons.Rounded.Calculate else Icons.Outlined.Calculate
    AppTab.REPORT -> if (selected) Icons.Rounded.Description else Icons.Outlined.Description
    AppTab.FORM -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    AppTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
