package com.example.scan.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.scan.data.ScanRepository
import com.example.scan.data.ScannedDocument
import com.example.scan.data.ScannerSettings
import com.example.scan.data.UserPreferences
import com.example.scan.scanner.DocumentEdgeDetector
import com.example.scan.scanner.DocumentEnhancer
import com.example.scan.scanner.DocumentQuad
import com.example.scan.scanner.DraftPage
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.scanner.ScanFilter
import com.example.scan.scanner.SortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ChecklistDocItem(
    val docType: String,
    val label: String,
    val isComplete: Boolean,
    val matchingDocId: String?,
)

data class FolderSummary(
    val name: String,
    val docCount: Int,
    val totalBytes: Long,
)

data class DraftSessionState(
    val pages: List<DraftPage> = emptyList(),
    val activePageIndex: Int = 0,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
) {
    val activePage: DraftPage?
        get() = pages.getOrNull(activePageIndex)
}

data class LibraryUiState(
    val documents: List<ScannedDocument> = emptyList(),
    val allDocumentsCount: Int = 0,
    val unsentCount: Int = 0,
    val folders: List<FolderSummary> = emptyList(),
    val activeFolderName: String = "",
    val selectedFolderFilter: String? = null,
    val checklistFolderName: String = "",
    val checklistItems: List<ChecklistDocItem> = emptyList(),
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.NEWEST,
    val isGridView: Boolean = true,
    val totalRawBytes: Long = 0L,
    val totalPdfBytes: Long = 0L,
    val adminWhatsApp: String = "",
)

private val REQUIRED_CHECKLIST_DOCS = listOf(
    "ktp" to "KTP",
    "kk" to "KK",
    "sk" to "SK",
    "karip" to "Karip",
    "npwp" to "NPWP",
)

