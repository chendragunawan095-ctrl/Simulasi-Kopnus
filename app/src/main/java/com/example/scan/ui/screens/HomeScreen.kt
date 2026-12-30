package com.example.scan.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import com.example.scan.ui.ChecklistDocItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.scan.data.ScannedDocument
import com.example.scan.scanner.FormatUtils
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.SortOption
import com.example.scan.ui.LibraryUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LibraryUiState,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectFolderFilter: (String?) -> Unit,
    onSetActiveFolder: (String) -> Unit,
    onSendToWhatsAppAdmin: (List<ScannedDocument>, String) -> Unit,
    onStartScan: () -> Unit,
    onOpenIdCardMerge: () -> Unit,
    onChecklistItemClick: (ChecklistDocItem) -> Unit,
    onImportGallery: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onOpenDocument: (ScannedDocument) -> Unit,
    onShareDocument: (ScannedDocument) -> Unit,
    onShareMultiple: (List<ScannedDocument>) -> Unit,
    onDownloadDocument: (ScannedDocument) -> Unit,
    onRenameDocument: (ScannedDocument, String) -> Unit,
    onDeleteDocument: (ScannedDocument) -> Unit,
    onExitScan: (() -> Unit)? = null,
) {
    var pendingRename by remember { mutableStateOf<ScannedDocument?>(null) }
    var pendingDelete by remember { mutableStateOf<ScannedDocument?>(null) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val selectedDocs = remember(uiState.documents, selectedIds) {
        uiState.documents.filter { it.id in selectedIds }
    }
    val selectedTotalBytes = remember(selectedDocs) {
        selectedDocs.sumOf { it.pdfSizeBytes }
    }
    val allVisibleSelected = uiState.documents.isNotEmpty() && selectedDocs.size == uiState.documents.size
    val totalSavingsPercent = remember(uiState.totalRawBytes, uiState.totalPdfBytes) {
        FormatUtils.savingsPercent(uiState.totalRawBytes, uiState.totalPdfBytes)
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedIds = emptySet()
    }

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun enterSelectionWith(id: String) {
        isSelectionMode = true
        selectedIds = selectedIds + id
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }
    if (!isSelectionMode && onExitScan != null) {
        BackHandler {
            onExitScan()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            when {
                isSelectionMode -> {
                    SelectionActionBottomBar(
                        selectedCount = selectedDocs.size,
                        onShareClick = {
                            if (selectedDocs.isNotEmpty()) {
                                onShareMultiple(selectedDocs)
                            }
                        },
                        onSendWhatsAppClick = {
                            if (selectedDocs.isNotEmpty()) {
                                val label = uiState.selectedFolderFilter ?: uiState.activeFolderName
                                onSendToWhatsAppAdmin(selectedDocs, label)
                                exitSelectionMode()
                            }
                        },
                    )
                }

                uiState.allDocumentsCount > 0 -> {
                    HomeBottomActionDock(
                        onStartScan = onStartScan,
                        onImportGallery = onImportGallery,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            // Full-bleed edge-to-edge Kopnuspos Navy & Orange Corporate Hero
            KopnusCorporateHeroHeader(
                isSelectionMode = isSelectionMode,
                selectedCount = selectedDocs.size,
                selectedTotalBytes = selectedTotalBytes,
                allVisibleSelected = allVisibleSelected,
                totalDocumentsCount = uiState.allDocumentsCount,
                totalPdfBytes = uiState.totalPdfBytes,
                savedPercent = totalSavingsPercent,
                onOpenSettings = onOpenSettings,
                onCloseSelection = { exitSelectionMode() },
                onToggleSelectAll = {
                    selectedIds = if (allVisibleSelected) {
                        emptySet()
                    } else {
                        uiState.documents.map { it.id }.toSet()
                    }
                },
                onExitScan = onExitScan,
            )

            // Centered fully-scrollable body (responsive up to 720.dp on tablets)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 28.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("home_archive_scroll"),
                ) {
                    if (!isSelectionMode) {
                        item(
                            key = "header_folder_hub",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            FloatingFolderActionHub(
                                activeFolderName = uiState.activeFolderName,
                                documentsCount = uiState.documents.size,
                                onOpenFolderDialog = { showFolderDialog = true },
                                onStartScan = onStartScan,
                                onOpenIdCardMerge = onOpenIdCardMerge,
                                onQuickSendWhatsApp = {
                                    val label = uiState.selectedFolderFilter ?: uiState.activeFolderName
                                    onSendToWhatsAppAdmin(uiState.documents, label)
                                },
                                onEnterSelectionMode = {
                                    isSelectionMode = true
                                    selectedIds = emptySet()
                                },
                            )
                        }
                        if (uiState.checklistFolderName.isNotBlank() && uiState.checklistItems.isNotEmpty()) {
                            item(
                                key = "header_checklist",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                FolderChecklistCard(
                                    folderName = uiState.checklistFolderName,
                                    items = uiState.checklistItems,
                                    onItemClick = onChecklistItemClick,
                                )
                            }
                        }
                    }

                    // Folder Filter Chips
                    if (uiState.folders.isNotEmpty()) {
                        item(
                            key = "header_folder_chips",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                item {
                                    FilterChip(
                                        selected = uiState.selectedFolderFilter == null,
                                        onClick = { onSelectFolderFilter(null) },
                                        label = {
                                            Text(
                                                text = "Semua (${uiState.allDocumentsCount})",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = uiState.selectedFolderFilter == null,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    )
                                }
                                items(uiState.folders, key = { it.name }) { folder ->
                                    val selected = uiState.selectedFolderFilter.equals(folder.name, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectFolderFilter(if (selected) null else folder.name) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.secondary
                                                },
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "${folder.name} (${folder.docCount})",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier.testTag("folder_chip_${folder.name}"),
                                    )
                                }
                            }
                        }
                    }

                    // Search + Arsip PDF Section Header + Sort Chips
                    if (uiState.allDocumentsCount > 0 || uiState.searchQuery.isNotBlank()) {
                        item(
                            key = "header_search_and_toolbar",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.search_documents_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchChange("") }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Hapus pencarian",
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_search_input"),
                                )

                                // Fixed Arsip PDF title row (never clipped by horizontal scroll)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "Arsip PDF (${uiState.documents.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (uiState.unsentCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                            ) {
                                                Text(
                                                    text = "Belum kirim (${uiState.unsentCount})",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = onToggleViewMode,
                                        modifier = Modifier.testTag("home_toggle_layout_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isGridView) {
                                                Icons.AutoMirrored.Rounded.ViewList
                                            } else {
                                                Icons.Rounded.GridView
                                            },
                                            contentDescription = if (uiState.isGridView) "Tampilan daftar" else "Tampilan kotak",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }

                                // Horizontally scrollable sort chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SortOption.entries.forEach { option ->
                                        val selected = option == uiState.sortOption
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSortChange(option) },
                                            label = {
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = MaterialTheme.typography.bodySmall.fontFamily,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Content Area
                    when {
                        uiState.allDocumentsCount == 0 && uiState.searchQuery.isBlank() -> {
                            item(
                                key = "empty_library",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                CorporateEmptyLibraryView(
                                    onStartScan = onStartScan,
                                    onImportGallery = onImportGallery,
                                    enableScroll = false,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        uiState.documents.isEmpty() -> {
                            item(
                                key = "empty_search",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(64.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (uiState.selectedFolderFilter != null) {
                                                        Icons.Rounded.Folder
                                                    } else {
                                                        Icons.Rounded.Search
                                                    },
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(30.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = if (uiState.selectedFolderFilter != null) {
                                                "Folder ${uiState.selectedFolderFilter} masih kosong"
                                            } else {
                                                stringResource(R.string.empty_search_title)
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (uiState.selectedFolderFilter != null) {
                                                "Tekan Scan Dokumen untuk menyimpan berkas ke folder ini."
                                            } else {
                                                stringResource(R.string.empty_search_subtitle)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }

                        uiState.isGridView -> {
                            items(uiState.documents, key = { it.id }) { doc ->
                                val isSelected = doc.id in selectedIds
                                DocumentGridCard(
                                    doc = doc,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = { onOpenDocument(doc) },
                                    onToggleSelect = { toggleSelection(doc.id) },
                                    onLongPress = { enterSelectionWith(doc.id) },
                                    onShare = { onShareDocument(doc) },
                                    onDownload = { onDownloadDocument(doc) },
                                    onRename = { pendingRename = doc },
                                    onDelete = { pendingDelete = doc },
                                )
                            }
                        }

                        else -> {
                            items(
                                items = uiState.documents,
                                key = { it.id },
                                span = { GridItemSpan(maxLineSpan) },
                            ) { doc ->
                                val isSelected = doc.id in selectedIds
                                DocumentListRow(
                                    doc = doc,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = { onOpenDocument(doc) },
                                    onToggleSelect = { toggleSelection(doc.id) },
                                    onLongPress = { enterSelectionWith(doc.id) },
                                    onShare = { onShareDocument(doc) },
                                    onDownload = { onDownloadDocument(doc) },
                                    onRename = { pendingRename = doc },
                                    onDelete = { pendingDelete = doc },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFolderDialog) {
        ActiveFolderDialog(
            currentFolder = uiState.activeFolderName,
            existingFolders = uiState.folders.map { it.name },
            onDismiss = { showFolderDialog = false },
            onConfirm = { newFolder ->
                onSetActiveFolder(newFolder)
                showFolderDialog = false
            },
        )
    }

    pendingRename?.let { doc ->
        RenameDocumentDialog(
            initialName = doc.title,
            onDismiss = { pendingRename = null },
            onConfirm = { newTitle ->
                onRenameDocument(doc, newTitle)
                pendingRename = null
            },
        )
    }

    pendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.scan_delete_confirm_title)) },
            text = { Text("${doc.title}.pdf — ${stringResource(R.string.delete_confirm_body)}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(doc)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ActiveFolderDialog(
    currentFolder: String,
    existingFolders: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember(currentFolder) { mutableStateOf(currentFolder) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Folder Nama Orang",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Semua hasil scan akan masuk ke folder ini dan diberi awalan nama tersebut (mis. Kusyono-karip.pdf).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Nama orang / folder") },
                    placeholder = { Text("Contoh: Kusyono") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input"),
                )
                if (existingFolders.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(existingFolders) { name ->
                            FilterChip(
                                selected = text.equals(name, ignoreCase = true),
                                onClick = { text = name },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.trim()) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag("folder_confirm_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentGridCard(
    doc: ScannedDocument,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val savings = FormatUtils.savingsPercent(doc.rawSizeBytes, doc.pdfSizeBytes)
    val cardShape = RoundedCornerShape(18.dp)

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 2.dp),
        modifier = Modifier
            .clip(cardShape)
            .combinedClickable(
                onClick = { if (isSelectionMode) onToggleSelect() else onClick() },
                onLongClick = { if (isSelectionMode) onToggleSelect() else onLongPress() },
            )
            .testTag("doc_card_${doc.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = File(doc.thumbnailPath),
                    contentDescription = doc.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                    )
                }
                if (isSelectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            Color.Black.copy(alpha = 0.42f)
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSelected) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = if (isSelected) "Terpilih" else "Belum dipilih",
                                tint = if (isSelected) MaterialTheme.colorScheme.secondary else Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                } else if (doc.docType.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = doc.docType.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }

                // Page count badge + Sent indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC071B36),
                    ) {
                        Text(
                            text = "${doc.pageCount} hal",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    if (doc.sentToWaAt > 0L) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xE61F8E5A),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = "Sudah terkirim ke WA Admin",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "Terkirim",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
                if (savings > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "-$savings%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            // Corporate top-edge thin separator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${FormatUtils.formatBytes(doc.pdfSizeBytes)} • ${PaperSize.fromId(doc.paperSizeId).label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isSelectionMode) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("doc_delete_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Hapus dokumen",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("doc_menu_${doc.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Menu dokumen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DocumentMenu(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onShare = onShare,
                            onDownload = onDownload,
                            onRename = onRename,
                            onDelete = onDelete,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentListRow(
    doc: ScannedDocument,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val savings = FormatUtils.savingsPercent(doc.rawSizeBytes, doc.pdfSizeBytes)
    val rowShape = RoundedCornerShape(16.dp)

    Surface(
        shape = rowShape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
        shadowElevation = if (isSelected) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .combinedClickable(
                onClick = { if (isSelectionMode) onToggleSelect() else onClick() },
                onLongClick = { if (isSelectionMode) onToggleSelect() else onLongPress() },
            )
            .testTag("doc_row_${doc.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Signature corporate left vertical stripe (Navy / Orange when selected)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isSelectionMode) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = if (isSelected) "Terpilih" else "Belum dipilih",
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(26.dp),
                        )
                    }
                    AsyncImage(
                        model = File(doc.thumbnailPath),
                        contentDescription = doc.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 54.dp, height = 70.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                if (doc.folderName.isNotBlank()) {
                                    append(doc.folderName)
                                    append(" • ")
                                }
                                append(FormatUtils.formatDateId(doc.createdAt))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = FormatUtils.formatBytes(doc.pdfSizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Text(
                                text = "${doc.pageCount} hal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (savings > 0) {
                                Text(
                                    text = "-$savings%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            if (doc.sentToWaAt > 0L) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF1F8E5A).copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = "Terkirim WA Admin",
                                            tint = Color(0xFF1F8E5A),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = "Terkirim",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color(0xFF1F8E5A),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isSelectionMode) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = onShare,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("doc_share_${doc.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.action_share_pdf),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Bagikan",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                )
                            }
                            TextButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("doc_delete_${doc.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Hapus dokumen",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.action_delete),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("doc_menu_${doc.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Menu dokumen",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DocumentMenu(
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false },
                                onShare = onShare,
                                onDownload = onDownload,
                                onRename = onRename,
                                onDelete = onDelete,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_share_pdf)) },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
            onClick = { onDismiss(); onShare() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_download_pdf)) },
            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
            onClick = { onDismiss(); onDownload() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_rename)) },
            leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
            onClick = { onDismiss(); onRename() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            onClick = { onDismiss(); onDelete() },
        )
    }
}

@Composable
fun RenameDocumentDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.rename_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.export_doc_name_label)) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
