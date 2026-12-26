package com.example.form.model

import com.example.form.util.IndoFormat
import java.util.Locale

/**
 * Strongly typed payload keys and live auto-calculation helpers for the 4 additional
 * Kopnuspos forms: SPK (Wajib), Beda Identitas, SKG, and Penghasilan Tambahan.
 */
object ExtraFormKeys {
    // ── SPK (FO-ASR-001 Rev. 02 — Wajib, 3 hal) ──
    const val SPK_TINGGI = "spkTinggi" // cm
    const val SPK_BERAT = "spkBerat" // kg
    const val SPK_SEHAT_1A = "spkSehat1a" // "SEHAT" / "TIDAK_SEHAT"
    const val SPK_SEHAT_1A_URAIAN = "spkSehat1aUraian"
    const val SPK_SEHAT_1B = "spkSehat1b" // "SEHAT" / "TIDAK_SEHAT"
    const val SPK_SEHAT_1B_URAIAN = "spkSehat1bUraian"
    const val SPK_KEGIATAN = "spkKegiatan"
    const val SPK_SOSIAL = "spkSosial"
    const val SPK_KOMUNIKASI = "spkKomunikasi"
    const val SPK_SETUJU = "spkSetuju" // "true" / "false"

    fun spkQ(n: Int): String = "spkQ$n" // "YA" / "TIDAK"
    fun spkQUraian(n: Int): String = "spkQ${n}Uraian"

    // ── SKG — Surat Keterangan Gaji (Opsional, jika tidak ada display gaji) ──
    const val SKG_ENABLED = "skgEnabled" // "true" / "false"
    const val SKG_KODE_JENIS = "skgKodeJenis"
    const val SKG_KODE_JIWA = "skgKodeJiwa"
    const val SKG_TMT = "skgTmt"
    const val SKG_PENSIUN_POKOK = "skgPensiunPokok"
    const val SKG_TUNJ_ISTRI = "skgTunjIstri"
    const val SKG_TUNJ_ANAK = "skgTunjAnak"
    const val SKG_TUNJ_BERAS = "skgTunjBeras"
    const val SKG_PEMBULATAN = "skgPembulatan"
    const val SKG_TUNJ_PAJAK = "skgTunjPajak"
    const val SKG_ASKES = "skgAskes"
    const val SKG_PPH21 = "skgPph21"
    const val SKG_RAPEL_BERAS = "skgRapelBeras"
    const val SKG_KANTOR_POS = "skgKantorPos"
    const val SKG_JURU_BAYAR = "skgJuruBayar"

    // ── Penghasilan Tambahan (FO-BIS-PDV-003 Rev. 00 — Opsional) ──
    const val PT_ENABLED = "ptEnabled" // "true" / "false"
    const val PT_SATUAN_TOTAL = "ptSatuanTotal" // "BULAN" / "TAHUN"
    fun ptSumber(i: Int): String = "ptSumber$i" // 1..4
    fun ptNominal(i: Int): String = "ptNominal$i" // 1..4
    fun ptSatuan(i: Int): String = "ptSatuan$i" // "BULAN" / "TAHUN"

    // ── Beda Identitas (FO-PDL-004 Rev. 01 — Opsional) ──
    const val BEDA_ID_ENABLED = "bedaIdEnabled" // "true" / "false"
    const val BEDA_ID_DOCS = "bedaIdDocs" // comma-separated codes: KTP,KK,SK,KARIP,SLIP,APLIKASI,IBU
    const val BEDA_ID_BENAR_STATUS = "bedaIdBenarStatus"
    const val BEDA_ID_BENAR_PEKERJAAN = "bedaIdBenarPekerjaan"
    const val BEDA_ID_TTD_NAMA = "bedaIdTtdNama"
    const val BEDA_ID_TTD_NOMOR = "bedaIdTtdNomor"
    const val BEDA_ID_TTD_TGL = "bedaIdTtdTgl"
    const val BEDA_ID_TTD_ATAS_NAMA = "bedaIdTtdAtasNama"

    fun bedaNama(doc: String): String = "bedaNama_$doc"
    fun bedaTtl(doc: String): String = "bedaTtl_$doc"
    fun bedaTtd(doc: String): String = "bedaTtd_$doc"
    fun bedaAlamat(doc: String): String = "bedaAlamat_$doc"
    fun bedaKet(doc: String): String = "bedaKet_$doc"

