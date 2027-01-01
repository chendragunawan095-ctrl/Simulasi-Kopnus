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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.cam.data.model.ActivityPresets
import com.example.cam.data.model.BeautyPreset
import com.example.cam.data.model.BeautySettings
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.StampPosition
import com.example.cam.data.model.StampPreferences
import com.example.cam.data.model.StampStyle
import com.example.cam.ui.theme.CorporateNavy
import com.example.cam.ui.theme.NavyOutline
import com.example.cam.ui.theme.NavySurface
import com.example.cam.ui.theme.PosOrange
import com.example.cam.ui.theme.PosOrangeSoft
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SlateMuted
import com.example.cam.ui.theme.StampCorporateNavy
import com.example.cam.ui.theme.StampPosOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeautyBottomSheet(
    beauty: BeautySettings,
    onSelectPreset: (BeautyPreset) -> Unit,
    onResetPreset: () -> Unit,
    onUpdateSliders: (
        smooth: Float?,
        brighten: Float?,
        warmth: Float?,
        deShine: Float?,
        clarity: Float?,
        temperature: Float?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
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
                .verticalScroll(rememberScrollState())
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
                    Icon(
                        imageVector = Icons.Rounded.FaceRetouchingNatural,
                        contentDescription = null,
                        tint = PosOrange,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.beauty_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureIvory,
                    )
                    Text(
                        text = stringResource(R.string.beauty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (beauty.isEnabled) PosOrange else NavySurface,
                ) {
                    Text(
                        text = "${beauty.overallPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureIvory,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Preset Wajah (8 Pilihan)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMuted,
                )
                TextButton(
                    onClick = onResetPreset,
                    modifier = Modifier.testTag("beauty_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = PosOrangeSoft,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Atur Ulang", color = PosOrangeSoft, fontSize = 12.sp)
                }
            }

            BeautyPreset.entries.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPresets.forEach { preset ->
                        val selected = beauty.preset == preset
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PosOrange else NavySurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) PosOrange else NavyOutline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectPreset(preset) }
                                .testTag("beauty_preset_${preset.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureIvory,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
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

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Penyesuaian Detail",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted,
            )

            BeautySliderRow(
                label = stringResource(R.string.beauty_smooth_label),
                value = beauty.smoothLevel,
                onValueChange = { onUpdateSliders(it, null, null, null, null, null) },
                testTag = "beauty_slider_smooth",
            )
            BeautySliderRow(
                label = stringResource(R.string.beauty_bright_label),
                value = beauty.brightenLevel,
                onValueChange = { onUpdateSliders(null, it, null, null, null, null) },
                testTag = "beauty_slider_brighten",
            )
            BeautySliderRow(
                label = stringResource(R.string.beauty_warm_label),
                value = beauty.warmthLevel,
                onValueChange = { onUpdateSliders(null, null, it, null, null, null) },
                testTag = "beauty_slider_warmth",
            )
            BeautySliderRow(
                label = "Kurangi Kilap / Minyak",
                value = beauty.deShineLevel,
                onValueChange = { onUpdateSliders(null, null, null, it, null, null) },
                testTag = "beauty_slider_deshine",
            )
            BeautySliderRow(
                label = "Beningkan Mata & Detail",
                value = beauty.clarityLevel,
                onValueChange = { onUpdateSliders(null, null, null, null, it, null) },
                testTag = "beauty_slider_clarity",
            )
            BeautyTempSliderRow(
                label = "Suhu Warna (Sejuk – Hangat)",
                value = beauty.temperature,
                onValueChange = { onUpdateSliders(null, null, null, null, null, it) },
                testTag = "beauty_slider_temperature",
            )

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("beauty_sheet_done"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Terapkan Efek")
            }
        }
    }
}

