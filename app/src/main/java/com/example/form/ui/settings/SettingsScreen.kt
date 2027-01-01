package com.example.form.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.form.data.LayoutBackupSummary
import com.example.form.model.BranchDefaults
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import com.example.form.ui.components.FormTextField
import com.example.form.ui.components.PdfFontPickerContent
import com.example.form.ui.components.SectionCard
import com.example.form.ui.components.SignatureSlotCard
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.KopnusNavyDark
import com.example.form.ui.theme.KopnusNavyMid
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeBright
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark

enum class FormSettingsMode {
    ALL,
    OFFICERS_ONLY,
    FORM_LAYOUT_ONLY
}

@Composable
fun SettingsScreen(
    defaults: BranchDefaults,
    selectedFont: PdfFontOption,
    selectedInk: PdfInkColor,
    layoutBackupSummary: LayoutBackupSummary,
    onSelectFont: (PdfFontOption) -> Unit,
    onSelectInk: (PdfInkColor) -> Unit,
    onExportLayoutBackup: (Uri) -> Unit,
    onShareLayoutBackup: () -> Unit,
    onImportLayoutBackup: (Uri) -> Unit,
    onOpenAbout: () -> Unit,
    onSaveDefaults: (BranchDefaults) -> Unit,
    stampAoSignature: Boolean = true,
    stampAdminSignature: Boolean = true,
    stampKacabSignature: Boolean = true,
    onToggleStampAo: (Boolean) -> Unit = {},
    onToggleStampAdmin: (Boolean) -> Unit = {},
    onToggleStampKacab: (Boolean) -> Unit = {},
    mode: FormSettingsMode = FormSettingsMode.ALL,
    showHeader: Boolean = true,
    showAoIdentityFields: Boolean = true,
    topHeaderContent: (@Composable () -> Unit)? = null
) {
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
    var kotaCabang by remember { mutableStateOf(defaults.kotaCabang) }
    var namaCabang by remember { mutableStateOf(defaults.namaCabang) }
    // 1. AO
    var aoNama by remember { mutableStateOf(defaults.petugasNama) }
    var aoNik by remember { mutableStateOf(defaults.petugasNik) }
    val sigsDisabled = com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED
    var aoSignature by remember { mutableStateOf(if (sigsDisabled) "" else defaults.aoSignature) }
    var aoSigSize by remember { mutableStateOf(defaults.aoSigSize) }
    // 2. Admin
    var adminNama by remember { mutableStateOf(defaults.diperiksaOleh) }
    var adminNik by remember { mutableStateOf(defaults.adminNik) }
    var adminSignature by remember { mutableStateOf(if (sigsDisabled) "" else defaults.adminSignature) }
    var adminSigSize by remember { mutableStateOf(defaults.adminSigSize) }
    // 3. CCO (Mutasi)
    var ccoNama by remember { mutableStateOf(defaults.ccoNama) }
    var ccoNik by remember { mutableStateOf(defaults.ccoNik) }
    // 4. Kepala Cabang
    var kacabNama by remember { mutableStateOf(defaults.mengetahuiNama.ifBlank { defaults.kacabNama }) }
    var kacabNik by remember { mutableStateOf(defaults.kacabNik) }
    var kacabJabatan by remember { mutableStateOf(defaults.mengetahuiJabatan.ifBlank { "Kepala Kantor Cabang" }) }
    var kacabNoRek by remember { mutableStateOf(defaults.kacabNoRek) }
    var kacabSignature by remember { mutableStateOf(if (sigsDisabled) "" else defaults.kacabSignature) }
    var kacabSigSize by remember { mutableStateOf(defaults.kacabSigSize) }

    LaunchedEffect(defaults) {
        kotaCabang = defaults.kotaCabang
        namaCabang = defaults.namaCabang
        aoNama = defaults.petugasNama
        aoNik = defaults.petugasNik
        aoSignature = if (sigsDisabled) "" else defaults.aoSignature
        aoSigSize = defaults.aoSigSize
        adminNama = defaults.diperiksaOleh
        adminNik = defaults.adminNik
        adminSignature = if (sigsDisabled) "" else defaults.adminSignature
        adminSigSize = defaults.adminSigSize
        ccoNama = defaults.ccoNama
        ccoNik = defaults.ccoNik
        kacabNama = defaults.mengetahuiNama.ifBlank { defaults.kacabNama }
        kacabNik = defaults.kacabNik
        kacabJabatan = defaults.mengetahuiJabatan.ifBlank { "Kepala Kantor Cabang" }
        kacabNoRek = defaults.kacabNoRek
        kacabSignature = if (sigsDisabled) "" else defaults.kacabSignature
        kacabSigSize = defaults.kacabSigSize
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showHeader) {
                // Modern gradient Navy header matching HomeScreen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(Brush.linearGradient(listOf(KopnusNavyDark, KopnusNavy, KopnusNavyMid)))
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(PosOrange.copy(alpha = 0.28f), Color.Transparent),
                                    center = Offset(size.width * 0.94f, size.height * 0.2f),
                                    radius = size.width * 0.50f
                                ),
                                radius = size.width * 0.50f,
                                center = Offset(size.width * 0.94f, size.height * 0.2f)
                            )
                            drawRect(
                                brush = Brush.horizontalGradient(listOf(PosOrange, PosOrangeBright, Color.Transparent)),
                                topLeft = Offset(0f, size.height - 4.dp.toPx()),
                                size = Size(size.width, 4.dp.toPx())
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Pengaturan Cabang",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Atur identitas, NIP petugas, dan contoh tanda tangan bersih otomatis untuk semua berkas A4.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (topHeaderContent != null) {
                    item {
                        topHeaderContent()
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) {
                    item {
                        SectionCard(
                            title = "Identitas Cabang",
                            subtitle = "Otomatis dipakai sebagai kota & cabang penandatanganan di semua berkas.",
                            icon = Icons.Rounded.Business
                        ) {
                            FormTextField(
                                label = "Kota Penandatanganan",
                                value = kotaCabang,
                                onValueChange = { kotaCabang = it },
                                placeholder = "Contoh: Muara Bungo",
                                capitalization = KeyboardCapitalization.Words
                            )
                            FormTextField(
                                label = "Nama Cabang KSP Nusantara",
                                value = namaCabang,
                                onValueChange = { namaCabang = it },
                                placeholder = "Contoh: Muara Bungo",
                                capitalization = KeyboardCapitalization.Words
                            )
                        }
                    }

                    item {
                        SectionCard(
                            title = if (showAoIdentityFields) "1. AO (Account Officer)" else "1. Cetak TTD AO di Formulir A4",
                            subtitle = "Tercetak di: Pembukaan Rekening (Petugas kolom 1) & TTU (Yang Menyerahkan).",
                            icon = Icons.Rounded.Badge,
                            accentOrange = true
                        ) {
                            if (showAoIdentityFields) {
                                FormTextField(
                                    label = "Nama AO",
                                    value = aoNama,
                                    onValueChange = { aoNama = it },
                                    capitalization = KeyboardCapitalization.Words
                                )
                                FormTextField(
                                    label = "NIP / NIK AO",
                                    value = aoNik,
                                    onValueChange = { aoNik = it },
                                    mono = true
                                )
                            }
                            SignatureStampToggleRow(
                                roleLabel = "AO",
                                checked = stampAoSignature,
                                onCheckedChange = onToggleStampAo,
                                testTag = "toggle_stamp_ao_sig"
                            )
                            if (showAoIdentityFields) {
                                SignatureSlotCard(
                                    label = "Tanda Tangan AO",
                                    subtitle = "Pilih foto dari galeri untuk hapus latar otomatis atau gambar langsung.",
                                    encoded = aoSignature,
                                    onSave = { aoSignature = it },
                                    testTagPrefix = "settings_ao_sig",
                                    sizeLevel = aoSigSize,
                                    onSizeLevelChange = { aoSigSize = it }
                                )
                            }
                        }
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) item {
                    SectionCard(
                        title = "2. Admin",
                        subtitle = "Tercetak di: Pembukaan Rek (Diperiksa), Beda Identitas (Mengetahui — tengah), & TTPJ (Yang Menerima — tengah).",
                        icon = Icons.Rounded.AdminPanelSettings
                    ) {
                        FormTextField(
                            label = "Nama Admin",
                            value = adminNama,
                            onValueChange = { adminNama = it },
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            label = "NIP / NIK Admin (opsional)",
                            value = adminNik,
                            onValueChange = { adminNik = it },
                            mono = true
                        )
                        SignatureStampToggleRow(
                            roleLabel = "Admin",
                            checked = stampAdminSignature,
                            onCheckedChange = onToggleStampAdmin,
                            testTag = "toggle_stamp_admin_sig"
                        )
                        SignatureSlotCard(
                            label = "Tanda Tangan Admin",
                            subtitle = "Pilih foto dari galeri untuk hapus latar otomatis atau gambar langsung.",
                            encoded = adminSignature,
                            onSave = { adminSignature = it },
                            testTagPrefix = "settings_admin_sig",
                            sizeLevel = adminSigSize,
                            onSizeLevelChange = { adminSigSize = it }
                        )
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) item {
                    SectionCard(
                        title = "3. CCO (Petugas Mutasi)",
                        subtitle = "PIC khusus berkas yang memerlukan Mutasi Taspen atau Mutasi ASABRI (gaji belum di Kantor Pos).",
                        icon = Icons.Rounded.SwapHoriz
                    ) {
                        FormTextField(
                            label = "Nama CCO",
                            value = ccoNama,
                            onValueChange = { ccoNama = it },
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            label = "NIP / NIK CCO (opsional)",
                            value = ccoNik,
                            onValueChange = { ccoNik = it },
                            mono = true
                        )
                        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                            SignatureStampToggleRow(
                                roleLabel = "CCO",
                                checked = false,
                                onCheckedChange = {},
                                testTag = "toggle_stamp_cco_sig"
                            )
                        }
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) item {
                    SectionCard(
                        title = "4. Kepala Cabang",
                        subtitle = "Tercetak di: Aplikasi hal. 2 (KSP Nusantara + NIP), Pembukaan Rek (Disetujui), TTU (Mengetahui), SPM Dantal, Beda Identitas (Menyetujui — kanan), TTPJ (Mengetahui — kanan), & SPK hal. 3.",
                        icon = Icons.Rounded.ManageAccounts,
                        accentOrange = true
                    ) {
                        FormTextField(
                            label = "Nama Kepala Cabang",
                            value = kacabNama,
                            onValueChange = { kacabNama = it },
                            placeholder = "Nama Kepala Cabang aktif",
                            capitalization = KeyboardCapitalization.Characters
                        )
                        FormTextField(
                            label = "NIP / NIK Kepala Cabang",
                            value = kacabNik,
                            onValueChange = { kacabNik = it },
                            placeholder = "Contoh: 0893 25 07 08",
                            helperText = "Otomatis tercetak di bawah nama Kepala Cabang pada Aplikasi hal. 2.",
                            mono = true
                        )
                        FormTextField(
                            label = "Jabatan",
                            value = kacabJabatan,
                            onValueChange = { kacabJabatan = it },
                            placeholder = "Kepala Kantor Cabang",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            label = "No. Rekening Kacab (Transfer Dantal)",
                            value = kacabNoRek,
                            onValueChange = { kacabNoRek = it },
                            mono = true
                        )
                        SignatureStampToggleRow(
                            roleLabel = "Kepala Cabang",
                            checked = stampKacabSignature,
                            onCheckedChange = onToggleStampKacab,
                            testTag = "toggle_stamp_kacab_sig"
                        )
                        SignatureSlotCard(
                            label = "Tanda Tangan Kepala Cabang",
                            subtitle = "Pilih foto dari galeri untuk hapus latar otomatis atau gambar langsung.",
                            encoded = kacabSignature,
                            onSave = { kacabSignature = it },
                            testTagPrefix = "settings_kacab_sig",
                            sizeLevel = kacabSigSize,
                            onSizeLevelChange = { kacabSigSize = it }
                        )
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) item {
                    Button(
                        onClick = {
                            onSaveDefaults(
                                BranchDefaults(
                                    kotaCabang = kotaCabang,
                                    namaCabang = namaCabang,
                                    petugasNama = aoNama,
                                    petugasNik = aoNik,
                                    diperiksaOleh = adminNama,
                                    adminNik = adminNik,
                                    ccoNama = ccoNama,
                                    ccoNik = ccoNik,
                                    mengetahuiNama = kacabNama,
                                    mengetahuiJabatan = kacabJabatan.ifBlank { "Kepala Kantor Cabang" },
                                    kacabNama = kacabNama,
                                    kacabNik = kacabNik,
                                    kacabNoRek = kacabNoRek,
                                    aoSignature = aoSignature,
                                    adminSignature = adminSignature,
                                    kacabSignature = kacabSignature,
                                    aoSigSize = aoSigSize,
                                    adminSigSize = adminSigSize,
                                    kacabSigSize = kacabSigSize
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_branch_defaults_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Pengaturan & TTD Cabang", fontWeight = FontWeight.Bold)
                    }
                }

                if (mode != FormSettingsMode.OFFICERS_ONLY) item {
                    SectionCard(
                        title = "Gaya Tulisan & Tinta PDF",
                        subtitle = "Pilih font resmi (Arial, Times New Roman) atau tulisan tangan rapi untuk mengisi formulir A4.",
                        icon = Icons.Rounded.TextFields,
                        accentOrange = true
                    ) {
                        PdfFontPickerContent(
                            selectedFont = selectedFont,
                            selectedInk = selectedInk,
                            onSelectFont = onSelectFont,
                            onSelectInk = onSelectInk
                        )
                    }
                }

                if (mode != FormSettingsMode.OFFICERS_ONLY) item {
                    SectionCard(
                        title = "Cadangan Atur Posisi PDF",
                        subtitle = "Simpan atau unggah ulang file .json tata letak agar tidak perlu mengatur manual saat instal ulang.",
                        icon = Icons.Rounded.OpenWith
                    ) {
                        Surface(
                            color = KopnusNavyContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (layoutBackupSummary.hasAnySettings) {
                                    "Tersimpan saat ini: ${layoutBackupSummary.customizedPageCount} halaman • ${layoutBackupSummary.customizedFieldCount} titik geser • ${layoutBackupSummary.formOffsetCount} margin printer."
                                } else {
                                    "Belum ada perubahan posisi khusus. Anda tetap dapat mengekspor gaya tulisan & tinta aktif atau langsung mengunggah file cadangan lama."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KopnusNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("kopnusform_posisi_backup.json") },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, KopnusNavy.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_export_layout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    tint = KopnusNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Export", color = KopnusNavy, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PosOrange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("settings_import_layout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Setelan", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        TextButton(
                            onClick = onShareLayoutBackup,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("settings_share_layout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = KopnusNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan File via WhatsApp / Email", color = KopnusNavy)
                        }
                    }
                }

                if (mode != FormSettingsMode.FORM_LAYOUT_ONLY) item {
                    SectionCard(
                        title = "Jika Ada Pergantian Petugas",
                        subtitle = "Cukup perbarui nama, NIP, dan tanda tangan di posisi yang berganti.",
                        icon = Icons.Rounded.Business
                    ) {
                        Text(
                            text = "Semua pengajuan baru otomatis memakai AO, Admin, CCO, Kepala Cabang, NIP, dan tanda tangan bersih terbaru. Untuk draf lama yang belum dicetak, tekan \"Gunakan Petugas & TTD Cabang Terbaru\" di langkah Tanda Tangan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (mode == FormSettingsMode.ALL) item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .testTag("open_about_app_button"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, PosOrange.copy(alpha = 0.45f)),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = PosOrangeContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = PosOrangeDark,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tentang Aplikasi",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KopnusNavy
                                )
                                Text(
                                    text = "Cendra Gunawan • AO KopnusPos Muara Bungo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Buka Tentang Aplikasi",
                                tint = PosOrangeDark
                            )
                        }
                    }
                }

                if (mode != FormSettingsMode.OFFICERS_ONLY) item {
                    SectionCard(
                        title = "Kompatibel & Penyimpanan Offline",
                        subtitle = "Berjalan 100% offline pada perangkat Android 32-bit & 64-bit.",
                        icon = Icons.Rounded.Storage
                    ) {
                        Text(
                            text = "Seluruh data pengajuan nasabah, contoh tanda tangan (termasuk hasil hapus latar otomatis), template 14 formulir PDF A4, dan kalibrasi printer tersimpan lokal secara privat di perangkat ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignatureStampToggleRow(
    roleLabel: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val locked = com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED
    val effectiveChecked = if (locked) false else checked
    var showDisabledDialog by remember { mutableStateOf(false) }

    val handleInteraction: () -> Unit = {
        if (locked) {
            showDisabledDialog = true
        } else {
            onCheckedChange(!checked)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            locked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            effectiveChecked -> PosOrangeContainer.copy(alpha = 0.55f)
            else -> KopnusNavyContainer.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            when {
                locked -> MaterialTheme.colorScheme.outlineVariant
                effectiveChecked -> PosOrange.copy(alpha = 0.45f)
                else -> KopnusNavy.copy(alpha = 0.16f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = handleInteraction)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (locked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Tempelkan Tanda Tangan $roleLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (locked) MaterialTheme.colorScheme.onSurfaceVariant else KopnusNavy
                    )
                }
                Text(
                    text = when {
                        locked -> com.example.form.util.SignatureFeaturePolicy.DISABLED_SHORT_NOTE
                        effectiveChecked -> "Tanda tangan, nama, dan NIP akan dicetak pada PDF."
                        else -> "Tidak ditempel — hanya nama dan NIP/data lain yang dicetak."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = effectiveChecked,
                onCheckedChange = { handleInteraction() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = PosOrange,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = if (locked) {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    } else {
                        KopnusNavy.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }

    if (showDisabledDialog) {
        com.example.form.util.SignatureFeatureDisabledDialog(
            featureName = "Tempelkan Tanda Tangan $roleLabel",
            onDismiss = { showDisabledDialog = false }
        )
    }
}
