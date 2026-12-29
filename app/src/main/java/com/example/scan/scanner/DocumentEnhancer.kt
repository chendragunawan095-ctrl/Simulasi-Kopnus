package com.example.scan.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * High-speed on-device document perspective warp and illumination enhancement engine.
 * Removes uneven shadows, brightens paper background to crisp white, sharpens text,
 * and optimizes images for tiny high-quality PDF encoding.
 */
object DocumentEnhancer {

    fun loadOrientedBitmap(file: File, maxLongEdge: Int = 2200): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        var longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxLongEdge * 2) {
            sample *= 2
        }

        var raw: Bitmap? = null
        var attempt = 0
        while (raw == null && attempt < 4) {
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            raw = try {
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } catch (_: OutOfMemoryError) {
                sample *= 2
                null
            }
            attempt++
        }
        if (raw == null) return null
        val exifAngle = readExifRotation(file.absolutePath)
        val rotated = if (exifAngle != 0) rotateBitmap(raw, exifAngle) else raw
        if (rotated !== raw) raw.recycle()

        val curMax = max(rotated.width, rotated.height)
        return if (curMax > maxLongEdge) {
            val scale = maxLongEdge.toFloat() / curMax
            val scaled = Bitmap.createScaledBitmap(
                rotated,
                max(1, (rotated.width * scale).roundToInt()),
                max(1, (rotated.height * scale).roundToInt()),
                true,
            )
            if (scaled !== rotated) rotated.recycle()
            scaled
        } else {
            rotated
        }
    }

    private fun readExifRotation(path: String): Int {
        return runCatching {
            val exif = ExifInterface(path)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return src
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    /**
     * Straightens a tilted quadrilateral paper region into a crisp flat rectangle
     * using Matrix.setPolyToPoly perspective transformation.
     */
    fun warpPerspective(
        src: Bitmap,
        quad: DocumentQuad,
        rotationDegrees: Int = 0,
        maxLongEdge: Int = 2200,
    ): Bitmap {
        val w = src.width.toFloat()
        val h = src.height.toFloat()

        val srcPts = floatArrayOf(
            quad.topLeft.x * w, quad.topLeft.y * h,
            quad.topRight.x * w, quad.topRight.y * h,
            quad.bottomRight.x * w, quad.bottomRight.y * h,
            quad.bottomLeft.x * w, quad.bottomLeft.y * h,
        )

        val topW = hypot(srcPts[2] - srcPts[0], srcPts[3] - srcPts[1])
        val botW = hypot(srcPts[4] - srcPts[6], srcPts[5] - srcPts[7])
        val leftH = hypot(srcPts[6] - srcPts[0], srcPts[7] - srcPts[1])
        val rightH = hypot(srcPts[4] - srcPts[2], srcPts[5] - srcPts[3])

        var dstW = max(1f, (topW + botW) * 0.5f)
        var dstH = max(1f, (leftH + rightH) * 0.5f)

        val maxSide = max(dstW, dstH)
        if (maxSide > maxLongEdge) {
            val scale = maxLongEdge / maxSide
            dstW *= scale
            dstH *= scale
        }

        val outW = max(64, dstW.roundToInt())
        val outH = max(64, dstH.roundToInt())

        val dstPts = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat(),
        )

        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
        val warped = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(warped)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        if (ok) {
            canvas.drawBitmap(src, matrix, paint)
        } else {
            canvas.drawBitmap(
                src,
                android.graphics.Rect(0, 0, src.width, src.height),
                android.graphics.Rect(0, 0, outW, outH),
                paint,
            )
        }

        val normRot = ((rotationDegrees % 360) + 360) % 360
        return if (normRot != 0) {
            val rot = rotateBitmap(warped, normRot)
            if (rot !== warped) warped.recycle()
            rot
        } else {
            warped
        }
    }

    /**
     * Enhances a cropped document bitmap so shadows vanish, paper becomes bright & neat,
     * and text looks crisp while compressing cleanly into small PDFs.
     */
    fun enhance(
        src: Bitmap,
        filter: ScanFilter,
        brightness: Float = 0f,
        contrast: Float = 1.0f,
    ): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val out = IntArray(w * h)
        val brightShift = (brightness * 120f).roundToInt()

        when (filter) {
            ScanFilter.ORIGINAL -> {
                for (i in pixels.indices) {
                    val c = pixels[i]
                    val r = applyBC(Color.red(c), brightShift, contrast)
                    val g = applyBC(Color.green(c), brightShift, contrast)
                    val b = applyBC(Color.blue(c), brightShift, contrast)
                    out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }

            ScanFilter.AUTO -> {
                val bgField = buildBackgroundIlluminationGrid(pixels, w, h, gridSize = 28)
                val gridW = bgField.gridW
                val gridH = bgField.gridH
                val grid = bgField.values
                for (y in 0 until h) {
                    val gy = (y.toFloat() / max(1, h - 1)) * (gridH - 1)
                    val row = y * w
                    for (x in 0 until w) {
                        val gx = (x.toFloat() / max(1, w - 1)) * (gridW - 1)
                        val bg = sampleBilinear(grid, gridW, gridH, gx, gy).coerceAtLeast(52f)
                        val c = pixels[row + x]
                        val r0 = Color.red(c)
                        val g0 = Color.green(c)
                        val b0 = Color.blue(c)
                        val luma = (r0 * 77 + g0 * 150 + b0 * 29) shr 8

                        // Illumination normalization brightens shadowed paper to crisp white
                        val normFactor = (252f / bg).coerceIn(0.85f, 3.2f)
                        val nr = (r0 * normFactor).roundToInt().coerceIn(0, 255)
                        val ng = (g0 * normFactor).roundToInt().coerceIn(0, 255)
                        val nb = (b0 * normFactor).roundToInt().coerceIn(0, 255)

                        // Snap very bright near-paper pixels softly to pure white for neat look & tiny PDF
                        val nl = (nr * 77 + ng * 150 + nb * 29) shr 8
                        val finalContrast = contrast * 1.18f
                        val finalBright = brightShift + 10
                        var r = applyBC(nr, finalBright, finalContrast)
                        var g = applyBC(ng, finalBright, finalContrast)
                        var b = applyBC(nb, finalBright, finalContrast)

                        if (nl > 212 && isLowSaturation(r0, g0, b0, 36)) {
                            val blend = ((nl - 212) / 26f).coerceIn(0f, 1f)
                            r = (r + (255 - r) * blend).roundToInt()
                            g = (g + (255 - g) * blend).roundToInt()
                            b = (b + (255 - b) * blend).roundToInt()
                            if (r >= 242 && g >= 242 && b >= 242) {
                                r = 255
                                g = 255
                                b = 255
                            }
                        } else if (luma < 92) {
                            // Deepen dark ink slightly for crisp legibility
                            r = (r * 0.86f).roundToInt()
                            g = (g * 0.86f).roundToInt()
                            b = (b * 0.86f).roundToInt()
                        }
                        out[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }

            ScanFilter.MAGIC_COLOR -> {
                val bgField = buildBackgroundIlluminationGrid(pixels, w, h, gridSize = 24)
                val gridW = bgField.gridW
                val gridH = bgField.gridH
                val grid = bgField.values
                for (y in 0 until h) {
                    val gy = (y.toFloat() / max(1, h - 1)) * (gridH - 1)
                    val row = y * w
                    for (x in 0 until w) {
                        val gx = (x.toFloat() / max(1, w - 1)) * (gridW - 1)
                        val bg = sampleBilinear(grid, gridW, gridH, gx, gy).coerceAtLeast(60f)
                        val c = pixels[row + x]
                        val r0 = Color.red(c)
                        val g0 = Color.green(c)
                        val b0 = Color.blue(c)
                        val factor = (248f / bg).coerceIn(0.9f, 2.8f)

                        var r = (r0 * factor).coerceIn(0f, 255f)
                        var g = (g0 * factor).coerceIn(0f, 255f)
                        var b = (b0 * factor).coerceIn(0f, 255f)
                        val luma = r * 0.299f + g * 0.587f + b * 0.114f
                        val sat = 1.28f
                        r = luma + (r - luma) * sat
                        g = luma + (g - luma) * sat
                        b = luma + (b - luma) * sat

                        var fr = applyBC(r.roundToInt().coerceIn(0, 255), brightShift + 6, contrast * 1.16f)
                        var fg = applyBC(g.roundToInt().coerceIn(0, 255), brightShift + 6, contrast * 1.16f)
                        var fb = applyBC(b.roundToInt().coerceIn(0, 255), brightShift + 6, contrast * 1.16f)
                        if (fr >= 242 && fg >= 242 && fb >= 242 && isLowSaturation(r0, g0, b0, 28)) {
                            fr = 255
                            fg = 255
                            fb = 255
                        }
                        out[row + x] = (0xFF shl 24) or (fr shl 16) or (fg shl 8) or fb
                    }
                }
            }

            ScanFilter.GRAYSCALE -> {
                val bgField = buildBackgroundIlluminationGrid(pixels, w, h, gridSize = 28)
                val gridW = bgField.gridW
                val gridH = bgField.gridH
                val grid = bgField.values
                for (y in 0 until h) {
                    val gy = (y.toFloat() / max(1, h - 1)) * (gridH - 1)
                    val row = y * w
                    for (x in 0 until w) {
                        val gx = (x.toFloat() / max(1, w - 1)) * (gridW - 1)
                        val bg = sampleBilinear(grid, gridW, gridH, gx, gy).coerceAtLeast(52f)
                        val c = pixels[row + x]
                        val luma = (Color.red(c) * 77 + Color.green(c) * 150 + Color.blue(c) * 29) shr 8
                        val norm = (luma * 255f / bg).roundToInt().coerceIn(0, 255)
                        var v = applyBC(norm, brightShift + 8, contrast * 1.24f)
                        if (v > 220) v = 255
                        out[row + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                    }
                }
            }

            ScanFilter.BW_SHARP -> {
                val bgField = buildBackgroundIlluminationGrid(pixels, w, h, gridSize = 32)
                val gridW = bgField.gridW
                val gridH = bgField.gridH
                val grid = bgField.values
                for (y in 0 until h) {
                    val gy = (y.toFloat() / max(1, h - 1)) * (gridH - 1)
                    val row = y * w
                    for (x in 0 until w) {
                        val gx = (x.toFloat() / max(1, w - 1)) * (gridW - 1)
                        val bg = sampleBilinear(grid, gridW, gridH, gx, gy).coerceAtLeast(50f)
                        val c = pixels[row + x]
                        val luma = (Color.red(c) * 77 + Color.green(c) * 150 + Color.blue(c) * 29) shr 8
                        val rel = (luma / bg) + (brightness * 0.25f)
                        // Anti-aliased laser-clean ramp between dark ink and pure white paper
                        val hi = (0.83f - (contrast - 1f) * 0.14f).coerceIn(0.68f, 0.90f)
                        val lo = (hi - 0.17f).coerceIn(0.45f, hi - 0.08f)
                        val v = when {
                            rel >= hi -> 255
                            rel <= lo -> 16
                            else -> (16 + ((rel - lo) / (hi - lo)) * 239f).roundToInt().coerceIn(0, 255)
                        }
                        out[row + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                    }
                }
            }
        }

        // Fast noise-gated text edge sharpening so downsampled camera text reads laser-crisp
        val finalPixels = when (filter) {
            ScanFilter.AUTO -> sharpenTextEdges(out, w, h, amount = 0.34f, threshold = 10)
            ScanFilter.MAGIC_COLOR -> sharpenTextEdges(out, w, h, amount = 0.28f, threshold = 12)
            ScanFilter.GRAYSCALE -> sharpenTextEdges(out, w, h, amount = 0.38f, threshold = 10)
            ScanFilter.BW_SHARP -> out // already laser-ramped cleanly
            ScanFilter.ORIGINAL -> sharpenTextEdges(out, w, h, amount = 0.22f, threshold = 12)
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(finalPixels, 0, w, 0, 0, w, h)
        return result
    }

    /**
     * Lightweight adaptive unsharp mask using a 4-neighbor Laplacian kernel.
     * Gated by [threshold] so clean white paper remains 100% noise-free (keeping JPEG tiny)
     * while printed text and signatures become razor-sharp.
     */
    private fun sharpenTextEdges(
        src: IntArray,
        w: Int,
        h: Int,
        amount: Float,
        threshold: Int,
    ): IntArray {
        if (w < 3 || h < 3 || amount <= 0f) return src
        val dst = src.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            val up = row - w
            val dn = row + w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                // Skip pure white paper background for speed & maximum compression
                if (r == 255 && g == 255 && b == 255) continue

                val cL = src[idx - 1]
                val cR = src[idx + 1]
                val cU = src[up + x]
                val cD = src[dn + x]

                val lC = (r * 77 + g * 150 + b * 29) shr 8
                val lAvg = (
                    (((cL shr 16) and 0xFF) * 77 + ((cL shr 8) and 0xFF) * 150 + (cL and 0xFF) * 29) +
                        (((cR shr 16) and 0xFF) * 77 + ((cR shr 8) and 0xFF) * 150 + (cR and 0xFF) * 29) +
                        (((cU shr 16) and 0xFF) * 77 + ((cU shr 8) and 0xFF) * 150 + (cU and 0xFF) * 29) +
                        (((cD shr 16) and 0xFF) * 77 + ((cD shr 8) and 0xFF) * 150 + (cD and 0xFF) * 29)
                    ) shr 10

                val diff = lC - lAvg
                if (kotlin.math.abs(diff) <= threshold) continue

                val boost = (diff * amount).roundToInt()
                val nr = (r + boost).coerceIn(0, 255)
                val ng = (g + boost).coerceIn(0, 255)
                val nb = (b + boost).coerceIn(0, 255)
                dst[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return dst
    }

    private fun isLowSaturation(r: Int, g: Int, b: Int, maxDelta: Int): Boolean {
        val hi = max(r, max(g, b))
        val lo = min(r, min(g, b))
        return (hi - lo) <= maxDelta
    }

    private fun applyBC(value: Int, brightShift: Int, contrast: Float): Int {
        val c = ((value - 128) * contrast + 128f + brightShift).roundToInt()
        return c.coerceIn(0, 255)
    }

    private data class IlluminationGrid(val gridW: Int, val gridH: Int, val values: FloatArray)

    /**
     * Estimates paper illumination by sampling the 85th-percentile luminance inside
     * coarse tiles and smoothing across neighbors so shadows vanish without harming text.
     */
    private fun buildBackgroundIlluminationGrid(
        pixels: IntArray,
        w: Int,
        h: Int,
        gridSize: Int,
    ): IlluminationGrid {
        val aspect = w.toFloat() / max(1, h)
        val gridW = if (aspect >= 1f) gridSize else max(10, (gridSize * aspect).roundToInt())
        val gridH = if (aspect >= 1f) max(10, (gridSize / aspect).roundToInt()) else gridSize

        val rawGrid = FloatArray(gridW * gridH)
        val cellW = max(1, w / gridW)
        val cellH = max(1, h / gridH)
        val samples = IntArray(40)

        for (gy in 0 until gridH) {
            val yStart = (gy * h) / gridH
            val yEnd = min(h, yStart + cellH)
            for (gx in 0 until gridW) {
                val xStart = (gx * w) / gridW
                val xEnd = min(w, xStart + cellW)
                val stepY = max(1, (yEnd - yStart) / 6)
                val stepX = max(1, (xEnd - xStart) / 6)
                var count = 0
                var y = yStart
                while (y < yEnd && count < samples.size) {
                    var x = xStart
                    while (x < xEnd && count < samples.size) {
                        val c = pixels[y * w + x]
                        val l = (Color.red(c) * 77 + Color.green(c) * 150 + Color.blue(c) * 29) shr 8
                        samples[count++] = l
                        x += stepX
                    }
                    y += stepY
                }
                if (count == 0) {
                    rawGrid[gy * gridW + gx] = 220f
                } else {
                    samples.sort(0, count)
                    // 85th percentile captures paper background even when dark text fills half the tile
                    val idx = ((count - 1) * 0.85f).roundToInt().coerceIn(0, count - 1)
                    rawGrid[gy * gridW + gx] = samples[idx].toFloat()
                }
            }
        }

        // Smooth 3x3 twice for seamless shadow removal
        var current = rawGrid
        repeat(2) {
            val next = FloatArray(gridW * gridH)
            for (gy in 0 until gridH) {
                for (gx in 0 until gridW) {
                    var sum = 0f
                    var cnt = 0
                    for (dy in -1..1) {
                        val ny = (gy + dy).coerceIn(0, gridH - 1)
                        for (dx in -1..1) {
                            val nx = (gx + dx).coerceIn(0, gridW - 1)
                            sum += current[ny * gridW + nx]
                            cnt++
                        }
                    }
                    next[gy * gridW + gx] = sum / cnt
                }
            }
            current = next
        }

        return IlluminationGrid(gridW, gridH, current)
    }

    private fun sampleBilinear(grid: FloatArray, gw: Int, gh: Int, gx: Float, gy: Float): Float {
        val x0 = gx.toInt().coerceIn(0, gw - 1)
        val y0 = gy.toInt().coerceIn(0, gh - 1)
        val x1 = min(gw - 1, x0 + 1)
        val y1 = min(gh - 1, y0 + 1)
        val fx = (gx - x0).coerceIn(0f, 1f)
        val fy = (gy - y0).coerceIn(0f, 1f)

        val v00 = grid[y0 * gw + x0]
        val v10 = grid[y0 * gw + x1]
        val v01 = grid[y1 * gw + x0]
        val v11 = grid[y1 * gw + x1]

        val top = v00 + (v10 - v00) * fx
        val bot = v01 + (v11 - v01) * fx
        return top + (bot - top) * fy
    }
}