class ScannerViewModel(
    val repository: ScanRepository,
    private val preferences: UserPreferences,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _sortOption = MutableStateFlow(SortOption.NEWEST)
    private val _isGridView = MutableStateFlow(true)
    private val _selectedFolderFilter = MutableStateFlow<String?>(null)
    private val _draft = MutableStateFlow(DraftSessionState())
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _pendingScanDocType = MutableStateFlow("karip")
    private val _editingDocument = MutableStateFlow<ScannedDocument?>(null)
    private var downloadsSyncJob: Job? = null

    val draftState: StateFlow<DraftSessionState> = _draft.asStateFlow()
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()
    val pendingScanDocType: StateFlow<String> = _pendingScanDocType.asStateFlow()
    val editingDocument: StateFlow<ScannedDocument?> = _editingDocument.asStateFlow()

    val settings: StateFlow<ScannerSettings> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScannerSettings(),
    )

    val libraryState: StateFlow<LibraryUiState> = combine(
        repository.documents,
        _searchQuery,
        _sortOption,
        _isGridView,
        combine(_selectedFolderFilter, settings) { folderFilter, prefs -> folderFilter to prefs },
    ) { docs, query, sort, grid, (folderFilter, prefs) ->
        val folderNames = (docs.map { it.folderName }.filter { it.isNotBlank() } + prefs.savedFolders)
            .toSortedSet(String.CASE_INSENSITIVE_ORDER)
        val folders = folderNames.map { fname ->
            val group = docs.filter { it.folderName.equals(fname, ignoreCase = true) }
            FolderSummary(
                name = fname,
                docCount = group.size,
                totalBytes = group.sumOf { it.pdfSizeBytes },
            )
        }

        val byFolder = if (folderFilter == null) {
            docs
        } else {
            docs.filter { it.folderName.equals(folderFilter, ignoreCase = true) }
        }

        val filtered = if (query.isBlank()) {
            byFolder
        } else {
            val q = query.trim().lowercase()
            byFolder.filter {
                it.title.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.docType.lowercase().contains(q)
            }
        }

        val sorted = when (sort) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
            SortOption.NAME -> filtered.sortedBy { it.title.lowercase() }
            SortOption.SMALLEST -> filtered.sortedBy { it.pdfSizeBytes }
        }

        val checklistFolder = (folderFilter ?: prefs.activeFolderName).trim()
        val checklistItems = if (checklistFolder.isNotEmpty()) {
            val folderDocs = docs.filter { it.folderName.equals(checklistFolder, ignoreCase = true) }
            REQUIRED_CHECKLIST_DOCS.map { (key, label) ->
                val match = folderDocs.firstOrNull { d ->
                    val dt = d.docType.lowercase()
                    val t = d.title.lowercase()
                    dt == key ||
                        t.endsWith("-$key") ||
                        t.contains("-$key-") ||
                        t == key ||
                        Regex("\\b${Regex.escape(key)}\\b").containsMatchIn(t)
                }
                ChecklistDocItem(
                    docType = key,
                    label = label,
                    isComplete = match != null,
                    matchingDocId = match?.id,
                )
            }
        } else {
            emptyList()
        }

        LibraryUiState(
            documents = sorted,
            allDocumentsCount = docs.size,
            unsentCount = byFolder.count { it.sentToWaAt == 0L },
            folders = folders,
            activeFolderName = prefs.activeFolderName,
            selectedFolderFilter = folderFilter,
            checklistFolderName = checklistFolder,
            checklistItems = checklistItems,
            searchQuery = query,
            sortOption = sort,
            isGridView = grid,
            totalRawBytes = docs.sumOf { it.rawSizeBytes },
            totalPdfBytes = docs.sumOf { it.pdfSizeBytes },
            adminWhatsApp = prefs.adminWhatsApp,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(),
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun toggleViewMode() {
        _isGridView.update { !it }
    }

    fun selectFolderFilter(folderName: String?) {
        _selectedFolderFilter.value = folderName
        if (folderName != null && folderName.isNotBlank()) {
            viewModelScope.launch { preferences.setActiveFolder(folderName) }
        }
    }

    fun setActiveFolder(folderName: String) {
        val cleaned = folderName.trim()
        viewModelScope.launch {
            preferences.setActiveFolder(cleaned)
            if (cleaned.isNotEmpty()) {
                _snackbarMessage.value = "Folder aktif: $cleaned"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun startFreshDraft(initialDocType: String = "karip") {
        _editingDocument.value = null
        _pendingScanDocType.value = initialDocType.ifBlank { "karip" }
        _draft.value = DraftSessionState()
    }

    fun setPendingScanDocType(docType: String) {
        _pendingScanDocType.value = docType.trim().lowercase().ifEmpty { "karip" }
    }

    fun startEditingPdf(doc: ScannedDocument, onReady: () -> Unit) {
        viewModelScope.launch {
            _editingDocument.value = doc
            _draft.value = DraftSessionState(
                isBusy = true,
                busyMessage = "Membuka halaman PDF…",
            )
            val result = runCatching { repository.extractPdfPagesToDrafts(doc) }
            result.onSuccess { extracted ->
                _draft.value = DraftSessionState(
                    pages = extracted,
                    activePageIndex = 0,
                    isBusy = false,
                    busyMessage = "",
                )
                onReady()
            }.onFailure { err ->
                _editingDocument.value = null
                _draft.value = DraftSessionState()
                _snackbarMessage.value = err.message ?: "Gagal membuka halaman PDF."
            }
        }
    }

    fun clearEditingPdf() {
        val currentPages = _draft.value.pages
        _editingDocument.value = null
        _draft.value = DraftSessionState()
        viewModelScope.launch(Dispatchers.IO) {
            currentPages.forEach { p ->
                runCatching {
                    val f = File(p.originalPath)
                    if (f.exists() && f.absolutePath.startsWith(repository.draftsDir.absolutePath)) {
                        f.delete()
                    }
                }
            }
        }
    }

    fun moveDraftPage(fromIdx: Int, toIdx: Int) {
        _draft.update { state ->
            if (fromIdx !in state.pages.indices || toIdx !in state.pages.indices || fromIdx == toIdx) {
                return@update state
            }
            val list = state.pages.toMutableList()
            val item = list.removeAt(fromIdx)
            list.add(toIdx, item)
            state.copy(pages = list, activePageIndex = toIdx)
        }
    }

    fun rotateDraftPageAt(index: Int) {
        _draft.update { state ->
            if (index !in state.pages.indices) return@update state
            val list = state.pages.toMutableList()
            list[index] = list[index].copy(rotationDegrees = (list[index].rotationDegrees + 90) % 360)
            state.copy(pages = list)
        }
    }

    fun saveEditedPdf(onSaved: (ScannedDocument) -> Unit) {
        val doc = _editingDocument.value ?: return
        val currentPages = _draft.value.pages
        if (currentPages.isEmpty()) {
            _snackbarMessage.value = "Minimal harus ada 1 halaman dalam PDF."
            return
        }
        viewModelScope.launch {
            _draft.update { it.copy(isBusy = true, busyMessage = "Menyimpan perubahan PDF…") }
            val result = runCatching {
                repository.replaceDocumentPages(
                    doc = doc,
                    pages = currentPages,
                    paperSize = PaperSize.fromId(doc.paperSizeId),
                    quality = PdfQuality.fromId(doc.qualityId),
                    saveCopyToDownloads = settings.value.autoSaveToDownloads,
                )
            }
            result.onSuccess { updated ->
                _editingDocument.value = null
                _draft.value = DraftSessionState()
                _snackbarMessage.value = "PDF diperbarui (${updated.pageCount} halaman)."
                onSaved(updated)
            }.onFailure { err ->
                _draft.update { it.copy(isBusy = false, busyMessage = "") }
                _snackbarMessage.value = err.message ?: "Gagal menyimpan perubahan PDF."
            }
        }
    }

    fun markSentToWhatsApp(docs: List<ScannedDocument>) {
        val ids = docs.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markDocumentsSentToWa(ids)
        }
    }

    fun exportMergedIdCard(
        frontFile: File?,
        backFile: File?,
        folderName: String,
        cardType: String,
        filter: ScanFilter,
        quality: PdfQuality,
        saveCopyToDownloads: Boolean,
        onSaved: (ScannedDocument) -> Unit,
    ) {
        if (frontFile == null && backFile == null) {
            _snackbarMessage.value = "Foto minimal sisi depan atau belakang."
            return
        }
        val cleanFolder = folderName.trim()
        viewModelScope.launch {
            _draft.update {
                it.copy(isBusy = true, busyMessage = "Menggabungkan kartu ke 1 halaman A4…")
            }
            val result = runCatching {
                val doc = repository.saveMergedIdCardPdf(
                    frontFile = frontFile,
                    backFile = backFile,
                    folderName = cleanFolder,
                    cardType = cardType,
                    filter = filter,
                    quality = quality,
                    saveCopyToDownloads = saveCopyToDownloads,
                )
                if (cleanFolder.isNotEmpty()) {
                    preferences.setActiveFolder(cleanFolder)
                }
                doc
            }
            result.onSuccess { doc ->
                _draft.update { it.copy(isBusy = false, busyMessage = "") }
                onSaved(doc)
            }.onFailure { err ->
                _draft.update { it.copy(isBusy = false, busyMessage = "") }
                _snackbarMessage.value = err.message ?: "Gagal menggabungkan kartu."
            }
        }
    }

    fun selectDraftPage(index: Int) {
        _draft.update { state ->
            if (index in state.pages.indices) state.copy(activePageIndex = index) else state
        }
    }

    fun addCapturedFile(
        file: File,
        presetQuad: DocumentQuad? = null,
        onReady: (() -> Unit)? = null,
    ) {
        viewModelScope.launch {
            _draft.update { it.copy(isBusy = true, busyMessage = "Mendeteksi tepi kertas…") }
            val result = withContext(Dispatchers.Default) {
                runCatching {
                    val rawSize = file.length()
                    val detected = if (presetQuad != null && presetQuad.confidence >= 0.42f && presetQuad.isReasonable()) {
                        presetQuad
                    } else {
                        val bmp = DocumentEnhancer.loadOrientedBitmap(file, maxLongEdge = 900)
                        val q = if (bmp != null) {
                            val edge = DocumentEdgeDetector.detectFromBitmap(bmp)
                            bmp.recycle()
                            edge
                        } else {
                            DocumentQuad.fullFrame()
                        }
                        q
                    }
                    val autoOk = detected.confidence >= 0.35f && detected.isReasonable()
                    val finalQuad = if (autoOk) detected else DocumentQuad.fullFrame(inset = 0.04f)
                    DraftPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = file.absolutePath,
                        quad = finalQuad,
                        filter = settings.value.defaultFilter,
                        rawSizeBytes = rawSize,
                        hasAutoDetectedQuad = autoOk,
                    )
                }
            }
            result.onSuccess { page ->
                _draft.update { state ->
                    val newPages = state.pages + page
                    state.copy(
                        pages = newPages,
                        activePageIndex = newPages.lastIndex,
                        isBusy = false,
                        busyMessage = "",
                    )
                }
                onReady?.invoke()
            }.onFailure { err ->
                _draft.update { it.copy(isBusy = false, busyMessage = "") }
                _snackbarMessage.value = err.message ?: "Gagal memproses foto."
            }
        }
    }

    fun importPhotoUris(
        uris: List<Uri>,
        onComplete: () -> Unit,
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _draft.update {
                it.copy(
                    isBusy = true,
                    busyMessage = if (uris.size > 1) "Memproses ${uris.size} foto…" else "Mendeteksi tepi kertas…",
                )
            }
            val imported = mutableListOf<DraftPage>()
            for (uri in uris) {
                runCatching {
                    val file = repository.importImageUri(uri)
                    val detected = withContext(Dispatchers.Default) {
                        val bmp = DocumentEnhancer.loadOrientedBitmap(file, maxLongEdge = 900)
                        val q = if (bmp != null) {
                            val edge = DocumentEdgeDetector.detectFromBitmap(bmp)
                            bmp.recycle()
                            edge
                        } else {
                            DocumentQuad.fullFrame()
                        }
                        q
                    }
                    val autoOk = detected.confidence >= 0.35f && detected.isReasonable()
                    val finalQuad = if (autoOk) detected else DocumentQuad.fullFrame(inset = 0.04f)
                    imported.add(
                        DraftPage(
                            id = UUID.randomUUID().toString(),
                            originalPath = file.absolutePath,
                            quad = finalQuad,
                            filter = settings.value.defaultFilter,
                            rawSizeBytes = file.length(),
                            hasAutoDetectedQuad = autoOk,
                        ),
                    )
                }.onFailure {
                    _snackbarMessage.value = "Salah satu gambar gagal dibuka."
                }
            }
            _draft.update { state ->
                val newList = state.pages + imported
                state.copy(
                    pages = newList,
                    activePageIndex = if (imported.isNotEmpty()) newList.lastIndex else state.activePageIndex,
                    isBusy = false,
                    busyMessage = "",
                )
            }
            if (imported.isNotEmpty()) {
                onComplete()
            }
        }
    }

    /**
     * Imports JPEG pages already perspective-corrected and enhanced by Google ML Kit Document Scanner.
     * Uses full-frame quad (inset = 0f) and ORIGINAL filter so edges are never double-cropped.
     */
    fun importScannedDocumentUris(
        uris: List<Uri>,
        onComplete: () -> Unit,
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _draft.update {
                it.copy(
                    isBusy = true,
                    busyMessage = if (uris.size > 1) "Menyiapkan ${uris.size} halaman…" else "Menyiapkan halaman…",
                )
            }
            val imported = mutableListOf<DraftPage>()
            for (uri in uris) {
                runCatching {
                    val file = repository.importImageUri(uri)
                    imported.add(
                        DraftPage(
                            id = UUID.randomUUID().toString(),
                            originalPath = file.absolutePath,
                            quad = DocumentQuad.fullFrame(inset = 0f).copy(confidence = 1f),
                            filter = ScanFilter.ORIGINAL,
                            rawSizeBytes = file.length(),
                            hasAutoDetectedQuad = true,
                        ),
                    )
                }.onFailure {
                    _snackbarMessage.value = "Salah satu halaman gagal dimuat."
                }
            }
            _draft.update { state ->
                val newList = state.pages + imported
                state.copy(
                    pages = newList,
                    activePageIndex = if (imported.isNotEmpty()) newList.lastIndex else state.activePageIndex,
                    isBusy = false,
                    busyMessage = "",
                )
            }
            if (imported.isNotEmpty()) {
                onComplete()
            }
        }
    }

    fun updateActiveQuad(quad: DocumentQuad) {
        updateActivePage { it.copy(quad = quad) }
    }

    fun rotateActivePage() {
        updateActivePage { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    }

    fun autoDetectActivePage() {
        val page = _draft.value.activePage ?: return
        viewModelScope.launch {
            _draft.update { it.copy(isBusy = true, busyMessage = "Mencari tepi kertas…") }
            val detected = withContext(Dispatchers.Default) {
                val bmp = DocumentEnhancer.loadOrientedBitmap(File(page.originalPath), maxLongEdge = 900)
                if (bmp != null) {
                    val q = DocumentEdgeDetector.detectFromBitmap(bmp)
                    bmp.recycle()
                    q
                } else {
                    DocumentQuad.fullFrame()
                }
            }
            val found = detected.confidence >= 0.32f && detected.isReasonable()
            updateActivePage {
                it.copy(
                    quad = if (found) detected else DocumentQuad.fullFrame(inset = 0.04f),
                    hasAutoDetectedQuad = found,
                )
            }
            _draft.update { it.copy(isBusy = false, busyMessage = "") }
            _snackbarMessage.value = if (found) {
                "Tepi kertas terdeteksi otomatis."
            } else {
                "Tepi sulit terlihat. Geser sudut secara manual."
            }
        }
    }

    fun setFilter(filter: ScanFilter, applyToAll: Boolean) {
        _draft.update { state ->
            val updated = state.pages.mapIndexed { idx, p ->
                if (applyToAll || idx == state.activePageIndex) p.copy(filter = filter) else p
            }
            state.copy(pages = updated)
        }
    }

    fun setAdjustments(brightness: Float, contrast: Float, applyToAll: Boolean) {
        _draft.update { state ->
            val updated = state.pages.mapIndexed { idx, p ->
                if (applyToAll || idx == state.activePageIndex) {
                    p.copy(brightness = brightness, contrast = contrast)
                } else {
                    p
                }
            }
            state.copy(pages = updated)
        }
    }

    fun removePage(index: Int) {
        _draft.update { state ->
            if (index !in state.pages.indices) return@update state
            val updated = state.pages.toMutableList().apply { removeAt(index) }
            val newIdx = state.activePageIndex.coerceAtMost((updated.size - 1).coerceAtLeast(0))
            state.copy(pages = updated, activePageIndex = newIdx)
        }
    }

    fun exportPdf(
        title: String,
        folderName: String,
        docType: String,
        paperSize: PaperSize,
        quality: PdfQuality,
        saveCopyToDownloads: Boolean,
        onSaved: (ScannedDocument) -> Unit,
    ) {
        val currentPages = _draft.value.pages
        if (currentPages.isEmpty()) return
        val cleanFolder = folderName.trim()
        viewModelScope.launch {
            _draft.update {
                it.copy(
                    isBusy = true,
                    busyMessage = if (cleanFolder.isNotEmpty()) {
                        "Menyimpan ke folder $cleanFolder…"
                    } else {
                        "Mengoptimalkan & membuat PDF…"
                    },
                )
            }
            val result = runCatching {
                val doc = repository.saveDocumentFromDrafts(
                    title = title,
                    folderName = cleanFolder,
                    docType = docType,
                    pages = currentPages,
                    paperSize = paperSize,
                    quality = quality,
                    saveCopyToDownloads = saveCopyToDownloads,
                )
                if (cleanFolder.isNotEmpty()) {
                    preferences.setActiveFolder(cleanFolder)
                }
                doc
            }
            result.onSuccess { doc ->
                _draft.value = DraftSessionState()
                _pendingScanDocType.value = "karip"
                onSaved(doc)
            }.onFailure { err ->
                _draft.update { it.copy(isBusy = false, busyMessage = "") }
                _snackbarMessage.value = err.message ?: "Gagal menyimpan PDF."
            }
        }
    }

    fun renameDocument(id: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(id, newTitle)
            _snackbarMessage.value = "Nama dokumen diperbarui."
        }
    }

    fun deleteDocument(doc: ScannedDocument, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            _snackbarMessage.value = "Dokumen dihapus."
            onDeleted?.invoke()
        }
    }

    fun scheduleDownloadsSync() {
        downloadsSyncJob?.cancel()
        downloadsSyncJob = viewModelScope.launch {
            delay(450L)
            syncDeletedDeviceFiles(notifyIfRemoved = true)
        }
    }

    fun syncDeletedDeviceFiles(notifyIfRemoved: Boolean = false) {
        viewModelScope.launch {
            val removed = runCatching { repository.syncDeletedDeviceFiles() }.getOrDefault(0)
            if (removed > 0 && notifyIfRemoved) {
                _snackbarMessage.value = "$removed PDF yang dihapus dari HP telah dihapus dari Arsip."
            }
        }
    }

    fun saveToDownloads(doc: ScannedDocument) {
        viewModelScope.launch {
            val res = repository.saveToDownloads(doc)
            res.onSuccess { path ->
                _snackbarMessage.value = "Tersimpan di $path"
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal menyimpan ke folder Download."
            }
        }
    }

    fun setDefaultFilter(filter: ScanFilter) {
        viewModelScope.launch { preferences.setDefaultFilter(filter) }
    }

    fun setDefaultQuality(quality: PdfQuality) {
        viewModelScope.launch { preferences.setDefaultQuality(quality) }
    }

    fun setDefaultPaperSize(paperSize: PaperSize) {
        viewModelScope.launch { preferences.setDefaultPaperSize(paperSize) }
    }

    fun setAutoCapture(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoCapture(enabled) }
    }

    fun setAutoSaveToDownloads(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSaveToDownloads(enabled) }
    }

    fun setAdminWhatsApp(rawNumber: String) {
        viewModelScope.launch {
            preferences.setAdminWhatsApp(rawNumber)
            _snackbarMessage.value = if (rawNumber.isBlank()) {
                "Nomor WA Admin dikosongkan."
            } else {
                "Nomor WA Admin tersimpan."
            }
        }
    }

    private fun updateActivePage(transform: (DraftPage) -> DraftPage) {
        _draft.update { state ->
            val idx = state.activePageIndex
            if (idx !in state.pages.indices) return@update state
            val updated = state.pages.toMutableList()
            updated[idx] = transform(updated[idx])
            state.copy(pages = updated)
        }
    }

    class Factory(
        private val repository: ScanRepository,
        private val preferences: UserPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScannerViewModel(repository, preferences) as T
        }
    }
}