    val bedaDocOptions: List<Pair<String, String>> = listOf(
        "KTP" to "KTP",
        "KK" to "Kartu Keluarga",
        "SK" to "SK Pensiun",
        "KARIP" to "KARIP / Buku Asabri",
        "SLIP" to "Slip Gaji",
        "APLIKASI" to "Form Aplikasi",
        "IBU" to "Nama Ibu Kandung"
    )

    val spkHealthQuestions: List<Pair<Int, String>> = listOf(
        1 to "Merokok lebih dari 15 batang per hari?",
        2 to "Kebiasaan minum alkohol / minuman keras?",
        3 to "Berat badan berubah drastis (>5 kg) dalam 12 bulan terakhir?",
        4 to "Pengajuan asuransi pernah ditolak / ditangguhkan / ekstra premi?",
        5 to "Pernah menderita penyakit / operasi / pengobatan alternatif?",
        6 to "5 tahun terakhir dirawat/disarankan ke RS karena hipertensi, diabetes, jantung, stroke, kanker, ginjal, dll.?",
        7 to "Mengikuti olahraga berbahaya atau terbang non-reguler?",
        8 to "Sedang dalam keadaan hamil? (khusus calon peserta wanita)"
    )

    fun defaultExtraPayload(): Map<String, String> = buildMap {
        put(SPK_SEHAT_1A, "SEHAT")
        put(SPK_SEHAT_1B, "SEHAT")
        put(SPK_KOMUNIKASI, "Lancar, terbuka, mampu menyebutkan alamat lengkap")
        put(SPK_SETUJU, "true")
        for (i in 1..8) put(spkQ(i), "TIDAK")
        put(SKG_ENABLED, "false")
        put(PT_ENABLED, "false")
        put(PT_SATUAN_TOTAL, "BULAN")
        for (i in 1..4) put(ptSatuan(i), "BULAN")
        put(BEDA_ID_ENABLED, "false")
    }

    /** Returns formatted BMI (e.g. "24.2") or empty string if height/weight invalid. */
    fun computeBmi(payload: Map<String, String>): String {
        val hCm = payload[SPK_TINGGI].orEmpty().replace(',', '.').toDoubleOrNull() ?: return ""
        val wKg = payload[SPK_BERAT].orEmpty().replace(',', '.').toDoubleOrNull() ?: return ""
        if (hCm < 80.0 || hCm > 250.0 || wKg < 20.0 || wKg > 300.0) return ""
        val hM = hCm / 100.0
        val bmi = wKg / (hM * hM)
        return String.format(Locale.US, "%.1f", bmi)
    }

    fun bmiCategory(bmiText: String): String {
        val v = bmiText.toDoubleOrNull() ?: return ""
        return when {
            v < 18.5 -> "Kurus"
            v < 25.0 -> "Normal"
            v < 30.0 -> "Gemuk"
            else -> "Obesitas"
        }
    }

    fun computeSkgSubtotal(payload: Map<String, String>): Long = listOf(
        SKG_PENSIUN_POKOK, SKG_TUNJ_ISTRI, SKG_TUNJ_ANAK, SKG_TUNJ_BERAS, SKG_PEMBULATAN
    ).sumOf { IndoFormat.parseLongSafe(payload[it].orEmpty()) }

    fun computeSkgJumlahPlusPph(payload: Map<String, String>): Long =
        computeSkgSubtotal(payload) + IndoFormat.parseLongSafe(payload[SKG_TUNJ_PAJAK].orEmpty())

    fun computeSkgKotor(payload: Map<String, String>): Long = computeSkgJumlahPlusPph(payload)

    fun computeSkgPotongan(payload: Map<String, String>): Long = listOf(
        SKG_ASKES, SKG_PPH21, SKG_RAPEL_BERAS
    ).sumOf { IndoFormat.parseLongSafe(payload[it].orEmpty()) }

    fun computeSkgBersih(payload: Map<String, String>): Long =
        (computeSkgKotor(payload) - computeSkgPotongan(payload)).coerceAtLeast(0L)

    fun computePenghasilanTambahanTotal(payload: Map<String, String>): Long =
        (1..4).sumOf { IndoFormat.parseLongSafe(payload[ptNominal(it)].orEmpty()) }
}
