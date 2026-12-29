package com.example.scan.scanner

import android.graphics.Bitmap
import android.graphics.Color
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin, zero-dependency document edge detector.
 * Detects bright paper quadrilaterals against darker backgrounds via adaptive Otsu
 * thresholding + largest connected region + least-squares line intersection, with
 * a Sobel edge-energy fallback when contrast is subtle.
 */
object DocumentEdgeDetector {

    private const val TARGET_MAX_SIDE = 160

    fun detectFromBitmap(bitmap: Bitmap): DocumentQuad {
        val srcW = bitmap.width
        val srcH = bitmap.height
        if (srcW < 32 || srcH < 32) return DocumentQuad.fullFrame()

        val scale = TARGET_MAX_SIDE.toFloat() / max(srcW, srcH)
        val w = max(24, (srcW * scale).toInt())
        val h = max(24, (srcH * scale).toInt())

        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) {
            scaled.recycle()
        }

        val luma = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            luma[i] = (r * 77 + g * 150 + b * 29) shr 8
        }

        return detectFromLuma(luma, w, h)
    }

    /**
     * Fast detection directly from CameraX YUV_420_888 luminance (Y) plane.
     * Coordinates returned are already mapped into upright (rotated) normalized space.
     */
    fun detectFromYPlane(
        yBuffer: ByteBuffer,
        rowStride: Int,
        pixelStride: Int,
        imageWidth: Int,
        imageHeight: Int,
        rotationDegrees: Int,
    ): DocumentQuad {
        if (imageWidth < 32 || imageHeight < 32) return DocumentQuad.fullFrame()

        val scale = 128f / max(imageWidth, imageHeight)
        val sampleW = max(24, (imageWidth * scale).toInt())
        val sampleH = max(24, (imageHeight * scale).toInt())

        val rotNorm = ((rotationDegrees % 360) + 360) % 360
        val outW = if (rotNorm == 90 || rotNorm == 270) sampleH else sampleW
        val outH = if (rotNorm == 90 || rotNorm == 270) sampleW else sampleH

        val luma = IntArray(outW * outH)
        val bufferLimit = yBuffer.limit()

        for (oy in 0 until outH) {
            for (ox in 0 until outW) {
                val (sx, sy) = when (rotNorm) {
                    90 -> Pair(oy, sampleH - 1 - ox)
                    180 -> Pair(sampleW - 1 - ox, sampleH - 1 - oy)
                    270 -> Pair(sampleW - 1 - oy, ox)
                    else -> Pair(ox, oy)
                }
                val ix = ((sx.toLong() * imageWidth) / sampleW).toInt().coerceIn(0, imageWidth - 1)
                val iy = ((sy.toLong() * imageHeight) / sampleH).toInt().coerceIn(0, imageHeight - 1)
                val idx = iy * rowStride + ix * pixelStride
                luma[oy * outW + ox] = if (idx in 0 until bufferLimit) {
                    yBuffer.get(idx).toInt() and 0xFF
                } else {
                    128
                }
            }
        }

        return detectFromLuma(luma, outW, outH)
    }

    /**
     * Computes a compact 64-bit difference hash (dHash 9x8) from the CameraX Y plane.
     * Comparing two consecutive hashes via [hammingDistance] lets continuous multi-page
     * scanning detect whether the paper has actually changed or is still the same sheet.
     */
    fun computeDHashFromYPlane(
        yBuffer: ByteBuffer,
        rowStride: Int,
        pixelStride: Int,
        imageWidth: Int,
        imageHeight: Int,
        rotationDegrees: Int,
    ): Long {
        if (imageWidth < 16 || imageHeight < 16) return 0L
        val rotNorm = ((rotationDegrees % 360) + 360) % 360
        val cols = 9
        val rows = 8
        val grid = IntArray(cols * rows)
        val limit = yBuffer.limit()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val u = (c + 0.5f) / cols
                val v = (r + 0.5f) / rows
                val (sx, sy) = when (rotNorm) {
                    90 -> Pair(v, 1f - u)
                    180 -> Pair(1f - u, 1f - v)
                    270 -> Pair(1f - v, u)
                    else -> Pair(u, v)
                }
                val ix = (sx * (imageWidth - 1)).toInt().coerceIn(0, imageWidth - 1)
                val iy = (sy * (imageHeight - 1)).toInt().coerceIn(0, imageHeight - 1)
                val idx = iy * rowStride + ix * pixelStride
                grid[r * cols + c] = if (idx in 0 until limit) yBuffer.get(idx).toInt() and 0xFF else 128
            }
        }

        var hash = 0L
        var bit = 0
        for (r in 0 until rows) {
            for (c in 0 until 8) {
                if (grid[r * cols + c] > grid[r * cols + c + 1]) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    private fun detectFromLuma(rawLuma: IntArray, w: Int, h: Int): DocumentQuad {
        val smoothed = boxBlur3x3(rawLuma, w, h)

        // Primary: Bright-paper Otsu segmentation + largest component + contour fitting
        val brightQuad = detectBrightPaperQuad(smoothed, w, h)
        if (brightQuad != null && brightQuad.confidence >= 0.42f && brightQuad.isReasonable()) {
            return brightQuad
        }

        // Fallback: Edge-gradient envelope quad
        val edgeQuad = detectEdgeEnergyQuad(smoothed, w, h)
        if (edgeQuad != null && edgeQuad.confidence >= 0.35f && edgeQuad.isReasonable()) {
            return if (brightQuad != null && brightQuad.confidence > edgeQuad.confidence) {
                brightQuad
            } else {
                edgeQuad
            }
        }

        return brightQuad ?: DocumentQuad.fullFrame(inset = 0.06f).copy(confidence = 0f)
    }

    private fun boxBlur3x3(src: IntArray, w: Int, h: Int): IntArray {
        val dst = IntArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var sum = 0
                var count = 0
                for (yy in y0..y1) {
                    val row = yy * w
                    for (xx in x0..x1) {
                        sum += src[row + xx]
                        count++
                    }
                }
                dst[y * w + x] = sum / count
            }
        }
        return dst
    }

    private fun computeOtsuThreshold(luma: IntArray): Int {
        val hist = IntArray(256)
        for (v in luma) hist[v.coerceIn(0, 255)]++
        val total = luma.size.toDouble()
        var sum = 0.0
        for (i in 0..255) sum += i * hist[i]

        var sumB = 0.0
        var wB = 0.0
        var varMax = 0.0
        var threshold = 140

        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0.0) continue
            val wF = total - wB
            if (wF == 0.0) break
            sumB += t * hist[t]
            val mB = sumB / wB
            val mF = (sum - sumB) / wF
            val between = wB * wF * (mB - mF) * (mB - mF)
            if (between > varMax) {
                varMax = between
                threshold = t
            }
        }
        return threshold
    }

    private fun detectBrightPaperQuad(luma: IntArray, w: Int, h: Int): DocumentQuad? {
        val total = w * h
        val otsu = computeOtsuThreshold(luma)
        // Compute foreground/background separation strength
        var lowSum = 0L
        var lowCnt = 0
        var highSum = 0L
        var highCnt = 0
        for (v in luma) {
            if (v >= otsu) {
                highSum += v
                highCnt++
            } else {
                lowSum += v
                lowCnt++
            }
        }
        if (lowCnt == 0 || highCnt == 0) return null
        val contrastGap = (highSum / highCnt) - (lowSum / lowCnt)
        // Paper on a desk should have meaningful luminance separation
        if (contrastGap < 26) return null

        val mask = BooleanArray(total)
        val thresh = otsu.coerceIn(85, 225)
        for (i in 0 until total) {
            mask[i] = luma[i] >= thresh
        }

        // Largest connected component (preferring central pixels)
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var bestScore = -1f
        var bestPixels: IntArray? = null
        var bestBorderHits = 0
        var bestSize = 0

        val minComponentSize = (total * 0.07f).toInt()
        val cx = w * 0.5f
        val cy = h * 0.5f

        for (start in 0 until total) {
            if (!mask[start] || visited[start]) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = true
            var borderHits = 0
            var sumX = 0L
            var sumY = 0L

            while (head < tail) {
                val cur = queue[head++]
                val x = cur % w
                val y = cur / w
                sumX += x
                sumY += y
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) borderHits++

                if (x > 0 && mask[cur - 1] && !visited[cur - 1]) {
                    visited[cur - 1] = true
                    queue[tail++] = cur - 1
                }
                if (x < w - 1 && mask[cur + 1] && !visited[cur + 1]) {
                    visited[cur + 1] = true
                    queue[tail++] = cur + 1
                }
                if (y > 0 && mask[cur - w] && !visited[cur - w]) {
                    visited[cur - w] = true
                    queue[tail++] = cur - w
                }
                if (y < h - 1 && mask[cur + w] && !visited[cur + w]) {
                    visited[cur + w] = true
                    queue[tail++] = cur + w
                }
            }

            if (tail < minComponentSize) continue
            val areaRatio = tail.toFloat() / total
            if (areaRatio > 0.96f) continue

            val meanX = sumX.toFloat() / tail
            val meanY = sumY.toFloat() / tail
            val centerDist = hypot(meanX - cx, meanY - cy) / hypot(cx, cy)
            val centerWeight = (1.15f - centerDist * 0.5f).coerceIn(0.6f, 1.15f)
            val borderPenalty = if (borderHits > (w + h) * 0.7f) 0.55f else 1f
            val score = tail * centerWeight * borderPenalty

            if (score > bestScore) {
                bestScore = score
                bestSize = tail
                bestBorderHits = borderHits
                bestPixels = queue.copyOf(tail)
            }
        }

        val comp = bestPixels ?: return null
        val compMask = BooleanArray(total)
        for (idx in comp) compMask[idx] = true

        // Collect boundary points of the winning component
        val boundaryX = ArrayList<Float>(w * 4)
        val boundaryY = ArrayList<Float>(w * 4)
        for (idx in comp) {
            val x = idx % w
            val y = idx / w
            val isEdge = x == 0 || y == 0 || x == w - 1 || y == h - 1 ||
                !compMask[idx - 1] || !compMask[idx + 1] ||
                !compMask[idx - w] || !compMask[idx + w]
            if (isEdge) {
                boundaryX.add(x.toFloat())
                boundaryY.add(y.toFloat())
            }
        }
        if (boundaryX.size < 20) return null

        // Initial extreme 4 corners from boundary
        var tlIdx = 0
        var brIdx = 0
        var trIdx = 0
        var blIdx = 0
        var minSum = Float.MAX_VALUE
        var maxSum = -Float.MAX_VALUE
        var minDiff = Float.MAX_VALUE
        var maxDiff = -Float.MAX_VALUE

        for (i in boundaryX.indices) {
            val x = boundaryX[i]
            val y = boundaryY[i]
            val s = x + y
            val d = x - y
            if (s < minSum) { minSum = s; tlIdx = i }
            if (s > maxSum) { maxSum = s; brIdx = i }
            if (d > maxDiff) { maxDiff = d; trIdx = i }
            if (d < minDiff) { minDiff = d; blIdx = i }
        }

        var pTL = NormPoint(boundaryX[tlIdx], boundaryY[tlIdx])
        var pTR = NormPoint(boundaryX[trIdx], boundaryY[trIdx])
        var pBR = NormPoint(boundaryX[brIdx], boundaryY[brIdx])
        var pBL = NormPoint(boundaryX[blIdx], boundaryY[blIdx])

        // Refine corners by fitting straight lines along each side of the boundary
        val topPts = filterNearSegment(boundaryX, boundaryY, pTL, pTR, marginRatio = 0.14f)
        val rightPts = filterNearSegment(boundaryX, boundaryY, pTR, pBR, marginRatio = 0.14f)
        val bottomPts = filterNearSegment(boundaryX, boundaryY, pBR, pBL, marginRatio = 0.14f)
        val leftPts = filterNearSegment(boundaryX, boundaryY, pBL, pTL, marginRatio = 0.14f)

        val lTop = fitLine(topPts)
        val lRight = fitLine(rightPts)
        val lBottom = fitLine(bottomPts)
        val lLeft = fitLine(leftPts)

        if (lTop != null && lRight != null && lBottom != null && lLeft != null) {
            val nTL = intersect(lTop, lLeft)
            val nTR = intersect(lTop, lRight)
            val nBR = intersect(lBottom, lRight)
            val nBL = intersect(lBottom, lLeft)
            if (nTL != null && nTR != null && nBR != null && nBL != null) {
                val maxPad = max(w, h) * 0.08f
                val allInRange = listOf(nTL, nTR, nBR, nBL).all {
                    it.x in -maxPad..(w + maxPad) && it.y in -maxPad..(h + maxPad)
                }
                if (allInRange) {
                    pTL = nTL
                    pTR = nTR
                    pBR = nBR
                    pBL = nBL
                }
            }
        }

        val quad = DocumentQuad(
            topLeft = NormPoint(pTL.x / (w - 1), pTL.y / (h - 1)).clamped(),
            topRight = NormPoint(pTR.x / (w - 1), pTR.y / (h - 1)).clamped(),
            bottomRight = NormPoint(pBR.x / (w - 1), pBR.y / (h - 1)).clamped(),
            bottomLeft = NormPoint(pBL.x / (w - 1), pBL.y / (h - 1)).clamped(),
        )

        if (!quad.isReasonable()) return null

        val quadArea = quad.area()
        val fillRatio = (bestSize.toFloat() / total) / max(quadArea, 0.01f)
        val rectScore = fillRatio.coerceIn(0f, 1f)
        val areaScore = when {
            quadArea in 0.22f..0.85f -> 1f
            quadArea in 0.12f..0.93f -> 0.72f
            else -> 0.35f
        }
        val contrastScore = ((contrastGap - 20f) / 70f).coerceIn(0f, 1f)
        val angleScore = if (hasGoodAngles(quad)) 1f else 0.4f
        val borderPenalty = if (bestBorderHits > (w + h) * 0.65f) 0.5f else 1f

        val confidence = ((rectScore * 0.35f + areaScore * 0.25f + contrastScore * 0.25f + angleScore * 0.15f) * borderPenalty)
            .coerceIn(0f, 1f)

        return quad.copy(confidence = confidence)
    }

    private fun detectEdgeEnergyQuad(luma: IntArray, w: Int, h: Int): DocumentQuad? {
        val grad = IntArray(w * h)
        var maxGrad = 1
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val gx = -luma[(y - 1) * w + (x - 1)] + luma[(y - 1) * w + (x + 1)] -
                    2 * luma[y * w + (x - 1)] + 2 * luma[y * w + (x + 1)] -
                    luma[(y + 1) * w + (x - 1)] + luma[(y + 1) * w + (x + 1)]
                val gy = -luma[(y - 1) * w + (x - 1)] - 2 * luma[(y - 1) * w + x] -
                    luma[(y - 1) * w + (x + 1)] +
                    luma[(y + 1) * w + (x - 1)] + 2 * luma[(y + 1) * w + x] +
                    luma[(y + 1) * w + (x + 1)]
                val g = abs(gx) + abs(gy)
                grad[y * w + x] = g
                if (g > maxGrad) maxGrad = g
            }
        }
        val thresh = (maxGrad * 0.22f).toInt().coerceAtLeast(36)
        val edgeRows = IntArray(h)
        val edgeCols = IntArray(w)
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                if (grad[y * w + x] >= thresh) {
                    edgeRows[y]++
                    edgeCols[x]++
                }
            }
        }

        val top = findStrongestBand(edgeRows, 2, (h * 0.42f).toInt(), fromStart = true)
        val bottom = findStrongestBand(edgeRows, (h * 0.58f).toInt(), h - 3, fromStart = false)
        val left = findStrongestBand(edgeCols, 2, (w * 0.42f).toInt(), fromStart = true)
        val right = findStrongestBand(edgeCols, (w * 0.58f).toInt(), w - 3, fromStart = false)

        if (top < 0 || bottom < 0 || left < 0 || right < 0) return null
        val quad = DocumentQuad(
            topLeft = NormPoint(left.toFloat() / w, top.toFloat() / h).clamped(),
            topRight = NormPoint(right.toFloat() / w, top.toFloat() / h).clamped(),
            bottomRight = NormPoint(right.toFloat() / w, bottom.toFloat() / h).clamped(),
            bottomLeft = NormPoint(left.toFloat() / w, bottom.toFloat() / h).clamped(),
            confidence = 0.40f,
        )
        return if (quad.isReasonable()) quad else null
    }

    private fun findStrongestBand(counts: IntArray, start: Int, end: Int, fromStart: Boolean): Int {
        if (end <= start) return -1
        var bestVal = 0
        var bestIdx = -1
        val range = if (fromStart) start..end else end downTo start
        for (i in range) {
            val v = counts[i]
            if (v > bestVal) {
                bestVal = v
                bestIdx = i
            }
        }
        return if (bestVal >= 8) bestIdx else -1
    }

    private data class Line2D(val a: Float, val b: Float, val c: Float)

    private fun filterNearSegment(
        bx: List<Float>,
        by: List<Float>,
        p1: NormPoint,
        p2: NormPoint,
        marginRatio: Float,
    ): List<NormPoint> {
        val len = p1.distanceTo(p2)
        if (len < 4f) return emptyList()
        val dx = (p2.x - p1.x) / len
        val dy = (p2.y - p1.y) / len
        val maxDist = max(3f, len * 0.08f)
        val startT = len * marginRatio
        val endT = len * (1f - marginRatio)
        val out = ArrayList<NormPoint>()
        for (i in bx.indices) {
            val vx = bx[i] - p1.x
            val vy = by[i] - p1.y
            val proj = vx * dx + vy * dy
            if (proj in startT..endT) {
                val perp = abs(vx * (-dy) + vy * dx)
                if (perp <= maxDist) {
                    out.add(NormPoint(bx[i], by[i]))
                }
            }
        }
        return out
    }

    // Orthogonal (PCA) total least-squares line fit: a*x + b*y + c = 0
    private fun fitLine(pts: List<NormPoint>): Line2D? {
        if (pts.size < 6) return null
        var mx = 0.0
        var my = 0.0
        for (p in pts) { mx += p.x; my += p.y }
        mx /= pts.size
        my /= pts.size

        var sxx = 0.0
        var syy = 0.0
        var sxy = 0.0
        for (p in pts) {
            val dx = p.x - mx
            val dy = p.y - my
            sxx += dx * dx
            syy += dy * dy
            sxy += dx * dy
        }
        val theta = 0.5 * atan2(2.0 * sxy, sxx - syy)
        val nx = -kotlin.math.sin(theta).toFloat()
        val ny = kotlin.math.cos(theta).toFloat()
        val c = -(nx * mx.toFloat() + ny * my.toFloat())
        return Line2D(nx, ny, c)
    }

    private fun intersect(l1: Line2D, l2: Line2D): NormPoint? {
        val det = l1.a * l2.b - l2.a * l1.b
        if (abs(det) < 1e-4f) return null
        val x = (l1.b * l2.c - l2.b * l1.c) / det
        val y = (l2.a * l1.c - l1.a * l2.c) / det
        return NormPoint(x, y)
    }

    private fun hasGoodAngles(q: DocumentQuad): Boolean {
        val pts = q.asList()
        for (i in 0 until 4) {
            val prev = pts[(i + 3) % 4]
            val cur = pts[i]
            val next = pts[(i + 1) % 4]
            val v1x = prev.x - cur.x
            val v1y = prev.y - cur.y
            val v2x = next.x - cur.x
            val v2y = next.y - cur.y
            val n1 = hypot(v1x, v1y)
            val n2 = hypot(v2x, v2y)
            if (n1 < 0.05f || n2 < 0.05f) return false
            val cos = ((v1x * v2x + v1y * v2y) / (n1 * n2)).coerceIn(-1f, 1f)
            if (abs(cos) > 0.68f) return false // reject corners sharper than ~47 deg or wider than ~133 deg
        }
        return true
    }
}
