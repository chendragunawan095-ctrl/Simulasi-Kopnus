package com.example.form.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class SignatureInkMode(val label: String) {
    NAVY("Biru Pena"),
    BLACK("Hitam"),
    ORIGINAL("Asli")
}

/**
 * 100% offline signature photo processor using an O(W*H) integral-image
 * adaptive illumination filter so shadows, warm indoor lighting, and paper
 * textures are cleanly stripped into a crisp transparent PNG ready for A4 PDFs.
 */
object SignatureBgRemover {

    /**
     * Load a gallery image safely (EXIF-rotated and memory-capped for 32-bit devices).
     */
    suspend fun loadNormalizedSource(context: Context, uri: Uri, maxDimPx: Int = 920): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                while (
                    (bounds.outWidth / sampleSize) > maxDimPx * 2 ||
                    (bounds.outHeight / sampleSize) > maxDimPx * 2
                ) {
                    sampleSize *= 2
                }

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return@withContext null

                val rotationDeg = try {
                    resolver.openInputStream(uri)?.use { stream ->
                        when (
                            ExifInterface(stream).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                            )
                        ) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Exception) {
                    0f
                }

                val longest = max(raw.width, raw.height)
                val scale = if (longest > maxDimPx) maxDimPx.toFloat() / longest.toFloat() else 1f
                if (rotationDeg == 0f && scale >= 0.99f) {
                    raw
                } else {
                    val m = Matrix().apply {
                        if (scale < 0.99f) postScale(scale, scale)
                        if (rotationDeg != 0f) postRotate(rotationDeg)
                    }
                    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                    if (transformed !== raw) raw.recycle()
                    transformed
                }
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Remove paper background cleanly and return a cropped transparent ARGB_8888 bitmap.
     *
     * @param sensitivity 0f..1f (higher = removes more background/shadows aggressively)
     * @param inkBoost 0f..1f (higher = darker, crisper signature strokes)
     */
    fun removeBackground(
        source: Bitmap,
        sensitivity: Float = 0.45f,
        inkBoost: Float = 0.60f,
        inkMode: SignatureInkMode = SignatureInkMode.NAVY
    ): Bitmap {
        val w = source.width
        val h = source.height
        val count = w * h
        val pixels = IntArray(count)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(count)
        val sat = FloatArray(count)
        val hist = IntArray(256)

        for (i in 0 until count) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = 0.299f * r + 0.587f * g + 0.114f * b
            luma[i] = y
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            sat[i] = if (mx > 0) (mx - mn).toFloat() / mx.toFloat() else 0f
            hist[y.roundToInt().coerceIn(0, 255)]++
        }

        // Global 75th percentile paper luminance prevents dark ink strokes from lowering bg too much
        val targetCount = (count * 0.75f).toInt()
        var acc = 0
        var p75 = 220f
        for (bin in 0..255) {
            acc += hist[bin]
            if (acc >= targetCount) {
                p75 = bin.toFloat()
                break
            }
        }

        // Build integral image of luma for fast O(W*H) local background estimation
        val stride = w + 1
        val integral = DoubleArray(stride * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0.0
            val srcOff = y * w
            val dstOff = (y + 1) * stride
            val prevOff = y * stride
            for (x in 0 until w) {
                rowSum += luma[srcOff + x]
                integral[dstOff + x + 1] = integral[prevOff + x + 1] + rowSum
            }
        }

        val radius = max(14, max(w, h) / 15)
        // Map sensitivity (0..1) to ink threshold ratio (lower threshold keeps faint ink; higher removes more shadow)
        val baseCutoff = 0.085f + sensitivity.coerceIn(0f, 1f) * 0.34f
        val feather = (0.16f - inkBoost.coerceIn(0f, 1f) * 0.095f).coerceAtLeast(0.045f)
        val low = baseCutoff
        val high = baseCutoff + feather
        val invRange = 1f / (high - low)
        val boostGamma = 1.0f - inkBoost.coerceIn(0f, 1f) * 0.42f // lowers curve -> darker solid strokes

        val alphaBuf = IntArray(count)
        val outPixels = IntArray(count)

