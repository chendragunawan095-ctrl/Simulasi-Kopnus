package com.example.scan.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.scan.data.KopnusDatabase
import com.example.scan.data.ScanRepository
import com.example.scan.data.ScannedDocument
import com.example.scan.data.UserPreferences
import com.example.scan.ui.screens.CameraScanScreen
import com.example.scan.ui.screens.CropAdjustScreen
import com.example.scan.ui.screens.EditPdfPagesScreen
import com.example.scan.ui.screens.EnhanceStudioScreen
import com.example.scan.ui.screens.HomeScreen
import com.example.scan.ui.screens.IdCardMergeScreen
import com.example.scan.ui.screens.PdfViewerScreen
import com.example.scan.ui.theme.KopnusScanTheme

object ScanRoutes {
    const val HOME = "scan_home"
    const val CAMERA = "scan_camera"
    const val CROP = "scan_crop"
    const val ENHANCE = "scan_enhance"
    const val VIEWER = "scan_viewer/{docId}"
    const val EDIT_PDF = "scan_edit_pdf/{docId}"
    const val ID_CARD_MERGE = "scan_id_card_merge"

    fun viewer(docId: String): String = "scan_viewer/$docId"
    fun editPdf(docId: String): String = "scan_edit_pdf/$docId"
}

@Composable
fun rememberKopnusScanViewModel(): ScannerViewModel {
    val context = LocalContext.current.applicationContext
    val factory = remember(context) {
        val db = KopnusDatabase.getInstance(context)
        val repo = ScanRepository(context, db.documentDao())
        val prefs = UserPreferences(context)
        ScannerViewModel.Factory(
            repository = repo,
            preferences = prefs,
        )
    }
    return viewModel(key = "kopnus_scan_vm", factory = factory)
}

@Composable
fun KopnusScanHostScreen(
    viewModel: ScannerViewModel,
    onExitScan: () -> Unit,
    onOpenCentralSettings: (() -> Unit)? = null,
) {
    KopnusScanTheme {
        KopnusScanRoot(
            vm = viewModel,
            onExitScan = onExitScan,
            onOpenCentralSettings = onOpenCentralSettings,
        )
    }
}

