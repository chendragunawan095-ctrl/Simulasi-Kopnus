package com.example.form.ui.wizard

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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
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

@Composable
fun StepIdentitasPribadi(payload: Map<String, String>, onUpdate: (String, String) -> Unit) {
    fun v(k: String) = payload[k].orEmpty()
    val domSama = v(FormKeys.DOMISILI_SAMA_KTP) != "false"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Identitas Utama (Sesuai KTP)",
            subtitle = "Sekali isi, otomatis masuk ke seluruh 14 formulir A4.",
            icon = Icons.Rounded.Person
        ) {
            val nikDigits = v(FormKeys.NIK).filter { it.isDigit() }
            FormTextField(
                label = "NIK sesuai KTP",
                value = v(FormKeys.NIK),
                onValueChange = { onUpdate(FormKeys.NIK, it.filter { c -> c.isDigit() }.take(16)) },
                helperText = "${nikDigits.length}/16 digit",
                keyboardType = KeyboardType.Number,
                mono = true,
                maxLength = 16
            )
            FormTextField(
                label = "Nama Lengkap sesuai KTP",
                value = v(FormKeys.NAMA_LENGKAP),
                onValueChange = { onUpdate(FormKeys.NAMA_LENGKAP, it) },
                capitalization = KeyboardCapitalization.Characters
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField(
                    label = "Tempat Lahir",
                    value = v(FormKeys.TEMPAT_LAHIR),
                    onValueChange = { onUpdate(FormKeys.TEMPAT_LAHIR, it) },
                    capitalization = KeyboardCapitalization.Words,
                    modifier = Modifier.weight(1f)
                )
                FormTextField(
                    label = "Tgl Lahir",
                    value = v(FormKeys.TGL_LAHIR),
                    onValueChange = { onUpdate(FormKeys.TGL_LAHIR, it) },
                    placeholder = "dd-mm-yyyy",
                    keyboardType = KeyboardType.Number,
                    mono = true,
                    modifier = Modifier.weight(1f)
                )
            }
            FormChipSelector(
                label = "Jenis Kelamin",
                options = listOf("L" to "Laki-laki (L)", "P" to "Perempuan (P)"),
                selected = v(FormKeys.JENIS_KELAMIN),
                onSelect = { onUpdate(FormKeys.JENIS_KELAMIN, it) }
            )
            FormChipSelector(
                label = "Status Perkawinan",
                options = listOf(
                    "Kawin" to "Kawin",
                    "Belum Kawin" to "Belum Kawin",
                    "Cerai Hidup" to "Cerai Hidup",
                    "Cerai Mati" to "Cerai Mati"
                ),
                selected = v(FormKeys.STATUS_KAWIN),
                onSelect = { onUpdate(FormKeys.STATUS_KAWIN, it) }
            )
            FormChipSelector(
                label = "Agama",
                options = listOf(
                    "Islam" to "Islam",
                    "Kristen" to "Kristen",
                    "Katolik" to "Katolik",
                    "Hindu" to "Hindu",
                    "Buddha" to "Buddha",
                    "Konghucu" to "Konghucu"
                ),
                selected = v(FormKeys.AGAMA),
                onSelect = { onUpdate(FormKeys.AGAMA, it) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField(
                    label = "No. HP / WA",
                    value = v(FormKeys.NO_HP),
                    onValueChange = { onUpdate(FormKeys.NO_HP, it) },
                    keyboardType = KeyboardType.Phone,
                    mono = true,
                    modifier = Modifier.weight(1f)
                )
                FormTextField(
                    label = "Telp. Rumah",
                    value = v(FormKeys.TELP_RUMAH),
                    onValueChange = { onUpdate(FormKeys.TELP_RUMAH, it) },
                    keyboardType = KeyboardType.Phone,
                    mono = true,
                    modifier = Modifier.weight(1f)
                )
            }
            FormTextField(
                label = "Nama Ibu Kandung (sebelum menikah)",
                value = v(FormKeys.NAMA_IBU_KANDUNG),
                onValueChange = { onUpdate(FormKeys.NAMA_IBU_KANDUNG, it) },
                capitalization = KeyboardCapitalization.Characters
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val npwpDigits = v(FormKeys.NPWP).filter { it.isDigit() }
                val npwpHelper = when {
                    npwpDigits.isEmpty() -> "Opsional • 15 digit → kotak lama • 16 digit/NIK → kanan"
                    npwpDigits.length == 15 -> "15/15 digit lengkap → kotak NPWP"
                    npwpDigits.length == 16 -> "16/16 digit lengkap → kanan kotak"
                    npwpDigits.length < 15 -> "${npwpDigits.length}/15 digit (kurang ${15 - npwpDigits.length} digit!)"
                    else -> "${npwpDigits.length} digit (maksimal 16 digit)"
                }
                FormTextField(
                    label = "NPWP (opsional)",
                    value = v(FormKeys.NPWP),
                    onValueChange = { onUpdate(FormKeys.NPWP, it) },
                    helperText = npwpHelper,
                    mono = true,
                    modifier = Modifier.weight(1.3f)
                )
                FormTextField(
                    label = "Tanggungan",
                    value = v(FormKeys.JUMLAH_TANGGUNGAN),
                    onValueChange = { onUpdate(FormKeys.JUMLAH_TANGGUNGAN, it.filter { c -> c.isDigit() }) },
                    suffix = "org",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(0.7f)
                )
            }
            FormChipSelector(
                label = "Pendidikan Terakhir",
                options = listOf("SD" to "SD", "SMP" to "SMP", "SMU" to "SMA/SMU", "Diploma 3" to "D3", "S-1" to "S-1", "Lainnya" to "Lainnya"),
                selected = v(FormKeys.PENDIDIKAN),
                onSelect = { onUpdate(FormKeys.PENDIDIKAN, it) }
            )
            FormTextField(
                label = "Email (opsional)",
                value = v(FormKeys.EMAIL),
                onValueChange = { onUpdate(FormKeys.EMAIL, it) },
                keyboardType = KeyboardType.Email
            )
        }

        SectionCard(
            title = "Alamat KTP & Domisili",
            icon = Icons.Rounded.Home
        ) {
            FormTextField(
                label = "Alamat Jalan / Dusun sesuai KTP",
                value = v(FormKeys.ALAMAT_KTP),
                onValueChange = { onUpdate(FormKeys.ALAMAT_KTP, it) },
                singleLine = false,
                capitalization = KeyboardCapitalization.Words
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("RT / RW", v(FormKeys.RT_RW_KTP), { onUpdate(FormKeys.RT_RW_KTP, it) }, placeholder = "001/002", modifier = Modifier.weight(0.8f))
                FormTextField("Kelurahan / Desa", v(FormKeys.KEL_KTP), { onUpdate(FormKeys.KEL_KTP, it) }, capitalization = KeyboardCapitalization.Words, modifier = Modifier.weight(1.2f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kecamatan", v(FormKeys.KEC_KTP), { onUpdate(FormKeys.KEC_KTP, it) }, capitalization = KeyboardCapitalization.Words, modifier = Modifier.weight(1f))
                FormTextField("Kabupaten / Kota", v(FormKeys.KOTA_KTP), { onUpdate(FormKeys.KOTA_KTP, it) }, capitalization = KeyboardCapitalization.Words, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Provinsi", v(FormKeys.PROV_KTP), { onUpdate(FormKeys.PROV_KTP, it) }, capitalization = KeyboardCapitalization.Words, modifier = Modifier.weight(1f))
                FormTextField("Kode Pos", v(FormKeys.KODE_POS_KTP), { onUpdate(FormKeys.KODE_POS_KTP, it.filter { c -> c.isDigit() }.take(5)) }, keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(0.7f))
            }
            FormTextField("Sudah tinggal sejak (Bulan / Tahun)", v(FormKeys.TINGGAL_SEJAK_KTP), { onUpdate(FormKeys.TINGGAL_SEJAK_KTP, it) }, placeholder = "05 / 2010")
            FormChipSelector(
                label = "Status Tempat Tinggal",
                options = listOf(
                    "Hak Milik Pribadi" to "Milik Pribadi",
                    "Hak Milik Dinas" to "Rumah Dinas",
                    "Kontrak / Sewa" to "Kontrak / Sewa"
                ),
                selected = v(FormKeys.STATUS_RUMAH),
                onSelect = { onUpdate(FormKeys.STATUS_RUMAH, it) }
            )
            FormSwitchRow(
                title = "Alamat domisili sama dengan KTP",
                checked = domSama,
                onCheckedChange = { onUpdate(FormKeys.DOMISILI_SAMA_KTP, it.toString()) }
            )
            if (!domSama) {
                FormTextField("Alamat Domisili", v(FormKeys.ALAMAT_DOMISILI), { onUpdate(FormKeys.ALAMAT_DOMISILI, it) }, singleLine = false, capitalization = KeyboardCapitalization.Words)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("RT / RW", v(FormKeys.RT_RW_DOMISILI), { onUpdate(FormKeys.RT_RW_DOMISILI, it) }, modifier = Modifier.weight(0.8f))
                    FormTextField("Kelurahan", v(FormKeys.KEL_DOMISILI), { onUpdate(FormKeys.KEL_DOMISILI, it) }, modifier = Modifier.weight(1.2f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("Kecamatan", v(FormKeys.KEC_DOMISILI), { onUpdate(FormKeys.KEC_DOMISILI, it) }, modifier = Modifier.weight(1f))
                    FormTextField("Kota", v(FormKeys.KOTA_DOMISILI), { onUpdate(FormKeys.KOTA_DOMISILI, it) }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("Kode Pos", v(FormKeys.KODE_POS_DOMISILI), { onUpdate(FormKeys.KODE_POS_DOMISILI, it) }, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    FormTextField("Tinggal Sejak", v(FormKeys.TINGGAL_SEJAK_DOMISILI), { onUpdate(FormKeys.TINGGAL_SEJAK_DOMISILI, it) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun StepDataPensiun(payload: Map<String, String>, onUpdate: (String, String) -> Unit) {
    fun v(k: String) = payload[k].orEmpty()
    val isAsabri = FormKeys.isAsabriPensiunan(payload)
    val gajiDiPos = FormKeys.isGajiDiKantorPos(payload)
    val selectedKategori = if (isAsabri) FormKeys.KATEGORI_ASABRI else FormKeys.KATEGORI_PNS_TASPEN

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Kategori Pensiunan & Status Gaji",
            subtitle = "Menentukan apakah formulir mutasi gaji perlu diisi dan dicetak.",
            icon = Icons.Rounded.Badge
        ) {
            FormChipSelector(
                label = "Jenis Pensiunan",
                options = listOf(
                    FormKeys.KATEGORI_PNS_TASPEN to "PNS (PT TASPEN)",
                    FormKeys.KATEGORI_ASABRI to "ASABRI / TNI / Polisi"
                ),
                selected = selectedKategori,
                onSelect = { onUpdate(FormKeys.KATEGORI_PENSIUNAN, it) }
            )
            FormChipSelector(
                label = "Lokasi Gaji Pensiun Saat Ini",
                options = listOf(
                    "true" to "Sudah di Kantor Pos",
                    "false" to "Belum (Bank Lain)"
                ),
                selected = if (gajiDiPos) "true" else "false",
                onSelect = { onUpdate(FormKeys.GAJI_DI_KANTOR_POS, it) }
            )

            // Dynamic auto-selection explanation banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (gajiDiPos) EmeraldContainer else AmberContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (gajiDiPos) Icons.Rounded.CheckCircle else Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = if (gajiDiPos) EmeraldReady else AmberDraft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (gajiDiPos) {
                                "Tidak perlu formulir mutasi gaji"
                            } else if (isAsabri) {
                                "Wajib Mutasi ASABRI"
                            } else {
                                "Wajib Mutasi Taspen"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (gajiDiPos) EmeraldReady else AmberDraft
                        )
                        Text(
                            text = if (gajiDiPos) {
                                "Gaji sudah dibayar lewat Kantor Pos. Formulir mutasi otomatis dilewati."
                            } else if (isAsabri) {
                                "Pensiunan ASABRI / TNI / Polisi dengan gaji di luar Pos otomatis memakai Formulir Mutasi ASABRI."
                            } else {
                                "Pensiunan PNS dengan gaji di luar Pos otomatis memakai Formulir Mutasi PT TASPEN."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (gajiDiPos) EmeraldReady else AmberDraft
                        )
                    }
                }
            }

            if (!gajiDiPos) {
                FormTextField(
                    label = "Bank / Kantor Bayar Saat Ini (Asal)",
                    value = v(FormKeys.KANTOR_BAYAR_MANFAAT),
                    onValueChange = { onUpdate(FormKeys.KANTOR_BAYAR_MANFAAT, it) },
                    placeholder = "Contoh: Bank BRI / Mandiri Taspen / BTPN"
                )
            } else {
                FormTextField(
                    label = "Kantor Bayar Manfaat Pensiun",
                    value = v(FormKeys.KANTOR_BAYAR_MANFAAT),
                    onValueChange = { onUpdate(FormKeys.KANTOR_BAYAR_MANFAAT, it) },
                    placeholder = "PT POS INDONESIA"
                )
            }

            FormTextField("Nomor Pensiun (Nopen)", v(FormKeys.NOPEN), { onUpdate(FormKeys.NOPEN, it) }, mono = true)
            FormTextField(
                label = "Nomor SK Pensiun",
                value = v(FormKeys.NO_SK_PENSIUN),
                onValueChange = { onUpdate(FormKeys.NO_SK_PENSIUN, it) },
                helperText = "Terhubung otomatis ke TTPJ & seluruh formulir lain",
                mono = true
            )
            FormChipSelector(
                label = "Status Penerima Pensiun",
                options = listOf("Sendiri" to "Sendiri", "Janda" to "Janda", "Duda" to "Duda"),
                selected = v(FormKeys.JENIS_PENSIUN),
                onSelect = { onUpdate(FormKeys.JENIS_PENSIUN, it) }
            )
            if (FormKeys.isJenisPensiunJandaDuda(payload)) {
                Text(
                    text = "Status Janda/Duda aktif: input pasangan otomatis dikunci & Ahli Waris diset Anak Kandung.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberDraft
                )
            }
            FormTextField(
                label = "Nama Penerima (kosongkan jika sama dgn KTP)",
                value = v(FormKeys.NAMA_PENERIMA),
                onValueChange = { onUpdate(FormKeys.NAMA_PENERIMA, it) },
                placeholder = v(FormKeys.NAMA_LENGKAP).ifBlank { "Sama dengan KTP" },
                capitalization = KeyboardCapitalization.Characters
            )
            FormRupiahField(
                label = "Gaji Pensiun per Bulan",
                rawDigits = v(FormKeys.GAJI_PENSIUN),
                onDigitsChange = { onUpdate(FormKeys.GAJI_PENSIUN, it) },
                helperText = "Terhubung otomatis ke Gaji Bersih Bulan Terakhir"
            )

            if (isAsabri) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("No. KTPA (ASABRI)", v(FormKeys.NO_KTPA), { onUpdate(FormKeys.NO_KTPA, it) }, mono = true, modifier = Modifier.weight(1f))
                    FormTextField("No. KTA", v(FormKeys.NO_KTA), { onUpdate(FormKeys.NO_KTA, it) }, mono = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("NRP / NIP", v(FormKeys.NRP_NIP), { onUpdate(FormKeys.NRP_NIP, it) }, mono = true, modifier = Modifier.weight(1f))
                    FormTextField("Pangkat", v(FormKeys.PANGKAT), { onUpdate(FormKeys.PANGKAT, it) }, modifier = Modifier.weight(1f))
                }
                FormTextField("Kesatuan", v(FormKeys.KESATUAN), { onUpdate(FormKeys.KESATUAN, it) })
            }
        }

        SectionCard(
            title = "Data Pekerjaan & Keuangan (Pembukaan Rek)",
            icon = Icons.Rounded.Work
        ) {
            FormChipSelector(
                label = "Pekerjaan",
                options = listOf("Pensiunan" to "Pensiunan", "Pegawai Negeri" to "PNS", "ABRI" to "TNI / Polri", "Karyawan" to "Karyawan", "Wiraswasta" to "Wiraswasta", "Lainnya" to "Lainnya"),
                selected = v(FormKeys.PEKERJAAN),
                onSelect = { onUpdate(FormKeys.PEKERJAAN, it) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormRupiahField("Gaji Kotor", v(FormKeys.GAJI_KOTOR), { onUpdate(FormKeys.GAJI_KOTOR, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Total Potongan", v(FormKeys.TOTAL_POTONGAN_GAJI), { onUpdate(FormKeys.TOTAL_POTONGAN_GAJI, it) }, modifier = Modifier.weight(1f))
            }
            FormRupiahField("Gaji Bersih Bulan Terakhir", v(FormKeys.GAJI_BERSIH), { onUpdate(FormKeys.GAJI_BERSIH, it) })
            FormRupiahField("Pengeluaran / Bulan (opsional)", v(FormKeys.PENGELUARAN_BULAN), { onUpdate(FormKeys.PENGELUARAN_BULAN, it) })
            FormTextField("Nama Instansi / Usaha (opsional)", v(FormKeys.NAMA_INSTANSI), { onUpdate(FormKeys.NAMA_INSTANSI, it) })
            FormTextField("Nama Referensi (opsional)", v(FormKeys.NAMA_REFERENSI), { onUpdate(FormKeys.NAMA_REFERENSI, it) })
        }
    }
}

@Composable
fun StepPasanganAhliWaris(payload: Map<String, String>, onUpdate: (String, String) -> Unit) {
    fun v(k: String) = payload[k].orEmpty()
    val spouseDisabled = FormKeys.isSpouseDisabled(payload)
    val isJandaDuda = FormKeys.isJenisPensiunJandaDuda(payload)
    val spouseRole = FormKeys.spouseLabel(payload)
    val spouseRoleTitle = if (spouseRole == "SUAMI") "Suami" else "Istri"
    val hasSpouseData = v(FormKeys.NAMA_PASANGAN).isNotBlank() || v(FormKeys.NIK_PASANGAN).isNotBlank()
    val ktpAlamatPreview = listOf(v(FormKeys.ALAMAT_KTP), v(FormKeys.KEL_KTP), v(FormKeys.KOTA_KTP))
        .filter { it.isNotBlank() }
        .joinToString(", ")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Data Suami / Istri (Pasangan)",
            subtitle = if (spouseDisabled) {
                "Dinonaktifkan otomatis sesuai status pensiun / perkawinan."
            } else {
                "Otomatis terhubung ke Pembukaan Rekening, Dantal, & Ahli Waris."
            },
            icon = Icons.Rounded.FamilyRestroom
        ) {
            if (spouseDisabled) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AmberDraft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isJandaDuda) {
                                "Jenis Pensiun ${v(FormKeys.JENIS_PENSIUN)} — kolom data pasangan dikunci otomatis & Ahli Waris diarahkan ke Anak Kandung."
                            } else {
                                "Status Perkawinan ${v(FormKeys.STATUS_KAWIN)} — kolom data pasangan dikunci otomatis."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = AmberDraft
                        )
                    }
                }
            }
            FormTextField(
                label = "Nama Suami / Istri",
                value = v(FormKeys.NAMA_PASANGAN),
                onValueChange = { onUpdate(FormKeys.NAMA_PASANGAN, it) },
                capitalization = KeyboardCapitalization.Characters,
                enabled = !spouseDisabled
            )
            FormTextField(
                label = "NIK Pasangan",
                value = v(FormKeys.NIK_PASANGAN),
                onValueChange = { onUpdate(FormKeys.NIK_PASANGAN, it.filter { c -> c.isDigit() }.take(16)) },
                keyboardType = KeyboardType.Number,
                mono = true,
                enabled = !spouseDisabled
            )
            FormTextField(
                label = "Tempat, Tgl Lahir Pasangan",
                value = v(FormKeys.TTL_PASANGAN),
                onValueChange = { onUpdate(FormKeys.TTL_PASANGAN, it) },
                placeholder = "Contoh: Bungo, 10-03-1965",
                enabled = !spouseDisabled
            )
            FormTextField(
                label = "Alamat Pasangan (kosongkan jika sama)",
                value = v(FormKeys.ALAMAT_PASANGAN),
                onValueChange = { onUpdate(FormKeys.ALAMAT_PASANGAN, it) },
                placeholder = if (ktpAlamatPreview.isNotBlank()) "Sama dgn KTP: $ktpAlamatPreview" else "Sama dengan alamat KTP",
                singleLine = false,
                enabled = !spouseDisabled
            )
            FormRupiahField(
                label = "Penghasilan Pasangan / Bulan",
                rawDigits = v(FormKeys.PENGHASILAN_PASANGAN),
                onDigitsChange = { onUpdate(FormKeys.PENGHASILAN_PASANGAN, it) },
                enabled = !spouseDisabled
            )
        }

        SectionCard(
            title = "Ahli Waris",
            subtitle = "Data ahli waris untuk formulir aplikasi & SPK.",
            icon = Icons.Rounded.Person
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (spouseDisabled) AmberContainer else EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = if (spouseDisabled) AmberDraft else EmeraldReady,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (spouseDisabled) {
                            "Status Janda / Duda / tidak menikah — hubungan ahli waris otomatis Anak Kandung."
                        } else {
                            "Status Menikah — ahli waris otomatis $spouseRoleTitle & terhubung dengan data pasangan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (spouseDisabled) AmberDraft else EmeraldReady
                    )
                }
            }
            if (!spouseDisabled) {
                OutlinedButton(
                    onClick = {
                        onUpdate(FormKeys.HUBUNGAN_AHLI_WARIS, spouseRole)
                        onUpdate(FormKeys.NIK_AHLI_WARIS, v(FormKeys.NIK_PASANGAN))
                        onUpdate(FormKeys.NAMA_AHLI_WARIS, v(FormKeys.NAMA_PASANGAN))
                        val almtPasangan = v(FormKeys.ALAMAT_PASANGAN)
                        if (almtPasangan.isNotBlank()) {
                            onUpdate(FormKeys.ALAMAT_AHLI_WARIS, almtPasangan)
                        } else {
                            onUpdate(FormKeys.ALAMAT_AHLI_WARIS, v(FormKeys.ALAMAT_KTP))
                            onUpdate(FormKeys.RT_RW_AW, v(FormKeys.RT_RW_KTP))
                            onUpdate(FormKeys.KEL_AW, v(FormKeys.KEL_KTP))
                            onUpdate(FormKeys.KEC_AW, v(FormKeys.KEC_KTP))
                            onUpdate(FormKeys.KOTA_AW, v(FormKeys.KOTA_KTP))
                            onUpdate(FormKeys.KODE_POS_AW, v(FormKeys.KODE_POS_KTP).filter { c -> c.isDigit() }.take(5))
                            onUpdate(FormKeys.TINGGAL_SEJAK_AW, v(FormKeys.TINGGAL_SEJAK_KTP))
                        }
                    },
                    enabled = hasSpouseData,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_spouse_to_heir_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin data $spouseRoleTitle ke ahli waris",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("SALIN DATA $spouseRole")
                }
            }
            FormTextField("NIK Ahli Waris", v(FormKeys.NIK_AHLI_WARIS), { onUpdate(FormKeys.NIK_AHLI_WARIS, it.filter { c -> c.isDigit() }.take(16)) }, keyboardType = KeyboardType.Number, mono = true)
            FormTextField("Nama Ahli Waris", v(FormKeys.NAMA_AHLI_WARIS), { onUpdate(FormKeys.NAMA_AHLI_WARIS, it) }, capitalization = KeyboardCapitalization.Characters)
            FormTextField(
                label = "Hubungan Keluarga",
                value = v(FormKeys.HUBUNGAN_AHLI_WARIS),
                onValueChange = { onUpdate(FormKeys.HUBUNGAN_AHLI_WARIS, it) },
                placeholder = if (spouseDisabled) "ANAK KANDUNG" else spouseRole,
                helperText = if (spouseDisabled) "Otomatis ANAK KANDUNG (Janda / Duda / tidak menikah)" else "Otomatis $spouseRole (bisa diubah jika berbeda)"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("No. HP Ahli Waris", v(FormKeys.HP_AW), { onUpdate(FormKeys.HP_AW, it) }, keyboardType = KeyboardType.Phone, mono = true, modifier = Modifier.weight(1f))
                FormTextField("Telp Rumah", v(FormKeys.TELP_AW), { onUpdate(FormKeys.TELP_AW, it) }, keyboardType = KeyboardType.Phone, mono = true, modifier = Modifier.weight(1f))
            }
            FormTextField("Alamat Ahli Waris", v(FormKeys.ALAMAT_AHLI_WARIS), { onUpdate(FormKeys.ALAMAT_AHLI_WARIS, it) }, singleLine = false, capitalization = KeyboardCapitalization.Characters)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("RT / RW", v(FormKeys.RT_RW_AW), { onUpdate(FormKeys.RT_RW_AW, it) }, modifier = Modifier.weight(0.8f))
                FormTextField("Kelurahan", v(FormKeys.KEL_AW), { onUpdate(FormKeys.KEL_AW, it) }, modifier = Modifier.weight(1.2f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kecamatan", v(FormKeys.KEC_AW), { onUpdate(FormKeys.KEC_AW, it) }, modifier = Modifier.weight(1f))
                FormTextField("Kota / Kab", v(FormKeys.KOTA_AW), { onUpdate(FormKeys.KOTA_AW, it) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kode Pos", v(FormKeys.KODE_POS_AW), { onUpdate(FormKeys.KODE_POS_AW, it.filter { c -> c.isDigit() }.take(5)) }, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                FormTextField("Tinggal Sejak", v(FormKeys.TINGGAL_SEJAK_AW), { onUpdate(FormKeys.TINGGAL_SEJAK_AW, it) }, modifier = Modifier.weight(1f))
            }
        }

        SectionCard(
            title = "Pihak Darurat (Tidak Satu Rumah)",
            subtitle = "Terpisah dari Ahli Waris • khusus bagian Kontak Darurat pada Pembukaan Rekening.",
            icon = Icons.Rounded.PhoneInTalk
        ) {
            OutlinedButton(
                onClick = {
                    onUpdate(FormKeys.DARURAT_NAMA, v(FormKeys.NAMA_AHLI_WARIS))
                    onUpdate(FormKeys.DARURAT_HUBUNGAN, v(FormKeys.HUBUNGAN_AHLI_WARIS))
                    onUpdate(FormKeys.DARURAT_TELP, v(FormKeys.HP_AW).ifBlank { v(FormKeys.TELP_AW) })
                    onUpdate(FormKeys.DARURAT_ALAMAT, v(FormKeys.ALAMAT_AHLI_WARIS))
                    onUpdate(FormKeys.DARURAT_RT_RW, v(FormKeys.RT_RW_AW))
                    onUpdate(FormKeys.DARURAT_KEL, v(FormKeys.KEL_AW))
                    onUpdate(FormKeys.DARURAT_KEC, v(FormKeys.KEC_AW))
                    onUpdate(FormKeys.DARURAT_KOTA, v(FormKeys.KOTA_AW))
                    onUpdate(FormKeys.DARURAT_KODE_POS, v(FormKeys.KODE_POS_AW).filter { c -> c.isDigit() }.take(5))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin dari Ahli Waris", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("SALIN DARI AHLI WARIS (OPSIONAL)")
            }
            FormTextField("Nama Kontak Darurat", v(FormKeys.DARURAT_NAMA), { onUpdate(FormKeys.DARURAT_NAMA, it) }, capitalization = KeyboardCapitalization.Characters)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Hubungan", v(FormKeys.DARURAT_HUBUNGAN), { onUpdate(FormKeys.DARURAT_HUBUNGAN, it) }, placeholder = "SAUDARA / KERABAT", modifier = Modifier.weight(1f))
                FormTextField("No. Telepon / HP", v(FormKeys.DARURAT_TELP), { onUpdate(FormKeys.DARURAT_TELP, it) }, keyboardType = KeyboardType.Phone, mono = true, modifier = Modifier.weight(1f))
            }
            FormTextField("Alamat (Tidak Satu Rumah)", v(FormKeys.DARURAT_ALAMAT), { onUpdate(FormKeys.DARURAT_ALAMAT, it) }, singleLine = false, capitalization = KeyboardCapitalization.Characters)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("RT / RW", v(FormKeys.DARURAT_RT_RW), { onUpdate(FormKeys.DARURAT_RT_RW, it) }, modifier = Modifier.weight(0.8f))
                FormTextField("Kelurahan", v(FormKeys.DARURAT_KEL), { onUpdate(FormKeys.DARURAT_KEL, it) }, modifier = Modifier.weight(1.2f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Kecamatan", v(FormKeys.DARURAT_KEC), { onUpdate(FormKeys.DARURAT_KEC, it) }, modifier = Modifier.weight(1f))
                FormTextField("Kota / Kab", v(FormKeys.DARURAT_KOTA), { onUpdate(FormKeys.DARURAT_KOTA, it) }, modifier = Modifier.weight(1f))
            }
            FormTextField("Kode Pos Darurat", v(FormKeys.DARURAT_KODE_POS), { onUpdate(FormKeys.DARURAT_KODE_POS, it.filter { c -> c.isDigit() }.take(5)) }, keyboardType = KeyboardType.Number, mono = true)
        }
    }
}

@Composable
fun StepPinjamanTtu(payload: Map<String, String>, onUpdate: (String, String) -> Unit) {
    fun v(k: String) = payload[k].orEmpty()
    val plafonVal = IndoFormat.parseLongSafe(v(FormKeys.PLAFON))
    val tenorVal = v(FormKeys.JANGKA_WAKTU).toIntOrNull() ?: 0
    val totalBersih = FormKeys.computeTotalBersihTtu(payload)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "Pengajuan Pinjaman & Rekening",
            icon = Icons.Rounded.AccountBalance
        ) {
            FormChipSelector(
                label = "Jenis Pinjaman",
                options = JenisPinjaman.entries.map { it.name to it.label },
                selected = v(FormKeys.JENIS_PINJAMAN),
                onSelect = { onUpdate(FormKeys.JENIS_PINJAMAN, it) }
            )
            val isTakeOver = FormKeys.isTakeOver(payload)
            val jenisLabel = JenisPinjaman.safeParse(v(FormKeys.JENIS_PINJAMAN)).label
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isTakeOver) AmberContainer else EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isTakeOver) Icons.Rounded.SwapHoriz else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isTakeOver) AmberDraft else EmeraldReady,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isTakeOver) {
                                "Wajib 2 Surat Dana Talangan (Dantal)"
                            } else {
                                "Formulir Dana Talangan dilewati"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isTakeOver) AmberDraft else EmeraldReady
                        )
                        Text(
                            text = if (isTakeOver) {
                                "Take Over dari bank lain wajib mengisi Dantal Anggota (FO-BIS-PDV-057) & SPM Dantal (FO-BIS-PDV-056)."
                            } else {
                                "Untuk pinjaman $jenisLabel, surat Dantal Anggota & SPM Dantal otomatis di-skip dan tidak dicetak."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isTakeOver) AmberDraft else EmeraldReady
                        )
                    }
                }
            }
            FormChipSelector(
                label = "Tujuan Pinjaman",
                options = listOf("Konsumsi" to "Konsumsi", "Modal Kerja" to "Modal Kerja", "Investasi" to "Investasi", "Lainnya" to "Lainnya"),
                selected = v(FormKeys.TUJUAN_PINJAMAN),
                onSelect = { onUpdate(FormKeys.TUJUAN_PINJAMAN, it) }
            )
            if (v(FormKeys.TUJUAN_PINJAMAN).equals("Lainnya", true)) {
                FormTextField("Sebutkan tujuan lainnya", v(FormKeys.TUJUAN_LAINNYA), { onUpdate(FormKeys.TUJUAN_LAINNYA, it) })
            }
            FormRupiahField(
                label = "Nominal Plafon Pinjaman",
                rawDigits = v(FormKeys.PLAFON),
                onDigitsChange = { onUpdate(FormKeys.PLAFON, it) },
                showTerbilang = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField(
                    label = "Jangka Waktu",
                    value = v(FormKeys.JANGKA_WAKTU),
                    onValueChange = { onUpdate(FormKeys.JANGKA_WAKTU, it.filter { c -> c.isDigit() }.take(3)) },
                    suffix = "bln",
                    keyboardType = KeyboardType.Number,
                    mono = true,
                    modifier = Modifier.weight(0.75f)
                )
                FormRupiahField(
                    label = "Angsuran / Bulan",
                    rawDigits = v(FormKeys.ANGSURAN),
                    onDigitsChange = { onUpdate(FormKeys.ANGSURAN, it) },
                    modifier = Modifier.weight(1.25f)
                )
            }
            if (plafonVal > 0L && tenorVal > 0) {
                Button(
                    onClick = {
                        val est = IndoFormat.estimateMonthlyInstallment(plafonVal, tenorVal)
                        onUpdate(FormKeys.ANGSURAN, est.toString())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hitung Estimasi Angsuran (Flat 14%/th)")
                }
            }
            FormTextField("Nomor Perjanjian Kredit (PK)", v(FormKeys.NO_PK), { onUpdate(FormKeys.NO_PK, it) }, placeholder = "001/PR-PSN/XII/2026", mono = true)
            FormTextField(
                label = "No. Rek Simpanan Harian Oren",
                value = v(FormKeys.NO_REK_OREN),
                onValueChange = { onUpdate(FormKeys.NO_REK_OREN, it) },
                helperText = "Terhubung otomatis ke No. Rekening Baru (Mutasi)",
                mono = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("No. Keanggotaan", v(FormKeys.NO_ANGGOTA), { onUpdate(FormKeys.NO_ANGGOTA, it) }, mono = true, modifier = Modifier.weight(1f))
                FormTextField("No. Rek Kredit", v(FormKeys.NO_REK_KREDIT), { onUpdate(FormKeys.NO_REK_KREDIT, it) }, mono = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormTextField("Tgl Mulai", v(FormKeys.TGL_MULAI), { onUpdate(FormKeys.TGL_MULAI, it) }, placeholder = "dd-mm-yyyy", mono = true, modifier = Modifier.weight(1f))
                FormTextField("Jatuh Tempo", v(FormKeys.TGL_JATUH_TEMPO), { onUpdate(FormKeys.TGL_JATUH_TEMPO, it) }, placeholder = "dd-mm-yyyy", mono = true, modifier = Modifier.weight(1f))
            }
            FormChipSelector(
                label = "Rekening Pencairan",
                options = listOf("Rekening Milik Sendiri" to "Rek. Sendiri", "Tunai" to "Tunai", "Rekening Pihak Lain" to "Pihak Lain"),
                selected = v(FormKeys.CARA_PENCAIRAN),
                onSelect = { onUpdate(FormKeys.CARA_PENCAIRAN, it) }
            )
            FormTextField("Bank Penerima Pencairan", v(FormKeys.REK_PENCAIRAN_BANK), { onUpdate(FormKeys.REK_PENCAIRAN_BANK, it) }, placeholder = "KSP NUSANTARA / BANK ...")
        }

        SectionCard(
            title = "Rincian Potongan TTU (Landscape A4)",
            subtitle = "Total Bersih Penerimaan & Terbilang dihitung otomatis.",
            icon = Icons.Rounded.AccountBalance
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormRupiahField("Asuransi", v(FormKeys.TTU_ASURANSI), { onUpdate(FormKeys.TTU_ASURANSI, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Provisi", v(FormKeys.TTU_PROVISI), { onUpdate(FormKeys.TTU_PROVISI, it) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormRupiahField("Angsuran Dimuka", v(FormKeys.TTU_ANGSURAN_DIMUKA), { onUpdate(FormKeys.TTU_ANGSURAN_DIMUKA, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("SMK", v(FormKeys.TTU_SMK), { onUpdate(FormKeys.TTU_SMK, it) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormRupiahField("Materai", v(FormKeys.TTU_MATERAI), { onUpdate(FormKeys.TTU_MATERAI, it) }, modifier = Modifier.weight(1f))
                FormRupiahField(
                    label = "Pelunasan Bank Lain",
                    rawDigits = v(FormKeys.TTU_PELUNASAN_BANK),
                    onDigitsChange = { onUpdate(FormKeys.TTU_PELUNASAN_BANK, it) },
                    helperText = if (FormKeys.isTakeOver(payload)) "Sinkron dgn Nominal Dantal" else null,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormRupiahField("Top Up Kopnus", v(FormKeys.TTU_TOPUP_KOPNUS), { onUpdate(FormKeys.TTU_TOPUP_KOPNUS, it) }, modifier = Modifier.weight(1f))
                FormRupiahField("Blokir Angsuran", v(FormKeys.TTU_BLOKIR_ANGSURAN), { onUpdate(FormKeys.TTU_BLOKIR_ANGSURAN, it) }, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Total Bersih Diterima Nasabah",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldReady
                    )
                    Text(
                        text = IndoFormat.formatRupiahPrefix(totalBersih),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldReady
                    )
                    if (totalBersih > 0L) {
                        Text(
                            text = IndoFormat.terbilangRupiah(totalBersih),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldReady
                        )
                    }
                }
            }
        }
    }
}
