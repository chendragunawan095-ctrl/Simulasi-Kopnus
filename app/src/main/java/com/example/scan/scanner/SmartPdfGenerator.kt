package com.example.scan.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin PDF 1.4 writer that embeds true JPEG (/Filter /DCTDecode) image streams
 * directly into PDF XObjects.
 *
 * Unlike Android's built-in PdfDocument (which often balloons bitmaps into multi-MB
 * Flate-compressed RGB streams), direct DCTDecode embedding keeps PDFs remarkably small
 * (often 80–280 KB per crisp A4 page) while retaining razor-sharp readability.
 */
object SmartPdfGenerator {

    data class PageImageData(
        val jpegBytes: ByteArray,
        val widthPx: Int,
        val heightPx: Int,
        val pageWidthPt: Float,
        val pageHeightPt: Float,
        val drawX: Float,
        val drawY: Float,
        val drawW: Float,
        val drawH: Float,
    )

    data class GeneratedPdfResult(
        val pdfFile: File,
        val pdfSizeBytes: Long,
        val pageCount: Int,
        val rawTotalBytes: Long,
    )

    /**
     * Generates a compact, high-quality multi-page PDF from the draft scan pages.
     * Also saves a crisp thumbnail image of page 1 to [thumbnailOutFile].
     */
    fun generatePdf(
        pages: List<DraftPage>,
        paperSize: PaperSize,
        quality: PdfQuality,
        outputPdfFile: File,
        thumbnailOutFile: File,
    ): GeneratedPdfResult {
        require(pages.isNotEmpty()) { "Tidak ada halaman untuk disimpan." }
        outputPdfFile.parentFile?.mkdirs()
        thumbnailOutFile.parentFile?.mkdirs()

        val encodedPages = ArrayList<PageImageData>(pages.size)
        var rawTotal = 0L

        pages.forEachIndexed { index, page ->
            val srcFile = File(page.originalPath)
            rawTotal += max(page.rawSizeBytes, srcFile.length())

            // Decode at high sensor resolution before perspective cropping so text stays razor-sharp
            val decodeMaxEdge = min(4096, max(quality.maxLongEdgePx * 2, 3600))
            val loaded = DocumentEnhancer.loadOrientedBitmap(
                srcFile,
                maxLongEdge = decodeMaxEdge,
            ) ?: error("Gagal membaca halaman ${index + 1}")

            val warped = DocumentEnhancer.warpPerspective(
                src = loaded,
                quad = page.quad,
                rotationDegrees = page.rotationDegrees,
                maxLongEdge = quality.maxLongEdgePx,
            )
            if (warped !== loaded) loaded.recycle()

            val enhanced = DocumentEnhancer.enhance(
                src = warped,
                filter = page.filter,
                brightness = page.brightness,
                contrast = page.contrast,
            )
            if (enhanced !== warped) warped.recycle()

            // Save neat page-1 thumbnail for the library grid
            if (index == 0) {
                saveThumbnail(enhanced, thumbnailOutFile)
            }

            // Encode at high sharpness while keeping page size strictly compact via adaptive budget
            val jpegBytes = encodeAdaptiveJpeg(
                bitmap = enhanced,
                isMonochrome = page.filter.isMonochrome,
                quality = quality,
            )

            val imgW = enhanced.width
            val imgH = enhanced.height
            enhanced.recycle()

            // Determine PDF page geometry (in PostScript points, 72 pt = 1 inch)
            val (pageW, pageH, margin) = if (paperSize == PaperSize.AUTO) {
                val longPt = 842f
                val scale = longPt / max(imgW, imgH).toFloat()
                Triple(imgW * scale, imgH * scale, 0f)
            } else {
                val isLandscape = imgW > imgH
                val pw = (if (isLandscape) paperSize.heightPt else paperSize.widthPt).toFloat()
                val ph = (if (isLandscape) paperSize.widthPt else paperSize.heightPt).toFloat()
                Triple(pw, ph, 18f)
            }

            val availW = max(10f, pageW - margin * 2f)
            val availH = max(10f, pageH - margin * 2f)
            val fitScale = min(availW / imgW.toFloat(), availH / imgH.toFloat())
            val drawW = imgW * fitScale
            val drawH = imgH * fitScale
            val drawX = (pageW - drawW) * 0.5f
            val drawY = (pageH - drawH) * 0.5f

            encodedPages.add(
                PageImageData(
                    jpegBytes = jpegBytes,
                    widthPx = imgW,
                    heightPx = imgH,
                    pageWidthPt = pageW,
                    pageHeightPt = pageH,
                    drawX = drawX,
                    drawY = drawY,
                    drawW = drawW,
                    drawH = drawH,
                ),
            )
        }

        writePdfFile(encodedPages, outputPdfFile)

        return GeneratedPdfResult(
            pdfFile = outputPdfFile,
            pdfSizeBytes = outputPdfFile.length(),
            pageCount = encodedPages.size,
            rawTotalBytes = max(rawTotal, outputPdfFile.length()),
        )
    }