@Composable
private fun KopnusScanRoot(
    vm: ScannerViewModel,
    onExitScan: () -> Unit,
    onOpenCentralSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val libraryState by vm.libraryState.collectAsStateWithLifecycle()
    val draftState by vm.draftState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val pendingScanDocType by vm.pendingScanDocType.collectAsStateWithLifecycle()
    val editingDocument by vm.editingDocument.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.syncDeletedDeviceFiles(notifyIfRemoved = true)
    }

    DisposableEffect(lifecycleOwner, context) {
        val resolver = context.applicationContext.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                vm.scheduleDownloadsSync()
            }
        }
        val watchUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        runCatching {
            resolver.registerContentObserver(watchUri, true, observer)
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.syncDeletedDeviceFiles(notifyIfRemoved = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val activeEditDoc = vm.editingDocument.value
            vm.importPhotoUris(uris) {
                if (activeEditDoc != null) {
                    if (navController.currentDestination?.route?.startsWith("scan_edit_pdf/") != true) {
                        navController.navigate(ScanRoutes.editPdf(activeEditDoc.id)) {
                            popUpTo(ScanRoutes.viewer(activeEditDoc.id))
                        }
                    }
                } else if (navController.currentDestination?.route != ScanRoutes.ENHANCE) {
                    navController.navigate(ScanRoutes.ENHANCE) {
                        popUpTo(ScanRoutes.HOME)
                    }
                }
            }
        }
    }

    fun launchGalleryPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val mlKitScannerOptions = remember {
        GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(30)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
    }

    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(activityResult.data)
            val pageUris = scanResult?.pages?.mapNotNull { it.imageUri }.orEmpty()
            if (pageUris.isNotEmpty()) {
                val activeEditDoc = vm.editingDocument.value
                vm.importScannedDocumentUris(pageUris) {
                    if (activeEditDoc != null) {
                        if (navController.currentDestination?.route?.startsWith("scan_edit_pdf/") != true) {
                            navController.navigate(ScanRoutes.editPdf(activeEditDoc.id)) {
                                popUpTo(ScanRoutes.viewer(activeEditDoc.id))
                            }
                        }
                    } else if (navController.currentDestination?.route != ScanRoutes.ENHANCE) {
                        navController.navigate(ScanRoutes.ENHANCE) {
                            popUpTo(ScanRoutes.HOME)
                        }
                    }
                }
            }
        }
    }

    fun launchDocumentScanner() {
        val activity = context.findActivity()
        if (activity == null) {
            navController.navigate(ScanRoutes.CAMERA)
            return
        }
        runCatching {
            val scanner = GmsDocumentScanning.getClient(mlKitScannerOptions)
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    runCatching {
                        mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    }.onFailure {
                        vm.showMessage("Pemindai Google tidak tersedia, membuka kamera Kopnus…")
                        navController.navigate(ScanRoutes.CAMERA)
                    }
                }
                .addOnFailureListener {
                    vm.showMessage("Pemindai Google tidak tersedia, membuka kamera Kopnus…")
                    navController.navigate(ScanRoutes.CAMERA)
                }
        }.onFailure {
            vm.showMessage("Pemindai Google tidak tersedia, membuka kamera Kopnus…")
            navController.navigate(ScanRoutes.CAMERA)
        }
    }

    fun shareDocument(doc: ScannedDocument) {
        val intent = vm.repository.buildShareIntent(doc)
        if (intent != null) {
            context.startActivity(Intent.createChooser(intent, "Bagikan PDF"))
        } else {
            vm.showMessage("File PDF tidak ditemukan.")
        }
    }

    fun shareMultipleDocuments(docs: List<ScannedDocument>) {
        val intent = vm.repository.buildMultiShareIntent(docs)
        if (intent != null) {
            context.startActivity(Intent.createChooser(intent, "Bagikan ${docs.size} PDF"))
        } else {
            vm.showMessage("File PDF tidak ditemukan.")
        }
    }

    fun sendToWhatsAppAdmin(docs: List<ScannedDocument>, folderLabel: String) {
        if (docs.isEmpty()) {
            vm.showMessage("Pilih minimal 1 PDF terlebih dahulu.")
            return
        }
        val adminNumber = settings.adminWhatsApp
        if (adminNumber.isBlank()) {
            vm.showMessage("Atur Nomor WA Admin terlebih dahulu di tab Setelan → Kopnus Scan.")
            onOpenCentralSettings?.invoke()
            return
        }
        val intent = vm.repository.buildWhatsAppAdminShareIntent(
            docs = docs,
            adminPhoneNormalized = adminNumber,
            folderLabel = folderLabel,
        )
        if (intent != null) {
            runCatching {
                context.startActivity(intent)
                vm.markSentToWhatsApp(docs)
            }.onFailure {
                val fallback = vm.repository.buildWhatsAppAdminShareIntent(
                    docs = docs,
                    adminPhoneNormalized = "",
                    folderLabel = folderLabel,
                )
                if (fallback != null) {
                    context.startActivity(Intent.createChooser(fallback, "Kirim PDF ke Admin"))
                    vm.markSentToWhatsApp(docs)
                }
            }
        } else {
            vm.showMessage("File PDF tidak ditemukan.")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ScanRoutes.HOME,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(ScanRoutes.HOME) {
                HomeScreen(
                    uiState = libraryState,
                    onSearchChange = vm::setSearchQuery,
                    onSortChange = vm::setSortOption,
                    onToggleViewMode = vm::toggleViewMode,
                    onSelectFolderFilter = vm::selectFolderFilter,
                    onSetActiveFolder = vm::setActiveFolder,
                    onSendToWhatsAppAdmin = ::sendToWhatsAppAdmin,
                    onShareMultiple = ::shareMultipleDocuments,
                    onStartScan = {
                        vm.startFreshDraft()
                        launchDocumentScanner()
                    },
                    onOpenIdCardMerge = {
                        navController.navigate(ScanRoutes.ID_CARD_MERGE)
                    },
                    onChecklistItemClick = { item ->
                        if (item.isComplete && item.matchingDocId != null) {
                            navController.navigate(ScanRoutes.viewer(item.matchingDocId))
                        } else {
                            vm.startFreshDraft(initialDocType = item.docType)
                            launchDocumentScanner()
                        }
                    },
                    onImportGallery = {
                        vm.startFreshDraft()
                        launchGalleryPicker()
                    },
                    onOpenSettings = null,
                    onOpenDocument = { doc ->
                        navController.navigate(ScanRoutes.viewer(doc.id))
                    },
                    onShareDocument = ::shareDocument,
                    onDownloadDocument = vm::saveToDownloads,
                    onRenameDocument = { doc, newTitle -> vm.renameDocument(doc.id, newTitle) },
                    onDeleteDocument = { doc -> vm.deleteDocument(doc) },
                    onExitScan = onExitScan,
                )
            }

            composable(ScanRoutes.CAMERA) {
                CameraScanScreen(
                    draftPages = draftState.pages,
                    activeFolderName = settings.activeFolderName,
                    defaultAutoCapture = settings.autoCaptureEnabled,
                    isProcessing = draftState.isBusy,
                    createCaptureFile = vm.repository::createDraftCaptureFile,
                    onCaptured = { file, quad ->
                        vm.addCapturedFile(file, quad) {
                            vm.showMessage("Halaman ${vm.draftState.value.pages.size} ditambahkan")
                        }
                    },
                    onImportGallery = { launchGalleryPicker() },
                    onOpenReview = {
                        val activeEditDoc = vm.editingDocument.value
                        if (activeEditDoc != null) {
                            navController.popBackStack(ScanRoutes.editPdf(activeEditDoc.id), inclusive = false)
                        } else {
                            navController.navigate(ScanRoutes.ENHANCE) {
                                popUpTo(ScanRoutes.HOME)
                            }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(ScanRoutes.CROP) {
                CropAdjustScreen(
                    page = draftState.activePage,
                    isBusy = draftState.isBusy,
                    onQuadChange = vm::updateActiveQuad,
                    onAutoDetect = vm::autoDetectActivePage,
                    onRotate = vm::rotateActivePage,
                    onApply = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(ScanRoutes.ENHANCE) {
                EnhanceStudioScreen(
                    draft = draftState,
                    activeFolderName = settings.activeFolderName,
                    initialDocType = pendingScanDocType,
                    existingFolders = libraryState.folders.map { it.name },
                    defaultPaperSize = settings.defaultPaperSize,
                    defaultQuality = settings.defaultQuality,
                    defaultAutoSaveDownloads = settings.autoSaveToDownloads,
                    onSelectPage = vm::selectDraftPage,
                    onEditCrop = { navController.navigate(ScanRoutes.CROP) },
                    onRotatePage = vm::rotateActivePage,
                    onDeletePage = { idx ->
                        vm.removePage(idx)
                        if (vm.draftState.value.pages.isEmpty()) {
                            navController.popBackStack(ScanRoutes.HOME, inclusive = false)
                        }
                    },
                    onAddFromCamera = { launchDocumentScanner() },
                    onAddFromGallery = { launchGalleryPicker() },
                    onFilterChange = vm::setFilter,
                    onAdjustmentsChange = vm::setAdjustments,
                    onExportPdf = { title, folder, docType, paper, quality, saveToDownloads ->
                        vm.exportPdf(
                            title = title,
                            folderName = folder,
                            docType = docType,
                            paperSize = paper,
                            quality = quality,
                            saveCopyToDownloads = saveToDownloads,
                        ) { savedDoc ->
                            navController.navigate(ScanRoutes.viewer(savedDoc.id)) {
                                popUpTo(ScanRoutes.HOME)
                            }
                            val savedMsg = if (savedDoc.devicePath.isNotBlank()) {
                                "Tersimpan: ${savedDoc.devicePath}"
                            } else {
                                "PDF ${savedDoc.title}.pdf tersimpan rapi!"
                            }
                            vm.showMessage(savedMsg)
                        }
                    },
                    onBack = {
                        navController.popBackStack(ScanRoutes.HOME, inclusive = false)
                    },
                )
            }

            composable(
                route = ScanRoutes.VIEWER,
                arguments = listOf(navArgument("docId") { type = NavType.StringType }),
            ) { entry ->
                val docId = entry.arguments?.getString("docId").orEmpty()
                val doc by vm.repository.observeDocument(docId).collectAsStateWithLifecycle(initialValue = null)
                PdfViewerScreen(
                    document = doc,
                    onShare = ::shareDocument,
                    onSendWhatsAppAdmin = { d ->
                        sendToWhatsAppAdmin(listOf(d), d.folderName)
                    },
                    onEditPages = { d ->
                        vm.startEditingPdf(d) {
                            navController.navigate(ScanRoutes.editPdf(d.id))
                        }
                    },
                    onDownload = vm::saveToDownloads,
                    onRename = { d, newTitle -> vm.renameDocument(d.id, newTitle) },
                    onDelete = { d ->
                        vm.deleteDocument(d) {
                            navController.popBackStack(ScanRoutes.HOME, inclusive = false)
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = ScanRoutes.EDIT_PDF,
                arguments = listOf(navArgument("docId") { type = NavType.StringType }),
            ) {
                EditPdfPagesScreen(
                    document = editingDocument,
                    pages = draftState.pages,
                    isBusy = draftState.isBusy,
                    onMovePage = vm::moveDraftPage,
                    onRotatePage = vm::rotateDraftPageAt,
                    onDeletePage = vm::removePage,
                    onAddFromCamera = { launchDocumentScanner() },
                    onAddFromGallery = { launchGalleryPicker() },
                    onSaveChanges = {
                        vm.saveEditedPdf {
                            navController.popBackStack()
                        }
                    },
                    onBack = {
                        vm.clearEditingPdf()
                        navController.popBackStack()
                    },
                )
            }

            composable(ScanRoutes.ID_CARD_MERGE) {
                IdCardMergeScreen(
                    activeFolderName = settings.activeFolderName,
                    defaultFilter = settings.defaultFilter,
                    defaultQuality = settings.defaultQuality,
                    defaultAutoSaveDownloads = settings.autoSaveToDownloads,
                    isBusy = draftState.isBusy,
                    createCaptureFile = vm.repository::createDraftCaptureFile,
                    importImageUri = vm.repository::importImageUri,
                    onExportMerged = { frontFile, backFile, folder, cardType, filter, quality, saveToDownloads ->
                        vm.exportMergedIdCard(
                            frontFile = frontFile,
                            backFile = backFile,
                            folderName = folder,
                            cardType = cardType,
                            filter = filter,
                            quality = quality,
                            saveCopyToDownloads = saveToDownloads,
                        ) { savedDoc ->
                            navController.navigate(ScanRoutes.viewer(savedDoc.id)) {
                                popUpTo(ScanRoutes.HOME)
                            }
                            vm.showMessage("Kartu ${savedDoc.title}.pdf (1 lembar A4) tersimpan!")
                        }
                    },
                    onShowMessage = vm::showMessage,
                    onBack = { navController.popBackStack() },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 24.dp),
        )

        if (draftState.isBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = draftState.busyMessage.ifEmpty { "Memproses…" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
