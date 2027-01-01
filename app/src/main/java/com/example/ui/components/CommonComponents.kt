package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.LoanCalculator
import com.example.ui.AlertDialogState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopOrange
import java.util.Calendar

@Composable
fun SectionHeader(
    stepNumber: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(KopNavy, KopOrange.copy(alpha = 0.85f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

@Composable
fun MoneyInputField(
    label: String,
    digits: String,
    onDigitsChange: (String) -> Unit,
    placeholder: String = "Rp. 0",
    helperText: String? = null,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val formatted = LoanCalculator.formatInputMoney(digits)
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = formatted, selection = TextRange(formatted.length)))
    }
    // Keep internal TextFieldValue in sync when external code updates digits (e.g. Reset, Max Plafond, open history)
    if (LoanCalculator.extractDigits(fieldValue.text) != digits || fieldValue.text != formatted) {
        fieldValue = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = { incoming ->
                val safeCursor = incoming.selection.start.coerceIn(0, incoming.text.length)
                val digitsBeforeCursor = incoming.text.take(safeCursor).count { it.isDigit() }
                val clean = LoanCalculator.extractDigits(incoming.text).take(14)
                val nextFormatted = LoanCalculator.formatInputMoney(clean)
                val nextCursor = LoanCalculator.computeMoneyCursorOffset(
                    formatted = nextFormatted,
                    digitsBeforeCursor = digitsBeforeCursor.coerceAtMost(clean.length)
                )
                fieldValue = TextFieldValue(
                    text = nextFormatted,
                    selection = TextRange(nextCursor)
                )
                if (clean != digits) {
                    onDigitsChange(clean)
                }
            },
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                focusedLabelColor = MaterialTheme.colorScheme.secondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun DatePickerField(
    label: String,
    isoDate: String,
    onDateSelected: (String) -> Unit,
    placeholder: String = "Pilih tanggal",
    helperText: String? = null,
    defaultYear: Int? = null,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val display = if (isoDate.isNotBlank()) LoanCalculator.formatDateDisplay(isoDate) else ""

    fun openPicker() {
        val cal = Calendar.getInstance()
        val parsed = LoanCalculator.parseIsoDate(isoDate)
        val initY = parsed?.first ?: defaultYear ?: cal.get(Calendar.YEAR)
        val initM = (parsed?.second ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val initD = parsed?.third ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onDateSelected(LoanCalculator.formatDateIso(year, month + 1, dayOfMonth))
            },
            initY, initM, initD
        ).show()
    }

    Column(modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = display,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Pilih $label",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            // Transparent clickable overlay ensuring >= 48.dp touch target opens DatePicker
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = ::openPicker)
                    .testTag(testTag)
            )
        }
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun SegmentedChoiceRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val active = index == selectedIndex
                Surface(
                    onClick = { onSelect(index) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) KopNavy else Color.Transparent,
                    shadowElevation = if (active) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_$index")
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 12.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SimulationAlertDialog(
    state: AlertDialogState,
    onDismiss: () -> Unit
) {
    val accentColor = when (state) {
        is AlertDialogState.PlafondExceeded -> MaterialTheme.colorScheme.error
        is AlertDialogState.TenorExceeded -> MaterialTheme.colorScheme.secondary
        is AlertDialogState.Info -> MaterialTheme.colorScheme.error
    }
    val accentContainer = when (state) {
        is AlertDialogState.PlafondExceeded -> MaterialTheme.colorScheme.errorContainer
        is AlertDialogState.TenorExceeded -> MaterialTheme.colorScheme.secondaryContainer
        is AlertDialogState.Info -> MaterialTheme.colorScheme.errorContainer
    }
    val titleText = when (state) {
        is AlertDialogState.PlafondExceeded -> "Plafond Melebihi Batas DSR"
        is AlertDialogState.TenorExceeded -> state.title
        is AlertDialogState.Info -> state.title
    }
    val badgeText = when (state) {
        is AlertDialogState.PlafondExceeded,
        is AlertDialogState.TenorExceeded,
        is AlertDialogState.Info -> "SIMULASI TIDAK DAPAT DILANJUTKAN"
    }
    val buttonTestTag = when (state) {
        is AlertDialogState.PlafondExceeded -> "plafond_limit_ok_button"
        is AlertDialogState.TenorExceeded -> "tenor_limit_ok_button"
        is AlertDialogState.Info -> "info_dialog_ok_button"
    }
    val iconVector = when (state) {
        is AlertDialogState.PlafondExceeded -> Icons.Rounded.WarningAmber
        is AlertDialogState.TenorExceeded -> Icons.Rounded.WarningAmber
        is AlertDialogState.Info -> Icons.Rounded.Block
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("simulation_rejection_popup")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Peringatan ketentuan simulasi",
                        tint = accentColor,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    color = accentContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                // Exact reason box
                when (state) {
                    is AlertDialogState.PlafondExceeded -> {
                        val dsrLabel = LoanCalculator.formatAdminRate(state.maxDsrPercent)
                        val tierSuffix = if (state.tierLabel.isNotBlank()) " produk ${state.tierLabel}" else ""
                        val mikroNote = if (state.isMikro) {
                            " (berlaku untuk total angsuran Makro + Mikro)"
                        } else ""
                        val actualDsrNote = if (state.actualDsrPercent > 0.0) {
                            " (${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", state.actualDsrPercent)}% gaji)"
                        } else ""
                        RejectionReasonCard(
                            accentColor = accentColor,
                            reason = "Angsuran$actualDsrNote melebihi batas maksimal DSR $dsrLabel% dari gaji bersih$tierSuffix$mikroNote. Turunkan nominal plafond atau perpanjang tenor jika masih tersedia."
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Angsuran hitung: Rp ${LoanCalculator.formatRupiah(state.installment)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Maks. $dsrLabel% gaji: Rp ${LoanCalculator.formatRupiah(state.maxInstallment)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                state.suggestedMaxPlafond?.let { maxP ->
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    Text(
                                        text = "Saran maks. plafond: Rp ${LoanCalculator.formatRupiah(maxP.toDouble())}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    is AlertDialogState.TenorExceeded -> {
                        val programNote = if (state.isPlatinumPlus) " (Platinum Plus)" else ""
                        val bodyText = state.reason.ifBlank {
                            "Tenor yang Anda masukkan (${state.requested} bulan) melebihi batas maksimal ${state.maxAllowed} bulan untuk batas usia akhir ${state.targetAge} tahun$programNote. Harap kurangi tenor pinjaman."
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Tenor Diinput",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${state.requested} bln",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(34.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Maks. Diizinkan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${state.maxAllowed} bln",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        RejectionReasonCard(
                            accentColor = accentColor,
                            reason = bodyText
                        )
                    }
                    is AlertDialogState.Info -> {
                        RejectionReasonCard(
                            accentColor = accentColor,
                            reason = state.message
                        )
                    }
                }

                Text(
                    text = "Perbaiki data sesuai ketentuan di atas agar simulasi dapat dilanjutkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(buttonTestTag)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kembali",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RejectionReasonCard(
    accentColor: Color,
    reason: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Alasan Penolakan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Batal",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("confirm_dialog_yes_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("confirm_dialog_no_button")
            ) {
                Text(dismissLabel)
            }
        }
    )
}
