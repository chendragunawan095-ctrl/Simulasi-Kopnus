package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.DEFAULT_ADMIN_RATE_PERCENT
import com.example.domain.LoanCalculator
import com.example.domain.LoanFormulaConfig
import com.example.domain.LoanProgram
import com.example.domain.PensionType
import com.example.domain.ProductTier
import com.example.domain.TierAgeRule
import com.example.ui.theme.JetBrainsMono
import java.util.Locale

@Composable
internal fun SimulationSettingsSubPage(
    adminRatePercent: Double,
    formulaConfig: LoanFormulaConfig,
    onSaveAdminRatePercent: (Double) -> Unit,
    onSaveFormulaConfig: (LoanFormulaConfig) -> Unit,
    onResetFormulaConfig: () -> Unit,
    onOpenInsuranceMaster: () -> Unit,
) {
    var draftAdmin by remember(adminRatePercent) {
        mutableStateOf(LoanCalculator.formatAdminRate(adminRatePercent))
    }
    var draftDsr by remember(formulaConfig.maxDsrPercent) {
        mutableStateOf(formatCleanDecimal(formulaConfig.maxDsrPercent))
    }
    var draftPlatinumDsr by remember(formulaConfig.platinumMaxDsrPercent) {
        mutableStateOf(formatCleanDecimal(formulaConfig.platinumMaxDsrPercent))
    }
    var draftPlatinumPlusDsr by remember(formulaConfig.platinumPlusMaxDsrPercent) {
        mutableStateOf(formatCleanDecimal(formulaConfig.platinumPlusMaxDsrPercent))
    }
    var draftRounding by remember(formulaConfig.ageRoundingMonths) {
        mutableStateOf(formulaConfig.ageRoundingMonths.toString())
    }
    var draftBlockMonths by remember(formulaConfig.defaultBlockMonths) {
        mutableStateOf(formulaConfig.defaultBlockMonths.toString())
    }
    var draftStamp by remember(formulaConfig.defaultStampAmount) {
        mutableStateOf(formulaConfig.defaultStampAmount.toString())
    }
    var draftPromoEnabled by remember(formulaConfig.promoEnabled) {
        mutableStateOf(formulaConfig.promoEnabled)
    }
    var draftPromoLabel by remember(formulaConfig.promoLabel) {
        mutableStateOf(formulaConfig.promoLabel)
    }
    var draftPromoRate by remember(formulaConfig.promoRatePercent) {
        mutableStateOf(formatRateInput(formulaConfig.promoRatePercent))
    }
    var draftTaspenMin by remember(formulaConfig.taspenMinEntryAgeYears) {
        mutableStateOf(formulaConfig.taspenMinEntryAgeYears.toString())
    }
    var draftConfig by remember(formulaConfig) { mutableStateOf(formulaConfig) }
    var selectedPensionTab by remember { mutableStateOf(PensionType.SENDIRI) }
    var rateTableIsSendiri by remember { mutableStateOf(true) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Keep text map for editable interest rate cells so decimal typing ("0," / "1.") never jumps
    var rateInputs by remember(formulaConfig) {
        val map = mutableMapOf<String, String>()
        LoanProgram.entries.forEach { prog ->
            ProductTier.entries.forEach { tier ->
                formulaConfig.ratesSendiri[prog]?.get(tier)?.let { v ->
                    map["S_${prog.key}_${tier.key}"] = formatRateInput(v)
                }
                formulaConfig.ratesJandaDuda[prog]?.get(tier)?.let { v ->
                    map["JD_${prog.key}_${tier.key}"] = formatRateInput(v)
                }
            }
        }
        mutableStateOf(map)
    }

    fun buildUpdatedConfig(): LoanFormulaConfig {
        val dsr = LoanCalculator.parsePercent(draftDsr)?.coerceIn(10.0, 100.0) ?: draftConfig.maxDsrPercent
        val platDsr = LoanCalculator.parsePercent(draftPlatinumDsr)?.coerceIn(10.0, 100.0) ?: draftConfig.platinumMaxDsrPercent
        val platPlusDsr = LoanCalculator.parsePercent(draftPlatinumPlusDsr)?.coerceIn(10.0, 100.0) ?: draftConfig.platinumPlusMaxDsrPercent
        val rounding = draftRounding.toIntOrNull()?.coerceIn(1, 12) ?: draftConfig.ageRoundingMonths
        val blockMonths = draftBlockMonths.toIntOrNull()?.coerceIn(0, 12) ?: draftConfig.defaultBlockMonths
        val stamp = draftStamp.filter { it.isDigit() }.toLongOrNull() ?: draftConfig.defaultStampAmount
        val promoRate = LoanCalculator.parsePercent(draftPromoRate)?.coerceAtLeast(0.0) ?: draftConfig.promoRatePercent
        val taspenMin = draftTaspenMin.toIntOrNull()?.coerceIn(0, 100) ?: draftConfig.taspenMinEntryAgeYears

        var updated = draftConfig.copy(
            maxDsrPercent = dsr,
            platinumMaxDsrPercent = platDsr,
            platinumPlusMaxDsrPercent = platPlusDsr,
            ageRoundingMonths = rounding,
            defaultBlockMonths = blockMonths,
            defaultStampAmount = stamp,
            promoEnabled = draftPromoEnabled,
            promoLabel = draftPromoLabel.trim().ifBlank { "Promo Spesial" },
            promoRatePercent = promoRate,
            taspenMinEntryAgeYears = taspenMin,
        )
        LoanProgram.entries.forEach { prog ->
            ProductTier.entries.forEach { tier ->
                if (prog == LoanProgram.MIKRO && tier == ProductTier.PLATINUM_PLUS) {
                    updated = updated.withRate(true, prog, tier, null)
                    updated = updated.withRate(false, prog, tier, null)
                } else {
                    val sVal = rateInputs["S_${prog.key}_${tier.key}"]?.let { LoanCalculator.parsePercent(it) }
                    if (sVal != null && sVal >= 0.0) {
                        updated = updated.withRate(true, prog, tier, sVal)
                    }
                    val jdVal = rateInputs["JD_${prog.key}_${tier.key}"]?.let { LoanCalculator.parsePercent(it) }
                    if (jdVal != null && jdVal >= 0.0) {
                        updated = updated.withRate(false, prog, tier, jdVal)
                    }
                }
            }
        }
        return updated
    }

    val adminParsed = LoanCalculator.parsePercent(draftAdmin)
    val adminValid = adminParsed != null && adminParsed in 0.0..20.0

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Aturan Umum
            item {
                RuleSectionCard(
                    icon = Icons.Rounded.Tune,
                    title = "Aturan Umum Perhitungan",
                    subtitle = "Berlaku otomatis untuk simulasi baru, plafon maks, & banding tenor.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompactNumberField(
                            label = "Admin (%)",
                            value = draftAdmin,
                            onValueChange = { draftAdmin = it },
                            isError = draftAdmin.isNotBlank() && !adminValid,
                            isDecimal = true,
                            testTag = "rule_admin_rate_input",
                            modifier = Modifier.weight(1f),
                        )
                        CompactNumberField(
                            label = "DSR Regular (%)",
                            value = draftDsr,
                            onValueChange = { draftDsr = it },
                            isDecimal = true,
                            testTag = "rule_dsr_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompactNumberField(
                            label = "DSR Platinum (%)",
                            value = draftPlatinumDsr,
                            onValueChange = { draftPlatinumDsr = it },
                            isDecimal = true,
                            testTag = "rule_platinum_dsr_input",
                            modifier = Modifier.weight(1f),
                        )
                        CompactNumberField(
                            label = "DSR Plat.+ (%)",
                            value = draftPlatinumPlusDsr,
                            onValueChange = { draftPlatinumPlusDsr = it },
                            isDecimal = true,
                            testTag = "rule_platinum_plus_dsr_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompactNumberField(
                            label = "Pembulatan (bln)",
                            value = draftRounding,
                            onValueChange = { draftRounding = it.filter(Char::isDigit).take(2) },
                            isDecimal = false,
                            testTag = "rule_rounding_input",
                            modifier = Modifier.weight(1f),
                        )
                        CompactNumberField(
                            label = "Blokir (× angs.)",
                            value = draftBlockMonths,
                            onValueChange = { draftBlockMonths = it.filter(Char::isDigit).take(2) },
                            isDecimal = false,
                            testTag = "rule_block_months_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CompactNumberField(
                        label = "Materai Bawaan (Rp)",
                        value = draftStamp,
                        onValueChange = { draftStamp = it.filter(Char::isDigit).take(8) },
                        isDecimal = false,
                        testTag = "rule_stamp_input",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Kelebihan usia ≥ ${draftRounding.ifBlank { "5" }} bulan otomatis dibulatkan naik +1 tahun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. Klasifikasi Batas Usia & Tenor per Jenis Pensiun
            item {
                RuleSectionCard(
                    icon = Icons.Rounded.Rule,
                    title = "Batas Usia & Tenor per Pensiun",
                    subtitle = "Sesuaikan rentang usia masuk, usia jatuh tempo, buffer, & tenor maks.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PensionType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedPensionTab == type,
                                onClick = { selectedPensionTab = type },
                                label = { Text(type.shortLabel, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rule_pension_tab_${type.key}"),
                            )
                        }
                    }

                    val activeRules = draftConfig.rulesFor(selectedPensionTab)
                    ProductTier.entries.forEach { tier ->
                        val tierRule = activeRules.ruleFor(tier)
                        TierRuleEditorBlock(
                            tier = tier,
                            rule = tierRule,
                            onRuleChange = { updatedTierRule ->
                                val nextPensionRules = activeRules.withRule(tier, updatedTierRule)
                                draftConfig = draftConfig.withRulesFor(selectedPensionTab, nextPensionRules)
                            },
                            showTaspenMin = selectedPensionTab == PensionType.SENDIRI && tier == ProductTier.REGULAR,
                            taspenMinValue = draftTaspenMin,
                            onTaspenMinChange = { raw ->
                                draftTaspenMin = raw.filter(Char::isDigit).take(3)
                            },
                        )
                    }
                    Text(
                        text = "Catatan: usia masuk dikunci ketat sesuai batas minimal (Sendiri Asabri 53 thn, Taspen 55 thn, Janda 45 thn, Duda 50 thn). Usia 77–78 thn beririsan antara Platinum dan Platinum Plus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 3. Master Suku Bunga Normal
            item {
                RuleSectionCard(
                    icon = Icons.Rounded.Percent,
                    title = "Tabel Suku Bunga Normal (%/bln)",
                    subtitle = "Otomatis terisi sesuai jenis pensiun, program, & tier usia.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = rateTableIsSendiri,
                            onClick = { rateTableIsSendiri = true },
                            label = { Text("Pensiun Sendiri", maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = !rateTableIsSendiri,
                            onClick = { rateTableIsSendiri = false },
                            label = { Text("Janda & Duda", maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Program",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.05f),
                        )
                        ProductTier.entries.forEach { tier ->
                            Text(
                                text = if (tier == ProductTier.PLATINUM_PLUS) "Plat.+" else tier.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    val prefix = if (rateTableIsSendiri) "S" else "JD"
                    LoanProgram.entries.forEach { program ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = program.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1.05f),
                            )
                            ProductTier.entries.forEach { tier ->
                                if (program == LoanProgram.MIKRO && tier == ProductTier.PLATINUM_PLUS) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "—",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                } else {
                                    val key = "${prefix}_${program.key}_${tier.key}"
                                    OutlinedTextField(
                                        value = rateInputs[key].orEmpty(),
                                        onValueChange = { raw ->
                                            rateInputs = rateInputs.toMutableMap().apply { put(key, raw) }
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMono,
                                            textAlign = TextAlign.Center,
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("rate_cell_$key"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bunga Promo Opsional
            item {
                RuleSectionCard(
                    icon = Icons.Rounded.LocalOffer,
                    title = "Bunga Promo (Opsional)",
                    subtitle = "Aktifkan bila bulan ini tersedia promo (mis. 0,75%/bln) tanpa mengubah tabel normal.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tampilkan Tombol Promo di Simulasi",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (draftPromoEnabled) "Aktif bulan ini" else "Nonaktif (hanya tabel normal)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = draftPromoEnabled,
                            onCheckedChange = { draftPromoEnabled = it },
                            modifier = Modifier.testTag("rule_promo_enabled_switch"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = draftPromoLabel,
                            onValueChange = { draftPromoLabel = it },
                            label = { Text("Label Promo") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("rule_promo_label_input"),
                        )
                        CompactNumberField(
                            label = "Rate Promo (%)",
                            value = draftPromoRate,
                            onValueChange = { draftPromoRate = it },
                            isDecimal = true,
                            testTag = "rule_promo_rate_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 5. Master Tabel Asuransi
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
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
                                text = "Edit rate premi Sendiri, Duda, Janda & Platinum Plus",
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

            // 6. Save & Reset actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (adminValid && adminParsed != null) {
                                onSaveAdminRatePercent(adminParsed)
                            }
                            onSaveFormulaConfig(buildUpdatedConfig())
                        },
                        enabled = adminValid,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_formula_settings_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Pengaturan Rumus", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_formula_settings_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset ke Standar Kopnuspos")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Rumus ke Standar?") },
            text = {
                Text("Biaya administrasi (4%), batas usia ketat Regular/Platinum/Platinum Plus (Asabri 53 thn, Taspen 55 thn, Janda 45 thn, Duda 50 thn), tenor maks (Regular Sendiri 240 bln, Janda/Duda 180 bln, Platinum 69 bln, Platinum Plus 60 bln), buffer tenor (3 bln Regular & Platinum; 0 bln Platinum Plus), DSR (95% Regular & Platinum; 90% Platinum Plus), dan tabel SBDP terbaru akan dikembalikan ke standar resmi.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onSaveAdminRatePercent(DEFAULT_ADMIN_RATE_PERCENT)
                        onResetFormulaConfig()
                    },
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun RuleSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun TierRuleEditorBlock(
    tier: ProductTier,
    rule: TierAgeRule,
    onRuleChange: (TierAgeRule) -> Unit,
    showTaspenMin: Boolean = false,
    taspenMinValue: String = "",
    onTaspenMinChange: (String) -> Unit = {},
) {
    var minEntry by remember(rule.minEntryAgeYears) { mutableStateOf(rule.minEntryAgeYears.toString()) }
    var minEntryMonths by remember(rule.minEntryAgeMonths) { mutableStateOf(rule.minEntryAgeMonths.toString()) }
    var maxEntry by remember(rule.maxEntryAgeYears) { mutableStateOf(rule.maxEntryAgeYears.toString()) }
    var targetAge by remember(rule.targetAgeYears) { mutableStateOf(rule.targetAgeYears.toString()) }
    var buffer by remember(rule.bufferMonths) { mutableStateOf(rule.bufferMonths.toString()) }
    var maxTenor by remember(rule.maxTenorMonths) { mutableStateOf(rule.maxTenorMonths.toString()) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tier.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                val jtTahun = if (rule.bufferMonths > 0) {
                    val totalM = rule.targetAgeYears * 12 - rule.bufferMonths
                    "${totalM / 12} thn ${totalM % 12} bln"
                } else {
                    "${rule.targetAgeYears} thn"
                }
                Text(
                    text = "Jatuh tempo: $jtTahun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactNumberField(
                    label = if (showTaspenMin) "Min Asabri" else "Min Thn",
                    value = minEntry,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        minEntry = digits
                        digits.toIntOrNull()?.let { onRuleChange(rule.copy(minEntryAgeYears = it)) }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(1f),
                )
                CompactNumberField(
                    label = "Min Bln",
                    value = minEntryMonths,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(2)
                        minEntryMonths = digits
                        digits.toIntOrNull()?.let {
                            onRuleChange(rule.copy(minEntryAgeMonths = it.coerceIn(0, 11)))
                        }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(0.9f),
                )
                CompactNumberField(
                    label = "Maks Masuk",
                    value = maxEntry,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        maxEntry = digits
                        digits.toIntOrNull()?.let { onRuleChange(rule.copy(maxEntryAgeYears = it)) }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(1f),
                )
            }
            if (showTaspenMin) {
                CompactNumberField(
                    label = "Min Taspen (thn)",
                    value = taspenMinValue,
                    onValueChange = onTaspenMinChange,
                    isDecimal = false,
                    testTag = "rule_taspen_min_input",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactNumberField(
                    label = "Usia Akhir",
                    value = targetAge,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        targetAge = digits
                        digits.toIntOrNull()?.let { onRuleChange(rule.copy(targetAgeYears = it)) }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(1f),
                )
                CompactNumberField(
                    label = "Buffer (bln)",
                    value = buffer,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(2)
                        buffer = digits
                        digits.toIntOrNull()?.let { onRuleChange(rule.copy(bufferMonths = it)) }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(1f),
                )
                CompactNumberField(
                    label = "Maks Tenor",
                    value = maxTenor,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        maxTenor = digits
                        digits.toIntOrNull()?.let { onRuleChange(rule.copy(maxTenorMonths = it)) }
                    },
                    isDecimal = false,
                    modifier = Modifier.weight(1.1f),
                )
            }
        }
    }
}

@Composable
private fun CompactNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isDecimal: Boolean,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    testTag: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        isError = isError,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = if (testTag != null) modifier.testTag(testTag) else modifier,
    )
}

private fun formatRateInput(value: Double): String =
    String.format(Locale.US, "%.2f", value)

private fun formatCleanDecimal(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
