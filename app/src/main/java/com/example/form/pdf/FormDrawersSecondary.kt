package com.example.form.pdf

import android.graphics.Paint
import com.example.form.model.FormKeys
import com.example.form.util.IndoFormat

/**
 * Drawers calibrated to exact normalized coordinates of the remaining 6 uploaded PDFs:
 * 4. BLOKIR INPUTAN — Surat Pernyataan (1 page)
 * 5. BLOKIR PENCAIRAN — Surat Pernyataan & Kuasa Pendebetan (2 pages)
 * 6. DANTAL ANGGOTA — FO-BIS-PDV-057 Rev. 00 (1 page)
 * 7. SPM DANTAL — FO-BIS-PDV-056 Rev. 00 (1 page)
 * 8. MUTASI ASABRI — Form Pengajuan & SP3R (2 pages)
 * 9. MUTASI TASPEN — Permohonan Mutasi (2 pages)
 */
object FormDrawersSecondary {

    fun drawBlokirInputan(ctx: PdfDrawContext) {
        // Exact vector coordinates from uploaded A4 flat PDF (forms/blokir_inputan.pdf, 595.28 x 841.89 pt)
        // Identity dotted lines: x = 0.3333..0.8990 (w = 0.5657)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.340f, 0.2080f, 9.0f, 0.555f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.340f, 0.2323f, 9.0f, 0.555f)
        ctx.drawText(ctx.ttlCombined(), 0.340f, 0.2565f, 9.0f, 0.555f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.340f, 0.2807f, 8.4f, 0.555f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.340f, 0.3050f, 9.0f, 0.555f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.340f, 0.3292f, 9.0f, 0.555f, bold = true)

        // Point 1–4 hanya diisi jika benar ada kondisi TBO / nominal blokir
        val hasTboNominal = ctx.get(FormKeys.ADA_TBO) == "true" || FormKeys.computeTotalBlokir(ctx.payload) > 0L
        if (hasTboNominal) {
            val plafon = IndoFormat.parseLongSafe(ctx.get(FormKeys.PLAFON))
            if (plafon > 0L) {
                // P1 line 2: Rp[0.2818..0.4364],- ([0.4551..0.6097] Rupiah) at base_ny=0.3985
                ctx.drawText(IndoFormat.formatRupiah(plafon), 0.359f, 0.3968f, 8.4f, 0.148f, bold = true, align = Paint.Align.CENTER)
                ctx.drawText(IndoFormat.terbilang(plafon), 0.532f, 0.3968f, 6.8f, 0.148f, align = Paint.Align.CENTER)
            }
            // P2 line 3: "berikut: " ends at 0.2002, base_ny=0.4582
            val tboDesc = listOf(ctx.get(FormKeys.TBO_SK_DESC), ctx.get(FormKeys.TBO_NONSK_DESC))
                .filter { it.isNotBlank() }.joinToString(", ")
            ctx.drawText(tboDesc, 0.202f, 0.4565f, 8.2f, 0.690f)

            // P3: tanggal[0.7346..0.7475] ny=0.4782 | bulan[0.1812..0.1941] tahun[0.2334..0.3107] ny=0.4915
            val (d, m, y) = IndoFormat.splitDate(ctx.get(FormKeys.TBO_BATAS_TGL))
            if (d.isNotBlank()) ctx.drawText(d, 0.741f, 0.4765f, 7.4f, 0.026f, align = Paint.Align.CENTER)
            if (m.isNotBlank()) ctx.drawText(m, 0.1876f, 0.4898f, 6.2f, 0.016f, align = Paint.Align.CENTER)
            if (y.isNotBlank()) ctx.drawText(y, 0.272f, 0.4898f, 7.8f, 0.072f, align = Paint.Align.CENTER)

            // P4 line 2: Rp[0.6354..0.7127],- ([0.7314..0.8388] rupiah) at base_ny=0.5247
            val totalBlokir = FormKeys.computeTotalBlokir(ctx.payload)
            if (totalBlokir > 0L) {
                ctx.drawText(IndoFormat.formatRupiah(totalBlokir), 0.674f, 0.5230f, 7.6f, 0.074f, bold = true, align = Paint.Align.CENTER)
                ctx.drawText(IndoFormat.terbilang(totalBlokir), 0.785f, 0.5230f, 6.2f, 0.102f, align = Paint.Align.CENTER)
            }
        }

        // Date dotted line: kota [0.1053..0.2800], tanggal [0.2887..0.4110], base_ny=0.6318
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.193f, 0.6300f, 8.6f, 0.168f, align = Paint.Align.CENTER)
        ctx.drawText(ctx.get(FormKeys.TGL_SURAT), 0.350f, 0.6300f, 8.6f, 0.118f, align = Paint.Align.CENTER)

