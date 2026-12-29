package com.example.cam.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cam.data.model.DeviceCameraCapabilities
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceConfig
import com.example.cam.data.model.PhotoQualitySettings
import com.example.cam.data.model.PhotoResolutionOption
import com.example.cam.data.model.StampPreferences
import com.example.cam.ui.MainUiState
import com.example.cam.ui.components.KopnusposEmblemBadge
import com.example.cam.ui.components.LiveStampOverlay
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.DeepObsidian
import com.example.cam.ui.theme.GpsEmerald
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.NavySurface
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PosOrangeSoft
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted
import com.example.cam.ui.theme.SoftFrost

@Composable
fun ProfileScreen(
    uiState: MainUiState,
    onSaveProfile: (EmployeeProfile) -> Unit,
    onSaveGeofence: (GeofenceConfig) -> Unit,
    onUpdateStampPrefs: ((StampPreferences) -> StampPreferences) -> Unit,
    onUpdatePhotoResolution: (PhotoResolutionOption) -> Unit,
    onUpdateJpegQuality: (Int) -> Unit,
    onOpenBeautySheet: () -> Unit,
    onOpenStampSheet: () -> Unit,
    onOpenSecuritySheet: () -> Unit,
    onExitCam: (() -> Unit)? = null,
    showHeader: Boolean = true,
    showIdentityFields: Boolean = true,
    onOpenCentralAoSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(uiState.profile.name) }
    var nip by remember { mutableStateOf(uiState.profile.nip) }
    var role by remember { mutableStateOf(uiState.profile.role) }
    var branch by remember { mutableStateOf(uiState.profile.branch) }
    var defaultActivity by remember { mutableStateOf(uiState.profile.defaultActivity) }
    var showNameError by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.profile) {
        name = uiState.profile.name
        nip = uiState.profile.nip
        role = uiState.profile.role
        branch = uiState.profile.branch
        defaultActivity = uiState.profile.defaultActivity
    }

    val previewProfile = EmployeeProfile(
        name = name,
        nip = nip,
        role = role,
        branch = branch,
        defaultActivity = defaultActivity,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .then(if (showHeader) Modifier.statusBarsPadding() else Modifier)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (showHeader && onExitCam != null) {
                Surface(
                    onClick = onExitCam,
                    shape = RoundedCornerShape(50),
                    color = PosOrange,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cam_profile_exit_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Menu Utama",
                            tint = PureIvory,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Kembali ke Menu Utama",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureIvory,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (showHeader) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KopnusposEmblemBadge(sizeDp = 40)
                    Column {
                        Text(
                            text = stringResource(R.string.profile_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureIvory,
                        )
                        Text(
                            text = stringResource(R.string.profile_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                }
            }

            // Live stamp preview card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(204.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NavySurface)
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp)),
            ) {
                LiveStampOverlay(
                    timestampMillis = uiState.currentTimeMillis,
                    gps = uiState.gps,
                    profile = previewProfile,
                    activityNote = defaultActivity.ifBlank { "Kunjungan Nasabah" },
                    visitInfo = uiState.visitInfo,
                    geofence = uiState.geofenceEvaluation,
                    preferences = uiState.stamp,
                    onEditProfileClick = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Identity form card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CorporateNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PosOrange,
                        unfocusedBorderColor = NavyOutline,
                        focusedLabelColor = PosOrangeSoft,
                        unfocusedLabelColor = SlateMuted,
                        focusedTextColor = PureIvory,
                        unfocusedTextColor = PureIvory,
                    )

                    if (showIdentityFields) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                if (showNameError && it.isNotBlank()) showNameError = false
                            },
                            label = { Text(stringResource(R.string.field_employee_name)) },
                            placeholder = { Text(stringResource(R.string.field_employee_name_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = PosOrange) },
                            isError = showNameError,
                            supportingText = if (showNameError) {
                                { Text(stringResource(R.string.pref_name_required)) }
                            } else null,
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input"),
                        )

                        OutlinedTextField(
                            value = nip,
                            onValueChange = { nip = it },
                            label = { Text(stringResource(R.string.field_employee_nip)) },
                            placeholder = { Text(stringResource(R.string.field_employee_nip_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = SlateMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_nip_input"),
                        )

                        OutlinedTextField(
                            value = role,
                            onValueChange = { role = it },
                            label = { Text(stringResource(R.string.field_employee_role)) },
                            placeholder = { Text(stringResource(R.string.field_employee_role_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Work, contentDescription = null, tint = SlateMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = branch,
                            onValueChange = { branch = it },
                            label = { Text(stringResource(R.string.field_branch_name)) },
                            placeholder = { Text(stringResource(R.string.field_branch_name_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Business, contentDescription = null, tint = SlateMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NavySurface,
                            border = BorderStroke(1.dp, PosOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name.ifBlank { "Data AO belum diisi" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureIvory,
                                    )
                                    Text(
                                        text = buildString {
                                            append(role.ifBlank { "ACCOUNT OFFICER" })
                                            if (branch.isNotBlank()) append(" • $branch")
                                            if (nip.isNotBlank()) append(" • NIP $nip")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted,
                                    )
                                }
                                if (onOpenCentralAoSettings != null) {
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onOpenCentralAoSettings,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, PosOrange),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Ubah AO", color = PosOrangeSoft, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = defaultActivity,
                        onValueChange = { defaultActivity = it },
                        label = { Text(stringResource(R.string.field_default_note)) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (showIdentityFields && name.trim().isEmpty()) {
                                showNameError = true
                            } else {
                                onSaveProfile(previewProfile)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_save_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showIdentityFields) stringResource(R.string.pref_save_button) else "Simpan Catatan Aktivitas",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Stamp & Beauty quick settings card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CorporateNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_stamp_prefs),
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIvory,
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavySurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(onClick = onOpenBeautySheet),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PosOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Wajah: ${uiState.beauty.preset.label}", style = MaterialTheme.typography.labelMedium, color = PureIvory)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavySurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(onClick = onOpenStampSheet),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text("Stamp: ${uiState.stamp.style.label}", style = MaterialTheme.typography.labelMedium, color = PureIvory, maxLines = 1)
                            }
                        }
                    }

                    HorizontalDivider(color = NavyOutline, modifier = Modifier.padding(vertical = 6.dp))

                    SettingToggleRow(
                        title = stringResource(R.string.pref_show_logo),
                        checked = uiState.stamp.showLogo,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showLogo = c) } },
                    )
                    SettingToggleRow(
                        title = "Tampilkan Peta Mini Koordinat",
                        checked = uiState.stamp.showMiniMap,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showMiniMap = c) } },
                    )
                    SettingToggleRow(
                        title = stringResource(R.string.pref_show_seconds),
                        checked = uiState.stamp.showSeconds,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showSeconds = c) } },
                    )
                    SettingToggleRow(
                        title = stringResource(R.string.pref_show_altitude),
                        checked = uiState.stamp.showAltitude,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showAltitude = c) } },
                    )
                    SettingToggleRow(
                        title = stringResource(R.string.pref_show_compass),
                        checked = uiState.stamp.showCompass,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showCompass = c) } },
                    )
                    SettingToggleRow(
                        title = stringResource(R.string.pref_shutter_sound),
                        checked = uiState.stamp.shutterFeedback,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(shutterFeedback = c) } },
                    )
                    HorizontalDivider(color = NavyOutline, modifier = Modifier.padding(vertical = 4.dp))
                    SettingToggleRow(
                        title = "Blokir Otomatis Fake GPS",
                        checked = uiState.stamp.strictAntiFakeGps,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(strictAntiFakeGps = c) } },
                    )
                    SettingToggleRow(
                        title = "Cetak Kode Verifikasi SHA-256",
                        checked = uiState.stamp.showVerificationCode,
                        onCheckedChange = { c -> onUpdateStampPrefs { it.copy(showVerificationCode = c) } },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavySurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable(onClick = onOpenSecuritySheet)
                            .testTag("profile_security_status_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Status Keamanan GPS",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureIvory,
                            )
                            Text(
                                text = "${uiState.gps.security.level.label} (${uiState.gps.security.trustScore})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.gps.security.isBlocked) {
                                    com.example.cam.ui.theme.GpsCoral
                                } else if (uiState.gps.security.flags.isNotEmpty()) {
                                    com.example.cam.ui.theme.GpsAmber
                                } else {
                                    GpsEmerald
                                },
                            )
                        }
                    }
                }
            }

            // Photo Storage Quality Card (adaptive per device sensor)
            PhotoQualityConfigCard(
                settings = uiState.photoQuality,
                caps = uiState.deviceCameraCaps,
                onSelectResolution = onUpdatePhotoResolution,
                onChangeJpegQuality = onUpdateJpegQuality,
            )

            // Geofencing Kantor Cabang / KCP Card
            GeofenceConfigCard(
                config = uiState.geofenceConfig,
                gps = uiState.gps,
                evaluation = uiState.geofenceEvaluation,
                onSave = onSaveGeofence,
            )

            // Storage & Privacy footer
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = PosOrange, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${stringResource(R.string.storage_location_label)}: ${stringResource(R.string.storage_location_value)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureIvory,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = GpsEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GeofenceConfigCard(
    config: GeofenceConfig,
    gps: com.example.cam.data.model.GpsData,
    evaluation: com.example.cam.data.model.GeofenceEvaluation,
    onSave: (GeofenceConfig) -> Unit,
) {
    var enabled by remember(config) { mutableStateOf(config.enabled) }
    var label by remember(config) { mutableStateOf(config.label) }
    var targetLat by remember(config) { mutableStateOf(config.targetLat) }
    var targetLon by remember(config) { mutableStateOf(config.targetLon) }
    var radius by remember(config) { mutableStateOf(config.radiusMeters) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CorporateNavy,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NavyOutline, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Geofencing Kantor Cabang",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIvory,
                    )
                    Text(
                        text = if (evaluation.isActive) evaluation.statusText else "Tandai otomatis Dalam / Luar Area cabang",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            evaluation.isActive && evaluation.insideRadius -> GpsEmerald
                            evaluation.isActive -> com.example.cam.ui.theme.GpsAmber
                            else -> SlateMuted
                        },
                    )
                }
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            if (enabled) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nama Kantor / KCP") },
                    placeholder = { Text("Contoh: KC Bandung") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PosOrange,
                        unfocusedBorderColor = NavyOutline,
                        focusedTextColor = PureIvory,
                        unfocusedTextColor = PureIvory,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = if (targetLat != null && targetLon != null) {
                        "Titik Cabang: ${String.format(java.util.Locale.US, "%.6f, %.6f", targetLat, targetLon)}"
                    } else {
                        "Titik Cabang belum disetel"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (targetLat != null) GpsEmerald else SlateMuted,
                )

                OutlinedButton(
                    onClick = {
                        if (gps.latitude != null && gps.longitude != null) {
                            targetLat = gps.latitude
                            targetLon = gps.longitude
                        }
                    },
                    enabled = gps.hasCoordinates,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("geofence_use_current_location"),
                ) {
                    Text(
                        text = if (gps.hasCoordinates) "Gunakan Lokasi Saya Saat Ini" else "Menunggu Sinyal GPS…",
                        color = PureIvory,
                    )
                }

                Text(
                    text = "Radius Area: ${radius.toInt()} meter",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureIvory,
                )
                Slider(
                    value = radius,
                    onValueChange = { radius = it },
                    valueRange = 50f..1000f,
                    colors = SliderDefaults.colors(
                        thumbColor = PosOrange,
                        activeTrackColor = PosOrange,
                        inactiveTrackColor = NavyOutline,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100f, 200f, 500f).forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(radius - preset) < 10f,
                            onClick = { radius = preset },
                            label = { Text("${preset.toInt()}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PosOrange,
                                selectedLabelColor = PureIvory,
                                containerColor = NavySurface,
                                labelColor = PureIvory,
                            ),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        GeofenceConfig(
                            enabled = enabled,
                            label = label,
                            targetLat = targetLat,
                            targetLon = targetLon,
                            radiusMeters = radius,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("geofence_save_button"),
            ) {
                Text("Simpan Geofence", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PhotoQualityConfigCard(
    settings: PhotoQualitySettings,
    caps: DeviceCameraCapabilities,
    onSelectResolution: (PhotoResolutionOption) -> Unit,
    onChangeJpegQuality: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CorporateNavy,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, PosOrange.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    Icon(
                        imageVector = Icons.Rounded.HighQuality,
                        contentDescription = null,
                        tint = PosOrange,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kualitas Penyimpanan Foto",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIvory,
                    )
                    Text(
                        text = "Menyesuaikan batas kamera masing-masing HP",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PosOrange,
                ) {
                    Text(
                        text = settings.badgeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureIvory,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(12.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Kamera Belakang maks: ${caps.backMax.summaryLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureIvory,
                    )
                    Text(
                        text = "Kamera Depan maks: ${caps.frontMax.summaryLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftFrost.copy(alpha = 0.85f),
                    )
                }
            }

            PhotoResolutionOption.entries.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { option ->
                        val selected = settings.resolution == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PosOrange else NavySurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) PosOrange else NavyOutline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectResolution(option) }
                                .testTag("quality_res_${option.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureIvory,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = option.subtitle,
                                        fontSize = 10.sp,
                                        color = if (selected) PosOrangeSoft else SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = PureIvory,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Kualitas Kompresi JPEG",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureIvory,
                    )
                    Text(
                        text = if (settings.safeJpegQuality >= 98) {
                            "${settings.safeJpegQuality}% • Tertinggi"
                        } else {
                            "${settings.safeJpegQuality}%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = PosOrangeSoft,
                    )
                }
                Slider(
                    value = settings.safeJpegQuality.toFloat(),
                    valueRange = 75f..100f,
                    steps = 4,
                    onValueChange = { onChangeJpegQuality(it.toInt()) },
                    colors = SliderDefaults.colors(
                        thumbColor = PosOrange,
                        activeTrackColor = PosOrange,
                        inactiveTrackColor = NavyOutline,
                    ),
                    modifier = Modifier.testTag("quality_jpeg_slider"),
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = PureIvory)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
