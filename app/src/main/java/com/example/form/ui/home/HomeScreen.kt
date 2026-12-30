package com.example.form.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.form.model.ApplicationStatus
import com.example.form.model.BranchDefaults
import com.example.form.model.FormKeys
import com.example.form.model.LoanApplicationDoc
import com.example.form.ui.AppsUiState
import com.example.form.ui.theme.AmberContainer
import com.example.form.ui.theme.AmberDraft
import com.example.form.ui.theme.EmeraldContainer
import com.example.form.ui.theme.EmeraldReady
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyDark
import com.example.form.ui.theme.KopnusNavyMid
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeBright
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark
import com.example.form.util.IndoFormat

@Composable
fun HomeScreen(
    appsState: AppsUiState,
    branchDefaults: BranchDefaults,
    onCreateNew: () -> Unit,
    onOpenEdit: (LoanApplicationDoc) -> Unit,
    onPreviewPrint: (LoanApplicationDoc) -> Unit,
    onDuplicate: (LoanApplicationDoc) -> Unit,
    onDelete: (String) -> Unit,
    onExportToUri: (Uri, List<LoanApplicationDoc>) -> Unit = { _, _ -> },
    onShareExport: (List<LoanApplicationDoc>, String) -> Unit = { _, _ -> },
    onImportFromUri: (Uri) -> Unit = {},
    onOpenSettings: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ApplicationStatus?>(null) }
    var pendingDelete by remember { mutableStateOf<LoanApplicationDoc?>(null) }
    var pendingExportDocs by remember { mutableStateOf<List<LoanApplicationDoc>?>(null) }
    var pendingExportName by remember { mutableStateOf("KopnusLaporan.json") }

    val saveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val docs = pendingExportDocs
        if (uri != null && !docs.isNullOrEmpty()) {
            onExportToUri(uri, docs)
        }
        pendingExportDocs = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFromUri(uri)
        }
    }

    fun startExportDialog(docs: List<LoanApplicationDoc>) {
        if (docs.isEmpty()) return
        val fileName = if (docs.size == 1) {
            val d = docs.first()
            val safeName = d.customerName.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').take(28).ifBlank { "NASABAH" }
            val safeNopen = d.nopen.replace(Regex("[^A-Z0-9]+"), "").take(18)
            if (safeNopen.isNotBlank()) "KopnusLaporan_${safeName}_${safeNopen}.json" else "KopnusLaporan_${safeName}.json"
        } else {
            "KopnusLaporan_SEMUA_${docs.size}_BERKAS.json"
        }
        pendingExportName = fileName
        pendingExportDocs = docs
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                containerColor = PosOrange,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Pengajuan Baru", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("new_application_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Elegant Gradient Navy Hero Header with subtle warm Orange glow arc
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(KopnusNavyDark, KopnusNavy, KopnusNavyMid)
                        )
                    )
                    .drawBehind {
                        // Subtle glowing orange aura at top-right corner
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    PosOrange.copy(alpha = 0.32f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.12f),
                                radius = size.width * 0.58f
                            ),
                            radius = size.width * 0.58f,
                            center = Offset(size.width * 0.92f, size.height * 0.12f)
                        )
                        // Thin vibrant orange bottom ribbon accent
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(PosOrange, PosOrangeBright, Color.Transparent)
                            ),
                            topLeft = Offset(0f, size.height - 4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(size.width, 4.dp.toPx())
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.kopnuspos_app_logo),
                                contentDescription = "Logo KopnusForm",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KopnusForm",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Cabang ${branchDefaults.namaCabang.ifBlank { "Kopnuspos" }} • 100% Offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = PosOrange.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, PosOrangeBright.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "14 Form A4",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD8BA),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (onOpenSettings != null) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .testTag("form_home_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Pengaturan Formulir & Printer",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Summary KPI glass cards
                    val allItems = (appsState as? AppsUiState.Success)?.items.orEmpty()
                    val drafts = allItems.count { it.parsedStatus == ApplicationStatus.DRAFT }
                    val ready = allItems.count { it.parsedStatus == ApplicationStatus.READY }
                    val printed = allItems.count { it.parsedStatus == ApplicationStatus.PRINTED }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryChip("Total Berkas", allItems.size.toString(), Color.White, Modifier.weight(1f))
                        SummaryChip("Draf", drafts.toString(), PosOrangeBright, Modifier.weight(1f))
                        SummaryChip("Siap / Cetak", (ready + printed).toString(), Color(0xFF6EE7B7), Modifier.weight(1f))
                    }
                }
            }

            // Search & Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    OutlinedTextField(
                        value = searchQuery.uppercase(),
                        onValueChange = { searchQuery = it.uppercase() },
                        placeholder = { Text("CARI NAMA NASABAH, NIK, ATAU NOPEN…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = KopnusNavy) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PosOrange,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input")
                    )
                }

                val allItemsForExport = (appsState as? AppsUiState.Success)?.items.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { startExportDialog(allItemsForExport) },
                        enabled = allItemsForExport.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (allItemsForExport.isNotEmpty()) KopnusNavy.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_all_reports_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Export Semua Laporan",
                            tint = if (allItemsForExport.isNotEmpty()) KopnusNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "EXPORT (${allItemsForExport.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (allItemsForExport.isNotEmpty()) KopnusNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KopnusNavy,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Import dan Baca Laporan",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "IMPORT & BACA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KopnusNavy,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = PosOrangeBright
                    )
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Semua") },
                        shape = RoundedCornerShape(999.dp),
                        colors = chipColors
                    )
                    ApplicationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.label) },
                            shape = RoundedCornerShape(999.dp),
                            colors = chipColors
                        )
                    }
                }
            }

            // List Content
            when (appsState) {
                AppsUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PosOrange)
                    }
                }
                is AppsUiState.Error -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is AppsUiState.Success -> {
                    val filtered = remember(appsState.items, searchQuery, statusFilter) {
                        appsState.items.filter { item ->
                            val matchesStatus = statusFilter == null || item.parsedStatus == statusFilter
                            val q = searchQuery.trim().lowercase()
                            val matchesQuery = q.isEmpty() ||
                                item.customerName.lowercase().contains(q) ||
                                item.nik.lowercase().contains(q) ||
                                item.nopen.lowercase().contains(q)
                            matchesStatus && matchesQuery
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            isFiltered = appsState.items.isNotEmpty(),
                            onCreateNew = onCreateNew
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.id }) { doc ->
                                LoanApplicationCard(
                                    doc = doc,
                                    onEdit = { onOpenEdit(doc) },
                                    onPrint = { onPreviewPrint(doc) },
                                    onDuplicate = { onDuplicate(doc) },
                                    onExport = { startExportDialog(listOf(doc)) },
                                    onDelete = { pendingDelete = doc }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingExportDocs?.let { docs ->
        val label = if (docs.size == 1) {
            docs.first().customerName.uppercase()
        } else {
            "${docs.size} BERKAS LAPORAN"
        }
        AlertDialog(
            onDismissRequest = { pendingExportDocs = null },
            icon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = PosOrange) },
            title = { Text("EXPORT LAPORAN (.JSON)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pilih cara menyimpan atau mengirim $label. File ini bisa di-import kembali kapan saja dan otomatis membuka laporannya.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = { saveExportLauncher.launch(pendingExportName) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KopnusNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("SIMPAN KE HP (.JSON)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val name = pendingExportName
                            pendingExportDocs = null
                            onShareExport(docs, name)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("BAGIKAN (WA / DRIVE)", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingExportDocs = null }) {
                    Text("BATAL")
                }
            }
        )
    }

    pendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus pengajuan?") },
            text = { Text("Data pengajuan atas nama ${doc.customerName} akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(doc.id)
                    pendingDelete = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(accent)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoanApplicationCard(
    doc: LoanApplicationDoc,
    onEdit: () -> Unit,
    onPrint: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val statusColors = when (doc.parsedStatus) {
        ApplicationStatus.DRAFT -> AmberContainer to AmberDraft
        ApplicationStatus.READY -> EmeraldContainer to EmeraldReady
        ApplicationStatus.PRINTED -> MaterialTheme.colorScheme.primaryContainer to KopnusNavy
    }
    val stripColor = when (doc.parsedStatus) {
        ApplicationStatus.DRAFT -> PosOrange
        ApplicationStatus.READY -> EmeraldReady
        ApplicationStatus.PRINTED -> KopnusNavy
    }
    val progress = doc.completionFraction()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("application_card_${doc.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(stripColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.customerName.ifBlank { "Nasabah Baru" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        val mutasiTag = if (FormKeys.isGajiDiKantorPos(doc.payload)) {
                            "${doc.mitraBayar.ifBlank { "TASPEN" }} (Pos)"
                        } else {
                            "${doc.mitraBayar.ifBlank { "TASPEN" }} (Mutasi)"
                        }
                        Text(
                            text = listOfNotNull(
                                doc.nopen.takeIf { it.isNotBlank() }?.let { "Nopen: $it" },
                                mutasiTag,
                                doc.parsedJenis.label
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = statusColors.first,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = doc.parsedStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColors.second,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi pengajuan")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit Data") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                    onClick = { menuExpanded = false; onEdit() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Laporan (.json)") },
                                    leadingIcon = { Icon(Icons.Rounded.FileUpload, null, tint = KopnusNavy) },
                                    onClick = { menuExpanded = false; onExport() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplikat") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = { menuExpanded = false; onDuplicate() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuExpanded = false; onDelete() }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Plafon Pinjaman",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (doc.plafon > 0L) IndoFormat.formatRupiahPrefix(doc.plafon) else "Belum diisi",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = KopnusNavy
                        )
                    }

                    Surface(
                        onClick = onPrint,
                        shape = RoundedCornerShape(12.dp),
                        color = PosOrangeContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = "Cetak PDF A4",
                                tint = PosOrangeDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${doc.selectedForms.size.coerceAtLeast(1)} Form",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PosOrangeDark
                            )
                        }
                    }
                }

                // Completion bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = if (progress >= 0.85f) EmeraldReady else PosOrange,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateView(isFiltered: Boolean, onCreateNew: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(KopnusNavy, PosOrange))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = if (isFiltered) "Tidak ada data yang cocok" else "Belum ada pengajuan nasabah",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFiltered) {
                "Coba ubah kata kunci pencarian atau pilih filter status lain."
            } else {
                "Tekan \"Pengajuan Baru\" untuk input data sekali saja dan langsung cetak seluruh formulir A4 Kopnuspos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isFiltered) {
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onCreateNew) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = PosOrangeDark)
                Spacer(Modifier.width(6.dp))
                Text("Mulai Pengajuan Pertama", color = PosOrangeDark, fontWeight = FontWeight.Bold)
            }
        }
    }
}
