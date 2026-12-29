package com.example.form.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.example.form.data.LoanRepository
import com.example.form.data.PrinterCalibrationStore
import com.example.form.data.local.KopnusDatabase
import com.example.form.model.FormKeys
import com.example.form.pdf.PdfPrintHelper
import com.example.form.ui.home.HomeScreen
import com.example.form.ui.preview.PdfPreviewScreen
import com.example.form.ui.settings.AboutAppScreen
import com.example.form.ui.settings.SettingsScreen
import com.example.form.ui.theme.KopnusFormTheme
import com.example.form.ui.wizard.ApplicationWizardScreen

enum class FormSubScreen {
    HOME,
    WIZARD,
    PREVIEW,
    SETTINGS,
    ABOUT
}

@Composable
fun rememberKopnusFormViewModel(): KopnusViewModel {
    val context = LocalContext.current
    return viewModel(
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = Room.databaseBuilder(
                    appCtx,
                    KopnusDatabase::class.java,
                    "kopnusform_offline.db"
                )
                    .addMigrations(
                        KopnusDatabase.MIGRATION_1_2,
                        KopnusDatabase.MIGRATION_2_3,
                        KopnusDatabase.MIGRATION_3_4,
                        KopnusDatabase.MIGRATION_4_5
                    )
                    .build()
                KopnusViewModel(
                    repository = LoanRepository(db.loanDao()),
                    calibrationStore = PrinterCalibrationStore(appCtx)
                )
            }
        }
    )
}

