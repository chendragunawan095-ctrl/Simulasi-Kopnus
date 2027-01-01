package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BlockMode
import com.example.domain.InputMode
import com.example.domain.InsuranceRule
import com.example.domain.LivePreview
import com.example.domain.LoanCalculator
import com.example.domain.LoanFormState
import com.example.domain.LoanFormulaConfig
import com.example.domain.LoanProgram
import com.example.domain.PensionInstitution
import com.example.domain.PensionType
import com.example.domain.ProductTier
import com.example.domain.RateMode
import com.example.ui.components.DatePickerField
import com.example.ui.components.MoneyInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedChoiceRow
import com.example.ui.components.cardTopRightSwoosh
import com.example.ui.components.dynamicCardWaveOverlay
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopGold
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.KopPlatinum
import com.example.ui.theme.KopPlatinumContainer
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    form: LoanFormState,
    rule: InsuranceRule?,
    livePreview: LivePreview,
    adminRatePercent: Double,
    formulaConfig: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
    insuranceTables: com.example.domain.InsuranceTableMap = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
    isScanningKtp: Boolean,
    onOpenKtpCamera: () -> Unit,
    onCameraPermissionDenied: () -> Unit,
    onScanKtpUri: (Uri, File?) -> Unit,
    onUpdateForm: ((LoanFormState) -> LoanFormState) -> Unit,
    onPensionTypeChange: (PensionType) -> Unit,
    onPensionInstitutionChange: (PensionInstitution) -> Unit = {},
    onLoanProgramChange: (LoanProgram) -> Unit = {},
    onProductTierChange: (ProductTier?) -> Unit = {},
    onRateModeChange: (RateMode) -> Unit = {},
    onApplyPromoRate: () -> Unit = {},
    onInputModeChange: (InputMode) -> Unit,
    onBlockModeChange: (BlockMode) -> Unit,
    onCalculateMaxPlafond: () -> Unit,
    onCompareTenors: () -> Unit,
    onCalculate: () -> Unit,
    onPreviewPdf: () -> Unit = {},
    onPrintPdf: () -> Unit = {},
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onOpenKtpCamera()
        } else {
            onCameraPermissionDenied()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanKtpUri(uri, null)
        }
    }

    val ageBreakdown = remember(form.birthDateIso, form.printDateIso) {
        if (form.birthDateIso.isBlank()) null
        else LoanCalculator.calculateAge(
            form.birthDateIso,
            form.printDateIso.ifBlank { LoanCalculator.todayIso() }
        )
    }

    var blockExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Signature Kopnuspos Executive Live Summary Card
            item {
                ExecutiveHeroSummaryCard(
                    form = form,
                    rule = rule,
                    livePreview = livePreview,
                    adminRatePercent = adminRatePercent,
                    maxDsrPercent = livePreview.maxDsrPercent
                )
            }

            // Card 1: Identitas Petugas & Pemohon
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val palette = LocalAppPalette.current
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cardTopRightSwoosh(
                                primaryColor = palette.accent,
                                secondaryColor = palette.accentGlow,
                                widthFraction = 0.56f,
                                heightFraction = 0.24f,
                                alphaScale = 0.88f
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            stepNumber = "1",
                            title = "Data Pemohon & Petugas",
                            subtitle = "Identitas simulasi dan jenis pensiun nasabah"
                        )

                        OutlinedTextField(
                            value = form.officerName.uppercase(),
                            onValueChange = { v -> onUpdateForm { it.copy(officerName = v.uppercase()) } },
                            label = { Text("NAMA / KODE PETUGAS (AO)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("officer_input")
                        )

                        DatePickerField(
                            label = "Tanggal Cetak",
                            isoDate = form.printDateIso,
                            onDateSelected = { d -> onUpdateForm { it.copy(printDateIso = d) } },
                            testTag = "print_date_picker"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Jenis Pensiun",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedChoiceRow(
                                options = PensionType.entries.map { it.label },
                                selectedIndex = PensionType.entries.indexOf(form.pensionType),
                                onSelect = { idx -> onPensionTypeChange(PensionType.entries[idx]) },
                                testTagPrefix = "pension_type"
                            )
                        }

                        AnimatedVisibility(visible = form.pensionType == PensionType.SENDIRI) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Pengelola Pensiun",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SegmentedChoiceRow(
                                    options = PensionInstitution.entries.map {
                                        val minY = formulaConfig.effectiveMinEntryYears(PensionType.SENDIRI, ProductTier.REGULAR, it)
                                        "${it.label} (min $minY thn)"
                                    },
                                    selectedIndex = PensionInstitution.entries.indexOf(form.pensionInstitution),
                                    onSelect = { idx -> onPensionInstitutionChange(PensionInstitution.entries[idx]) },
                                    testTagPrefix = "pension_institution"
                                )
                            }
                        }

                        val activeTierForProgram = rule?.productTier ?: form.selectedTier ?: ProductTier.REGULAR
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Program Pinjaman",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LoanProgram.entries.forEach { program ->
                                    val available = formulaConfig.isProgramAvailable(program, activeTierForProgram)
                                    val selected = form.loanProgram == program
                                    FilterChip(
                                        selected = selected,
                                        enabled = available,
                                        onClick = { onLoanProgramChange(program) },
                                        label = {
                                            Text(
                                                text = program.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("loan_program_${program.key}")
                                    )
                                }
                            }
                            if (!formulaConfig.isProgramAvailable(LoanProgram.MIKRO, activeTierForProgram)) {
                                Text(
                                    text = "Program Mikro tidak tersedia untuk tier Platinum Plus.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedVisibility(visible = form.loanProgram == LoanProgram.MIKRO) {
                                val remMacroInt = form.remainingMacroTenorText.trim().toIntOrNull()
                                val mikroTooShort = form.remainingMacroTenorText.isNotBlank() && (remMacroInt == null || remMacroInt <= 1)
                                val activeTenorNow = if (form.inputMode == InputMode.AUTO) rule?.transactionMaxTenor else form.manualTenorText.trim().toIntOrNull()
                                val mikroCapNow = remMacroInt?.takeIf { it > 1 }?.let { r ->
                                    val h1 = r - 1
                                    rule?.let { minOf(it.transactionMaxTenor, h1) } ?: h1
                                }
                                val mikroExceedsNow = mikroCapNow != null && activeTenorNow != null && activeTenorNow > mikroCapNow
                                OutlinedTextField(
                                    value = form.remainingMacroTenorText,
                                    onValueChange = { raw ->
                                        onUpdateForm { it.copy(remainingMacroTenorText = raw.filter(Char::isDigit).take(3)) }
                                    },
                                    isError = mikroTooShort || mikroExceedsNow,
                                    label = { Text("Sisa Jangka Waktu Makro (bln)") },
                                    supportingText = {
                                        Text(
                                            when {
                                                mikroTooShort ->
                                                    "Sisa tenor Makro minimal 2 bulan agar produk Mikro dapat diambil (ketentuan maks. H-1 bulan)."
                                                mikroExceedsNow && form.inputMode == InputMode.AUTO ->
                                                    "Tenor otomatis ($activeTenorNow bln) melebihi maks. Mikro ($mikroCapNow bln). Ubah ke Input Manual."
                                                mikroExceedsNow ->
                                                    "Tenor manual ($activeTenorNow bln) melebihi maks. Mikro ($mikroCapNow bln, H-1 dari $remMacroInt bln)."
                                                mikroCapNow != null ->
                                                    "Maks. tenor Mikro: $mikroCapNow bln (H-1 dari $remMacroInt bln). Total angsuran Makro + Mikro maks. DSR ${LoanCalculator.formatAdminRate(livePreview.maxDsrPercent)}%."
                                                else ->
                                                    "Maks. tenor Mikro = H-1 bulan dari sisa tenor Makro. Total angsuran Makro + Mikro sesuai maks. DSR ${LoanCalculator.formatAdminRate(livePreview.maxDsrPercent)}%."
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .testTag("mikro_remaining_macro_tenor_input")
                                )
                            }
                        }

                        // Offline ML Kit e-KTP Scan Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, KopNavy.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.verticalGradient(listOf(KopOrange, KopNavy))
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(KopNavy)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DocumentScanner,
                                                contentDescription = null,
                                                tint = KopOrangeGlow,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "Scan e-KTP Nasabah",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Surface(
                                                    color = KopNavy.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "OFFLINE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Bingkai ID-1 • Auto-isi Nama & Tgl Lahir",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isScanningKtp) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val hasPermission = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.CAMERA
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPermission) {
                                                onOpenKtpCamera()
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        enabled = !isScanningKtp,
                                        colors = ButtonDefaults.buttonColors(containerColor = KopNavy),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("scan_ktp_camera_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoCamera,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isScanningKtp) "Membaca..." else "Kamera", color = Color.White, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isScanningKtp,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("scan_ktp_gallery_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Galeri", maxLines = 1)
                                    }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = form.customerName.uppercase(),
                            onValueChange = { v -> onUpdateForm { it.copy(customerName = v.uppercase()) } },
                            label = { Text("NAMA PENSIUNAN") },
                            placeholder = { Text("NAMA LENGKAP SESUAI SK") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_name_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = form.nopen.uppercase(),
                                onValueChange = { v -> onUpdateForm { it.copy(nopen = v.uppercase()) } },
                                label = { Text("NOPEN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("nopen_input")
                            )
                            OutlinedTextField(
                                value = form.phone,
                                onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
                                label = { Text("No. HP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phone_input")
                            )
                        }

                        OutlinedTextField(
                            value = form.office.uppercase(),
                            onValueChange = { v -> onUpdateForm { it.copy(office = v.uppercase()) } },
                            label = { Text("KANTOR BAYAR") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("office_input")
                        )

                        DatePickerField(
                            label = "Tanggal Lahir",
                            isoDate = form.birthDateIso,
                            onDateSelected = { d -> onUpdateForm { it.copy(birthDateIso = d) } },
                            placeholder = "Ketuk untuk memilih",
                            defaultYear = 1958,
                            helperText = ageBreakdown?.let { "Usia: ${it.displayText}" }
                                ?: "Usia dihitung otomatis berdasarkan tanggal cetak.",
                            testTag = "birth_date_picker"
                        )
                    }
                }
            }

            // Card 2: Usia, Tenor & Aturan Asuransi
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
                        SectionHeader(
                            stepNumber = "2",
                            title = "Tenor & Rate Asuransi",
                            subtitle = "Otomatis mengikuti usia & tabel asuransi Kopnuspos"
                        )

                        SegmentedChoiceRow(
                            options = listOf("Otomatis dari Usia", "Input Manual"),
                            selectedIndex = InputMode.entries.indexOf(form.inputMode),
                            onSelect = { idx -> onInputModeChange(InputMode.entries[idx]) },
                            testTagPrefix = "input_mode"
                        )

                        // Auto Rule Summary Banner
                        AnimatedVisibility(visible = rule != null || form.birthDateIso.isNotBlank()) {
                            if (rule != null) {
                                Surface(
                                    color = if (rule.isPlatinumPlus) KopPlatinumContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rule.isPlatinumPlus) KopPlatinum.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val isHighlightTier = rule.productTier != ProductTier.REGULAR
                                        val textColor = if (isHighlightTier) KopPlatinum else MaterialTheme.colorScheme.onSecondaryContainer
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isHighlightTier) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = textColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${rule.productTier.label.uppercase()} • ${rule.group.label.uppercase()}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = textColor
                                                )
                                            }
                                            Surface(
                                                color = textColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = rule.productTier.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Batas usia akhir: ${rule.targetAge} thn • Usia pembulatan: ${rule.roundedAge} thn",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor
                                        )
                                        Text(
                                            text = "Tenor dasar: ${rule.baseMaxTenor} bln → Maks. transaksi: ${rule.baseMaxTenor} − ${rule.bufferMonths} = ${rule.transactionMaxTenor} bln",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        )
                                        Text(
                                            text = "Rate acuan ${rule.referenceTenor} bln: ${LoanCalculator.formatRate(rule.ratePercent)}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        if (rule.eligibleTiers.size > 1) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Usia masuk beririsan — pilih skema tier:",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                val pensionRules = formulaConfig.rulesFor(form.pensionType)
                                                rule.eligibleTiers.forEach { tier ->
                                                    val tRule = pensionRules.ruleFor(tier)
                                                    val totalM = tRule.targetAgeYears * 12 - tRule.bufferMonths
                                                    val maxLabel = if (tRule.bufferMonths > 0) {
                                                        "${totalM / 12} thn ${totalM % 12} bln"
                                                    } else {
                                                        "${tRule.targetAgeYears} thn"
                                                    }
                                                    val selected = rule.productTier == tier
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { onProductTierChange(tier) },
                                                        label = {
                                                            Text(
                                                                text = "${tier.label} ($maxLabel)",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                maxLines = 1
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("tier_choice_${tier.key}")
                                                    )
                                                }
                                            }
                                        }
                                        if (form.pensionType == PensionType.DUDA) {
                                            Text(
                                                text = "Catatan: Pensiun Duda ${rule.productTier.label} dibatasi usia akhir ${rule.targetAge} tahun.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("age_validation_error_banner")
                                ) {
                                    val errorMessage = ageBreakdown?.let {
                                        formulaConfig.entryAgeValidationMessage(
                                            type = form.pensionType,
                                            age = it,
                                            institution = form.pensionInstitution,
                                            preferredTier = form.selectedTier,
                                            tables = insuranceTables,
                                        )
                                    } ?: "Usia atau sisa tenor tidak memenuhi ketentuan batas usia dan tabel asuransi."
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isAuto = form.inputMode == InputMode.AUTO
                            OutlinedTextField(
                                value = if (isAuto) (rule?.transactionMaxTenor?.toString() ?: "") else form.manualTenorText,
                                onValueChange = { raw ->
                                    if (!isAuto) onUpdateForm { it.copy(manualTenorText = raw.filter { c -> c.isDigit() }) }
                                },
                                readOnly = isAuto,
                                label = { Text("Tenor (bln)") },
                                placeholder = { Text(if (isAuto) "Otomatis" else "Mis. 60") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tenor_input")
                            )
                            OutlinedTextField(
                                value = if (isAuto) {
                                    rule?.let { LoanCalculator.formatRate(it.ratePercent) } ?: ""
                                } else form.manualInsuranceRateText,
                                onValueChange = { raw ->
                                    if (!isAuto) onUpdateForm { it.copy(manualInsuranceRateText = raw) }
                                },
                                readOnly = isAuto,
                                label = { Text("Asuransi (%)") },
                                placeholder = { Text(if (isAuto) "Otomatis" else "Mis. 6,569") },
                                suffix = { Text("%") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insurance_rate_input")
                            )
                        }
                        if (form.inputMode == InputMode.MANUAL && rule != null) {
                            val reqTenor = form.manualTenorText.trim().toIntOrNull()
                            val remMacro = if (form.loanProgram == LoanProgram.MIKRO) {
                                form.remainingMacroTenorText.trim().toIntOrNull()?.takeIf { it > 1 }
                            } else null
                            val mikroCap = remMacro?.minus(1)
                            val effMax = if (mikroCap != null) minOf(rule.transactionMaxTenor, mikroCap) else rule.transactionMaxTenor
                            if (reqTenor != null && reqTenor > effMax) {
                                val src = if (mikroCap != null && mikroCap < rule.transactionMaxTenor) {
                                    com.example.domain.TenorLimitSource.MIKRO_H_MINUS_1
                                } else {
                                    rule.tenorLimitSource
                                }
                                Text(
                                    text = LoanCalculator.describeTenorLimitReason(
                                        pensionType = form.pensionType,
                                        rule = rule,
                                        effectiveMaxTenor = effMax,
                                        requestedTenor = reqTenor,
                                        source = src,
                                        remainingMacroMonths = remMacro,
                                        isAutoMode = false,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .testTag("manual_tenor_error_text")
                                )
                            }
                        }
                    }
                }
            }

            // Card 3: Nilai Pinjaman & Potongan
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
                        SectionHeader(
                            stepNumber = "3",
                            title = "Nominal Pinjaman & Potongan",
                            subtitle = "Admin ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Maks DSR ${LoanCalculator.formatAdminRate(livePreview.maxDsrPercent)}% (bunga flat)"
                        )

                        MoneyInputField(
                            label = "Gaji Bersih (Rp)",
                            digits = form.salaryDigits,
                            onDigitsChange = { d -> onUpdateForm { it.copy(salaryDigits = d) } },
                            placeholder = "Rp. 4.362.700",
                            testTag = "salary_input"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyInputField(
                                label = "Plafond Pinjaman (Rp)",
                                digits = form.plafondDigits,
                                onDigitsChange = { d -> onUpdateForm { it.copy(plafondDigits = d) } },
                                placeholder = "Rp. 150.000.000",
                                testTag = "plafond_input"
                            )
                            livePreview.maxPlafondCap?.let { cap ->
                                val bracket = livePreview.plafondCapLabel.ifBlank {
                                    "${rule?.productTier?.label ?: ""} • ${form.loanProgram.label}"
                                }
                                Text(
                                    text = if (livePreview.isOverPlafondCap) {
                                        "Melebihi batas $bracket (maks. ${LoanCalculator.formatRupiahWithPrefix(cap.toDouble())})."
                                    } else {
                                        "Batas $bracket: maks. ${LoanCalculator.formatRupiahWithPrefix(cap.toDouble())}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (livePreview.isOverPlafondCap) FontWeight.Bold else FontWeight.Medium,
                                    color = if (livePreview.isOverPlafondCap) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .testTag("plafond_cap_info_text")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCalculateMaxPlafond,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(48.dp)
                                        .testTag("max_plafond_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Plafond Maks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCompareTenors,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(48.dp)
                                        .testTag("compare_tenor_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CompareArrows,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Banding Tenor",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val activeTierForRate = rule?.productTier ?: form.selectedTier ?: ProductTier.REGULAR
                        val isTableRate = form.rateMode == RateMode.TABLE
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sumber Suku Bunga",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedChoiceRow(
                                options = RateMode.entries.map { it.label },
                                selectedIndex = RateMode.entries.indexOf(form.rateMode),
                                onSelect = { idx -> onRateModeChange(RateMode.entries[idx]) },
                                testTagPrefix = "rate_mode"
                            )
                            if (formulaConfig.promoEnabled) {
                                val promoFormatted = LoanCalculator.formatAdminRate(formulaConfig.promoRatePercent)
                                FilterChip(
                                    selected = form.rateMode == RateMode.PROMO &&
                                        LoanCalculator.parsePercent(form.ratePercentText) == formulaConfig.promoRatePercent,
                                    onClick = onApplyPromoRate,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalOffer,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Pakai ${formulaConfig.promoLabel} ($promoFormatted%)",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("apply_promo_rate_chip")
                                )
                            }
                            OutlinedTextField(
                                value = form.ratePercentText,
                                onValueChange = { v ->
                                    if (!isTableRate) onUpdateForm { it.copy(ratePercentText = v) }
                                },
                                readOnly = isTableRate,
                                label = { Text("Bunga per bulan (%)") },
                                suffix = { Text("%") },
                                supportingText = {
                                    Text(
                                        if (isTableRate) {
                                            "Otomatis tabel: ${form.pensionType.shortLabel} • ${form.loanProgram.label} • ${activeTierForRate.label}"
                                        } else {
                                            "Mode promo/manual — angka bunga bisa diubah bebas."
                                        }
                                    )
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("interest_rate_input")
                            )
                        }

                        val highlightTakeover = form.loanProgram == LoanProgram.TAKE_OVER || form.loanProgram == LoanProgram.TOP_UP
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MoneyInputField(
                                label = if (highlightTakeover) "Take Over / Pelunasan (Rp)" else "Take Over (Rp)",
                                digits = form.takeoverDigits,
                                onDigitsChange = { d -> onUpdateForm { it.copy(takeoverDigits = d) } },
                                placeholder = if (highlightTakeover) "Masukkan nominal pelunasan" else "Rp. 0 (opsional)",
                                testTag = "takeover_input"
                            )
                            if (highlightTakeover) {
                                Text(
                                    text = "Disarankan diisi untuk pelunasan pada program ${form.loanProgram.label}.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = blockExpanded,
                            onExpandedChange = { blockExpanded = !blockExpanded }
                        ) {
                            OutlinedTextField(
                                value = if (form.blockMode == BlockMode.AUTO) {
                                    "Otomatis: Angsuran aktual × ${formulaConfig.defaultBlockMonths}"
                                } else {
                                    form.blockMode?.label ?: "Pilih mode blokir"
                                },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Blokir ${formulaConfig.defaultBlockMonths}× Angsuran") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = blockExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("block_mode_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = blockExpanded,
                                onDismissRequest = { blockExpanded = false }
                            ) {
                                BlockMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        onClick = {
                                            onBlockModeChange(mode)
                                            blockExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = form.blockMode == BlockMode.MANUAL) {
                            MoneyInputField(
                                label = "Nominal Blokir Manual (Rp)",
                                digits = form.manualBlockDigits,
                                onDigitsChange = { d -> onUpdateForm { it.copy(manualBlockDigits = d) } },
                                placeholder = "Rp. 0",
                                testTag = "manual_block_input"
                            )
                        }

                        MoneyInputField(
                            label = "Materai (Rp)",
                            digits = form.stampDigits,
                            onDigitsChange = { d -> onUpdateForm { it.copy(stampDigits = d) } },
                            placeholder = "Rp. 50.000",
                            testTag = "stamp_input"
                        )
                    }
                }
            }

            // Live DSR & Sisa Gaji Card
            item {
                val isOver = livePreview.isOverLimit
                val bgColor = when {
                    livePreview.remainingSalary == null -> MaterialTheme.colorScheme.surfaceVariant
                    isOver -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                }
                val fgColor = when {
                    livePreview.remainingSalary == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    isOver -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bgColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                if (livePreview.remainingSalary != null) {
                                    Icon(
                                        imageVector = if (isOver) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Perkiraan Sisa Gaji",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fgColor
                                )
                            }
                            Text(
                                text = LoanCalculator.formatRupiahWithPrefix(livePreview.remainingSalary),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor
                            )
                        }

                        if (livePreview.dsrRatio != null) {
                            val clamped = livePreview.dsrRatio.coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { clamped },
                                color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                trackColor = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Angsuran: ${LoanCalculator.formatRupiahWithPrefix(livePreview.installment)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = fgColor
                                )
                                Text(
                                    text = "Rasio: ${"%.1f".format(livePreview.dsrRatio * 100f)}% (maks ${LoanCalculator.formatAdminRate(livePreview.maxDsrPercent)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor
                                )
                            }
                            if (isOver) {
                                val tierText = if (livePreview.tierLabel.isNotBlank()) " produk ${livePreview.tierLabel}" else ""
                                val mikroText = if (form.loanProgram == LoanProgram.MIKRO) " (total Makro + Mikro)" else ""
                                Text(
                                    text = "Melebihi batas DSR ${LoanCalculator.formatAdminRate(livePreview.maxDsrPercent)}%$tierText$mikroText. Turunkan plafond atau perpanjang tenor.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor,
                                    modifier = Modifier.testTag("dsr_over_limit_hint")
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(52.dp)
                            .testTag("reset_form_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = onCalculate,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(54.dp)
                            .testTag("calculate_button")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hitung Simulasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreviewPdf,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KopNavy.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calculator_preview_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = KopNavy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pratinjau PDF", color = KopNavy, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Button(
                        onClick = onPrintPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = KopNavy, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calculator_print_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cetak PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun ExecutiveHeroSummaryCard(
    form: LoanFormState,
    rule: InsuranceRule?,
    livePreview: LivePreview,
    adminRatePercent: Double,
    maxDsrPercent: Double = 95.0
) {
    val activeTenor = if (form.inputMode == InputMode.AUTO) {
        rule?.transactionMaxTenor
    } else {
        form.manualTenorText.trim().toIntOrNull()
    }
    val plafondVal = LoanCalculator.parseMoney(form.plafondDigits)
    val isReady = livePreview.installment != null
    val isOver = livePreview.isOverLimit

    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.heroMid,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(palette.heroDark, palette.heroMid, palette.heroLight)
                    )
                )
                .dynamicCardWaveOverlay(
                    accentColor = Color.White,
                    glowColor = palette.accent,
                    strength = 1.15f,
                    batikMotif = themeConfig.batikMotif,
                    batikAlpha = 0.085f
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ESTIMASI ANGSURAN / BULAN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    val dsrLabel = LoanCalculator.formatAdminRate(maxDsrPercent)
                    val statusText = when {
                        rule?.isPlatinumPlus == true && !isOver -> "PLATINUM PLUS"
                        !isReady -> "SIAP HITUNG"
                        isOver -> "MELEBIHI $dsrLabel%"
                        else -> "AMAN • DSR ≤ $dsrLabel%"
                    }
                    val statusBg = when {
                        rule?.isPlatinumPlus == true && !isOver -> KopGold.copy(alpha = 0.25f)
                        !isReady -> Color.White.copy(alpha = 0.14f)
                        isOver -> Color(0xFFFF5A4E).copy(alpha = 0.28f)
                        else -> Color(0xFF28C780).copy(alpha = 0.24f)
                    }
                    val statusFg = when {
                        rule?.isPlatinumPlus == true && !isOver -> KopOrangeGlow
                        !isReady -> Color.White.copy(alpha = 0.9f)
                        isOver -> Color(0xFFFFB4AE)
                        else -> Color(0xFF8FF5C5)
                    }
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, statusFg.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = if (isReady) LoanCalculator.formatRupiahWithPrefix(livePreview.installment) else "Rp —",
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                // Hairline DSR progress meter inside hero card
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val ratio = (livePreview.dsrRatio ?: 0f).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = when {
                            isOver -> Color(0xFFFF6B61)
                            !isReady -> Color.White.copy(alpha = 0.25f)
                            else -> KopOrange
                        },
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Adm ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Bunga Flat",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                        Text(
                            text = if (livePreview.dsrRatio != null) "Rasio ${"%.1f".format(livePreview.dsrRatio * 100f)}%" else "Maks. ${LoanCalculator.formatAdminRate(maxDsrPercent)}% Gaji",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) Color(0xFFFFB4AE) else KopOrangeGlow
                        )
                    }
                }

                // 3-column KPI footer row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroMetricColumn(
                        label = "PLAFOND",
                        value = if (plafondVal != null && plafondVal > 0) LoanCalculator.formatRupiahWithPrefix(plafondVal) else "—",
                        modifier = Modifier.weight(1.2f)
                    )
                    HeroMetricColumn(
                        label = "TENOR",
                        value = if (activeTenor != null && activeTenor > 0) "$activeTenor bln" else "—",
                        alignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(0.75f)
                    )
                    HeroMetricColumn(
                        label = "SISA GAJI",
                        value = LoanCalculator.formatRupiahWithPrefix(livePreview.remainingSalary),
                        valueColor = if (isOver) Color(0xFFFFB4AE) else Color(0xFF8FF5C5),
                        alignment = Alignment.End,
                        modifier = Modifier.weight(1.15f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricColumn(
    label: String,
    value: String,
    valueColor: Color = Color.White,
    alignment: Alignment.Horizontal = Alignment.Start,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.62f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

