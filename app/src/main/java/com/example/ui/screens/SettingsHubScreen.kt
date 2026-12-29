package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceConfig
import com.example.cam.data.model.PhotoResolutionOption
import com.example.cam.data.model.StampPreferences
import com.example.cam.ui.MainUiState
import com.example.cam.ui.screens.ProfileScreen as CamProfileScreen
import com.example.cam.ui.theme.KopnusposCamTheme
import com.example.domain.AoProfile
import com.example.domain.AppUpdateInfo
import com.example.domain.LoanCalculator
import com.example.domain.LocalAccountInfo
import com.example.form.data.LayoutBackupSummary
import com.example.form.model.BranchDefaults
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import com.example.form.ui.components.SignatureSlotCard
import com.example.form.ui.settings.FormSettingsMode
import com.example.form.ui.settings.SettingsScreen as FormSettingsScreen
import com.example.form.ui.theme.KopnusFormTheme
import com.example.scan.data.ScannerSettings
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.scanner.ScanFilter
import com.example.scan.ui.screens.SettingsScreen as ScanSettingsScreen
import com.example.scan.ui.theme.KopnusScanTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrangeGlow

enum class SettingsSection(
    val title: String,
    val subtitle: String,
) {
    HUB(
        title = "Setelan",
        subtitle = "Pusat pengaturan seluruh fitur Kopnus Credit Assistant",
    ),
    OFFICERS(
        title = "Profil AO & Petugas Cabang",
        subtitle = "Data AO (tersinkron 3 arah), Admin, CCO, Kepala Cabang & TTD",
    ),
    SIMULATION(
        title = "Simulasi Pinjaman",
        subtitle = "Biaya administrasi dan master tabel premi asuransi",
    ),
    FORM(
        title = "Formulir A4",
        subtitle = "Gaya tulisan, warna tinta PDF & cadangan posisi",
    ),
    CAM(
        title = "KopnusCam (Kamera & GPS)",
        subtitle = "Elemen stamp, kualitas foto, Anti Fake GPS & geofence",
    ),
    SCAN(
        title = "Kopnus Scan",
        subtitle = "Nomor WA Admin, simpan otomatis, filter & kualitas PDF",
    ),
    APP(
        title = "Aplikasi & Cadangan",
        subtitle = "Mode gelap, keamanan lokal, backup data & cek update",
    ),
}

