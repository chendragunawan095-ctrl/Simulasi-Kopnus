package com.example.cam.engine

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Compact bilinearly-sampled anatomical face masks produced by on-device ML Kit Face Detection.
 *
 * Includes a normalized bounding box (`minU..maxU`, `minV..maxV`) covering all detected faces
 * so [BeautyFilterEngine] skips all mask/retouch work on background pixels.
 */
class FaceRetouchMasks(
    val width: Int,
    val height: Int,
    val skinMask: FloatArray,
    val faceOvalMask: FloatArray,
    val eyeDetailMask: FloatArray,
    val browDetailMask: FloatArray,
    val underEyeMask: FloatArray,
    val lipMask: FloatArray,
    /** Normalized union bounding box of all detected face ovals (with feather padding). */
    val minU: Float,
    val minV: Float,
    val maxU: Float,
    val maxV: Float,
    val hasSkinToneSample: Boolean,
    val avgSkinR: Float,
    val avgSkinG: Float,
    val avgSkinB: Float,
    val faceCount: Int,
)

object FaceMaskEngine {

    private const val DETECT_MAX_EDGE = 480
    private const val MASK_MAX_EDGE = 256
    private const val DETECT_TIMEOUT_MS = 1800L

    // Cached reusable detector eliminates ~300-800ms native model cold-start on every shutter tap
    @Volatile
    private var cachedDetector: FaceDetector? = null
    private val detectorLock = Any()
    private val warmedUp = AtomicBoolean(false)

    private fun getDetector(): FaceDetector {
        cachedDetector?.let { return it }
        return synchronized(detectorLock) {
            cachedDetector ?: run {
                val options = FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                    .setMinFaceSize(0.12f)
                    .build()
                FaceDetection.getClient(options).also { cachedDetector = it }
            }
        }
    }

    /**
     * Pre-initializes the native ML Kit FaceDetector graph once in the background after the
     * camera preview opens so the first shutter tap never freezes on model cold-start.
     */
    fun warmUp() {
        if (!warmedUp.compareAndSet(false, true)) return
        runCatching {
            val detector = getDetector()
            val tiny = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            val image = InputImage.fromBitmap(tiny, 0)
            detector.process(image)
                .addOnCompleteListener {
                    if (!tiny.isRecycled) tiny.recycle()
                }
        }.onFailure {
            warmedUp.set(false)
        }
    }

    /**
     * Runs bundled offline ML Kit Face Detection (contours only, fast mode) on an upright bitmap
     * and rasterizes compact feathered anatomical masks.
     */
    suspend fun detectMasks(source: Bitmap): FaceRetouchMasks? {
        if (source.width < 64 || source.height < 64) return null

        val probeScale = computeScale(source.width, source.height, DETECT_MAX_EDGE)
        val probeW = (source.width * probeScale).toInt().coerceAtLeast(1)
        val probeH = (source.height * probeScale).toInt().coerceAtLeast(1)
        val probe = if (probeScale < 0.999f) {
            Bitmap.createScaledBitmap(source, probeW, probeH, true)
        } else {
            source
        }

        val faces = try {
            withTimeoutOrNull(DETECT_TIMEOUT_MS) {
                detectFacesAsync(probe)
            }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        } finally {
            if (probe !== source) {
                probe.recycle()
            }
        }

        if (faces.isEmpty()) return null

        val maskScale = computeScale(source.width, source.height, MASK_MAX_EDGE)
        val maskW = (source.width * maskScale).toInt().coerceAtLeast(32)
        val maskH = (source.height * maskScale).toInt().coerceAtLeast(32)
        val toMaskX = maskW.toFloat() / probeW.toFloat()
        val toMaskY = maskH.toFloat() / probeH.toFloat()

        return buildMasks(
            source = source,
            faces = faces,
            maskW = maskW,
            maskH = maskH,
            toMaskX = toMaskX,
            toMaskY = toMaskY,
        )
    }

