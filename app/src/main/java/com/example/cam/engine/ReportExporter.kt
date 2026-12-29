package com.example.cam.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.cam.data.local.PhotoRecordEntity
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.IndonesianTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object ReportExporter {

    private val NAVY = Color.parseColor("#0D2137")
    private val ORANGE = Color.parseColor("#F26522")
    private val SLATE = Color.parseColor("#475569")
    private val LIGHT_BG = Color.parseColor("#F4F7FB")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val EMERALD = Color.parseColor("#059669")
    private val AMBER = Color.parseColor("#D97706")

    suspend fun exportCsv(
        context: Context,
        records: List<PhotoRecordEntity>,
        titleSuffix: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = IndonesianTimeFormatter.formatTimeFileSafe(System.currentTimeMillis())
        val file = File(dir, "Laporan_Kopnuspos_${titleSuffix}_$stamp.csv")

        val sb = StringBuilder()
        // UTF-8 BOM so Excel opens Indonesian characters cleanly
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "No",
                "Tanggal",
                "Waktu",
                "Nama Pegawai",
                "NIP",
                "Cabang",
                "Kegiatan",
                "Nama Nasabah",
                "Status Kunjungan",
                "Catatan Kunjungan",
                "Latitude",
                "Longitude",
                "Akurasi (m)",
                "Alamat Lengkap",
                "Geofence",
                "Status GPS",
                "Skor GPS",
                "Kode Verifikasi",
            ).joinToString(","),
        )

        records.forEachIndexed { idx, r ->
            val row = listOf(
                (idx + 1).toString(),
                IndonesianTimeFormatter.formatShortDate(r.timestampMillis),
                IndonesianTimeFormatter.formatTime(r.timestampMillis, showSeconds = true),
                r.employeeName,
                r.employeeNip,
                r.branchName,
                r.activityNote,
                r.customerName,
                r.visitStatus,
                r.visitNote,
                r.latitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty(),
                r.longitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty(),
                r.accuracyMeters?.toInt()?.toString().orEmpty(),
                r.fullAddress.ifBlank { if (r.addressPending) "Menunggu sinyal internet" else "" },
                r.geofenceStatus,
                r.securityLevel,
                r.trustScore.toString(),
                r.verificationCode,
            ).joinToString(",") { csvEscape(it) }
            sb.appendLine(row)
        }

        FileOutputStream(file).use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
        file
    }

    suspend fun exportPdf(
        context: Context,
        records: List<PhotoRecordEntity>,
        profile: EmployeeProfile,
        scopeTitle: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = IndonesianTimeFormatter.formatTimeFileSafe(System.currentTimeMillis())
        val file = File(dir, "Laporan_Kopnuspos_${stamp}.pdf")

        // A4 at 72 dpi
        val pageW = 595
        val pageH = 842
        val margin = 28f
        val contentW = pageW - margin * 2f

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        var y = drawPdfHeader(canvas, pageW.toFloat(), margin, profile, scopeTitle, records.size)

        val cardH = 112f
        val gap = 10f

        records.forEachIndexed { idx, rec ->
            if (y + cardH > pageH - 36f) {
                drawPdfFooter(canvas, pageW.toFloat(), pageH.toFloat(), pageNum)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                y = drawCompactContinuationHeader(canvas, pageW.toFloat(), margin, scopeTitle)
            }

            drawRecordCard(context, canvas, margin, y, contentW, cardH, idx + 1, rec)
            y += cardH + gap
        }

        drawPdfFooter(canvas, pageW.toFloat(), pageH.toFloat(), pageNum)
        pdf.finishPage(page)

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        file
    }

    fun shareReportFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Kirim Laporan Kopnuspos"))
    }

    private fun drawPdfHeader(
        canvas: Canvas,
        pageW: Float,
        margin: Float,
        profile: EmployeeProfile,
        scopeTitle: String,
        totalCount: Int,
    ): Float {
        canvas.drawRect(0f, 0f, pageW, 88f, Paint().apply { color = NAVY })
        canvas.drawRect(0f, 88f, pageW, 93f, Paint().apply { color = ORANGE })

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE6F1")
            textSize = 10f
        }
        canvas.drawText("LAPORAN KUNJUNGAN & ABSENSI KOPNUSPOS", margin, 36f, titlePaint)
        canvas.drawText(
            "$scopeTitle  •  Dicetak ${IndonesianTimeFormatter.formatDate(System.currentTimeMillis())} ${
                IndonesianTimeFormatter.formatTime(System.currentTimeMillis(), showSeconds = false)
            }",
            margin,
            54f,
            subPaint,
        )
        val empLine = listOfNotNull(
            profile.displayName.takeIf { profile.hasValidName },
            profile.nip.takeIf { it.isNotBlank() }?.let { "NIP $it" },
            profile.branch.takeIf { it.isNotBlank() },
            "$totalCount foto",
        ).joinToString("  •  ")
        canvas.drawText(empLine, margin, 72f, Paint(subPaint).apply { color = Color.parseColor("#FFE4D6") })
        return 108f
    }

    private fun drawCompactContinuationHeader(
        canvas: Canvas,
        pageW: Float,
        margin: Float,
        scopeTitle: String,
    ): Float {
        canvas.drawRect(0f, 0f, pageW, 34f, Paint().apply { color = NAVY })
        canvas.drawRect(0f, 34f, pageW, 37f, Paint().apply { color = ORANGE })
        canvas.drawText(
            "KOPNUSPOS • $scopeTitle (Lanjutan)",
            margin,
            22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
        )
        return 50f
    }

    private fun drawRecordCard(
        context: Context,
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        index: Int,
        rec: PhotoRecordEntity,
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIGHT_BG })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            },
        )

        // Thumbnail
        val thumbSize = h - 14f
        val thumbRect = RectF(x + 7f, y + 7f, x + 7f + thumbSize * 0.78f, y + h - 7f)
        val thumbBmp = loadThumbnail(context, rec.mediaUri, 140)
        if (thumbBmp != null) {
            canvas.drawBitmap(thumbBmp, null, thumbRect, Paint(Paint.FILTER_BITMAP_FLAG))
            thumbBmp.recycle()
        } else {
            canvas.drawRect(thumbRect, Paint().apply { color = NAVY })
        }

        val tx = thumbRect.right + 12f
        val maxTextW = (rect.right - tx - 10f).toInt().coerceAtLeast(80)

        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8.2f
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 7.6f
            typeface = Typeface.MONOSPACE
        }

        var ty = y + 18f
        canvas.drawText(
            "#$index  ${rec.activityNote} — ${rec.employeeName}",
            tx,
            ty,
            boldPaint,
        )
        ty += 12f
        canvas.drawText(
            "${IndonesianTimeFormatter.formatDate(rec.timestampMillis)}  |  ${
                IndonesianTimeFormatter.formatTime(rec.timestampMillis, showSeconds = true)
            }",
            tx,
            ty,
            Paint(bodyPaint).apply { color = ORANGE; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) },
        )
        ty += 12f

        val visitSummary = buildList {
            if (rec.customerName.isNotBlank()) add("Nasabah: ${rec.customerName}")
            if (rec.visitStatus.isNotBlank()) add("Status: ${rec.visitStatus}")
            if (rec.visitNote.isNotBlank()) add(rec.visitNote)
        }.joinToString(" • ")
        if (visitSummary.isNotBlank()) {
            val vl = buildLayout(visitSummary, TextPaint(bodyPaint).apply { color = NAVY }, maxTextW, 1)
            canvas.save()
            canvas.translate(tx, ty - 7f)
            vl.draw(canvas)
            canvas.restore()
            ty += 13f
        }

        val gpsText = if (rec.latitude != null && rec.longitude != null) {
            String.format(Locale.US, "GPS: %.6f, %.6f  (±%dm)", rec.latitude, rec.longitude, rec.accuracyMeters?.toInt() ?: 0)
        } else {
            "GPS: Tidak tersedia"
        }
        canvas.drawText(gpsText, tx, ty, monoPaint)
        ty += 5f

        val addr = rec.fullAddress.ifBlank {
            if (rec.addressPending) "Menunggu koneksi internet untuk memuat alamat…" else "—"
        }
        val addrLayout = buildLayout(addr, bodyPaint, maxTextW, 2)
        canvas.save()
        canvas.translate(tx, ty)
        addrLayout.draw(canvas)
        canvas.restore()

        // Bottom badges row
        val footY = y + h - 10f
        val statusColor = when {
            rec.geofenceInside == true -> EMERALD
            rec.geofenceInside == false -> AMBER
            else -> EMERALD
        }
        val bottomLeft = buildList {
            if (rec.geofenceStatus.isNotBlank()) add(rec.geofenceStatus)
            add("${rec.securityLevel} (${rec.trustScore})")
            if (rec.verificationCode.isNotBlank()) add(rec.verificationCode)
        }.joinToString("  •  ")
        canvas.drawText(
            bottomLeft,
            tx,
            footY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = statusColor
                textSize = 7.4f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            },
        )
    }

    private fun drawPdfFooter(canvas: Canvas, pageW: Float, pageH: Float, pageNum: Int) {
        canvas.drawText(
            "Dokumen otomatis Kopnuspos Cam • Halaman $pageNum",
            28f,
            pageH - 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SLATE
                textSize = 7.5f
            },
        )
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Int, maxLines: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .build()
    }

    private fun loadThumbnail(context: Context, uriString: String, maxSize: Int): Bitmap? {
        return runCatching {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSize * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
