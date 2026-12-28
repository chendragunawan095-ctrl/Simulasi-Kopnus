package com.example.form.ui.preview

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.form.data.FieldAdjustment
import com.example.form.data.PrinterCalibrationStore
import com.example.form.model.KopnusFormType
import com.example.form.model.PdfFontOption
import com.example.form.pdf.KopnusPdfEngine
import com.example.form.pdf.PdfPrintHelper
import com.example.form.ui.PdfGenState
import com.example.form.ui.components.CompactPdfFontSelector
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.PosOrange
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class FormPdfGroup(
    val formType: KopnusFormType,
    val pageIndices: List<Int>,
    val isLandscape: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    pdfState: PdfGenState,
    customerName: String,
    calibrationStore: PrinterCalibrationStore,
    selectedFont: PdfFontOption,
    onSelectFont: (PdfFontOption) -> Unit,
    onApplyCalibration: (formCode: String, xMm: Float, yMm: Float) -> Unit,
    onSavePageAdjustments: (pageKey: String, adjustments: Map<String, FieldAdjustment>) -> Unit,
    onExportLayoutBackup: (Uri) -> Unit,
    onImportLayoutBackup: (Uri) -> Unit,
    onRetryGenerate: () -> Unit,
    onMarkPrinted: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPreparingPrint by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportLayoutBackup(uri)
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLayoutBackup(uri)
    }

    var currentPageIdx by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingPage by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var showCalibrationSheet by remember { mutableStateOf(false) }
    var showFormListSheet by remember { mutableStateOf(false) }

    // Manual per-field position editor state
    var isEditPositionMode by remember { mutableStateOf(false) }
    var selectedElementKey by remember { mutableStateOf<String?>(null) }
    var editStepMm by remember { mutableFloatStateOf(0.2f) }
    var isZoomedEdit by remember { mutableStateOf(false) }
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler {
        if (isEditPositionMode) {
            isEditPositionMode = false
            isZoomedEdit = false
        } else {
            onNavigateBack()
        }
    }

    val bundle = (pdfState as? PdfGenState.Ready)?.bundle
    val totalPages = bundle?.pages?.size ?: 0
    val safePageIdx = currentPageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val activeMeta = bundle?.pages?.getOrNull(safePageIdx)
    val activePageKey = activeMeta?.pageKey.orEmpty()

    val formGroups = remember(bundle) {
        val pages = bundle?.pages ?: return@remember emptyList()
        val grouped = linkedMapOf<KopnusFormType, MutableList<Int>>()
        val landscapeMap = mutableMapOf<KopnusFormType, Boolean>()
        pages.forEachIndexed { idx, meta ->
            grouped.getOrPut(meta.formType) { mutableListOf() }.add(idx)
            landscapeMap[meta.formType] = (landscapeMap[meta.formType] ?: true) && meta.isLandscape
        }
        grouped.map { (type, indices) ->
            FormPdfGroup(
                formType = type,
                pageIndices = indices,
                isLandscape = landscapeMap[type] == true
            )
        }
    }
    val activeGroup = remember(formGroups, activeMeta) {
        activeMeta?.let { meta -> formGroups.firstOrNull { it.formType == meta.formType } }
    }

    val safeCustomerName = customerName.ifBlank { "NASABAH" }.uppercase()

    fun shareSingleForm(group: FormPdfGroup) {
        val srcFile = bundle?.file ?: return
        if (isPreparingPrint) return
        scope.launch {
            isPreparingPrint = true
            try {
                val singleFile = PdfPrintHelper.extractFormPdf(
                    context = context,
                    sourcePdf = srcFile,
                    pageIndices = group.pageIndices,
                    outFileName = "${group.formType.code}_$safeCustomerName"
                )
                if (singleFile != null) {
                    PdfPrintHelper.sharePdf(
                        context = context,
                        pdfFile = singleFile,
                        title = "${group.formType.shortTitle.uppercase()} - $safeCustomerName"
                    )
                } else {
                    Toast.makeText(context, "Gagal menyiapkan file PDF surat.", Toast.LENGTH_SHORT).show()
                }
            } finally {
                isPreparingPrint = false
            }
        }
    }

    fun printSingleForm(group: FormPdfGroup) {
        val srcFile = bundle?.file ?: return
        if (isPreparingPrint) return
        scope.launch {
            isPreparingPrint = true
            try {
                val singleFile = PdfPrintHelper.extractFormPdf(
                    context = context,
                    sourcePdf = srcFile,
                    pageIndices = group.pageIndices,
                    outFileName = "${group.formType.code}_$safeCustomerName"
                )
                if (singleFile != null) {
                    onMarkPrinted()
                    PdfPrintHelper.printA4Pdf(
                        context = context,
                        pdfFile = singleFile,
                        jobName = "${group.formType.code}_$safeCustomerName",
                        forceLandscape = group.isLandscape
                    )
                } else {
                    Toast.makeText(context, "Gagal menyiapkan surat untuk dicetak.", Toast.LENGTH_SHORT).show()
                }
            } finally {
                isPreparingPrint = false
            }
        }
    }

    fun printAllForms() {
        val srcFile = bundle?.file ?: return
        if (isPreparingPrint) return
        val allLandscape = bundle.pages.isNotEmpty() && bundle.pages.all { it.isLandscape }
        onMarkPrinted()
        scope.launch {
            isPreparingPrint = true
            val printFile = try {
                PdfPrintHelper.preparePrintPdf(context, srcFile, allLandscape)
            } finally {
                isPreparingPrint = false
            }
            PdfPrintHelper.printA4Pdf(
                context = context,
                pdfFile = printFile,
                jobName = "KOPNUSPOS_$safeCustomerName",
                forceLandscape = allLandscape
            )
        }
    }

    val initialAdjustments = remember(activePageKey, bundle) {
        if (activePageKey.isNotBlank()) calibrationStore.getPageAdjustments(activePageKey) else emptyMap()
    }
    var pendingAdjustments by remember(activePageKey, bundle) {
        mutableStateOf(initialAdjustments)
    }

    val hasUnsavedAdjustments = remember(initialAdjustments, pendingAdjustments) {
        val keys = initialAdjustments.keys + pendingAdjustments.keys
        keys.any { k ->
            val a = initialAdjustments[k] ?: FieldAdjustment()
            val b = pendingAdjustments[k] ?: FieldAdjustment()
            abs(a.dxN - b.dxN) > 0.0001f ||
                abs(a.dyN - b.dyN) > 0.0001f ||
                abs(a.sizeScale - b.sizeScale) > 0.005f ||
                abs(a.stepScale - b.stepScale) > 0.005f ||
                a.boldOverride != b.boldOverride ||
                a.italic != b.italic
        }
    }

    LaunchedEffect(activePageKey) {
        selectedElementKey = null
        isZoomedEdit = false
    }

    LaunchedEffect(bundle, safePageIdx) {
        val file = bundle?.file ?: return@LaunchedEffect
        isRenderingPage = true
        scale = 1f; panX = 0f; panY = 0f
        previewBitmap = KopnusPdfEngine.renderPreviewPage(file, safePageIdx, targetWidthPx = 1680)
        isRenderingPage = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEditPositionMode) "Atur Posisi Manual" else "Pratinjau A4 Siap Cetak",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (activeMeta != null) {
                            Text(
                                text = "${activeMeta.formType.shortTitle} (Hal ${activeMeta.formPageNumber}) • ${safePageIdx + 1}/$totalPages",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isEditPositionMode) {
                                isEditPositionMode = false
                                isZoomedEdit = false
                            } else {
                                onNavigateBack()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (activeMeta != null) {
                        if (!isEditPositionMode && formGroups.isNotEmpty()) {
                            IconButton(
                                onClick = { showFormListSheet = true },
                                modifier = Modifier.testTag("open_form_list_sheet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.List,
                                    contentDescription = "Daftar surat untuk cetak satu per satu"
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                isEditPositionMode = !isEditPositionMode
                                scale = 1f; panX = 0f; panY = 0f
                                if (!isEditPositionMode) {
                                    isZoomedEdit = false
                                }
                            },
                            colors = if (isEditPositionMode) {
                                IconButtonDefaults.iconButtonColors(
                                    containerColor = PosOrange,
                                    contentColor = Color.White
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                            },
                            modifier = Modifier.testTag("toggle_position_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = "Atur posisi manual teks dan angka kotak"
                            )
                        }
                        IconButton(
                            onClick = { showCalibrationSheet = true },
                            modifier = Modifier.testTag("calibrate_offset_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Geser halus seluruh halaman & font")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KopnusNavy,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            if (bundle != null) {
                if (isEditPositionMode && activeMeta != null) {
                    PdfPositionControlPanel(
                        elements = activeMeta.elements,
                        selectedKey = selectedElementKey,
                        pendingAdjustments = pendingAdjustments,
                        isLandscape = activeMeta.isLandscape,
                        stepMm = editStepMm,
                        isZoomedEdit = isZoomedEdit,
                        hasUnsavedChanges = hasUnsavedAdjustments,
                        onSelectElement = { key ->
                            selectedElementKey = key
                            isZoomedEdit = true
                        },
                        onToggleStepMm = { editStepMm = if (editStepMm <= 0.3f) 1.0f else 0.2f },
                        onToggleZoomEdit = { isZoomedEdit = !isZoomedEdit },
                        onUpdateAdjustment = { key, adj ->
                            pendingAdjustments = pendingAdjustments.toMutableMap().apply {
                                if (adj.isDefault()) remove(key) else put(key, adj)
                            }
                        },
                        onResetElement = { key ->
                            val defaultAdj = calibrationStore.getDefaultPageAdjustments(activePageKey)[key]
                            pendingAdjustments = pendingAdjustments.toMutableMap().apply {
                                if (defaultAdj != null) put(key, defaultAdj) else remove(key)
                            }
                        },
                        onResetPage = {
                            pendingAdjustments = calibrationStore.getDefaultPageAdjustments(activePageKey)
                        },
                        onSaveAndApply = {
                            onSavePageAdjustments(activeMeta.pageKey, pendingAdjustments)
                        },
                        onExportBackup = {
                            exportBackupLauncher.launch("kopnusform_posisi_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                        },
                        onExitEditMode = {
                            isEditPositionMode = false
                            isZoomedEdit = false
                        }
                    )
                } else {
                    Surface(
                        tonalElevation = 4.dp,
                        shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeGroup != null) {
                                val countLabel = activeGroup.pageIndices.size
                                val orientLabel = if (activeGroup.isLandscape) " • Landscape" else ""
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Surat aktif: ${activeGroup.formType.shortTitle} ($countLabel hal$orientLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (formGroups.size > 1) {
                                        TextButton(
                                            onClick = { showFormListSheet = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("open_form_list_link")
                                        ) {
                                            Text(
                                                text = "Pilih Surat (${formGroups.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PosOrange
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        enabled = !isPreparingPrint,
                                        onClick = { shareSingleForm(activeGroup) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("share_active_form_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (activeGroup.isLandscape) "SHARE TTU" else "SHARE SURAT",
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        enabled = !isPreparingPrint,
                                        onClick = { printSingleForm(activeGroup) },
                                        colors = ButtonDefaults.buttonColors(containerColor = KopnusNavy, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(48.dp)
                                            .testTag("print_active_form_button")
                                    ) {
                                        if (isPreparingPrint) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isPreparingPrint) "MENYIAPKAN…"
                                            else if (activeGroup.isLandscape) "CETAK TTU LANDSCAPE"
                                            else "CETAK SURAT ($countLabel HAL)",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (formGroups.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        enabled = !isPreparingPrint,
                                        onClick = {
                                            PdfPrintHelper.sharePdf(
                                                context,
                                                bundle.file,
                                                "FORMULIR KOPNUSPOS - $safeCustomerName"
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("share_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("BAGIKAN SEMUA", maxLines = 1)
                                    }

                                    Button(
                                        enabled = !isPreparingPrint,
                                        onClick = { printAllForms() },
                                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(48.dp)
                                            .testTag("print_all_a4_button")
                                    ) {
                                        if (isPreparingPrint) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isPreparingPrint) "MENYIAPKAN…" else "CETAK SEMUA ($totalPages HAL)",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF313A45))
        ) {
            when (pdfState) {
                PdfGenState.Idle, PdfGenState.Generating -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PosOrange)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Menyusun seluruh formulir PDF A4…",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is PdfGenState.Error -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = pdfState.message,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onRetryGenerate) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
                is PdfGenState.Ready -> {
                    // Page jump chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF232B34))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pdfState.bundle.pages.forEachIndexed { idx, meta ->
                            val isSel = idx == safePageIdx
                            FilterChip(
                                selected = isSel,
                                onClick = { currentPageIdx = idx },
                                label = {
                                    Text(
                                        text = "${idx + 1}. ${meta.formType.shortTitle.take(14)}" + if (meta.formType.pageCount > 1) " p${meta.formPageNumber}" else "",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PosOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Pinch-to-zoom A4 Canvas (auto-zooms onto selected element in Edit Position Mode)
                    val selectedElForZoom = activeMeta?.elements?.firstOrNull { it.key == selectedElementKey }
                    val activeFocus = isEditPositionMode && isZoomedEdit && selectedElForZoom != null
                    val targetEditScale = if (activeFocus && selectedElForZoom != null) {
                        computeFocusZoom(selectedElForZoom)
                    } else {
                        1f
                    }
                    // Anchor camera to the printed element coordinates so nudges/drags visibly move the mark
                    // across the steady PDF background lines in real time.
                    val targetEditPanX = if (activeFocus && selectedElForZoom != null) {
                        val cxN = (selectedElForZoom.leftN + selectedElForZoom.rightN) / 2f
                        (0.5f - cxN) * surfaceSize.width * targetEditScale
                    } else 0f
                    val targetEditPanY = if (activeFocus && selectedElForZoom != null) {
                        val cyN = (selectedElForZoom.topN + selectedElForZoom.bottomN) / 2f
                        (0.5f - cyN) * surfaceSize.height * targetEditScale
                    } else 0f

                    val animEditScale by animateFloatAsState(
                        targetValue = targetEditScale,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
                        label = "editScale"
                    )
                    val animEditPanX by animateFloatAsState(
                        targetValue = targetEditPanX,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
                        label = "editPanX"
                    )
                    val animEditPanY by animateFloatAsState(
                        targetValue = targetEditPanY,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
                        label = "editPanY"
                    )

                    val effectiveScale = if (isEditPositionMode) animEditScale else scale
                    val effectivePanX = if (isEditPositionMode) animEditPanX else panX
                    val effectivePanY = if (isEditPositionMode) animEditPanY else panY

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .padding(if (activeFocus) 2.dp else 10.dp)
                            .pointerInput(isEditPositionMode) {
                                if (!isEditPositionMode) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (scale * zoom).coerceIn(1f, 4f)
                                        scale = newScale
                                        if (newScale > 1f) {
                                            panX += pan.x
                                            panY += pan.y
                                        } else {
                                            panX = 0f; panY = 0f
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            val ratio = if (activeMeta?.isLandscape == true) 842f / 595f else 595f / 842f
                            Surface(
                                shadowElevation = 10.dp,
                                shape = RoundedCornerShape(4.dp),
                                color = Color.White,
                                modifier = Modifier
                                    .graphicsLayer(
                                        scaleX = effectiveScale,
                                        scaleY = effectiveScale,
                                        translationX = effectivePanX,
                                        translationY = effectivePanY
                                    )
                                    .aspectRatio(ratio)
                                    .fillMaxWidth()
                                    .onSizeChanged { surfaceSize = it }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Pratinjau halaman ${safePageIdx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isEditPositionMode && activeMeta != null) {
                                        PdfElementsOverlay(
                                            elements = activeMeta.elements,
                                            selectedKey = selectedElementKey,
                                            initialAdjustments = initialAdjustments,
                                            pendingAdjustments = pendingAdjustments,
                                            onSelectElement = { key ->
                                                selectedElementKey = key
                                                isZoomedEdit = true
                                            },
                                            onUpdateAdjustment = { key, adj ->
                                                pendingAdjustments = pendingAdjustments.toMutableMap().apply {
                                                    if (adj.isDefault()) remove(key) else put(key, adj)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Compact floating pill while auto-zoomed so user can peek at the full page in 1 tap
                        if (activeFocus) {
                            val zoomLabel = ((targetEditScale * 10f).roundToInt() / 10f)
                            Surface(
                                onClick = { isZoomedEdit = false },
                                color = KopnusNavy.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(999.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("floating_zoom_out_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomOut,
                                        contentDescription = "Lihat halaman penuh",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Zoom ${zoomLabel}× • Penuh",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        if (isRenderingPage) {
                            CircularProgressIndicator(color = PosOrange)
                        }
                    }

                    // Prev/Next page bar + prominent per-field Atur Posisi pill (hidden in edit mode to maximize zoom viewport)
                    if (!isEditPositionMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF232B34))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (safePageIdx > 0) currentPageIdx = safePageIdx - 1 },
                                    enabled = safePageIdx > 0
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Halaman sebelumnya", tint = Color.White)
                                }
                                Surface(
                                    onClick = {
                                        isEditPositionMode = true
                                        scale = 1f; panX = 0f; panY = 0f
                                    },
                                    color = Color(0xFF394656),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("bar_toggle_position_edit_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenWith,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Atur Posisi per Kolom (${safePageIdx + 1}/$totalPages)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { if (safePageIdx < totalPages - 1) currentPageIdx = safePageIdx + 1 },
                                    enabled = safePageIdx < totalPages - 1
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Halaman berikutnya", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormListSheet && bundle != null) {
        ModalBottomSheet(onDismissRequest = { showFormListSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Daftar Surat (${formGroups.size} surat • $totalPages hal)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cetak atau bagikan satu per satu per surat, atau cetak seluruh paket sekaligus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(formGroups, key = { _, g -> g.formType.code }) { idx, group ->
                        val isCurrent = activeGroup?.formType == group.formType
                        val firstPage = group.pageIndices.first() + 1
                        val lastPage = group.pageIndices.last() + 1
                        val rangeLabel = if (firstPage == lastPage) "Hal $firstPage" else "Hal $firstPage–$lastPage"
                        val orientLabel = if (group.isLandscape) "Landscape A4" else "Portrait A4"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) PosOrange else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) PosOrange else KopnusNavy)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = group.formType.shortTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${group.pageIndices.size} hal • $rangeLabel • $orientLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        currentPageIdx = group.pageIndices.first()
                                        showFormListSheet = false
                                    },
                                    modifier = Modifier.testTag("view_form_${group.formType.code.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = "Lihat ${group.formType.shortTitle}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    enabled = !isPreparingPrint,
                                    onClick = {
                                        showFormListSheet = false
                                        shareSingleForm(group)
                                    },
                                    modifier = Modifier.testTag("share_form_${group.formType.code.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Bagikan ${group.formType.shortTitle}",
                                        tint = KopnusNavy
                                    )
                                }
                                IconButton(
                                    enabled = !isPreparingPrint,
                                    onClick = {
                                        showFormListSheet = false
                                        printSingleForm(group)
                                    },
                                    modifier = Modifier.testTag("print_form_${group.formType.code.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Print,
                                        contentDescription = "Cetak ${group.formType.shortTitle}",
                                        tint = PosOrange
                                    )
                                }
                            }
                        }
                    }
                }
                if (formGroups.size > 1) {
                    Button(
                        enabled = !isPreparingPrint,
                        onClick = {
                            showFormListSheet = false
                            printAllForms()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_print_all_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CETAK SEMUA ($totalPages HAL)", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showCalibrationSheet && activeMeta != null) {
        val formCode = activeMeta.formType.code
        var xMm by remember(formCode) { mutableFloatStateOf(calibrationStore.getOffsetXMm(formCode)) }
        var yMm by remember(formCode) { mutableFloatStateOf(calibrationStore.getOffsetYMm(formCode)) }

        ModalBottomSheet(onDismissRequest = { showCalibrationSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Kalibrasi Seluruh Halaman — ${activeMeta.formType.shortTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Slider di bawah menggeser SEMUA isian halaman ini sekaligus (untuk kalibrasi printer). Jika hanya satu kolom yang meleset (misal salah satu Kode Pos), gunakan mode Atur Posisi Satu per Satu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        showCalibrationSheet = false
                        isEditPositionMode = true
                        scale = 1f; panX = 0f; panY = 0f
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.OpenWith, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Atur Posisi Satu per Satu (Lingkari & Geser)", fontWeight = FontWeight.SemiBold)
                }

                CompactPdfFontSelector(
                    selectedFont = selectedFont,
                    onSelectFont = { font ->
                        onSelectFont(font)
                    }
                )

                Text("Geser Kiri / Kanan (X): ${(xMm * 10).roundToInt() / 10f} mm", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelLarge)
                Slider(value = xMm, onValueChange = { xMm = it }, valueRange = -10f..10f)

                Text("Geser Atas / Bawah (Y): ${(yMm * 10).roundToInt() / 10f} mm", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelLarge)
                Slider(value = yMm, onValueChange = { yMm = it }, valueRange = -10f..10f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { xMm = 0f; yMm = 0f }) {
                        Text("Reset 0 mm")
                    }
                    Button(
                        onClick = {
                            showCalibrationSheet = false
                            onApplyCalibration(formCode, xMm, yMm)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange)
                    ) {
                        Text("Terapkan & Render Ulang")
                    }
                }
            }
        }
    }
}
