package com.example.form.ui.wizard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.form.model.FormKeys
import com.example.form.model.PdfFontOption
import com.example.form.ui.EditorState
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.PosOrange

private val wizardStepLabels = listOf(
    "1. Identitas",
    "2. Pensiun",
    "3. Pasangan/AW",
    "4. Pinjaman & TTU",
    "5. Take Over/TBO",
    "6. SPK & Tambahan",
    "7. Tanda Tangan",
    "8. Cetak A4"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationWizardScreen(
    editor: EditorState,
    selectedFont: PdfFontOption,
    onSelectFont: (PdfFontOption) -> Unit,
    onUpdateField: (String, String) -> Unit,
    onToggleForm: (String) -> Unit,
    onSelectAllForms: () -> Unit,
    onStepChange: (Int) -> Unit,
    onApplyBranchOfficers: () -> Unit,
    onSaveDraft: () -> Unit,
    onPreviewPdf: () -> Unit,
    onDirectPrint: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val customerTitle = editor.payload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "Pengajuan Baru" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = customerTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Langkah ${editor.currentStep + 1} dari ${wizardStepLabels.size} • ${editor.selectedForms.size} formulir aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSaveDraft,
                        enabled = !editor.isSaving,
                        modifier = Modifier.testTag("save_draft_icon_button")
                    ) {
                        if (editor.isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = "Simpan Draf")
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
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editor.currentStep > 0) {
                        OutlinedButton(
                            onClick = { onStepChange(editor.currentStep - 1) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sebelumnya")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSaveDraft,
                            enabled = !editor.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Simpan Draf")
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (editor.currentStep < wizardStepLabels.lastIndex) {
                        Button(
                            onClick = { onStepChange(editor.currentStep + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = KopnusNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wizard_next_button")
                        ) {
                            Text("Lanjut")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onPreviewPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wizard_generate_pdf_button")
                        ) {
                            Text("Pratinjau & Cetak")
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            LinearProgressIndicator(
                progress = { (editor.currentStep + 1f) / wizardStepLabels.size.toFloat() },
                color = PosOrange,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )

            // Jumpable step chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                wizardStepLabels.forEachIndexed { idx, label ->
                    val selected = editor.currentStep == idx
                    FilterChip(
                        selected = selected,
                        onClick = { onStepChange(idx) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KopnusNavy,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(targetState = editor.currentStep, label = "wizard_step") { step ->
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            when (step) {
                                0 -> StepIdentitasPribadi(editor.payload, onUpdateField)
                                1 -> StepDataPensiun(editor.payload, onUpdateField)
                                2 -> StepPasanganAhliWaris(editor.payload, onUpdateField)
                                3 -> StepPinjamanTtu(editor.payload, onUpdateField)
                                4 -> StepKondisiKhusus(editor.payload, onUpdateField)
                                5 -> StepSpkDanTambahan(editor.payload, onUpdateField)
                                6 -> StepTandaTangan(editor.payload, onUpdateField, onApplyBranchOfficers)
                                else -> StepPilihFormulirCetak(
                                    payload = editor.payload,
                                    selectedForms = editor.selectedForms,
                                    selectedFont = selectedFont,
                                    onSelectFont = onSelectFont,
                                    onToggleForm = onToggleForm,
                                    onSelectAll = onSelectAllForms,
                                    onOpenPreview = onPreviewPdf,
                                    onDirectPrint = onDirectPrint
                                )
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
