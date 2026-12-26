package com.example.form.pdf

import android.graphics.Paint
import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
import com.example.form.util.IndoFormat

/**
 * Drawers calibrated to exact normalized coordinates of the user's uploaded PDFs:
 * 1. FO-PDL-001 Rev. 01 — APLIKASI PERMOHONAN PINJAMAN PENSIUN (2 pages)
 * 2. FO-BIS-PDV-042 Rev. 00 — PEMBUKAAN REKENING KEANGGOTAAN SIMPANAN & PINJAMAN (1 page)
 * 3. TTU — TANDA TERIMA UANG (1 page, Landscape A4)
 */
object FormDrawersPrimary {

    fun drawAplikasiPage1(ctx: PdfDrawContext) {
        // IDENTITAS PRIBADI
        ctx.drawText(ctx.get(FormKeys.NIK), 0.252f, 0.072f, sizePt = 8.2f, maxWidthN = 0.34f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.252f, 0.091f, sizePt = 8.4f, maxWidthN = 0.65f, bold = true)
        ctx.drawText(ctx.ttlCombined(), 0.252f, 0.111f, sizePt = 8.0f, maxWidthN = 0.32f)

        // Jenis Kelamin: P / L (coret datar huruf yang tidak sesuai)
        val jk = ctx.upper(FormKeys.JENIS_KELAMIN)
        if (jk == "L") {
            ctx.drawStrikeThrough(0.720f, 0.736f, 0.110f, label = "Coret P", strokePt = 1.6f)
        } else if (jk == "P") {
            ctx.drawStrikeThrough(0.743f, 0.759f, 0.110f, label = "Coret L", strokePt = 1.6f)
        }

        // Status Kawin checkboxes
        val status = ctx.get(FormKeys.STATUS_KAWIN)
        ctx.drawCheck(0.258f, 0.130f, 8.0f, status.equals("Kawin", true))
        ctx.drawCheck(0.364f, 0.130f, 8.0f, status.equals("Belum Kawin", true))
        ctx.drawCheck(0.484f, 0.130f, 8.0f, status.equals("Cerai Hidup", true))
        ctx.drawCheck(0.604f, 0.130f, 8.0f, status.equals("Cerai Mati", true))

        // Agama checkboxes
        val agama = ctx.get(FormKeys.AGAMA)
        ctx.drawCheck(0.258f, 0.150f, 8.0f, agama.equals("Islam", true))
        ctx.drawCheck(0.364f, 0.150f, 8.0f, agama.equals("Kristen", true))
        ctx.drawCheck(0.484f, 0.150f, 8.0f, agama.equals("Katolik", true))
        ctx.drawCheck(0.604f, 0.150f, 8.0f, agama.equals("Hindu", true))
        ctx.drawCheck(0.729f, 0.150f, 8.0f, agama.equals("Buddha", true) || agama.equals("Budha", true))
        ctx.drawCheck(0.838f, 0.150f, 8.0f, agama.equals("Konghucu", true))

        // Telepon (Handphone sejajar tepat di dalam kotak abu-abu kanan bersama Kabupaten/Kota)
        ctx.drawText(ctx.get(FormKeys.TELP_RUMAH), 0.300f, 0.171f, sizePt = 7.8f, maxWidthN = 0.25f)
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.715f, 0.171f, sizePt = 8.0f, maxWidthN = 0.21f, bold = true)

        // Alamat sesuai KTP
        val addrKtp = listOf(
            ctx.get(FormKeys.ALAMAT_KTP),
            ctx.get(FormKeys.RT_RW_KTP).takeIf { it.isNotBlank() }?.let { "RT/RW $it" }.orEmpty(),
            ctx.get(FormKeys.KEL_KTP).takeIf { it.isNotBlank() }?.let { "Kel. $it" }.orEmpty()
        ).filter { it.isNotBlank() }.joinToString(", ")
        ctx.drawText(addrKtp, 0.252f, 0.191f, sizePt = 7.8f, maxWidthN = 0.66f)
        ctx.drawText(ctx.get(FormKeys.KEC_KTP), 0.360f, 0.210f, sizePt = 7.8f, maxWidthN = 0.21f)
        ctx.drawText(ctx.get(FormKeys.KOTA_KTP), 0.715f, 0.210f, sizePt = 7.8f, maxWidthN = 0.20f)
        ctx.drawText(ctx.get(FormKeys.KODE_POS_KTP), 0.360f, 0.228f, sizePt = 7.8f, maxWidthN = 0.21f)
        ctx.drawText(ctx.get(FormKeys.TINGGAL_SEJAK_KTP), 0.715f, 0.228f, sizePt = 7.8f, maxWidthN = 0.20f)

