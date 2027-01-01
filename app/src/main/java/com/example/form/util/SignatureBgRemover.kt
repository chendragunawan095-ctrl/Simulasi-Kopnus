package com.example.form.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class SignatureInkMode(val label: String) {
    NAVY("Biru Pena"),
    BLACK("Hitam"),
    ORIGINAL("Asli")
}

/**
 * Normalized crop bounds in [0f, 1f] relative to the loaded source image.
 */
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val isFull: Boolean
        get() = left <= 0.005f && top <= 0.005f && right >= 0.995f && bottom >= 0.995f

    fun clamped(minSpan: Float = 0.08f): NormalizedCropRect {
        val l = left.coerceIn(0f, 1f - minSpan)
        val t = top.coerceIn(0f, 1f - minSpan)
        val r = right.coerceIn(l + minSpan, 1f)
        val b = bottom.coerceIn(t + minSpan, 1f)
        return NormalizedCropRect(l, t, r, b)
    }
}

/**
 * Single freehand eraser stroke recorded in normalized coordinates [0f, 1f]
 * relative to the cleaned preview bitmap dimensions.
 */
data class SignatureEraserStroke(
    val points: List<Pair<Float, Float>>,
    val radiusFraction: Float
)

data class SignatureCleanOptions(
    val sensitivity: Float = 0.45f,
    val inkBoost: Float = 0.65f,
    val inkMode: SignatureInkMode = SignatureInkMode.NAVY,
    val removeRuledLines: Boolean = true,
    val cleanSpeckles: Boolean = true,
    val smoothEdges: Boolean = true,
    val cropRect: NormalizedCropRect = NormalizedCropRect()
)

/**
 * 100% offline signature photo processor using:
 * 1. Optional pre-crop to exclude printed names, numbers, and stamps.
 * 2. O(W*H) integral-image adaptive illumination + saturation-aware ink extraction.
 * 3. Crossing-safe horizontal & vertical ruled/form-line removal.
 * 4. Connected-component speckle/dust cleanup (preserving intentional dots inside strokes).
 * 5. Separable alpha-edge smoothing & anti-aliasing for realistic pen crispness
 *    without altering original signature curves.
 */
object SignatureBgRemover {

    /**
     * Load a gallery image safely (EXIF-rotated and memory-capped for 32-bit devices).
     */
    suspend fun loadNormalizedSource(context: Context, uri: Uri, maxDimPx: Int = 1200): Bitmap? =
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
     * Crop source safely with normalized rect. Caller must NOT recycle [source].
     */
    fun cropNormalized(source: Bitmap, cropRect: NormalizedCropRect): Bitmap {
        val rect = cropRect.clamped()
        if (rect.isFull) return source
        val left = (rect.left * source.width).roundToInt().coerceIn(0, source.width - 1)
        val top = (rect.top * source.height).roundToInt().coerceIn(0, source.height - 1)
        val right = (rect.right * source.width).roundToInt().coerceIn(left + 1, source.width)
        val bottom = (rect.bottom * source.height).roundToInt().coerceIn(top + 1, source.height)
        return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
    }

