package com.example.form.pdf

import android.graphics.Paint
import com.example.form.model.ExtraFormKeys
import com.example.form.model.FormKeys
import com.example.form.util.IndoFormat

/**
 * Calibrated PDF stamping routines for the 4 additional Kopnuspos forms:
 * - Beda Identitas (FO-PDL-004, Rev. 01 — 1 page A4 Portrait)
 * - SKG / Surat Keterangan Gaji (1 page Letter Portrait)
 * - SPK / Surat Pernyataan Kesehatan (FO-ASR-001, Rev. 02 — 3 pages A4 Portrait)
 * - Penghasilan Tambahan (FO-BIS-PDV-003, Rev. 00 — 1 page Letter Portrait)
 */
object FormDrawersExtra {

    // ─────────────────────────────────────────────────────────────────────
    // 1. SURAT PERNYATAAN PERBEDAAN IDENTITAS (FO-PDL-004, Rev. 01)
    // ─────────────────────────────────────────────────────────────────────
    fun drawBedaIdentitas(ctx: PdfDrawContext) {
        val k = FormKeys
        val e = ExtraFormKeys

        // Header identity block
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.2850f, 0.1127f, sizePt = 8.4f, maxWidthN = 0.64f, bold = true)
        ctx.drawText(ctx.get(k.NIK), 0.2850f, 0.1280f, sizePt = 8.2f, maxWidthN = 0.64f)
        ctx.drawText(ctx.ttlCombined(), 0.285f, 0.145f, sizePt = 8.2f, maxWidthN = 0.64f)
        val jkText = when (ctx.get(k.JENIS_KELAMIN).uppercase()) {
            "P" -> "Perempuan"
            "L" -> "Laki-laki"
            else -> ctx.get(k.JENIS_KELAMIN)
        }
        ctx.drawText(jkText, 0.285f, 0.161f, sizePt = 8.2f, maxWidthN = 0.64f)
        ctx.drawText(ctx.get(k.PEKERJAAN), 0.285f, 0.177f, sizePt = 8.2f, maxWidthN = 0.64f)
        ctx.drawWrapped(
            text = ctx.fullAlamatKtp(),
            nx = 0.285f,
            ny = 0.193f,
            maxWidthN = 0.64f,
            lineHeightN = 0.015f,
            maxLines = 2,
            sizePt = 7.8f
        )

        // Comparison Table — exact measured grid bounds from assets/forms/beda_identitas.pdf
        // Columns: Nama [0.2004..0.3480], TTL [0.3480..0.4923], TTD [0.4923..0.6254],
        //          Alamat [0.6254..0.8343], Keterangan [0.8343..0.9319]
        val rowBounds = listOf(
            Triple("KTP", 0.2791f, 0.3156f),
            Triple("KK", 0.3156f, 0.3492f),
            Triple("SK", 0.3492f, 0.3823f),
            Triple("KARIP", 0.3823f, 0.4148f),
            Triple("SLIP", 0.4148f, 0.4501f),
            Triple("APLIKASI", 0.4501f, 0.4832f),
            Triple("IBU", 0.4832f, 0.5157f)
        )
        val selectedDocs = ctx.get(e.BEDA_ID_DOCS)
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        rowBounds.forEach { (doc, topN, bottomN) ->
            val nama = ctx.get(e.bedaNama(doc))
            val ttl = ctx.get(e.bedaTtl(doc))
            val ttd = ctx.get(e.bedaTtd(doc))
            val alamat = ctx.get(e.bedaAlamat(doc))
            val ket = ctx.get(e.bedaKet(doc))
            if (doc in selectedDocs || listOf(nama, ttl, ttd, alamat, ket).any { it.isNotBlank() }) {
                ctx.drawWrappedInBox(
                    text = nama,
                    leftN = 0.2004f,
                    topN = topN,
                    rightN = 0.3480f,
                    bottomN = bottomN,
                    padXN = 0.006f,
                    padYN = 0.0025f,
                    maxLines = 2,
                    sizePt = 6.8f
                )
                ctx.drawWrappedInBox(
                    text = ttl,
                    leftN = 0.3480f,
                    topN = topN,
                    rightN = 0.4923f,
                    bottomN = bottomN,
                    padXN = 0.006f,
                    padYN = 0.0025f,
                    maxLines = 2,
                    sizePt = 6.8f
                )
                if (ttd.isNotBlank()) {
                    ctx.drawWrappedInBox(
                        text = ttd,
                        leftN = 0.4923f,
                        topN = topN,
                        rightN = 0.6254f,
                        bottomN = bottomN,
                        padXN = 0.006f,
                        padYN = 0.0025f,
                        maxLines = 2,
                        sizePt = 6.8f
                    )
                } else {
                    ctx.drawSignatureBox(
                        k.SIG_NASABAH,
                        leftN = 0.502f,
                        topN = topN + 0.003f,
                        rightN = 0.615f,
                        bottomN = bottomN - 0.003f,
                        strokePt = 0.9f
                    )
                }
                ctx.drawWrappedInBox(
                    text = alamat,
                    leftN = 0.6254f,
                    topN = topN,
                    rightN = 0.8343f,
                    bottomN = bottomN,
                    padXN = 0.006f,
                    padYN = 0.0025f,
                    maxLines = 3,
                    sizePt = 6.5f,
                    minSizePt = 3.5f
                )
                ctx.drawWrappedInBox(
                    text = ket,
                    leftN = 0.8343f,
                    topN = topN,
                    rightN = 0.9319f,
                    bottomN = bottomN,
                    padXN = 0.005f,
                    padYN = 0.0025f,
                    maxLines = 2,
                    sizePt = 6.4f
                )
            }
        }