        // Status Tempat Tinggal
        val rumah = ctx.get(FormKeys.STATUS_RUMAH)
        ctx.drawCheck(0.258f, 0.256f, 8.0f, rumah.contains("Pribadi", true) || rumah.contains("Sendiri", true))
        ctx.drawCheck(0.440f, 0.256f, 8.0f, rumah.contains("Dinas", true))
        ctx.drawCheck(0.604f, 0.256f, 8.0f, rumah.contains("Kontrak", true) || rumah.contains("Sewa", true))

        // Alamat sesuai Domisili (dibiarkan kosong bila sama dengan KTP — sesuai verifikasi admin)
        if (ctx.get(FormKeys.DOMISILI_SAMA_KTP) == "false") {
            val addrDom = listOf(
                ctx.get(FormKeys.ALAMAT_DOMISILI),
                ctx.get(FormKeys.RT_RW_DOMISILI).takeIf { it.isNotBlank() }?.let { "RT/RW $it" }.orEmpty(),
                ctx.get(FormKeys.KEL_DOMISILI).takeIf { it.isNotBlank() }?.let { "Kel. $it" }.orEmpty()
            ).filter { it.isNotBlank() }.joinToString(", ")
            ctx.drawText(addrDom, 0.252f, 0.276f, sizePt = 7.8f, maxWidthN = 0.66f)
            ctx.drawText(ctx.get(FormKeys.KEC_DOMISILI), 0.360f, 0.295f, sizePt = 7.8f, maxWidthN = 0.21f)
            ctx.drawText(ctx.get(FormKeys.KOTA_DOMISILI), 0.715f, 0.295f, sizePt = 7.8f, maxWidthN = 0.20f)
            ctx.drawText(ctx.get(FormKeys.KODE_POS_DOMISILI), 0.360f, 0.314f, sizePt = 7.8f, maxWidthN = 0.21f)
            ctx.drawText(ctx.get(FormKeys.TINGGAL_SEJAK_DOMISILI), 0.715f, 0.314f, sizePt = 7.8f, maxWidthN = 0.20f)
        }