@Composable
private fun BeautySliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PureIvory,
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = PosOrangeSoft,
                fontSize = 12.sp,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = PosOrange,
                activeTrackColor = PosOrange,
                inactiveTrackColor = NavyOutline,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun BeautyTempSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val valueText = when {
        value > 0.03f -> "Hangat +${(value * 100).toInt()}"
        value < -0.03f -> "Sejuk ${(value * 100).toInt()}"
        else -> "Netral"
    }
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PureIvory,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = PosOrangeSoft,
                fontSize = 12.sp,
            )
        }
        Slider(
            value = value,
            valueRange = -1f..1f,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = PosOrange,
                activeTrackColor = PosOrange,
                inactiveTrackColor = NavyOutline,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

internal fun stampStyleSwatch(style: StampStyle): Pair<Color, Color> = when (style) {
    StampStyle.FROST_STAMP -> StampPosOrange to Color(0xFFDCD8D3)
    StampStyle.SLIM_RIBBON -> StampPosOrange to Color(0xFF232830)
    StampStyle.TACTICAL_HUD -> StampPosOrange to Color(0xFF0B1A2D)
    StampStyle.CORP_FRAME -> StampPosOrange to Color(0xFF0D2D57)
    StampStyle.MAP_MODERN -> StampPosOrange to Color(0xFF172E4E)
    StampStyle.POS_OFFICIAL -> StampPosOrange to PureIvory
    StampStyle.GLASS -> StampPosOrange to StampCorporateNavy
    StampStyle.COMPLETE_PRO -> StampPosOrange to Color(0xFF102E59)
    StampStyle.MINIMAL -> Color(0xFFFF8847) to Color(0xFF06152B)
    StampStyle.BANNER -> StampPosOrange to Color(0xFF0B2244)
    StampStyle.GAUL_VIBE -> Color(0xFFFF934F) to StampPosOrange
    StampStyle.POLAROID -> Color(0xFFFFF7EF) to StampPosOrange
    StampStyle.BADGE_SEAL -> StampPosOrange to Color(0xFF0B2244)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StampStyleBottomSheet(
    stamp: StampPreferences,
    onSelectStyle: (StampStyle) -> Unit,
    onSelectPosition: (StampPosition) -> Unit,
    onUpdatePrefs: ((StampPreferences) -> StampPreferences) -> Unit,
    onDismiss: () -> Unit,
) {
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = PosOrange)
                Text(
                    text = stringResource(R.string.stamp_style_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureIvory,
                )
            }

            Text(
                text = "Desain Watermark Stamp (${StampStyle.entries.size} Model)",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted,
            )

            StampStyle.entries.chunked(2).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowStyles.forEach { style ->
                        val selected = stamp.style == style
                        val (swatchA, swatchB) = stampStyleSwatch(style)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PosOrange.copy(alpha = 0.22f) else NavySurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) PosOrange else NavyOutline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectStyle(style) }
                                .testTag("stamp_style_${style.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(swatchB)
                                        .border(3.dp, swatchA, CircleShape),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = style.subtitle,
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
                                        tint = PosOrange,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Posisi pada Foto",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StampPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = stamp.position == pos,
                        onClick = { onSelectPosition(pos) },
                        label = { Text(pos.label, fontSize = 12.sp) },
                        leadingIcon = if (stamp.position == pos) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PosOrange,
                            selectedLabelColor = PureIvory,
                            selectedLeadingIconColor = PureIvory,
                            containerColor = NavySurface,
                            labelColor = PureIvory,
                        ),
                        modifier = Modifier.testTag("stamp_pos_${pos.id}"),
                    )
                }
            }

            QuickToggleLine(
                label = stringResource(R.string.pref_show_logo),
                checked = stamp.showLogo,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showLogo = checked) } },
            )
            QuickToggleLine(
                label = "Tampilkan Peta Mini Koordinat",
                checked = stamp.showMiniMap,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showMiniMap = checked) } },
            )
            QuickToggleLine(
                label = stringResource(R.string.pref_show_seconds),
                checked = stamp.showSeconds,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showSeconds = checked) } },
            )
            QuickToggleLine(
                label = stringResource(R.string.pref_show_altitude),
                checked = stamp.showAltitude,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showAltitude = checked) } },
            )
            QuickToggleLine(
                label = stringResource(R.string.pref_show_compass),
                checked = stamp.showCompass,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showCompass = checked) } },
            )
            QuickToggleLine(
                label = "Cetak Kode Verifikasi SHA-256",
                checked = stamp.showVerificationCode,
                onCheckedChange = { checked -> onUpdatePrefs { it.copy(showVerificationCode = checked) } },
            )
        }
    }
}

@Composable
private fun QuickToggleLine(
    label: String,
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
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PureIvory,
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityNoteSheet(
    currentNote: String,
    onSelectNote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var customNote by remember(currentNote) { mutableStateOf(currentNote) }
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
            Text(
                text = "Pilih Keterangan Kegiatan",
                style = MaterialTheme.typography.titleLarge,
                color = PureIvory,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActivityPresets.items.forEach { preset ->
                    FilterChip(
                        selected = customNote == preset,
                        onClick = { onSelectNote(preset) },
                        label = { Text(preset) },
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
                value = customNote,
                onValueChange = { customNote = it },
                label = { Text(stringResource(R.string.activity_custom_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_custom_input"),
            )
            Button(
                onClick = { onSelectNote(customNote) },
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("activity_save_button"),
            ) {
                Text("Gunakan Keterangan")
            }
        }
    }
}

@Composable
fun WelcomeProfileDialog(
    initialProfile: EmployeeProfile,
    onSave: (EmployeeProfile) -> Unit,
    onSkip: () -> Unit,
) {
    var name by remember { mutableStateOf(initialProfile.name) }
    var nip by remember { mutableStateOf(initialProfile.nip) }
    var branch by remember { mutableStateOf(initialProfile.branch) }

    Dialog(onDismissRequest = onSkip) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CorporateNavy,
            tonalElevation = 8.dp,
            modifier = Modifier.border(1.dp, NavyOutline, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PosOrange.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = PosOrange)
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.welcome_profile_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = PureIvory,
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = PosOrangeSoft,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.welcome_profile_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_employee_name)) },
                    placeholder = { Text(stringResource(R.string.field_employee_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_name_input"),
                )
                OutlinedTextField(
                    value = nip,
                    onValueChange = { nip = it },
                    label = { Text(stringResource(R.string.field_employee_nip)) },
                    placeholder = { Text(stringResource(R.string.field_employee_nip_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    label = { Text(stringResource(R.string.field_branch_name)) },
                    placeholder = { Text(stringResource(R.string.field_branch_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("welcome_skip_button"),
                    ) {
                        Text(stringResource(R.string.welcome_skip), color = PureIvory)
                    }
                    Button(
                        onClick = {
                            onSave(
                                initialProfile.copy(
                                    name = name.trim(),
                                    nip = nip.trim(),
                                    branch = branch.trim(),
                                ),
                            )
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PosOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("welcome_save_button"),
                    ) {
                        Text(stringResource(R.string.welcome_save))
                    }
                }
            }
        }
    }
}
