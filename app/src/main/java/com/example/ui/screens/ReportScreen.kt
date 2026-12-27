package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PdfAndQrExporter
import com.example.domain.AoProfile
import com.example.domain.LoanCalculator
import com.example.domain.SimulationResult
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.KopPlatinum
import com.example.ui.theme.KopPlatinumContainer
import java.io.File

@Composable
fun ReportScreen(
    result: SimulationResult?,
    aoProfile: AoProfile,
    isExportingPdf: Boolean,
    onGoToCalculator: () -> Unit,
    onSave: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onContinueToForm: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (result == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = "Belum Ada Laporan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Isi data pemohon dan nominal pinjaman di tab Simulasi, lalu tekan Hitung Simulasi untuk melihat pratinjau laporan resmi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onGoToCalculator,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.testTag("empty_report_cta_button")
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buka Kalkulator")
                }
            }
        }
        return
    }

    val qrBitmap = remember(result) {
        PdfAndQrExporter.generateQrBitmap(LoanCalculator.buildQrPayload(result), 260)
    }
    val signatureBitmap = remember(aoProfile.signaturePath) {
        if (aoProfile.signaturePath.isNotBlank() && File(aoProfile.signaturePath).exists()) {
            BitmapFactory.decodeFile(aoProfile.signaturePath)
        } else null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Executive Summary Highlight Banner (stays separate from official white printout)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KopNavy,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(KopNavyDark, KopNavy, KopNavyRoyal)
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ESTIMASI TERIMA BERSIH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = LoanCalculator.formatRupiahWithPrefix(result.netDisbursement),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KopOrangeGlow
                                    )
                                }
                                Surface(
                                    color = if (result.isPlatinumPlus) KopPlatinumContainer else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (result.isPlatinumPlus) "Platinum+" else result.pensionType.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (result.isPlatinumPlus) KopPlatinum else Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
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
                                Column {
                                    Text("ANGSURAN / BLN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                    Text(
                                        LoanCalculator.formatRupiahWithPrefix(result.installment),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("SISA GAJI", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                    Text(
                                        LoanCalculator.formatRupiahWithPrefix(result.remainingSalary),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF8FF5C5)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Toolbar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSavePdf,
                            enabled = !isExportingPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("save_pdf_button")
                        ) {
                            if (isExportingPdf) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan PDF", maxLines = 1)
                            }
                        }
                        Button(
                            onClick = onSharePdf,
                            enabled = !isExportingPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = KopNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF", color = Color.White, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSave,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_simulation_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Riwayat", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onShareWhatsApp,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_whatsapp_button")
                        ) {
                            Text("Kirim WhatsApp", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onContinueToForm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KopNavyDark,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("continue_to_form_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assignment,
                            contentDescription = null,
                            tint = KopOrangeGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Lanjut ke Formulir Pengajuan (14 PDF)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Crisp White Paper-Style Report Sheet
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, KopNavy),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_kopnuspos),
                                contentDescription = "Logo Kopnuspos",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(34.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "SIMULASI KREDIT",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KopNavy
                                )
                                Text(
                                    text = LoanCalculator.formatDateDisplay(result.printDateIso).uppercase(),
                                    fontSize = 11.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = Color(0xFF4F5D73),
                                    textAlign = TextAlign.End
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(KopOrange)
                        )
                        Spacer(Modifier.height(8.dp))

                        if (result.isPlatinumPlus) {
                            Surface(
                                color = KopPlatinumContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "PLATINUM PLUS • USIA MASUK ≥ 77 / BATAS 83 TAHUN",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KopPlatinum,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        ReportRow("Kode Petugas", result.officerName.ifBlank { "-" })
                        ReportRow("Nama Pensiunan", result.customerName.ifBlank { "-" }, bold = true)
                        ReportRow("Nopen", result.nopen.ifBlank { "-" }, mono = true)
                        ReportRow("Kantor Bayar", result.office.ifBlank { "-" })
                        ReportRow("Jenis Pensiun", result.pensionType.label)
                        ReportRow("Usia", result.ageText)
                        ReportRow("Gaji Bersih", LoanCalculator.formatRupiahWithPrefix(result.salary), mono = true)
                        ReportRow("Plafond Pinjaman", LoanCalculator.formatRupiahWithPrefix(result.plafond), bold = true, mono = true)
                        ReportRow("Jangka Waktu", "${result.tenorMonths} bulan (${LoanCalculator.formatRate(result.interestRatePercent)}%/bln)")

                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFFE4ECF8),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "POTONGAN BIAYA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = KopNavy,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))

                        val blockText = if (result.blockAmount == null) {
                            "Rp 0 (dikosongkan)"
                        } else {
                            LoanCalculator.formatRupiahWithPrefix(result.blockAmount)
                        }
                        ReportRow("Blokir 3× Angsuran", blockText, mono = true)
                        ReportRow("Take Over", LoanCalculator.formatRupiahWithPrefix(result.takeover), mono = true)
                        ReportRow(
                            "Asuransi (${LoanCalculator.formatRate(result.insuranceRatePercent)}%)",
                            LoanCalculator.formatRupiahWithPrefix(result.insuranceAmount),
                            mono = true
                        )
                        ReportRow(
                            "Administrasi (${LoanCalculator.formatAdminRate(result.adminRatePercent)}%)",
                            LoanCalculator.formatRupiahWithPrefix(result.adminAmount),
                            mono = true
                        )
                        ReportRow("Materai", LoanCalculator.formatRupiahWithPrefix(result.stampAmount), mono = true)

                        HorizontalDivider(color = KopNavy, thickness = 1.2.dp, modifier = Modifier.padding(vertical = 4.dp))
                        ReportRow(
                            "Total Potongan",
                            LoanCalculator.formatRupiahWithPrefix(result.totalDeductions),
                            bold = true,
                            mono = true
                        )
                        HorizontalDivider(color = KopNavy, thickness = 1.2.dp, modifier = Modifier.padding(vertical = 4.dp))

                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFFFFF3E8),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, KopOrange.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ReportRow(
                                    "Terima Bersih",
                                    LoanCalculator.formatRupiahWithPrefix(result.netDisbursement),
                                    bold = true,
                                    mono = true,
                                    valueColor = Color(0xFF9D420B)
                                )
                                ReportRow(
                                    "Angsuran / Bulan",
                                    LoanCalculator.formatRupiahWithPrefix(result.installment),
                                    bold = true,
                                    mono = true
                                )
                                ReportRow(
                                    "Sisa Gaji",
                                    LoanCalculator.formatRupiahWithPrefix(result.remainingSalary),
                                    bold = true,
                                    mono = true,
                                    valueColor = Color(0xFF0E7A4B)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        // Official Notes
                        Surface(
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(0.8.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "KETERANGAN:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    color = Color(0xFF1E293B)
                                )
                                LoanCalculator.REPORT_NOTES.forEach { line ->
                                    Text(
                                        text = line.uppercase(),
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFF334155)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        // Signatures
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "NASABAH / DEBITUR",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KopNavy
                                )
                                Spacer(Modifier.height(48.dp))
                                Text(
                                    text = result.customerName.ifBlank { "(................)" }.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "HP: ${result.phone.ifBlank { "-" }.uppercase()}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "PETUGAS / KREDITUR",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KopNavy
                                )
                                if (signatureBitmap != null) {
                                    Image(
                                        bitmap = signatureBitmap.asImageBitmap(),
                                        contentDescription = "Tanda tangan AO",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .height(44.dp)
                                            .fillMaxWidth(0.8f)
                                            .padding(vertical = 4.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                } else {
                                    Spacer(Modifier.height(48.dp))
                                }
                                Text(
                                    text = result.officerName.ifBlank { "(................)" }.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "HP: ${aoProfile.phone.ifBlank { "-" }.uppercase()}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        // QR Reference Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QR ringkasan simulasi lokal",
                                modifier = Modifier.size(72.dp)
                            )
                            Text(
                                text = "REFERENSI SIMULASI LOKAL — BUKAN VERIFIKASI ONLINE.\nPASTIKAN HASIL AKHIR DIVERIFIKASI DENGAN KETENTUAN RESMI KOPNUSPOS.",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    bold: Boolean = false,
    mono: Boolean = false,
    valueColor: Color = Color(0xFF111827)
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) KopNavy else Color(0xFF334155),
            modifier = Modifier.weight(0.48f)
        )
        Text(
            text = ":",
            fontSize = 12.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Text(
            text = value.uppercase(),
            fontSize = 12.sp,
            fontFamily = if (mono) JetBrainsMono else null,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.52f)
        )
    }
}