    /**
     * Composes front and/or back ID card scans onto a single crisp white A4 PDF page
     * with clean subtle frames and "DEPAN" / "BELAKANG" labels.
     */
    fun generateMergedIdCardPdf(
        frontFile: File?,
        backFile: File?,
        filter: ScanFilter,
        quality: PdfQuality,
        outputPdfFile: File,
        thumbnailOutFile: File,
    ): GeneratedPdfResult {
        require(frontFile != null || backFile != null) { "Minimal 1 sisi kartu harus diisi." }
        outputPdfFile.parentFile?.mkdirs()
        thumbnailOutFile.parentFile?.mkdirs()

        val (canvasW, canvasH) = when (quality) {
            PdfQuality.COMPACT -> 1240 to 1754
            PdfQuality.BALANCED -> 1654 to 2339
            PdfQuality.HIGH -> 2000 to 2828
        }

        val pageBitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(pageBitmap)
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE4F0")
            style = Paint.Style.STROKE
            strokeWidth = (canvasW * 0.0022f).coerceAtLeast(2f)
        }
        val slotFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFD")
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D2C5C")
            textSize = canvasW * 0.022f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F36F21")
            strokeWidth = (canvasW * 0.003f).coerceAtLeast(3f)
        }

        val marginX = canvasW * 0.10f
        val maxCardW = canvasW - marginX * 2f
        val slotTopMargin = canvasH * 0.11f
        val slotGap = canvasH * 0.08f
        val slotH = (canvasH - slotTopMargin * 2f - slotGap) / 2f

        var rawTotal = 0L

        fun drawCardSlot(file: File?, label: String, topY: Float) {
            val slotRect = RectF(marginX, topY, marginX + maxCardW, topY + slotH)
            // Header label above slot
            canvas.drawText(label, canvasW * 0.5f, topY - canvasH * 0.018f, labelPaint)
            val accentHalf = canvasW * 0.045f
            val accentY = topY - canvasH * 0.008f
            canvas.drawLine(canvasW * 0.5f - accentHalf, accentY, canvasW * 0.5f + accentHalf, accentY, headerLinePaint)

            canvas.drawRoundRect(slotRect, canvasW * 0.015f, canvasW * 0.015f, slotFillPaint)
            canvas.drawRoundRect(slotRect, canvasW * 0.015f, canvasW * 0.015f, borderPaint)

            if (file == null || !file.exists()) return
            rawTotal += file.length()

            val cardBmp = processCardBitmap(
                file = file,
                filter = filter,
                targetMaxEdge = maxCardW.roundToInt(),
            ) ?: return

            val pad = canvasW * 0.024f
            val availW = max(10f, maxCardW - pad * 2f)
            val availH = max(10f, slotH - pad * 2f)
            val fitScale = min(availW / cardBmp.width.toFloat(), availH / cardBmp.height.toFloat())
            val drawW = cardBmp.width * fitScale
            val drawH = cardBmp.height * fitScale
            val drawLeft = (canvasW - drawW) * 0.5f
            val drawTop = topY + (slotH - drawH) * 0.5f
            val dstRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)

            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(cardBmp, null, dstRect, bitmapPaint)
            canvas.drawRect(dstRect, borderPaint)
            cardBmp.recycle()
        }

        if (frontFile != null && backFile != null) {
            drawCardSlot(frontFile, "DEPAN", slotTopMargin)
            drawCardSlot(backFile, "BELAKANG", slotTopMargin + slotH + slotGap)
        } else if (frontFile != null) {
            val centeredTop = (canvasH - slotH) * 0.5f
            drawCardSlot(frontFile, "DEPAN", centeredTop)
        } else {
            val centeredTop = (canvasH - slotH) * 0.5f
            drawCardSlot(backFile, "BELAKANG", centeredTop)
        }

        saveThumbnail(pageBitmap, thumbnailOutFile)

        val jpegBytes = encodeAdaptiveJpeg(
            bitmap = pageBitmap,
            isMonochrome = filter.isMonochrome,
            quality = quality,
        )
        pageBitmap.recycle()

        val pageData = PageImageData(
            jpegBytes = jpegBytes,
            widthPx = canvasW,
            heightPx = canvasH,
            pageWidthPt = PaperSize.A4.widthPt.toFloat(),
            pageHeightPt = PaperSize.A4.heightPt.toFloat(),
            drawX = 0f,
            drawY = 0f,
            drawW = PaperSize.A4.widthPt.toFloat(),
            drawH = PaperSize.A4.heightPt.toFloat(),
        )
        writePdfFile(listOf(pageData), outputPdfFile)

        return GeneratedPdfResult(
            pdfFile = outputPdfFile,
            pdfSizeBytes = outputPdfFile.length(),
            pageCount = 1,
            rawTotalBytes = max(rawTotal, outputPdfFile.length()),
        )
    }

    private fun processCardBitmap(
        file: File,
        filter: ScanFilter,
        targetMaxEdge: Int,
    ): Bitmap? {
        val loaded = DocumentEnhancer.loadOrientedBitmap(file, maxLongEdge = min(3200, max(targetMaxEdge * 2, 2200)))
            ?: return null
        val detectBmp = DocumentEnhancer.loadOrientedBitmap(file, maxLongEdge = 800)
        val quad = if (detectBmp != null) {
            val edge = DocumentEdgeDetector.detectFromBitmap(detectBmp)
            detectBmp.recycle()
            if (edge.confidence >= 0.36f && edge.isReasonable()) edge else DocumentQuad.fullFrame(0f)
        } else {
            DocumentQuad.fullFrame(0f)
        }
        val warped = DocumentEnhancer.warpPerspective(
            src = loaded,
            quad = quad,
            rotationDegrees = 0,
            maxLongEdge = targetMaxEdge,
        )
        if (warped !== loaded) loaded.recycle()
        val enhanced = DocumentEnhancer.enhance(
            src = warped,
            filter = filter,
            brightness = 0f,
            contrast = 1.0f,
        )
        if (enhanced !== warped) warped.recycle()
        return enhanced
    }

    /**
     * Estimates final PDF file size in bytes without re-encoding all full-res pages.
     */
    fun estimatePdfSizeBytes(
        pages: List<DraftPage>,
        quality: PdfQuality,
    ): Long {
        if (pages.isEmpty()) return 0L
        var total = 2400L // PDF headers/xref overhead
        for (page in pages) {
            val baseKb = when (quality) {
                PdfQuality.COMPACT -> when (page.filter) {
                    ScanFilter.BW_SHARP -> 65L
                    ScanFilter.GRAYSCALE -> 85L
                    ScanFilter.AUTO -> 115L
                    ScanFilter.MAGIC_COLOR -> 145L
                    ScanFilter.ORIGINAL -> 175L
                }
                PdfQuality.BALANCED -> when (page.filter) {
                    ScanFilter.BW_SHARP -> 105L
                    ScanFilter.GRAYSCALE -> 140L
                    ScanFilter.AUTO -> 195L
                    ScanFilter.MAGIC_COLOR -> 250L
                    ScanFilter.ORIGINAL -> 295L
                }
                PdfQuality.HIGH -> when (page.filter) {
                    ScanFilter.BW_SHARP -> 185L
                    ScanFilter.GRAYSCALE -> 245L
                    ScanFilter.AUTO -> 345L
                    ScanFilter.MAGIC_COLOR -> 440L
                    ScanFilter.ORIGINAL -> 520L
                }
            }
            total += baseKb * 1024L
        }
        return total
    }

    /**
     * Adaptive JPEG encoder: starts at high crisp quality so text pages stay sharp,
     * and gently steps quality down only if a dense/photo-heavy page exceeds the
     * preset's compact per-page KB budget (never dropping below [PdfQuality.minJpegQuality]).
     */
    private fun encodeAdaptiveJpeg(
        bitmap: Bitmap,
        isMonochrome: Boolean,
        quality: PdfQuality,
    ): ByteArray {
        val startQ = if (isMonochrome) quality.jpegQualityMono else quality.jpegQualityColor
        val targetBytes = (if (isMonochrome) quality.targetMaxKbMono else quality.targetMaxKbColor) * 1024
        val minQ = quality.minJpegQuality
        var q = startQ
        var bestBytes = ByteArray(0)
        val stream = ByteArrayOutputStream(96 * 1024)

        while (true) {
            stream.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, stream)
            val bytes = stream.toByteArray()
            bestBytes = bytes
            if (bytes.size <= targetBytes || q <= minQ) break
            q = (q - 6).coerceAtLeast(minQ)
        }
        return bestBytes
    }

    private fun saveThumbnail(bitmap: Bitmap, outFile: File) {
        val targetMax = 520
        val scale = min(1f, targetMax.toFloat() / max(bitmap.width, bitmap.height).toFloat())
        val thumb = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * scale).roundToInt()),
                max(1, (bitmap.height * scale).roundToInt()),
                true,
            )
        } else {
            bitmap
        }
        FileOutputStream(outFile).use { fos ->
            thumb.compress(Bitmap.CompressFormat.JPEG, 78, fos)
        }
        if (thumb !== bitmap) thumb.recycle()
    }

    private fun writePdfFile(pages: List<PageImageData>, outputFile: File) {
        val out = ByteArrayOutputStream(128 * 1024)
        val offsets = ArrayList<Long>()

        fun writeAscii(s: String) {
            out.write(s.toByteArray(StandardCharsets.US_ASCII))
        }

        // Object numbering:
        // 1 = Catalog
        // 2 = Pages
        // For page i (0-based):
        //   pageObj = 3 + i * 3
        //   contentObj = 4 + i * 3
        //   imageObj = 5 + i * 3
        val totalObjects = 2 + pages.size * 3

        writeAscii("%PDF-1.4\n")
        // Binary marker comment per PDF specification
        out.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        // Obj 1: Catalog
        offsets.add(out.size().toLong())
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Obj 2: Pages
        offsets.add(out.size().toLong())
        val kids = pages.indices.joinToString(" ") { "${3 + it * 3} 0 R" }
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kids ] /Count ${pages.size} >>\nendobj\n")

        pages.forEachIndexed { i, page ->
            val pageObj = 3 + i * 3
            val contentObj = 4 + i * 3
            val imgObj = 5 + i * 3
            val imgName = "Im${i + 1}"

            // Page object
            offsets.add(out.size().toLong())
            writeAscii(
                "$pageObj 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R " +
                    "/MediaBox [ 0 0 ${fmt(page.pageWidthPt)} ${fmt(page.pageHeightPt)} ] " +
                    "/Resources << /XObject << /$imgName $imgObj 0 R >> >> " +
                    "/Contents $contentObj 0 R >>\n" +
                    "endobj\n",
            )

            // Content stream drawing the image cleanly onto white page canvas
            val streamText = "q\n" +
                "${fmt(page.drawW)} 0 0 ${fmt(page.drawH)} ${fmt(page.drawX)} ${fmt(page.drawY)} cm\n" +
                "/$imgName Do\n" +
                "Q\n"
            val streamBytes = streamText.toByteArray(StandardCharsets.US_ASCII)
            offsets.add(out.size().toLong())
            writeAscii("$contentObj 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n")
            out.write(streamBytes)
            writeAscii("endstream\nendobj\n")

            // JPEG Image XObject (direct DCTDecode — no bloating!)
            offsets.add(out.size().toLong())
            writeAscii(
                "$imgObj 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width ${page.widthPx} /Height ${page.heightPx} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 " +
                    "/Filter /DCTDecode /Length ${page.jpegBytes.size} >>\n" +
                    "stream\n",
            )
            out.write(page.jpegBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        // Cross-reference table
        val xrefOffset = out.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (offset in offsets) {
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offset))
        }

        // Trailer
        writeAscii(
            "trailer\n" +
                "<< /Size ${totalObjects + 1} /Root 1 0 R >>\n" +
                "startxref\n" +
                "$xrefOffset\n" +
                "%%EOF\n",
        )

        FileOutputStream(outputFile).use { fos ->
            out.writeTo(fos)
            fos.flush()
        }
    }

    private fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.2f", v)
}
