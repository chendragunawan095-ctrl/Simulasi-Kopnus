package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AoProfile
import com.example.domain.LoanCalculator
import com.example.domain.SavedSimulation
import com.example.domain.SimulationResult
import com.example.form.model.ApplicationStatus
import com.example.form.model.LoanApplicationDoc
import com.example.ui.components.CardLeftCurvedAccent
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeBright
import com.example.ui.theme.KopOrangeDeep
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.LocalAppPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReportFilter(val label: String) {
    ALL("Semua"),
    SIMULATION("Simulasi"),
    FORM("Formulir")
}

private sealed interface UnifiedReportItem {
    val sortTimeMillis: Long
    val searchKey: String
    val key: String

    data class SimulationItem(val saved: SavedSimulation) : UnifiedReportItem {
        override val sortTimeMillis: Long get() = saved.createdAt
        override val searchKey: String
            get() = "${saved.result.customerName} ${saved.result.nopen} laporan simulasi".lowercase()
        override val key: String get() = "sim_${saved.id}"
    }

    data class FormItem(val doc: LoanApplicationDoc) : UnifiedReportItem {
        override val sortTimeMillis: Long
            get() = if (doc.updatedAtMillis > 0L) doc.updatedAtMillis else doc.createdAtMillis
        override val searchKey: String
            get() = "${doc.customerName} ${doc.nopen} ${doc.nik} laporan formulir".lowercase()
        override val key: String get() = "form_${doc.id}"
    }
}

/**
 * Tab "Laporan" = Pusat Dokumen & Cetak PDF.
 * Displays ALL saved reports in one clearly labeled list:
 *  - "Laporan Simulasi — <Nama Nasabah>"
 *  - "Laporan Formulir — <Nama Nasabah>"
 * plus the active/newly calculated simulation card when available.
 */
