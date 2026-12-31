package com.example.cam.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.cam.data.model.BeautySettings
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.PhotoQualitySettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class SavedPhotoResult(
    val uriString: String,
    val fileName: String,
    val width: Int,
    val height: Int,
    val jpegQuality: Int,
)

class PhotoStorageManager(private val context: Context) {

    /**
     * Decodes a captured JPEG byte array at the highest safe resolution allowed by the
     * user's PhotoQualitySettings and device memory, applies rotation + optional front-cam mirror,
     * runs the clean-face beauty engine, burns the Kopnuspos stamp, and persists to MediaStore.
     */
    suspend fun processAndSaveCapture(
        jpegBytes: ByteArray,
        rotationDegrees: Int,
        mirrorHorizontally: Boolean,
        beautySettings: BeautySettings,
        stampPayload: StampPayload,
        qualitySettings: PhotoQualitySettings = PhotoQualitySettings(),
    ): SavedPhotoResult = withContext(Dispatchers.Default) {
        val targetEdge = DeviceCameraQualityHelper.computeSafeMaxEdge(qualitySettings.resolution.maxEdgePx)
        val jpegQuality = qualitySettings.safeJpegQuality
        val decodeEdge = if (beautySettings.isEnabled) minOf(targetEdge, 2048) else targetEdge

        val decoded = decodeSampledBitmap(
            bytes = jpegBytes,
            maxEdge = decodeEdge,
            mutable = !beautySettings.isEnabled,
        ) ?: throw IllegalStateException("Gagal membaca gambar kamera")

        val oriented = transformBitmap(decoded, rotationDegrees, mirrorHorizontally)
        if (oriented !== decoded) decoded.recycle()

        val beautified = BeautyFilterEngine.applyBeautyWithFaceAi(
            context = context,
            source = oriented,
            settings = beautySettings,
            maxDimension = decodeEdge,
        )
        if (beautified !== oriented) oriented.recycle()

        val stamped = StampRenderer.renderStamp(
            context = context,
            baseBitmap = beautified,
            payload = stampPayload,
            mutateInPlace = true,
        )
        if (stamped !== beautified) beautified.recycle()

        val outW = stamped.width
        val outH = stamped.height

        val safeEmployee = stampPayload.profile.name
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "Pegawai" }
        val fileName = "KOPNUSPOS_${IndonesianTimeFormatter.formatTimeFileSafe(stampPayload.timestampMillis)}_$safeEmployee.jpg"

        val savedUri = saveJpegToGallery(stamped, fileName, jpegQuality)
        stamped.recycle()

        SavedPhotoResult(
            uriString = savedUri.toString(),
            fileName = fileName,
            width = outW,
            height = outH,
            jpegQuality = jpegQuality,
        )
    }

    private fun decodeSampledBitmap(
        bytes: ByteArray,
        maxEdge: Int,
        mutable: Boolean = false,
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sampleLimit = (maxEdge * 1.35f).toInt().coerceAtLeast(maxEdge)
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > sampleLimit) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = mutable
        }
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val largest = maxOf(raw.width, raw.height)
        return if (largest > maxEdge) {
            val ratio = maxEdge.toFloat() / largest.toFloat()
            val nw = (raw.width * ratio).toInt().coerceAtLeast(1)
            val nh = (raw.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, nw, nh, true).also { if (it !== raw) raw.recycle() }
        } else {
            raw
        }
    }

    private fun transformBitmap(
        bitmap: Bitmap,
        rotationDegrees: Int,
        mirrorHorizontally: Boolean,
    ): Bitmap {
        if (rotationDegrees == 0 && !mirrorHorizontally) return bitmap
        val matrix = Matrix().apply {
            if (rotationDegrees != 0) {
                postRotate(rotationDegrees.toFloat())
            }
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private suspend fun saveJpegToGallery(
        bitmap: Bitmap,
        fileName: String,
        jpegQuality: Int,
    ): Uri =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KopnusposCam")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Tidak dapat membuat file MediaStore")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                    } ?: throw IllegalStateException("Stream output gambar kosong")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    uri
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "KopnusposCam",
                ).apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                }
                Uri.fromFile(file)
            }
        }
}