@Composable
fun FormHostScreen(
    vm: KopnusViewModel,
    darkMode: Boolean,
    currentSubScreen: FormSubScreen,
    onSubScreenChange: (FormSubScreen) -> Unit,
    onShowMessage: (String) -> Unit,
    onAoDefaultsSaved: (
        aoName: String,
        aoNip: String,
        branch: String,
        aoSignature: String,
        previousAoSignature: String,
        aoSigSize: Int
    ) -> Unit = { _, _, _, _, _, _ -> },
    onOpenCentralSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appsState by vm.appsState.collectAsStateWithLifecycle()
    val branchDefaults by vm.branchDefaults.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()
    val pdfState by vm.pdfState.collectAsStateWithLifecycle()
    val selectedFont by vm.selectedFont.collectAsStateWithLifecycle()
    val selectedInk by vm.selectedInk.collectAsStateWithLifecycle()
    val layoutBackupSummary by vm.layoutBackupSummary.collectAsStateWithLifecycle()
    val stampAoSignature by vm.stampAoSignature.collectAsStateWithLifecycle()
    val stampAdminSignature by vm.stampAdminSignature.collectAsStateWithLifecycle()
    val stampKacabSignature by vm.stampKacabSignature.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    var previousTab by remember { mutableStateOf(FormSubScreen.HOME) }
    var pendingDirectPrint by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            vm.clearSnackbar()
        }
    }

    LaunchedEffect(pdfState, pendingDirectPrint) {
        if (pendingDirectPrint && pdfState is PdfGenState.Ready) {
            pendingDirectPrint = false
            val bundle = (pdfState as PdfGenState.Ready).bundle
            val allLandscape = bundle.pages.isNotEmpty() && bundle.pages.all { it.isLandscape }
            val printFile = PdfPrintHelper.preparePrintPdf(context, bundle.file, allLandscape)
            PdfPrintHelper.printA4Pdf(
                context = context,
                pdfFile = printFile,
                jobName = "KOPNUS_${editor.payload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "PENGAJUAN" }.uppercase()}",
                forceLandscape = allLandscape
            )
            vm.markCurrentAsPrinted(editor.editingId)
        } else if (pendingDirectPrint && pdfState is PdfGenState.Error) {
            pendingDirectPrint = false
        }
    }

    // Back from Form Settings returns to Form Home (Wizard/Preview/About already define their own BackHandler)
    if (currentSubScreen == FormSubScreen.SETTINGS) {
        BackHandler {
            onSubScreenChange(FormSubScreen.HOME)
        }
    }

    KopnusFormTheme(darkTheme = darkMode) {
        Box(modifier = modifier.fillMaxSize()) {
            when (currentSubScreen) {
                FormSubScreen.HOME -> HomeScreen(
                    appsState = appsState,
                    branchDefaults = branchDefaults,
                    onCreateNew = {
                        vm.startNewApplication()
                        onSubScreenChange(FormSubScreen.WIZARD)
                    },
                    onOpenEdit = { doc ->
                        vm.openApplication(doc)
                        onSubScreenChange(FormSubScreen.WIZARD)
                    },
                    onPreviewPrint = { doc ->
                        vm.openApplication(doc)
                        vm.generatePdf(context, overrideDoc = doc)
                        previousTab = FormSubScreen.HOME
                        onSubScreenChange(FormSubScreen.PREVIEW)
                    },
                    onDuplicate = vm::duplicateApplication,
                    onDelete = vm::deleteApplication,
                    onExportToUri = { uri, docs ->
                        vm.exportApplicationsToUri(context, uri, docs)
                    },
                    onShareExport = { docs, fileName ->
                        vm.shareApplicationsBackup(context, docs, fileName)
                    },
                    onImportFromUri = { uri ->
                        vm.importApplicationsFromUri(context, uri) { importedDocs ->
                            val latest = importedDocs.firstOrNull() ?: return@importApplicationsFromUri
                            vm.openApplication(latest)
                            vm.generatePdf(context, overrideDoc = latest)
                            previousTab = FormSubScreen.HOME
                            onSubScreenChange(FormSubScreen.PREVIEW)
                        }
                    },
                    onOpenSettings = {
                        if (onOpenCentralSettings != null) {
                            onOpenCentralSettings()
                        } else {
                            onSubScreenChange(FormSubScreen.SETTINGS)
                        }
                    }
                )
                FormSubScreen.SETTINGS -> SettingsScreen(
                    defaults = branchDefaults,
                    selectedFont = selectedFont,
                    selectedInk = selectedInk,
                    layoutBackupSummary = layoutBackupSummary,
                    onSelectFont = vm::selectPdfFont,
                    onSelectInk = vm::selectPdfInk,
                    onExportLayoutBackup = { uri -> vm.exportLayoutBackupToUri(context, uri) },
                    onShareLayoutBackup = { vm.shareLayoutBackupFile(context) },
                    onImportLayoutBackup = { uri -> vm.importLayoutBackupFromUri(context, uri, regeneratePdf = false) },
                    onOpenAbout = { onSubScreenChange(FormSubScreen.ABOUT) },
                    onSaveDefaults = { newDefaults ->
                        val prevSig = branchDefaults.aoSignature
                        vm.saveBranchDefaults(newDefaults)
                        onAoDefaultsSaved(
                            newDefaults.petugasNama,
                            newDefaults.petugasNik,
                            newDefaults.namaCabang,
                            newDefaults.aoSignature,
                            prevSig,
                            newDefaults.aoSigSize
                        )
                    },
                    stampAoSignature = stampAoSignature,
                    stampAdminSignature = stampAdminSignature,
                    stampKacabSignature = stampKacabSignature,
                    onToggleStampAo = vm::setStampAoSignature,
                    onToggleStampAdmin = vm::setStampAdminSignature,
                    onToggleStampKacab = vm::setStampKacabSignature
                )
                FormSubScreen.ABOUT -> AboutAppScreen(
                    onNavigateBack = { onSubScreenChange(FormSubScreen.SETTINGS) }
                )
                FormSubScreen.WIZARD -> ApplicationWizardScreen(
                    editor = editor,
                    selectedFont = selectedFont,
                    onSelectFont = vm::selectPdfFont,
                    onUpdateField = vm::updateField,
                    onToggleForm = vm::toggleForm,
                    onSelectAllForms = vm::selectAllForms,
                    onStepChange = vm::setStep,
                    onApplyBranchOfficers = vm::applyBranchOfficersToCurrent,
                    onSaveDraft = { vm.saveDraft(markReady = false) },
                    onPreviewPdf = {
                        vm.saveDraft(markReady = true)
                        vm.generatePdf(context)
                        previousTab = FormSubScreen.WIZARD
                        onSubScreenChange(FormSubScreen.PREVIEW)
                    },
                    onDirectPrint = {
                        vm.saveDraft(markReady = true)
                        pendingDirectPrint = true
                        vm.generatePdf(context)
                    },
                    onNavigateBack = {
                        onSubScreenChange(FormSubScreen.HOME)
                    }
                )
                FormSubScreen.PREVIEW -> PdfPreviewScreen(
                    pdfState = pdfState,
                    customerName = editor.payload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "Nasabah" },
                    calibrationStore = vm.calibrationStore,
                    selectedFont = selectedFont,
                    onSelectFont = { font -> vm.applyFontAndRegenerate(context, font) },
                    onApplyCalibration = { formCode, xMm, yMm ->
                        vm.applyCalibrationAndRegenerate(context, formCode, xMm, yMm)
                    },
                    onSavePageAdjustments = { pageKey, adj ->
                        vm.savePageAdjustmentsAndRegenerate(context, pageKey, adj)
                    },
                    onExportLayoutBackup = { uri -> vm.exportLayoutBackupToUri(context, uri) },
                    onImportLayoutBackup = { uri -> vm.importLayoutBackupFromUri(context, uri, regeneratePdf = true) },
                    onRetryGenerate = { vm.generatePdf(context) },
                    onMarkPrinted = { vm.markCurrentAsPrinted(editor.editingId) },
                    onNavigateBack = {
                        onSubScreenChange(
                            if (previousTab == FormSubScreen.WIZARD) FormSubScreen.WIZARD else FormSubScreen.HOME
                        )
                    }
                )
            }
        }
    }
}
