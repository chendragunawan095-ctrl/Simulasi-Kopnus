package com.example.form.ui.wizard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.form.model.ExtraFormKeys
import com.example.form.model.FormKeys
import com.example.form.ui.components.FormChipSelector
import com.example.form.ui.components.FormRupiahField
import com.example.form.ui.components.FormSwitchRow
import com.example.form.ui.components.FormTextField
import com.example.form.ui.components.SectionCard
import com.example.form.ui.theme.AmberContainer
import com.example.form.ui.theme.AmberDraft
import com.example.form.ui.theme.EmeraldContainer
import com.example.form.ui.theme.EmeraldReady
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.util.IndoFormat

/**
 * Step 6: SPK Kesehatan (Wajib, 3 hal) + 3 Formulir Opsional:
 * SKG (tanpa display gaji), Penghasilan Tambahan, dan Beda Identitas.
 */
@Composable
fun StepSpkDanTambahan(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SpkKesehatanCard(payload, onUpdate)
        SkgGajiCard(payload, onUpdate)
        PenghasilanTambahanCard(payload, onUpdate)
        BedaIdentitasCard(payload, onUpdate)
    }
}

@Composable
private fun SpkKesehatanCard(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit
) {
    val e = ExtraFormKeys
    fun v(k: String) = payload[k].orEmpty()
    val bmiText = e.computeBmi(payload)
    val bmiCat = e.bmiCategory(bmiText)
    var showAllQuestions by remember { mutableStateOf(false) }
    val yaCount = (1..8).count { v(e.spkQ(it)).uppercase() == "YA" }

    SectionCard(
        title = "SPK — Kesehatan & Asuransi (Wajib)",
        subtitle = "FO-ASR-001 Rev. 02 (3 hal) • Otomatis dicetak di setiap pengajuan.",
        icon = Icons.Rounded.HealthAndSafety
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FormTextField(
                label = "Tinggi Badan",
                value = v(e.SPK_TINGGI),
                onValueChange = { onUpdate(e.SPK_TINGGI, it.filter { c -> c.isDigit() || c == '.' || c == ',' }) },
                suffix = "cm",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            FormTextField(
                label = "Berat Badan",
                value = v(e.SPK_BERAT),
                onValueChange = { onUpdate(e.SPK_BERAT, it.filter { c -> c.isDigit() || c == '.' || c == ',' }) },
                suffix = "kg",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
        }

        if (bmiText.isNotBlank()) {
            val isNormal = bmiCat == "Normal"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isNormal) EmeraldContainer else AmberContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "BMI Otomatis: $bmiText ($bmiCat)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isNormal) EmeraldReady else AmberDraft,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        FormChipSelector(
            label = "1a. Kondisi saat ini",
            options = listOf("SEHAT" to "Sehat", "TIDAK_SEHAT" to "Tidak Sehat"),
            selected = v(e.SPK_SEHAT_1A).ifBlank { "SEHAT" },
            onSelect = { onUpdate(e.SPK_SEHAT_1A, it) }
        )
        if (v(e.SPK_SEHAT_1A) == "TIDAK_SEHAT") {
            FormTextField("Uraian kondisi saat ini", v(e.SPK_SEHAT_1A_URAIAN), { onUpdate(e.SPK_SEHAT_1A_URAIAN, it) })
        }

        FormChipSelector(
            label = "1b. Kondisi biasanya",
            options = listOf("SEHAT" to "Sehat", "TIDAK_SEHAT" to "Tidak Sehat"),
            selected = v(e.SPK_SEHAT_1B).ifBlank { "SEHAT" },
            onSelect = { onUpdate(e.SPK_SEHAT_1B, it) }
        )
        if (v(e.SPK_SEHAT_1B) == "TIDAK_SEHAT") {
            FormTextField("Uraian kondisi biasanya", v(e.SPK_SEHAT_1B_URAIAN), { onUpdate(e.SPK_SEHAT_1B_URAIAN, it) })
        }

        FormTextField(
            label = "Kegiatan sehari-hari",
            value = v(e.SPK_KEGIATAN),
            onValueChange = { onUpdate(e.SPK_KEGIATAN, it) },
            placeholder = "Aktif di rumah / berkebun / berdagang"
        )
        FormTextField(
            label = "Aktivitas sosial",
            value = v(e.SPK_SOSIAL),
            onValueChange = { onUpdate(e.SPK_SOSIAL, it) },
            placeholder = "Pengajian / arisan / kegiatan RT"
        )
        FormTextField(
            label = "Hasil komunikasi wawancara",
            value = v(e.SPK_KOMUNIKASI),
            onValueChange = { onUpdate(e.SPK_KOMUNIKASI, it) },
            singleLine = false
        )

        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pertanyaan Kesehatan (Q1–Q8) • $yaCount dijawab YA",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showAllQuestions = !showAllQuestions }) {
                Text(if (showAllQuestions) "Ringkas" else "Buka Q1–Q8")
            }
        }

        if (!showAllQuestions && yaCount == 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Seluruh Q1–Q8 otomatis tercentang \"TIDAK\". Ketuk \"Buka Q1–Q8\" jika ada riwayat penyakit atau kebiasaan khusus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldReady,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (showAllQuestions || yaCount > 0) {
            e.spkHealthQuestions.forEach { (num, question) ->
                val ans = v(e.spkQ(num)).ifBlank { "TIDAK" }.uppercase()
                if (showAllQuestions || ans == "YA") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$num. $question",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            FormChipSelector(
                                label = "",
                                options = listOf("TIDAK" to "Tidak", "YA" to "Ya"),
                                selected = ans,
                                onSelect = { onUpdate(e.spkQ(num), it) }
                            )
                            if (ans == "YA") {
                                FormTextField(
                                    label = "Uraian wajib (penyakit / obat / RS)",
                                    value = v(e.spkQUraian(num)),
                                    onValueChange = { onUpdate(e.spkQUraian(num), it) },
                                    singleLine = false
                                )
                            }
                        }
                    }
                }
            }
        }

        FormChipSelector(
            label = "Poin 11 — Persetujuan Produk Asuransi",
            options = listOf("true" to "Setuju", "false" to "Tidak Setuju"),
            selected = if (v(e.SPK_SETUJU) == "false") "false" else "true",
            onSelect = { onUpdate(e.SPK_SETUJU, it) }
        )
    }
}

