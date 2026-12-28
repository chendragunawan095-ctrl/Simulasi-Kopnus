package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LoanCalculator
import com.example.domain.SavedSimulation
import com.example.form.model.ApplicationStatus
import com.example.form.model.LoanApplicationDoc
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ActivityPeriod(val label: String) {
    ALL("Semua"),
    TODAY("Hari Ini"),
    WEEK("7 Hari"),
    MONTH("Bulan Ini")
}

private sealed interface ActivityEntry {
    val key: String
    val timestampMillis: Long
    val customerName: String
    val searchKey: String

    data class SimulationSaved(val saved: SavedSimulation) : ActivityEntry {
        override val key: String get() = "act_sim_${saved.id}"
        override val timestampMillis: Long get() = saved.createdAt
        override val customerName: String get() = saved.result.customerName.ifBlank { "(Tanpa Nama)" }
        override val searchKey: String
            get() = "$customerName ${saved.result.nopen} simulasi hitung".lowercase()
    }

    data class FormActivity(val doc: LoanApplicationDoc) : ActivityEntry {
        override val key: String get() = "act_form_${doc.id}"
        override val timestampMillis: Long
            get() = if (doc.updatedAtMillis > 0L) doc.updatedAtMillis else doc.createdAtMillis
        override val customerName: String get() = doc.customerName.ifBlank { "(Tanpa Nama)" }
        override val searchKey: String
            get() = "$customerName ${doc.nopen} formulir ${doc.parsedStatus.label}".lowercase()
    }
}

/**
 * Tab "Riwayat" = Rekap & Jejak Aktivitas AO.
 * Distinct from "Laporan" (which manages printable PDF documents):
 *  - Shows AO performance KPIs (totals, status breakdown, combined plafond)
 *  - Filters chronologically by period (Hari Ini / 7 Hari / Bulan Ini / Semua)
 *  - Displays a date-grouped timeline log of every simulation & form activity
 */
