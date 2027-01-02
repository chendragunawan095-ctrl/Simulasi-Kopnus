package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.KtpScanResult
import com.example.domain.LoanCalculator
import com.example.ui.theme.JetBrainsMono

@Composable
fun KtpReviewDialog(
    result: KtpScanResult,
    onApply: (name: String, birthDateIso: String, birthPlace: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(result) { mutableStateOf(result.name) }
    var birthPlaceInput by remember(result) { mutableStateOf(result.birthPlace) }
    var birthInput by remember(result) { mutableStateOf(result.birthDateIso.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text("Konfirmasi Hasil Scan KTP", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val badgeBg = when {
                    result.isDateVerifiedByNik -> MaterialTheme.colorScheme.tertiaryContainer
                    result.hasDateConflict -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val badgeFg = when {
                    result.isDateVerifiedByNik -> MaterialTheme.colorScheme.onTertiaryContainer
                    result.hasDateConflict -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (result.isDateVerifiedByNik) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                result.isDateVerifiedByNik -> "Tanggal lahir cocok dengan digit NIK ✓"
                                result.hasDateConflict -> "Teks KTP & NIK berbeda — pilih di bawah"
                                result.nikBirthDateIso != null && result.textBirthDateIso == null -> "Tanggal lahir diverifikasi dari NIK"
                                else -> "Periksa kembali sebelum mengisi form"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg
                        )
                    }
                }

                OutlinedTextField(
                    value = nameInput.uppercase(),
                    onValueChange = { nameInput = it.uppercase() },
                    label = { Text("NAMA PENSIUNAN") },
                    placeholder = { Text("BELUM TERBACA — KETIK MANUAL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ktp_review_name_input")
                )

                OutlinedTextField(
                    value = birthPlaceInput.uppercase(),
                    onValueChange = { birthPlaceInput = it.uppercase() },
                    label = { Text("TEMPAT LAHIR") },
                    placeholder = { Text("Contoh: MUARA BUNGO") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ktp_review_birth_place_input")
                )

                DatePickerField(
                    label = "Tanggal Lahir",
                    isoDate = birthInput,
                    onDateSelected = { birthInput = it },
                    placeholder = "Pilih tanggal lahir",
                    defaultYear = 1958,
                    helperText = if (birthInput.isNotBlank()) {
                        LoanCalculator.calculateAge(birthInput)?.let { "Usia: ${it.displayText}" }
                    } else null,
                    testTag = "ktp_review_birth_picker"
                )

                // If OCR text date and NIK-encoded date disagree, offer 1-tap choice chips
                if (result.hasDateConflict && result.nikBirthDateIso != null && result.textBirthDateIso != null) {
                    Text(
                        text = "Pilih sumber tanggal lahir:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val nikSelected = birthInput == result.nikBirthDateIso
                        Surface(
                            onClick = { birthInput = result.nikBirthDateIso },
                            shape = RoundedCornerShape(10.dp),
                            color = if (nikSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ktp_pick_nik_date")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Dari NIK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (nikSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = LoanCalculator.formatDateDisplay(result.nikBirthDateIso),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (nikSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        val textSelected = birthInput == result.textBirthDateIso
                        Surface(
                            onClick = { birthInput = result.textBirthDateIso },
                            shape = RoundedCornerShape(10.dp),
                            color = if (textSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ktp_pick_text_date")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Dari Teks KTP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (textSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = LoanCalculator.formatDateDisplay(result.textBirthDateIso),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (textSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (result.warnings.isNotEmpty() && !result.hasDateConflict) {
                    Text(
                        text = result.warnings.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(nameInput.trim(), birthInput, birthPlaceInput.trim().uppercase()) },
                enabled = nameInput.isNotBlank() || birthInput.isNotBlank() || birthPlaceInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag("ktp_apply_button")
            ) {
                Text("Gunakan Data")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("ktp_cancel_button")
            ) {
                Spacer(Modifier.width(2.dp))
                Text("Batal")
            }
        }
    )
}
