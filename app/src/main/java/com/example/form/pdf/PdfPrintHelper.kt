package com.example.form.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfPrintHelper {

    fun isPdfAllLandscape(pdfFile: File): Boolean = try {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return false
                var allLand = true
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        if (page.width <= page.height) allLand = false
                    }
                    if (!allLand) break
                }
                allLand
            }
        }
    } catch (_: Exception) {
        false
    }

    fun hasMixedOrientations(pdfFile: File): Boolean = try {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                var hasPortrait = false
                var hasLandscape = false
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        if (page.width > page.height) hasLandscape = true else hasPortrait = true
                    }
                    if (hasPortrait && hasLandscape) return true
                }
                false
            }
        }
    } catch (_: Exception) {
        false
    }

    private fun getPdfPageCount(pdfFile: File): Int = try {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }
    } catch (_: Exception) {
        PrintDocumentInfo.PAGE_COUNT_UNKNOWN
    }

    /**
     * Android PrintManager only accepts one MediaSize orientation per print job.
     * For mixed-orientation packets (portrait forms + landscape TTU), rotate landscape pages
     * onto full-bleed portrait A4 (header at left binding edge) so TTU prints 100% full A4
     * instead of shrinking into the top half of a portrait sheet.
     */
    suspend fun preparePrintPdf(
        context: Context,
        sourcePdf: File,
        forceLandscape: Boolean
    ): File = withContext(Dispatchers.IO) {
        if (forceLandscape || isPdfAllLandscape(sourcePdf) || !hasMixedOrientations(sourcePdf)) {
            return@withContext sourcePdf
        }
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(outDir, "${sourcePdf.nameWithoutExtension}_print_a4.pdf")
        try {
            val doc = PdfDocument()
            try {
                ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val pageW = 595
                        val pageH = 842
                        val maxDim = 2400f
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { src ->
                                val isLand = src.width > src.height
                                val scale = minOf(
                                    maxDim / src.width.toFloat(),
                                    maxDim / src.height.toFloat()
                                ).coerceAtLeast(1.5f)
                                val bmpW = (src.width * scale).toInt().coerceAtLeast(1)
                                val bmpH = (src.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                try {
                                    bmp.eraseColor(Color.WHITE)
                                    src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create()
                                    val page = doc.startPage(info)
                                    val canvas = page.canvas
                                    canvas.drawColor(Color.WHITE)
                                    if (isLand) {
                                        val fit = minOf(
                                            pageH.toFloat() / src.width.toFloat(),
                                            pageW.toFloat() / src.height.toFloat()
                                        )
                                        val dw = src.width * fit
                                        val dh = src.height * fit
                                        val left = (pageH - dw) / 2f
                                        val top = (pageW - dh) / 2f
                                        canvas.save()
                                        canvas.translate(0f, pageH.toFloat())
                                        canvas.rotate(-90f)
                                        canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), null)
                                        canvas.restore()
                                    } else {
                                        val fit = minOf(
                                            pageW.toFloat() / src.width.toFloat(),
                                            pageH.toFloat() / src.height.toFloat()
                                        )
                                        val dw = src.width * fit
                                        val dh = src.height * fit
                                        val left = (pageW - dw) / 2f
                                        val top = (pageH - dh) / 2f
                                        canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), null)
                                    }
                                    doc.finishPage(page)
                                } finally {
                                    bmp.recycle()
                                }
                            }
                        }
                    }
                }
                FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
                outFile
            } finally {
                doc.close()
            }
        } catch (_: Exception) {
            sourcePdf
        }
    }

    fun sanitizePdfName(raw: String, fallback: String = "SURAT_KOPNUS"): String =
        raw.trim()
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(56)
            .ifBlank { fallback }

    suspend fun extractFormPdf(
        context: Context,
        sourcePdf: File,
        pageIndices: List<Int>,
        outFileName: String
    ): File? = withContext(Dispatchers.IO) {
        if (pageIndices.isEmpty()) return@withContext null
        try {
            val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = sanitizePdfName(outFileName, "SURAT_KOPNUS")
            val outFile = File(outDir, "${safeName}.pdf")
            var writtenPages = 0
            ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val validIndices = pageIndices.filter { it in 0 until renderer.pageCount }
                    if (validIndices.isEmpty()) return@withContext null
                    val doc = PdfDocument()
                    try {
                        validIndices.forEachIndexed { outIdx, srcIdx ->
                            renderer.openPage(srcIdx).use { src ->
                                val isLand = src.width > src.height
                                val pageW = if (isLand) 842 else 595
                                val pageH = if (isLand) 595 else 842
                                val maxDim = 2400f
                                val scale = minOf(
                                    maxDim / src.width.toFloat(),
                                    maxDim / src.height.toFloat()
                                ).coerceAtLeast(1.5f)
                                val bmpW = (src.width * scale).toInt().coerceAtLeast(1)
                                val bmpH = (src.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                try {
                                    bmp.eraseColor(Color.WHITE)
                                    src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(pageW, pageH, outIdx + 1).create()
                                    val page = doc.startPage(info)
                                    page.canvas.drawColor(Color.WHITE)
                                    val fit = minOf(
                                        pageW.toFloat() / src.width.toFloat(),
                                        pageH.toFloat() / src.height.toFloat()
                                    )
                                    val dw = src.width * fit
                                    val dh = src.height * fit
                                    val left = (pageW - dw) / 2f
                                    val top = (pageH - dh) / 2f
                                    page.canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), null)
                                    doc.finishPage(page)
                                    writtenPages++
                                } finally {
                                    bmp.recycle()
                                }
                            }
                        }
                        if (writtenPages > 0) {
                            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
                        }
                    } finally {
                        doc.close()
                    }
                }
            }
            if (writtenPages > 0) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    fun extractSinglePagePdf(
        context: Context,
        sourcePdf: File,
        pageIndex: Int,
        outFileName: String
    ): File? = try {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = sanitizePdfName(outFileName, "TTU_LANDSCAPE")
        val outFile = File(outDir, "${safeName}.pdf")
        ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) return null
                renderer.openPage(pageIndex).use { src ->
                    val isLand = src.width > src.height
                    val pageW = if (isLand) 842 else 595
                    val pageH = if (isLand) 595 else 842
                    val maxDim = 2400f
                    val scale = minOf(maxDim / src.width.toFloat(), maxDim / src.height.toFloat()).coerceAtLeast(1.5f)
                    val bmpW = (src.width * scale).toInt().coerceAtLeast(1)
                    val bmpH = (src.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val doc = PdfDocument()
                    try {
                        bmp.eraseColor(Color.WHITE)
                        src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val info = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
                        val page = doc.startPage(info)
                        page.canvas.drawColor(Color.WHITE)
                        val fit = minOf(pageW.toFloat() / src.width.toFloat(), pageH.toFloat() / src.height.toFloat())
                        val dw = src.width * fit
                        val dh = src.height * fit
                        val left = (pageW - dw) / 2f
                        val top = (pageH - dh) / 2f
                        page.canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), null)
                        doc.finishPage(page)
                        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
                    } finally {
                        bmp.recycle()
                        doc.close()
                    }
                }
            }
        }
        outFile
    } catch (_: Exception) {
        null
    }

    fun printA4Pdf(
        context: Context,
        pdfFile: File,
        jobName: String,
        forceLandscape: Boolean = false
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val useLandscape = forceLandscape || isPdfAllLandscape(pdfFile)
        val pageCount = getPdfPageCount(pdfFile)
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (destination == null) {
                    callback.onWriteFailed("Tujuan cetak tidak tersedia.")
                    return
                }
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var len: Int
                            while (input.read(buf).also { len = it } > 0) {
                                if (cancellationSignal?.isCanceled == true) {
                                    callback.onWriteCancelled()
                                    return
                                }
                                output.write(buf, 0, len)
                            }
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Gagal mencetak PDF.")
                }
            }
        }

        val mediaSize = if (useLandscape) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, adapter, attrs)
    }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan Formulir PDF A4")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareLayoutBackup(
        context: Context,
        jsonContent: String,
        fileName: String = "kopnusform_posisi_backup.json"
    ) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val backupFile = File(dir, fileName)
        backupFile.writeText(jsonContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Cadangan Posisi Formulir KopnusForm")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan File Cadangan Posisi")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareApplicationsBackup(
        context: Context,
        jsonContent: String,
        fileName: String
    ) {
        val safeFileName = fileName
            .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
            .take(80)
            .ifBlank { "KopnusLaporan.json" }
            .let { if (it.endsWith(".json", ignoreCase = true)) it else "$it.json" }
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val backupFile = File(dir, safeFileName)
        backupFile.writeText(jsonContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "EXPORT LAPORAN KOPNUS CREDIT ASSISTANT")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan File Laporan (.json)")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
