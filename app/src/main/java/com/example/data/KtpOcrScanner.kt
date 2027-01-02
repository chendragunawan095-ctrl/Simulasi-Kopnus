package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.KtpParser
import com.example.domain.KtpScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Describes the guided e-KTP frame location inside the live camera PreviewView
 * so the captured JPEG can be cropped accurately to the card area (accounting for FILL_CENTER).
 */
data class KtpCropSpec(
    val leftFraction: Float,
    val topFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val viewWidth: Int,
    val viewHeight: Int
)

/**
 * Fully offline on-device e-KTP scanner powered by Google ML Kit Text Recognition.
 * Never sends KTP images off the device and deletes temporary camera captures right after scanning.
 */
object KtpOcrScanner {

    fun createTempCaptureFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "ktp_scans").apply { mkdirs() }
        // Clean up any stale files from cancelled captures
        dir.listFiles()?.forEach { runCatching { it.delete() } }
        val file = File(dir, "ktp_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun scanFromUri(
        context: Context,
        uri: Uri,
        tempFileToDelete: File? = null,
        cropSpec: KtpCropSpec? = null
    ): Result<KtpScanResult> = withContext(Dispatchers.IO) {
        try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                // Pass 1: if captured through the guided KTP frame, crop tightly to the frame first
                val croppedBitmap = if (cropSpec != null) {
                    loadUprightBitmap(context, uri, cropSpec = cropSpec, maxDimension = 1800)
                } else null

                val firstResult = if (croppedBitmap != null) {
                    val cropText = recognizer.processAwait(InputImage.fromBitmap(croppedBitmap, 0))
                    KtpParser.parse(groupLinesIntoRows(cropText))
                } else {
                    val firstImage = InputImage.fromFilePath(context, uri)
                    val firstText = recognizer.processAwait(firstImage)
                    KtpParser.parse(groupLinesIntoRows(firstText))
                }

                // If both name & birth date matched cleanly without conflict, return immediately (~0.4s!)
                if (firstResult.name.isNotBlank() && firstResult.birthDateIso != null && !firstResult.hasDateConflict) {
                    croppedBitmap?.recycle()
                    return@withContext Result.success(firstResult)
                }

                var bestResult = firstResult

                // Pass 2: high-contrast grayscale retry on the cropped KTP (for faded/laminated pensioner cards)
                if (croppedBitmap != null) {
                    val boostedCrop = applyHighContrastGrayscale(croppedBitmap)
                    croppedBitmap.recycle()
                    val secondText = recognizer.processAwait(InputImage.fromBitmap(boostedCrop, 0))
                    boostedCrop.recycle()
                    val secondResult = KtpParser.parse(groupLinesIntoRows(secondText))
                    bestResult = mergeResults(bestResult, secondResult)
                    if (bestResult.name.isNotBlank() && bestResult.birthDateIso != null && !bestResult.hasDateConflict) {
                        return@withContext Result.success(bestResult)
                    }
                }

                // Pass 3: full uncropped high-contrast fallback (in case card slightly extended past frame edge)
                val fullBitmap = loadUprightBitmap(context, uri, cropSpec = null, maxDimension = 1600)
                if (fullBitmap != null) {
                    val boostedFull = applyHighContrastGrayscale(fullBitmap)
                    fullBitmap.recycle()
                    val thirdText = recognizer.processAwait(InputImage.fromBitmap(boostedFull, 0))
                    boostedFull.recycle()
                    val thirdResult = KtpParser.parse(groupLinesIntoRows(thirdText))
                    bestResult = mergeResults(bestResult, thirdResult)
                }

                Result.success(bestResult)
            } finally {
                recognizer.close()
                tempFileToDelete?.let { runCatching { it.delete() } }
            }
        } catch (e: Exception) {
            tempFileToDelete?.let { runCatching { it.delete() } }
            Result.failure(e)
        }
    }

    private fun mergeResults(primary: KtpScanResult, secondary: KtpScanResult): KtpScanResult {
        val name = when {
            primary.name.isNotBlank() && primary.name.length >= secondary.name.length -> primary.name
            secondary.name.isNotBlank() -> secondary.name
            else -> primary.name
        }
        val bestDate = when {
            primary.isDateVerifiedByNik -> primary
            secondary.isDateVerifiedByNik -> secondary
            primary.nikBirthDateIso != null -> primary
            secondary.nikBirthDateIso != null -> secondary
            primary.birthDateIso != null -> primary
            else -> secondary
        }
        val warnings = mutableListOf<String>()
        if (bestDate.hasDateConflict) {
            warnings.add("Tanggal lahir dari teks KTP dan digit NIK berbeda. Silakan pilih yang sesuai.")
        }
        if (name.isBlank()) {
            warnings.add("Nama belum terbaca jelas. Silakan ketik atau foto ulang dengan cahaya merata.")
        }
        if (bestDate.birthDateIso == null) {
            warnings.add("Tanggal lahir belum terbaca. Pastikan bagian NIK dan Tempat/Tgl Lahir terlihat penuh.")
        }
        val birthPlace = when {
            primary.birthPlace.isNotBlank() && primary.birthPlace.length >= secondary.birthPlace.length -> primary.birthPlace
            secondary.birthPlace.isNotBlank() -> secondary.birthPlace
            else -> primary.birthPlace
        }
        return KtpScanResult(
            name = name,
            birthDateIso = bestDate.birthDateIso,
            nikBirthDateIso = bestDate.nikBirthDateIso,
            textBirthDateIso = bestDate.textBirthDateIso,
            nik = bestDate.nik ?: primary.nik ?: secondary.nik,
            isDateVerifiedByNik = bestDate.isDateVerifiedByNik,
            hasDateConflict = bestDate.hasDateConflict,
            warnings = warnings,
            birthPlace = birthPlace
        )
    }

    /**
     * Groups ML Kit Text.Line items into visual horizontal rows using vertical center proximity,
     * keeping split label/value pairs (e.g. "Nama" and ": BUDI SANTOSO") on the same line.
     */
    private fun groupLinesIntoRows(visionText: Text): List<String> {
        data class PositionedLine(val text: String, val left: Int, val top: Int, val bottom: Int) {
            val centerY: Float get() = (top + bottom) / 2f
            val height: Int get() = (bottom - top).coerceAtLeast(1)
        }

        val items = visionText.textBlocks
            .flatMap { it.lines }
            .mapNotNull { line ->
                val box = line.boundingBox ?: return@mapNotNull null
                val txt = line.text.trim()
                if (txt.isEmpty()) null else PositionedLine(txt, box.left, box.top, box.bottom)
            }
            .sortedBy { it.centerY }

        if (items.isEmpty()) return emptyList()

        val rows = mutableListOf<MutableList<PositionedLine>>()
        for (item in items) {
            val existingRow = rows.firstOrNull { row ->
                val avgY = row.map { it.centerY }.average().toFloat()
                val avgH = row.map { it.height }.average().toFloat()
                kotlin.math.abs(item.centerY - avgY) <= avgH * 0.55f
            }
            if (existingRow != null) {
                existingRow.add(item)
            } else {
                rows.add(mutableListOf(item))
            }
        }

        return rows.map { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text }
        }
    }

    private fun loadUprightBitmap(
        context: Context,
        uri: Uri,
        cropSpec: KtpCropSpec?,
        maxDimension: Int
    ): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            val sampleLimit = if (cropSpec != null) maxDimension * 2 else maxDimension
            while (maxDim / sampleSize > sampleLimit) sampleSize *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val rotation = readExifRotation(context, uri)
            val upright = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else decoded

            if (cropSpec == null || cropSpec.viewWidth <= 0 || cropSpec.viewHeight <= 0) {
                return upright
            }

            // Map guided KTP frame fractions through PreviewView FILL_CENTER scaling
            val imgW = upright.width.toFloat()
            val imgH = upright.height.toFloat()
            val viewW = cropSpec.viewWidth.toFloat()
            val viewH = cropSpec.viewHeight.toFloat()
            val scale = maxOf(viewW / imgW, viewH / imgH)
            val visibleImgW = viewW / scale
            val visibleImgH = viewH / scale
            val offsetX = (imgW - visibleImgW) / 2f
            val offsetY = (imgH - visibleImgH) / 2f

            val rawL = offsetX + cropSpec.leftFraction * visibleImgW
            val rawT = offsetY + cropSpec.topFraction * visibleImgH
            val rawW = cropSpec.widthFraction * visibleImgW
            val rawH = cropSpec.heightFraction * visibleImgH

            // Expand gently by 6% so text near the edges is never clipped
            val padX = rawW * 0.06f
            val padY = rawH * 0.06f
            val cropL = (rawL - padX).toInt().coerceIn(0, upright.width - 1)
            val cropT = (rawT - padY).toInt().coerceIn(0, upright.height - 1)
            val cropR = (rawL + rawW + padX).toInt().coerceIn(cropL + 1, upright.width)
            val cropB = (rawT + rawH + padY).toInt().coerceIn(cropT + 1, upright.height)
            val cropW = cropR - cropL
            val cropH = cropB - cropT

            if (cropW < 100 || cropH < 60) {
                return upright
            }

            val cropped = Bitmap.createBitmap(upright, cropL, cropT, cropW, cropH)
            if (cropped != upright) upright.recycle()
            cropped
        }.getOrNull()
    }

    private fun applyHighContrastGrayscale(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val cm = ColorMatrix().apply { setSaturation(0f) }
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastMatrix)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private suspend fun com.google.mlkit.vision.text.TextRecognizer.processAwait(image: InputImage): Text =
        suspendCancellableCoroutine { cont ->
            process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }
}
