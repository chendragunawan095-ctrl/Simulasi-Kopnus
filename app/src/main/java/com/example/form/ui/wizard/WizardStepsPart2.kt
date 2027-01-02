package com.example.form.ui.wizard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
import com.example.form.model.KopnusFormType
import com.example.form.model.PdfFontOption
import com.example.form.ui.components.CompactPdfFontSelector
import com.example.form.ui.components.FormChipSelector
import com.example.form.ui.components.FormRupiahField
import com.example.form.ui.components.FormSwitchRow
import com.example.form.ui.components.FormTextField
import com.example.form.ui.components.SectionCard
import com.example.form.ui.components.SignatureSlotCard
import com.example.form.ui.theme.AmberContainer
import com.example.form.ui.theme.AmberDraft
import com.example.form.ui.theme.EmeraldContainer
import com.example.form.ui.theme.EmeraldReady
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.PosOrange
import com.example.form.util.IndoFormat

@Composable
fun StepKondisiKhusus(payload: Map<String, String>, onUpdate: (String, String) -> Unit) {
    fun v(k: String) = payload[k].orEmpty()
    val isTakeOver = FormKeys.isTakeOver(payload)
    val jenisLabel = JenisPinjaman.safeParse(v(FormKeys.JENIS_PINJAMAN)).label
    val missingDantal = FormKeys.missingTakeOverFields(payload)
    val adaTbo = v(FormKeys.ADA_TBO) == "true"
    val isAsabri = FormKeys.isAsabriPensiunan(payload)
    val gajiDiPos = FormKeys.isGajiDiKantorPos(payload)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Take Over / Dantal
        if (!isTakeOver) {
            SectionCard(
                title = "Dana Talangan (Take Over)",
                subtitle = "Dilewati otomatis — pinjaman $jenisLabel.",
                icon = Icons.Rounded.CheckCircle
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Formulir Dantal Anggota (FO-BIS-PDV-057) dan SPM Dantal (FO-BIS-PDV-056) tidak diperlukan untuk pinjaman $jenisLabel dan otomatis tidak dicetak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldReady,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                TextButton(
                    onClick = { onUpdate(FormKeys.JENIS_PINJAMAN, JenisPinjaman.TAKE_OVER.name) }
                ) {
                    Text("Pelunasan bank lain? Ubah ke Take Over")
                }
            }
        } else {
            SectionCard(
                title = "Take Over & Dana Talangan (Wajib)",
                subtitle = "Wajib diisi — mencetak Dantal Anggota (PDV-057) & SPM Dantal (PDV-056).",
                icon = Icons.Rounded.SwapHoriz
            ) {
                if (missingDantal.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Data wajib Take Over belum lengkap:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberDraft
                            )
                            Text(
                                text = missingDantal.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberDraft
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Seluruh data wajib Dantal Anggota & SPM Dantal sudah lengkap.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldReady,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                FormTextField("Bank / Koperasi Kreditur Asal *", v(FormKeys.KREDITUR_ASAL), { onUpdate(FormKeys.KREDITUR_ASAL, it) }, placeholder = "Bank Mandiri Taspen / BRI / BTPN")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("No. Rek Pinjaman Lama", v(FormKeys.NO_REK_KREDITUR_ASAL), { onUpdate(FormKeys.NO_REK_KREDITUR_ASAL, it) }, mono = true, modifier = Modifier.weight(1.2f))
                    FormTextField("Sisa Tenor", v(FormKeys.SISA_TENOR_ASAL), { onUpdate(FormKeys.SISA_TENOR_ASAL, it) }, suffix = "bln", keyboardType = KeyboardType.Number, modifier = Modifier.weight(0.8f))
                }
                FormRupiahField("Sisa Angsuran Asal", v(FormKeys.SISA_ANGSURAN_ASAL), { onUpdate(FormKeys.SISA_ANGSURAN_ASAL, it) })
                FormRupiahField(
                    label = "Nominal Dana Talangan (Pelunasan) *",
                    rawDigits = v(FormKeys.DANTAL_NOMINAL),
                    onDigitsChange = { onUpdate(FormKeys.DANTAL_NOMINAL, it) },
                    showTerbilang = true,
                    helperText = "Terhubung otomatis dgn Pelunasan Bank Lain (TTU)"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("Tgl Rencana Pelunasan *", v(FormKeys.DANTAL_TGL_PELUNASAN), { onUpdate(FormKeys.DANTAL_TGL_PELUNASAN, it) }, placeholder = "dd-mm-yyyy", mono = true, modifier = Modifier.weight(1.2f))
                    FormTextField("Batas SK Asli", v(FormKeys.DANTAL_BATAS_HARI_SK), { onUpdate(FormKeys.DANTAL_BATAS_HARI_SK, it.filter { c -> c.isDigit() }) }, suffix = "hari", keyboardType = KeyboardType.Number, modifier = Modifier.weight(0.8f))
                }
                FormTextField("Cabang KSP Nusantara", v(FormKeys.DANTAL_CABANG), { onUpdate(FormKeys.DANTAL_CABANG, it) })
                FormTextField("Transfer Dantal ke (Nama Kacab) *", v(FormKeys.DANTAL_TRANSFER_NAMA), { onUpdate(FormKeys.DANTAL_TRANSFER_NAMA, it) })
                FormTextField("Jabatan Penerima Transfer", v(FormKeys.DANTAL_TRANSFER_JABATAN), { onUpdate(FormKeys.DANTAL_TRANSFER_JABATAN, it) }, placeholder = "Kepala Kantor Cabang")
                FormTextField("No. Rek Tujuan Transfer Dantal *", v(FormKeys.DANTAL_TRANSFER_NOREK), { onUpdate(FormKeys.DANTAL_TRANSFER_NOREK, it) }, mono = true)
            }
        }

        // Blokir / TBO
        SectionCard(
            title = "Kekurangan Dokumen / Blokir (TBO)",
            subtitle = "Aktifkan untuk mencetak Blokir Inputan & Blokir Pencairan.",
            icon = Icons.Rounded.Block
        ) {
            FormSwitchRow(
                title = "Ada dokumen TBO / Blokir dana",
                checked = adaTbo,
                onCheckedChange = { onUpdate(FormKeys.ADA_TBO, it.toString()) }
            )
            if (adaTbo) {
                FormTextField("Uraian TBO — SK Pensiun", v(FormKeys.TBO_SK_DESC), { onUpdate(FormKeys.TBO_SK_DESC, it) }, placeholder = "Contoh: Asli SK Pensiun belum terbit")
                FormRupiahField("Nominal Blokir TBO SK", v(FormKeys.TBO_SK_NOMINAL), { onUpdate(FormKeys.TBO_SK_NOMINAL, it) })
                FormTextField("Uraian TBO — Non SK Pensiun", v(FormKeys.TBO_NONSK_DESC), { onUpdate(FormKeys.TBO_NONSK_DESC, it) }, placeholder = "Contoh: Asli Karip / Mutasi")
                FormRupiahField("Nominal Blokir TBO Non-SK", v(FormKeys.TBO_NONSK_NOMINAL), { onUpdate(FormKeys.TBO_NONSK_NOMINAL, it) })
                FormTextField("Batas Tanggal Pemenuhan TBO", v(FormKeys.TBO_BATAS_TGL), { onUpdate(FormKeys.TBO_BATAS_TGL, it) }, placeholder = "dd-mm-yyyy", mono = true)
                val tenorForDates = v(FormKeys.JANGKA_WAKTU).filter { it.isDigit() }.toIntOrNull() ?: 0
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField(
                        label = "Mulai Tanggal",
                        value = v(FormKeys.TGL_MULAI),
                        onValueChange = { onUpdate(FormKeys.TGL_MULAI, it) },
                        placeholder = "dd-mm-yyyy",
                        helperText = "Cetak d. Mulai tanggal",
                        mono = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tbo_tgl_mulai_input")
                    )
                    FormTextField(
                        label = "s/d (Jatuh Tempo)",
                        value = v(FormKeys.TGL_JATUH_TEMPO),
                        onValueChange = { onUpdate(FormKeys.TGL_JATUH_TEMPO, it) },
                        placeholder = "dd-mm-yyyy",
                        helperText = "Akhir tenor kredit",
                        mono = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tbo_tgl_jatuh_tempo_input")
                    )
                }
                if (tenorForDates > 0 && v(FormKeys.TGL_MULAI).isNotBlank()) {
                    val autoEnd = IndoFormat.addMonthsDdMmYyyy(v(FormKeys.TGL_MULAI), tenorForDates)
                    if (autoEnd.isNotBlank() && autoEnd != v(FormKeys.TGL_JATUH_TEMPO)) {
                        TextButton(
                            onClick = { onUpdate(FormKeys.TGL_JATUH_TEMPO, autoEnd) },
                            modifier = Modifier.testTag("tbo_auto_end_date_button")
                        ) {
                            Text("Hitung s/d otomatis (+$tenorForDates bln → $autoEnd)")
                        }
                    }
                }
                val totalBlokir = FormKeys.computeTotalBlokir(payload)
                if (totalBlokir > 0L) {
                    Text(
                        text = "Total Blokir: ${IndoFormat.formatRupiahPrefix(totalBlokir)} (${IndoFormat.terbilangRupiah(totalBlokir)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Mutasi Taspen / ASABRI
        if (gajiDiPos) {
            SectionCard(
                title = "Mutasi Gaji Pensiun",
                subtitle = "Dilewati otomatis — gaji sudah di Kantor Pos.",
                icon = Icons.Rounded.CheckCircle
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tidak perlu mengisi formulir Mutasi ${if (isAsabri) "ASABRI" else "Taspen"} karena gaji pensiun nasabah sudah dibayarkan melalui Kantor Pos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldReady,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                TextButton(
                    onClick = { onUpdate(FormKeys.GAJI_DI_KANTOR_POS, "false") }
                ) {
                    Text("Gaji ternyata di bank lain? Aktifkan form mutasi")
                }
            }
        } else {
            SectionCard(
                title = if (isAsabri) "Form Mutasi / Pengajuan ASABRI" else "Form Mutasi PT TASPEN",
                subtitle = if (isAsabri) {
                    "Wajib — Pensiunan ASABRI / TNI / Polisi (gaji belum di Kantor Pos)."
                } else {
                    "Wajib — Pensiunan PNS / Taspen (gaji belum di Kantor Pos)."
                },
                icon = Icons.Rounded.SwapHoriz
            ) {
                val ccoName = v(FormKeys.CCO_NAMA)
                if (ccoName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PIC Pengurus Mutasi (CCO): $ccoName" + v(FormKeys.CCO_NIK).takeIf { it.isNotBlank() }?.let { " • NIK $it" }.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                if (isAsabri) {
                    FormChipSelector(
                        label = "Jenis Klaim ASABRI",
                        options = listOf("PENSIUN" to "Pensiun", "THT" to "THT", "JKK" to "JKK", "JKM" to "JKM"),
                        selected = v(FormKeys.ASABRI_JENIS_KLAIM),
                        onSelect = { onUpdate(FormKeys.ASABRI_JENIS_KLAIM, it) }
                    )
                FormTextField("Jenis Pengajuan ASABRI", v(FormKeys.ASABRI_JENIS_PENGAJUAN), { onUpdate(FormKeys.ASABRI_JENIS_PENGAJUAN, it) })
                FormTextField("Kantor Bayar Baru (Bank/Pos)", v(FormKeys.MUTASI_BAYAR_BARU), { onUpdate(FormKeys.MUTASI_BAYAR_BARU, it) })
            } else {
                Text(
                    text = "Pilih Jenis Mutasi Taspen:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val options = listOf(
                    "KANTOR_BAYAR" to "Mutasi Kantor Bayar",
                    "GANTI_REK" to "Ganti No. Rek",
                    "KELUAR_CAB" to "Mutasi Keluar Cabang",
                    "ALAMAT" to "Mutasi Alamat",
                    "TUNJ_KEL" to "Tunj. Keluarga",
                    "LAINNYA" to "Lainnya"
                )
                val selectedSet = v(FormKeys.MUTASI_TASPEN_JENIS).split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (code, label) ->
                                val active = selectedSet.contains(code)
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        val next = selectedSet.toMutableSet()
                                        if (active) next.remove(code) else next.add(code)
                                        onUpdate(FormKeys.MUTASI_TASPEN_JENIS, next.joinToString(","))
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                FormTextField("Kantor Cabang Lama", v(FormKeys.MUTASI_CABANG_LAMA), { onUpdate(FormKeys.MUTASI_CABANG_LAMA, it) })
                FormTextField("Kantor Bayar Lama", v(FormKeys.MUTASI_BAYAR_LAMA), { onUpdate(FormKeys.MUTASI_BAYAR_LAMA, it) }, helperText = "Terhubung otomatis dgn Kantor Bayar Manfaat")
                FormTextField("Alamat Lama (opsional)", v(FormKeys.MUTASI_ALAMAT_LAMA), { onUpdate(FormKeys.MUTASI_ALAMAT_LAMA, it) }, singleLine = false)
                FormTextField("No. Rekening Lama", v(FormKeys.MUTASI_NOREK_LAMA), { onUpdate(FormKeys.MUTASI_NOREK_LAMA, it) }, mono = true)
                FormTextField("Kantor Cabang Baru", v(FormKeys.MUTASI_CABANG_BARU), { onUpdate(FormKeys.MUTASI_CABANG_BARU, it) })
                FormTextField("Kantor Bayar Baru", v(FormKeys.MUTASI_BAYAR_BARU), { onUpdate(FormKeys.MUTASI_BAYAR_BARU, it) })
                FormTextField("No. Rekening Baru (Oren)", v(FormKeys.MUTASI_NOREK_BARU), { onUpdate(FormKeys.MUTASI_NOREK_BARU, it) }, helperText = "Terhubung otomatis dgn No. Rek Simpanan Harian Oren", mono = true)
                if (selectedSet.contains("TUNJ_KEL")) {
                    FormTextField("Nama Anak (>21th masih sekolah/kuliah)", v(FormKeys.MUTASI_ANAK_NAMA), { onUpdate(FormKeys.MUTASI_ANAK_NAMA, it) })
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormTextField("Tgl Lahir Anak", v(FormKeys.MUTASI_ANAK_TTL), { onUpdate(FormKeys.MUTASI_ANAK_TTL, it) }, modifier = Modifier.weight(1f))
                        FormTextField("Tahun Ajaran", v(FormKeys.MUTASI_ANAK_AJARAN), { onUpdate(FormKeys.MUTASI_ANAK_AJARAN, it) }, modifier = Modifier.weight(1f))
                    }
                }
                if (selectedSet.contains("LAINNYA")) {
                    FormTextField("Catatan Mutasi Lainnya", v(FormKeys.MUTASI_LAINNYA_NOTE), { onUpdate(FormKeys.MUTASI_LAINNYA_NOTE, it) }, singleLine = false)
                }
            }
            }
        }

        // TTPJ — Tanda Terima Penyerahan Jaminan (jika blanko 3-ply habis)
        val ttpjEnabled = v(FormKeys.TTPJ_ENABLED) == "true"
        SectionCard(
            title = "TTPJ — Penyerahan Jaminan (Jika 3-Ply Habis)",
            subtitle = "FO-BIS-PDV-006 Rev. 00 • Aktifkan hanya jika blanko 3-ply di kantor sedang habis.",
            icon = Icons.Rounded.PictureAsPdf
        ) {
            FormSwitchRow(
                title = "Blanko 3-ply habis? Sertakan TTPJ",
                checked = ttpjEnabled,
                onCheckedChange = { onUpdate(FormKeys.TTPJ_ENABLED, it.toString()) }
            )
            if (ttpjEnabled) {
                FormTextField("Nomor TTPJ (opsional)", v(FormKeys.TTPJ_NOMOR), { onUpdate(FormKeys.TTPJ_NOMOR, it) }, mono = true)
                Text(
                    text = "Baris 1 otomatis SK Pensiun + A/N Nasabah + KC. Kota. Baris 2–3 hanya dicetak bila diisi manual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTextField("Jaminan 1", v(FormKeys.TTPJ_ITEM_1_JENIS), { onUpdate(FormKeys.TTPJ_ITEM_1_JENIS, it) }, placeholder = "SK Pensiun", modifier = Modifier.weight(1f))
                    FormTextField(
                        label = "Nomor SK",
                        value = v(FormKeys.TTPJ_ITEM_1_NOMOR),
                        onValueChange = { onUpdate(FormKeys.TTPJ_ITEM_1_NOMOR, it) },
                        placeholder = v(FormKeys.NO_SK_PENSIUN).ifBlank { "Otomatis" },
                        helperText = "Sinkron dgn Nomor SK Pensiun",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTextField("Jaminan 2", v(FormKeys.TTPJ_ITEM_2_JENIS), { onUpdate(FormKeys.TTPJ_ITEM_2_JENIS, it) }, placeholder = "Karip / KTPA", modifier = Modifier.weight(1f))
                    FormTextField("Nomor", v(FormKeys.TTPJ_ITEM_2_NOMOR), { onUpdate(FormKeys.TTPJ_ITEM_2_NOMOR, it) }, placeholder = "Isi manual jika ada", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTextField("Jaminan 3 (opsional)", v(FormKeys.TTPJ_ITEM_3_JENIS), { onUpdate(FormKeys.TTPJ_ITEM_3_JENIS, it) }, modifier = Modifier.weight(1f))
                    FormTextField("Nomor / Ket", v(FormKeys.TTPJ_ITEM_3_NOMOR), { onUpdate(FormKeys.TTPJ_ITEM_3_NOMOR, it) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun StepTandaTangan(
    payload: Map<String, String>,
    onUpdate: (String, String) -> Unit,
    onApplyBranchOfficers: () -> Unit
) {
    fun v(k: String) = payload[k].orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Tanggal Surat & Data Petugas",
            subtitle = "Otomatis dari Pengaturan Cabang. Bisa disesuaikan khusus untuk berkas ini.",
            icon = Icons.Rounded.Draw
        ) {
            OutlinedButton(
                onClick = onApplyBranchOfficers,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_branch_officers_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Gunakan Petugas & TTD Cabang Terbaru")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kota Surat", v(FormKeys.KOTA_SURAT), { onUpdate(FormKeys.KOTA_SURAT, it) }, capitalization = KeyboardCapitalization.Words, modifier = Modifier.weight(1f))
                FormTextField("Tanggal Surat", v(FormKeys.TGL_SURAT), { onUpdate(FormKeys.TGL_SURAT, it) }, placeholder = "dd-mm-yyyy", mono = true, modifier = Modifier.weight(1f))
            }
            FormTextField(
                label = "1. Nama AO (Account Officer)",
                value = v(FormKeys.PETUGAS_NAMA),
                onValueChange = { onUpdate(FormKeys.PETUGAS_NAMA, it) },
                helperText = "Pembukaan Rek (Petugas) & TTU (Yang Menyerahkan)"
            )
            FormTextField("NIP / NIK AO", v(FormKeys.PETUGAS_NIK), { onUpdate(FormKeys.PETUGAS_NIK, it) }, mono = true)
            FormTextField(
                label = "2. Nama Admin (Pemeriksa)",
                value = v(FormKeys.DIPERIKSA_OLEH),
                onValueChange = { onUpdate(FormKeys.DIPERIKSA_OLEH, it) },
                helperText = "Pembukaan Rek (Diperiksa), Beda Identitas (Mengetahui), & TTPJ (Yang Menerima)"
            )
            FormTextField(
                label = "3. Nama CCO (Pengurus Mutasi)",
                value = v(FormKeys.CCO_NAMA),
                onValueChange = { onUpdate(FormKeys.CCO_NAMA, it) },
                helperText = if (FormKeys.needsMutasiGaji(payload)) {
                    "PIC Mutasi aktif untuk berkas ini"
                } else {
                    "Tidak ada mutasi gaji pada berkas ini"
                }
            )
            FormTextField(
                label = "4. Kepala Cabang (Mengetahui / Kacab)",
                value = v(FormKeys.MENGETAHUI_NAMA),
                onValueChange = { onUpdate(FormKeys.MENGETAHUI_NAMA, it) },
                helperText = "Aplikasi hal. 2, Pembukaan Rek, TTU, SPM Dantal, Beda Identitas, TTPJ, & SPK hal. 3",
                capitalization = KeyboardCapitalization.Characters
            )
            FormTextField(
                label = "NIP / NIK Kepala Cabang",
                value = v(FormKeys.MENGETAHUI_NIK),
                onValueChange = { onUpdate(FormKeys.MENGETAHUI_NIK, it) },
                placeholder = "Contoh: 0893 25 07 08",
                mono = true
            )
            FormTextField(
                label = "Jabatan Kepala Cabang",
                value = v(FormKeys.MENGETAHUI_JABATAN),
                onValueChange = { onUpdate(FormKeys.MENGETAHUI_JABATAN, it) },
                placeholder = "Kepala Kantor Cabang",
                capitalization = KeyboardCapitalization.Words
            )
        }

        SectionCard(
            title = "Tanda Tangan Digital & Foto Galeri",
            subtitle = if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                com.example.form.util.SignatureFeaturePolicy.DISABLED_SHORT_NOTE
            } else {
                "Ambil foto tanda tangan dari galeri — latar kertas otomatis dihapus bersih untuk ditempel rapi di semua formulir A4."
            },
            icon = Icons.Rounded.Draw,
            accentOrange = true
        ) {
            SignatureSlotCard(
                label = "1. Nasabah / Pemohon",
                subtitle = "Otomatis tertempel pada semua formulir nasabah & baris aktif Beda Identitas.",
                encoded = v(FormKeys.SIG_NASABAH),
                onSave = { onUpdate(FormKeys.SIG_NASABAH, it) },
                testTagPrefix = "wizard_nasabah_sig",
                sizeLevel = com.example.form.util.SignatureSizeHelper.parseLevel(payload[FormKeys.SIG_NASABAH_SIZE]),
                onSizeLevelChange = { onUpdate(FormKeys.SIG_NASABAH_SIZE, it.toString()) }
            )
            val isTakeOverSig = FormKeys.isTakeOver(payload)
            val spouseDisabled = FormKeys.isSpouseDisabled(payload)
            SignatureSlotCard(
                label = if (isTakeOverSig) "2. Suami / Istri (Dantal Take Over)" else "2. Suami / Istri (Khusus Take Over)",
                subtitle = "Dicetak pada Dantal Anggota (bila peminjam bukan Janda/Duda).",
                encoded = v(FormKeys.SIG_PASANGAN),
                onSave = { onUpdate(FormKeys.SIG_PASANGAN, it) },
                testTagPrefix = "wizard_pasangan_sig",
                enabled = !spouseDisabled,
                disabledMessage = "Dinonaktifkan otomatis untuk status Janda / Duda / tidak menikah.",
                sizeLevel = com.example.form.util.SignatureSizeHelper.parseLevel(payload[FormKeys.SIG_PASANGAN_SIZE]),
                onSizeLevelChange = { onUpdate(FormKeys.SIG_PASANGAN_SIZE, it.toString()) }
            )
            SignatureSlotCard(
                label = "3. AO (Account Officer)",
                subtitle = "Pembukaan Rekening (Petugas) & TTU.",
                encoded = v(FormKeys.SIG_AO),
                onSave = { onUpdate(FormKeys.SIG_AO, it) },
                testTagPrefix = "wizard_ao_sig",
                sizeLevel = com.example.form.util.SignatureSizeHelper.parseLevel(payload[FormKeys.SIG_AO_SIZE]),
                onSizeLevelChange = { onUpdate(FormKeys.SIG_AO_SIZE, it.toString()) }
            )
            SignatureSlotCard(
                label = "4. Admin (Pemeriksa)",
                subtitle = "Pembukaan Rekening (Diperiksa), Beda Identitas (tengah), & TTPJ (tengah).",
                encoded = v(FormKeys.SIG_ADMIN),
                onSave = { onUpdate(FormKeys.SIG_ADMIN, it) },
                testTagPrefix = "wizard_admin_sig",
                sizeLevel = com.example.form.util.SignatureSizeHelper.parseLevel(payload[FormKeys.SIG_ADMIN_SIZE]),
                onSizeLevelChange = { onUpdate(FormKeys.SIG_ADMIN_SIZE, it.toString()) }
            )
            SignatureSlotCard(
                label = "5. Kepala Cabang",
                subtitle = "Aplikasi hal. 2, Pembukaan Rek, TTU, SPM Dantal, Beda Identitas (kanan), TTPJ (kanan), & SPK hal. 3.",
                encoded = v(FormKeys.SIG_KACAB),
                onSave = { onUpdate(FormKeys.SIG_KACAB, it) },
                testTagPrefix = "wizard_kacab_sig",
                sizeLevel = com.example.form.util.SignatureSizeHelper.parseLevel(payload[FormKeys.SIG_KACAB_SIZE]),
                onSizeLevelChange = { onUpdate(FormKeys.SIG_KACAB_SIZE, it.toString()) }
            )
        }
    }
}

@Composable
fun StepPilihFormulirCetak(
    payload: Map<String, String>,
    selectedForms: Set<String>,
    selectedFont: PdfFontOption,
    onSelectFont: (PdfFontOption) -> Unit,
    onToggleForm: (String) -> Unit,
    onSelectAll: () -> Unit,
    onOpenPreview: () -> Unit,
    onDirectPrint: () -> Unit
) {
    val totalPages = KopnusFormType.entries
        .filter { it.code in selectedForms }
        .sumOf { it.pageCount }
    val gajiDiPos = FormKeys.isGajiDiKantorPos(payload)
    val isAsabri = FormKeys.isAsabriPensiunan(payload)
    val isTakeOver = FormKeys.isTakeOver(payload)
    val jenisLabel = JenisPinjaman.safeParse(payload[FormKeys.JENIS_PINJAMAN]).label
    val missingDantal = FormKeys.missingTakeOverFields(payload)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Pilih Formulir A4 untuk Dicetak",
            subtitle = "${selectedForms.size} formulir dipilih • $totalPages halaman A4 siap gabung dalam 1 PDF.",
            icon = Icons.Rounded.PictureAsPdf
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onSelectAll) {
                    Text("Pilih Semua 14 Formulir (20 hal)")
                }
            }

            KopnusFormType.entries.forEach { form ->
                val checked = form.code in selectedForms
                val autoHint: String? = when (form) {
                    KopnusFormType.DANTAL_ANGGOTA,
                    KopnusFormType.SPM_DANTAL -> when {
                        isTakeOver -> "Wajib (Take Over dari bank lain)"
                        else -> "Di-skip otomatis (pinjaman $jenisLabel)"
                    }
                    KopnusFormType.MUTASI_ASABRI -> when {
                        gajiDiPos -> "Tidak perlu (gaji sudah di Kantor Pos)"
                        isAsabri -> "Otomatis dipilih (ASABRI / TNI / Polisi)"
                        else -> "Khusus pensiunan ASABRI / TNI / Polisi"
                    }
                    KopnusFormType.MUTASI_TASPEN -> when {
                        gajiDiPos -> "Tidak perlu (gaji sudah di Kantor Pos)"
                        !isAsabri -> "Otomatis dipilih (PNS / PT TASPEN)"
                        else -> "Khusus pensiunan PNS / PT TASPEN"
                    }
                    KopnusFormType.TTPJ -> if (checked) {
                        "Aktif (blanko 3-ply habis)"
                    } else {
                        "Opsional — cetak jika blanko 3-ply habis"
                    }
                    KopnusFormType.SPK -> "Wajib untuk setiap pengajuan (Asuransi)"
                    KopnusFormType.BEDA_IDENTITAS -> if (checked) {
                        "Aktif (terdapat perbedaan identitas)"
                    } else {
                        "Opsional — jika ada beda nama / TTL / TTD"
                    }
                    KopnusFormType.SKG -> if (checked) {
                        "Aktif (pengganti display gaji)"
                    } else {
                        "Opsional — jika tidak ada display gaji"
                    }
                    KopnusFormType.PENGHASILAN_TAMBAHAN -> if (checked) {
                        "Aktif (ada penghasilan di luar gaji)"
                    } else {
                        "Opsional — jika ada penghasilan tambahan"
                    }
                    else -> null
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleForm(form.code) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (checked) KopnusNavy else MaterialTheme.colorScheme.outlineVariant
                    ),
                    color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleForm(form.code) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = form.shortTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${form.formCode} • ${form.pageCount} halaman A4" + if (form.isLandscape) " (Landscape)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (autoHint != null) {
                                Text(
                                    text = autoHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = form.category,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMono,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    CompactPdfFontSelector(
                        selectedFont = selectedFont,
                        onSelectFont = onSelectFont
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            if (isTakeOver && missingDantal.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catatan Take Over — data wajib Dantal belum diisi: ${missingDantal.joinToString(", ")}.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AmberDraft,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = onOpenPreview,
                colors = ButtonDefaults.buttonColors(containerColor = PosOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("preview_and_print_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat & Pratinjau PDF ($totalPages hal A4)")
            }

            OutlinedButton(
                onClick = onDirectPrint,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("direct_print_button")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan & Cetak Sekarang")
            }
        }
    }
}