@Composable
fun SettingsHubScreen(
    section: SettingsSection,
    onSectionChange: (SettingsSection) -> Unit,
    aoProfile: AoProfile,
    accountInfo: LocalAccountInfo,
    darkMode: Boolean,
    adminRatePercent: Double,
    savedSimCount: Int,
    savedFormCount: Int,
    onSaveAoProfile: (name: String, phone: String, role: String, nip: String, branch: String) -> Unit,
    aoSignatureEncoded: String,
    aoSignatureSizeLevel: Int,
    onSaveSignatureSizeLevel: (Int) -> Unit,
    onSaveEncodedSignature: (String) -> Unit,
    onSaveAdminRatePercent: (Double) -> Unit,
    onOpenInsuranceMaster: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onLockOrSetupAuth: () -> Unit,
    onExportFullBackupToUri: (Uri) -> Unit,
    onShareFullBackup: (String) -> Unit,
    onImportBackupFromUri: (Uri) -> Unit,
    updateState: AppUpdateUiState,
    onCheckForUpdate: () -> Unit,
    onStartUpdateDownload: (AppUpdateInfo) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallDownloadedApk: (java.io.File) -> Unit,
    // Formulir A4
    formDefaults: BranchDefaults,
    formSelectedFont: PdfFontOption,
    formSelectedInk: PdfInkColor,
    formLayoutBackupSummary: LayoutBackupSummary,
    formStampAoSignature: Boolean,
    formStampAdminSignature: Boolean,
    formStampKacabSignature: Boolean,
    onFormSelectFont: (PdfFontOption) -> Unit,
    onFormSelectInk: (PdfInkColor) -> Unit,
    onFormExportLayoutBackup: (Uri) -> Unit,
    onFormShareLayoutBackup: () -> Unit,
    onFormImportLayoutBackup: (Uri) -> Unit,
    onFormSaveDefaults: (BranchDefaults) -> Unit,
    onFormToggleStampAo: (Boolean) -> Unit,
    onFormToggleStampAdmin: (Boolean) -> Unit,
    onFormToggleStampKacab: (Boolean) -> Unit,
    // KopnusCam
    camUiState: MainUiState,
    onCamSaveProfile: (EmployeeProfile) -> Unit,
    onCamSaveGeofence: (GeofenceConfig) -> Unit,
    onCamUpdateStampPrefs: ((StampPreferences) -> StampPreferences) -> Unit,
    onCamUpdatePhotoResolution: (PhotoResolutionOption) -> Unit,
    onCamUpdateJpegQuality: (Int) -> Unit,
    onCamOpenBeautySheet: () -> Unit,
    onCamOpenStampSheet: () -> Unit,
    onCamOpenSecuritySheet: () -> Unit,
    // Kopnus Scan
    scanSettings: ScannerSettings,
    onScanDefaultFilterChange: (ScanFilter) -> Unit,
    onScanDefaultQualityChange: (PdfQuality) -> Unit,
    onScanDefaultPaperSizeChange: (PaperSize) -> Unit,
    onScanAutoSaveToDownloadsChange: (Boolean) -> Unit,
    onScanAdminWhatsAppChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (section != SettingsSection.HUB) {
        BackHandler {
            onSectionChange(SettingsSection.HUB)
        }
    }

    Crossfade(
        targetState = section,
        label = "settings_section_crossfade",
        modifier = modifier.fillMaxSize(),
    ) { current ->
        when (current) {
            SettingsSection.HUB -> {
                SettingsHubMenu(
                    aoProfile = aoProfile,
                    adminRatePercent = adminRatePercent,
                    formSelectedFont = formSelectedFont,
                    scanSettings = scanSettings,
                    darkMode = darkMode,
                    onSelectSection = onSectionChange,
                )
            }

            SettingsSection.OFFICERS -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    KopnusFormTheme(darkTheme = darkMode) {
                        FormSettingsScreen(
                            defaults = formDefaults,
                            selectedFont = formSelectedFont,
                            selectedInk = formSelectedInk,
                            layoutBackupSummary = formLayoutBackupSummary,
                            onSelectFont = onFormSelectFont,
                            onSelectInk = onFormSelectInk,
                            onExportLayoutBackup = onFormExportLayoutBackup,
                            onShareLayoutBackup = onFormShareLayoutBackup,
                            onImportLayoutBackup = onFormImportLayoutBackup,
                            onOpenAbout = {},
                            onSaveDefaults = onFormSaveDefaults,
                            stampAoSignature = formStampAoSignature,
                            stampAdminSignature = formStampAdminSignature,
                            stampKacabSignature = formStampKacabSignature,
                            onToggleStampAo = onFormToggleStampAo,
                            onToggleStampAdmin = onFormToggleStampAdmin,
                            onToggleStampKacab = onFormToggleStampKacab,
                            mode = FormSettingsMode.OFFICERS_ONLY,
                            showHeader = false,
                            showAoIdentityFields = false,
                            topHeaderContent = {
                                CentralAoProfileCard(
                                    aoProfile = aoProfile,
                                    aoSignatureEncoded = aoSignatureEncoded,
                                    aoSignatureSizeLevel = aoSignatureSizeLevel,
                                    onSaveAoProfile = onSaveAoProfile,
                                    onSaveEncodedSignature = onSaveEncodedSignature,
                                    onSaveSignatureSizeLevel = onSaveSignatureSizeLevel,
                                )
                            },
                        )
                    }
                }
            }

            SettingsSection.SIMULATION -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    SimulationSettingsSubPage(
                        adminRatePercent = adminRatePercent,
                        onSaveAdminRatePercent = onSaveAdminRatePercent,
                        onOpenInsuranceMaster = onOpenInsuranceMaster,
                    )
                }
            }

            SettingsSection.FORM -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    KopnusFormTheme(darkTheme = darkMode) {
                        FormSettingsScreen(
                            defaults = formDefaults,
                            selectedFont = formSelectedFont,
                            selectedInk = formSelectedInk,
                            layoutBackupSummary = formLayoutBackupSummary,
                            onSelectFont = onFormSelectFont,
                            onSelectInk = onFormSelectInk,
                            onExportLayoutBackup = onFormExportLayoutBackup,
                            onShareLayoutBackup = onFormShareLayoutBackup,
                            onImportLayoutBackup = onFormImportLayoutBackup,
                            onOpenAbout = {},
                            onSaveDefaults = onFormSaveDefaults,
                            stampAoSignature = formStampAoSignature,
                            stampAdminSignature = formStampAdminSignature,
                            stampKacabSignature = formStampKacabSignature,
                            onToggleStampAo = onFormToggleStampAo,
                            onToggleStampAdmin = onFormToggleStampAdmin,
                            onToggleStampKacab = onFormToggleStampKacab,
                            mode = FormSettingsMode.FORM_LAYOUT_ONLY,
                            showHeader = false,
                        )
                    }
                }
            }

            SettingsSection.CAM -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    KopnusposCamTheme(darkTheme = true) {
                        CamProfileScreen(
                            uiState = camUiState,
                            onSaveProfile = onCamSaveProfile,
                            onSaveGeofence = onCamSaveGeofence,
                            onUpdateStampPrefs = onCamUpdateStampPrefs,
                            onUpdatePhotoResolution = onCamUpdatePhotoResolution,
                            onUpdateJpegQuality = onCamUpdateJpegQuality,
                            onOpenBeautySheet = onCamOpenBeautySheet,
                            onOpenStampSheet = onCamOpenStampSheet,
                            onOpenSecuritySheet = onCamOpenSecuritySheet,
                            showHeader = false,
                            showIdentityFields = false,
                            onOpenCentralAoSettings = { onSectionChange(SettingsSection.OFFICERS) },
                        )
                    }
                }
            }

            SettingsSection.SCAN -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    KopnusScanTheme(darkTheme = darkMode) {
                        ScanSettingsScreen(
                            settings = scanSettings,
                            onDefaultFilterChange = onScanDefaultFilterChange,
                            onDefaultQualityChange = onScanDefaultQualityChange,
                            onDefaultPaperSizeChange = onScanDefaultPaperSizeChange,
                            onAutoCaptureChange = {},
                            onAutoSaveToDownloadsChange = onScanAutoSaveToDownloadsChange,
                            onAdminWhatsAppChange = onScanAdminWhatsAppChange,
                            onBack = { onSectionChange(SettingsSection.HUB) },
                            showHeader = false,
                        )
                    }
                }
            }

            SettingsSection.APP -> {
                SettingsSubPageContainer(
                    title = current.title,
                    subtitle = current.subtitle,
                    onBack = { onSectionChange(SettingsSection.HUB) },
                ) {
                    AppAndBackupSubPage(
                        accountInfo = accountInfo,
                        darkMode = darkMode,
                        adminRatePercent = adminRatePercent,
                        savedSimCount = savedSimCount,
                        savedFormCount = savedFormCount,
                        onToggleDarkMode = onToggleDarkMode,
                        onLockOrSetupAuth = onLockOrSetupAuth,
                        onExportFullBackupToUri = onExportFullBackupToUri,
                        onShareFullBackup = onShareFullBackup,
                        onImportBackupFromUri = onImportBackupFromUri,
                        updateState = updateState,
                        onCheckForUpdate = onCheckForUpdate,
                        onStartUpdateDownload = onStartUpdateDownload,
                        onCancelUpdateDownload = onCancelUpdateDownload,
                        onInstallDownloadedApk = onInstallDownloadedApk,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSubPageContainer(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_subpage_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Setelan",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsHubMenu(
    aoProfile: AoProfile,
    adminRatePercent: Double,
    formSelectedFont: PdfFontOption,
    scanSettings: ScannerSettings,
    darkMode: Boolean,
    onSelectSection: (SettingsSection) -> Unit,
) {
    val hasName = aoProfile.name.isNotBlank()
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val hasName = aoProfile.name.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (hasName) 1.dp else 1.5.dp,
                        color = if (hasName) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                        },
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectSection(SettingsSection.OFFICERS) }
                        .testTag("settings_menu_officers"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(colors = listOf(KopNavyDark, KopNavyRoyal)),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = KopOrangeGlow,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (hasName) aoProfile.name else "Profil AO & Petugas Cabang",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (hasName) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Tersinkron",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (hasName) {
                                    buildString {
                                        append(aoProfile.role.ifBlank { "ACCOUNT OFFICER" })
                                        if (aoProfile.branch.isNotBlank()) append(" • ${aoProfile.branch}")
                                        if (aoProfile.nip.isNotBlank()) append(" • NIP ${aoProfile.nip}")
                                    }
                                } else {
                                    "Lengkapi profil AO agar otomatis sinkron 3 arah"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (hasName) {
                                    "Ubah profil AO, Admin, CCO, Kepala Cabang & TTD"
                                } else {
                                    "Termasuk data Admin, CCO, Kepala Cabang & TTD"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Buka Profil AO & Petugas Cabang",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Pengaturan Fitur",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            item {
                SettingsHubCard(
                    icon = Icons.Rounded.Calculate,
                    title = "Simulasi Pinjaman",
                    subtitle = "Biaya Admin ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Master Tabel Asuransi",
                    accentOrange = false,
                    testTag = "settings_menu_simulation",
                    onClick = { onSelectSection(SettingsSection.SIMULATION) },
                )
            }
            item {
                SettingsHubCard(
                    icon = Icons.Rounded.Description,
                    title = "Formulir A4",
                    subtitle = "Font ${formSelectedFont.displayName} • Tinta PDF & cadangan posisi",
                    accentOrange = false,
                    testTag = "settings_menu_form",
                    onClick = { onSelectSection(SettingsSection.FORM) },
                )
            }
            item {
                SettingsHubCard(
                    icon = Icons.Rounded.CameraAlt,
                    title = "KopnusCam (Kamera & GPS)",
                    subtitle = "Stamp, preset wajah, kualitas foto, Anti Fake GPS & geofence",
                    accentOrange = true,
                    testTag = "settings_menu_cam",
                    onClick = { onSelectSection(SettingsSection.CAM) },
                )
            }
            item {
                val waSummary = if (scanSettings.adminWhatsApp.isNotBlank()) {
                    "WA Admin: ${scanSettings.adminWhatsApp}"
                } else {
                    "WA Admin belum diatur"
                }
                SettingsHubCard(
                    icon = Icons.Rounded.DocumentScanner,
                    title = "Kopnus Scan",
                    subtitle = "$waSummary • ${scanSettings.defaultPaperSize.label} • ${scanSettings.defaultQuality.label}",
                    accentOrange = false,
                    testTag = "settings_menu_scan",
                    onClick = { onSelectSection(SettingsSection.SCAN) },
                )
            }
            item {
                SettingsHubCard(
                    icon = Icons.Rounded.SettingsApplications,
                    title = "Aplikasi & Cadangan",
                    subtitle = "${if (darkMode) "Mode Gelap" else "Mode Terang"} • Backup .json • Cek Update v${BuildConfig.VERSION_NAME}",
                    accentOrange = false,
                    testTag = "settings_menu_app",
                    onClick = { onSelectSection(SettingsSection.APP) },
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsHubCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentOrange: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (accentOrange) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accentOrange) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CentralAoProfileCard(
    aoProfile: AoProfile,
    aoSignatureEncoded: String,
    aoSignatureSizeLevel: Int,
    onSaveAoProfile: (name: String, phone: String, role: String, nip: String, branch: String) -> Unit,
    onSaveEncodedSignature: (String) -> Unit,
    onSaveSignatureSizeLevel: (Int) -> Unit,
) {
    var nameInput by remember(aoProfile.name) { mutableStateOf(aoProfile.name) }
    var roleInput by remember(aoProfile.role) { mutableStateOf(aoProfile.role.ifBlank { "ACCOUNT OFFICER" }) }
    var nipInput by remember(aoProfile.nip) { mutableStateOf(aoProfile.nip) }
    var branchInput by remember(aoProfile.branch) { mutableStateOf(aoProfile.branch) }
    var phoneInput by remember(aoProfile.phone) { mutableStateOf(aoProfile.phone) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Profil & Tanda Tangan AO (Utama)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedTextField(
                value = nameInput.uppercase(),
                onValueChange = { nameInput = it.uppercase() },
                label = { Text("NAMA AO") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ao_name_input"),
            )
            OutlinedTextField(
                value = roleInput,
                onValueChange = { roleInput = it.uppercase() },
                label = { Text("Jabatan") },
                placeholder = { Text("ACCOUNT OFFICER") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ao_role_input"),
            )
            OutlinedTextField(
                value = nipInput,
                onValueChange = { nipInput = it },
                label = { Text("NIP / ID AO (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ao_nip_input"),
            )
            OutlinedTextField(
                value = branchInput,
                onValueChange = { branchInput = it },
                label = { Text("Kantor Cabang / KCP") },
                placeholder = { Text("Contoh: Muara Bungo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ao_branch_input"),
            )
            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it },
                label = { Text("Nomor HP AO") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ao_phone_input"),
            )
            Button(
                onClick = {
                    onSaveAoProfile(
                        nameInput,
                        phoneInput,
                        roleInput.ifBlank { "ACCOUNT OFFICER" },
                        nipInput,
                        branchInput,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_ao_profile_button"),
            ) {
                Text("Simpan Profil AO", fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SignatureSlotCard(
                label = "Tanda Tangan AO",
                subtitle = "Pilih foto dari galeri untuk hapus latar otomatis atau gambar langsung.",
                encoded = aoSignatureEncoded,
                onSave = onSaveEncodedSignature,
                testTagPrefix = "main_ao_sig",
                sizeLevel = aoSignatureSizeLevel,
                onSizeLevelChange = onSaveSignatureSizeLevel,
            )
            Text(
                text = "Isi sekali di sini, otomatis tersinkron ke Simulasi, Formulir (A4), dan stamp foto KopnusCam (Jabatan default: ACCOUNT OFFICER).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SimulationSettingsSubPage(
    adminRatePercent: Double,
    onSaveAdminRatePercent: (Double) -> Unit,
    onOpenInsuranceMaster: () -> Unit,
) {
    var showAdminDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdminDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_admin_fee_setting_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Percent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Biaya Administrasi", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Saat ini: ${LoanCalculator.formatAdminRate(adminRatePercent)}% dari plafond",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "${LoanCalculator.formatAdminRate(adminRatePercent)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenInsuranceMaster)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_insurance_master_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Master Tabel Asuransi", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Edit rate Sendiri, Duda, Janda & Platinum Plus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdminDialog) {
        var rateInput by remember(adminRatePercent) {
            mutableStateOf(LoanCalculator.formatAdminRate(adminRatePercent))
        }
        val parsed = rateInput.replace(',', '.').toDoubleOrNull()
        val isValid = parsed != null && parsed in 0.0..20.0
        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            title = { Text("Atur Biaya Administrasi (%)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Persentase biaya administrasi akan diterapkan ke perhitungan baru dan perbandingan skenario tenor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = { Text("Biaya Administrasi (%)") },
                        suffix = { Text("%") },
                        singleLine = true,
                        isError = rateInput.isNotBlank() && !isValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_fee_rate_input"),
                    )
                    TextButton(
                        onClick = { rateInput = "4" },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Reset ke standar 4%")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        if (parsed != null) {
                            onSaveAdminRatePercent(parsed)
                            showAdminDialog = false
                        }
                    },
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun AppAndBackupSubPage(
    accountInfo: LocalAccountInfo,
    darkMode: Boolean,
    adminRatePercent: Double,
    savedSimCount: Int,
    savedFormCount: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onLockOrSetupAuth: () -> Unit,
    onExportFullBackupToUri: (Uri) -> Unit,
    onShareFullBackup: (String) -> Unit,
    onImportBackupFromUri: (Uri) -> Unit,
    updateState: AppUpdateUiState,
    onCheckForUpdate: () -> Unit,
    onStartUpdateDownload: (AppUpdateInfo) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallDownloadedApk: (java.io.File) -> Unit,
) {
    var showFullBackupDialog by remember { mutableStateOf(false) }
    val fullBackupFileName = remember(savedSimCount, savedFormCount) {
        "KopnusBackup_${savedSimCount}sim_${savedFormCount}form.json"
    }
    val exportFullLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onExportFullBackupToUri(uri)
        showFullBackupDialog = false
    }
    val importAnyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackupFromUri(uri)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DarkMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode Gelap", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Nyaman digunakan di ruangan redup",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("dark_mode_switch"),
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (accountInfo.hasAccount) {
                                        "Kunci Akun AO (${accountInfo.username})"
                                    } else {
                                        "Kunci Keamanan Lokal"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (accountInfo.hasAccount) {
                                        "Kunci aplikasi sekarang & minta login ulang"
                                    } else {
                                        "Opsional: buat password lokal & kartu pemulihan"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onLockOrSetupAuth,
                                modifier = Modifier.testTag("auth_lock_button"),
                            ) {
                                Text(if (accountInfo.hasAccount) "Kunci" else "Atur")
                            }
                        }
                    }
                }
            }

            item {
                BackupRestoreCard(
                    savedSimCount = savedSimCount,
                    savedFormCount = savedFormCount,
                    onExportAll = { showFullBackupDialog = true },
                    onImportAny = {
                        importAnyLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"),
                        )
                    },
                )
            }

            item {
                AppUpdateCard(
                    updateState = updateState,
                    onCheckForUpdate = onCheckForUpdate,
                    onStartDownload = onStartUpdateDownload,
                    onCancelDownload = onCancelUpdateDownload,
                    onInstallApk = onInstallDownloadedApk,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Kontak Pembuat Aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Cendra Gunawan — AO Muara Bungo",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("085373185264", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("chendragunawan095@gmail.com", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "Administrasi ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Mode lokal offline Android • Pastikan hasil akhir diverifikasi dengan ketentuan resmi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showFullBackupDialog) {
        AlertDialog(
            onDismissRequest = { showFullBackupDialog = false },
            title = { Text("Cadangkan Semua Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Export $savedSimCount simulasi dan $savedFormCount berkas formulir ke dalam satu file cadangan .json agar aman saat ganti HP atau reinstall.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { exportFullLauncher.launch(fullBackupFileName) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Simpan ke File (.json)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            showFullBackupDialog = false
                            onShareFullBackup(fullBackupFileName)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Bagikan (WhatsApp / Lainnya)", maxLines = 1)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFullBackupDialog = false }) {
                    Text("Tutup")
                }
            },
        )
    }
}