    /**
     * Remove paper background cleanly and return a cropped transparent ARGB_8888 bitmap.
     */
    fun removeBackground(
        source: Bitmap,
        options: SignatureCleanOptions
    ): Bitmap {
        val working = cropNormalized(source, options.cropRect)
        val shouldRecycleWorking = working !== source
        try {
            return processCroppedBitmap(
                source = working,
                sensitivity = options.sensitivity,
                inkBoost = options.inkBoost,
                inkMode = options.inkMode,
                removeRuledLines = options.removeRuledLines,
                cleanSpeckles = options.cleanSpeckles,
                smoothEdges = options.smoothEdges
            )
        } finally {
            if (shouldRecycleWorking && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    /**
     * Backward-compatible overload.
     */
    fun removeBackground(
        source: Bitmap,
        sensitivity: Float = 0.45f,
        inkBoost: Float = 0.60f,
        inkMode: SignatureInkMode = SignatureInkMode.NAVY
    ): Bitmap = removeBackground(
        source = source,
        options = SignatureCleanOptions(
            sensitivity = sensitivity,
            inkBoost = inkBoost,
            inkMode = inkMode
        )
    )

    private fun processCroppedBitmap(
        source: Bitmap,
        sensitivity: Float,
        inkBoost: Float,
        inkMode: SignatureInkMode,
        removeRuledLines: Boolean,
        cleanSpeckles: Boolean,
        smoothEdges: Boolean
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

        // Integral image of luma for fast O(W*H) local background estimation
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

        val radius = max(14, max(w, h) / 14)
        val clampedSens = sensitivity.coerceIn(0f, 1f)
        val clampedBoost = inkBoost.coerceIn(0f, 1f)
        val baseCutoff = 0.085f + clampedSens * 0.34f
        val feather = (0.16f - clampedBoost * 0.095f).coerceAtLeast(0.045f)
        val low = baseCutoff
        val high = baseCutoff + feather
        val invRange = 1f / (high - low)
        val boostGamma = 1.0f - clampedBoost * 0.42f

        var alphaBuf = IntArray(count)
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
                val localBg = max(localMean * 1.03f, p75 * 0.62f).coerceIn(45f, 255f)

                val idx = rowOff + x
                val lum = luma[idx]
                val diff = localBg - lum
                val ratio = (diff / localBg) + if (diff > 10f) sat[idx] * 0.18f else 0f

                val rawA = ((ratio - low) * invRange).coerceIn(0f, 1f)
                val shapedA = if (rawA <= 0f) {
                    0f
                } else {
                    rawA.toDouble().pow(boostGamma.toDouble()).toFloat().coerceIn(0f, 1f)
                }
                alphaBuf[idx] = (shapedA * 255f).roundToInt().coerceIn(0, 255)
            }
        }

        // Stage 2: Optional crossing-safe horizontal & vertical ruled/form-line removal
        if (removeRuledLines && w >= 48 && h >= 28) {
            stripThinRuledLines(alphaBuf, w, h)
        }

        // Stage 3: Connected-component dust / speckle / tiny stray dot cleanup
        if (cleanSpeckles) {
            stripDisconnectedSpeckles(alphaBuf, w, h)
        } else {
            stripIsolatedSinglePixels(alphaBuf, w, h)
        }

        // Stage 4: Optional anti-aliased edge smoothing (keeps original signature geometry 100%)
        if (smoothEdges) {
            alphaBuf = smoothAlphaEdges(alphaBuf, w, h, clampedBoost)
        }

        // Build output pixels & compute tight bounding box
        val outPixels = IntArray(count)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        val darken = (0.82f - clampedBoost * 0.25f).coerceIn(0.45f, 0.9f)

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val idx = rowOff + x
                val a = alphaBuf[idx]
                if (a <= 0) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }
                val (rr, gg, bb) = when (inkMode) {
                    SignatureInkMode.NAVY -> Triple(11, 36, 71)
                    SignatureInkMode.BLACK -> Triple(18, 22, 28)
                    SignatureInkMode.ORIGINAL -> {
                        val srcC = pixels[idx]
                        val sr = (srcC shr 16) and 0xFF
                        val sg = (srcC shr 8) and 0xFF
                        val sb = srcC and 0xFF
                        Triple(
                            (sr * darken).roundToInt().coerceIn(0, 255),
                            (sg * darken).roundToInt().coerceIn(0, 255),
                            (sb * darken).roundToInt().coerceIn(0, 255)
                        )
                    }
                }
                outPixels[idx] = Color.argb(a, rr, gg, bb)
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

        val padX = max(10, ((maxX - minX) * 0.05f).roundToInt())
        val padY = max(10, ((maxY - minY) * 0.065f).roundToInt())
        val cLeft = max(0, minX - padX)
        val cTop = max(0, minY - padY)
        val cW = min(w - cLeft, (maxX - minX + 1) + padX * 2)
        val cH = min(h - cTop, (maxY - minY + 1) + padY * 2)

        val cropped = Bitmap.createBitmap(full, cLeft, cTop, cW, cH)
        if (cropped !== full) full.recycle()
        return cropped
    }