@Composable
fun ReportScreen(
    result: SimulationResult?,
    aoProfile: AoProfile,
    savedSimulations: List<SavedSimulation> = emptyList(),
    savedForms: List<LoanApplicationDoc> = emptyList(),
    isExportingPdf: Boolean,
    onGoToCalculator: () -> Unit,
    onSave: () -> Unit,
    onPreviewSimulationPdf: (SimulationResult) -> Unit = {},
    onPrintSimulationPdf: (SimulationResult) -> Unit = {},
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onContinueToForm: () -> Unit = {},
    onRecalculateCurrent: () -> Unit = {},
    onRecalculateSaved: (SavedSimulation) -> Unit = {},
    onDeleteSimulation: (Long) -> Unit = {},
    onPreviewFormPdf: (LoanApplicationDoc) -> Unit = {},
    onPrintFormPdf: (LoanApplicationDoc) -> Unit = {},
    onEditForm: (LoanApplicationDoc) -> Unit = {},
    onDeleteForm: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ReportFilter.ALL) }
    var pendingDeleteSim by remember { mutableStateOf<SavedSimulation?>(null) }
    var pendingDeleteForm by remember { mutableStateOf<LoanApplicationDoc?>(null) }

    val allItems = remember(savedSimulations, savedForms) {
        val list = ArrayList<UnifiedReportItem>(savedSimulations.size + savedForms.size)
        savedSimulations.forEach { list.add(UnifiedReportItem.SimulationItem(it)) }
        savedForms.forEach { list.add(UnifiedReportItem.FormItem(it)) }
        list.sortedByDescending { it.sortTimeMillis }
    }

    val filteredItems = remember(allItems, query, filter) {
        val q = query.trim().lowercase()
        allItems.filter { item ->
            val matchType = when (filter) {
                ReportFilter.ALL -> true
                ReportFilter.SIMULATION -> item is UnifiedReportItem.SimulationItem
                ReportFilter.FORM -> item is UnifiedReportItem.FormItem
            }
            val matchQuery = q.isEmpty() || item.searchKey.contains(q)
            matchType && matchQuery
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("d MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"))
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active / Newly Calculated Simulation Card (quick preview, print, save, continue to form)
            if (result != null) {
                item(key = "active_simulation_card") {
                    ActiveSimulationReportCard(
                        result = result,
                        isExportingPdf = isExportingPdf,
                        onPreviewPdf = { onPreviewSimulationPdf(result) },
                        onPrintPdf = { onPrintSimulationPdf(result) },
                        onSaveToList = onSave,
                        onSharePdf = onSharePdf,
                        onShareWhatsApp = onShareWhatsApp,
                        onContinueToForm = onContinueToForm,
                        onRecalculate = onRecalculateCurrent
                    )
                }
            }

            // Search & Filter Controls
            item(key = "report_filter_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Cari laporan atau nama nasabah...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reports_search_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allCount = savedSimulations.size + savedForms.size
                        ReportFilterChip(
                            label = "Semua ($allCount)",
                            selected = filter == ReportFilter.ALL,
                            onClick = { filter = ReportFilter.ALL },
                            testTag = "report_filter_all"
                        )
                        ReportFilterChip(
                            label = "Simulasi (${savedSimulations.size})",
                            selected = filter == ReportFilter.SIMULATION,
                            onClick = { filter = ReportFilter.SIMULATION },
                            testTag = "report_filter_simulation"
                        )
                        ReportFilterChip(
                            label = "Formulir (${savedForms.size})",
                            selected = filter == ReportFilter.FORM,
                            onClick = { filter = ReportFilter.FORM },
                            testTag = "report_filter_form"
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "empty_reports_state") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (allItems.isEmpty()) "Belum Ada Laporan Tersimpan" else "Laporan Tidak Ditemukan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (allItems.isEmpty()) {
                                    "Simpan hasil dari tab Simulasi atau buat berkas di tab Formulir. Semua Laporan Simulasi dan Laporan Formulir akan tampil rapi di sini untuk pratinjau & cetak PDF."
                                } else {
                                    "Tidak ada laporan yang cocok dengan filter atau kata kunci pencarian saat ini."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (allItems.isEmpty()) {
                                Button(
                                    onClick = onGoToCalculator,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("empty_report_cta_button")
                                ) {
                                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Buat Simulasi")
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "report_list_caption") {
                    Text(
                        text = "DAFTAR LAPORAN TERSIMPAN (${filteredItems.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                    )
                }

                items(filteredItems, key = { it.key }) { item ->
                    when (item) {
                        is UnifiedReportItem.SimulationItem -> {
                            SavedSimulationReportCard(
                                saved = item.saved,
                                formattedDate = dateFormatter.format(Date(item.saved.createdAt)),
                                isExportingPdf = isExportingPdf,
                                onPreviewPdf = { onPreviewSimulationPdf(item.saved.result) },
                                onPrintPdf = { onPrintSimulationPdf(item.saved.result) },
                                onRecalculate = { onRecalculateSaved(item.saved) },
                                onDelete = { pendingDeleteSim = item.saved }
                            )
                        }
                        is UnifiedReportItem.FormItem -> {
                            SavedFormReportCard(
                                doc = item.doc,
                                formattedDate = dateFormatter.format(Date(item.sortTimeMillis.coerceAtLeast(1L))),
                                onPreviewPdf = { onPreviewFormPdf(item.doc) },
                                onPrintPdf = { onPrintFormPdf(item.doc) },
                                onEdit = { onEditForm(item.doc) },
                                onDelete = { pendingDeleteForm = item.doc }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSim?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Laporan Simulasi?",
            message = "Laporan Simulasi atas nama ${target.result.customerName.ifBlank { "(Tanpa Nama)" }} akan dihapus permanen.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onConfirm = {
                onDeleteSimulation(target.id)
                pendingDeleteSim = null
            },
            onDismiss = { pendingDeleteSim = null }
        )
    }

    pendingDeleteForm?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Laporan Formulir?",
            message = "Laporan Formulir atas nama ${target.customerName.ifBlank { "(Tanpa Nama)" }} akan dihapus permanen.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onConfirm = {
                onDeleteForm(target.id)
                pendingDeleteForm = null
            },
            onDismiss = { pendingDeleteForm = null }
        )
    }
}

@Composable
private fun ReportFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = KopNavy,
            selectedLabelColor = Color.White
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun ActiveSimulationReportCard(
    result: SimulationResult,
    isExportingPdf: Boolean,
    onPreviewPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onSaveToList: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onContinueToForm: () -> Unit,
    onRecalculate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = KopNavy,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_simulation_report_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(KopNavyDark, KopNavy, KopNavyRoyal)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = KopOrange.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "SIMULASI AKTIF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KopOrangeGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Laporan Simulasi — ${result.customerName.ifBlank { "Tanpa Nama" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Terima bersih: ${LoanCalculator.formatRupiahWithPrefix(result.netDisbursement)} • ${result.tenorMonths} bln",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = KopOrangeGlow
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPreviewPdf,
                    enabled = !isExportingPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = KopNavyDark),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("active_sim_preview_pdf_button")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pratinjau PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = onPrintPdf,
                    enabled = !isExportingPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("active_sim_print_pdf_button")
                ) {
                    if (isExportingPdf) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Cetak PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToList,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_simulation_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onContinueToForm,
                    border = BorderStroke(1.dp, KopOrangeGlow.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KopOrangeGlow),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("continue_to_form_button")
                ) {
                    Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Formulir", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onRecalculate,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("active_sim_recalculate_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hitung Ulang dengan Data Sama", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SavedSimulationReportCard(
    saved: SavedSimulation,
    formattedDate: String,
    isExportingPdf: Boolean,
    onPreviewPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onRecalculate: () -> Unit,
    onDelete: () -> Unit
) {
    val res = saved.result
    val displayName = res.customerName.ifBlank { "(Tanpa Nama)" }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_sim_card_${saved.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            val palette = LocalAppPalette.current
            CardLeftCurvedAccent(
                color = palette.heroMid,
                modifier = Modifier.fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = KopNavy.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = KopNavy, modifier = Modifier.size(13.dp))
                            Text(
                                text = "LAPORAN SIMULASI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KopNavy
                            )
                        }
                    }
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Laporan Simulasi — $displayName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Nopen: ${res.nopen.ifBlank { "-" }} • ${if (res.isPlatinumPlus) "Platinum+" else res.pensionType.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Plafond", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = LoanCalculator.formatRupiahWithPrefix(res.plafond),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "Terima Bersih (${res.tenorMonths} bln)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LoanCalculator.formatRupiahWithPrefix(res.netDisbursement),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = KopOrange
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPreviewPdf,
                        enabled = !isExportingPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = KopNavy),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_sim_preview_${saved.id}")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Pratinjau PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onPrintPdf,
                        enabled = !isExportingPdf,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.2.dp, KopNavy.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_sim_print_${saved.id}")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, tint = KopNavy, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Cetak PDF", color = KopNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("report_sim_delete_${saved.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus Laporan Simulasi",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRecalculate,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.2.dp, KopOrange.copy(alpha = 0.70f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KopOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("report_sim_recalculate_${saved.id}")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hitung Ulang", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SavedFormReportCard(
    doc: LoanApplicationDoc,
    formattedDate: String,
    onPreviewPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val displayName = doc.customerName.ifBlank { "(Tanpa Nama)" }
    val status = doc.parsedStatus
    val statusBg = when (status) {
        ApplicationStatus.PRINTED -> Color(0xFFDCFCE7)
        ApplicationStatus.READY -> Color(0xFFFEF3C7)
        ApplicationStatus.DRAFT -> Color(0xFFE2E8F0)
    }
    val statusFg = when (status) {
        ApplicationStatus.PRINTED -> Color(0xFF166534)
        ApplicationStatus.READY -> Color(0xFF92400E)
        ApplicationStatus.DRAFT -> Color(0xFF334155)
    }
    val formCount = doc.selectedForms.size.coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_form_card_${doc.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            val palette = LocalAppPalette.current
            CardLeftCurvedAccent(
                color = palette.accent,
                modifier = Modifier.fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = KopOrange.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.Assignment, contentDescription = null, tint = KopOrange, modifier = Modifier.size(13.dp))
                            Text(
                                text = "LAPORAN FORMULIR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KopOrange
                            )
                        }
                    }
                    Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Laporan Formulir — $displayName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Nopen: ${doc.nopen.ifBlank { "-" }} • $formCount berkas • $formattedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Jenis Pinjaman", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${doc.parsedJenis.label} • ${doc.mitraBayar.ifBlank { "TASPEN" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Plafond", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (doc.plafon > 0L) LoanCalculator.formatRupiahWithPrefix(doc.plafon.toDouble()) else "—",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = KopNavy
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPreviewPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_form_preview_${doc.id}")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pratinjau", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onPrintPdf,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.2.dp, KopOrange.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_form_print_${doc.id}")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, tint = KopOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak", color = KopOrange, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("report_form_edit_${doc.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Formulir",
                            tint = KopNavy
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("report_form_delete_${doc.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus Laporan Formulir",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
