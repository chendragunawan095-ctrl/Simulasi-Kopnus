package com.example.form.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.form.data.FieldAdjustment
import com.example.form.data.LayoutBackupSummary
import com.example.form.data.LoanRepository
import com.example.form.data.PrinterCalibrationStore
import com.example.form.model.ApplicationStatus
import com.example.form.model.BranchDefaults
import com.example.form.model.ExtraFormKeys
import com.example.form.model.FormKeys
import com.example.form.model.KopnusFormType
import com.example.form.model.LoanApplicationDoc
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import com.example.form.pdf.GeneratedPdfBundle
import com.example.form.pdf.KopnusPdfEngine
import com.example.form.pdf.PdfPrintHelper
import com.example.form.util.SignatureFeaturePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppsUiState {
    data object Loading : AppsUiState
    data class Success(val items: List<LoanApplicationDoc>) : AppsUiState
    data class Error(val message: String) : AppsUiState
}

data class EditorState(
    val editingId: String? = null,
    val payload: Map<String, String> = emptyMap(),
    val selectedForms: Set<String> = emptySet(),
    val currentStep: Int = 0,
    val isSaving: Boolean = false,
    val isDirty: Boolean = false,
    val status: ApplicationStatus = ApplicationStatus.DRAFT
)

sealed interface PdfGenState {
    data object Idle : PdfGenState
    data object Generating : PdfGenState
    data class Ready(val bundle: GeneratedPdfBundle) : PdfGenState
    data class Error(val message: String) : PdfGenState
}

