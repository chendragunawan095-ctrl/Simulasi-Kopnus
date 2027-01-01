package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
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
import com.example.cam.engine.DeviceCameraQualityHelper
import com.example.cam.ui.KopnusCamHostScreen
import com.example.cam.ui.UiEvent as CamUiEvent
import com.example.cam.ui.components.BeautyBottomSheet
import com.example.cam.ui.components.SecurityInspectorSheet
import com.example.cam.ui.components.StampStyleBottomSheet
import com.example.cam.ui.rememberKopnusCamViewModel
import com.example.cam.ui.theme.KopnusposCamTheme
import com.example.scan.ui.KopnusScanHostScreen
import com.example.scan.ui.rememberKopnusScanViewModel
import com.example.form.ui.FormHostScreen
import com.example.form.ui.FormSubScreen
import com.example.form.ui.rememberKopnusFormViewModel
import com.example.domain.ApkDownloadResult
import com.example.domain.AppIntegrityGuard
import com.example.domain.AppUpdateChecker
import com.example.domain.AppUpdateInfo
import com.example.domain.AppUpdateInstaller
import com.example.domain.UpdateCheckResult
import com.example.ui.AppTab
import com.example.ui.AppViewModel
import com.example.ui.AuthTransitionEvent
import com.example.ui.screens.AppUpdateUiState
import com.example.ui.components.AuthGateScreen
import com.example.ui.components.AuthTransitionOverlay
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.CurvedHeaderBottomWave
import com.example.ui.components.HeaderWaveSubtitleFlourish
import com.example.ui.components.InsuranceMasterDialog
import com.example.ui.components.KtpCameraScreen
import com.example.ui.components.KtpReviewDialog
import com.example.ui.components.SimulationAlertDialog
import com.example.ui.components.SimulationPdfPreviewDialog
import com.example.ui.components.TenorComparisonDialog
import com.example.ui.theme.KopOrangeDeep
import com.example.ui.theme.KopOrangeBright
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.KopnusposTheme
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig
import com.example.ui.components.batikWatermark
import com.example.ui.components.drawBatikWatermark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppUpdateInstaller.cleanupUpdateApks(applicationContext)

        val db = AppDatabase.getInstance(applicationContext)
        val loanRepo = LoanRepository(db.simulationDao(), db.insuranceRateDao())
        val prefsRepo = PreferencesRepository(applicationContext)
        val factory = AppViewModel.Factory(applicationContext, loanRepo, prefsRepo)

        setContent {
            val viewModel: AppViewModel = viewModel(factory = factory)
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
            val batikMotif by viewModel.batikMotif.collectAsStateWithLifecycle()
            val isTampered = remember { AppIntegrityGuard.isReleaseEnvironmentTampered(applicationContext) }

            KopnusposTheme(
                darkTheme = darkMode,
                themeStyle = themeStyle,
                batikMotif = batikMotif
            ) {
                if (isTampered) {
                    TamperedBuildScreen(onExitApp = { finish() })
                } else {
                    KopnusposApp(
                        viewModel = viewModel,
                        darkMode = darkMode,
                        onFinishApp = { finish() }
                    )
                }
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
    val formulaConfig by viewModel.formulaConfig.collectAsStateWithLifecycle()
    val savedSimulations by viewModel.savedSimulations.collectAsStateWithLifecycle()
    val filteredHistory by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val formVm = rememberKopnusFormViewModel()
    val camVm = rememberKopnusCamViewModel()
    val scanVm = rememberKopnusScanViewModel()
    val camUiState by camVm.uiState.collectAsStateWithLifecycle()
    val scanLibraryState by scanVm.libraryState.collectAsStateWithLifecycle()
    val scanSettings by scanVm.settings.collectAsStateWithLifecycle()
    val formAppsState by formVm.appsState.collectAsStateWithLifecycle()
    val formBranchDefaults by formVm.branchDefaults.collectAsStateWithLifecycle()
    val formSelectedFont by formVm.selectedFont.collectAsStateWithLifecycle()
    val formSelectedInk by formVm.selectedInk.collectAsStateWithLifecycle()
    val formLayoutBackupSummary by formVm.layoutBackupSummary.collectAsStateWithLifecycle()
    val formStampAoSignature by formVm.stampAoSignature.collectAsStateWithLifecycle()
    val formStampAdminSignature by formVm.stampAdminSignature.collectAsStateWithLifecycle()
    val formStampKacabSignature by formVm.stampKacabSignature.collectAsStateWithLifecycle()
    val formSnackbarMsg by formVm.snackbarMessage.collectAsStateWithLifecycle()
    val savedForms = (formAppsState as? com.example.form.ui.AppsUiState.Success)?.items.orEmpty()
    val savedFormCount = savedForms.size
    var formSubScreen by remember { mutableStateOf(FormSubScreen.HOME) }
    var settingsSection by remember { mutableStateOf(SettingsSection.HUB) }
    var showHistoryInReport by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(ActiveTool.NONE) }
    var updateState by remember { mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Idle) }
    var updateDownloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallFile by remember { mutableStateOf<File?>(null) }

    fun launchApkInstall(apkFile: File) {
        val result = AppUpdateInstaller.launchInstaller(context, apkFile)
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: "Gagal membuka pemasang APK."
            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingInstallFile
        pendingInstallFile = null
        if (file != null && AppUpdateInstaller.canRequestPackageInstalls(context)) {
            launchApkInstall(file)
        } else if (file != null) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Aktifkan izin instal aplikasi dari sumber ini untuk memasang pembaruan.")
            }
        }
    }

    fun requestInstallWithPermission(apkFile: File) {
        if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
            launchApkInstall(apkFile)
        } else {
            pendingInstallFile = apkFile
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Izinkan instal aplikasi dari sumber ini, lalu kembali.")
            }
            try {
                unknownSourcesLauncher.launch(AppUpdateInstaller.createUnknownSourcesSettingsIntent(context))
            } catch (_: Exception) {
                pendingInstallFile = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Tidak dapat membuka pengaturan izin instalasi.")
                }
            }
        }
    }

    fun checkForAppUpdate() {
        if (updateState is AppUpdateUiState.Checking || updateState is AppUpdateUiState.Downloading) return
        updateState = AppUpdateUiState.Checking
        coroutineScope.launch {
            updateState = when (
                val res = AppUpdateChecker.checkForUpdate(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME
                )
            ) {
                is UpdateCheckResult.UpdateAvailable -> AppUpdateUiState.Available(res.info)
                is UpdateCheckResult.UpToDate -> AppUpdateUiState.UpToDate(res.currentVersionName)
                is UpdateCheckResult.Error -> AppUpdateUiState.Error(res.message)
            }
        }
    }

    fun startUpdateDownload(info: AppUpdateInfo) {
        updateDownloadJob?.cancel()
        updateState = AppUpdateUiState.Downloading(
            info = info,
            progress = com.example.domain.DownloadProgress(0L, 0L)
        )
        updateDownloadJob = coroutineScope.launch {
            val result = AppUpdateInstaller.downloadApk(
                context = context,
                downloadUrl = info.downloadUrl,
                expectedSha256 = info.apkSha256,
                expectedSizeBytes = info.apkSizeBytes,
                expectedSigningSha256 = info.signingSha256
            ) { progress ->
                coroutineScope.launch {
                    if (updateState is AppUpdateUiState.Downloading) {
                        updateState = AppUpdateUiState.Downloading(info, progress)
                    }
                }
            }
            when (result) {
                is ApkDownloadResult.Success -> {
                    updateState = AppUpdateUiState.ReadyToInstall(info, result.apkFile)
                    requestInstallWithPermission(result.apkFile)
                }
                is ApkDownloadResult.Error -> {
                    updateState = AppUpdateUiState.Error(result.message, retryInfo = info)
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        AppUpdateInstaller.cleanupUpdateApks(context)
        val current = updateState
        updateState = if (current is AppUpdateUiState.Downloading) {
            AppUpdateUiState.Available(current.info)
        } else {
            AppUpdateUiState.Idle
        }
    }

    val welcomeSpeaker = remember(context) { com.example.ui.WelcomeVoiceSpeaker(context) }
    DisposableEffect(welcomeSpeaker) {
        onDispose { welcomeSpeaker.shutdown() }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var activeAuthTransition by remember { mutableStateOf<AuthTransitionEvent?>(null) }

    LaunchedEffect(viewModel, welcomeSpeaker) {
        viewModel.authTransitionEvent.collect { event ->
            activeAuthTransition = event
            when (event) {
                is AuthTransitionEvent.LoginSuccess -> welcomeSpeaker.speakWelcome(event.username)
                is AuthTransitionEvent.LogoutSuccess -> welcomeSpeaker.speakFarewell()
            }
        }
    }

    LaunchedEffect(formSnackbarMsg, uiState.activeTab) {
        if (uiState.activeTab == AppTab.SETTINGS && !formSnackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(formSnackbarMsg.orEmpty())
            formVm.clearSnackbar()
        }
    }

    LaunchedEffect(camVm) {
        camVm.events.collect { event ->
            if (event is CamUiEvent.ShowMessage && uiState.activeTab == AppTab.SETTINGS) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    LaunchedEffect(Unit) {
        camVm.setDeviceCameraCapabilities(DeviceCameraQualityHelper.queryCapabilities(context))
        val currentMainAo = viewModel.getAoProfileOnce()
        formVm.syncInitialAoIfEmpty(
            aoName = currentMainAo.name,
            aoNip = currentMainAo.nip,
            aoBranch = currentMainAo.branch,
            signaturePath = currentMainAo.signaturePath
        ) { fillName, fillNip, fillBranch, fillSig ->
            viewModel.syncAoFromForm(
                name = fillName,
                nip = fillNip,
                branch = fillBranch,
                encodedSignature = fillSig,
                previousFormSignature = ""
            )
            camVm.syncProfileFromExternal(
                name = fillName.takeIf { it.isNotBlank() },
                nip = fillNip.takeIf { it.isNotBlank() },
                branch = fillBranch.takeIf { it.isNotBlank() }
            )
        }
        camVm.syncInitialProfileIfEmpty(
            mainName = currentMainAo.name,
            mainRole = currentMainAo.role.ifBlank { "ACCOUNT OFFICER" },
            mainNip = currentMainAo.nip,
            mainBranch = currentMainAo.branch
        ) { fillName, fillRole, fillNip, fillBranch ->
            viewModel.syncAoFromCam(
                name = fillName.ifBlank { currentMainAo.name },
                role = fillRole.ifBlank { "ACCOUNT OFFICER" },
                nip = fillNip.ifBlank { currentMainAo.nip },
                branch = fillBranch.ifBlank { currentMainAo.branch }
            )
            formVm.syncAoFromExternal(
                name = fillName.takeIf { it.isNotBlank() },
                nip = fillNip.takeIf { it.isNotBlank() },
                branch = fillBranch.takeIf { it.isNotBlank() }
            )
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

    Box(modifier = Modifier.fillMaxSize()) {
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
    } else if (uiState.activeTab == AppTab.TOOLS && activeTool == ActiveTool.CAM) {
        KopnusCamHostScreen(
            viewModel = camVm,
            onExitCam = { activeTool = ActiveTool.NONE },
            onProfileSaved = { profile ->
                viewModel.syncAoFromCam(
                    name = profile.name,
                    role = profile.role,
                    nip = profile.nip,
                    branch = profile.branch
                )
                formVm.syncAoFromExternal(
                    name = profile.name.takeIf { it.isNotBlank() },
                    nip = profile.nip.takeIf { it.isNotBlank() },
                    branch = profile.branch.takeIf { it.isNotBlank() }
                )
            },
            onOpenCentralSettings = {
                activeTool = ActiveTool.NONE
                settingsSection = SettingsSection.CAM
                viewModel.selectTab(AppTab.SETTINGS)
            }
        )
    } else if (uiState.activeTab == AppTab.TOOLS && activeTool == ActiveTool.SCAN) {
        KopnusScanHostScreen(
            viewModel = scanVm,
            onExitScan = { activeTool = ActiveTool.NONE },
            onOpenCentralSettings = {
                activeTool = ActiveTool.NONE
                settingsSection = SettingsSection.SCAN
                viewModel.selectTab(AppTab.SETTINGS)
            }
        )
    } else {

    // Intercept ALL back presses inside the app so users never exit accidentally
    BackHandler(enabled = true) {
        if (uiState.activeTab == AppTab.SETTINGS && settingsSection != SettingsSection.HUB) {
            settingsSection = SettingsSection.HUB
        } else if (uiState.activeTab != AppTab.CALCULATOR) {
            viewModel.selectTab(AppTab.CALCULATOR)
        } else {
            viewModel.notifyUseLogoutToExit()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val inFormTab = uiState.activeTab == AppTab.FORM
        val inFormSubpage = inFormTab && formSubScreen != FormSubScreen.HOME
        val inSettingsSubpage = uiState.activeTab == AppTab.SETTINGS && settingsSection != SettingsSection.HUB

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!inFormTab && !inSettingsSubpage) {
                    KopnusposTopBar(
                        activeTab = uiState.activeTab,
                        darkMode = darkMode,
                        onToggleTheme = { viewModel.toggleDarkMode(!darkMode) },
                        onLogoutClick = { viewModel.setLogoutConfirmVisible(true) }
                    )
                }
            },
            bottomBar = {
                if (!useRail && !inFormSubpage && !inSettingsSubpage) {
                    CurvedBottomNavigationBar(
                        activeTab = uiState.activeTab,
                        darkMode = darkMode,
                        onSelectTab = { tab ->
                            if (tab == AppTab.SETTINGS) {
                                settingsSection = SettingsSection.HUB
                            }
                            viewModel.selectTab(tab)
                        }
                    )
                }
            }
        ) { innerPadding ->
            val palette = LocalAppPalette.current
            val themeConfig = LocalAppThemeConfig.current
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .batikWatermark(
                        motif = themeConfig.batikMotif,
                        color = palette.batikColor,
                        alpha = if (darkMode) 0.042f else 0.032f,
                        tileSizeDp = 62f
                    )
                    .padding(innerPadding)
            ) {
                if (useRail && !inFormSubpage && !inSettingsSubpage) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = tab == uiState.activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == AppTab.SETTINGS) {
                                        settingsSection = SettingsSection.HUB
                                    }
                                    viewModel.selectTab(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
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
                            formulaConfig = formulaConfig,
                            insuranceTables = insuranceTables,
                            isScanningKtp = uiState.isScanningKtp,
                            onOpenKtpCamera = viewModel::openKtpCamera,
                            onCameraPermissionDenied = viewModel::notifyCameraPermissionDenied,
                            onScanKtpUri = { uri, file -> viewModel.scanKtpFromUri(uri, file, null) },
                            onUpdateForm = viewModel::updateForm,
                            onPensionTypeChange = viewModel::setPensionType,
                            onPensionInstitutionChange = viewModel::setPensionInstitution,
                            onLoanProgramChange = viewModel::setLoanProgram,
                            onProductTierChange = viewModel::setProductTier,
                            onRateModeChange = viewModel::setRateMode,
                            onApplyPromoRate = viewModel::applyPromoRate,
                            onInputModeChange = viewModel::setInputMode,
                            onBlockModeChange = viewModel::setBlockMode,
                            onCalculateMaxPlafond = viewModel::applyMaxPlafond,
                            onCompareTenors = viewModel::openTenorComparison,
                            onCalculate = viewModel::calculateSimulation,
                            onPreviewPdf = viewModel::calculateAndPreviewPdf,
                            onPrintPdf = { viewModel.calculateAndPrintPdf(context) },
                            onReset = viewModel::requestResetForm
                        )
                        AppTab.REPORT -> Column(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ReportSegmentPill(
                                        label = "Laporan PDF",
                                        icon = Icons.Rounded.Description,
                                        selected = !showHistoryInReport,
                                        onClick = { showHistoryInReport = false },
                                        testTag = "report_segment_reports",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReportSegmentPill(
                                        label = "Riwayat",
                                        icon = Icons.Rounded.History,
                                        selected = showHistoryInReport,
                                        onClick = { showHistoryInReport = true },
                                        testTag = "report_segment_history",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (!showHistoryInReport) {
                                ReportScreen(
                                    result = uiState.latestResult,
                                    aoProfile = aoProfile,
                                    savedSimulations = savedSimulations,
                                    savedForms = savedForms,
                                    isExportingPdf = uiState.isExportingPdf,
                                    onGoToCalculator = { viewModel.selectTab(AppTab.CALCULATOR) },
                                    onSave = viewModel::saveCurrentSimulation,
                                    onPreviewSimulationPdf = viewModel::openSimulationPdfPreview,
                                    onPrintSimulationPdf = { res -> viewModel.printSimulationPdf(context, res) },
                                    onSavePdf = { viewModel.exportPdf(context, share = false) },
                                    onSharePdf = { viewModel.exportPdf(context, share = true) },
                                    onShareWhatsApp = { viewModel.shareWhatsApp(context) },
                                    onContinueToForm = viewModel::openFormFromCurrentSimulation,
                                    onRecalculateCurrent = viewModel::recalculateCurrentSimulation,
                                    onRecalculateSaved = viewModel::recalculateSavedSimulation,
                                    onDeleteSimulation = viewModel::deleteSavedSimulation,
                                    onPreviewFormPdf = { doc ->
                                        formVm.openApplication(doc)
                                        formVm.generatePdf(context, overrideDoc = doc)
                                        formSubScreen = FormSubScreen.PREVIEW
                                        viewModel.selectTab(AppTab.FORM)
                                    },
                                    onPrintFormPdf = { doc -> formVm.printApplicationPdf(context, doc) },
                                    onEditForm = { doc ->
                                        formVm.openApplication(doc)
                                        formSubScreen = FormSubScreen.WIZARD
                                        viewModel.selectTab(AppTab.FORM)
                                    },
                                    onDeleteForm = formVm::deleteApplication,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                HistoryScreen(
                                    items = filteredHistory,
                                    formItems = savedForms,
                                    query = uiState.historyQuery,
                                    totalSavedCount = savedSimulations.size,
                                    onQueryChange = viewModel::updateHistoryQuery,
                                    onOpen = { saved -> viewModel.openSimulationPdfPreview(saved.result) },
                                    onOpenForm = { doc ->
                                        formVm.openApplication(doc)
                                        formSubScreen = FormSubScreen.WIZARD
                                        viewModel.selectTab(AppTab.FORM)
                                    },
                                    onExportToUri = { uri ->
                                        viewModel.exportFullBackupToUri(context, uri, formVm.getCurrentApplications())
                                    },
                                    onShareExport = { fileName ->
                                        viewModel.shareFullBackup(context, formVm.getCurrentApplications(), fileName)
                                    },
                                    onImportFromUri = { uri ->
                                        viewModel.importBackupFromUri(context, uri) { rawJson ->
                                            formVm.importApplicationsRawJson(rawJson)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        AppTab.FORM -> FormHostScreen(
                            vm = formVm,
                            darkMode = darkMode,
                            currentSubScreen = formSubScreen,
                            onSubScreenChange = { formSubScreen = it },
                            onShowMessage = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onAoDefaultsSaved = { aoName, aoNip, branch, aoSig, prevSig, aoSigSize ->
                                viewModel.syncAoFromForm(
                                    name = aoName,
                                    nip = aoNip,
                                    branch = branch,
                                    encodedSignature = aoSig,
                                    previousFormSignature = prevSig,
                                    aoSigSize = aoSigSize
                                )
                                camVm.syncProfileFromExternal(
                                    name = aoName.takeIf { it.isNotBlank() },
                                    nip = aoNip.takeIf { it.isNotBlank() },
                                    branch = branch.takeIf { it.isNotBlank() }
                                )
                            },
                            onOpenCentralSettings = {
                                settingsSection = SettingsSection.FORM
                                viewModel.selectTab(AppTab.SETTINGS)
                            }
                        )
                        AppTab.TOOLS -> ToolsHubScreen(
                            aoProfile = aoProfile,
                            camPhotoCount = camUiState.photos.size,
                            scanDocumentCount = scanLibraryState.allDocumentsCount,
                            onOpenKopnusCam = { activeTool = ActiveTool.CAM },
                            onOpenKopnusScan = { activeTool = ActiveTool.SCAN },
                            onOpenSettings = {
                                settingsSection = SettingsSection.HUB
                                viewModel.selectTab(AppTab.SETTINGS)
                            }
                        )
                        AppTab.SETTINGS -> SettingsHubScreen(
                            section = settingsSection,
                            onSectionChange = { settingsSection = it },
                            aoProfile = aoProfile,
                            accountInfo = accountInfo,
                            darkMode = darkMode,
                            adminRatePercent = adminRatePercent,
                            formulaConfig = formulaConfig,
                            savedSimCount = savedSimulations.size,
                            savedFormCount = savedFormCount,
                            onSaveAoProfile = { name, phone, role, nip, branch ->
                                viewModel.saveAoProfile(name, phone, role, nip, branch)
                                formVm.syncAoFromExternal(
                                    name = name.trim().takeIf { it.isNotEmpty() },
                                    nip = nip.trim(),
                                    branch = branch.trim().takeIf { it.isNotEmpty() }
                                )
                                camVm.syncProfileFromExternal(
                                    name = name.trim().takeIf { it.isNotEmpty() },
                                    role = role.trim().ifEmpty { "ACCOUNT OFFICER" },
                                    nip = nip.trim(),
                                    branch = branch.trim()
                                )
                            },
                            aoSignatureEncoded = formBranchDefaults.aoSignature,
                            aoSignatureSizeLevel = aoProfile.signatureSizeLevel,
                            onSaveSignatureSizeLevel = { level ->
                                viewModel.saveAoSignatureSizeLevel(level) { syncedLevel ->
                                    formVm.syncAoFromExternal(aoSigSize = syncedLevel)
                                }
                            },
                            onSaveEncodedSignature = { encoded ->
                                viewModel.saveAoSignatureEncoded(encoded) { synced ->
                                    formVm.syncAoFromExternal(signature = synced)
                                }
                            },
                            onSaveAdminRatePercent = viewModel::saveAdminRatePercent,
                            onSaveFormulaConfig = viewModel::saveFormulaConfig,
                            onResetFormulaConfig = viewModel::resetFormulaConfig,
                            onOpenInsuranceMaster = { viewModel.setInsuranceMasterVisible(true) },
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSelectThemeStyle = viewModel::selectThemeStyle,
                            onSelectBatikMotif = viewModel::selectBatikMotif,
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
                            updateState = updateState,
                            onCheckForUpdate = ::checkForAppUpdate,
                            onStartUpdateDownload = ::startUpdateDownload,
                            onCancelUpdateDownload = ::cancelUpdateDownload,
                            onInstallDownloadedApk = ::requestInstallWithPermission,
                            formDefaults = formBranchDefaults,
                            formSelectedFont = formSelectedFont,
                            formSelectedInk = formSelectedInk,
                            formLayoutBackupSummary = formLayoutBackupSummary,
                            formStampAoSignature = formStampAoSignature,
                            formStampAdminSignature = formStampAdminSignature,
                            formStampKacabSignature = formStampKacabSignature,
                            onFormSelectFont = formVm::selectPdfFont,
                            onFormSelectInk = formVm::selectPdfInk,
                            onFormExportLayoutBackup = { uri -> formVm.exportLayoutBackupToUri(context, uri) },
                            onFormShareLayoutBackup = { formVm.shareLayoutBackupFile(context) },
                            onFormImportLayoutBackup = { uri ->
                                formVm.importLayoutBackupFromUri(context, uri, regeneratePdf = false)
                            },
                            onFormSaveDefaults = { updated ->
                                formVm.saveBranchDefaults(updated)
                            },
                            onFormToggleStampAo = formVm::setStampAoSignature,
                            onFormToggleStampAdmin = formVm::setStampAdminSignature,
                            onFormToggleStampKacab = formVm::setStampKacabSignature,
                            camUiState = camUiState,
                            onCamSaveProfile = { profile ->
                                camVm.saveEmployeeProfile(profile) { saved ->
                                    viewModel.syncAoFromCam(
                                        name = saved.name,
                                        role = saved.role,
                                        nip = saved.nip,
                                        branch = saved.branch
                                    )
                                    formVm.syncAoFromExternal(
                                        name = saved.name.takeIf { it.isNotBlank() },
                                        nip = saved.nip.takeIf { it.isNotBlank() },
                                        branch = saved.branch.takeIf { it.isNotBlank() }
                                    )
                                }
                            },
                            onCamSaveGeofence = camVm::saveGeofenceConfig,
                            onCamUpdateStampPrefs = camVm::updateStampPreferences,
                            onCamUpdatePhotoResolution = camVm::updatePhotoResolution,
                            onCamUpdateJpegQuality = camVm::updateJpegQuality,
                            onCamOpenBeautySheet = { camVm.setBeautySheetVisible(true) },
                            onCamOpenStampSheet = { camVm.setStampSheetVisible(true) },
                            onCamOpenSecuritySheet = { camVm.setSecuritySheetVisible(true) },
                            scanSettings = scanSettings,
                            onScanDefaultFilterChange = scanVm::setDefaultFilter,
                            onScanDefaultQualityChange = scanVm::setDefaultQuality,
                            onScanDefaultPaperSizeChange = scanVm::setDefaultPaperSize,
                            onScanAutoSaveToDownloadsChange = scanVm::setAutoSaveToDownloads,
                            onScanAdminWhatsAppChange = scanVm::setAdminWhatsApp
                        )
                    }
                }
            }
        }
    }

    if (uiState.activeTab == AppTab.SETTINGS && settingsSection == SettingsSection.CAM) {
        KopnusposCamTheme {
            if (camUiState.showBeautySheet) {
                BeautyBottomSheet(
                    beauty = camUiState.beauty,
                    onSelectPreset = camVm::selectBeautyPreset,
                    onResetPreset = camVm::resetBeautyToPreset,
                    onUpdateSliders = camVm::updateBeautySliders,
                    onDismiss = { camVm.setBeautySheetVisible(false) }
                )
            }
            if (camUiState.showStampSheet) {
                StampStyleBottomSheet(
                    stamp = camUiState.stamp,
                    onSelectStyle = camVm::updateStampStyle,
                    onSelectPosition = camVm::updateStampPosition,
                    onUpdatePrefs = camVm::updateStampPreferences,
                    onDismiss = { camVm.setStampSheetVisible(false) }
                )
            }
            if (camUiState.showSecuritySheet) {
                SecurityInspectorSheet(
                    report = camUiState.gps.security,
                    onRefreshGps = camVm::refreshLocation,
                    onDismiss = { camVm.setSecuritySheetVisible(false) }
                )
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

    uiState.previewSimulationResult?.let { previewRes ->
        val canSave = uiState.latestResult == previewRes &&
            savedSimulations.none { it.result == previewRes }
        SimulationPdfPreviewDialog(
            result = previewRes,
            aoProfile = aoProfile,
            isExporting = uiState.isExportingPdf,
            showSaveToReports = canSave,
            onSaveToReports = viewModel::saveCurrentSimulation,
            onPrint = { viewModel.printSimulationPdf(context, previewRes) },
            onSavePdf = { viewModel.exportPdf(context, share = false, overrideResult = previewRes) },
            onSharePdf = { viewModel.exportPdf(context, share = true, overrideResult = previewRes) },
            onShareWhatsApp = { viewModel.shareWhatsApp(context, previewRes) },
            onDismiss = viewModel::dismissSimulationPdfPreview
        )
    }
    } // end unlocked app else-branch

    AuthTransitionOverlay(
        event = activeAuthTransition,
        onFinished = { activeAuthTransition = null }
    )
    } // end root Box
}

@Composable
private fun KopnusposTopBar(
    activeTab: AppTab,
    darkMode: Boolean,
    onToggleTheme: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.heroDark, palette.heroMid, palette.heroLight)
                )
            )
            .drawBehind {
                drawBatikWatermark(
                    motif = themeConfig.batikMotif,
                    color = palette.batikHeaderColor,
                    alpha = 0.08f,
                    tileSizeDp = 42f
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.045f),
                    radius = size.height * 1.45f,
                    center = Offset(size.width * 0.92f, -size.height * 0.2f)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.11f),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (activeTab) {
                                AppTab.CALCULATOR -> "Simulasi Pinjaman Pensiunan"
                                AppTab.REPORT -> "Pusat Laporan & Riwayat AO"
                                AppTab.FORM -> "Formulir Pengajuan (14 PDF)"
                                AppTab.TOOLS -> "KopnusCam & Kopnus Scan"
                                AppTab.SETTINGS -> "Profil AO & Setelan"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        if (activeTab == AppTab.SETTINGS) {
                            HeaderWaveSubtitleFlourish()
                        }
                    }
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
                            .background(Color.White.copy(alpha = 0.16f))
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
                            .background(Color.White.copy(alpha = 0.16f))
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
            CurvedHeaderBottomWave(
                surfaceColor = MaterialTheme.colorScheme.background,
                accentDeep = palette.accentDeep,
                accent = palette.accent,
                accentBright = palette.accentBright,
                accentGlow = palette.accentGlow,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ReportSegmentPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(palette.accentDeep, palette.accent, palette.accentBright)
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CurvedBottomNavigationBar(
    activeTab: AppTab,
    darkMode: Boolean,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .batikWatermark(
                    motif = themeConfig.batikMotif,
                    color = palette.batikColor,
                    alpha = if (darkMode) 0.032f else 0.022f,
                    tileSizeDp = 42f
                )
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(34.dp)
                            .width(if (selected) 58.dp else 44.dp)
                            .then(
                                if (selected) {
                                    Modifier
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(999.dp),
                                            ambientColor = palette.accent.copy(alpha = 0.45f),
                                            spotColor = palette.accent.copy(alpha = 0.55f)
                                        )
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(palette.accentDeep, palette.accent, palette.accentBright)
                                            )
                                        )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tab.label,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            selected && darkMode -> palette.accentGlow
                            selected -> palette.heroMid
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALCULATOR -> if (selected) Icons.Rounded.Calculate else Icons.Outlined.Calculate
    AppTab.REPORT -> if (selected) Icons.Rounded.Description else Icons.Outlined.Description
    AppTab.FORM -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    AppTab.TOOLS -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}

private enum class ActiveTool { NONE, CAM, SCAN }

@Composable
private fun TamperedBuildScreen(onExitApp: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Aplikasi Tidak Asli",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tanda tangan atau integritas aplikasi ini tidak valid. Pasang ulang dari rilis resmi untuk melindungi data Anda.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            androidx.compose.material3.Button(
                onClick = onExitApp,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tampered_exit_button")
            ) {
                Text("Tutup Aplikasi")
            }
        }
    }
}