@Composable
private fun SkgGajiCard(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit
) {
    val e = ExtraFormKeys
    fun v(k: String) = payload[k].orEmpty()
    val enabled = v(e.SKG_ENABLED) == "true"

    SectionCard(
        title = "SKG — Surat Keterangan Gaji (Opsional)",
        subtitle = "Aktifkan jika tidak ada display gaji dari Taspen / Asabri.",
        icon = Icons.Rounded.Payments
    ) {
        FormSwitchRow(
            title = "Tidak ada display gaji? Sertakan SKG",
            checked = enabled,
            onCheckedChange = { onUpdate(e.SKG_ENABLED, it.toString()) }
        )
        if (enabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kode Jenis Pensiun", v(e.SKG_KODE_JENIS), { onUpdate(e.SKG_KODE_JENIS, it) }, modifier = Modifier.weight(1f))
                FormTextField("Kode Jiwa", v(e.SKG_KODE_JIWA), { onUpdate(e.SKG_KODE_JIWA, it) }, modifier = Modifier.weight(1f))
            }
            FormTextField("TMT Pensiun", v(e.SKG_TMT), { onUpdate(e.SKG_TMT, it) }, placeholder = "dd-mm-yyyy", mono = true)

            Text("Penerimaan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormRupiahField("Pensiun Pokok", v(e.SKG_PENSIUN_POKOK), { onUpdate(e.SKG_PENSIUN_POKOK, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Tunj. Istri", v(e.SKG_TUNJ_ISTRI), { onUpdate(e.SKG_TUNJ_ISTRI, it) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormRupiahField("Tunj. Anak", v(e.SKG_TUNJ_ANAK), { onUpdate(e.SKG_TUNJ_ANAK, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Tunj. Beras", v(e.SKG_TUNJ_BERAS), { onUpdate(e.SKG_TUNJ_BERAS, it) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormRupiahField("Pembulatan", v(e.SKG_PEMBULATAN), { onUpdate(e.SKG_PEMBULATAN, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Tunj. Pajak", v(e.SKG_TUNJ_PAJAK), { onUpdate(e.SKG_TUNJ_PAJAK, it) }, modifier = Modifier.weight(1f))
            }

            Text("Potongan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormRupiahField("ASKES", v(e.SKG_ASKES), { onUpdate(e.SKG_ASKES, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("PPh Ps. 21", v(e.SKG_PPH21), { onUpdate(e.SKG_PPH21, it) }, modifier = Modifier.weight(1f))
            }
            FormRupiahField("Rapel Beras", v(e.SKG_RAPEL_BERAS), { onUpdate(e.SKG_RAPEL_BERAS, it) })

            val kotor = e.computeSkgKotor(payload)
            val pot = e.computeSkgPotongan(payload)
            val bersih = e.computeSkgBersih(payload)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Jumlah Kotor: ${IndoFormat.formatRupiahPrefix(kotor)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono
                    )
                    Text(
                        text = "Jumlah Potongan: ${IndoFormat.formatRupiahPrefix(pot)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono
                    )
                    Text(
                        text = "Jumlah Bersih: ${IndoFormat.formatRupiahPrefix(bersih)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField(
                    label = "Kantor Pos Indonesia",
                    value = v(e.SKG_KANTOR_POS),
                    onValueChange = { onUpdate(e.SKG_KANTOR_POS, it) },
                    placeholder = v(FormKeys.KOTA_SURAT).ifBlank { "Otomatis kota" },
                    helperText = "Sinkron dgn Kota Surat",
                    capitalization = KeyboardCapitalization.Words,
                    modifier = Modifier.weight(1f)
                )
                FormTextField(
                    label = "Juru Bayar KPRK/KPC",
                    value = v(e.SKG_JURU_BAYAR),
                    onValueChange = { onUpdate(e.SKG_JURU_BAYAR, it) },
                    placeholder = v(FormKeys.KOTA_SURAT).ifBlank { "Otomatis kota" },
                    helperText = "Sinkron dgn Kota Surat",
                    capitalization = KeyboardCapitalization.Words,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PenghasilanTambahanCard(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit
) {
    val e = ExtraFormKeys
    fun v(k: String) = payload[k].orEmpty()
    val enabled = v(e.PT_ENABLED) == "true"

    SectionCard(
        title = "Penghasilan Tambahan (Opsional)",
        subtitle = "FO-BIS-PDV-003 Rev. 00 • Jika nasabah punya pendapatan di luar gaji pensiun.",
        icon = Icons.Rounded.AccountBalanceWallet
    ) {
        FormSwitchRow(
            title = "Ada penghasilan tambahan?",
            checked = enabled,
            onCheckedChange = { onUpdate(e.PT_ENABLED, it.toString()) }
        )
        if (enabled) {
            (1..4).forEach { i ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FormTextField(
                        label = "Sumber Penghasilan $i",
                        value = v(e.ptSumber(i)),
                        onValueChange = { onUpdate(e.ptSumber(i), it) },
                        placeholder = if (i == 1) "Contoh: Warung sembako / hasil kebun" else "Opsional"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FormRupiahField(
                            label = "Nominal $i",
                            rawDigits = v(e.ptNominal(i)),
                            onDigitsChange = { onUpdate(e.ptNominal(i), it) },
                            modifier = Modifier.weight(1.3f)
                        )
                        FilterChip(
                            selected = v(e.ptSatuan(i)).ifBlank { "BULAN" } == "BULAN",
                            onClick = { onUpdate(e.ptSatuan(i), "BULAN") },
                            label = { Text("/bln") }
                        )
                        FilterChip(
                            selected = v(e.ptSatuan(i)) == "TAHUN",
                            onClick = { onUpdate(e.ptSatuan(i), "TAHUN") },
                            label = { Text("/thn") }
                        )
                    }
                }
            }

            val total = e.computePenghasilanTambahanTotal(payload)
            if (total > 0L) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "TOTAL OTOMATIS: ${IndoFormat.formatRupiahPrefix(total)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldReady,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            FormChipSelector(
                label = "Satuan TOTAL",
                options = listOf("BULAN" to "Per Bulan", "TAHUN" to "Per Tahun"),
                selected = v(e.PT_SATUAN_TOTAL).ifBlank { "BULAN" },
                onSelect = { onUpdate(e.PT_SATUAN_TOTAL, it) }
            )
        }
    }
}

@Composable
private fun BedaIdentitasCard(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit
) {
    val e = ExtraFormKeys
    fun v(k: String) = payload[k].orEmpty()
    val enabled = v(e.BEDA_ID_ENABLED) == "true"

    SectionCard(
        title = "Perbedaan Identitas (Opsional)",
        subtitle = "FO-PDL-004 Rev. 01 • Jika ada beda nama, TTL, alamat, atau TTD antar dokumen.",
        icon = Icons.Rounded.Badge
    ) {
        FormSwitchRow(
            title = "Ada perbedaan identitas antar dokumen?",
            checked = enabled,
            onCheckedChange = { onUpdate(e.BEDA_ID_ENABLED, it.toString()) }
        )
        if (enabled) {
            val selectedDocs = v(e.BEDA_ID_DOCS).split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            Text(
                text = "Pilih dokumen yang berbeda:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                e.bedaDocOptions.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (code, label) ->
                            val active = code in selectedDocs
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = selectedDocs.toMutableSet()
                                    if (active) next.remove(code) else next.add(code)
                                    onUpdate(e.BEDA_ID_DOCS, next.joinToString(","))
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            e.bedaDocOptions.filter { it.first in selectedDocs }.forEach { (code, label) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormTextField("Nama", v(e.bedaNama(code)), { onUpdate(e.bedaNama(code), it) }, modifier = Modifier.weight(1f))
                            FormTextField("TTL", v(e.bedaTtl(code)), { onUpdate(e.bedaTtl(code), it) }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormTextField("Beda TTD", v(e.bedaTtd(code)), { onUpdate(e.bedaTtd(code), it) }, modifier = Modifier.weight(1f))
                            FormTextField("Keterangan", v(e.bedaKet(code)), { onUpdate(e.bedaKet(code), it) }, modifier = Modifier.weight(1f))
                        }
                        FormTextField("Alamat", v(e.bedaAlamat(code)), { onUpdate(e.bedaAlamat(code), it) })
                    }
                }
            }

            HorizontalDivider()
            Text(
                text = "Pernyataan Tanda Tangan yang Benar (Poin 6 — opsional):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            FormTextField("Nama Dokumen / Pernyataan", v(e.BEDA_ID_TTD_NAMA), { onUpdate(e.BEDA_ID_TTD_NAMA, it) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormTextField("Nomor", v(e.BEDA_ID_TTD_NOMOR), { onUpdate(e.BEDA_ID_TTD_NOMOR, it) }, modifier = Modifier.weight(1f))
                FormTextField("Tanggal", v(e.BEDA_ID_TTD_TGL), { onUpdate(e.BEDA_ID_TTD_TGL, it) }, placeholder = "dd-mm-yyyy", mono = true, modifier = Modifier.weight(1f))
            }
        }
    }
}
