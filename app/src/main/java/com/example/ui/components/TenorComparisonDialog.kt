package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.LoanCalculator
import com.example.domain.TenorScenario
import com.example.ui.theme.JetBrainsMono

@Composable
fun TenorComparisonDialog(
    plafondDigits: String,
    interestRateText: String,
    scenarios: List<TenorScenario>,
    onSelectScenario: (TenorScenario) -> Unit,
    onDismiss: () -> Unit
) {
    val plafondAmount = LoanCalculator.parseMoney(plafondDigits)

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "Perbandingan Skenario Tenor",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Plafond ${LoanCalculator.formatRupiahWithPrefix(plafondAmount)} • Bunga $interestRateText%/bln",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (scenarios.isEmpty()) {
                    Text(
                        text = "Lengkapi tanggal lahir, gaji bersih, plafond, dan bunga terlebih dahulu untuk membandingkan tenor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(scenarios, key = { it.tenorMonths }) { scenario ->
                            val isInvalid = scenario.isOverLimit || scenario.isNegativeNet
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (scenario.isMaxTenor) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    width = if (scenario.isMaxTenor) 1.5.dp else 1.dp,
                                    color = when {
                                        isInvalid -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                        scenario.isMaxTenor -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scenario_card_${scenario.tenorMonths}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${scenario.tenorMonths} Bulan",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (scenario.isMaxTenor) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "MAKS",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isInvalid) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = when {
                                                    scenario.isOverLimit -> "Rasio ${"%.1f".format(scenario.dsrPercent)}% (>${LoanCalculator.formatAdminRate(scenario.maxDsrPercent)}%)"
                                                    scenario.isNegativeNet -> "Terima bersih minus"
                                                    else -> "Rasio ${"%.1f".format(scenario.dsrPercent)}%"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    ScenarioRow("Angsuran / bln", LoanCalculator.formatRupiahWithPrefix(scenario.installment), bold = true)
                                    ScenarioRow(
                                        "Asuransi (${LoanCalculator.formatRate(scenario.insuranceRatePercent)}%)",
                                        LoanCalculator.formatRupiahWithPrefix(scenario.insuranceAmount)
                                    )
                                    ScenarioRow(
                                        "Adm (${LoanCalculator.formatAdminRate(scenario.adminRatePercent)}%)",
                                        LoanCalculator.formatRupiahWithPrefix(scenario.adminAmount)
                                    )
                                    ScenarioRow("Total Potongan", LoanCalculator.formatRupiahWithPrefix(scenario.totalDeductions))
                                    ScenarioRow(
                                        "Terima Bersih",
                                        LoanCalculator.formatRupiahWithPrefix(scenario.netDisbursement),
                                        bold = true,
                                        highlight = true
                                    )
                                    ScenarioRow(
                                        "Sisa Gaji",
                                        LoanCalculator.formatRupiahWithPrefix(scenario.remainingSalary),
                                        bold = true
                                    )

                                    Spacer(Modifier.height(2.dp))
                                    Button(
                                        onClick = { onSelectScenario(scenario) },
                                        enabled = !isInvalid,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (scenario.isMaxTenor) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pick_scenario_${scenario.tenorMonths}")
                                    ) {
                                        Text(if (isInvalid) "Tidak Memenuhi Batas" else "Pakai Skenario ${scenario.tenorMonths} Bln")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_comparison_button")
                ) {
                    Spacer(Modifier.width(2.dp))
                    Text("Tutup")
                }
            }
        }
    }
}

@Composable
private fun ScenarioRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = JetBrainsMono,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = when {
                highlight -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
