package com.example.form.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.BuildConfig
import com.example.form.data.PrinterCalibrationStore
import com.example.form.model.KopnusFormType
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class GeneratedPageMeta(
    val pageIndex: Int,
    val formType: KopnusFormType,
    val formPageNumber: Int, // 1-indexed inside that form
    val isLandscape: Boolean,
    val pageKey: String = "${formType.code}_p${formPageNumber - 1}",
    val elements: List<DrawnElementMeta> = emptyList()
)

data class GeneratedPdfBundle(
    val file: File,
    val pages: List<GeneratedPageMeta>
)

/**
 * Generates a single merged A4 PDF containing every selected Kopnuspos form,
 * using the user's ACTUAL original uploaded PDF files as razor-sharp page templates
 * and stamping every inputted field onto its calibrated position.
 */
object KopnusPdfEngine {
    // ISO A4 in PostScript points (72 pt = 1 inch)
    private const val A4_PORTRAIT_W = 595
    private const val A4_PORTRAIT_H = 842
    private const val A4_LANDSCAPE_W = 842
    private const val A4_LANDSCAPE_H = 595
    private const val PT_PER_MM = 2.8346457f
    private const val PRINT_DPI = 300f
    private const val POINTS_PER_INCH = 72f

    // White-anchored contrast boost (255 -> 255, <=33 -> 0) so thin lines & faint scans print solid
    // without yellowing white paper or distorting colored logos.
    private val templateBoostMatrix = ColorMatrix(
        floatArrayOf(
            1.15f, 0f, 0f, 0f, -38f,
            0f, 1.15f, 0f, 0f, -38f,
            0f, 0f, 1.15f, 0f, -38f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun createTemplatePaint(): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(templateBoostMatrix)
        }

    private fun renderTemplateForPrint(
        srcPage: PdfRenderer.Page,
        drawW: Float,
        drawH: Float
    ): Bitmap {
        val targetW = (drawW / POINTS_PER_INCH * PRINT_DPI).toInt().coerceAtLeast(1)
        val targetH = (drawH / POINTS_PER_INCH * PRINT_DPI).toInt().coerceAtLeast(1)
        val maxDims = intArrayOf(3508, 2900, 2400, 1900)
        var lastError: OutOfMemoryError? = null
        for (maxDim in maxDims) {
            val clampFactor = minOf(1f, maxDim.toFloat() / maxOf(targetW, targetH).toFloat())
            val bmpW = (targetW * clampFactor).toInt().coerceAtLeast(1)
            val bmpH = (targetH * clampFactor).toInt().coerceAtLeast(1)
            try {
                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                return bmp
            } catch (oom: OutOfMemoryError) {
                lastError = oom
                System.gc()
            }
        }
        throw lastError ?: OutOfMemoryError("Tidak cukup memori untuk merender halaman PDF.")
    }

    suspend fun generateMergedPdf(
        context: Context,
        payload: Map<String, String>,
        selectedForms: List<KopnusFormType>,
        calibration: PrinterCalibrationStore,
        fileNamePrefix: String = "KopnusForm"
    ): Result<GeneratedPdfBundle> = withContext(Dispatchers.IO) {
        val outputDoc = PdfDocument()
        val pageMetaList = mutableListOf<GeneratedPageMeta>()
        val tempAssetCopies = mutableListOf<File>()
        try {
            val formsToRender = if (selectedForms.isEmpty()) listOf(KopnusFormType.APLIKASI) else selectedForms
            val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "KopnusForm" }
            val outFile = File(outDir, "${safeName}.pdf")
            val activeFont: PdfFontOption = calibration.getSelectedFont()
            val activeInk: PdfInkColor = calibration.getSelectedInk()
            val normalTf = activeFont.loadTypeface(context, bold = false)
            val boldTf = activeFont.loadTypeface(context, bold = true)

            var globalPageNum = 1
            for (form in formsToRender) {
                // Copy original PDF from assets to cache keyed by VERSION_CODE + template rev so updated
                // template PDFs immediately replace older cached templates after every update.
                val assetCopyName = "tpl_${form.code}_v${BuildConfig.VERSION_CODE}_r3.pdf"
                context.cacheDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.startsWith("tpl_${form.code}") && f.name != assetCopyName) {
                        f.delete()
                    }
                }
                val assetCopy = File(context.cacheDir, assetCopyName)
                if (!assetCopy.exists() || assetCopy.length() == 0L) {
                    context.assets.open(form.assetFile).use { input ->
                        FileOutputStream(assetCopy).use { output -> input.copyTo(output) }
                    }
                }
                tempAssetCopies.add(assetCopy)

                val pfd = ParcelFileDescriptor.open(assetCopy, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        val offsetXPt = calibration.getOffsetXMm(form.code) * PT_PER_MM
                        val offsetYPt = calibration.getOffsetYMm(form.code) * PT_PER_MM

                        for (pageIdx in 0 until renderer.pageCount) {
                            renderer.openPage(pageIdx).use { srcPage ->
                                val isLand = form.isLandscape || srcPage.width > srcPage.height
                                val pageW = if (isLand) A4_LANDSCAPE_W else A4_PORTRAIT_W
                                val pageH = if (isLand) A4_LANDSCAPE_H else A4_PORTRAIT_H

                                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, globalPageNum).create()
                                val outPage = outputDoc.startPage(pageInfo)
                                val canvas = outPage.canvas
                                canvas.drawColor(Color.WHITE)

                                val fitScale = minOf(
                                    pageW.toFloat() / srcPage.width.toFloat(),
                                    pageH.toFloat() / srcPage.height.toFloat()
                                )
                                val drawW = srcPage.width * fitScale
                                val drawH = srcPage.height * fitScale
                                val left = (pageW - drawW) / 2f
                                val top = (pageH - drawH) / 2f
                                val dest = RectF(left, top, left + drawW, top + drawH)

                                // Render template at exact 300 DPI relative to final A4 size (with OOM fallback)
                                val bmp = renderTemplateForPrint(srcPage, drawW, drawH)
                                try {
                                    canvas.drawBitmap(bmp, null, dest, createTemplatePaint())

                                    val pageKey = "${form.code}_p$pageIdx"
                                    val pageElements = mutableListOf<DrawnElementMeta>()
                                    val drawCtx = PdfDrawContext(
                                        canvas = canvas,
                                        dest = dest,
                                        payload = payload,
                                        offsetXPt = offsetXPt,
                                        offsetYPt = offsetYPt,
                                        normalTypeface = normalTf,
                                        boldTypeface = boldTf,
                                        inkColor = activeInk.argb,
                                        fontSizeMultiplier = activeFont.sizeMultiplier,
                                        pageKey = pageKey,
                                        fieldAdjustments = calibration.getPageAdjustments(pageKey),
                                        recordElements = pageElements,
                                        stampAoSignature = calibration.isStampAoSignature(),
                                        stampAdminSignature = calibration.isStampAdminSignature(),
                                        stampKacabSignature = calibration.isStampKacabSignature()
                                    )
                                    drawFormPage(form, pageIdx, drawCtx)
                                    pageMetaList.add(
                                        GeneratedPageMeta(
                                            pageIndex = globalPageNum - 1,
                                            formType = form,
                                            formPageNumber = pageIdx + 1,
                                            isLandscape = isLand,
                                            pageKey = pageKey,
                                            elements = pageElements
                                        )
                                    )
                                } finally {
                                    bmp.recycle()
                                }

                                outputDoc.finishPage(outPage)
                                globalPageNum++
                            }
                        }
                    }
                }
            }

            FileOutputStream(outFile).use { fos -> outputDoc.writeTo(fos) }
            Result.success(GeneratedPdfBundle(outFile, pageMetaList))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            outputDoc.close()
        }
    }

    private fun drawFormPage(form: KopnusFormType, pageIndex: Int, ctx: PdfDrawContext) {
        when (form) {
            KopnusFormType.APLIKASI -> {
                if (pageIndex == 0) FormDrawersPrimary.drawAplikasiPage1(ctx)
                else if (pageIndex == 1) FormDrawersPrimary.drawAplikasiPage2(ctx)
            }
            KopnusFormType.PEMBUKAAN_REK -> FormDrawersPrimary.drawPembukaanRekPage1(ctx)
            KopnusFormType.TTU -> FormDrawersPrimary.drawTtuLandscape(ctx)
            KopnusFormType.BLOKIR_INPUTAN -> FormDrawersSecondary.drawBlokirInputan(ctx)
            KopnusFormType.BLOKIR_PENCAIRAN -> {
                if (pageIndex == 0) FormDrawersSecondary.drawBlokirPencairanPage1(ctx)
                else if (pageIndex == 1) FormDrawersSecondary.drawBlokirPencairanPage2(ctx)
            }
            KopnusFormType.DANTAL_ANGGOTA -> FormDrawersSecondary.drawDantalAnggota(ctx)
            KopnusFormType.SPM_DANTAL -> FormDrawersSecondary.drawSpmDantal(ctx)
            KopnusFormType.MUTASI_ASABRI -> {
                if (pageIndex == 0) FormDrawersSecondary.drawMutasiAsabriPage1(ctx)
                else if (pageIndex == 1) FormDrawersSecondary.drawMutasiAsabriPage2(ctx)
            }
            KopnusFormType.MUTASI_TASPEN -> {
                if (pageIndex == 0) FormDrawersSecondary.drawMutasiTaspenPage1(ctx)
                else if (pageIndex == 1) FormDrawersSecondary.drawMutasiTaspenPage2(ctx)
            }
            KopnusFormType.TTPJ -> FormDrawersSecondary.drawTtpj(ctx)
            KopnusFormType.SPK -> when (pageIndex) {
                0 -> FormDrawersExtra.drawSpkPage1(ctx)
                1 -> FormDrawersExtra.drawSpkPage2(ctx)
                else -> FormDrawersExtra.drawSpkPage3(ctx)
            }
            KopnusFormType.BEDA_IDENTITAS -> FormDrawersExtra.drawBedaIdentitas(ctx)
            KopnusFormType.SKG -> FormDrawersExtra.drawSkg(ctx)
            KopnusFormType.PENGHASILAN_TAMBAHAN -> FormDrawersExtra.drawPenghasilanTambahan(ctx)
        }
    }

    suspend fun renderPreviewPage(file: File, pageIndex: Int, targetWidthPx: Int = 1200): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val scale = targetWidthPx.toFloat() / page.width.toFloat()
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(targetWidthPx, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
}