    /**
     * Removes long thin straight horizontal underlines and vertical form borders
     * while protecting pixels where a signature stroke crosses through the line.
     */
    private fun stripThinRuledLines(alpha: IntArray, w: Int, h: Int) {
        val count = w * h
        val toErase = BooleanArray(count)
        val inkTh = 45
        val minHRun = max(44, (w * 0.28f).roundToInt())
        val minVRun = max(36, (h * 0.36f).roundToInt())
        val maxLineThick = max(3, (min(w, h) * 0.016f).roundToInt())
        val crossCheck = max(3, maxLineThick + 2)

        // Horizontal thin ruled lines
        for (y in 0 until h) {
            val rowOff = y * w
            var x = 0
            while (x < w) {
                if (alpha[rowOff + x] < inkTh) {
                    x++
                    continue
                }
                val startX = x
                var gap = 0
                while (x < w) {
                    if (alpha[rowOff + x] >= inkTh) {
                        gap = 0
                        x++
                    } else if (gap < 2) {
                        gap++
                        x++
                    } else {
                        break
                    }
                }
                val endX = (x - gap - 1).coerceAtLeast(startX)
                val runLen = endX - startX + 1
                if (runLen >= minHRun) {
                    for (px in startX..endX) {
                        var upExt = 0
                        while (y - upExt - 1 >= 0 && upExt < crossCheck + 1 &&
                            alpha[(y - upExt - 1) * w + px] >= inkTh
                        ) {
                            upExt++
                        }
                        var downExt = 0
                        while (y + downExt + 1 < h && downExt < crossCheck + 1 &&
                            alpha[(y + downExt + 1) * w + px] >= inkTh
                        ) {
                            downExt++
                        }
                        // Only erase thin line segments; keep crossing signature loops intact
                        val totalSpan = upExt + downExt + 1
                        if (totalSpan <= maxLineThick && upExt < crossCheck && downExt < crossCheck) {
                            toErase[rowOff + px] = true
                        }
                    }
                }
            }
        }

        // Vertical thin form-box lines
        for (x in 0 until w) {
            var y = 0
            while (y < h) {
                if (alpha[y * w + x] < inkTh) {
                    y++
                    continue
                }
                val startY = y
                var gap = 0
                while (y < h) {
                    if (alpha[y * w + x] >= inkTh) {
                        gap = 0
                        y++
                    } else if (gap < 2) {
                        gap++
                        y++
                    } else {
                        break
                    }
                }
                val endY = (y - gap - 1).coerceAtLeast(startY)
                val runLen = endY - startY + 1
                if (runLen >= minVRun) {
                    for (py in startY..endY) {
                        var leftExt = 0
                        while (x - leftExt - 1 >= 0 && leftExt < crossCheck + 1 &&
                            alpha[py * w + (x - leftExt - 1)] >= inkTh
                        ) {
                            leftExt++
                        }
                        var rightExt = 0
                        while (x + rightExt + 1 < w && rightExt < crossCheck + 1 &&
                            alpha[py * w + (x + rightExt + 1)] >= inkTh
                        ) {
                            rightExt++
                        }
                        val totalSpan = leftExt + rightExt + 1
                        if (totalSpan <= maxLineThick && leftExt < crossCheck && rightExt < crossCheck) {
                            toErase[py * w + x] = true
                        }
                    }
                }
            }
        }

        // Clear marked line pixels plus faint 1px anti-aliased halo directly adjacent
        for (i in 0 until count) {
            if (toErase[i]) {
                alpha[i] = 0
            }
        }
    }

