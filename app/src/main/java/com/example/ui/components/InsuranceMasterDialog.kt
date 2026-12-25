package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.DefaultInsuranceTables
import com.example.domain.InsuranceTableMap
import com.example.domain.LoanCalculator
import com.example.domain.PensionType
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsuranceMasterDialog(
    initialTables: InsuranceTableMap,
    onSave: (InsuranceTableMap) -> Unit,
    onResetToDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val draft = remember(initialTables) {
        mutableStateMapOf<PensionType, MutableMap<String, MutableMap<Int, String>>>().apply {
            PensionType.entries.forEach { type ->
                val groupMap = mutableMapOf<String, MutableMap<Int, String>>()
                DefaultInsuranceTables.AGE_GROUPS.forEach { group ->
                    val rates = initialTables[type]?.get(group.index)
                        ?: DefaultInsuranceTables.DEFAULT_TABLES[type]?.get(group.index).orEmpty()
                    groupMap[group.index] = LinkedHashMap<Int, String>().apply {
                        rates.keys.sorted().forEach { tenor ->
                            put(tenor, String.format("%.3f", rates[tenor] ?: 0.0).replace('.', ','))
                        }
                    }
                }
                put(type, groupMap)
            }
        }
    }

    var selectedType by remember { mutableStateOf(PensionType.SENDIRI) }
    var selectedGroupIdx by remember { mutableStateOf("0") }
    var groupExpanded by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    var editVersion by remember { mutableStateOf(0) }

    val selectedGroup = DefaultInsuranceTables.AGE_GROUPS.first { it.index == selectedGroupIdx }
    val currentTenors = remember(selectedType, selectedGroupIdx, editVersion) {
        draft[selectedType]?.get(selectedGroupIdx)?.keys?.sorted().orEmpty()
    }

    fun buildValidatedMap(): InsuranceTableMap? {
        val result = mutableMapOf<PensionType, Map<String, Map<Int, Double>>>()
        for (type in PensionType.entries) {
            val gOut = mutableMapOf<String, Map<Int, Double>>()
            for (group in DefaultInsuranceTables.AGE_GROUPS) {
                val rOut = LinkedHashMap<Int, Double>()
                val rawMap = draft[type]?.get(group.index).orEmpty()
                for ((tenor, rawVal) in rawMap) {
                    val parsed = LoanCalculator.parsePercent(rawVal)
                    if (parsed == null || parsed !in 0.0..100.0) {
                        errorText = "Rate ${type.shortLabel} (${group.label}) tenor $tenor bln harus 0–100%."
                        selectedType = type
                        selectedGroupIdx = group.index
                        return null
                    }
                    rOut[tenor] = parsed
                }
                gOut[group.index] = rOut
            }
            result[type] = gOut
        }
        errorText = ""
        return result
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "Master Tabel Asuransi",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Ubah rate sesuai ketentuan resmi. Perubahan disimpan lokal di perangkat ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SegmentedChoiceRow(
                    options = PensionType.entries.map { it.shortLabel },
                    selectedIndex = PensionType.entries.indexOf(selectedType),
                    onSelect = {
                        selectedType = PensionType.entries[it]
                        errorText = ""
                    },
                    testTagPrefix = "master_type"
                )

                ExposedDropdownMenuBox(
                    expanded = groupExpanded,
                    onExpandedChange = { groupExpanded = !groupExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedGroup.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelompok Usia") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("master_age_group_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = groupExpanded,
                        onDismissRequest = { groupExpanded = false }
                    ) {
                        DefaultInsuranceTables.AGE_GROUPS.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.label) },
                                onClick = {
                                    selectedGroupIdx = group.index
                                    groupExpanded = false
                                    errorText = ""
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Tenor (bulan)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(0.45f)
                    )
                    Text(
                        text = "Rate Asuransi (%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.55f)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(currentTenors, key = { "${selectedType.key}_${selectedGroupIdx}_$it" }) { tenor ->
                        var cellText by remember(selectedType, selectedGroupIdx, tenor, editVersion) {
                            mutableStateOf(draft[selectedType]?.get(selectedGroupIdx)?.get(tenor).orEmpty())
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$tenor bulan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .weight(0.45f)
                                    .padding(start = 8.dp)
                            )
                            OutlinedTextField(
                                value = cellText,
                                onValueChange = { updated ->
                                    cellText = updated
                                    draft[selectedType]?.get(selectedGroupIdx)?.set(tenor, updated)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    textAlign = TextAlign.End
                                ),
                                suffix = { Text("%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.55f)
                                    .testTag("master_rate_input_$tenor")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                if (errorText.isNotBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("master_close_button")
                    ) {
                        Text("Tutup")
                    }
                    Button(
                        onClick = {
                            val validated = buildValidatedMap()
                            if (validated != null) onSave(validated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("master_save_button")
                    ) {
                        Text("Simpan")
                    }
                }
                TextButton(
                    onClick = {
                        PensionType.entries.forEach { type ->
                            DefaultInsuranceTables.AGE_GROUPS.forEach { group ->
                                val def = DefaultInsuranceTables.DEFAULT_TABLES[type]?.get(group.index).orEmpty()
                                val target = draft[type]?.get(group.index)
                                if (target != null) {
                                    def.forEach { (t, v) ->
                                        target[t] = String.format("%.3f", v).replace('.', ',')
                                    }
                                }
                            }
                        }
                        editVersion++
                        errorText = ""
                        onResetToDefault()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("master_reset_button")
                ) {
                    Text("Pulihkan Tabel Awal", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