class KopnusViewModel(
    private val repository: LoanRepository,
    val calibrationStore: PrinterCalibrationStore
) : ViewModel() {

    val appsState: StateFlow<AppsUiState> = repository.observeApplications()
        .map<List<LoanApplicationDoc>, AppsUiState> { AppsUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(AppsUiState.Error(error.localizedMessage ?: "Gagal memuat data pengajuan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppsUiState.Loading
        )

    val branchDefaults: StateFlow<BranchDefaults> = repository.observeBranchDefaults()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(BranchDefaults())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BranchDefaults()
        )

    private val _editor = MutableStateFlow(EditorState())
    val editor: StateFlow<EditorState> = _editor.asStateFlow()

    private val _pdfState = MutableStateFlow<PdfGenState>(PdfGenState.Idle)
    val pdfState: StateFlow<PdfGenState> = _pdfState.asStateFlow()

    private val _selectedFont = MutableStateFlow(calibrationStore.getSelectedFont())
    val selectedFont: StateFlow<PdfFontOption> = _selectedFont.asStateFlow()

    private val _selectedInk = MutableStateFlow(calibrationStore.getSelectedInk())
    val selectedInk: StateFlow<PdfInkColor> = _selectedInk.asStateFlow()

    private val _stampAoSignature = MutableStateFlow(calibrationStore.isStampAoSignature())
    val stampAoSignature: StateFlow<Boolean> = _stampAoSignature.asStateFlow()

    private val _stampAdminSignature = MutableStateFlow(calibrationStore.isStampAdminSignature())
    val stampAdminSignature: StateFlow<Boolean> = _stampAdminSignature.asStateFlow()

    private val _stampKacabSignature = MutableStateFlow(calibrationStore.isStampKacabSignature())
    val stampKacabSignature: StateFlow<Boolean> = _stampKacabSignature.asStateFlow()

    private val _layoutBackupSummary = MutableStateFlow(calibrationStore.getLayoutBackupSummary())
    val layoutBackupSummary: StateFlow<LayoutBackupSummary> = _layoutBackupSummary.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    repository.clearAllSavedSignatures()
                }
                _editor.update { st ->
                    val cleaned = SignatureFeaturePolicy.sanitizePayload(st.payload)
                    if (cleaned.size != st.payload.size) st.copy(payload = cleaned) else st
                }
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun startNewApplication() {
        val defaults = branchDefaults.value
        val payload = SignatureFeaturePolicy.sanitizePayload(FormKeys.defaultPayload(defaults))
        _editor.value = EditorState(
            editingId = null,
            payload = payload,
            selectedForms = FormKeys.defaultSelectedForms(payload).toSet(),
            currentStep = 0,
            isDirty = false,
            status = ApplicationStatus.DRAFT
        )
        _pdfState.value = PdfGenState.Idle
    }

    fun startNewApplicationWithPrefill(prefill: Map<String, String>) {
        val defaults = branchDefaults.value
        val merged = SignatureFeaturePolicy.sanitizePayload(
            FormKeys.applyInitialLinks(FormKeys.defaultPayload(defaults) + prefill.filterValues { it.isNotBlank() })
        )
        val forms = FormKeys.defaultSelectedForms(merged).toMutableSet()
        if (merged[FormKeys.JENIS_PINJAMAN] == "TAKE_OVER") {
            forms.add(KopnusFormType.DANTAL_ANGGOTA.code)
            forms.add(KopnusFormType.SPM_DANTAL.code)
        }
        _editor.value = EditorState(
            editingId = null,
            payload = merged,
            selectedForms = forms,
            currentStep = 0,
            isDirty = true,
            status = ApplicationStatus.DRAFT
        )
        _pdfState.value = PdfGenState.Idle
    }

    fun openApplication(doc: LoanApplicationDoc) {
        val defaults = branchDefaults.value
        val mergedPayload = SignatureFeaturePolicy.sanitizePayload(
            FormKeys.applyInitialLinks(FormKeys.defaultPayload(defaults) + doc.payload)
        )
        val forms = if (doc.selectedForms.isEmpty()) {
            FormKeys.defaultSelectedForms(mergedPayload).toSet()
        } else {
            doc.selectedForms.toSet()
        }
        _editor.value = EditorState(
            editingId = doc.id,
            payload = mergedPayload,
            selectedForms = forms,
            currentStep = 0,
            isDirty = false,
            status = doc.parsedStatus
        )
        _pdfState.value = PdfGenState.Idle
    }

    fun updateField(key: String, value: String) {
        if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED &&
            key in SignatureFeaturePolicy.ALL_SIGNATURE_KEYS &&
            value.isNotBlank()
        ) {
            _snackbarMessage.value = SignatureFeaturePolicy.DISABLED_MESSAGE
            return
        }
        _editor.update { st ->
            val newPayload = FormKeys.applyRelationalSync(st.payload, key, value)
            // Smart auto-selection when key triggers change
            val newForms = st.selectedForms.toMutableSet()
            if (key == FormKeys.JENIS_PINJAMAN) {
                if (value == "TAKE_OVER") {
                    newForms.add(KopnusFormType.DANTAL_ANGGOTA.code)
                    newForms.add(KopnusFormType.SPM_DANTAL.code)
                } else {
                    newForms.remove(KopnusFormType.DANTAL_ANGGOTA.code)
                    newForms.remove(KopnusFormType.SPM_DANTAL.code)
                }
            }
            if (key == FormKeys.KATEGORI_PENSIUNAN || key == FormKeys.MITRA_BAYAR || key == FormKeys.GAJI_DI_KANTOR_POS) {
                syncMutasiSelection(newPayload, newForms)
            }
            if (key == FormKeys.ADA_TBO) {
                if (value == "true") {
                    newForms.add(KopnusFormType.BLOKIR_INPUTAN.code)
                    newForms.add(KopnusFormType.BLOKIR_PENCAIRAN.code)
                } else {
                    newForms.remove(KopnusFormType.BLOKIR_INPUTAN.code)
                    newForms.remove(KopnusFormType.BLOKIR_PENCAIRAN.code)
                }
            }
            if (key == FormKeys.TTPJ_ENABLED) {
                if (value == "true") {
                    newForms.add(KopnusFormType.TTPJ.code)
                } else {
                    newForms.remove(KopnusFormType.TTPJ.code)
                }
            }
            if (key == ExtraFormKeys.BEDA_ID_ENABLED) {
                if (value == "true") newForms.add(KopnusFormType.BEDA_IDENTITAS.code)
                else newForms.remove(KopnusFormType.BEDA_IDENTITAS.code)
            }
            if (key == ExtraFormKeys.SKG_ENABLED) {
                if (value == "true") newForms.add(KopnusFormType.SKG.code)
                else newForms.remove(KopnusFormType.SKG.code)
            }
            if (key == ExtraFormKeys.PT_ENABLED) {
                if (value == "true") newForms.add(KopnusFormType.PENGHASILAN_TAMBAHAN.code)
                else newForms.remove(KopnusFormType.PENGHASILAN_TAMBAHAN.code)
            }
            st.copy(payload = newPayload, selectedForms = newForms, isDirty = true)
        }
    }

    private fun syncMutasiSelection(payload: Map<String, String>, forms: MutableSet<String>) {
        forms.remove(KopnusFormType.MUTASI_TASPEN.code)
        forms.remove(KopnusFormType.MUTASI_ASABRI.code)
        if (FormKeys.needsMutasiGaji(payload)) {
            if (FormKeys.isAsabriPensiunan(payload)) {
                forms.add(KopnusFormType.MUTASI_ASABRI.code)
            } else {
                forms.add(KopnusFormType.MUTASI_TASPEN.code)
            }
        }
    }

    fun toggleForm(formCode: String) {
        _editor.update { st ->
            val updated = st.selectedForms.toMutableSet()
            if (updated.contains(formCode)) {
                if (updated.size > 1) updated.remove(formCode)
            } else {
                updated.add(formCode)
            }
            st.copy(selectedForms = updated, isDirty = true)
        }
    }

    fun selectAllForms() {
        _editor.update { it.copy(selectedForms = KopnusFormType.entries.map { f -> f.code }.toSet(), isDirty = true) }
    }

    fun setStep(step: Int) {
        _editor.update { it.copy(currentStep = step.coerceIn(0, 7)) }
    }

    fun saveDraft(markReady: Boolean = false, onSaved: ((String) -> Unit)? = null) {
        val current = _editor.value
        val targetStatus = if (markReady) ApplicationStatus.READY else current.status
        _editor.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = repository.saveApplication(
                existingId = current.editingId,
                payload = current.payload,
                selectedForms = current.selectedForms.toList(),
                status = targetStatus
            )
            result.onSuccess { newId ->
                _editor.update {
                    it.copy(
                        editingId = newId,
                        status = targetStatus,
                        isSaving = false,
                        isDirty = false
                    )
                }
                _snackbarMessage.value = if (markReady) "Pengajuan siap dicetak!" else "Draf berhasil disimpan."
                onSaved?.invoke(newId)
            }.onFailure { err ->
                _editor.update { it.copy(isSaving = false) }
                _snackbarMessage.value = "Gagal menyimpan: ${err.localizedMessage ?: "Coba lagi."}"
            }
        }
    }

    fun duplicateApplication(doc: LoanApplicationDoc) {
        viewModelScope.launch {
            repository.duplicateApplication(doc)
                .onSuccess { _snackbarMessage.value = "Pengajuan berhasil diduplikasi." }
                .onFailure { _snackbarMessage.value = "Gagal menduplikasi data." }
        }
    }

    fun deleteApplication(appId: String) {
        viewModelScope.launch {
            repository.deleteApplication(appId)
                .onSuccess { _snackbarMessage.value = "Pengajuan dihapus." }
                .onFailure { _snackbarMessage.value = "Gagal menghapus data." }
        }
    }

    fun saveBranchDefaults(defaults: BranchDefaults) {
        viewModelScope.launch {
            repository.saveBranchDefaults(defaults)
                .onSuccess { _snackbarMessage.value = "Pengaturan cabang tersimpan." }
                .onFailure { err ->
                    _snackbarMessage.value = "Gagal menyimpan pengaturan: ${err.localizedMessage ?: "Coba lagi."}"
                }
        }
    }

    /**
     * Updates AO name, NIP, branch, signature, and/or signature size in branch defaults.
     * Passing null leaves that field unchanged; passing empty string clears it.
     */
    fun syncAoFromExternal(
        name: String? = null,
        nip: String? = null,
        branch: String? = null,
        signature: String? = null,
        aoSigSize: Int? = null
    ) {
        viewModelScope.launch {
            val current = withContext(Dispatchers.IO) { repository.getBranchDefaultsOnce() }
            val newName = name?.trim() ?: current.petugasNama
            val newNip = nip?.trim() ?: current.petugasNik
            val newBranch = branch?.trim()?.takeIf { it.isNotEmpty() } ?: current.namaCabang
            val newKota = branch?.trim()?.takeIf { it.isNotEmpty() } ?: current.kotaCabang
            val newSig = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                ""
            } else {
                signature ?: current.aoSignature
            }
            val newSize = aoSigSize?.let { com.example.form.util.SignatureSizeHelper.clamp(it) } ?: current.aoSigSize
            if (newName == current.petugasNama &&
                newNip == current.petugasNik &&
                newBranch == current.namaCabang &&
                newKota == current.kotaCabang &&
                newSig == current.aoSignature &&
                newSize == current.aoSigSize
            ) {
                return@launch
            }
            repository.saveBranchDefaults(
                current.copy(
                    petugasNama = newName,
                    petugasNik = newNip,
                    namaCabang = newBranch,
                    kotaCabang = newKota,
                    aoSignature = newSig,
                    aoSigSize = newSize
                )
            )
            // Keep open draft aligned only if it is currently empty or matching the old default
            _editor.update { st ->
                if (st.payload.isEmpty()) return@update st
                val updated = st.payload.toMutableMap()
                if (name != null) {
                    val existing = updated[FormKeys.PETUGAS_NAMA].orEmpty()
                    if (existing.isBlank() || existing.equals(current.petugasNama, ignoreCase = true)) {
                        updated[FormKeys.PETUGAS_NAMA] = newName
                    }
                }
                if (nip != null) {
                    val existingNip = updated[FormKeys.PETUGAS_NIK].orEmpty()
                    if (existingNip.isBlank() || existingNip == current.petugasNik) {
                        updated[FormKeys.PETUGAS_NIK] = newNip
                    }
                }
                if (signature != null || SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                    if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                        updated.remove(FormKeys.SIG_AO)
                    } else {
                        val existingSig = updated[FormKeys.SIG_AO].orEmpty()
                        if (existingSig.isBlank() || existingSig == current.aoSignature) {
                            updated[FormKeys.SIG_AO] = newSig
                        }
                    }
                }
                if (aoSigSize != null) {
                    val existingSize = updated[FormKeys.SIG_AO_SIZE].orEmpty()
                    if (existingSize.isBlank() || existingSize == current.aoSigSize.toString()) {
                        updated[FormKeys.SIG_AO_SIZE] = newSize.toString()
                    }
                }
                st.copy(payload = updated)
            }
        }
    }

    /**
     * One-time startup alignment so existing AO profile data in main Pengaturan automatically
     * fills empty Pengaturan Cabang AO fields (and vice-versa if only Form had data).
     */
    fun syncInitialAoIfEmpty(
        aoName: String,
        aoNip: String = "",
        aoBranch: String = "",
        signaturePath: String,
        onFillMainAo: (name: String, nip: String, branch: String, encodedSignature: String) -> Unit
    ) {
        viewModelScope.launch {
            val current = withContext(Dispatchers.IO) { repository.getBranchDefaultsOnce() }
            val cleanMainName = aoName.trim()
            val cleanMainNip = aoNip.trim()
            val cleanMainBranch = aoBranch.trim()
            var targetFormName = current.petugasNama
            var targetFormNip = current.petugasNik
            var targetFormBranch = current.namaCabang
            var targetFormKota = current.kotaCabang
            var targetFormSig = current.aoSignature
            var needsFormSave = false

            if (targetFormName.isBlank() && cleanMainName.isNotBlank()) {
                targetFormName = cleanMainName
                needsFormSave = true
            }
            if (targetFormNip.isBlank() && cleanMainNip.isNotBlank()) {
                targetFormNip = cleanMainNip
                needsFormSave = true
            }
            if (targetFormBranch.isBlank() && cleanMainBranch.isNotBlank()) {
                targetFormBranch = cleanMainBranch
                targetFormKota = cleanMainBranch
                needsFormSave = true
            }
            if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                if (targetFormSig.isNotBlank()) {
                    targetFormSig = ""
                    needsFormSave = true
                }
            } else if (targetFormSig.isBlank() && signaturePath.isNotBlank()) {
                val encodedFromFile = withContext(Dispatchers.IO) {
                    runCatching {
                        val file = java.io.File(signaturePath)
                        if (!file.exists()) return@runCatching ""
                        val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                            ?: return@runCatching ""
                        val enc = com.example.form.util.SignatureBgRemover.encodeToSignatureString(bmp)
                        bmp.recycle()
                        enc
                    }.getOrDefault("")
                }
                if (encodedFromFile.isNotBlank()) {
                    targetFormSig = encodedFromFile
                    needsFormSave = true
                }
            }
            if (needsFormSave) {
                repository.saveBranchDefaults(
                    current.copy(
                        petugasNama = targetFormName,
                        petugasNik = targetFormNip,
                        namaCabang = targetFormBranch,
                        kotaCabang = targetFormKota,
                        aoSignature = targetFormSig
                    )
                )
            }

            val missingMainName = cleanMainName.isBlank() && current.petugasNama.isNotBlank()
            val missingMainNip = cleanMainNip.isBlank() && current.petugasNik.isNotBlank()
            val missingMainBranch = cleanMainBranch.isBlank() && current.namaCabang.isNotBlank()
            val missingMainSig = !SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED &&
                (signaturePath.isBlank() || !java.io.File(signaturePath).exists()) &&
                current.aoSignature.isNotBlank()
            if (missingMainName || missingMainNip || missingMainBranch || missingMainSig) {
                onFillMainAo(
                    if (missingMainName) current.petugasNama else "",
                    if (missingMainNip) current.petugasNik else "",
                    if (missingMainBranch) current.namaCabang else "",
                    if (missingMainSig) current.aoSignature else ""
                )
            }
        }
    }

    fun setStampAoSignature(enabled: Boolean) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            _snackbarMessage.value = com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE
            return
        }
        calibrationStore.setStampAoSignature(enabled)
        _stampAoSignature.value = enabled
        _snackbarMessage.value = if (enabled) {
            "Tanda tangan AO akan ditempel pada PDF."
        } else {
            "Tanda tangan AO tidak ditempel (hanya nama & NIP)."
        }
    }

    fun setStampAdminSignature(enabled: Boolean) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            _snackbarMessage.value = com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE
            return
        }
        calibrationStore.setStampAdminSignature(enabled)
        _stampAdminSignature.value = enabled
        _snackbarMessage.value = if (enabled) {
            "Tanda tangan Admin akan ditempel pada PDF."
        } else {
            "Tanda tangan Admin tidak ditempel (hanya nama & NIP)."
        }
    }

    fun setStampKacabSignature(enabled: Boolean) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            _snackbarMessage.value = com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE
            return
        }
        calibrationStore.setStampKacabSignature(enabled)
        _stampKacabSignature.value = enabled
        _snackbarMessage.value = if (enabled) {
            "Tanda tangan Kepala Cabang akan ditempel pada PDF."
        } else {
            "Tanda tangan Kepala Cabang tidak ditempel (hanya nama & NIP)."
        }
    }

    fun generatePdf(context: Context, overrideDoc: LoanApplicationDoc? = null) {
        val payload = overrideDoc?.payload ?: _editor.value.payload
        val codes = overrideDoc?.selectedForms?.ifEmpty { FormKeys.defaultSelectedForms(payload) }
            ?: _editor.value.selectedForms.toList()
        val orderedForms = KopnusFormType.entries.filter { it.code in codes }
        val custName = payload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "KopnusForm" }
        val fileName = "Kopnuspos_${custName}"

        _pdfState.value = PdfGenState.Generating
        viewModelScope.launch {
            val result = KopnusPdfEngine.generateMergedPdf(
                context = context,
                payload = payload,
                selectedForms = orderedForms,
                calibration = calibrationStore,
                fileNamePrefix = fileName
            )
            result.onSuccess { bundle ->
                _pdfState.value = PdfGenState.Ready(bundle)
            }.onFailure { err ->
                _pdfState.value = PdfGenState.Error(err.localizedMessage ?: "Gagal membuat PDF.")
            }
        }
    }

    fun printApplicationPdf(context: Context, doc: LoanApplicationDoc) {
        val codes = doc.selectedForms.ifEmpty { FormKeys.defaultSelectedForms(doc.payload) }
        val orderedForms = KopnusFormType.entries.filter { it.code in codes }
        val custName = doc.customerName.ifBlank { doc.payload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "KopnusForm" } }
        _snackbarMessage.value = "Menyiapkan PDF formulir $custName..."
        viewModelScope.launch {
            val result = KopnusPdfEngine.generateMergedPdf(
                context = context,
                payload = doc.payload,
                selectedForms = orderedForms,
                calibration = calibrationStore,
                fileNamePrefix = "Kopnuspos_$custName"
            )
            result.onSuccess { bundle ->
                val allLandscape = bundle.pages.isNotEmpty() && bundle.pages.all { it.isLandscape }
                val printFile = com.example.form.pdf.PdfPrintHelper.preparePrintPdf(context, bundle.file, allLandscape)
                com.example.form.pdf.PdfPrintHelper.printA4Pdf(
                    context = context,
                    pdfFile = printFile,
                    jobName = "Laporan_Formulir_${custName.uppercase()}",
                    forceLandscape = allLandscape
                )
                repository.markPrinted(doc.id)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyiapkan PDF formulir."
            }
        }
    }

    fun markCurrentAsPrinted(appId: String?) {
        val id = appId ?: _editor.value.editingId ?: return
        viewModelScope.launch {
            repository.markPrinted(id)
        }
    }

    fun applyBranchOfficersToCurrent() {
        val defaults = branchDefaults.value
        _editor.update { st ->
            val updated = st.payload.toMutableMap().apply {
                if (defaults.kotaCabang.isNotBlank()) put(FormKeys.KOTA_SURAT, defaults.kotaCabang)
                if (defaults.namaCabang.isNotBlank()) put(FormKeys.DANTAL_CABANG, defaults.namaCabang)
                put(FormKeys.PETUGAS_NAMA, defaults.petugasNama)
                put(FormKeys.PETUGAS_NIK, defaults.petugasNik)
                put(FormKeys.DIPERIKSA_OLEH, defaults.diperiksaOleh)
                put(FormKeys.ADMIN_NIK, defaults.adminNik)
                put(FormKeys.CCO_NAMA, defaults.ccoNama)
                put(FormKeys.CCO_NIK, defaults.ccoNik)
                put(FormKeys.MENGETAHUI_NAMA, defaults.mengetahuiNama)
                put(FormKeys.MENGETAHUI_NIK, defaults.kacabNik)
                put(FormKeys.MENGETAHUI_JABATAN, defaults.mengetahuiJabatan)
                put(FormKeys.DANTAL_TRANSFER_NAMA, defaults.kacabNama.ifBlank { defaults.mengetahuiNama })
                put(FormKeys.DANTAL_TRANSFER_JABATAN, defaults.mengetahuiJabatan)
                put(FormKeys.DANTAL_TRANSFER_NOREK, defaults.kacabNoRek)
                if (defaults.aoSignature.isNotBlank()) put(FormKeys.SIG_AO, defaults.aoSignature)
                if (defaults.adminSignature.isNotBlank()) put(FormKeys.SIG_ADMIN, defaults.adminSignature)
                if (defaults.kacabSignature.isNotBlank()) put(FormKeys.SIG_KACAB, defaults.kacabSignature)
                put(FormKeys.SIG_AO_SIZE, defaults.aoSigSize.toString())
                put(FormKeys.SIG_ADMIN_SIZE, defaults.adminSigSize.toString())
                put(FormKeys.SIG_KACAB_SIZE, defaults.kacabSigSize.toString())
            }
            st.copy(payload = updated, isDirty = true)
        }
        _snackbarMessage.value = "Data petugas & TTD cabang diperbarui."
    }

    fun selectPdfFont(font: PdfFontOption) {
        calibrationStore.setSelectedFont(font)
        _selectedFont.value = font
    }

    fun selectPdfInk(ink: PdfInkColor) {
        calibrationStore.setSelectedInk(ink)
        _selectedInk.value = ink
    }

    fun applyFontAndRegenerate(context: Context, font: PdfFontOption) {
        selectPdfFont(font)
        generatePdf(context)
    }

    fun applyCalibrationAndRegenerate(context: Context, formCode: String, xMm: Float, yMm: Float) {
        calibrationStore.setOffset(formCode, xMm, yMm)
        _layoutBackupSummary.value = calibrationStore.getLayoutBackupSummary()
        generatePdf(context)
    }

    fun savePageAdjustmentsAndRegenerate(
        context: Context,
        pageKey: String,
        adjustments: Map<String, FieldAdjustment>
    ) {
        calibrationStore.savePageAdjustments(pageKey, adjustments)
        _layoutBackupSummary.value = calibrationStore.getLayoutBackupSummary()
        _snackbarMessage.value = if (adjustments.values.any { !it.isDefault() }) {
            "Posisi halaman disimpan permanen untuk nasabah berikutnya."
        } else {
            "Posisi halaman dikembalikan ke bawaan."
        }
        generatePdf(context)
    }

    fun exportLayoutBackupToUri(context: Context, uri: Uri) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = calibrationStore.exportLayoutBackupJson()
                    val out = appCtx.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Tidak dapat menulis ke lokasi yang dipilih.")
                    out.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    calibrationStore.getLayoutBackupSummary()
                }
            }
            result.onSuccess { summary ->
                _layoutBackupSummary.value = summary
                _snackbarMessage.value = if (summary.hasAnySettings) {
                    "Cadangan berhasil diekspor (${summary.customizedPageCount} hal, ${summary.customizedFieldCount} titik)."
                } else {
                    "File cadangan berhasil disimpan (posisi bawaan + font aktif)."
                }
            }.onFailure { err ->
                _snackbarMessage.value = "Gagal mengekspor cadangan: ${err.localizedMessage ?: "Coba lokasi lain."}"
            }
        }
    }

    fun shareLayoutBackupFile(context: Context) {
        try {
            val json = calibrationStore.exportLayoutBackupJson()
            PdfPrintHelper.shareLayoutBackup(context, json)
        } catch (err: Exception) {
            _snackbarMessage.value = "Gagal membagikan file cadangan: ${err.localizedMessage ?: "Coba lagi."}"
        }
    }

    fun importLayoutBackupFromUri(context: Context, uri: Uri, regeneratePdf: Boolean) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appCtx.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Tidak dapat membuka file yang dipilih.")
                    input.use { stream ->
                        val maxBytes = 2 * 1024 * 1024
                        val buffer = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            if (out.size() + read > maxBytes) {
                                throw IllegalArgumentException("Ukuran file terlalu besar. Pilih file .json cadangan KopnusForm.")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }
            }
            readResult.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membaca file cadangan."
                return@launch
            }
            val rawJson = readResult.getOrThrow()
            calibrationStore.importLayoutBackupJson(rawJson)
                .onSuccess { summary ->
                    _selectedFont.value = calibrationStore.getSelectedFont()
                    _selectedInk.value = calibrationStore.getSelectedInk()
                    _layoutBackupSummary.value = summary
                    _snackbarMessage.value = "Berhasil memuat setelan (${summary.customizedPageCount} hal, ${summary.customizedFieldCount} titik, ${summary.formOffsetCount} margin)."
                    if (regeneratePdf) {
                        generatePdf(context)
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "File cadangan tidak valid."
                }
        }
    }

    fun exportApplicationsToUri(context: Context, uri: Uri, docs: List<LoanApplicationDoc>) {
        if (docs.isEmpty()) {
            _snackbarMessage.value = "BELUM ADA BERKAS LAPORAN UNTUK DIEKSPOR."
            return
        }
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportApplicationsToJson(docs)
                    val out = appCtx.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Tidak dapat menulis ke lokasi yang dipilih.")
                    out.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    docs.size
                }
            }
            result.onSuccess { count ->
                _snackbarMessage.value = if (count == 1) {
                    "BERKAS ${docs.first().customerName.uppercase()} BERHASIL DIEKSPOR."
                } else {
                    "$count BERKAS LAPORAN BERHASIL DIEKSPOR."
                }
            }.onFailure { err ->
                _snackbarMessage.value = "Gagal mengekspor laporan: ${err.localizedMessage ?: "Coba lokasi lain."}"
            }
        }
    }

    fun shareApplicationsBackup(context: Context, docs: List<LoanApplicationDoc>, fileName: String) {
        if (docs.isEmpty()) {
            _snackbarMessage.value = "BELUM ADA BERKAS LAPORAN UNTUK DIBAGIKAN."
            return
        }
        try {
            val json = repository.exportApplicationsToJson(docs)
            PdfPrintHelper.shareApplicationsBackup(context, json, fileName)
        } catch (err: Exception) {
            _snackbarMessage.value = "Gagal membagikan laporan: ${err.localizedMessage ?: "Coba lagi."}"
        }
    }

    fun importApplicationsFromUri(
        context: Context,
        uri: Uri,
        onImported: (List<LoanApplicationDoc>) -> Unit
    ) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appCtx.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Tidak dapat membuka file yang dipilih.")
                    input.use { stream ->
                        val maxBytes = 25 * 1024 * 1024
                        val buffer = ByteArray(16384)
                        val out = java.io.ByteArrayOutputStream()
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            if (out.size() + read > maxBytes) {
                                throw IllegalArgumentException("Ukuran file terlalu besar (maksimal 25 MB).")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }
            }
            readResult.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membaca file laporan."
                return@launch
            }
            val rawJson = readResult.getOrThrow()
            repository.importApplicationsFromJson(rawJson)
                .onSuccess { docs ->
                    _snackbarMessage.value = if (docs.size == 1) {
                        "BERHASIL IMPORT ${docs.first().customerName.uppercase()} • MEMBUKA LAPORAN..."
                    } else {
                        "BERHASIL IMPORT ${docs.size} BERKAS • MEMBUKA LAPORAN TERBARU..."
                    }
                    onImported(docs)
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "File laporan tidak valid."
                }
        }
    }

    fun getCurrentApplications(): List<LoanApplicationDoc> =
        (appsState.value as? AppsUiState.Success)?.items.orEmpty()

    suspend fun importApplicationsRawJson(rawJson: String): Result<Int> =
        repository.importApplicationsFromJson(rawJson).map { it.size }
}
