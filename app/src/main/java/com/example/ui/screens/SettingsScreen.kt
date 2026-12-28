package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material3.LinearProgressIndicator
import com.example.domain.AoProfile
import com.example.domain.ApkDownloadState
import com.example.domain.AppUpdateCheckState
import com.example.domain.AppUpdateChecker
import com.example.domain.AppUpdateInstaller
import com.example.domain.DEFAULT_ADMIN_RATE_PERCENT
import com.example.domain.InstalledAppIdentity
import com.example.domain.LoanCalculator
import com.example.domain.LocalAccountInfo
import com.example.domain.RemoteAppVersion
import com.example.ui.components.SignaturePadCard
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    aoProfile: AoProfile,
    accountInfo: LocalAccountInfo,
    darkMode: Boolean,
    adminRatePercent: Double,
    savedSimCount: Int = 0,
    savedFormCount: Int = 0,
    onSaveAoProfile: (String, String) -> Unit,
    onSaveSignature: (Bitmap) -> Unit,
    onUnlockSignature: () -> Unit,
    onClearSignature: () -> Unit,
    onSaveAdminRatePercent: (Double) -> Unit,
    onOpenInsuranceMaster: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onLockOrSetupAuth: () -> Unit,
    onExportFullBackupToUri: (Uri) -> Unit = {},
    onShareFullBackup: (String) -> Unit = {},
    onImportBackupFromUri: (Uri) -> Unit = {},
    sharedUpdateState: AppUpdateCheckState? = null,
    onSharedUpdateStateChange: ((AppUpdateCheckState) -> Unit)? = null,
    sharedDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onStartInAppDownload: ((RemoteAppVersion) -> Unit)? = null,
    onCancelInAppDownload: (() -> Unit)? = null,
    onInstallReadyApk: ((ApkDownloadState.ReadyToInstall) -> Unit)? = null,
    onCleanupTempApk: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameInput by remember(aoProfile.name) { mutableStateOf(aoProfile.name) }
    var phoneInput by remember(aoProfile.phone) { mutableStateOf(aoProfile.phone) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var showFullBackupDialog by remember { mutableStateOf(false) }
    var localUpdateState by remember { mutableStateOf<AppUpdateCheckState>(AppUpdateCheckState.Idle) }
    val updateState = sharedUpdateState ?: localUpdateState
    val setUpdateState: (AppUpdateCheckState) -> Unit = onSharedUpdateStateChange ?: { localUpdateState = it }
    val appIdentity = remember(context) { AppUpdateChecker.getInstalledIdentity(context) }

    val fullBackupFileName = remember(savedSimCount, savedFormCount) {
        "KopnusBackup_${savedSimCount}sim_${savedFormCount}form.json"
    }
    val exportFullLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportFullBackupToUri(uri)
        showFullBackupDialog = false
    }
    val importAnyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackupFromUri(uri)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AO Profile & Signature
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Profil & Tanda Tangan AO",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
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
                                .testTag("settings_ao_name_input")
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
                                .testTag("settings_ao_phone_input")
                        )

                        Button(
                            onClick = { onSaveAoProfile(nameInput, phoneInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_ao_profile_button")
                        ) {
                            Text("Simpan Profil AO")
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Tanda Tangan AO (ditampilkan pada laporan PDF)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        SignaturePadCard(
                            signaturePath = aoProfile.signaturePath,
                            isLocked = aoProfile.signatureLocked,
                            onSaveSignature = onSaveSignature,
                            onUnlock = onUnlockSignature,
                            onClearSaved = onClearSignature
                        )
                        Text(
                            text = "Gambar tanda tangan lokal, bukan tanda tangan elektronik tersertifikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Master Table, Theme & Local Security
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdminDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_admin_fee_setting_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Percent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Biaya Administrasi",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Saat ini: ${LoanCalculator.formatAdminRate(adminRatePercent)}% dari plafond",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${LoanCalculator.formatAdminRate(adminRatePercent)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenInsuranceMaster)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_insurance_master_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Master Tabel Asuransi",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Edit rate Sendiri, Duda, Janda & Platinum Plus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DarkMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode Gelap",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Nyaman digunakan di ruangan redup",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (accountInfo.hasAccount) "Kunci Akun AO (${accountInfo.username})" else "Kunci Keamanan Lokal",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (accountInfo.hasAccount) "Kunci aplikasi sekarang & minta login ulang" else "Opsional: buat password lokal & kartu pemulihan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onLockOrSetupAuth,
                                modifier = Modifier.testTag("auth_lock_button")
                            ) {
                                Text(if (accountInfo.hasAccount) "Kunci" else "Atur")
                            }
                        }
                    }
                }
            }

            // Unified Backup & Restore Card (Simulasi + Formulir)
            item {
                BackupRestoreCard(
                    savedSimCount = savedSimCount,
                    savedFormCount = savedFormCount,
                    onExportAll = { showFullBackupDialog = true },
                    onImportAny = {
                        importAnyLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                        )
                    }
                )
            }

            // In-Place App Update Card
            item {
                AppUpdateCard(
                    appIdentity = appIdentity,
                    updateState = updateState,
                    downloadState = sharedDownloadState,
                    onCheckUpdate = {
                        if (updateState !is AppUpdateCheckState.Checking) {
                            scope.launch {
                                setUpdateState(AppUpdateCheckState.Checking)
                                val result = AppUpdateChecker.checkForUpdate(appIdentity.signingSha256)
                                if (result !is AppUpdateCheckState.Error) {
                                    AppUpdateChecker.markCheckedNow(context)
                                }
                                setUpdateState(result)
                            }
                        }
                    },
                    onCopyFingerprint = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("Kopnus SHA-256", appIdentity.signingSha256)
                        )
                        Toast.makeText(context, "Sidik kunci SHA-256 disalin.", Toast.LENGTH_SHORT).show()
                    },
                    onStartDownload = { remote ->
                        if (onStartInAppDownload != null) {
                            onStartInAppDownload(remote)
                        } else {
                            AppUpdateChecker.openUpdateDownload(context = context, remote = remote)
                        }
                    },
                    onCancelDownload = { onCancelInAppDownload?.invoke() },
                    onInstallReady = { ready -> onInstallReadyApk?.invoke(ready) },
                    onCleanupTemp = { onCleanupTempApk?.invoke() },
                    onRequestUpdateWhatsApp = { remote ->
                        AppUpdateChecker.requestUpdateViaWhatsApp(
                            context = context,
                            localIdentity = appIdentity,
                            remote = remote,
                            aoName = aoProfile.name
                        )
                    }
                )
            }

            // Developer Contact Card (from original PWA)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Kontak Pembuat Aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Cendra Gunawan — AO Muara Bungo",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("085373185264", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("chendragunawan095@gmail.com", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "Administrasi ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Mode lokal offline Android • Pastikan hasil akhir diverifikasi dengan ketentuan resmi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAdminDialog) {
        var adminInput by remember(adminRatePercent) {
            mutableStateOf(LoanCalculator.formatAdminRate(adminRatePercent))
        }
        var adminError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            title = { Text("Atur Biaya Administrasi (%)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Persentase biaya administrasi akan diterapkan ke perhitungan baru dan perbandingan skenario tenor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = adminInput,
                        onValueChange = {
                            adminInput = it
                            adminError = ""
                        },
                        label = { Text("Biaya Administrasi (%)") },
                        suffix = { Text("%") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_rate_input")
                    )
                    if (adminError.isNotBlank()) {
                        Text(
                            text = adminError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(
                        onClick = {
                            adminInput = LoanCalculator.formatAdminRate(DEFAULT_ADMIN_RATE_PERCENT)
                            adminError = ""
                        },
                        modifier = Modifier.testTag("admin_rate_reset_button")
                    ) {
                        Text("Reset ke standar 4%")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = LoanCalculator.parsePercent(adminInput)
                        if (parsed == null || parsed !in 0.0..25.0) {
                            adminError = "Masukkan angka valid antara 0% sampai 25%."
                        } else {
                            onSaveAdminRatePercent(parsed)
                            showAdminDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.testTag("admin_rate_save_button")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showAdminDialog = false },
                    modifier = Modifier.testTag("admin_rate_cancel_button")
                ) {
                    Text("Batal")
                }
            }
        )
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { exportFullLauncher.launch(fullBackupFileName) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_full_backup_save_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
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
                            .height(48.dp)
                            .testTag("settings_full_backup_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan (WhatsApp / Lainnya)", maxLines = 1)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFullBackupDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun BackupRestoreCard(
    savedSimCount: Int,
    savedFormCount: Int,
    onExportAll: () -> Unit,
    onImportAny: () -> Unit
) {
    val hasAny = savedSimCount > 0 || savedFormCount > 0
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cadangan & Pulihkan Data",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$savedSimCount Simulasi • $savedFormCount Formulir",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Simpan seluruh laporan simulasi dan formulir nasabah ke file .json. Saat import, aplikasi otomatis mengenali file gabungan, simulasi saja, atau formulir saja.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportAll,
                    enabled = hasAny,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_export_all_backup_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export", maxLines = 1)
                }
                Button(
                    onClick = onImportAny,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_import_all_backup_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AppUpdateCard(
    appIdentity: InstalledAppIdentity,
    updateState: AppUpdateCheckState,
    downloadState: ApkDownloadState,
    onCheckUpdate: () -> Unit,
    onCopyFingerprint: () -> Unit,
    onStartDownload: (RemoteAppVersion) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallReady: (ApkDownloadState.ReadyToInstall) -> Unit,
    onCleanupTemp: () -> Unit,
    onRequestUpdateWhatsApp: (RemoteAppVersion) -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pembaruan Aplikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Versi terpasang: ${AppUpdateChecker.currentVersionLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Update diunduh langsung ke ruang privat di dalam aplikasi (tidak masuk folder Download) dan otomatis terhapus setelah instalasi selesai. Data nasabah tetap aman selama ID paket & kunci tanda tangan sama.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Installed package & signing key fingerprint for verifying seamless in-place updates
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "ID Paket: ${appIdentity.applicationId}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Kunci SHA-256: ${appIdentity.signingSha256Short}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onCopyFingerprint,
                        modifier = Modifier.testTag("copy_signing_fingerprint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin sidik kunci SHA-256",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            when (updateState) {
                AppUpdateCheckState.Idle -> Unit
                AppUpdateCheckState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Memeriksa versi terbaru di GitHub...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is AppUpdateCheckState.UpToDate -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Aplikasi sudah versi terbaru (v${updateState.currentVersionName}).",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                is AppUpdateCheckState.UpdateAvailable -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pembaruan tersedia: v${updateState.remote.versionName} (Build ${updateState.remote.versionCode})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = updateState.remote.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (updateState.isSignatureMismatch) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Kunci tanda tangan APK berbeda dengan aplikasi terpasang. Cadangkan data terlebih dahulu sebelum memperbarui.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                is AppUpdateCheckState.Error -> {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCheckUpdate,
                    enabled = updateState !is AppUpdateCheckState.Checking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_update_button")
                ) {
                    Text("Cek Update", maxLines = 1)
                }
                if (updateState is AppUpdateCheckState.UpdateAvailable) {
                    val canInstallNow = AppUpdateInstaller.canRequestPackageInstalls(context)
                    when (downloadState) {
                        is ApkDownloadState.Downloading -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (downloadState.progress != null) {
                                        LinearProgressIndicator(
                                            progress = { downloadState.progress },
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    val pctText = downloadState.progress?.let { "${(it * 100).toInt()}% • " }.orEmpty()
                                    val sizeText = if (downloadState.totalBytes > 0L) {
                                        "${AppUpdateInstaller.formatMegabytes(downloadState.downloadedBytes)} / ${AppUpdateInstaller.formatMegabytes(downloadState.totalBytes)}"
                                    } else {
                                        AppUpdateInstaller.formatMegabytes(downloadState.downloadedBytes)
                                    }
                                    Text(
                                        text = "Mengunduh di dalam aplikasi… $pctText$sizeText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = onCancelDownload,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("cancel_in_app_download_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Batalkan Unduhan", maxLines = 1)
                                    }
                                }
                            }
                        }
                        is ApkDownloadState.ReadyToInstall -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (canInstallNow) {
                                        "APK siap dipasang (${AppUpdateInstaller.formatMegabytes(downloadState.sizeBytes)}). File akan terhapus otomatis setelah update selesai."
                                    } else {
                                        "APK siap (${AppUpdateInstaller.formatMegabytes(downloadState.sizeBytes)}). Aktifkan izin pemasangan sekali saja agar aplikasi bisa memperbarui langsung."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Button(
                                onClick = { onInstallReady(downloadState) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("install_ready_apk_button")
                            ) {
                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (canInstallNow) "Pasang Update Sekarang" else "Izinkan & Pasang Update",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onCleanupTemp,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("delete_temp_apk_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Hapus File Sementara", maxLines = 1)
                            }
                        }
                        is ApkDownloadState.Failed -> {
                            Text(
                                text = downloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(
                                onClick = { onStartDownload(updateState.remote) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("download_update_github_button")
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Unduh Ulang di Aplikasi", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        ApkDownloadState.Idle -> {
                            Button(
                                onClick = { onStartDownload(updateState.remote) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("download_update_github_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Unduh & Update (Dalam Aplikasi)", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onRequestUpdateWhatsApp(updateState.remote) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("request_update_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Minta Update via WhatsApp", maxLines = 1)
                    }
                }
            }
        }
    }
}

