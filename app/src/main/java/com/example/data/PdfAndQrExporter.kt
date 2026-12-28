package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.LoanCalculator
import com.example.domain.SimulationResult
import com.example.form.util.SignatureSizeHelper
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfAndQrExporter {

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points (72 dpi)
    private const val MARGIN = 32f

    fun generateQrBitmap(payload: String, sizePx: Int = 360): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    /**
     * Generates a crisp vector A4 PDF using Android's native PdfDocument so text stays
     * selectable/sharp and elements dynamically flow without overlapping.
     */
    fun generateReportPdf(
        context: Context,
        result: SimulationResult,
        aoPhone: String,
        signaturePath: String,
        signatureSizeLevel: Int = SignatureSizeHelper.DEFAULT_LEVEL
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = result.customerName
            .ifBlank { "nasabah" }
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "nasabah" }
        val pdfFile = File(dir, "simulasi_${safeName}_${System.currentTimeMillis() % 100000}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        drawReportPage(context, canvas, result, aoPhone, signaturePath, signatureSizeLevel)
        doc.finishPage(page)

        FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
        doc.close()
        return pdfFile
    }

    private fun drawReportPage(
        context: Context,
        canvas: Canvas,
        result: SimulationResult,
        aoPhone: String,
        signaturePath: String,
        signatureSizeLevel: Int = SignatureSizeHelper.DEFAULT_LEVEL
    ) {
        val navy = Color.rgb(16, 43, 88)
        val orange = Color.rgb(244, 119, 18)
        val ink = Color.rgb(20, 30, 48)
        val muted = Color.rgb(90, 102, 120)
        val zebraBg = Color.rgb(241, 245, 252)
        val sectionBg = Color.rgb(225, 234, 248)
        val borderColor = Color.rgb(190, 202, 220)

        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRect(MARGIN - 10f, MARGIN - 10f, PAGE_WIDTH - MARGIN + 10f, PAGE_HEIGHT - MARGIN + 10f, borderPaint)

        // Header logo + title + date
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_kopnuspos)
        var y = MARGIN + 4f
        if (logoBitmap != null) {
            val targetH = 28f
            val targetW = (logoBitmap.width.toFloat() / logoBitmap.height.toFloat()) * targetH
            val cappedW = minOf(targetW, 210f)
            val finalH = cappedW / (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            canvas.drawBitmap(logoBitmap, null, RectF(MARGIN, y, MARGIN + cappedW, y + finalH), null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("SIMULASI KREDIT PENSIUNAN", PAGE_WIDTH - MARGIN, y + 12f, titlePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(LoanCalculator.formatDateDisplay(result.printDateIso).uppercase(Locale.forLanguageTag("id-ID")), PAGE_WIDTH - MARGIN, y + 25f, datePaint)

        y += 38f
        val accentPaint = Paint().apply {
            color = orange
            strokeWidth = 2.4f
        }
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, accentPaint)
        y += 14f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldLabelPaint = Paint(labelPaint).apply {
            color = navy
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val moneyPaint = Paint(valuePaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val fillPaint = Paint().apply { style = Paint.Style.FILL }
        val linePaint = Paint().apply {
            color = borderColor
            strokeWidth = 0.6f
        }

        val colColon = MARGIN + 205f
        val colValue = MARGIN + 216f
        val rowHeight = 16.5f

        fun drawRow(label: String, value: String, isMoney: Boolean = false, bold: Boolean = false, shaded: Boolean = false) {
            if (shaded) {
                fillPaint.color = zebraBg
                canvas.drawRect(MARGIN, y - 11f, PAGE_WIDTH - MARGIN, y + 5.5f, fillPaint)
            }
            val lp = if (bold) boldLabelPaint else labelPaint
            val vp = if (bold) valuePaint else labelPaint
            val upperLabel = label.uppercase(Locale.forLanguageTag("id-ID"))
            val upperValue = value.uppercase(Locale.forLanguageTag("id-ID"))
            canvas.drawText(upperLabel, MARGIN + 6f, y, lp)
            canvas.drawText(":", colColon, y, lp)
            if (isMoney) {
                val mp = if (bold) moneyPaint else Paint(moneyPaint).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(upperValue, PAGE_WIDTH - MARGIN - 6f, y, mp)
            } else {
                canvas.drawText(upperValue, colValue, y, vp)
            }
            y += rowHeight
        }

        fun drawSectionHeader(title: String) {
            y += 4f
            fillPaint.color = sectionBg
            canvas.drawRect(MARGIN, y - 12f, PAGE_WIDTH - MARGIN, y + 6f, fillPaint)
            canvas.drawText(title.uppercase(Locale.forLanguageTag("id-ID")), MARGIN + 6f, y, boldLabelPaint)
            y += rowHeight + 2f
        }

        val jenisText = buildString {
            append(result.pensionType.label)
            if (result.isPlatinumPlus) append(" (Platinum Plus)")
        }

        drawRow("Kode / Nama Petugas", result.officerName.ifBlank { "-" }, shaded = true)
        drawRow("Nama Pensiunan", result.customerName.ifBlank { "-" }, bold = true)
        drawRow("Nopen", result.nopen.ifBlank { "-" }, shaded = true)
        drawRow("Kantor Bayar", result.office.ifBlank { "-" })
        drawRow("Jenis Pensiun", jenisText, shaded = true)
        drawRow("Usia", result.ageText)
        drawRow("Gaji Bersih", "Rp ${LoanCalculator.formatRupiah(result.salary)}", isMoney = true, shaded = true)
        drawRow("Plafond Pinjaman", "Rp ${LoanCalculator.formatRupiah(result.plafond)}", isMoney = true, bold = true)
        drawRow("Jangka Waktu", "${result.tenorMonths} bulan (${LoanCalculator.formatRate(result.interestRatePercent)}% / bln flat)", shaded = true)

        drawSectionHeader("Potongan Biaya")
        val blockLabel = if (result.blockAmount == null) "Rp 0 (dikosongkan)" else "Rp ${LoanCalculator.formatRupiah(result.blockAmount)}"
        drawRow("Blokir 3× Angsuran", blockLabel, isMoney = true)
        drawRow("Take Over", "Rp ${LoanCalculator.formatRupiah(result.takeover)}", isMoney = true, shaded = true)
        drawRow("Asuransi (${LoanCalculator.formatRate(result.insuranceRatePercent)}%)", "Rp ${LoanCalculator.formatRupiah(result.insuranceAmount)}", isMoney = true)
        drawRow("Administrasi (${LoanCalculator.formatAdminRate(result.adminRatePercent)}%)", "Rp ${LoanCalculator.formatRupiah(result.adminAmount)}", isMoney = true, shaded = true)
        drawRow("Materai", "Rp ${LoanCalculator.formatRupiah(result.stampAmount)}", isMoney = true)

        // Total deductions bar
        y += 2f
        linePaint.color = navy
        linePaint.strokeWidth = 1.2f
        canvas.drawLine(MARGIN, y - 12f, PAGE_WIDTH - MARGIN, y - 12f, linePaint)
        drawRow("Total Potongan", "Rp ${LoanCalculator.formatRupiah(result.totalDeductions)}", isMoney = true, bold = true, shaded = true)
        canvas.drawLine(MARGIN, y - 11f, PAGE_WIDTH - MARGIN, y - 11f, linePaint)

        y += 6f
        // Highlighted Net Disbursement box
        fillPaint.color = Color.rgb(255, 241, 229)
        canvas.drawRoundRect(MARGIN, y - 13f, PAGE_WIDTH - MARGIN, y + 40f, 6f, 6f, fillPaint)
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = orange
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(MARGIN, y - 13f, PAGE_WIDTH - MARGIN, y + 40f, 6f, 6f, boxStroke)

        val netLabelPaint = Paint(boldLabelPaint).apply { color = Color.rgb(157, 66, 11); textSize = 10.5f }
        val netValPaint = Paint(moneyPaint).apply { color = Color.rgb(157, 66, 11); textSize = 11f }
        canvas.drawText("TERIMA BERSIH", MARGIN + 8f, y + 1f, netLabelPaint)
        canvas.drawText("RP ${LoanCalculator.formatRupiah(result.netDisbursement)}", PAGE_WIDTH - MARGIN - 8f, y + 1f, netValPaint)
        y += 17f
        drawRow("Angsuran / Bulan", "Rp ${LoanCalculator.formatRupiah(result.installment)}", isMoney = true, bold = true)
        drawRow("Sisa Gaji", "Rp ${LoanCalculator.formatRupiah(result.remainingSalary)}", isMoney = true, bold = true)
        y += 12f

        // Notes Box
        val notesTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val notesBody = ("KETERANGAN:\n" + LoanCalculator.REPORT_NOTES.joinToString("\n")).uppercase(Locale.forLanguageTag("id-ID"))
        val notesWidth = (PAGE_WIDTH - MARGIN * 2 - 16f).toInt()
        val notesLayout = StaticLayout.Builder.obtain(notesBody, 0, notesBody.length, notesTextPaint, notesWidth)
            .setLineSpacing(2.2f, 1f)
            .build()

        val notesBoxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + notesLayout.height + 16f)
        fillPaint.color = Color.rgb(250, 251, 253)
        canvas.drawRect(notesBoxRect, fillPaint)
        val notesBorder = Paint().apply {
            color = navy
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRect(notesBoxRect, notesBorder)
        canvas.save()
        canvas.translate(MARGIN + 8f, y + 8f)
        notesLayout.draw(canvas)
        canvas.restore()
        y = notesBoxRect.bottom + 24f

        // Signatures row
        val leftCenter = MARGIN + (PAGE_WIDTH - MARGIN * 2) * 0.25f
        val rightCenter = MARGIN + (PAGE_WIDTH - MARGIN * 2) * 0.75f
        val signHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val signNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isUnderlineText = true
        }
        val signSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("NASABAH / DEBITUR", leftCenter, y, signHeadingPaint)
        canvas.drawText("PETUGAS / KREDITUR", rightCenter, y, signHeadingPaint)

        // Draw AO signature bitmap if available (scaled by user's signatureSizeLevel)
        var extraSigSpace = 0f
        if (signaturePath.isNotBlank() && File(signaturePath).exists()) {
            val sigBitmap = BitmapFactory.decodeFile(signaturePath)
            if (sigBitmap != null) {
                val sizeScale = SignatureSizeHelper.levelToScale(signatureSizeLevel)
                val maxW = (110f * sizeScale).coerceAtMost(210f)
                val maxH = (38f * sizeScale).coerceAtMost(84f)
                val scale = minOf(maxW / sigBitmap.width, maxH / sigBitmap.height)
                val dw = sigBitmap.width * scale
                val dh = sigBitmap.height * scale
                val slotTop = y + 6f
                val defaultSlotH = 44f
                val topY = if (dh <= defaultSlotH) {
                    slotTop + (defaultSlotH - dh) / 2f
                } else {
                    extraSigSpace = (dh - defaultSlotH).coerceAtMost(38f)
                    slotTop
                }
                canvas.drawBitmap(
                    sigBitmap,
                    null,
                    RectF(rightCenter - dw / 2f, topY, rightCenter + dw / 2f, topY + dh),
                    null
                )
            }
        }

        val nameY = y + 58f + extraSigSpace
        canvas.drawText(result.customerName.ifBlank { "(.............................)" }.uppercase(Locale.forLanguageTag("id-ID")), leftCenter, nameY, signNamePaint)
        canvas.drawText(result.officerName.ifBlank { "(.............................)" }.uppercase(Locale.forLanguageTag("id-ID")), rightCenter, nameY, signNamePaint)
        canvas.drawText("HP: ${result.phone.ifBlank { "-" }.uppercase(Locale.forLanguageTag("id-ID"))}", leftCenter, nameY + 13f, signSubPaint)
        canvas.drawText("HP: ${aoPhone.ifBlank { "-" }.uppercase(Locale.forLanguageTag("id-ID"))}", rightCenter, nameY + 13f, signSubPaint)

        // QR Reference Section anchored safely below signatures
        val qrSize = 72f
        val qrTop = minOf(nameY + 26f, PAGE_HEIGHT - MARGIN - qrSize - 18f)
        val qrBitmap = generateQrBitmap(LoanCalculator.buildQrPayload(result), 240)
        canvas.drawBitmap(
            qrBitmap,
            Rect(0, 0, qrBitmap.width, qrBitmap.height),
            RectF(MARGIN + 6f, qrTop, MARGIN + 6f + qrSize, qrTop + qrSize),
            null
        )
        val qrTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText("REFERENSI SIMULASI LOKAL — BUKAN VERIFIKASI ONLINE.", MARGIN + qrSize + 16f, qrTop + 28f, qrTextPaint)
        canvas.drawText("KOPNUS CREDIT ASSISTANT • DIBUAT OLEH CENDRA GUNAWAN (AO MUARA BUNGO)", MARGIN + qrSize + 16f, qrTop + 41f, qrTextPaint)
    }

    fun savePdfToDownloads(context: Context, sourcePdf: File): Result<String> {
        return runCatching {
            val fileName = sourcePdf.name
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Kopnuspos")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Tidak dapat membuat file di folder Download.")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    sourcePdf.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Gagal menulis PDF.")
                "Download/Kopnuspos/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Kopnuspos").apply { mkdirs() }
                val dest = File(dir, fileName)
                sourcePdf.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
        }
    }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Laporan PDF"))
    }

    fun shareToWhatsApp(context: Context, message: String) {
        val waIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        }
        runCatching {
            context.startActivity(waIntent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Bagikan Simulasi"))
        }
    }

    fun generateRecoveryCardBitmap(username: String, recoveryCode: String): Bitmap {
        val w = 1200
        val h = 750
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val navyPaint = Paint().apply { color = Color.rgb(16, 43, 88) }
        val orangePaint = Paint().apply { color = Color.rgb(244, 119, 18) }
        canvas.drawRect(0f, 0f, w.toFloat(), 160f, navyPaint)
        canvas.drawRect(0f, 160f, w.toFloat(), 176f, orangePaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("KOPNUSPOS | PEMULIHAN AO", 48f, 100f, headerPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 43, 88)
            textSize = 34f
        }
        canvas.drawText("Username: $username", 48f, 255f, bodyPaint)
        canvas.drawText("Kode pemulihan (rahasia):", 48f, 340f, bodyPaint)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 43, 88)
            textSize = 50f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(recoveryCode.take(16), 48f, 430f, codePaint)
        canvas.drawText(recoveryCode.drop(16), 48f, 495f, codePaint)

        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 102, 120)
            textSize = 28f
        }
        canvas.drawText("Simpan kartu ini di tempat aman. Jangan bagikan kode ini.", 48f, 620f, hintPaint)
        return bmp
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Kopnuspos")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Gagal membuat gambar di Galeri.")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Gagal menyimpan gambar.")
                "Pictures/Kopnuspos/$fileName"
            } else {
                val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                val dest = File(dir, fileName)
                FileOutputStream(dest).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                dest.absolutePath
            }
        }
    }
}