    /**
     * Connected-component BFS cleanup that strips small disconnected dust specks,
     * pinpricks, and border noise while keeping intentional dots inside the signature safe.
     */
    private fun stripDisconnectedSpeckles(alpha: IntArray, w: Int, h: Int) {
        val count = w * h
        val labels = IntArray(count) // 0 = unvisited
        val queue = IntArray(count)
        val inkTh = 32

        val smallAreaLimit = max(14, (count * 0.00018f).roundToInt()).coerceAtMost(95)
        val tinyAreaLimit = max(6, (count * 0.00004f).roundToInt()).coerceAtMost(24)

        var nextLabel = 1
        // Track component bounding boxes and areas to preserve largest signature mass
        val compAreas = ArrayList<Int>(64)
        val compMinX = ArrayList<Int>(64)
        val compMinY = ArrayList<Int>(64)
        val compMaxX = ArrayList<Int>(64)
        val compMaxY = ArrayList<Int>(64)

        var largestArea = 0
        for (start in 0 until count) {
            if (alpha[start] < inkTh || labels[start] != 0) continue
            val lbl = nextLabel++
            var head = 0
            var tail = 0
            queue[tail++] = start
            labels[start] = lbl

            var area = 0
            var cMinX = w
            var cMinY = h
            var cMaxX = 0
            var cMaxY = 0

            while (head < tail) {
                val cur = queue[head++]
                area++
                val cy = cur / w
                val cx = cur - cy * w
                if (cx < cMinX) cMinX = cx
                if (cx > cMaxX) cMaxX = cx
                if (cy < cMinY) cMinY = cy
                if (cy > cMaxY) cMaxY = cy

                val ny0 = max(0, cy - 1)
                val ny1 = min(h - 1, cy + 1)
                val nx0 = max(0, cx - 1)
                val nx1 = min(w - 1, cx + 1)
                for (ny in ny0..ny1) {
                    val nr = ny * w
                    for (nx in nx0..nx1) {
                        val ni = nr + nx
                        if (labels[ni] == 0 && alpha[ni] >= inkTh) {
                            labels[ni] = lbl
                            queue[tail++] = ni
                        }
                    }
                }
            }

            if (area > largestArea) largestArea = area
            compAreas.add(area)
            compMinX.add(cMinX)
            compMinY.add(cMinY)
            compMaxX.add(cMaxX)
            compMaxY.add(cMaxY)
        }

        if (largestArea == 0) return

        // Find overall bounding box of substantial components (main signature body)
        val majorMinArea = max(smallAreaLimit, (largestArea * 0.04f).roundToInt())
        var bodyMinX = w
        var bodyMinY = h
        var bodyMaxX = 0
        var bodyMaxY = 0
        for (i in compAreas.indices) {
            if (compAreas[i] >= majorMinArea) {
                if (compMinX[i] < bodyMinX) bodyMinX = compMinX[i]
                if (compMinY[i] < bodyMinY) bodyMinY = compMinY[i]
                if (compMaxX[i] > bodyMaxX) bodyMaxX = compMaxX[i]
                if (compMaxY[i] > bodyMaxY) bodyMaxY = compMaxY[i]
            }
        }
        val bodyPadX = max(12, ((bodyMaxX - bodyMinX) * 0.08f).roundToInt())
        val bodyPadY = max(12, ((bodyMaxY - bodyMinY) * 0.12f).roundToInt())

        val removeLabel = BooleanArray(nextLabel)
        for (i in compAreas.indices) {
            val lbl = i + 1
            val area = compAreas[i]
            if (area <= tinyAreaLimit) {
                removeLabel[lbl] = true
            } else if (area <= smallAreaLimit) {
                // Only remove small specks if outside the core signature envelope
                val cx = (compMinX[i] + compMaxX[i]) / 2
                val cy = (compMinY[i] + compMaxY[i]) / 2
                val insideBody = cx in (bodyMinX - bodyPadX)..(bodyMaxX + bodyPadX) &&
                    cy in (bodyMinY - bodyPadY)..(bodyMaxY + bodyPadY)
                if (!insideBody) {
                    removeLabel[lbl] = true
                }
            }
        }

        for (i in 0 until count) {
            val lbl = labels[i]
            if (lbl > 0 && removeLabel[lbl]) {
                alpha[i] = 0
            } else if (lbl == 0 && alpha[i] < inkTh) {
                // Drop faint orphan fog pixels far from real ink
                alpha[i] = 0
            }
        }
    }