        // Signature above dotted line x=0.1053..0.3672, dotLine_ny=0.7559
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.115f, 0.672f, 0.355f, 0.738f, strokePt = 1.4f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.236f, 0.7536f, 8.6f, 0.258f, bold = true, align = Paint.Align.CENTER)
    }

    fun drawBlokirPencairanPage1(ctx: PdfDrawContext) {
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.365f, 0.172f, 8.6f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.365f, 0.193f, 8.6f, 0.45f)
        ctx.drawWrapped(ctx.fullAlamatKtp(), 0.365f, 0.214f, 0.46f, lineHeightN = 0.019f, maxLines = 2, sizePt = 8.2f)
        val (bd, bm, by) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_LAHIR))
        // Dots for Tempat Lahir run from nx=0.4204 to nx=0.5228 (comma right after).
        // Center neatly inside [0.423..0.519] with auto-shrink so it never overlaps ':' or ','.
        ctx.drawText(ctx.upper(FormKeys.TEMPAT_LAHIR), 0.471f, 0.251f, 7.8f, 0.095f, align = Paint.Align.CENTER, minSizePt = 4.5f)
        if (bd.isNotBlank()) ctx.drawText("$bd / $bm / $by", 0.580f, 0.251f, 8.0f, 0.13f)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.365f, 0.271f, 8.6f, 0.45f, bold = true)
        val mitraBank = ctx.get(FormKeys.KANTOR_BAYAR_MANFAAT)
        if (mitraBank.isNotBlank() && !mitraBank.contains("POS", true)) {
            ctx.drawText(mitraBank, 0.625f, 0.290f, 8.2f, 0.20f)
        }
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.365f, 0.310f, 8.6f, 0.45f)

        // Point 1a-e: Loan Details
        ctx.drawText(ctx.get(FormKeys.NO_PK), 0.425f, 0.421f, 8.0f, 0.35f)
        val plafon = IndoFormat.parseLongSafe(ctx.get(FormKeys.PLAFON))
        if (plafon > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(plafon), 0.4429f, 0.4491f, 8.4f, 0.32f, bold = true)
            ctx.drawText(IndoFormat.terbilang(plafon), 0.440f, 0.4654f, 9.1f, 0.36f)
        }
        ctx.drawText(ctx.get(FormKeys.JANGKA_WAKTU), 0.425f, 0.4847f, 8.4f, 0.08f)
        // Point 1d: "Mulai tanggal : .../.../.... s/d .../.../...." (baseline ny=0.5085 -> draw at 0.5040)
        val rawMulai = ctx.get(FormKeys.TGL_MULAI)
        val (md, mm, my) = IndoFormat.splitDate(rawMulai)
        if (md.isNotBlank() && mm.isNotBlank() && my.isNotBlank()) {
            ctx.drawText(md, 0.429f, 0.5040f, 7.6f, 0.017f, align = Paint.Align.CENTER, minSizePt = 4.8f)
            ctx.drawText(mm, 0.455f, 0.5040f, 7.6f, 0.021f, align = Paint.Align.CENTER, minSizePt = 4.8f)
            ctx.drawText(my, 0.490f, 0.5040f, 7.6f, 0.033f, align = Paint.Align.CENTER, minSizePt = 4.8f)
        } else if (rawMulai.isNotBlank()) {
            ctx.drawText(rawMulai, 0.463f, 0.5040f, 7.4f, 0.084f, align = Paint.Align.CENTER, minSizePt = 4.5f)
        }
        val rawAkhir = ctx.get(FormKeys.TGL_JATUH_TEMPO)
        val (ad, am, ay) = IndoFormat.splitDate(rawAkhir)
        if (ad.isNotBlank() && am.isNotBlank() && ay.isNotBlank()) {
            ctx.drawText(ad, 0.558f, 0.5040f, 7.6f, 0.024f, align = Paint.Align.CENTER, minSizePt = 4.8f)
            ctx.drawText(am, 0.590f, 0.5040f, 7.6f, 0.024f, align = Paint.Align.CENTER, minSizePt = 4.8f)
            ctx.drawText(ay, 0.627f, 0.5040f, 7.6f, 0.033f, align = Paint.Align.CENTER, minSizePt = 4.8f)
        } else if (rawAkhir.isNotBlank()) {
            ctx.drawText(rawAkhir, 0.595f, 0.5040f, 7.4f, 0.095f, align = Paint.Align.CENTER, minSizePt = 4.5f)
        }
        val angs = IndoFormat.parseLongSafe(ctx.get(FormKeys.ANGSURAN))
        if (angs > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(angs), 0.4448f, 0.5254f, 8.4f, 0.32f, bold = true)
            ctx.drawText(IndoFormat.terbilang(angs), 0.4404f, 0.5409f, 7.6f, 0.36f)
        }

        // Point 1f: TBO Docs
        val tboSkDesc = ctx.get(FormKeys.TBO_SK_DESC)
        val tboNonSkDesc = ctx.get(FormKeys.TBO_NONSK_DESC)
        ctx.drawCheck(0.2076f, 0.5803f, 8.0f, tboSkDesc.isNotBlank())
        ctx.drawText(tboSkDesc, 0.422f, 0.5861f, 8.0f, 0.40f)
        ctx.drawCheck(0.180f, 0.598f, 8.0f, tboNonSkDesc.isNotBlank())
        ctx.drawText(tboNonSkDesc, 0.422f, 0.599f, 8.0f, 0.40f)

        // Point 1g: Blokir amounts
        val tboSkNom = IndoFormat.parseLongSafe(ctx.get(FormKeys.TBO_SK_NOMINAL))
        val tboNonSkNom = IndoFormat.parseLongSafe(ctx.get(FormKeys.TBO_NONSK_NOMINAL))
        ctx.drawCheck(0.2067f, 0.6427f, 8.0f, tboSkNom > 0L)
        if (tboSkNom > 0L) ctx.drawText(IndoFormat.formatRupiah(tboSkNom), 0.4486f, 0.6471f, 8.2f, 0.30f, bold = true)
        ctx.drawCheck(0.180f, 0.658f, 8.0f, tboNonSkNom > 0L)
        if (tboNonSkNom > 0L) ctx.drawText(IndoFormat.formatRupiah(tboNonSkNom), 0.440f, 0.659f, 8.2f, 0.30f, bold = true)

        // Point 2: Batas Tanggal TBO
        ctx.drawText(IndoFormat.formatDateLong(ctx.get(FormKeys.TBO_BATAS_TGL)), 0.2102f, 0.7665f, 8.2f, 0.30f, bold = true)
    }

    fun drawBlokirPencairanPage2(ctx: PdfDrawContext) {
        // Point 4: No Rek Oren & Atas Nama
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.4619f, 0.1170f, 8.4f, 0.22f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.165f, 0.1339f, 8.2f, 0.32f, bold = true)

        // Signatures (Penerima Kuasa sebelah kanan dikosongkan sesuai permintaan)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.135f, 0.388f, 0.310f, 0.442f, strokePt = 1.4f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.135f, 0.4422f, 8.2f, 0.25f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.195f, 0.4622f, 8.2f, 0.20f)
    }

    fun drawDantalAnggota(ctx: PdfDrawContext) {
        // Pemohon (titik dua di 0.2648)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.2760f, 0.1670f, 8.2f, 0.60f, bold = true)
        ctx.drawText(ctx.ttlCombined(), 0.2760f, 0.1830f, 8.0f, 0.60f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.2760f, 0.1980f, 7.6f, 0.62f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.2760f, 0.2133f, 8.0f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.2760f, 0.2300f, 8.0f, 0.45f, bold = true)

        // Pasangan dalam kotak (hanya jika bukan Janda/Duda/tidak menikah; titik dua di 0.2799)
        val spouseDisabled = FormKeys.isSpouseDisabled(ctx.payload)
        if (!spouseDisabled) {
            ctx.drawText(ctx.upper(FormKeys.NAMA_PASANGAN), 0.2910f, 0.2800f, 8.0f, 0.58f, bold = true)
            ctx.drawText(ctx.get(FormKeys.TTL_PASANGAN), 0.2910f, 0.2930f, 7.8f, 0.58f)
            ctx.drawText(
                ctx.get(FormKeys.ALAMAT_PASANGAN).ifBlank {
                    ctx.fullAlamatKtp().takeIf { ctx.get(FormKeys.NAMA_PASANGAN).isNotBlank() }.orEmpty()
                },
                0.2910f,
                0.3070f,
                7.6f,
                0.58f
            )
            ctx.drawText(ctx.get(FormKeys.NIK_PASANGAN), 0.2910f, 0.3210f, 7.8f, 0.45f)
        }

        // Point 01: Take Over Dantal details
        val bankAsal = ctx.get(FormKeys.KREDITUR_ASAL)
        val nomDantal = IndoFormat.parseLongSafe(ctx.get(FormKeys.DANTAL_NOMINAL))
            .takeIf { it > 0L } ?: IndoFormat.parseLongSafe(ctx.get(FormKeys.TTU_PELUNASAN_BANK))
        // "di [" dimulai di 0.6835, "dari" di 0.9174
        ctx.drawText(bankAsal, 0.6920f, 0.3983f, 8.0f, 0.210f, bold = true)
        if (nomDantal > 0L) {
            // Angka tepat setelah "Rp." (berakhir ~0.289) dan sebelum "[" (0.3977)
            ctx.drawText(IndoFormat.formatRupiah(nomDantal), 0.2950f, 0.4143f, 8.0f, 0.095f, bold = true)
            // Terbilang di dalam kurung tepat di dalam "[ ... ]" (0.3977 s/d ~0.708)
            ctx.drawText("(${IndoFormat.terbilangRupiah(nomDantal)})", 0.4050f, 0.4120f, 6.0f, 0.296f)
        }
        // "tanggal [" berakhir di 0.2811, "]" ~0.505
        ctx.drawText(IndoFormat.formatDateLong(ctx.get(FormKeys.DANTAL_TGL_PELUNASAN)), 0.2880f, 0.4310f, 7.8f, 0.210f)

        // Point 02: Rekening Oren ("atas nama" selesai 0.3074, "dengan" mulai 0.4781; "no rek" selesai ~0.629, "di KSP" mulai 0.7769)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.3120f, 0.4773f, 7.6f, 0.156f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.6350f, 0.4773f, 7.8f, 0.128f, bold = true)
        ctx.drawText(ctx.get(FormKeys.DANTAL_CABANG), 0.1100f, 0.4923f, 7.8f, 0.138f)

        // Point 03: Bank (sebelum "Cabang" di 0.1601) & Cabang Pelunasan (sesudah "Cabang")
        ctx.drawText(bankAsal, 0.1064f, 0.5230f, 7.4f, 0.048f, bold = true)
        ctx.drawText(ctx.get(FormKeys.DANTAL_CABANG), 0.2156f, 0.5236f, 7.6f, 0.18f)

        // Kota & tanggal tepat di garis titik-titik (baseline 0.6490)
        ctx.drawText(ctx.kotaDanTanggalSurat(), 0.088f, 0.647f, 8.2f, 0.25f)

        // Tanda tangan & nama tepat DI ATAS garis (garis kiri 0.7502, garis kanan 0.7530)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.088f, 0.678f, 0.260f, 0.733f, strokePt = 1.4f)
        ctx.drawText("${ctx.upper(FormKeys.NAMA_LENGKAP)} / ${ctx.get(FormKeys.NOPEN)}", 0.088f, 0.746f, 7.4f, 0.196f, bold = true)

        if (!spouseDisabled) {
            ctx.drawSignatureBox(FormKeys.SIG_PASANGAN, 0.398f, 0.678f, 0.562f, 0.733f, strokePt = 1.4f)
            ctx.drawText(ctx.upper(FormKeys.NAMA_PASANGAN), 0.396f, 0.748f, 7.4f, 0.168f, bold = true)
        }
    }

    fun drawSpmDantal(ctx: PdfDrawContext) {
        val cabang = ctx.get(FormKeys.DANTAL_CABANG).ifBlank { ctx.get(FormKeys.KOTA_SURAT) }
        val bankAsal = ctx.get(FormKeys.KREDITUR_ASAL)
        val nomDantal = IndoFormat.parseLongSafe(ctx.get(FormKeys.DANTAL_NOMINAL))
            .takeIf { it > 0L } ?: IndoFormat.parseLongSafe(ctx.get(FormKeys.TTU_PELUNASAN_BANK))

        // "KSP Nusantara Cabang ...." (baris 1 baseline=0.2568, titik mulai setelah "Cabang" ~0.594)
        ctx.drawText(cabang, 0.5908f, 0.2547f, 7.6f, 0.088f)
        // "Kepala Kantor Cabang ...." (baris 2 baseline=0.2977, titik mulai ~0.506)
        ctx.drawText(cabang, 0.5049f, 0.2970f, 7.6f, 0.095f)

        // Nasabah block (baseline asli spm_dantal.pdf, dikalibrasi dari backup posisi)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.295f, 0.3350f, 8.2f, 0.55f, bold = true)
        ctx.drawText(ctx.ttlCombined(), 0.295f, 0.3490f, 8.0f, 0.55f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.295f, 0.3623f, 7.8f, 0.58f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.295f, 0.3767f, 8.0f, 0.40f)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.295f, 0.3900f, 8.0f, 0.40f, bold = true)
        val plafon = IndoFormat.parseLongSafe(ctx.get(FormKeys.PLAFON))
        if (plafon > 0L) ctx.drawText("Rp ${IndoFormat.formatRupiah(plafon)}", 0.295f, 0.4033f, 8.0f, 0.40f, bold = true)
        val tenor = ctx.get(FormKeys.JANGKA_WAKTU)
        if (tenor.isNotBlank()) ctx.drawText("$tenor Bulan", 0.295f, 0.4177f, 8.0f, 0.30f)
        if (nomDantal > 0L) ctx.drawText("Rp ${IndoFormat.formatRupiah(nomDantal)}", 0.295f, 0.4317f, 8.0f, 0.40f, bold = true)
        ctx.drawText(bankAsal, 0.295f, 0.4457f, 8.0f, 0.50f, bold = true)
        ctx.drawText(IndoFormat.formatDateLong(ctx.get(FormKeys.DANTAL_TGL_PELUNASAN)), 0.295f, 0.4587f, 8.0f, 0.40f)

        // Transfer rekening tujuan (Kepala Cabang)
        val kacabNama = ctx.upper(FormKeys.DANTAL_TRANSFER_NAMA).ifBlank { ctx.upper(FormKeys.MENGETAHUI_NAMA) }
        val kacabJab = ctx.get(FormKeys.DANTAL_TRANSFER_JABATAN)
            .ifBlank { ctx.get(FormKeys.MENGETAHUI_JABATAN).ifBlank { "Kepala Kantor Cabang" } }
        ctx.drawText(kacabNama, 0.295f, 0.5547f, 8.0f, 0.50f, bold = true)
        ctx.drawText(kacabJab, 0.295f, 0.5677f, 8.0f, 0.50f)
        ctx.drawText(ctx.get(FormKeys.DANTAL_TRANSFER_NOREK), 0.295f, 0.5817f, 8.2f, 0.50f, bold = true)
        if (nomDantal > 0L) ctx.drawText("Rp ${IndoFormat.formatRupiah(nomDantal)}", 0.295f, 0.5947f, 8.0f, 0.40f, bold = true)

        // Batas hari SK
        ctx.drawText(ctx.get(FormKeys.DANTAL_BATAS_HARI_SK).ifBlank { "30" }, 0.545f, 0.664f, 7.6f, 0.05f, align = Paint.Align.CENTER)

        // Tanggal & tanda tangan Pemohon/Penjamin (garis kiri x=0.1214..0.3045, y=0.9062)
        // Hanya nama Kepala Cabang (tanpa jabatan) tepat DI ATAS garis; kolom kanan Mengetahui dikosongkan
        ctx.drawText(ctx.kotaDanTanggalSurat(), 0.119f, 0.806f, 8.0f, 0.24f)
        ctx.drawRoleSignatureBox(FormKeys.SIG_KACAB, 0.122f, 0.836f, 0.295f, 0.890f, strokePt = 1.3f)
        ctx.drawText(kacabNama, 0.213f, 0.901f, 7.8f, 0.180f, bold = true, align = Paint.Align.CENTER)
    }

    fun drawMutasiAsabriPage1(ctx: PdfDrawContext) {
        // A. Jenis Klaim
        val klaim = ctx.upper(FormKeys.ASABRI_JENIS_KLAIM)
        ctx.drawCheck(0.246f, 0.123f, 8.0f, klaim == "THT")
        ctx.drawCheck(0.371f, 0.123f, 8.0f, klaim == "JKK")
        ctx.drawCheck(0.495f, 0.123f, 8.0f, klaim == "JKM")
        ctx.drawCheck(0.610f, 0.123f, 8.0f, klaim == "PENSIUN" || klaim.isBlank())

        // B. Peserta ASABRI
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.340f, 0.249f, 8.2f, 0.48f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.JENIS_KELAMIN), 0.870f, 0.249f, 8.2f, 0.04f, bold = true, align = Paint.Align.CENTER)
        val (bd, bm, by) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_LAHIR))
        if (bd.isNotBlank()) ctx.drawSpacedChars(bd, 0.3441f, 0.2794f, 0.0253f, 8.0f, fieldLabel = "Tgl Lahir Peserta")
        if (bm.isNotBlank()) ctx.drawSpacedChars(bm, 0.4178f, 0.2794f, 0.0253f, 8.0f, fieldLabel = "Bln Lahir Peserta")
        if (by.isNotBlank()) ctx.drawSpacedChars(by, 0.4922f, 0.2794f, 0.0250f, 8.0f, fieldLabel = "Thn Lahir Peserta")
        ctx.drawText(ctx.get(FormKeys.NRP_NIP), 0.340f, 0.303f, 8.0f, 0.24f)
        ctx.drawText(ctx.get(FormKeys.NO_KTPA), 0.742f, 0.303f, 8.0f, 0.16f)
        ctx.drawText(ctx.get(FormKeys.KESATUAN), 0.340f, 0.329f, 8.0f, 0.24f)
        ctx.drawText(ctx.get(FormKeys.NO_KTA), 0.742f, 0.329f, 8.0f, 0.16f)

        // C. Pengaju
        ctx.drawText(ctx.upper(FormKeys.NAMA_PENERIMA).ifBlank { ctx.upper(FormKeys.NAMA_LENGKAP) }, 0.340f, 0.382f, 8.2f, 0.48f, bold = true)
        ctx.drawText(ctx.upper(FormKeys.JENIS_KELAMIN), 0.870f, 0.382f, 8.2f, 0.04f, bold = true, align = Paint.Align.CENTER)
        if (bd.isNotBlank()) ctx.drawSpacedChars(bd, 0.344f, 0.409f, 0.025f, 8.0f)
        if (bm.isNotBlank()) ctx.drawSpacedChars(bm, 0.422f, 0.409f, 0.025f, 8.0f)
        if (by.isNotBlank()) ctx.drawSpacedChars(by, 0.497f, 0.409f, 0.025f, 8.0f)
        ctx.drawText(ctx.get(FormKeys.HUBUNGAN_PENERIMA), 0.742f, 0.409f, 7.6f, 0.16f)
        ctx.drawText(ctx.get(FormKeys.ALAMAT_KTP), 0.340f, 0.436f, 7.8f, 0.54f)
        ctx.drawText(ctx.get(FormKeys.KEL_KTP), 0.340f, 0.464f, 7.8f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.KEC_KTP), 0.700f, 0.464f, 7.8f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.KOTA_KTP), 0.340f, 0.491f, 7.8f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.PROV_KTP), 0.700f, 0.491f, 7.8f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.340f, 0.517f, 8.0f, 0.22f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.700f, 0.517f, 8.0f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.ASABRI_JENIS_PENGAJUAN), 0.340f, 0.545f, 7.8f, 0.54f)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.700f, 0.594f, 8.0f, 0.20f, bold = true)

        // D. Kantor Bayar
        ctx.drawText(ctx.get(FormKeys.MUTASI_BAYAR_BARU).ifBlank { ctx.get(FormKeys.KANTOR_BAYAR_MANFAAT) }, 0.340f, 0.648f, 8.0f, 0.52f, bold = true)
        ctx.drawText("Simpanan Harian Oren", 0.340f, 0.674f, 7.8f, 0.20f)
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.700f, 0.674f, 8.0f, 0.20f, bold = true)

        // Signature
        val (sd, sm, sy) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.695f, 0.742f, 7.8f, 0.12f)
        if (sd.isNotBlank()) ctx.drawText("$sd ${IndoFormat.monthNameIndo(sm)}", 0.805f, 0.742f, 7.0f, 0.06f)
        if (sy.length == 4) ctx.drawText(sy.takeLast(2), 0.870f, 0.742f, 7.8f, 0.04f)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.680f, 0.768f, 0.865f, 0.818f, strokePt = 1.3f)
    }

    fun drawMutasiAsabriPage2(ctx: PdfDrawContext) {
        // SP3R — Data Peserta
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.365f, 0.124f, 8.2f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NRP_NIP), 0.365f, 0.143f, 8.0f, 0.45f)
        ctx.drawText(ctx.get(FormKeys.PANGKAT), 0.365f, 0.161f, 8.0f, 0.45f)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.365f, 0.179f, 8.0f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.365f, 0.197f, 8.0f, 0.45f, bold = true)

        // Yang bertanda tangan
        ctx.drawText(ctx.upper(FormKeys.NAMA_PENERIMA).ifBlank { ctx.upper(FormKeys.NAMA_LENGKAP) }, 0.365f, 0.241f, 8.2f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.365f, 0.260f, 8.0f, 0.45f)
        ctx.drawText(ctx.get(FormKeys.NOPEN), 0.365f, 0.295f, 8.0f, 0.45f, bold = true)
        ctx.drawText(ctx.get(FormKeys.ALAMAT_KTP), 0.365f, 0.328f, 7.8f, 0.48f)
        ctx.drawText(ctx.get(FormKeys.RT_RW_KTP), 0.365f, 0.345f, 7.8f, 0.18f)
        ctx.drawText(ctx.get(FormKeys.KEL_KTP), 0.365f, 0.364f, 7.8f, 0.40f)
        ctx.drawText(ctx.get(FormKeys.KEC_KTP), 0.365f, 0.381f, 7.8f, 0.40f)
        ctx.drawText(ctx.get(FormKeys.KOTA_KTP), 0.365f, 0.399f, 7.8f, 0.16f)
        ctx.drawText(ctx.get(FormKeys.KODE_POS_KTP), 0.590f, 0.399f, 7.8f, 0.18f)
        ctx.drawText(ctx.get(FormKeys.PROV_KTP), 0.365f, 0.417f, 7.8f, 0.16f)
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.630f, 0.417f, 7.8f, 0.18f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_BAYAR_BARU).ifBlank { "PT POS / KOPNUSPOS" }, 0.365f, 0.435f, 7.8f, 0.16f)
        ctx.drawText(ctx.get(FormKeys.NO_REK_OREN), 0.625f, 0.435f, 7.8f, 0.22f, bold = true)

        // Signature
        val (sd, sm, sy) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.665f, 0.854f, 7.8f, 0.12f)
        if (sd.isNotBlank()) ctx.drawText("$sd/${sm}", 0.750f, 0.854f, 7.0f, 0.05f)
        if (sy.length == 4) ctx.drawText(sy.takeLast(2), 0.822f, 0.854f, 7.8f, 0.04f)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.680f, 0.870f, 0.865f, 0.905f, strokePt = 1.2f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.768f, 0.912f, 7.8f, 0.24f, bold = true, align = Paint.Align.CENTER)
    }

    fun drawMutasiTaspenPage1(ctx: PdfDrawContext) {
        // A. Jenis Mutasi checkboxes
        val selected = ctx.get(FormKeys.MUTASI_TASPEN_JENIS).split(",").map { it.trim().uppercase() }.toSet()
        ctx.drawCheck(0.354f, 0.175f, 9.0f, selected.contains("TUNJ_KEL"))
        ctx.drawCheck(0.631f, 0.175f, 9.0f, selected.contains("LAINNYA"))
        ctx.drawCheck(0.354f, 0.226f, 9.0f, selected.contains("KELUAR_CAB"))
        ctx.drawCheck(0.631f, 0.226f, 9.0f, selected.contains("KANTOR_BAYAR"))
        ctx.drawCheck(0.354f, 0.265f, 9.0f, selected.contains("ALAMAT"))
        ctx.drawCheck(0.631f, 0.265f, 9.0f, selected.contains("GANTI_REK"))

        // B. Identitas Pemohon / Peserta
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.332f, 0.363f, 9.0f, 0.52f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN).ifBlank { ctx.get(FormKeys.NRP_NIP) }, 0.332f, 0.400f, 9.0f, 0.52f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NIK), 0.332f, 0.436f, 9.0f, 0.52f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NO_HP), 0.332f, 0.473f, 9.0f, 0.52f)

        // C. Mutasi Finansial (opsional)
        ctx.drawText(ctx.upper(FormKeys.MUTASI_ANAK_NAMA), 0.332f, 0.605f, 8.6f, 0.52f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_ANAK_TTL), 0.332f, 0.642f, 8.6f, 0.52f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_ANAK_AJARAN), 0.332f, 0.678f, 8.6f, 0.52f)
        ctx.drawWrapped(ctx.get(FormKeys.MUTASI_LAINNYA_NOTE), 0.332f, 0.742f, 0.52f, 0.020f, 3, 8.2f)
    }

    fun drawMutasiTaspenPage2(ctx: PdfDrawContext) {
        // D1. Data Lama
        ctx.drawText(ctx.get(FormKeys.MUTASI_CABANG_LAMA), 0.332f, 0.130f, 8.6f, 0.52f)
        val bayarLama = ctx.get(FormKeys.MUTASI_BAYAR_LAMA)
            .ifBlank {
                if (FormKeys.needsMutasiGaji(ctx.payload)) ctx.get(FormKeys.KANTOR_BAYAR_MANFAAT) else ""
            }
        ctx.drawText(bayarLama, 0.332f, 0.170f, 8.6f, 0.52f)
        ctx.drawWrapped(ctx.get(FormKeys.MUTASI_ALAMAT_LAMA), 0.332f, 0.214f, 0.52f, 0.020f, 3, 8.2f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_NOREK_LAMA), 0.332f, 0.318f, 8.6f, 0.52f)

        // D2. Data Baru
        ctx.drawText(ctx.get(FormKeys.MUTASI_CABANG_BARU), 0.332f, 0.394f, 8.6f, 0.52f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_BAYAR_BARU), 0.332f, 0.434f, 8.6f, 0.52f, bold = true)
        ctx.drawWrapped(ctx.get(FormKeys.MUTASI_ALAMAT_BARU).ifBlank { ctx.fullAlamatKtp().takeIf { ctx.get(FormKeys.MUTASI_TASPEN_JENIS).contains("ALAMAT") }.orEmpty() }, 0.332f, 0.478f, 0.52f, 0.020f, 3, 8.2f)
        ctx.drawText(ctx.get(FormKeys.MUTASI_NOREK_BARU).ifBlank { ctx.get(FormKeys.NO_REK_OREN) }, 0.332f, 0.578f, 8.8f, 0.52f, bold = true)

        // Signature
        val (sd, sm, sy) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.675f, 0.692f, 8.2f, 0.14f)
        if (sy.length == 4) ctx.drawText(sy.takeLast(2), 0.848f, 0.692f, 8.2f, 0.05f)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.675f, 0.720f, 0.855f, 0.772f, strokePt = 1.4f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.768f, 0.7753f, 8.0f, 0.22f, bold = true, align = Paint.Align.CENTER)
    }

    /** 10. FO-BIS-PDV-006 Rev. 00 — TANDA TERIMA PENYERAHAN JAMINAN (jika blanko 3-ply habis) */
    fun drawTtpj(ctx: PdfDrawContext) {
        ctx.drawText(ctx.get(FormKeys.TTPJ_NOMOR), 0.130f, 0.143f, 8.4f, 0.35f, bold = true)

        // Identitas Pemberi Jaminan
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.275f, 0.249f, 8.8f, 0.65f, bold = true)
        ctx.drawText(ctx.get(FormKeys.NOPEN).ifBlank { ctx.get(FormKeys.NRP_NIP) }, 0.275f, 0.281f, 8.4f, 0.65f)
        val instansi = ctx.get(FormKeys.MITRA_BAYAR).ifBlank { ctx.get(FormKeys.NAMA_INSTANSI) }
        ctx.drawText(instansi.uppercase(), 0.275f, 0.313f, 8.4f, 0.65f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.275f, 0.344f, 8.0f, 0.66f)

        // Tabel Jaminan: baris 1 otomatis SK Pensiun + A/N Nasabah + KC. Kota; baris 2-3 hanya bila diisi manual
        val skNo = ctx.get(FormKeys.NO_SK_PENSIUN)
        val kotaCab = ctx.get(FormKeys.KOTA_SURAT)
        val row1Jenis = ctx.get(FormKeys.TTPJ_ITEM_1_JENIS).ifBlank { if (skNo.isNotBlank()) "SK PENSIUN" else "" }
        val row1NomorBase = ctx.get(FormKeys.TTPJ_ITEM_1_NOMOR).ifBlank { skNo }
        val row1Nomor = if (row1NomorBase.isNotBlank() && ctx.get(FormKeys.TTPJ_ITEM_1_NOMOR).isBlank()) {
            "$row1NomorBase\nA/N ${ctx.upper(FormKeys.NAMA_LENGKAP)}"
        } else {
            row1NomorBase
        }
        val row1Ket = ctx.get(FormKeys.TTPJ_ITEM_1_KET).ifBlank {
            if (row1Jenis.isNotBlank() && kotaCab.isNotBlank()) "KC. ${kotaCab.uppercase()}" else ""
        }

        val row2Jenis = ctx.get(FormKeys.TTPJ_ITEM_2_JENIS)
        val row2Nomor = ctx.get(FormKeys.TTPJ_ITEM_2_NOMOR)
        val row2Ket = ctx.get(FormKeys.TTPJ_ITEM_2_KET)

        val row3Jenis = ctx.get(FormKeys.TTPJ_ITEM_3_JENIS)
        val row3Nomor = ctx.get(FormKeys.TTPJ_ITEM_3_NOMOR)
        val row3Ket = ctx.get(FormKeys.TTPJ_ITEM_3_KET)

        val rows = listOf(
            Triple(row1Jenis, row1Nomor, row1Ket) to 0.440f,
            Triple(row2Jenis, row2Nomor, row2Ket) to 0.494f,
            Triple(row3Jenis, row3Nomor, row3Ket) to 0.521f
        )
        rows.forEachIndexed { idx, (triple, ny) ->
            val (jenis, nomor, ket) = triple
            ctx.drawText(jenis, 0.056f, ny, 8.2f, 0.285f, bold = true)
            if (idx == 0 && nomor.contains("\n")) {
                val lines = nomor.split("\n")
                ctx.drawText(lines.getOrNull(0).orEmpty(), 0.362f, ny, 7.8f, 0.288f)
                ctx.drawText(lines.getOrNull(1).orEmpty(), 0.362f, ny + 0.025f, 7.4f, 0.288f)
            } else {
                ctx.drawText(nomor, 0.362f, ny, 8.0f, 0.288f)
            }
            ctx.drawText(ket, 0.676f, ny, 8.0f, 0.272f)
        }

        // Diserahkan pada tanggal
        val (d, m, y) = IndoFormat.splitDate(ctx.get(FormKeys.TGL_SURAT))
        ctx.drawText(ctx.get(FormKeys.KOTA_SURAT), 0.355f, 0.638f, 8.2f, 0.24f)
        if (d.isNotBlank()) ctx.drawText(d, 0.655f, 0.638f, 8.0f, 0.038f, align = Paint.Align.CENTER)
        if (m.isNotBlank()) ctx.drawText(IndoFormat.monthNameIndo(m), 0.728f, 0.638f, 7.6f, 0.065f, align = Paint.Align.CENTER)
        if (y.isNotBlank()) ctx.drawText(y, 0.805f, 0.638f, 8.0f, 0.06f)

        // Blok tanda tangan penyerahan (Yang Menyerahkan = Nasabah, Yang Menerima = Admin/AO, Mengetahui = Kacab)
        ctx.drawSignatureBox(FormKeys.SIG_NASABAH, 0.085f, 0.692f, 0.310f, 0.742f, strokePt = 1.3f)
        ctx.drawText(ctx.upper(FormKeys.NAMA_LENGKAP), 0.200f, 0.758f, 7.6f, 0.28f, bold = true, align = Paint.Align.CENTER)

        val penerimaJaminan = ctx.upper(FormKeys.DIPERIKSA_OLEH).ifBlank { ctx.upper(FormKeys.PETUGAS_NAMA) }
        ctx.drawRoleSignatureBox(FormKeys.SIG_ADMIN, 0.395f, 0.692f, 0.615f, 0.742f, fallbackKey = "", strokePt = 1.3f)
        ctx.drawText(penerimaJaminan, 0.505f, 0.758f, 7.6f, 0.28f, bold = true, align = Paint.Align.CENTER)

        ctx.drawRoleSignatureBox(FormKeys.SIG_KACAB, 0.695f, 0.692f, 0.920f, 0.742f, fallbackKey = "", strokePt = 1.3f)
        ctx.drawText(ctx.upper(FormKeys.MENGETAHUI_NAMA), 0.810f, 0.758f, 7.6f, 0.27f, bold = true, align = Paint.Align.CENTER)
    }
}