@Composable
fun HistoryScreen(
    items: List<SavedSimulation>,
    formItems: List<LoanApplicationDoc> = emptyList(),
    query: String,
    totalSavedCount: Int = items.size,
    onQueryChange: (String) -> Unit,
    onOpen: (SavedSimulation) -> Unit,
    onOpenForm: (LoanApplicationDoc) -> Unit = {},
    onExportToUri: (Uri) -> Unit = {},
    onShareExport: (String) -> Unit = {},
    onImportFromUri: (Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var period by remember { mutableStateOf(ActivityPeriod.ALL) }
    var showExportDialog by remember { mutableStateOf(false) }

    val totalBackupCount = totalSavedCount + formItems.size
    val exportFileName = remember(totalSavedCount, formItems.size) {
        "KopnusBackup_${totalSavedCount}sim_${formItems.size}form.json"
    }

    val saveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportToUri(uri)
        showExportDialog = false
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportFromUri(uri)
    }

    val allActivities = remember(items, formItems) {
        val list = ArrayList<ActivityEntry>(items.size + formItems.size)
        items.forEach { list.add(ActivityEntry.SimulationSaved(it)) }
        formItems.forEach { list.add(ActivityEntry.FormActivity(it)) }
        list.sortedByDescending { it.timestampMillis }
    }

    val filteredActivities = remember(allActivities, query, period) {
        val q = query.trim().lowercase()
        val now = System.currentTimeMillis()
        val startOfToday = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cutoff = when (period) {
            ActivityPeriod.ALL -> 0L
            ActivityPeriod.TODAY -> startOfToday
            ActivityPeriod.WEEK -> now - 7L * 24L * 60L * 60L * 1000L
            ActivityPeriod.MONTH -> now - 30L * 24L * 60L * 60L * 1000L
        }
        allActivities.filter { entry ->
            entry.timestampMillis >= cutoff && (q.isEmpty() || entry.searchKey.contains(q))
        }
    }

    val groupedByDate = remember(filteredActivities) {
        val dayFormatter = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val todayKey = dayFormatter.format(Date())
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = dayFormatter.format(yesterdayCal.time)
        filteredActivities.groupBy { entry ->
            val label = dayFormatter.format(Date(entry.timestampMillis.coerceAtLeast(1L)))
            when (label) {
                todayKey -> "Hari Ini"
                yesterdayKey -> "Kemarin"
                else -> label
            }
        }
    }

    val simCount = remember(filteredActivities) {
        filteredActivities.count { it is ActivityEntry.SimulationSaved }
    }
    val draftOrReadyFormCount = remember(filteredActivities) {
        filteredActivities.count {
            it is ActivityEntry.FormActivity && it.doc.parsedStatus != ApplicationStatus.PRINTED
        }
    }
    val printedFormCount = remember(filteredActivities) {
        filteredActivities.count {
            it is ActivityEntry.FormActivity && it.doc.parsedStatus == ApplicationStatus.PRINTED
        }
    }
    val totalSimPlafond = remember(filteredActivities) {
        filteredActivities.filterIsInstance<ActivityEntry.SimulationSaved>().sumOf { it.saved.result.plafond }
    }
    val totalFormPlafond = remember(filteredActivities) {
        filteredActivities.filterIsInstance<ActivityEntry.FormActivity>().sumOf { it.doc.plafon.toDouble() }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. AO Activity Recap Card
            item(key = "activity_recap_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KopNavy,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(KopNavyDark, KopNavy)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "REKAP AKTIVITAS AO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "${filteredActivities.size} Aktivitas (${period.label})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "NILAI FORMULIR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = LoanCalculator.formatRupiahWithPrefix(totalFormPlafond),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KopOrangeGlow
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecapMetricBox(
                                label = "Simulasi",
                                value = simCount.toString(),
                                sub = LoanCalculator.formatRupiahWithPrefix(totalSimPlafond),
                                modifier = Modifier.weight(1f)
                            )
                            RecapMetricBox(
                                label = "Proses Form",
                                value = draftOrReadyFormCount.toString(),
                                sub = "Draf / Siap",
                                modifier = Modifier.weight(1f)
                            )
                            RecapMetricBox(
                                label = "Dicetak",
                                value = printedFormCount.toString(),
                                sub = "Selesai",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Period filter chips & search
            item(key = "activity_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActivityPeriod.entries.forEach { p ->
                            val selected = period == p
                            FilterChip(
                                selected = selected,
                                onClick = { period = p },
                                label = {
                                    Text(
                                        text = p.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KopOrange,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("history_period_${p.name.lowercase()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Cari aktivitas atau nama nasabah...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
            }

            // 3. Chronological Timeline
            if (filteredActivities.isEmpty()) {
                item(key = "empty_timeline") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (allActivities.isEmpty()) "Belum Ada Aktivitas" else "Tidak Ada Aktivitas di Periode Ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Setiap simulasi yang disimpan serta formulir yang dibuat atau dicetak akan tercatat otomatis di linimasa ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                groupedByDate.forEach { (dateLabel, entries) ->
                    item(key = "date_header_$dateLabel") {
                        Text(
                            text = "$dateLabel (${entries.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KopNavy,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }
                    items(entries, key = { it.key }) { entry ->
                        ActivityTimelineRow(
                            entry = entry,
                            timeText = timeFormatter.format(Date(entry.timestampMillis.coerceAtLeast(1L))),
                            onOpenSimulation = onOpen,
                            onOpenForm = onOpenForm
                        )
                    }
                }
            }

            // 4. Compact Backup Bar at bottom
            item(key = "history_backup_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showExportDialog = true },
                        enabled = totalBackupCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KopNavy.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("history_export_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Backup ($totalBackupCount)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(
                                arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KopOrange.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("history_import_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = KopOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pulihkan", color = KopOrange, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Backup Aktivitas & Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cadangkan $totalSavedCount simulasi dan ${formItems.size} formulir ke satu file .json agar seluruh riwayat kerja tetap aman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { saveExportLauncher.launch(exportFileName) },
                        colors = ButtonDefaults.buttonColors(containerColor = KopNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("history_export_save_file_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan ke File (.json)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            onShareExport(exportFileName)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("history_export_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan (WhatsApp / Lainnya)", maxLines = 1)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun RecapMetricBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = KopOrangeGlow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityTimelineRow(
    entry: ActivityEntry,
    timeText: String,
    onOpenSimulation: (SavedSimulation) -> Unit,
    onOpenForm: (LoanApplicationDoc) -> Unit
) {
    val dotColor: Color
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val eventTitle: String
    val subtitle: String
    val actionLabel: String
    val onAction: () -> Unit

    when (entry) {
        is ActivityEntry.SimulationSaved -> {
            dotColor = KopNavy
            icon = Icons.Rounded.Calculate
            eventTitle = "Simulasi disimpan"
            subtitle = "${LoanCalculator.formatRupiahWithPrefix(entry.saved.result.plafond)} • ${entry.saved.result.tenorMonths} bln"
            actionLabel = "Lihat"
            onAction = { onOpenSimulation(entry.saved) }
        }
        is ActivityEntry.FormActivity -> {
            when (entry.doc.parsedStatus) {
                ApplicationStatus.PRINTED -> {
                    dotColor = Color(0xFF16A34A)
                    icon = Icons.Rounded.Print
                    eventTitle = "Formulir selesai dicetak"
                }
                ApplicationStatus.READY -> {
                    dotColor = KopOrange
                    icon = Icons.Rounded.CheckCircle
                    eventTitle = "Formulir siap cetak"
                }
                ApplicationStatus.DRAFT -> {
                    dotColor = Color(0xFF64748B)
                    icon = Icons.Rounded.Assignment
                    eventTitle = "Draf formulir disimpan"
                }
            }
            val formCount = entry.doc.selectedForms.size.coerceAtLeast(1)
            subtitle = "${entry.doc.parsedJenis.label} • $formCount berkas"
            actionLabel = "Lanjut"
            onAction = { onOpenForm(entry.doc) }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(entry.key)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = dotColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• $eventTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = entry.customerName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onAction,
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, color = KopNavy, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