        for (y in 0 until h) {
            val y0 = max(0, y - radius)
            val y1 = min(h - 1, y + radius)
            val rowOff = y * w
            for (x in 0 until w) {
                val x0 = max(0, x - radius)
                val x1 = min(w - 1, x + radius)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val sum = integral[(y1 + 1) * stride + (x1 + 1)] -
                    integral[y0 * stride + (x1 + 1)] -
                    integral[(y1 + 1) * stride + x0] +
                    integral[y0 * stride + x0]
                val localMean = (sum / area).toFloat()
                // Blend local mean slightly toward p75 to keep thick strokes intact on shadows
                val localBg = max(localMean * 1.03f, p75 * 0.62f).coerceIn(45f, 255f)

                val idx = rowOff + x
                val lum = luma[idx]
                val diff = localBg - lum
                val ratio = (diff / localBg) + if (diff > 10f) sat[idx] * 0.16f else 0f

                val rawA = ((ratio - low) * invRange).coerceIn(0f, 1f)
                val shapedA = if (rawA <= 0f) {
                    0f
                } else {
                    Math.pow(rawA.toDouble(), boostGamma.toDouble()).toFloat().coerceIn(0f, 1f)
                }
                val a = (shapedA * 255f).roundToInt().coerceIn(0, 255)
                alphaBuf[idx] = a

                if (a > 0) {
                    val srcC = pixels[idx]
                    val (rr, gg, bb) = when (inkMode) {
                        SignatureInkMode.NAVY -> Triple(11, 36, 71)
                        SignatureInkMode.BLACK -> Triple(18, 22, 28)
                        SignatureInkMode.ORIGINAL -> {
                            val sr = (srcC shr 16) and 0xFF
                            val sg = (srcC shr 8) and 0xFF
                            val sb = srcC and 0xFF
                            // Deepen original ink slightly so faint pen prints cleanly on A4
                            val darken = (0.82f - inkBoost * 0.25f).coerceIn(0.45f, 0.9f)
                            Triple(
                                (sr * darken).roundToInt().coerceIn(0, 255),
                                (sg * darken).roundToInt().coerceIn(0, 255),
                                (sb * darken).roundToInt().coerceIn(0, 255)
                            )
                        }
                    }
                    outPixels[idx] = Color.argb(a, rr, gg, bb)
                } else {
                    outPixels[idx] = Color.TRANSPARENT
                }
            }
        }

        // Remove isolated 1px speckles (noise cleanup)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val idx = rowOff + x
                val a = alphaBuf[idx]
                if (a == 0) continue
                var neighbors = 0
                if (a < 210) {
                    val ny0 = max(0, y - 1)
                    val ny1 = min(h - 1, y + 1)
                    val nx0 = max(0, x - 1)
                    val nx1 = min(w - 1, x + 1)
                    for (ny in ny0..ny1) {
                        val nr = ny * w
                        for (nx in nx0..nx1) {
                            if (nx == x && ny == y) continue
                            if (alphaBuf[nr + nx] > 70) neighbors++
                        }
                    }
                    if (neighbors == 0) {
                        outPixels[idx] = Color.TRANSPARENT
                        continue
                    }
                }
                if (a >= 36) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        full.setPixels(outPixels, 0, w, 0, 0, w, h)

        if (maxX <= minX || maxY <= minY) {
            return full
        }

        val padX = max(8, ((maxX - minX) * 0.045f).roundToInt())
        val padY = max(8, ((maxY - minY) * 0.06f).roundToInt())
        val cLeft = max(0, minX - padX)
        val cTop = max(0, minY - padY)
        val cW = min(w - cLeft, (maxX - minX + 1) + padX * 2)
        val cH = min(h - cTop, (maxY - minY + 1) + padY * 2)

        val cropped = Bitmap.createBitmap(full, cLeft, cTop, cW, cH)
        if (cropped !== full) full.recycle()
        return cropped
    }

    /**
     * Encode transparent PNG signature compactly for offline Room DB storage and crisp PDF stamping.
     */
    fun encodeToSignatureString(bitmap: Bitmap, maxWidth: Int = 560, maxHeight: Int = 260): String {
        val scaleW = maxWidth.toFloat() / bitmap.width.coerceAtLeast(1)
        val scaleH = maxHeight.toFloat() / bitmap.height.coerceAtLeast(1)
        val scale = min(1f, min(scaleW, scaleH))
        val target = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * scale).roundToInt()),
                max(1, (bitmap.height * scale).roundToInt()),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.PNG, 95, out)
        if (target !== bitmap) target.recycle()
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "${SignatureCodec.PNG_PREFIX}$b64"
    }
}