        // "Yang benar" confirmation block
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.4780f, 0.5586f, sizePt = 8.0f, maxWidthN = 0.45f, bold = true)
        ctx.drawText(ctx.ttlCombined(), 0.4780f, 0.5743f, sizePt = 8.0f, maxWidthN = 0.45f)
        ctx.drawText(
            ctx.get(e.BEDA_ID_BENAR_STATUS).ifBlank { ctx.get(k.STATUS_KAWIN) },
            0.4780f, 0.5893f, sizePt = 8.0f, maxWidthN = 0.45f
        )
        ctx.drawText(
            ctx.get(e.BEDA_ID_BENAR_PEKERJAAN).ifBlank { ctx.get(k.PEKERJAAN) },
            0.4780f, 0.6053f, sizePt = 8.0f, maxWidthN = 0.45f
        )
        ctx.drawText(ctx.fullAlamatKtp(), 0.4780f, 0.6203f, sizePt = 7.4f, maxWidthN = 0.45f)

        // Point 6: Tanda Tangan di Pernyataan / Perjanjian Kredit
        val (_, bm, by) = IndoFormat.splitDate(ctx.get(k.TGL_SURAT))
        val bulanTahun = listOf(IndoFormat.monthNameIndo(bm).uppercase(), by).filter { it.isNotBlank() }.joinToString(" ")
        ctx.drawText(ctx.get(e.BEDA_ID_TTD_NAMA).ifBlank { ctx.upper(k.NAMA_LENGKAP) }, 0.155f, 0.654f, sizePt = 7.8f, maxWidthN = 0.72f)
        ctx.drawText(ctx.get(e.BEDA_ID_TTD_NOMOR), 0.160f, 0.669f, sizePt = 7.8f, maxWidthN = 0.29f)
        ctx.drawText(ctx.get(e.BEDA_ID_TTD_TGL).ifBlank { bulanTahun }, 0.525f, 0.669f, sizePt = 7.8f, maxWidthN = 0.35f)
        ctx.drawText(ctx.get(e.BEDA_ID_TTD_ATAS_NAMA), 0.175f, 0.684f, sizePt = 7.8f, maxWidthN = 0.27f)

        // Date
        ctx.drawText(ctx.get(k.KOTA_SURAT), 0.145f, 0.718f, sizePt = 7.8f, maxWidthN = 0.15f)
        ctx.drawText(ctx.get(k.TGL_SURAT), 0.135f, 0.734f, sizePt = 7.8f, maxWidthN = 0.16f)

        // Signatures (sesuai verifikasi admin: Kiri=Nasabah, Tengah/Mengetahui=Admin, Kanan/Menyetujui=Kacab)
        ctx.drawSignatureBox(k.SIG_NASABAH, 0.095f, 0.815f, 0.315f, 0.880f)
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.205f, 0.892f, sizePt = 7.6f, maxWidthN = 0.22f, bold = true, align = Paint.Align.CENTER)

        val adminNama = ctx.upper(k.DIPERIKSA_OLEH).ifBlank { ctx.upper(k.PETUGAS_NAMA) }
        ctx.drawRoleSignatureBox(k.SIG_ADMIN, 0.390f, 0.815f, 0.610f, 0.880f, fallbackKey = "")
        ctx.drawText(adminNama, 0.500f, 0.892f, sizePt = 7.6f, maxWidthN = 0.22f, bold = true, align = Paint.Align.CENTER)

        val kacab = ctx.upper(k.MENGETAHUI_NAMA)
        ctx.drawRoleSignatureBox(k.SIG_KACAB, 0.680f, 0.815f, 0.900f, 0.880f)
        ctx.drawText(kacab, 0.790f, 0.892f, sizePt = 7.6f, maxWidthN = 0.22f, bold = true, align = Paint.Align.CENTER)
    }

    // ─────────────────────────────────────────────────────────────────────
    // 2. SURAT KETERANGAN GAJI / SKG (tanpa display gaji)
    // ─────────────────────────────────────────────────────────────────────
    fun drawSkg(ctx: PdfDrawContext) {
        val k = FormKeys
        val e = ExtraFormKeys

        // Left identity column
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.310f, 0.172f, sizePt = 8.0f, maxWidthN = 0.18f, bold = true)
        ctx.drawText(ctx.get(k.NOPEN), 0.310f, 0.201f, sizePt = 8.0f, maxWidthN = 0.18f)
        ctx.drawText(ctx.ttlCombined(), 0.310f, 0.230f, sizePt = 7.6f, maxWidthN = 0.18f)

        // Right metadata column
        ctx.drawText(ctx.get(e.SKG_KODE_JENIS), 0.720f, 0.172f, sizePt = 8.0f, maxWidthN = 0.16f)
        ctx.drawText(ctx.get(e.SKG_KODE_JIWA), 0.720f, 0.201f, sizePt = 8.0f, maxWidthN = 0.16f)
        ctx.drawText(ctx.get(k.NO_SK_PENSIUN), 0.720f, 0.230f, sizePt = 7.6f, maxWidthN = 0.16f)
        ctx.drawText(ctx.get(e.SKG_TMT), 0.720f, 0.258f, sizePt = 8.0f, maxWidthN = 0.16f)

        // PENERIMAAN
        fun drawRp(amt: Long, ny: Float, bold: Boolean = false) {
            if (amt <= 0L) return
            ctx.drawText(IndoFormat.formatRupiah(amt), 0.448f, ny, sizePt = 8.2f, maxWidthN = 0.19f, bold = bold)
        }

        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_PENSIUN_POKOK)), 0.316f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_TUNJ_ISTRI)), 0.346f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_TUNJ_ANAK)), 0.376f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_TUNJ_BERAS)), 0.405f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_PEMBULATAN)), 0.434f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_TUNJ_PAJAK)), 0.464f)

        val jmlPlusPph = ExtraFormKeys.computeSkgJumlahPlusPph(ctx.payload)
        val kotor = ExtraFormKeys.computeSkgKotor(ctx.payload)
        drawRp(jmlPlusPph, 0.493f)
        drawRp(kotor, 0.522f, bold = true)

        // POTONGAN
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_ASKES)), 0.581f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_PPH21)), 0.610f)
        drawRp(IndoFormat.parseLongSafe(ctx.get(e.SKG_RAPEL_BERAS)), 0.640f)

        val totalPot = ExtraFormKeys.computeSkgPotongan(ctx.payload)
        val bersih = ExtraFormKeys.computeSkgBersih(ctx.payload)
        drawRp(totalPot, 0.669f, bold = true)
        drawRp(bersih, 0.698f, bold = true)

        // Kantor Pos Indonesia ...
        ctx.drawText(
            ctx.get(e.SKG_KANTOR_POS).ifBlank { ctx.get(k.KOTA_SURAT) },
            0.768f, 0.729f, sizePt = 8.0f, maxWidthN = 0.12f
        )

        // Replace hardcoded "Muara Bungo,      2025" cleanly with active city & date
        val kota = ctx.get(k.KOTA_SURAT).ifBlank { "Muara Bungo" }
        val tglLong = IndoFormat.formatDateLong(ctx.get(k.TGL_SURAT))
        ctx.eraseRect(0.115f, 0.774f, 0.435f, 0.799f)
        ctx.drawText("$kota, $tglLong", 0.118f, 0.792f, sizePt = 8.8f, maxWidthN = 0.32f)

        // Juru Bayar KPRK/KPC ...
        ctx.drawText(
            ctx.get(e.SKG_JURU_BAYAR).ifBlank { ctx.get(k.KOTA_SURAT) },
            0.270f, 0.892f, sizePt = 8.0f, maxWidthN = 0.16f
        )
    }

    // ─────────────────────────────────────────────────────────────────────
    // 3. SPK — SURAT PERNYATAAN KESEHATAN (FO-ASR-001, Rev. 02 — 3 pages)
    // ─────────────────────────────────────────────────────────────────────
    fun drawSpkPage1(ctx: PdfDrawContext) {
        val k = FormKeys
        val e = ExtraFormKeys

        // 1. Nama Lengkap
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.324f, 0.130f, sizePt = 8.4f, maxWidthN = 0.50f, bold = true)

        // 2. Jenis Kelamin (: L / P) — coret datar huruf yang tidak dipilih
        val jk = ctx.get(k.JENIS_KELAMIN).uppercase()
        if (jk == "P") {
            ctx.drawStrikeThrough(0.320f, 0.332f, 0.148f, label = "Coret L", strokePt = 1.2f)
        } else if (jk == "L") {
            ctx.drawStrikeThrough(0.346f, 0.360f, 0.148f, label = "Coret P", strokePt = 1.2f)
        }

        // 3. Tempat/Tanggal Lahir
        ctx.drawText(ctx.ttlCombined(), 0.324f, 0.174f, sizePt = 8.2f, maxWidthN = 0.50f)

        // 4. Tinggi / Berat / BMI (auto-calculated!)
        ctx.drawText(ctx.get(e.SPK_TINGGI), 0.362f, 0.194f, sizePt = 8.0f, maxWidthN = 0.068f, align = Paint.Align.CENTER)
        ctx.drawText(ctx.get(e.SPK_BERAT), 0.478f, 0.194f, sizePt = 8.0f, maxWidthN = 0.068f, align = Paint.Align.CENTER)
        val bmi = ExtraFormKeys.computeBmi(ctx.payload)
        ctx.drawText(bmi, 0.721f, 0.194f, sizePt = 8.0f, maxWidthN = 0.080f, bold = true, align = Paint.Align.CENTER)

        // 5. Status Pernikahan (Belum Menikah / Menikah / Janda / Duda / Cerai) — coret datar rapi di tengah huruf pilihan yang tidak dipilih
        val status = ctx.get(k.STATUS_KAWIN).trim().lowercase()
        val jPens = ctx.get(k.JENIS_PENSIUN).trim().lowercase()
        val isBelum = status.contains("belum") || status.contains("lajang") || status.contains("single")
        val isMenikah = !isBelum && (status.contains("menikah") || status.contains("kawin"))
        val isJanda = status.contains("janda") || (status.contains("cerai mati") && (jPens == "janda" || (jPens != "duda" && jk == "P")))
        val isDuda = status.contains("duda") || (status.contains("cerai mati") && (jPens == "duda" || (jPens != "janda" && jk == "L")))
        val isCerai = !isJanda && !isDuda && status.contains("cerai")
        if (isBelum || isMenikah || isJanda || isDuda || isCerai) {
            val statusY = 0.2148f
            if (!isBelum) {
                ctx.drawStrikeThrough(0.324f, 0.428f, statusY, label = "Coret Belum Menikah", strokePt = 1.2f)
            }
            if (!isMenikah) {
                ctx.drawStrikeThrough(0.445f, 0.502f, statusY, label = "Coret Menikah", strokePt = 1.2f)
            }
            if (!isJanda) {
                ctx.drawStrikeThrough(0.519f, 0.556f, statusY, label = "Coret Janda", strokePt = 1.2f)
            }
            if (!isDuda) {
                ctx.drawStrikeThrough(0.573f, 0.605f, statusY, label = "Coret Duda", strokePt = 1.2f)
            }
            if (!isCerai) {
                ctx.drawStrikeThrough(0.622f, 0.653f, statusY, label = "Coret Cerai", strokePt = 1.2f)
            }
        }

        // 6. Alamat (2 lines)
        ctx.drawWrapped(
            text = ctx.fullAlamatKtp(),
            nx = 0.324f,
            ny = 0.238f,
            maxWidthN = 0.50f,
            lineHeightN = 0.020f,
            maxLines = 2,
            sizePt = 7.8f
        )

        // 7. No. Telp Rumah/Hp
        val telp = listOf(ctx.get(k.TELP_RUMAH), ctx.get(k.NO_HP)).filter { it.isNotBlank() }.joinToString(" / ")
        ctx.drawText(telp, 0.324f, 0.282f, sizePt = 8.0f, maxWidthN = 0.50f)

        // 8. Pekerjaan — untuk formulir kredit pensiun ditulis "Pensiunan"
        val rawPek = ctx.get(k.PEKERJAAN)
        val spkPekerjaan = if (
            rawPek.isBlank() ||
            rawPek.equals("Pegawai Negeri", true) ||
            rawPek.equals("PNS", true) ||
            rawPek.equals("ABRI", true) ||
            rawPek.contains("Pensiun", true)
        ) {
            "Pensiunan"
        } else {
            rawPek
        }
        ctx.drawText(spkPekerjaan, 0.324f, 0.302f, sizePt = 8.0f, maxWidthN = 0.50f)

        // 9. No. Identitas (KTP / SIM / Paspor  No. ...) — coret datar dua pilihan yang tidak dipilih
        val jId = ctx.get(k.JENIS_IDENTITAS).uppercase()
        val isSim = jId == "SIM"
        val isPaspor = jId.contains("PASPOR")
        val isKtp = !isSim && !isPaspor
        if (!isKtp) {
            ctx.drawStrikeThrough(0.321f, 0.351f, 0.322f, label = "Coret KTP", strokePt = 1.2f)
        }
        if (!isSim) {
            ctx.drawStrikeThrough(0.365f, 0.394f, 0.322f, label = "Coret SIM", strokePt = 1.2f)
        }
        if (!isPaspor) {
            ctx.drawStrikeThrough(0.408f, 0.458f, 0.322f, label = "Coret Paspor", strokePt = 1.2f)
        }
        ctx.drawText(ctx.get(k.NIK), 0.530f, 0.326f, sizePt = 8.0f, maxWidthN = 0.22f, bold = true)

        // 10. Besar Kredit & Jangka Waktu
        val plafon = IndoFormat.parseLongSafe(ctx.get(k.PLAFON))
        if (plafon > 0L) {
            ctx.drawText(IndoFormat.formatRupiahPrefix(plafon), 0.324f, 0.346f, sizePt = 8.2f, maxWidthN = 0.50f, bold = true)
        }
        ctx.drawText(ctx.get(k.JANGKA_WAKTU), 0.362f, 0.366f, sizePt = 8.2f, maxWidthN = 0.068f, bold = true, align = Paint.Align.CENTER)

        // Table 1: Sehat / Tidak Sehat (vlines: SEHAT=0.544, TIDAK=0.606, URAIAN=0.644..0.924)
        val s1a = ctx.get(e.SPK_SEHAT_1A).ifBlank { "SEHAT" }
        ctx.drawCheck(0.544f, 0.466f, sizePt = 9.0f, active = s1a == "SEHAT")
        ctx.drawCheck(0.606f, 0.466f, sizePt = 9.0f, active = s1a != "SEHAT")
        ctx.drawText(ctx.get(e.SPK_SEHAT_1A_URAIAN), 0.644f, 0.468f, sizePt = 7.2f, maxWidthN = 0.28f)

        val s1b = ctx.get(e.SPK_SEHAT_1B).ifBlank { "SEHAT" }
        ctx.drawCheck(0.544f, 0.488f, sizePt = 9.0f, active = s1b == "SEHAT")
        ctx.drawCheck(0.606f, 0.488f, sizePt = 9.0f, active = s1b != "SEHAT")
        ctx.drawText(ctx.get(e.SPK_SEHAT_1B_URAIAN), 0.644f, 0.490f, sizePt = 7.2f, maxWidthN = 0.28f)

        // Table 2: Aktivitas / Wawancara (URAIAN spans 0.520..0.924)
        ctx.drawWrapped(ctx.get(e.SPK_KEGIATAN), 0.520f, 0.562f, maxWidthN = 0.402f, lineHeightN = 0.015f, maxLines = 2, sizePt = 7.2f)
        ctx.drawText(ctx.get(e.SPK_SOSIAL), 0.520f, 0.602f, sizePt = 7.2f, maxWidthN = 0.402f)
        ctx.drawWrapped(ctx.get(e.SPK_KOMUNIKASI), 0.520f, 0.634f, maxWidthN = 0.402f, lineHeightN = 0.015f, maxLines = 3, sizePt = 7.2f)

        // Table 3: Kebiasaan Q1–Q3
        drawSpkQuestionRow(ctx, 1, 0.760f, 0.752f, 2)
        drawSpkQuestionRow(ctx, 2, 0.804f, 0.796f, 2)
        drawSpkQuestionRow(ctx, 3, 0.859f, 0.844f, 3)
    }

    fun drawSpkPage2(ctx: PdfDrawContext) {
        drawSpkQuestionRow(ctx, 4, 0.101f, 0.078f, 3)
        drawSpkQuestionRow(ctx, 5, 0.178f, 0.162f, 2)
        drawSpkQuestionRow(ctx, 6, 0.320f, 0.232f, 8)
        drawSpkQuestionRow(ctx, 7, 0.484f, 0.450f, 4)
        drawSpkQuestionRow(ctx, 8, 0.571f, 0.556f, 2)
    }

    private fun drawSpkQuestionRow(
        ctx: PdfDrawContext,
        qNum: Int,
        checkNy: Float,
        textTopNy: Float,
        maxLines: Int
    ) {
        val ans = ctx.get(ExtraFormKeys.spkQ(qNum)).ifBlank { "TIDAK" }.uppercase()
        ctx.drawCheck(0.544f, checkNy, sizePt = 9.0f, active = ans == "YA")
        ctx.drawCheck(0.606f, checkNy, sizePt = 9.0f, active = ans != "YA")
        if (ans == "YA") {
            ctx.drawWrapped(
                text = ctx.get(ExtraFormKeys.spkQUraian(qNum)),
                nx = 0.644f,
                ny = textTopNy,
                maxWidthN = 0.280f,
                lineHeightN = 0.015f,
                maxLines = maxLines,
                sizePt = 7.0f
            )
        }
    }

    fun drawSpkPage3(ctx: PdfDrawContext) {
        val k = FormKeys
        val setuju = ctx.get(ExtraFormKeys.SPK_SETUJU) != "false"
        ctx.drawCheck(0.1064f, 0.6905f, sizePt = 8.5f, active = setuju)
        ctx.drawCheck(0.1064f, 0.7048f, sizePt = 8.5f, active = !setuju)

        // Erase "..........., .......... 20...." and write active city & long date
        val kota = ctx.get(k.KOTA_SURAT)
        val tglLong = IndoFormat.formatDateLong(ctx.get(k.TGL_SURAT))
        val dateStr = listOf(kota, tglLong).filter { it.isNotBlank() }.joinToString(", ")
        ctx.eraseRect(0.588f, 0.718f, 0.935f, 0.736f)
        ctx.drawText(dateStr, 0.760f, 0.730f, sizePt = 8.4f, maxWidthN = 0.34f, align = Paint.Align.CENTER)

        // Left: Disaksikan Wakil Pemegang Polis KOPNUSPOS (Kepala Cabang — sesuai verifikasi admin)
        val wakil = ctx.upper(k.MENGETAHUI_NAMA).ifBlank { ctx.upper(k.PETUGAS_NAMA) }
        ctx.drawRoleSignatureBox(k.SIG_KACAB, 0.115f, 0.774f, 0.313f, 0.822f)
        ctx.drawText(wakil, 0.214f, 0.829f, sizePt = 7.6f, maxWidthN = 0.205f, bold = true, align = Paint.Align.CENTER)

        // Center: Yang Membuat Pernyataan Calon Peserta (Nasabah)
        ctx.drawSignatureBox(k.SIG_NASABAH, 0.401f, 0.774f, 0.599f, 0.822f)
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.500f, 0.829f, sizePt = 7.6f, maxWidthN = 0.205f, bold = true, align = Paint.Align.CENTER)

        // Right: Ahli Waris (Nama & Hubungan)
        val awLabel = listOf(ctx.upper(k.NAMA_AHLI_WARIS), ctx.get(k.HUBUNGAN_AHLI_WARIS))
            .filter { it.isNotBlank() }
            .joinToString(" / ")
        ctx.drawText(awLabel, 0.785f, 0.829f, sizePt = 7.2f, maxWidthN = 0.205f, bold = true, align = Paint.Align.CENTER)
    }

    // ─────────────────────────────────────────────────────────────────────
    // 4. SURAT PERNYATAAN PENGHASILAN TAMBAHAN (FO-BIS-PDV-003, Rev. 00)
    // ─────────────────────────────────────────────────────────────────────
    fun drawPenghasilanTambahan(ctx: PdfDrawContext) {
        val k = FormKeys
        val e = ExtraFormKeys

        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.2480f, 0.1630f, sizePt = 8.4f, maxWidthN = 0.52f, bold = true)
        ctx.drawText(ctx.get(k.NIK), 0.248f, 0.194f, sizePt = 8.2f, maxWidthN = 0.52f)
        ctx.drawText(ctx.fullAlamatKtp(), 0.248f, 0.224f, sizePt = 7.8f, maxWidthN = 0.52f)

        val rowYs = listOf(0.3310f, 0.358f, 0.384f, 0.409f)
        var drawnNo = 1
        rowYs.forEachIndexed { idx, ny ->
            val i = idx + 1
            val sumber = ctx.get(e.ptSumber(i))
            val nom = IndoFormat.parseLongSafe(ctx.get(e.ptNominal(i)))
            if (sumber.isNotBlank() || nom > 0L) {
                ctx.drawText(drawnNo.toString(), 0.132f, ny, sizePt = 8.0f, maxWidthN = 0.03f, align = Paint.Align.CENTER)
                ctx.drawText(sumber, 0.166f, ny, sizePt = 8.0f, maxWidthN = 0.325f)
                if (nom > 0L) {
                    ctx.drawText(IndoFormat.formatRupiah(nom), 0.576f, ny, sizePt = 8.2f, maxWidthN = 0.145f)
                }
                val sat = ctx.get(e.ptSatuan(i)).ifBlank { "BULAN" }.uppercase()
                drawPtUnitStrike(ctx, ny, sat == "BULAN")
                drawnNo++
            }
        }

        val total = ExtraFormKeys.computePenghasilanTambahanTotal(ctx.payload)
        if (total > 0L) {
            ctx.drawText(IndoFormat.formatRupiah(total), 0.576f, 0.436f, sizePt = 8.4f, maxWidthN = 0.145f, bold = true)
            val totalIsBulan = ctx.get(e.PT_SATUAN_TOTAL).ifBlank { "BULAN" }.uppercase() == "BULAN"
            drawPtUnitStrike(ctx, 0.436f, totalIsBulan)
        }

        // Date
        ctx.drawText(ctx.kotaDanTanggalSurat(), 0.605f, 0.650f, sizePt = 8.0f, maxWidthN = 0.23f, align = Paint.Align.LEFT)

        // Signature
        ctx.drawSignatureBox(k.SIG_NASABAH, 0.610f, 0.710f, 0.820f, 0.785f)
        ctx.drawText(ctx.upper(k.NAMA_LENGKAP), 0.718f, 0.808f, sizePt = 7.8f, maxWidthN = 0.22f, bold = true, align = Paint.Align.CENTER)
    }

    /** Draw a crisp tiny line marking the active unit next to /(bulan/tahun)* without clipping text. */
    private fun drawPtUnitStrike(ctx: PdfDrawContext, ny: Float, isBulan: Boolean) {
        val label = if (isBulan) "/bln" else "/thn"
        ctx.drawText(label, 0.865f, ny, sizePt = 6.2f, maxWidthN = 0.055f, bold = true)
    }
}
