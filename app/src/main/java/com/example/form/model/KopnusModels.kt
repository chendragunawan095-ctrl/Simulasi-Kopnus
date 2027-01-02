package com.example.form.model

import com.example.form.util.IndoFormat

enum class JenisPinjaman(val label: String) {
    NEW("New"),
    TAKE_OVER("Take Over"),
    TOP_UP("Top Up"),
    MIKRO("Mikro");

    companion object {
        fun safeParse(raw: String?): JenisPinjaman =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class ApplicationStatus(val label: String) {
    DRAFT("Draf"),
    READY("Siap Cetak"),
    PRINTED("Sudah Cetak");

    companion object {
        fun safeParse(raw: String?): ApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class KopnusFormType(
    val code: String,
    val title: String,
    val shortTitle: String,
    val assetFile: String,
    val pageCount: Int,
    val isLandscape: Boolean = false,
    val formCode: String = "",
    val category: String = "Utama"
) {
    APLIKASI(
        code = "APLIKASI",
        title = "Aplikasi Permohonan & Pemberian Kuasa",
        shortTitle = "Aplikasi Pinjaman",
        assetFile = "forms/aplikasi_permohonan.pdf",
        pageCount = 2,
        formCode = "FO-PDL-001 Rev. 01",
        category = "Wajib"
    ),
    PEMBUKAAN_REK(
        code = "PEMBUKAAN_REK",
        title = "Pembukaan Rek. Keanggotaan Simpanan & Pinjaman",
        shortTitle = "Pembukaan Rekening",
        assetFile = "forms/pembukaan_rek.pdf",
        pageCount = 1,
        formCode = "FO-BIS-PDV-042 Rev. 00",
        category = "Wajib"
    ),
    TTU(
        code = "TTU",
        title = "Tanda Terima Uang (Pencairan)",
        shortTitle = "Tanda Terima Uang",
        assetFile = "forms/ttu.pdf",
        pageCount = 1,
        isLandscape = true,
        formCode = "A4 Landscape",
        category = "Wajib"
    ),
    BLOKIR_INPUTAN(
        code = "BLOKIR_INPUTAN",
        title = "Surat Pernyataan Kekurangan Dokumen (Blokir Inputan)",
        shortTitle = "Blokir Inputan",
        assetFile = "forms/blokir_inputan.pdf",
        pageCount = 1,
        formCode = "Kondisi TBO",
        category = "Blokir / TBO"
    ),
    BLOKIR_PENCAIRAN(
        code = "BLOKIR_PENCAIRAN",
        title = "Surat Pernyataan & Kuasa Pendebetan (Blokir Pencairan)",
        shortTitle = "Blokir Pencairan",
        assetFile = "forms/blokir_pencairan.pdf",
        pageCount = 2,
        formCode = "Kondisi TBO",
        category = "Blokir / TBO"
    ),
    DANTAL_ANGGOTA(
        code = "DANTAL_ANGGOTA",
        title = "Surat Pernyataan Dana Talangan Anggota",
        shortTitle = "Dantal Anggota",
        assetFile = "forms/dantal_anggota.pdf",
        pageCount = 1,
        formCode = "FO-BIS-PDV-057 Rev. 00",
        category = "Take Over"
    ),
    SPM_DANTAL(
        code = "SPM_DANTAL",
        title = "SPM & Pernyataan Dana Talangan",
        shortTitle = "SPM Dantal",
        assetFile = "forms/spm_dantal.pdf",
        pageCount = 1,
        formCode = "FO-BIS-PDV-056 Rev. 00",
        category = "Take Over"
    ),
    MUTASI_TASPEN(
        code = "MUTASI_TASPEN",
        title = "Permohonan Mutasi Taspen (Finansial & Non-Finansial)",
        shortTitle = "Mutasi Taspen",
        assetFile = "forms/mutasi_taspen.pdf",
        pageCount = 2,
        formCode = "PT TASPEN",
        category = "Mutasi"
    ),
    MUTASI_ASABRI(
        code = "MUTASI_ASABRI",
        title = "Formulir Pengajuan & SP3R ASABRI",
        shortTitle = "Mutasi ASABRI",
        assetFile = "forms/mutasi_asabri.pdf",
        pageCount = 2,
        formCode = "PT ASABRI",
        category = "Mutasi"
    ),
    TTPJ(
        code = "TTPJ",
        title = "Tanda Terima Penyerahan Jaminan (3-Ply Habis)",
        shortTitle = "TTPJ (Jaminan)",
        assetFile = "forms/ttpj.pdf",
        pageCount = 1,
        formCode = "FO-BIS-PDV-006 Rev. 00",
        category = "3-Ply Habis"
    ),
    SPK(
        code = "SPK",
        title = "Surat Pernyataan Kesehatan (Asuransi Kredit)",
        shortTitle = "SPK Kesehatan",
        assetFile = "forms/spk.pdf",
        pageCount = 3,
        formCode = "FO-ASR-001 Rev. 02",
        category = "Wajib"
    ),
    BEDA_IDENTITAS(
        code = "BEDA_IDENTITAS",
        title = "Surat Pernyataan Perbedaan Identitas",
        shortTitle = "Beda Identitas",
        assetFile = "forms/beda_identitas.pdf",
        pageCount = 1,
        formCode = "FO-PDL-004 Rev. 01",
        category = "Opsional"
    ),
    SKG(
        code = "SKG",
        title = "Surat Keterangan Gaji (Tanpa Display Gaji)",
        shortTitle = "SKG (Gaji)",
        assetFile = "forms/skg.pdf",
        pageCount = 1,
        formCode = "Kantor Pos",
        category = "Opsional"
    ),
    PENGHASILAN_TAMBAHAN(
        code = "PENGHASILAN_TAMBAHAN",
        title = "Surat Pernyataan Penghasilan Tambahan",
        shortTitle = "Penghasilan Tambahan",
        assetFile = "forms/penghasilan_tambahan.pdf",
        pageCount = 1,
        formCode = "FO-BIS-PDV-003 Rev. 00",
        category = "Opsional"
    );

    companion object {
        fun fromCode(code: String): KopnusFormType? = entries.firstOrNull { it.code == code }
    }
}

data class LoanApplicationDoc(
    val id: String = "",
    val customerName: String = "",
    val nik: String = "",
    val nopen: String = "",
    val mitraBayar: String = "TASPEN",
    val jenisPinjaman: String = JenisPinjaman.NEW.name,
    val plafon: Long = 0L,
    val status: String = ApplicationStatus.DRAFT.name,
    val payload: Map<String, String> = emptyMap(),
    val selectedForms: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val parsedJenis: JenisPinjaman get() = JenisPinjaman.safeParse(jenisPinjaman)
    val parsedStatus: ApplicationStatus get() = ApplicationStatus.safeParse(status)
    val parsedForms: List<KopnusFormType>
        get() = selectedForms.mapNotNull { KopnusFormType.fromCode(it) }

    fun field(key: String): String = payload[key].orEmpty()

    fun completionFraction(): Float {
        val essential = listOf(
            "namaLengkap", "nik", "tempatLahir", "tglLahir", "alamatKtp",
            "noHp", "nopen", "noSkPensiun", "plafon", "jangkaWaktu",
            "angsuran", "noRekOren", "namaAhliWaris"
        )
        val filled = essential.count { field(it).isNotBlank() }
        return filled.toFloat() / essential.size.toFloat()
    }
}

data class BranchDefaults(
    val id: String = "branch",
    val kotaCabang: String = "Muara Bungo",
    val namaCabang: String = "Muara Bungo",
    val petugasNama: String = "",
    val petugasNik: String = "",
    val diperiksaOleh: String = "",
    val adminNik: String = "",
    val ccoNama: String = "",
    val ccoNik: String = "",
    val mengetahuiNama: String = "JON EKA SAPUTRA",
    val mengetahuiJabatan: String = "Kepala Kantor Cabang",
    val kacabNama: String = "",
    val kacabNik: String = "",
    val kacabNoRek: String = "",
    val aoSignature: String = "",
    val adminSignature: String = "",
    val kacabSignature: String = "",
    val aoSigSize: Int = 0,
    val adminSigSize: Int = 0,
    val kacabSigSize: Int = 0,
    val updatedAtMillis: Long = 0L
)

/**
 * Strongly typed keys stored inside LoanApplicationDoc.payload.
 * All keys are shared once across ALL 14 A4 Kopnuspos forms!
 */
object FormKeys {
    // 1. Identitas Pribadi
    const val NIK = "nik"
    const val NAMA_LENGKAP = "namaLengkap"
    const val TEMPAT_LAHIR = "tempatLahir"
    const val TGL_LAHIR = "tglLahir" // dd-MM-yyyy
    const val JENIS_KELAMIN = "jenisKelamin" // L / P
    const val STATUS_KAWIN = "statusKawin" // Kawin / Belum Kawin / Cerai Hidup / Cerai Mati
    const val AGAMA = "agama" // Islam / Kristen / Katolik / Hindu / Buddha / Konghucu
    const val TELP_RUMAH = "telpRumah"
    const val NO_HP = "noHp"
    const val EMAIL = "email"
    const val NAMA_IBU_KANDUNG = "namaIbuKandung"
    const val JUMLAH_TANGGUNGAN = "jumlahTanggungan"
    const val JENIS_IDENTITAS = "jenisIdentitas" // KTP / SIM / PASPOR / KITAS / Lainnya
    const val MASA_BERLAKU_KTP = "masaBerlakuKtp"
    const val PENDIDIKAN = "pendidikan" // SD / SMP / SMU / Diploma 3 / S-1 / Lainnya
    const val KEWARGANEGARAAN = "kewarganegaraan" // WNI / WNA
    const val NPWP = "npwp"
    const val ALAMAT_KTP = "alamatKtp"
    const val RT_RW_KTP = "rtRwKtp"
    const val KEL_KTP = "kelKtp"
    const val KEC_KTP = "kecKtp"
    const val KOTA_KTP = "kotaKtp"
    const val PROV_KTP = "provKtp"
    const val KODE_POS_KTP = "kodePosKtp"
    const val TINGGAL_SEJAK_KTP = "tinggalSejakKtp"
    const val STATUS_RUMAH = "statusRumah" // Hak Milik Pribadi / Hak Milik Dinas / Kontrak / Sewa
    const val DOMISILI_SAMA_KTP = "domisiliSamaKtp" // "true"/"false"
    const val ALAMAT_DOMISILI = "alamatDomisili"
    const val RT_RW_DOMISILI = "rtRwDomisili"
    const val KEL_DOMISILI = "kelDomisili"
    const val KEC_DOMISILI = "kecDomisili"
    const val KOTA_DOMISILI = "kotaDomisili"
    const val KODE_POS_DOMISILI = "kodePosDomisili"
    const val TINGGAL_SEJAK_DOMISILI = "tinggalSejakDomisili"
    const val ALAMAT_SURAT = "alamatSurat" // Sesuai Kartu Identitas / Domisili / Kantor

    // 2. Data Pensiun & Pekerjaan
    const val KATEGORI_PENSIUNAN = "kategoriPensiunan" // PNS_TASPEN / ASABRI_TNI_POLRI
    const val GAJI_DI_KANTOR_POS = "gajiDiKantorPos" // "true" / "false"
    const val MITRA_BAYAR = "mitraBayar" // TASPEN / ASABRI / Lainnya
    const val KANTOR_BAYAR_MANFAAT = "kantorBayarManfaat" // PT POS INDONESIA / BANK ...
    const val NOPEN = "nopen"
    const val NO_KTPA = "noKtpa"
    const val NO_KTA = "noKta"
    const val NRP_NIP = "nrpNip"
    const val PANGKAT = "pangkat"
    const val KESATUAN = "kesatuan"
    const val NO_SK_PENSIUN = "noSkPensiun"
    const val JENIS_PENSIUN = "jenisPensiun" // Sendiri / Janda / Duda
    const val NAMA_PENERIMA = "namaPenerima"
    const val HUBUNGAN_PENERIMA = "hubunganPenerima" // Yang Bersangkutan / istri/suami / orang tua / anak / wali
    const val GAJI_PENSIUN = "gajiPensiun"
    const val GAJI_KOTOR = "gajiKotor"
    const val TOTAL_POTONGAN_GAJI = "totalPotonganGaji"
    const val GAJI_BERSIH = "gajiBersih"
    const val PEKERJAAN = "pekerjaan" // Pegawai Negeri / Karyawan / ABRI / Wiraswasta / Lainnya
    const val PENGHASILAN_BULAN = "penghasilanBulan"
    const val PENGELUARAN_BULAN = "pengeluaranBulan"
    const val NAMA_INSTANSI = "namaInstansi"
    const val JENIS_USAHA = "jenisUsaha"
    const val ALAMAT_KANTOR = "alamatKantor"
    const val JABATAN = "jabatan"
    const val LAMA_BEKERJA = "lamaBekerja"
    const val SUMBER_DANA = "sumberDana" // Gaji / Hasil Usaha / Hasil Investasi / Pendapatan Lainnya
    const val NAMA_REFERENSI = "namaReferensi"

    // 3. Pasangan & Ahli Waris / Kontak Darurat
    const val NAMA_PASANGAN = "namaPasangan"
    const val TTL_PASANGAN = "ttlPasangan"
    const val NIK_PASANGAN = "nikPasangan"
    const val ALAMAT_PASANGAN = "alamatPasangan"
    const val PENGHASILAN_PASANGAN = "penghasilanPasangan"

    const val NIK_AHLI_WARIS = "nikAhliWaris"
    const val NAMA_AHLI_WARIS = "namaAhliWaris"
    const val HUBUNGAN_AHLI_WARIS = "hubunganAhliWaris"
    const val ALAMAT_AHLI_WARIS = "alamatAhliWaris"
    const val RT_RW_AW = "rtRwAw"
    const val KEL_AW = "kelAw"
    const val KEC_AW = "kecAw"
    const val KOTA_AW = "kotaAw"
    const val KODE_POS_AW = "kodePosAw"
    const val TINGGAL_SEJAK_AW = "tinggalSejakAw"
    const val TELP_AW = "telpAw"
    const val HP_AW = "hpAw"

    // Kontak Darurat (tidak satu rumah — terpisah dari Ahli Waris)
    const val DARURAT_NAMA = "daruratNama"
    const val DARURAT_HUBUNGAN = "daruratHubungan"
    const val DARURAT_TELP = "daruratTelp"
    const val DARURAT_ALAMAT = "daruratAlamat"
    const val DARURAT_RT_RW = "daruratRtRw"
    const val DARURAT_KEL = "daruratKel"
    const val DARURAT_KEC = "daruratKec"
    const val DARURAT_KOTA = "daruratKota"
    const val DARURAT_KODE_POS = "daruratKodePos"

    // 4. Data Permohonan Pinjaman & Rekening
    const val JENIS_LAYANAN = "jenisLayanan" // Pinjaman Pensiun / Pinjaman Mikro Karyawan Aktif / Lainnya
    const val JENIS_PINJAMAN = "jenisPinjaman" // NEW / TAKE_OVER / TOP_UP / MIKRO
    const val TUJUAN_PINJAMAN = "tujuanPinjaman" // Konsumsi / Modal Kerja / Investasi / Lainnya
    const val TUJUAN_LAINNYA = "tujuanLainnya"
    const val NO_PK = "noPk"
    const val NO_REK_OREN = "noRekOren"
    const val NO_REK_KREDIT = "noRekKredit"
    const val NO_ANGGOTA = "noAnggota"
    const val TGL_PEMBUKAAN = "tglPembukaan"
    const val PLAFON = "plafon"
    const val JANGKA_WAKTU = "jangkaWaktu" // bulan
    const val ANGSURAN = "angsuran"
    const val TGL_MULAI = "tglMulai"
    const val TGL_JATUH_TEMPO = "tglJatuhTempo"
    const val CARA_PENCAIRAN = "caraPencairan" // Tunai / Rekening Milik Sendiri / Rekening Pihak Lain
    const val REK_PENCAIRAN_BANK = "rekPencairanBank"
    const val REK_PENCAIRAN_NO = "rekPencairanNo"
    const val REK_PENCAIRAN_NAMA = "rekPencairanNama"

    // 5. Rincian TTU (Potongan)
    const val TTU_ASURANSI = "ttuAsuransi"
    const val TTU_PROVISI = "ttuProvisi"
    const val TTU_ANGSURAN_DIMUKA = "ttuAngsuranDimuka"
    const val TTU_SETORAN_POKOK = "ttuSetoranPokok"
    const val TTU_SMK = "ttuSmk"
    const val TTU_MATERAI = "ttuMaterai"
    const val TTU_PELUNASAN_BANK = "ttuPelunasanBank"
    const val TTU_TOPUP_KOPNUS = "ttuTopUpKopnus"
    const val TTU_BLOKIR_ANGSURAN = "ttuBlokirAngsuran"

    // 6. Take Over / Dana Talangan
    const val KREDITUR_ASAL = "krediturAsal"
    const val NO_REK_KREDITUR_ASAL = "noRekKrediturAsal"
    const val SISA_ANGSURAN_ASAL = "sisaAngsuranAsal"
    const val SISA_TENOR_ASAL = "sisaTenorAsal"
    const val DANTAL_CABANG = "dantalCabang"
    const val DANTAL_NOMINAL = "dantalNominal"
    const val DANTAL_TGL_PELUNASAN = "dantalTglPelunasan"
    const val DANTAL_BATAS_HARI_SK = "dantalBatasHariSk"
    const val DANTAL_TRANSFER_NAMA = "dantalTransferNama"
    const val DANTAL_TRANSFER_JABATAN = "dantalTransferJabatan"
    const val DANTAL_TRANSFER_NOREK = "dantalTransferNoRek"

    // 7. Blokir / TBO (Kekurangan Dokumen)
    const val ADA_TBO = "adaTbo" // "true"/"false"
    const val TBO_SK_DESC = "tboSkDesc"
    const val TBO_SK_NOMINAL = "tboSkNominal"
    const val TBO_NONSK_DESC = "tboNonSkDesc"
    const val TBO_NONSK_NOMINAL = "tboNonSkNominal"
    const val TBO_BATAS_TGL = "tboBatasTgl" // dd-MM-yyyy

    // 8. Mutasi Taspen / ASABRI
    const val MUTASI_TASPEN_JENIS = "mutasiTaspenJenis" // comma-separated: TUNJ_KEL,LAINNYA,KELUAR_CAB,KANTOR_BAYAR,ALAMAT,GANTI_REK
    const val MUTASI_CABANG_LAMA = "mutasiCabangLama"
    const val MUTASI_BAYAR_LAMA = "mutasiBayarLama"
    const val MUTASI_ALAMAT_LAMA = "mutasiAlamatLama"
    const val MUTASI_NOREK_LAMA = "mutasiNoRekLama"
    const val MUTASI_CABANG_BARU = "mutasiCabangBaru"
    const val MUTASI_BAYAR_BARU = "mutasiBayarBaru"
    const val MUTASI_ALAMAT_BARU = "mutasiAlamatBaru"
    const val MUTASI_NOREK_BARU = "mutasiNoRekBaru"
    const val MUTASI_ANAK_NAMA = "mutasiAnakNama"
    const val MUTASI_ANAK_TTL = "mutasiAnakTtl"
    const val MUTASI_ANAK_AJARAN = "mutasiAnakAjaran"
    const val MUTASI_LAINNYA_NOTE = "mutasiLainnyaNote"
    const val ASABRI_JENIS_KLAIM = "asabriJenisKlaim" // PENSIUN / THT / JKK / JKM
    const val ASABRI_JENIS_PENGAJUAN = "asabriJenisPengajuan" // e.g., Mutasi Kantor Bayar

    // 8b. TTPJ — Tanda Terima Penyerahan Jaminan (jika blanko 3-ply habis)
    const val TTPJ_ENABLED = "ttpjEnabled" // "true"/"false"
    const val TTPJ_NOMOR = "ttpjNomor"
    const val TTPJ_ITEM_1_JENIS = "ttpjItem1Jenis"
    const val TTPJ_ITEM_1_NOMOR = "ttpjItem1Nomor"
    const val TTPJ_ITEM_1_KET = "ttpjItem1Ket"
    const val TTPJ_ITEM_2_JENIS = "ttpjItem2Jenis"
    const val TTPJ_ITEM_2_NOMOR = "ttpjItem2Nomor"
    const val TTPJ_ITEM_2_KET = "ttpjItem2Ket"
    const val TTPJ_ITEM_3_JENIS = "ttpjItem3Jenis"
    const val TTPJ_ITEM_3_NOMOR = "ttpjItem3Nomor"
    const val TTPJ_ITEM_3_KET = "ttpjItem3Ket"

    // 9. Petugas, Tanggal Surat, & Tanda Tangan Digital
    const val KOTA_SURAT = "kotaSurat"
    const val TGL_SURAT = "tglSurat"
    const val PETUGAS_NAMA = "petugasNama"
    const val PETUGAS_NIK = "petugasNik"
    const val DIPERIKSA_OLEH = "diperiksaOleh"
    const val ADMIN_NIK = "adminNik"
    const val CCO_NAMA = "ccoNama"
    const val CCO_NIK = "ccoNik"
    const val MENGETAHUI_NAMA = "mengetahuiNama"
    const val MENGETAHUI_NIK = "mengetahuiNik"
    const val MENGETAHUI_JABATAN = "mengetahuiJabatan"
    const val SIG_NASABAH = "sigNasabah"
    const val SIG_PASANGAN = "sigPasangan"
    const val SIG_AO = "sigAo"
    const val SIG_ADMIN = "sigAdmin"
    const val SIG_KACAB = "sigKacab"
    const val SIG_PETUGAS = "sigPetugas" // Legacy fallback for older saved drafts
    const val SIG_NASABAH_SIZE = "sigNasabahSize"
    const val SIG_PASANGAN_SIZE = "sigPasanganSize"
    const val SIG_AO_SIZE = "sigAoSize"
    const val SIG_ADMIN_SIZE = "sigAdminSize"
    const val SIG_KACAB_SIZE = "sigKacabSize"

    fun computeTotalBersihTtu(payload: Map<String, String>): Long {
        val plafon = IndoFormat.parseLongSafe(payload[PLAFON].orEmpty())
        val potongan = listOf(
            TTU_ASURANSI, TTU_PROVISI, TTU_ANGSURAN_DIMUKA,
            TTU_SMK, TTU_MATERAI, TTU_PELUNASAN_BANK, TTU_TOPUP_KOPNUS, TTU_BLOKIR_ANGSURAN
        ).sumOf { IndoFormat.parseLongSafe(payload[it].orEmpty()) }
        return (plafon - potongan).coerceAtLeast(0L)
    }

    fun computeTotalBlokir(payload: Map<String, String>): Long {
        return IndoFormat.parseLongSafe(payload[TBO_SK_NOMINAL].orEmpty()) +
            IndoFormat.parseLongSafe(payload[TBO_NONSK_NOMINAL].orEmpty())
    }

    const val KATEGORI_PNS_TASPEN = "PNS_TASPEN"
    const val KATEGORI_ASABRI = "ASABRI_TNI_POLRI"

    fun isAsabriPensiunan(payload: Map<String, String>): Boolean {
        val kat = payload[KATEGORI_PENSIUNAN].orEmpty().uppercase()
        if (kat == KATEGORI_ASABRI || kat == "ASABRI" || kat == "TNI" || kat == "POLRI") return true
        if (kat == KATEGORI_PNS_TASPEN || kat == "PNS" || kat == "TASPEN") return false
        return payload[MITRA_BAYAR].orEmpty().uppercase().contains("ASABRI")
    }

    fun isGajiDiKantorPos(payload: Map<String, String>): Boolean {
        val explicit = payload[GAJI_DI_KANTOR_POS]
        if (explicit == "true") return true
        if (explicit == "false") return false
        // Backward compatibility for older saved drafts
        val kb = payload[KANTOR_BAYAR_MANFAAT].orEmpty().uppercase()
        return kb.isBlank() || kb.contains("POS")
    }

    fun needsMutasiGaji(payload: Map<String, String>): Boolean = !isGajiDiKantorPos(payload)

    fun isTakeOver(payload: Map<String, String>): Boolean =
        JenisPinjaman.safeParse(payload[JENIS_PINJAMAN]) == JenisPinjaman.TAKE_OVER

    fun isJenisPensiunJandaDuda(payload: Map<String, String>): Boolean {
        val jp = payload[JENIS_PENSIUN].orEmpty().trim()
        return jp.equals("Janda", true) || jp.equals("Duda", true)
    }

    fun isSpouseDisabled(payload: Map<String, String>): Boolean {
        if (isJenisPensiunJandaDuda(payload)) return true
        val sk = payload[STATUS_KAWIN].orEmpty().trim()
        return sk.equals("Belum Kawin", true) ||
            sk.equals("Cerai Hidup", true) ||
            sk.equals("Cerai Mati", true) ||
            sk.equals("Janda", true) ||
            sk.equals("Duda", true)
    }

    fun isSpouseHubungan(hubungan: String): Boolean {
        val h = hubungan.trim().uppercase()
        return h == "ISTRI" || h == "SUAMI" || h == "SUAMI/ISTRI" || h == "PASANGAN"
    }

    fun spouseLabel(payload: Map<String, String>): String =
        if (payload[JENIS_KELAMIN].orEmpty().equals("P", true)) "SUAMI" else "ISTRI"

    fun defaultAhliWarisHubungan(payload: Map<String, String>): String =
        if (isSpouseDisabled(payload)) "ANAK KANDUNG" else spouseLabel(payload)

    /**
     * Single source of truth for bidirectional / cascading links between form fields.
     * Mirrors values when the target field is blank or still matched the previous source value,
     * so manual overrides are never overwritten unexpectedly.
     */
    fun applyRelationalSync(
        previous: Map<String, String>,
        key: String,
        value: String
    ): MutableMap<String, String> {
        val next = previous.toMutableMap().apply { put(key, value) }

        fun mirror(targetKey: String, oldSource: String, newSource: String) {
            val curr = next[targetKey].orEmpty()
            val shouldSync = curr.isBlank() || (oldSource.isNotBlank() && curr.equals(oldSource, ignoreCase = true))
            if (shouldSync) {
                next[targetKey] = newSource
            }
        }

        fun mirrorMoney(targetKey: String, oldSource: String, newSource: String) {
            val curr = next[targetKey].orEmpty().filter { it.isDigit() }
            val oldDigits = oldSource.filter { it.isDigit() }
            val shouldSync = curr.isBlank() || curr == "0" || (oldDigits.isNotBlank() && curr == oldDigits)
            if (shouldSync) {
                next[targetKey] = newSource
            }
        }

        val wasSpouseDisabled = isSpouseDisabled(previous)
        val oldNamaPasangan = previous[NAMA_PASANGAN].orEmpty()
        val oldNikPasangan = previous[NIK_PASANGAN].orEmpty()
        val oldAlamatPasangan = previous[ALAMAT_PASANGAN].orEmpty()
        val oldHubAw = previous[HUBUNGAN_AHLI_WARIS].orEmpty()

        when (key) {
            KATEGORI_PENSIUNAN -> {
                next[MITRA_BAYAR] = if (value == KATEGORI_ASABRI) "ASABRI" else "TASPEN"
                if (next[PEKERJAAN].isNullOrBlank()) next[PEKERJAAN] = "Pensiunan"
            }

            MITRA_BAYAR -> {
                if (value.uppercase().contains("ASABRI")) {
                    next[KATEGORI_PENSIUNAN] = KATEGORI_ASABRI
                } else if (value.uppercase().contains("TASPEN")) {
                    next[KATEGORI_PENSIUNAN] = KATEGORI_PNS_TASPEN
                }
            }

            GAJI_DI_KANTOR_POS -> {
                if (value == "true") {
                    next[KANTOR_BAYAR_MANFAAT] = "PT POS INDONESIA"
                } else {
                    if (next[KANTOR_BAYAR_MANFAAT].orEmpty().equals("PT POS INDONESIA", true)) {
                        next[KANTOR_BAYAR_MANFAAT] = ""
                    }
                    val kb = next[KANTOR_BAYAR_MANFAAT].orEmpty()
                    if (kb.isNotBlank() && !kb.equals("PT POS INDONESIA", true) && next[MUTASI_BAYAR_LAMA].isNullOrBlank()) {
                        next[MUTASI_BAYAR_LAMA] = kb
                    }
                }
            }

            JENIS_PENSIUN -> {
                if (value.equals("Janda", true) || value.equals("Duda", true)) {
                    if (next[STATUS_KAWIN].isNullOrBlank() || next[STATUS_KAWIN].equals("Kawin", true)) {
                        next[STATUS_KAWIN] = "Cerai Mati"
                    }
                    if (oldHubAw.isBlank() || isSpouseHubungan(oldHubAw)) {
                        next[HUBUNGAN_AHLI_WARIS] = "ANAK KANDUNG"
                        if (oldNamaPasangan.isNotBlank() && next[NAMA_AHLI_WARIS].orEmpty().equals(oldNamaPasangan, true)) {
                            next[NAMA_AHLI_WARIS] = ""
                        }
                        if (oldNikPasangan.isNotBlank() && next[NIK_AHLI_WARIS].orEmpty() == oldNikPasangan) {
                            next[NIK_AHLI_WARIS] = ""
                        }
                        if (oldAlamatPasangan.isNotBlank() && next[ALAMAT_AHLI_WARIS].orEmpty().equals(oldAlamatPasangan, true)) {
                            next[ALAMAT_AHLI_WARIS] = ""
                        }
                    }
                } else if (value.equals("Sendiri", true) && !isSpouseDisabled(next)) {
                    if (oldHubAw.isBlank() || oldHubAw.equals("ANAK KANDUNG", true)) {
                        next[HUBUNGAN_AHLI_WARIS] = spouseLabel(next)
                    }
                }
            }

            STATUS_KAWIN -> {
                val nowDisabled = isSpouseDisabled(next)
                if (nowDisabled) {
                    if (oldHubAw.isBlank() || isSpouseHubungan(oldHubAw)) {
                        next[HUBUNGAN_AHLI_WARIS] = "ANAK KANDUNG"
                        if (!wasSpouseDisabled) {
                            if (oldNamaPasangan.isNotBlank() && next[NAMA_AHLI_WARIS].orEmpty().equals(oldNamaPasangan, true)) {
                                next[NAMA_AHLI_WARIS] = ""
                            }
                            if (oldNikPasangan.isNotBlank() && next[NIK_AHLI_WARIS].orEmpty() == oldNikPasangan) {
                                next[NIK_AHLI_WARIS] = ""
                            }
                            if (oldAlamatPasangan.isNotBlank() && next[ALAMAT_AHLI_WARIS].orEmpty().equals(oldAlamatPasangan, true)) {
                                next[ALAMAT_AHLI_WARIS] = ""
                            }
                        }
                    }
                } else {
                    if (oldHubAw.isBlank() || oldHubAw.equals("ANAK KANDUNG", true)) {
                        next[HUBUNGAN_AHLI_WARIS] = spouseLabel(next)
                    }
                }
            }

            JENIS_KELAMIN -> {
                if (!isSpouseDisabled(next) && (oldHubAw.isBlank() || isSpouseHubungan(oldHubAw))) {
                    next[HUBUNGAN_AHLI_WARIS] = spouseLabel(next)
                }
            }

            NAMA_PASANGAN -> {
                if (!isSpouseDisabled(next)) {
                    val hub = next[HUBUNGAN_AHLI_WARIS].orEmpty()
                    if (hub.isBlank() || isSpouseHubungan(hub)) {
                        if (hub.isBlank()) next[HUBUNGAN_AHLI_WARIS] = spouseLabel(next)
                        mirror(NAMA_AHLI_WARIS, oldNamaPasangan, value)
                    }
                }
            }

            NIK_PASANGAN -> {
                if (!isSpouseDisabled(next)) {
                    val hub = next[HUBUNGAN_AHLI_WARIS].orEmpty()
                    if (hub.isBlank() || isSpouseHubungan(hub)) {
                        mirror(NIK_AHLI_WARIS, oldNikPasangan, value)
                    }
                }
            }

            ALAMAT_PASANGAN -> {
                if (!isSpouseDisabled(next)) {
                    val hub = next[HUBUNGAN_AHLI_WARIS].orEmpty()
                    if (hub.isBlank() || isSpouseHubungan(hub)) {
                        mirror(ALAMAT_AHLI_WARIS, oldAlamatPasangan, value)
                    }
                }
            }

            NO_SK_PENSIUN -> {
                mirror(TTPJ_ITEM_1_NOMOR, previous[NO_SK_PENSIUN].orEmpty(), value)
            }

            TTPJ_ITEM_1_NOMOR -> {
                mirror(NO_SK_PENSIUN, previous[TTPJ_ITEM_1_NOMOR].orEmpty(), value)
            }

            TTPJ_ENABLED -> {
                if (value == "true") {
                    if (next[TTPJ_ITEM_1_JENIS].isNullOrBlank()) next[TTPJ_ITEM_1_JENIS] = "SK Pensiun"
                    if (next[TTPJ_ITEM_1_NOMOR].isNullOrBlank() && !next[NO_SK_PENSIUN].isNullOrBlank()) {
                        next[TTPJ_ITEM_1_NOMOR] = next[NO_SK_PENSIUN].orEmpty()
                    }
                }
            }

            NO_REK_OREN -> {
                mirror(MUTASI_NOREK_BARU, previous[NO_REK_OREN].orEmpty(), value)
            }

            MUTASI_NOREK_BARU -> {
                mirror(NO_REK_OREN, previous[MUTASI_NOREK_BARU].orEmpty(), value)
            }

            KANTOR_BAYAR_MANFAAT -> {
                if (!isGajiDiKantorPos(next) && !value.equals("PT POS INDONESIA", true)) {
                    mirror(MUTASI_BAYAR_LAMA, previous[KANTOR_BAYAR_MANFAAT].orEmpty(), value)
                }
            }

            MUTASI_BAYAR_LAMA -> {
                if (!isGajiDiKantorPos(next)) {
                    mirror(KANTOR_BAYAR_MANFAAT, previous[MUTASI_BAYAR_LAMA].orEmpty(), value)
                }
            }

            TTU_PELUNASAN_BANK -> {
                mirrorMoney(DANTAL_NOMINAL, previous[TTU_PELUNASAN_BANK].orEmpty(), value)
            }

            DANTAL_NOMINAL -> {
                mirrorMoney(TTU_PELUNASAN_BANK, previous[DANTAL_NOMINAL].orEmpty(), value)
            }

            KOTA_SURAT -> {
                val oldKota = previous[KOTA_SURAT].orEmpty()
                mirror(ExtraFormKeys.SKG_KANTOR_POS, oldKota, value)
                mirror(ExtraFormKeys.SKG_JURU_BAYAR, oldKota, value)
                mirror(DANTAL_CABANG, oldKota, value)
            }

            ExtraFormKeys.SKG_ENABLED -> {
                if (value == "true") {
                    val kota = next[KOTA_SURAT].orEmpty()
                    if (kota.isNotBlank()) {
                        if (next[ExtraFormKeys.SKG_KANTOR_POS].isNullOrBlank()) {
                            next[ExtraFormKeys.SKG_KANTOR_POS] = kota
                        }
                        if (next[ExtraFormKeys.SKG_JURU_BAYAR].isNullOrBlank()) {
                            next[ExtraFormKeys.SKG_JURU_BAYAR] = kota
                        }
                    }
                }
            }

            MENGETAHUI_NAMA -> {
                mirror(DANTAL_TRANSFER_NAMA, previous[MENGETAHUI_NAMA].orEmpty(), value)
            }

            MENGETAHUI_JABATAN -> {
                mirror(DANTAL_TRANSFER_JABATAN, previous[MENGETAHUI_JABATAN].orEmpty(), value)
            }

            GAJI_PENSIUN -> {
                mirrorMoney(GAJI_BERSIH, previous[GAJI_PENSIUN].orEmpty(), value)
            }

            TGL_MULAI -> {
                val tenor = previous[JANGKA_WAKTU].orEmpty().filter { it.isDigit() }.toIntOrNull() ?: 0
                if (tenor > 0) {
                    val oldAuto = IndoFormat.addMonthsDdMmYyyy(previous[TGL_MULAI].orEmpty(), tenor)
                    val newAuto = IndoFormat.addMonthsDdMmYyyy(value, tenor)
                    val currEnd = next[TGL_JATUH_TEMPO].orEmpty()
                    if (newAuto.isNotBlank() && (currEnd.isBlank() || currEnd == oldAuto)) {
                        next[TGL_JATUH_TEMPO] = newAuto
                    }
                }
            }

            JANGKA_WAKTU -> {
                val startDate = next[TGL_MULAI].orEmpty()
                val oldTenor = previous[JANGKA_WAKTU].orEmpty().filter { it.isDigit() }.toIntOrNull() ?: 0
                val newTenor = value.filter { it.isDigit() }.toIntOrNull() ?: 0
                if (startDate.isNotBlank() && newTenor > 0) {
                    val oldAuto = IndoFormat.addMonthsDdMmYyyy(startDate, oldTenor)
                    val newAuto = IndoFormat.addMonthsDdMmYyyy(startDate, newTenor)
                    val currEnd = next[TGL_JATUH_TEMPO].orEmpty()
                    if (newAuto.isNotBlank() && (currEnd.isBlank() || currEnd == oldAuto)) {
                        next[TGL_JATUH_TEMPO] = newAuto
                    }
                }
            }
        }
        return next
    }

    /**
     * Populates blank linked fields when opening an existing draft or starting from simulation prefill.
     */
    fun applyInitialLinks(payload: Map<String, String>): Map<String, String> {
        val next = payload.toMutableMap()
        if (next[HUBUNGAN_AHLI_WARIS].isNullOrBlank()) {
            next[HUBUNGAN_AHLI_WARIS] = defaultAhliWarisHubungan(next)
        }
        if (next[TTPJ_ITEM_1_NOMOR].isNullOrBlank() && !next[NO_SK_PENSIUN].isNullOrBlank()) {
            next[TTPJ_ITEM_1_NOMOR] = next[NO_SK_PENSIUN].orEmpty()
        }
        if (next[TTPJ_ENABLED] == "true" && next[TTPJ_ITEM_1_JENIS].isNullOrBlank()) {
            next[TTPJ_ITEM_1_JENIS] = "SK Pensiun"
        }
        if (next[MUTASI_NOREK_BARU].isNullOrBlank() && !next[NO_REK_OREN].isNullOrBlank()) {
            next[MUTASI_NOREK_BARU] = next[NO_REK_OREN].orEmpty()
        }
        if (!isGajiDiKantorPos(next)) {
            val kb = next[KANTOR_BAYAR_MANFAAT].orEmpty()
            if (next[MUTASI_BAYAR_LAMA].isNullOrBlank() && kb.isNotBlank() && !kb.equals("PT POS INDONESIA", true)) {
                next[MUTASI_BAYAR_LAMA] = kb
            }
        }
        val ttuPel = IndoFormat.parseLongSafe(next[TTU_PELUNASAN_BANK].orEmpty())
        val dantal = IndoFormat.parseLongSafe(next[DANTAL_NOMINAL].orEmpty())
        if (dantal == 0L && ttuPel > 0L) {
            next[DANTAL_NOMINAL] = ttuPel.toString()
        } else if (ttuPel == 0L && dantal > 0L) {
            next[TTU_PELUNASAN_BANK] = dantal.toString()
        }
        val kota = next[KOTA_SURAT].orEmpty()
        if (kota.isNotBlank()) {
            if (next[ExtraFormKeys.SKG_KANTOR_POS].isNullOrBlank()) next[ExtraFormKeys.SKG_KANTOR_POS] = kota
            if (next[ExtraFormKeys.SKG_JURU_BAYAR].isNullOrBlank()) next[ExtraFormKeys.SKG_JURU_BAYAR] = kota
        }
        if (next[GAJI_BERSIH].isNullOrBlank() && IndoFormat.parseLongSafe(next[GAJI_PENSIUN].orEmpty()) > 0L) {
            next[GAJI_BERSIH] = next[GAJI_PENSIUN].orEmpty()
        }
        if (next[DANTAL_TRANSFER_NAMA].isNullOrBlank() && !next[MENGETAHUI_NAMA].isNullOrBlank()) {
            next[DANTAL_TRANSFER_NAMA] = next[MENGETAHUI_NAMA].orEmpty()
        }
        if (next[DANTAL_TRANSFER_JABATAN].isNullOrBlank() && !next[MENGETAHUI_JABATAN].isNullOrBlank()) {
            next[DANTAL_TRANSFER_JABATAN] = next[MENGETAHUI_JABATAN].orEmpty()
        }
        if (next[TGL_MULAI].isNullOrBlank() && !next[TGL_SURAT].isNullOrBlank()) {
            next[TGL_MULAI] = next[TGL_SURAT].orEmpty()
        }
        val tenorMonths = next[JANGKA_WAKTU].orEmpty().filter { it.isDigit() }.toIntOrNull() ?: 0
        if (next[TGL_JATUH_TEMPO].isNullOrBlank() && !next[TGL_MULAI].isNullOrBlank() && tenorMonths > 0) {
            val computedEnd = IndoFormat.addMonthsDdMmYyyy(next[TGL_MULAI].orEmpty(), tenorMonths)
            if (computedEnd.isNotBlank()) next[TGL_JATUH_TEMPO] = computedEnd
        }
        return next
    }

    fun missingTakeOverFields(payload: Map<String, String>): List<String> {
        if (!isTakeOver(payload)) return emptyList()
        val missing = mutableListOf<String>()
        if (payload[KREDITUR_ASAL].isNullOrBlank()) missing.add("Bank Kreditur Asal")
        val nom = IndoFormat.parseLongSafe(payload[DANTAL_NOMINAL].orEmpty())
            .takeIf { it > 0L } ?: IndoFormat.parseLongSafe(payload[TTU_PELUNASAN_BANK].orEmpty())
        if (nom <= 0L) missing.add("Nominal Dana Talangan")
        if (payload[DANTAL_TGL_PELUNASAN].isNullOrBlank()) missing.add("Tgl Rencana Pelunasan")
        if (payload[DANTAL_TRANSFER_NAMA].isNullOrBlank()) missing.add("Nama Tujuan Transfer Dantal")
        if (payload[DANTAL_TRANSFER_NOREK].isNullOrBlank()) missing.add("No. Rek Tujuan Transfer")
        return missing
    }

    fun defaultSelectedForms(payload: Map<String, String>): List<String> {
        val list = mutableListOf(
            KopnusFormType.APLIKASI.code,
            KopnusFormType.PEMBUKAAN_REK.code,
            KopnusFormType.TTU.code,
            KopnusFormType.SPK.code
        )
        if (payload[ADA_TBO] == "true" || computeTotalBlokir(payload) > 0L) {
            list.add(KopnusFormType.BLOKIR_INPUTAN.code)
            list.add(KopnusFormType.BLOKIR_PENCAIRAN.code)
        }
        if (isTakeOver(payload)) {
            list.add(KopnusFormType.DANTAL_ANGGOTA.code)
            list.add(KopnusFormType.SPM_DANTAL.code)
        }
        if (needsMutasiGaji(payload)) {
            if (isAsabriPensiunan(payload)) {
                list.add(KopnusFormType.MUTASI_ASABRI.code)
            } else {
                list.add(KopnusFormType.MUTASI_TASPEN.code)
            }
        }
        if (payload[TTPJ_ENABLED] == "true") {
            list.add(KopnusFormType.TTPJ.code)
        }
        if (payload[ExtraFormKeys.BEDA_ID_ENABLED] == "true") {
            list.add(KopnusFormType.BEDA_IDENTITAS.code)
        }
        if (payload[ExtraFormKeys.SKG_ENABLED] == "true") {
            list.add(KopnusFormType.SKG.code)
        }
        if (payload[ExtraFormKeys.PT_ENABLED] == "true") {
            list.add(KopnusFormType.PENGHASILAN_TAMBAHAN.code)
        }
        return list
    }

    fun defaultPayload(defaults: BranchDefaults): Map<String, String> {
        val today = IndoFormat.todayFormatted()
        return mapOf(
            KATEGORI_PENSIUNAN to KATEGORI_PNS_TASPEN,
            GAJI_DI_KANTOR_POS to "true",
            MITRA_BAYAR to "TASPEN",
            PEKERJAAN to "Pensiunan",
            KANTOR_BAYAR_MANFAAT to "PT POS INDONESIA",
            JENIS_KELAMIN to "L",
            STATUS_KAWIN to "Kawin",
            AGAMA to "Islam",
            JENIS_IDENTITAS to "KTP",
            MASA_BERLAKU_KTP to "SEUMUR HIDUP",
            KEWARGANEGARAAN to "WNI",
            STATUS_RUMAH to "Hak Milik Pribadi",
            DOMISILI_SAMA_KTP to "true",
            ALAMAT_SURAT to "Sesuai Kartu Identitas",
            JENIS_PENSIUN to "Sendiri",
            HUBUNGAN_PENERIMA to "Yang Bersangkutan",
            HUBUNGAN_AHLI_WARIS to "ISTRI",
            JENIS_LAYANAN to "Pinjaman Pensiun",
            JENIS_PINJAMAN to JenisPinjaman.NEW.name,
            TUJUAN_PINJAMAN to "Konsumsi",
            CARA_PENCAIRAN to "Rekening Milik Sendiri",
            TTU_MATERAI to "10000",
            ADA_TBO to "false",
            ASABRI_JENIS_KLAIM to "PENSIUN",
            ASABRI_JENIS_PENGAJUAN to "Mutasi Kantor Bayar",
            MUTASI_TASPEN_JENIS to "KANTOR_BAYAR,GANTI_REK",
            MUTASI_BAYAR_BARU to "KCP PT POS / KOPNUSPOS",
            KOTA_SURAT to defaults.kotaCabang.ifBlank { "Muara Bungo" },
            TGL_SURAT to today,
            TGL_PEMBUKAAN to today,
            DANTAL_CABANG to defaults.namaCabang.ifBlank { "Muara Bungo" },
            DANTAL_BATAS_HARI_SK to "30",
            PETUGAS_NAMA to defaults.petugasNama,
            PETUGAS_NIK to defaults.petugasNik,
            DIPERIKSA_OLEH to defaults.diperiksaOleh,
            ADMIN_NIK to defaults.adminNik,
            CCO_NAMA to defaults.ccoNama,
            CCO_NIK to defaults.ccoNik,
            MENGETAHUI_NAMA to defaults.mengetahuiNama.ifBlank { "JON EKA SAPUTRA" },
            MENGETAHUI_NIK to defaults.kacabNik,
            MENGETAHUI_JABATAN to defaults.mengetahuiJabatan.ifBlank { "Kepala Kantor Cabang" },
            DANTAL_TRANSFER_NAMA to defaults.kacabNama.ifBlank { defaults.mengetahuiNama },
            DANTAL_TRANSFER_JABATAN to defaults.mengetahuiJabatan.ifBlank { "Kepala Kantor Cabang" },
            DANTAL_TRANSFER_NOREK to defaults.kacabNoRek,
            SIG_AO to defaults.aoSignature,
            SIG_ADMIN to defaults.adminSignature,
            SIG_KACAB to defaults.kacabSignature,
            SIG_AO_SIZE to defaults.aoSigSize.toString(),
            SIG_ADMIN_SIZE to defaults.adminSigSize.toString(),
            SIG_KACAB_SIZE to defaults.kacabSigSize.toString()
        ).filterValues { it.isNotBlank() } + ExtraFormKeys.defaultExtraPayload()
    }
}