        // INFORMASI DATA PENSIUN
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.252f, 0.365f, sizePt = 8.0f, maxWidthN = 0.31f, bold = true)
        ctx.drawText(ctx.get(FormKeys.MITRA_BAYAR), 0.715f, 0.365f, sizePt = 8.0f, maxWidthN = 0.21f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NO_KTPA), 0.252f, 0.384f, sizePt = 7.8f, maxWidthN = 0.31f)
        val gaji = IndoFormat.parseLongSafe(ctx.get(FormKeys.GAJI_PENSIUN))
        if (gaji > 0L) ctx.drawText(IndoFormat.formatRupiah(gaji), 0.742f, 0.384f, sizePt = 7.9f, maxWidthN = 0.18f)
        ctx.drawText(ctx.get(FormKeys.NO_SK_PENSIUN), 0.252f, 0.402f, sizePt = 7.8f, maxWidthN = 0.31f)
        val penerima = ctx.get(FormKeys.NAMA_PENERIMA).ifBlank { ctx.get(FormKeys.NAMA_LENGKAP) }
        ctx.drawText(penerima.uppercase(), 0.715f, 0.402f, sizePt = 7.6f, maxWidthN = 0.21f)
        // Jenis Pensiun: Sendiri / Janda / Duda (coret datar pilihan yang tidak sesuai)
        val jPens = ctx.get(FormKeys.JENIS_PENSIUN)
        if (jPens.isNotBlank()) {
            val isSendiri = jPens.equals("Sendiri", true)
            val isJanda = jPens.equals("Janda", true)
            val isDuda = jPens.equals("Duda", true)
            if (isSendiri || isJanda || isDuda) {
                if (!isSendiri) ctx.drawStrikeThrough(0.244f, 0.289f, 0.418f, label = "Coret Sendiri", strokePt = 1.4f)
                if (!isJanda) ctx.drawStrikeThrough(0.300f, 0.336f, 0.418f, label = "Coret Janda", strokePt = 1.4f)
                if (!isDuda) ctx.drawStrikeThrough(0.347f, 0.378f, 0.418f, label = "Coret Duda", strokePt = 1.4f)
            }
        }

        // INFORMASI AHLI WARIS
        ctx.drawText(ctx.get(FormKeys.NIK_AHLI_WARIS), 0.252f, 0.456f, sizePt = 7.8f, maxWidthN = 0.65f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_AHLI_WARIS), 0.252f, 0.475f, sizePt = 8.0f, maxWidthN = 0.65f, bold = true)
        val addrAw = listOf(
            ctx.get(FormKeys.ALAMAT_AHLI_WARIS),
            ctx.get(FormKeys.RT_RW_AW).takeIf { it.isNotBlank() }?.let { "RT/RW $it" }.orEmpty(),
            ctx.get(FormKeys.KEL_AW).takeIf { it.isNotBlank() }?.let { "Kel. $it" }.orEmpty()
        ).filter { it.isNotBlank() }.joinToString(", ")
        ctx.drawText(addrAw, 0.252f, 0.494f, sizePt = 7.7f, maxWidthN = 0.66f)
        ctx.drawText(ctx.get(FormKeys.KEC_AW), 0.360f, 0.513f, sizePt = 7.7f, maxWidthN = 0.21f)
        ctx.drawText(ctx.get(FormKeys.KOTA_AW), 0.715f, 0.513f, sizePt = 7.7f, maxWidthN = 0.20f)
        ctx.drawText(ctx.get(FormKeys.KODE_POS_AW), 0.360f, 0.531f, sizePt = 7.7f, maxWidthN = 0.21f)
        ctx.drawText(ctx.get(FormKeys.TINGGAL_SEJAK_AW), 0.715f, 0.531f, sizePt = 7.7f, maxWidthN = 0.20f)
        // Domisili Ahli Waris dibiarkan kosong sesuai contoh terverifikasi admin
        ctx.drawText(ctx.get(FormKeys.TELP_AW), 0.300f, 0.606f, sizePt = 7.7f, maxWidthN = 0.25f)
        ctx.drawText(ctx.get(FormKeys.HP_AW), 0.715f, 0.606f, sizePt = 7.8f, maxWidthN = 0.21f)

        // DATA PERMOHONAN PINJAMAN
        val jenis = JenisPinjaman.safeParse(ctx.get(FormKeys.JENIS_PINJAMAN))
        ctx.drawCheck(0.258f, 0.644f, 8.0f, jenis == JenisPinjaman.NEW)
        ctx.drawCheck(0.364f, 0.644f, 8.0f, jenis == JenisPinjaman.TAKE_OVER)
        ctx.drawCheck(0.484f, 0.644f, 8.0f, jenis == JenisPinjaman.TOP_UP)
        ctx.drawCheck(0.604f, 0.644f, 8.0f, jenis == JenisPinjaman.MIKRO)

        val tujuan = ctx.get(FormKeys.TUJUAN_PINJAMAN)
        ctx.drawCheck(0.258f, 0.663f, 8.0f, tujuan.equals("Konsumsi", true))
        ctx.drawCheck(0.364f, 0.663f, 8.0f, tujuan.equals("Modal Kerja", true))
        val isOtherTujuan = tujuan.equals("Lainnya", true) || tujuan.equals("Investasi", true)
        ctx.drawCheck(0.484f, 0.663f, 8.0f, isOtherTujuan)
        if (isOtherTujuan) {
            ctx.drawText(ctx.get(FormKeys.TUJUAN_LAINNYA).ifBlank { tujuan }, 0.560f, 0.665f, sizePt = 7.5f, maxWidthN = 0.35f)
        }

        val plafon = IndoFormat.parseLongSafe(ctx.get(FormKeys.PLAFON))
        if (plafon > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(plafon), 0.275f, 0.684f, sizePt = 8.4f, maxWidthN = 0.45f, bold = true)
            ctx.drawText(IndoFormat.terbilangRupiah(plafon), 0.252f, 0.703f, sizePt = 7.8f, maxWidthN = 0.66f)
        }
        ctx.drawText(ctx.get(FormKeys.JANGKA_WAKTU), 0.285f, 0.722f, sizePt = 8.2f, maxWidthN = 0.08f, bold = true, align = Paint.Align.CENTER)
        val angs = IndoFormat.parseLongSafe(ctx.get(FormKeys.ANGSURAN))
        if (angs > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(angs), 0.275f, 0.740f, sizePt = 8.2f, maxWidthN = 0.30f, bold = true)
        }
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.252f, 0.759f, sizePt = 8.2f, maxWidthN = 0.45f, bold = true)
        if (jenis == JenisPinjaman.TAKE_OVER) {
            ctx.drawText(ctx.get(FormKeys.KREDITUR_ASAL), 0.370f, 0.778f, sizePt = 8.0f, maxWidthN = 0.52f, bold = true)
        }

        // Signature date & Anggota block
        val (d, m, y) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.335f, 0.840f, sizePt = 8.0f, maxWidthN = 0.16f)
        if (d.isNotBlank()) {
            ctx.drawText("$d/$m/$y", 0.506f, 0.840f, sizePt = 7.8f, maxWidthN = 0.10f)
        }
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.370f, 0.865f, 0.555f, 0.918f, strokePt = 1.3f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.382f, 0.924f, sizePt = 7.8f, maxWidthN = 0.22f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.382f, 0.938f, sizePt = 7.8f, maxWidthN = 0.22f)
    }

    fun drawAplikasiPage2(ctx: PdfDrawContext) {
        // PERNYATAAN DAN PEMBERIAN KUASA
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.175f, 0.128f, sizePt = 8.4f, maxWidthN = 0.60f, bold = true)
        ctx.drawText(ctx.ttlCombined(), 0.175f, 0.146f, sizePt = 8.2f, maxWidthN = 0.60f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.175f, 0.164f, sizePt = 8.0f, maxWidthN = 0.72f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.175f, 0.181f, sizePt = 8.2f, maxWidthN = 0.40f, bold = true)

        val (d, m, y) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.145f, 0.440f, sizePt = 8.0f, maxWidthN = 0.17f)
        if (d.isNotBlank()) ctx.drawText("$d/$m/$y", 0.312f, 0.440f, sizePt = 8.0f, maxWidthN = 0.10f)

        // Anggota
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.200f, 0.468f, 0.385f, 0.522f, strokePt = 1.3f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.185f, 0.533f, sizePt = 7.8f, maxWidthN = 0.26f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.185f, 0.548f, sizePt = 7.8f, maxWidthN = 0.26f)

        // KSP Nusantara — ditandatangani Kepala Cabang (sesuai verifikasi admin)
        val kacabNama = ctx.upper(FormKeys.MENGETAHUI_NAMA).ifBlank { ctx.upper(FormKeys.PETUGAS_NAMA) }
        val kacabNik = ctx.get(FormKeys.MENGETAHUI_NIK).ifBlank { ctx.get(FormKeys.PETUGAS_NIK) }
        ctx.drawRoleSignatureBox(FormKeys.SIG_KACAB, 0.595f, 0.468f, 0.775f, 0.522f, strokePt = 1.3f)
        ctx.drawText(kacabNama, 0.578f, 0.533f, sizePt = 7.8f, maxWidthN = 0.26f, bold = true)
        ctx.drawText(kacabNik, 0.578f, 0.548f, sizePt = 7.8f, maxWidthN = 0.26f)
    }

    fun drawPembukaanRekPage1(ctx: PdfDrawContext) {
        // Kotak kanan atas (Tgl Pembukaan / No Rek / No PK) dikosongkan sesuai verifikasi admin

        // 1. Jenis Layanan Jasa (checkbox vertikal diturunkan pas ke tengah kotak)
        val layanan = ctx.get(FormKeys.JENIS_LAYANAN)
        ctx.drawCheck(0.184f, 0.083f, 6.2f, layanan.contains("Pensiun", true))
        ctx.drawCheck(0.292f, 0.083f, 6.2f, layanan.contains("Mikro", true))

        // 2. Nama Lengkap & 3. Nama Suami/Istri (sejajar tepat pada garis)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.178f, 0.096f, 6.6f, 0.44f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.NAMA_PASANGAN), 0.752f, 0.096f, 6.5f, 0.20f)

        // 4. Nopen saja (tanpa NIK) & 5. Nama Ibu Kandung
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.178f, 0.109f, 6.5f, 0.40f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.NAMA_IBU_KANDUNG), 0.752f, 0.109f, 6.4f, 0.16f)

        // 6. Agama & 7. Jenis Kelamin
        val agama = ctx.get(FormKeys.AGAMA)
        ctx.drawCheck(0.186f, 0.122f, 6.0f, agama.equals("Islam", true))
        ctx.drawCheck(0.243f, 0.122f, 6.0f, agama.equals("Katolik", true))
        ctx.drawCheck(0.305f, 0.122f, 6.0f, agama.equals("Kristen", true))
        ctx.drawCheck(0.365f, 0.122f, 6.0f, agama.equals("Hindu", true))
        ctx.drawCheck(0.422f, 0.122f, 6.0f, agama.contains("Bud", true))
        val jk = ctx.upper(FormKeys.JENIS_KELAMIN)
        ctx.drawCheck(0.768f, 0.122f, 6.0f, jk == "L")
        ctx.drawCheck(0.824f, 0.122f, 6.0f, jk == "P")

        // 8. Tempat / Tgl. Lahir (1 kotak 1 angka: DD MM YYYY)
        ctx.drawText(ctx.get(FormKeys.TEMPAT_LAHIR), 0.178f, 0.136f, 6.4f, 0.18f)
        val (bd, bm, by) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_LAHIR))
        if (bd.isNotBlank()) ctx.drawSpacedChars(bd, 0.374f, 0.136f, 0.0134f, 6.2f, fieldLabel = "Tgl Lahir")
        if (bm.isNotBlank()) ctx.drawSpacedChars(bm, 0.409f, 0.136f, 0.0134f, 6.2f, fieldLabel = "Bln Lahir")
        if (by.isNotBlank()) ctx.drawSpacedChars(by, 0.444f, 0.136f, 0.0134f, 6.2f, fieldLabel = "Thn Lahir")
        // No. 9 Jumlah Tanggungan dikosongkan sesuai verifikasi admin

        // 10. Identitas yang dimiliki & 11. No. Kartu Identitas
        val jenisId = ctx.get(FormKeys.JENIS_IDENTITAS)
        ctx.drawCheck(0.184f, 0.150f, 6.0f, jenisId.equals("KTP", true))
        ctx.drawCheck(0.233f, 0.150f, 6.0f, jenisId.equals("SIM", true))
        ctx.drawCheck(0.281f, 0.150f, 6.0f, jenisId.equals("PASPOR", true))
        ctx.drawText(ctx.get(FormKeys.NIK), 0.752f, 0.149f, 6.4f, 0.21f, bold = true)

        // 12. Status Perkawinan & 13. Masa Berlaku Kartu Identitas (tanggal & bulan lahir + tahun 2999)
        val status = ctx.get(FormKeys.STATUS_KAWIN)
        ctx.drawCheck(0.184f, 0.161f, 6.0f, status.equals("Belum Kawin", true))
        ctx.drawCheck(0.281f, 0.161f, 6.0f, status.equals("Kawin", true))
        ctx.drawCheck(0.351f, 0.161f, 6.0f, status.contains("Cerai", true))
        if (bd.isNotBlank() && bm.isNotBlank()) {
            ctx.drawSpacedChars(bd, 0.784f, 0.161f, 0.0134f, 6.0f, fieldLabel = "Masa Berlaku Tgl")
            ctx.drawSpacedChars(bm, 0.815f, 0.161f, 0.0134f, 6.0f, fieldLabel = "Masa Berlaku Bln")
            ctx.drawSpacedChars("2999", 0.846f, 0.161f, 0.0134f, 6.0f, fieldLabel = "Masa Berlaku Thn")
        }

        // 14. Alamat Sesuai Kartu Identitas (sejajar setelah teks label, Kode Pos 1 kotak 1 angka)
        ctx.drawText(ctx.get(FormKeys.ALAMAT_KTP), 0.202f, 0.173f, 6.2f, 0.31f)
        ctx.drawText(ctx.get(FormKeys.RT_RW_KTP), 0.562f, 0.173f, 6.0f, 0.07f)
        ctx.drawText(ctx.get(FormKeys.KEL_KTP), 0.692f, 0.173f, 6.0f, 0.11f)
        ctx.drawText(ctx.get(FormKeys.KEC_KTP), 0.870f, 0.173f, 6.0f, 0.10f)
        ctx.drawText(ctx.get(FormKeys.KOTA_KTP), 0.692f, 0.185f, 6.0f, 0.12f)
        val kpKtp = ctx.get(FormKeys.KODE_POS_KTP).filter { it.isDigit() }.take(5)
        if (kpKtp.isNotEmpty()) {
            ctx.drawSpacedChars(kpKtp, 0.871f, 0.1895f, 0.0166f, 6.2f, fieldLabel = "Kode Pos KTP")
        }

        // 15. Pendidikan Terakhir, 16. Kewarganegaraan
        val pend = ctx.get(FormKeys.PENDIDIKAN)
        ctx.drawCheck(0.184f, 0.197f, 6.0f, pend.equals("SD", true))
        ctx.drawCheck(0.233f, 0.197f, 6.0f, pend.equals("SMP", true))
        ctx.drawCheck(0.281f, 0.197f, 6.0f, pend.equals("SMU", true) || pend.equals("SMA", true))
        ctx.drawCheck(0.335f, 0.197f, 6.0f, pend.contains("D3", true) || pend.contains("Diploma", true))
        ctx.drawCheck(0.405f, 0.197f, 6.0f, pend.contains("S1", true) || pend.contains("S-1", true))
        ctx.drawCheck(0.752f, 0.197f, 6.0f, ctx.get(FormKeys.KEWARGANEGARAAN).equals("WNI", true))

        // 17. NPWP: Lama (15 digit -> kotak XX-XXX-XXX-X-XXX-XXX) atau Baru (16 digit/NIK -> setelah kotak terakhir)
        val npwpDigits = ctx.get(FormKeys.NPWP).filter { it.isDigit() }
        val nikDigits = ctx.get(FormKeys.NIK).filter { it.isDigit() }
        if (npwpDigits.isNotEmpty()) {
            val isNewNpwpNik = npwpDigits.length >= 16 || (nikDigits.isNotEmpty() && npwpDigits == nikDigits)
            if (isNewNpwpNik) {
                ctx.drawText(npwpDigits, 0.472f, 0.212f, sizePt = 6.5f, maxWidthN = 0.44f, bold = true)
            } else {
                val pStep = 0.0152f
                ctx.drawSpacedChars(npwpDigits.take(2), 0.189f, 0.212f, pStep, 6.2f)
                if (npwpDigits.length > 2) ctx.drawSpacedChars(npwpDigits.substring(2, minOf(5, npwpDigits.length)), 0.229f, 0.212f, pStep, 6.2f)
                if (npwpDigits.length > 5) ctx.drawSpacedChars(npwpDigits.substring(5, minOf(8, npwpDigits.length)), 0.283f, 0.212f, pStep, 6.2f)
                if (npwpDigits.length > 8) ctx.drawSpacedChars(npwpDigits.substring(8, minOf(9, npwpDigits.length)), 0.338f, 0.212f, pStep, 6.2f)
                if (npwpDigits.length > 9) ctx.drawSpacedChars(npwpDigits.substring(9, minOf(12, npwpDigits.length)), 0.362f, 0.212f, pStep, 6.2f)
                if (npwpDigits.length > 12) ctx.drawSpacedChars(npwpDigits.substring(12, minOf(15, npwpDigits.length)), 0.417f, 0.212f, pStep, 6.2f)
            }
        }

        // 18. Alamat Domisili: hanya diisi jika berbeda dari KTP
        if (ctx.get(FormKeys.DOMISILI_SAMA_KTP) == "false") {
            ctx.drawText(ctx.get(FormKeys.ALAMAT_DOMISILI), 0.202f, 0.226f, 6.2f, 0.31f)
            ctx.drawText(ctx.get(FormKeys.RT_RW_DOMISILI), 0.562f, 0.226f, 6.0f, 0.07f)
            ctx.drawText(ctx.get(FormKeys.KEL_DOMISILI), 0.692f, 0.226f, 6.0f, 0.11f)
            ctx.drawText(ctx.get(FormKeys.KEC_DOMISILI), 0.870f, 0.226f, 6.0f, 0.10f)
            ctx.drawText(ctx.get(FormKeys.KOTA_DOMISILI), 0.692f, 0.238f, 6.0f, 0.12f)
            val kpDom = ctx.get(FormKeys.KODE_POS_DOMISILI).filter { it.isDigit() }.take(5)
            if (kpDom.isNotEmpty()) {
                ctx.drawSpacedChars(kpDom, 0.871f, 0.240f, 0.0166f, 6.2f, fieldLabel = "Kode Pos Domisili")
            }
        }

        // 19. Status Rumah, 21. HP, 22. Alamat Surat (No. 20 Telp & 23 Email dikosongkan)
        val rumah = ctx.get(FormKeys.STATUS_RUMAH)
        ctx.drawCheck(0.184f, 0.251f, 6.0f, rumah.contains("Sendiri", true) || rumah.contains("Pribadi", true))
        ctx.drawCheck(0.346f, 0.251f, 6.0f, rumah.contains("Sewa", true) || rumah.contains("Kontrak", true))
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.690f, 0.251f, 6.2f, 0.22f)
        ctx.drawCheck(0.246f, 0.264f, 6.0f, ctx.get(FormKeys.ALAMAT_SURAT).contains("Identitas", true))
        ctx.drawCheck(0.376f, 0.264f, 6.0f, ctx.get(FormKeys.ALAMAT_SURAT).contains("Domisili", true))

        // 24–27. Pihak yang dapat dihubungi dalam keadaan darurat (tidak satu rumah) — dari data Ahli Waris / Kontak Darurat
        ctx.drawText(ctx.upper(FormKeys.NAMA_AHLI_WARIS), 0.178f, 0.292f, 6.2f, 0.28f)
        ctx.drawText(ctx.get(FormKeys.HUBUNGAN_AHLI_WARIS), 0.515f, 0.292f, 6.0f, 0.13f)
        val telpDarurat = ctx.get(FormKeys.HP_AW).ifBlank { ctx.get(FormKeys.TELP_AW) }
        ctx.drawText(telpDarurat, 0.705f, 0.292f, 6.2f, 0.23f)
        ctx.drawText(ctx.get(FormKeys.ALAMAT_AHLI_WARIS), 0.178f, 0.305f, 6.1f, 0.34f)
        ctx.drawText(ctx.get(FormKeys.RT_RW_AW), 0.562f, 0.305f, 6.0f, 0.07f)
        ctx.drawText(ctx.get(FormKeys.KEL_AW), 0.692f, 0.305f, 6.0f, 0.11f)
        ctx.drawText(ctx.get(FormKeys.KEC_AW), 0.870f, 0.305f, 6.0f, 0.10f)
        ctx.drawText(ctx.get(FormKeys.KOTA_AW), 0.692f, 0.318f, 6.0f, 0.12f)
        val kpAw = ctx.get(FormKeys.KODE_POS_AW).filter { it.isDigit() }.take(5)
        if (kpAw.isNotEmpty()) {
            ctx.drawSpacedChars(kpAw, 0.871f, 0.318f, 0.0166f, 6.2f, fieldLabel = "Kode Pos Darurat")
        }

        // DATA PEKERJAAN — hanya 28 (Pekerjaan), 37 (Sumber Dana = Gaji), 38 (Tujuan Rek = Lainnya)
        val pek = ctx.get(FormKeys.PEKERJAAN)
        val isPensiunan = pek.contains("Pensiun", true) || pek.isBlank()
        ctx.drawCheck(0.184f, 0.343f, 6.0f, !isPensiunan && (pek.contains("Negeri", true) || pek.contains("PNS", true)))
        ctx.drawCheck(0.292f, 0.343f, 6.0f, pek.contains("Karyawan", true))
        ctx.drawCheck(0.415f, 0.343f, 6.0f, pek.contains("ABRI", true) || pek.contains("TNI", true) || pek.contains("Polri", true))
        ctx.drawCheck(0.528f, 0.343f, 6.0f, pek.contains("Wiraswasta", true))
        ctx.drawCheck(0.648f, 0.344f, 6.0f, isPensiunan || pek.contains("Lain", true))

        ctx.drawCheck(0.440f, 0.435f, 6.0f, true) // 37. Sumber Dana: Gaji
        ctx.drawCheck(0.619f, 0.449f, 6.0f, true) // 38. Tujuan Pembukaan Rekening: tepat di kotak Lainnya

        // No. 29–36, 39–50, 55–56, 59–61, Catatan #4 & Nota Aplikasi dikosongkan sesuai verifikasi admin

        // KHUSUS ANGGOTA PINJAMAN (hanya 51–54, 57–58)
        ctx.drawText(ctx.get(FormKeys.KANTOR_BAYAR_MANFAAT), 0.220f, 0.620f, 6.2f, 0.28f)
        ctx.drawText(ctx.get(FormKeys.MITRA_BAYAR), 0.760f, 0.620f, 6.2f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.NO_SK_PENSIUN), 0.220f, 0.633f, 6.2f, 0.28f)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.760f, 0.633f, 6.2f, 0.20f, bold = true)
        val plafon = IndoFormat.parseLongSafe(ctx.get(FormKeys.PLAFON))
        if (plafon > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(plafon), 0.245f, 0.660f, 6.4f, 0.13f, bold = true)
            ctx.drawText(IndoFormat.terbilangRupiah(plafon), 0.432f, 0.660f, 5.8f, 0.30f)
        }
        // 58. Jangka Waktu (1 kotak 1 angka)
        val jwDigits = ctx.get(FormKeys.JANGKA_WAKTU).filter { it.isDigit() }
        if (jwDigits.isNotEmpty()) {
            if (jwDigits.length <= 2) {
                ctx.drawSpacedChars(jwDigits.padStart(2, ' '), 0.856f, 0.663f, 0.0160f, 6.4f)
            } else {
                ctx.drawText(jwDigits, 0.864f, 0.663f, 5.8f, 0.04f, bold = true, align = Paint.Align.CENTER)
            }
        }

        // Tanda Tangan Pemohon & 3 Petugas (sejajar tepat setelah titik dua "Nama :")
        val (d, m, y) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        val kota = ctx.get(FormKeys.KOTA_SURAT)
        ctx.drawText(kota, 0.055f, 0.867f, 5.8f, 0.09f)
        if (d.isNotBlank()) ctx.drawText("$d/$m/$y", 0.165f, 0.867f, 5.6f, 0.08f)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.075f, 0.892f, 0.215f, 0.946f, strokePt = 1.1f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.125f, 0.966f, 6.0f, 0.14f, bold = true)

        // Petugas 1: AO
        ctx.drawRoleSignatureBox(FormKeys.SIG_AO, 0.295f, 0.896f, 0.415f, 0.938f, strokePt = 1.0f)
        ctx.drawText(ctx.upper(FormKeys.PETUGAS_NAMA), 0.312f, 0.953f, 5.8f, 0.115f, bold = true)
        if (d.isNotBlank()) ctx.drawText("$d-$m", 0.312f, 0.966f, 5.6f, 0.095f)
        // Petugas 2 (Diperiksa): Admin
        ctx.drawRoleSignatureBox(FormKeys.SIG_ADMIN, 0.445f, 0.896f, 0.565f, 0.938f, fallbackKey = "", strokePt = 1.0f)
        ctx.drawText(ctx.upper(FormKeys.DIPERIKSA_OLEH), 0.464f, 0.953f, 5.8f, 0.12f, bold = true)
        if (d.isNotBlank()) ctx.drawText("$d-$m", 0.464f, 0.966f, 5.6f, 0.095f)
        // Petugas 3 (Disetujui): Kepala Cabang
        ctx.drawRoleSignatureBox(FormKeys.SIG_KACAB, 0.595f, 0.896f, 0.715f, 0.938f, fallbackKey = "", strokePt = 1.0f)
        ctx.drawText(ctx.upper(FormKeys.MENGETAHUI_NAMA), 0.614f, 0.953f, 5.8f, 0.12f, bold = true)
    }

    fun drawTtuLandscape(ctx: PdfDrawContext) {
        // A4 LANDSCAPE — TANDA TERIMA UANG (koordinat presisi dari metrik teks asli ttu.pdf 842x595.22pt)
        val totalBersih = FormKeys.computeTotalBersihTtu(ctx.payload)
        if (totalBersih > 0L) {
            // "Telah diterima uang sebesar Rp." baseline=0.1300, "Rp." berakhir=0.2484, "dari" mulai=0.3643
            ctx.drawText(
                IndoFormat.formatRupiah(totalBersih),
                0.256f,
                0.130f,
                sizePt = 11.5f,
                maxWidthN = 0.102f,
                bold = true
            )
        }
        // "PK No." baseline=0.1619, teks berakhir=0.1342
        ctx.drawText(ctx.get(FormKeys.NO_PK), 0.145f, 0.162f, sizePt = 11.5f, maxWidthN = 0.45f, bold = true)

        // 10 baris rincian: ": Rp." berakhir tepat di 0.3142; jarak baris tepat 16.32pt (0.02742f)
        val rows = listOf(
            FormKeys.PLAFON to 0.1899f,
            FormKeys.TTU_ASURANSI to 0.2173f,
            FormKeys.TTU_PROVISI to 0.2447f,
            FormKeys.TTU_ANGSURAN_DIMUKA to 0.2722f,
            FormKeys.TTU_SETORAN_POKOK to 0.2996f,
            FormKeys.TTU_SMK to 0.3270f,
            FormKeys.TTU_MATERAI to 0.3544f,
            FormKeys.TTU_PELUNASAN_BANK to 0.3818f,
            FormKeys.TTU_TOPUP_KOPNUS to 0.4093f,
            FormKeys.TTU_BLOKIR_ANGSURAN to 0.4367f
        )
        rows.forEach { (key, ny) ->
            val amt = IndoFormat.parseLongSafe(ctx.get(key))
            ctx.drawText(
                if (amt > 0L) IndoFormat.formatRupiah(amt) else "-",
                0.321f,
                ny,
                sizePt = 16.5f,
                maxWidthN = 0.45f,
                bold = true,
                maxHeightN = 0.032f
            )
        }

        // Total Bersih Penerimaan besar, sejajar baseline "Rp." raksasa (60.96pt, ends=0.2001, baseline=0.5996)
        if (totalBersih > 0L) {
            ctx.drawText(
                "${IndoFormat.formatRupiah(totalBersih)},-",
                0.214f,
                0.600f,
                sizePt = 58.0f,
                maxWidthN = 0.67f,
                bold = true
            )
            // TERBILANG tepat setelah "TERBILANG :" (ends=0.1741, baseline=0.6611), aman di atas paragraf (0.6955)
            ctx.drawText(
                IndoFormat.terbilangRupiah(totalBersih),
                0.184f,
                0.661f,
                sizePt = 12.0f,
                maxWidthN = 0.71f,
                bold = true
            )
        }

        // Kota & tanggal sejajar tepat satu baseline dengan "Muara Bungo," (ends=0.1676, baseline=0.7903)
        val kota = ctx.get(FormKeys.KOTA_SURAT)
        if (kota.isNotBlank() && !kota.equals("Muara Bungo", true)) {
            ctx.eraseRect(0.095f, 0.770f, 0.210f, 0.800f)
            ctx.drawText(
                "$kota, ${IndoFormat.formatDateLong(ctx.get(FormKeys.TGL_SURAT))}",
                0.101f,
                0.790f,
                sizePt = 11.5f,
                maxWidthN = 0.34f
            )
        } else {
            ctx.drawText(
                IndoFormat.formatDateLong(ctx.get(FormKeys.TGL_SURAT)),
                0.172f,
                0.790f,
                sizePt = 11.5f,
                maxWidthN = 0.28f
            )
        }

        // Signatures & nama tepat sejajar tengah di dalam tanda kurung (baseline=0.9070)
        ctx.drawRoleSignatureBox(FormKeys.SIG_AO, 0.096f, 0.834f, 0.214f, 0.893f, strokePt = 1.4f)
        ctx.drawText(ctx.upper(FormKeys.PETUGAS_NAMA), 0.154f, 0.907f, sizePt = 11.0f, maxWidthN = 0.19f, bold = true, align = Paint.Align.CENTER)

        ctx.drawRoleSignatureBox(FormKeys.SIG_KACAB, 0.308f, 0.834f, 0.436f, 0.893f, fallbackKey = "", strokePt = 1.4f)
        val mengetahui = ctx.upper(FormKeys.MENGETAHUI_NAMA)
        if (mengetahui.isNotBlank() && mengetahui != "JON EKA SAPUTRA") {
            ctx.eraseRect(0.315f, 0.890f, 0.435f, 0.916f)
            ctx.drawText("($mengetahui)", 0.372f, 0.907f, sizePt = 11.0f, maxWidthN = 0.19f, bold = true, align = Paint.Align.CENTER)
        }

        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.668f, 0.834f, 0.800f, 0.893f, strokePt = 1.4f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.734f, 0.907f, sizePt = 11.0f, maxWidthN = 0.22f, bold = true, align = Paint.Align.CENTER)
    }
}