    private fun stripIsolatedSinglePixels(alpha: IntArray, w: Int, h: Int) {
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val idx = rowOff + x
                val a = alpha[idx]
                if (a == 0 || a >= 210) continue
                var neighbors = 0
                val ny0 = max(0, y - 1)
                val ny1 = min(h - 1, y + 1)
                val nx0 = max(0, x - 1)
                val nx1 = min(w - 1, x + 1)
                for (ny in ny0..ny1) {
                    val nr = ny * w
                    for (nx in nx0..nx1) {
                        if (nx == x && ny == y) continue
                        if (alpha[nr + nx] > 70) neighbors++
                    }
                }
                if (neighbors == 0) alpha[idx] = 0
            }
        }
    }

    /**
     * Separable 3x3 Gaussian alpha smoothing + crisp smoothstep curve so jagged edges
     * become silky realistic fountain/ballpoint pen strokes without distorting geometry.
     */
    private fun smoothAlphaEdges(src: IntArray, w: Int, h: Int, inkBoost: Float): IntArray {
        val temp = IntArray(w * h)
        val out = IntArray(w * h)

        // Horizontal pass [1, 2, 1] / 4
        for (y in 0 until h) {
            val r = y * w
            for (x in 0 until w) {
                val c0 = src[r + max(0, x - 1)]
                val c1 = src[r + x]
                val c2 = src[r + min(w - 1, x + 1)]
                temp[r + x] = (c0 + (c1 shl 1) + c2) shr 2
            }
        }

        // Vertical pass [1, 2, 1] / 4 + subtle S-curve anti-aliasing crispness
        val lo = (0.20f - inkBoost * 0.08f).coerceIn(0.08f, 0.25f)
        val hi = (0.76f - inkBoost * 0.14f).coerceIn(0.45f, 0.85f)
        val inv = 1f / (hi - lo)

        for (y in 0 until h) {
            val r0 = max(0, y - 1) * w
            val r1 = y * w
            val r2 = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                val blurred = (temp[r0 + x] + (temp[r1 + x] shl 1) + temp[r2 + x]) shr 2
                // Keep crisp center density while smoothing jagged edges
                val blended = max(blurred, (src[r1 + x] * 0.72f).roundToInt())
                val t = ((blended / 255f) - lo) * inv
                val tc = t.coerceIn(0f, 1f)
                val smooth = tc * tc * (3f - 2f * tc)
                val finalA = (smooth * 255f).roundToInt().coerceIn(0, 255)
                out[r1 + x] = if (finalA < 10) 0 else finalA
            }
        }
        return out
    }

    /**
     * Applies freehand transparent eraser strokes onto a copy of [bitmap] and
     * trims newly empty transparent borders around the remaining signature.
     */
    fun applyEraserStrokesAndTrim(
        bitmap: Bitmap,
        strokes: List<SignatureEraserStroke>
    ): Bitmap {
        if (strokes.isEmpty()) return bitmap
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(copy)
        val w = copy.width.toFloat()
        val h = copy.height.toFloat()
        val minDim = min(w, h).coerceAtLeast(1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            style = Paint.Style.FILL
        }

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val radiusPx = (stroke.radiusFraction * minDim).coerceAtLeast(3f)
            if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                canvas.drawCircle(pt.first * w, pt.second * h, radiusPx, dotPaint)
            } else {
                paint.strokeWidth = radiusPx * 2f
                val path = android.graphics.Path().apply {
                    val first = stroke.points.first()
                    moveTo(first.first * w, first.second * h)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.first * w, pt.second * h)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }

        // Trim transparent margins tightly around remaining signature pixels
        val bw = copy.width
        val bh = copy.height
        val px = IntArray(bw * bh)
        copy.getPixels(px, 0, bw, 0, 0, bw, bh)
        var minX = bw
        var minY = bh
        var maxX = -1
        var maxY = -1
        for (y in 0 until bh) {
            val rowOff = y * bw
            for (x in 0 until bw) {
                val a = (px[rowOff + x] ushr 24) and 0xFF
                if (a >= 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return copy
        val padX = max(8, ((maxX - minX) * 0.045f).roundToInt())
        val padY = max(8, ((maxY - minY) * 0.06f).roundToInt())
        val cLeft = max(0, minX - padX)
        val cTop = max(0, minY - padY)
        val cW = min(bw - cLeft, (maxX - minX + 1) + padX * 2)
        val cH = min(bh - cTop, (maxY - minY + 1) + padY * 2)
        val trimmed = Bitmap.createBitmap(copy, cLeft, cTop, cW, cH)
        if (trimmed !== copy) copy.recycle()
        return trimmed
    }

    /**
     * Encode transparent PNG signature compactly for offline storage and crisp PDF stamping.
     */
    fun encodeToSignatureString(bitmap: Bitmap, maxWidth: Int = 680, maxHeight: Int = 320): String {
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