    private suspend fun detectFacesAsync(bitmap: Bitmap): List<Face> {
        val detector = getDetector()
        val image = InputImage.fromBitmap(bitmap, 0)

        return suspendCancellableCoroutine { cont ->
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (cont.isActive) cont.resume(faces)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    private fun buildMasks(
        source: Bitmap,
        faces: List<Face>,
        maskW: Int,
        maskH: Int,
        toMaskX: Float,
        toMaskY: Float,
    ): FaceRetouchMasks? {
        val faceOvalBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)
        val protectBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)
        val eyeBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)
        val browBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)
        val underEyeBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)
        val lipBmp = Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888)

        val faceOvalCanvas = Canvas(faceOvalBmp)
        val protectCanvas = Canvas(protectBmp)
        val eyeCanvas = Canvas(eyeBmp)
        val browCanvas = Canvas(browBmp)
        val underEyeCanvas = Canvas(underEyeBmp)
        val lipCanvas = Canvas(lipBmp)

        var validFaceCount = 0
        var unionMinX = maskW.toFloat()
        var unionMinY = maskH.toFloat()
        var unionMaxX = 0f
        var unionMaxY = 0f

        for (face in faces) {
            val box = RectF(
                face.boundingBox.left * toMaskX,
                face.boundingBox.top * toMaskY,
                face.boundingBox.right * toMaskX,
                face.boundingBox.bottom * toMaskY,
            )
            val faceSize = max(box.width(), box.height())
            if (faceSize < 12f) continue
            validFaceCount++

            val faceFeather = (faceSize * 0.065f).coerceIn(1.5f, 10f)
            val protectFeather = (faceSize * 0.025f).coerceIn(1.0f, 4.5f)
            val detailFeather = (faceSize * 0.020f).coerceIn(0.8f, 3.5f)
            val underEyeFeather = (faceSize * 0.045f).coerceIn(1.5f, 7f)

            val facePaint = blurredFillPaint(faceFeather)
            val protectPaint = blurredFillPaint(protectFeather)
            val detailPaint = blurredFillPaint(detailFeather)
            val underEyePaint = blurredFillPaint(underEyeFeather)

            // 1) Face oval (excludes background walls, hair, ears background, shirt)
            val facePts = face.getContour(FaceContour.FACE)?.points
            if (!facePts.isNullOrEmpty() && facePts.size >= 6) {
                val path = buildClosedPath(facePts, toMaskX, toMaskY)
                faceOvalCanvas.drawPath(path, facePaint)

                val topY = facePts.minOf { it.y * toMaskY }
                val botY = facePts.maxOf { it.y * toMaskY }
                val leftX = facePts.minOf { it.x * toMaskX }
                val rightX = facePts.maxOf { it.x * toMaskX }
                val fhH = (botY - topY) * 0.08f
                val foreheadRect = RectF(
                    leftX + (rightX - leftX) * 0.14f,
                    topY - fhH * 0.35f,
                    rightX - (rightX - leftX) * 0.14f,
                    topY + fhH * 1.15f,
                )
                faceOvalCanvas.drawOval(foreheadRect, facePaint)

                var neckBottomY = botY
                val chinPt = facePts.maxByOrNull { it.y }
                if (chinPt != null) {
                    val cx = chinPt.x * toMaskX
                    val cy = chinPt.y * toMaskY
                    val neckHalfW = (rightX - leftX) * 0.28f
                    val neckH = (botY - topY) * 0.26f
                    val neckRect = RectF(cx - neckHalfW, cy - neckH * 0.15f, cx + neckHalfW, cy + neckH)
                    faceOvalCanvas.drawOval(neckRect, blurredFillPaint(faceFeather * 1.35f))
                    neckBottomY = cy + neckH
                }

                val pad = faceFeather * 2.2f
                unionMinX = min(unionMinX, leftX - pad)
                unionMinY = min(unionMinY, topY - fhH - pad)
                unionMaxX = max(unionMaxX, rightX + pad)
                unionMaxY = max(unionMaxY, neckBottomY + pad)
            } else {
                faceOvalCanvas.drawOval(box, facePaint)
                val pad = faceFeather * 2.2f
                unionMinX = min(unionMinX, box.left - pad)
                unionMinY = min(unionMinY, box.top - pad)
                unionMaxX = max(unionMaxX, box.right + pad)
                unionMaxY = max(unionMaxY, box.bottom + pad)
            }

            // 2) Eyes (protect from blur + dedicated eye clarity/catchlight + under-eye lift)
            drawEyeRegions(
                face,
                toMaskX,
                toMaskY,
                faceSize,
                protectCanvas,
                protectPaint,
                eyeCanvas,
                detailPaint,
                underEyeCanvas,
                underEyePaint,
            )

            // 3) Eyebrows (protect from blur + crisp hair-strand sharpening)
            drawBrowRegion(
                face.getContour(FaceContour.LEFT_EYEBROW_TOP)?.points,
                face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM)?.points,
                toMaskX,
                toMaskY,
                faceSize,
                protectCanvas,
                protectPaint,
                browCanvas,
                detailPaint,
            )
            drawBrowRegion(
                face.getContour(FaceContour.RIGHT_EYEBROW_TOP)?.points,
                face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM)?.points,
                toMaskX,
                toMaskY,
                faceSize,
                protectCanvas,
                protectPaint,
                browCanvas,
                detailPaint,
            )

            // 4) Lips (protect texture + gentle natural healthy tone boost)
            val upperLip = buildLipPath(
                face.getContour(FaceContour.UPPER_LIP_TOP)?.points,
                face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points,
                toMaskX,
                toMaskY,
            )
            val lowerLip = buildLipPath(
                face.getContour(FaceContour.LOWER_LIP_TOP)?.points,
                face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points,
                toMaskX,
                toMaskY,
            )
            if (upperLip != null) {
                protectCanvas.drawPath(upperLip, protectPaint)
                lipCanvas.drawPath(upperLip, detailPaint)
            }
            if (lowerLip != null) {
                protectCanvas.drawPath(lowerLip, protectPaint)
                lipCanvas.drawPath(lowerLip, detailPaint)
            }

            // 5) Nostril / nose bottom edge protection
            val noseBottom = face.getContour(FaceContour.NOSE_BOTTOM)?.points
            if (!noseBottom.isNullOrEmpty() && noseBottom.size >= 3) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (faceSize * 0.042f).coerceIn(1.5f, 7f)
                    maskFilter = BlurMaskFilter(protectFeather, BlurMaskFilter.Blur.NORMAL)
                }
                protectCanvas.drawPath(buildOpenPath(noseBottom, toMaskX, toMaskY), strokePaint)
            }
        }

        val count = maskW * maskH
        val alphaScratch = IntArray(count)
        val faceOvalMask = extractChannelAlphaAndRecycle(faceOvalBmp, count, alphaScratch)
        val protectMask = extractChannelAlphaAndRecycle(protectBmp, count, alphaScratch)
        val eyeDetailMask = extractChannelAlphaAndRecycle(eyeBmp, count, alphaScratch)
        val browDetailMask = extractChannelAlphaAndRecycle(browBmp, count, alphaScratch)
        val underEyeMask = extractChannelAlphaAndRecycle(underEyeBmp, count, alphaScratch)
        val lipMask = extractChannelAlphaAndRecycle(lipBmp, count, alphaScratch)

        if (validFaceCount == 0) return null

        val skinMask = FloatArray(count) { i ->
            (faceOvalMask[i] * (1f - protectMask[i] * 0.96f)).coerceIn(0f, 1f)
        }

        // Sample average midtone skin RGB directly at mask resolution (fast ~64K px max)
        val sampleBmp = if (source.width != maskW || source.height != maskH) {
            Bitmap.createScaledBitmap(source, maskW, maskH, false)
        } else {
            source
        }
        val samplePx = IntArray(count)
        sampleBmp.getPixels(samplePx, 0, maskW, 0, 0, maskW, maskH)
        if (sampleBmp !== source) sampleBmp.recycle()

        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var samples = 0
        for (i in 0 until count step 2) {
            if (skinMask[i] < 0.72f) continue
            val px = samplePx[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val luma = 0.299f * r + 0.587f * g + 0.114f * b
            if (luma in 75f..215f && r > g && r > b) {
                sumR += r
                sumG += g
                sumB += b
                samples++
            }
        }

        val hasSample = samples >= 24
        val invW = 1f / max(1, maskW)
        val invH = 1f / max(1, maskH)

        return FaceRetouchMasks(
            width = maskW,
            height = maskH,
            skinMask = skinMask,
            faceOvalMask = faceOvalMask,
            eyeDetailMask = eyeDetailMask,
            browDetailMask = browDetailMask,
            underEyeMask = underEyeMask,
            lipMask = lipMask,
            minU = (unionMinX * invW).coerceIn(0f, 1f),
            minV = (unionMinY * invH).coerceIn(0f, 1f),
            maxU = (unionMaxX * invW).coerceIn(0f, 1f),
            maxV = (unionMaxY * invH).coerceIn(0f, 1f),
            hasSkinToneSample = hasSample,
            avgSkinR = if (hasSample) (sumR / samples).toFloat() else 0f,
            avgSkinG = if (hasSample) (sumG / samples).toFloat() else 0f,
            avgSkinB = if (hasSample) (sumB / samples).toFloat() else 0f,
            faceCount = validFaceCount,
        )
    }

    private fun drawEyeRegions(
        face: Face,
        toMaskX: Float,
        toMaskY: Float,
        faceSize: Float,
        protectCanvas: Canvas,
        protectPaint: Paint,
        eyeCanvas: Canvas,
        detailPaint: Paint,
        underEyeCanvas: Canvas,
        underEyePaint: Paint,
    ) {
        for (type in listOf(FaceContour.LEFT_EYE, FaceContour.RIGHT_EYE)) {
            val pts = face.getContour(type)?.points
            if (pts.isNullOrEmpty() || pts.size < 4) continue

            val minX = pts.minOf { it.x * toMaskX }
            val maxX = pts.maxOf { it.x * toMaskX }
            val minY = pts.minOf { it.y * toMaskY }
            val maxY = pts.maxOf { it.y * toMaskY }
            val eyeW = max(maxX - minX, faceSize * 0.08f)
            val eyeH = max(maxY - minY, eyeW * 0.42f)
            val cx = (minX + maxX) * 0.5f
            val cy = (minY + maxY) * 0.5f

            protectCanvas.drawOval(
                RectF(cx - eyeW * 0.68f, cy - eyeH * 0.85f, cx + eyeW * 0.68f, cy + eyeH * 0.72f),
                protectPaint,
            )
            eyeCanvas.drawOval(
                RectF(cx - eyeW * 0.74f, cy - eyeH * 0.90f, cx + eyeW * 0.74f, cy + eyeH * 0.78f),
                detailPaint,
            )
            underEyeCanvas.drawOval(
                RectF(cx - eyeW * 0.66f, cy + eyeH * 0.48f, cx + eyeW * 0.66f, cy + eyeH * 1.85f),
                underEyePaint,
            )
        }
    }

    private fun drawBrowRegion(
        topPts: List<PointF>?,
        bottomPts: List<PointF>?,
        toMaskX: Float,
        toMaskY: Float,
        faceSize: Float,
        protectCanvas: Canvas,
        protectPaint: Paint,
        browCanvas: Canvas,
        detailPaint: Paint,
    ) {
        if (topPts.isNullOrEmpty() && bottomPts.isNullOrEmpty()) return
        val combined = ArrayList<PointF>()
        if (!topPts.isNullOrEmpty()) combined.addAll(topPts)
        if (!bottomPts.isNullOrEmpty()) combined.addAll(bottomPts.reversed())

        if (combined.size >= 4) {
            val path = buildClosedPath(combined, toMaskX, toMaskY)
            protectCanvas.drawPath(path, protectPaint)
            browCanvas.drawPath(path, detailPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (faceSize * 0.025f).coerceIn(1.2f, 4.5f)
                maskFilter = BlurMaskFilter((faceSize * 0.015f).coerceIn(0.8f, 3f), BlurMaskFilter.Blur.NORMAL)
            }
            protectCanvas.drawPath(path, strokePaint)
            browCanvas.drawPath(path, strokePaint)
        }
    }

    private fun buildLipPath(
        topPts: List<PointF>?,
        bottomPts: List<PointF>?,
        toMaskX: Float,
        toMaskY: Float,
    ): Path? {
        if (topPts.isNullOrEmpty() && bottomPts.isNullOrEmpty()) return null
        val combined = ArrayList<PointF>()
        if (!topPts.isNullOrEmpty()) combined.addAll(topPts)
        if (!bottomPts.isNullOrEmpty()) combined.addAll(bottomPts.reversed())
        if (combined.size < 4) return null
        return buildClosedPath(combined, toMaskX, toMaskY)
    }

    private fun buildClosedPath(pts: List<PointF>, scaleX: Float, scaleY: Float): Path {
        val path = Path()
        path.moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val curr = pts[i]
            val dist = hypot((curr.x - prev.x).toDouble(), (curr.y - prev.y).toDouble())
            if (dist < 0.01) continue
            path.lineTo(curr.x * scaleX, curr.y * scaleY)
        }
        path.close()
        return path
    }

    private fun buildOpenPath(pts: List<PointF>, scaleX: Float, scaleY: Float): Path {
        val path = Path()
        path.moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
        for (i in 1 until pts.size) {
            path.lineTo(pts[i].x * scaleX, pts[i].y * scaleY)
        }
        return path
    }

    private fun blurredFillPaint(radius: Float): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            if (radius > 0.5f) {
                maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
            }
        }
    }

    private fun extractChannelAlphaAndRecycle(
        bmp: Bitmap,
        count: Int,
        scratch: IntArray,
    ): FloatArray {
        bmp.getPixels(scratch, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        bmp.recycle()
        return FloatArray(count) { i ->
            ((scratch[i] ushr 24) and 0xFF) / 255f
        }
    }

    private fun computeScale(width: Int, height: Int, maxEdge: Int): Float {
        val largest = max(width, height)
        if (largest <= maxEdge) return 1f
        return abs(maxEdge.toFloat() / largest.toFloat()).coerceIn(0.05f, 1f)
    }
}
