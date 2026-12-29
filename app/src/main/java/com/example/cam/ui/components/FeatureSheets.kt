package com.example.cam.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cam.data.model.VisitInfo
import com.example.cam.data.model.VisitStatus
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.NavySurface
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisitFormSheet(
    initial: VisitInfo,
    onSave: (VisitInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    var customerName by remember(initial) { mutableStateOf(initial.customerName) }
    var status by remember(initial) { mutableStateOf(initial.status) }
    var note by remember(initial) { mutableStateOf(initial.note) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CorporateNavy,
        contentColor = PureIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PosOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Assignment, contentDescription = null, tint = PosOrange)
                }
                Column {
                    Text(
                        text = "Form Kunjungan Singkat",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureIvory,
                    )
                    Text(
                        text = "Opsional — langsung tercetak rapi di stamp foto",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("Nama Nasabah / Debitur") },
                placeholder = { Text("Contoh: Ibu Siti Rahma") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_customer_input"),
            )

            Text(
                text = "Status Kunjungan",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VisitStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PosOrange,
                            selectedLabelColor = PureIvory,
                            containerColor = NavySurface,
                            labelColor = PureIvory,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan Singkat (Opsional)") },
                placeholder = { Text("Contoh: Berkas KTP & KK lengkap") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_note_input"),
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onSave(VisitInfo()) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("visit_clear_button"),
                ) {
                    Text("Kosongkan", color = PureIvory)
                }
                Button(
                    onClick = {
                        onSave(
                            VisitInfo(
                                customerName = customerName.trim(),
                                status = status,
                                note = note.trim(),
                            ),
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("visit_save_button"),
                ) {
                    Text("Simpan ke Stamp", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    todayCount: Int,
    totalCount: Int,
    onExport: (todayOnly: Boolean, asPdf: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var todayOnly by remember { mutableStateOf(todayCount > 0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CorporateNavy,
        contentColor = PureIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PosOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = PosOrange)
                }
                Column {
                    Text(
                        text = "Ekspor Laporan Harian",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureIvory,
                    )
                    Text(
                        text = "Siap dikirim via WhatsApp, email, atau disimpan ke Drive",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScopeOptionCard(
                    title = "Hari Ini",
                    subtitle = "$todayCount foto",
                    selected = todayOnly,
                    onClick = { todayOnly = true },
                    modifier = Modifier.weight(1f),
                )
                ScopeOptionCard(
                    title = "Semua Riwayat",
                    subtitle = "$totalCount foto",
                    selected = !todayOnly,
                    onClick = { todayOnly = false },
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = { onExport(todayOnly, true) },
                enabled = (if (todayOnly) todayCount else totalCount) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_pdf_button"),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ekspor PDF (Lengkap dengan Foto)", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { onExport(todayOnly, false) },
                enabled = (if (todayOnly) todayCount else totalCount) > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_csv_button"),
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(20.dp), tint = PureIvory)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ekspor CSV (Format Excel / Sheets)", color = PureIvory, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ScopeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PosOrange.copy(alpha = 0.22f) else NavySurface,
        modifier = modifier
            .border(1.dp, if (selected) PosOrange else NavyOutline, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = PureIvory)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
    }
}
