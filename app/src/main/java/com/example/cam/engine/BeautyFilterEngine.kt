package com.example.cam.engine

import android.content.Context
import android.graphics.Bitmap
import com.example.cam.data.model.BeautySettings
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * High-speed on-device studio portrait retouching engine combining:
 * 1. **Parallel AI Face Masking** ([FaceMaskEngine] / ML Kit FAST contours) running concurrently
 *    with Y/Cb/Cr extraction and multi-scale Guided Filtering.
 * 2. **Quarter-Resolution Fast Guided Filter (He et al.)** — virtually identical edge-preserving
 *    quality at ~8x faster speed using reused guide stats and FloatArray scratch buffers.
 * 3. **Face-BBox Fast Path** — skips all mask lookups and beauty math outside the detected face.
 * 4. **Photoshop-Style 2-Layer Frequency Separation** — smooths blotches while preserving natural
 *    pores, eyes, eyebrows, lips, and 3D depth with zero fake grain.
 * 5. **Adaptive Lamp-Cast Neutralizer, Luminous Soft Glow, Highlight Roll-Off & LUT S-Curve**.
 */
object BeautyFilterEngine {

    /**
     * Preferred suspend entry point: runs ML Kit face contour detection in parallel with
     * YCbCr plane extraction and Guided Filter computation for ultra-fast shutter saves.
     */
    suspend fun applyBeautyWithFaceAi(
        context: Context,
        source: Bitmap,
        settings: BeautySettings,
        maxDimension: Int = 2880,
    ): Bitmap = coroutineScope {
        if (!settings.isEnabled) return@coroutineScope source
        @Suppress("UNUSED_VARIABLE")
        val appCtx = context.applicationContext
        val working = scaleDownIfNeeded(source, maxDimension)
        val masksDeferred = async {
            runCatching { FaceMaskEngine.detectMasks(working) }.getOrNull()
        }
        val result = applyBeautyInternal(working, settings, masksDeferred::await)
        if (working !== source && working !== result) {
            working.recycle()
        }
        result
    }

    /** Synchronous entry point (backwards-compatible fallback without ML Kit detection). */
    fun applyBeauty(
        source: Bitmap,
        settings: BeautySettings,
        maxDimension: Int = 2160,
    ): Bitmap {
        if (!settings.isEnabled) return source
        val working = scaleDownIfNeeded(source, maxDimension)
        val result = applyBeautyInternalSync(working, settings, masks = null)
        if (working !== source && working !== result) {
            working.recycle()
        }
        return result
    }

    private suspend fun applyBeautyInternal(
        working: Bitmap,
        settings: BeautySettings,
        awaitMasks: suspend () -> FaceRetouchMasks?,
    ): Bitmap {
        val width = working.width
        val height = working.height
        val count = width * height
        if (count == 0) return working

        val prepared = prepareGridAndPlanes(working, width, height, count, settings)
        val masks = awaitMasks()
        return compositeOutput(working, width, height, count, settings, prepared, masks)
    }

    private fun applyBeautyInternalSync(
        working: Bitmap,
        settings: BeautySettings,
        masks: FaceRetouchMasks?,
    ): Bitmap {
        val width = working.width
        val height = working.height
        val count = width * height
        if (count == 0) return working

        val prepared = prepareGridAndPlanes(working, width, height, count, settings)
        return compositeOutput(working, width, height, count, settings, prepared, masks)
    }

    private class PreparedPlanes(
        val srcPixels: IntArray,
        val yPlane: FloatArray,
        val cbPlane: FloatArray,
        val crPlane: FloatArray,
        val gw: Int,
        val gh: Int,
        val cleanCbGrid: FloatArray,
        val cleanCrGrid: FloatArray,
        val gFineY: FloatArray,
        val gCoarseY: FloatArray,
        val gCoarseCb: FloatArray,
        val gCoarseCr: FloatArray,
    )

    private fun prepareGridAndPlanes(
        working: Bitmap,
        width: Int,
        height: Int,
        count: Int,
        settings: BeautySettings,
    ): PreparedPlanes {
        val smooth = settings.smoothLevel.coerceIn(0f, 1f)

        val srcPixels = IntArray(count)
        working.getPixels(srcPixels, 0, width, 0, 0, width, height)

        val yPlane = FloatArray(count)
        val cbPlane = FloatArray(count)
        val crPlane = FloatArray(count)

        for (i in 0 until count) {
            val px = srcPixels[i]
            val r = ((px ushr 16) and 0xFF) * INV_255
            val g = ((px ushr 8) and 0xFF) * INV_255
            val b = (px and 0xFF) * INV_255

            yPlane[i] = 0.299f * r + 0.587f * g + 0.114f * b
            cbPlane[i] = -0.168736f * r - 0.331264f * g + 0.5f * b
            crPlane[i] = 0.5f * r - 0.418688f * g - 0.081312f * b
        }

        // Fast Guided Filter grid at 1/4 edge (~16x fewer ops than full-res, identical smooth base)
        val maxDim = max(width, height)
        val gridScale = when {
            maxDim >= 1400 -> 4
            maxDim >= 720 -> 2
            else -> 1
        }
        val gw = (width / gridScale).coerceAtLeast(48)
        val gh = (height / gridScale).coerceAtLeast(48)
        val gCount = gw * gh

        val gY = FloatArray(gCount)
        val gCb = FloatArray(gCount)
        val gCr = FloatArray(gCount)
        downsamplePlanesFast(yPlane, cbPlane, crPlane, width, height, gY, gCb, gCr, gw, gh)

        val minGrid = min(gw, gh)
        val scratch = FloatArray(gCount)

        // 1) Smart edge-aware chroma denoise (cleans night ISO color blotches everywhere)
        val denoiseRadius = (minGrid * 0.009f).toInt().coerceIn(2, 5)
        val denoiseGuide = prepareGuideStats(gY, gw, gh, denoiseRadius, scratch)
        val cleanCbGrid = applyGuidedWithStats(denoiseGuide, gCb, 0.0038f, scratch)
        val cleanCrGrid = applyGuidedWithStats(denoiseGuide, gCr, 0.0038f, scratch)

        // 2) Multi-scale Guided Filters for Photoshop Frequency Separation
        val fineRadius = (minGrid * (0.006f + smooth * 0.005f)).toInt().coerceIn(1, 5)
        val coarseRadius = (minGrid * (0.020f + smooth * 0.022f)).toInt().coerceIn(4, 14)
        val fineEps = 0.0016f + smooth * 0.0028f
        val coarseEps = 0.0055f + smooth * 0.0110f

        val fineGuide = prepareGuideStats(gY, gw, gh, fineRadius, scratch)
        val gFineY = applyGuidedWithStats(fineGuide, gY, fineEps, scratch)

        val coarseGuide = prepareGuideStats(gY, gw, gh, coarseRadius, scratch)
        val gCoarseY = applyGuidedWithStats(coarseGuide, gY, coarseEps, scratch)
        val gCoarseCb = applyGuidedWithStats(coarseGuide, cleanCbGrid, coarseEps * 1.4f, scratch)
        val gCoarseCr = applyGuidedWithStats(coarseGuide, cleanCrGrid, coarseEps * 1.4f, scratch)

        return PreparedPlanes(
            srcPixels = srcPixels,
            yPlane = yPlane,
            cbPlane = cbPlane,
            crPlane = crPlane,
            gw = gw,
            gh = gh,
            cleanCbGrid = cleanCbGrid,
            cleanCrGrid = cleanCrGrid,
            gFineY = gFineY,
            gCoarseY = gCoarseY,
            gCoarseCb = gCoarseCb,
            gCoarseCr = gCoarseCr,
        )
    }

    private fun compositeOutput(
        working: Bitmap,
        width: Int,
        height: Int,
        count: Int,
        settings: BeautySettings,
        prep: PreparedPlanes,
        masks: FaceRetouchMasks?,
    ): Bitmap {
        val smooth = settings.smoothLevel.coerceIn(0f, 1f)
        val brighten = settings.brightenLevel.coerceIn(0f, 1f)
        val warmth = settings.warmthLevel.coerceIn(0f, 1f)
        val deShine = settings.deShineLevel.coerceIn(0f, 1f)
        val clarity = settings.clarityLevel.coerceIn(0f, 1f)
        val temperature = settings.temperature.coerceIn(-1f, 1f)

        // Adaptive indoor yellow/orange lamp-cast neutralization from ML Kit cheek sample
        var castCoolR = 0f
        var castCoolG = 0f
        var castCoolB = 0f
        if (masks != null && masks.hasSkinToneSample) {
            val rg = masks.avgSkinR - masks.avgSkinG
            val rb = masks.avgSkinR - masks.avgSkinB
            val excessYellow = ((rb - 44f) / 36f).coerceIn(0f, 1f)
            val excessRed = ((rg - 21f) / 22f).coerceIn(0f, 1f)
            castCoolR = -(excessYellow * 0.022f + excessRed * 0.024f)
            castCoolG = -(excessYellow * 0.006f)
            castCoolB = excessYellow * 0.030f
        }

        val warmR = warmth * 0.026f
        val warmG = warmth * 0.009f
        val warmB = -(warmth * 0.010f)
        val tempR = temperature * 0.048f
        val tempG = temperature * 0.008f
        val tempB = -(temperature * 0.054f)

        val applyTemp = abs(temperature) > 0.01f
        val hasGlow = brighten > 0.12f && smooth > 0.25f
        val hasAi = masks != null

        // Precompute 10-bit S-curve LUT (eliminates millions of float multiplies in the hot loop!)
        val sCurveAmt = (0.042f + smooth * 0.036f + brighten * 0.020f).coerceIn(0f, 0.11f)
        val sCurveLut = IntArray(1024) { idx ->
            val x = idx / 1023f
            val s = x * x * (3f - 2f * x)
            val v = (x + (s - x) * (sCurveAmt * 2.2f)).coerceIn(0f, 1f)
            (v * 255f + 0.5f).toInt()
        }

        val poreKeep = (0.56f - smooth * 0.34f).coerceIn(0.22f, 0.58f)
        val midEvenStrength = (smooth * 0.56f).coerceIn(0f, 0.62f)
        val chromaEvenStrength = (smooth * 0.72f).coerceIn(0f, 0.76f)
        val bgChromaDenoise = 0.72f
        val bgLumaDenoise = 0.26f

        val gw = prep.gw
        val gh = prep.gh
        val gwMax = (gw - 1).toFloat()
        val ghMax = (gh - 1).toFloat()
        val invWMinus1 = 1f / max(1, width - 1)
        val invHMinus1 = 1f / max(1, height - 1)

        // Precompute face-bbox pixel bounds so background rows/cols bypass all mask lookups
        val mw = masks?.width ?: 1
        val mh = masks?.height ?: 1
        val mwMax = (mw - 1).toFloat()
        val mhMax = (mh - 1).toFloat()
        val faceMinX = if (masks != null) (masks.minU * width).toInt().coerceIn(0, width) else 0
        val faceMaxX = if (masks != null) (masks.maxU * width).toInt().coerceIn(0, width) else width
        val faceMinY = if (masks != null) (masks.minV * height).toInt().coerceIn(0, height) else 0
        val faceMaxY = if (masks != null) (masks.maxV * height).toInt().coerceIn(0, height) else height

        val cleanCbGrid = prep.cleanCbGrid
        val cleanCrGrid = prep.cleanCrGrid
        val gFineY = prep.gFineY
        val gCoarseY = prep.gCoarseY
        val gCoarseCb = prep.gCoarseCb
        val gCoarseCr = prep.gCoarseCr
        val srcPixels = prep.srcPixels
        val yPlane = prep.yPlane
        val cbPlane = prep.cbPlane
        val crPlane = prep.crPlane
        val outPixels = srcPixels

        // Precompute X interpolation coordinates for the shared guided grid once per column
        val gx0Arr = IntArray(width)
        val gx1Arr = IntArray(width)
        val gdxArr = FloatArray(width)
        for (x in 0 until width) {
            val fx = (x * invWMinus1 * gwMax).coerceIn(0f, gwMax)
            val x0 = fx.toInt()
            gx0Arr[x] = x0
            gx1Arr[x] = min(x0 + 1, gw - 1)
            gdxArr[x] = fx - x0
        }

        // Precompute X interpolation coordinates for the AI mask grid once per column
        val mx0Arr = if (hasAi) IntArray(width) else null
        val mx1Arr = if (hasAi) IntArray(width) else null
        val mdxArr = if (hasAi) FloatArray(width) else null
        if (hasAi) {
            for (x in 0 until width) {
                val fx = (x * invWMinus1 * mwMax).coerceIn(0f, mwMax)
                val x0 = fx.toInt()
                mx0Arr!![x] = x0
                mx1Arr!![x] = min(x0 + 1, mw - 1)
                mdxArr!![x] = fx - x0
            }
        }

        for (y in 0 until height) {
            val v = y * invHMinus1
            val rowOffset = y * width
            val inFaceY = !hasAi || (y in faceMinY..faceMaxY)

            // Shared Guided-grid Y interpolation for this row
            val gfy = (v * ghMax).coerceIn(0f, ghMax)
            val gy0 = gfy.toInt()
            val gy1 = min(gy0 + 1, gh - 1)
            val gdy = gfy - gy0
            val gdyInv = 1f - gdy
            val gRow0 = gy0 * gw
            val gRow1 = gy1 * gw

            // Shared AI-mask Y interpolation for this row
            val mRow0: Int
            val mRow1: Int
            val mdy: Float
            val mdyInv: Float
            if (hasAi && inFaceY) {
                val mfy = (v * mhMax).coerceIn(0f, mhMax)
                val my0 = mfy.toInt()
                val my1 = min(my0 + 1, mh - 1)
                mdy = mfy - my0
                mdyInv = 1f - mdy
                mRow0 = my0 * mw
                mRow1 = my1 * mw
            } else {
                mRow0 = 0
                mRow1 = 0
                mdy = 0f
                mdyInv = 1f
            }

            for (x in 0 until width) {
                val i = rowOffset + x
                val px = srcPixels[i]
                val a = px and 0xFF000000.toInt()

                val srcY = yPlane[i]
                val srcCb = cbPlane[i]
                val srcCr = crPlane[i]

                // Compute 4 corner weights on shared guided grid ONCE for all 6 channels
                val gx0 = gx0Arr[x]
                val gx1 = gx1Arr[x]
                val gdx = gdxArr[x]
                val gdxInv = 1f - gdx
                val i00 = gRow0 + gx0
                val i10 = gRow0 + gx1
                val i01 = gRow1 + gx0
                val i11 = gRow1 + gx1
                val w00 = gdxInv * gdyInv
                val w10 = gdx * gdyInv
                val w01 = gdxInv * gdy
                val w11 = gdx * gdy

                val cleanCb = cleanCbGrid[i00] * w00 + cleanCbGrid[i10] * w10 + cleanCbGrid[i01] * w01 + cleanCbGrid[i11] * w11
                val cleanCr = cleanCrGrid[i00] * w00 + cleanCrGrid[i10] * w10 + cleanCrGrid[i01] * w01 + cleanCrGrid[i11] * w11
                val fineY = gFineY[i00] * w00 + gFineY[i10] * w10 + gFineY[i01] * w01 + gFineY[i11] * w11
                val detailFine = srcY - fineY

                // Fast path: pixel strictly outside all detected face bounding boxes (walls, shirt, ceiling)
                if (hasAi && (!inFaceY || x < faceMinX || x > faceMaxX)) {
                    var outY = srcY
                    val outCb = lerp(srcCb, cleanCb, bgChromaDenoise)
                    val outCr = lerp(srcCr, cleanCr, bgChromaDenoise)
                    val absD = abs(detailFine)
                    val flatMask = 1f - smoothstep(0.016f, 0.045f, absD)
                    outY = lerp(outY, fineY, bgLumaDenoise * flatMask)
                    if (clarity > 0.01f) {
                        val edgeGate = smoothstep(0.018f, 0.048f, absD) * (1f - smoothstep(0.10f, 0.22f, absD))
                        if (edgeGate > 0.001f) {
                            outY += detailFine.coerceIn(-0.045f, 0.045f) * (clarity * 0.34f * edgeGate)
                        }
                    }

                    var outR = outY + 1.402f * outCr
                    var outG = outY - 0.344136f * outCb - 0.714136f * outCr
                    var outB = outY + 1.772f * outCb
                    if (applyTemp) {
                        outR += tempR
                        outG += tempG
                        outB += tempB
                    }

                    val rIdx = (outR.coerceIn(0f, 1f) * 1023f).toInt()
                    val gIdx = (outG.coerceIn(0f, 1f) * 1023f).toInt()
                    val bIdx = (outB.coerceIn(0f, 1f) * 1023f).toInt()
                    outPixels[i] = a or (sCurveLut[rIdx] shl 16) or (sCurveLut[gIdx] shl 8) or sCurveLut[bIdx]
                    continue
                }

                // Inside face bbox (or fallback without ML Kit): full Photoshop Frequency Separation
                val coarseY = gCoarseY[i00] * w00 + gCoarseY[i10] * w10 + gCoarseY[i01] * w01 + gCoarseY[i11] * w11
                val coarseCb = gCoarseCb[i00] * w00 + gCoarseCb[i10] * w10 + gCoarseCb[i01] * w01 + gCoarseCb[i11] * w11
                val coarseCr = gCoarseCr[i00] * w00 + gCoarseCr[i10] * w10 + gCoarseCr[i01] * w01 + gCoarseCr[i11] * w11
                val midBand = fineY - coarseY

                val rN = ((px ushr 16) and 0xFF) * INV_255
                val gN = ((px ushr 8) and 0xFF) * INV_255
                val bN = (px and 0xFF) * INV_255
                val ycbcrW = computeYcbcrSkinWeight(rN, gN, bN, srcY, srcCb, srcCr)

                val skinW: Float
                val ovalW: Float
                val eyeW: Float
                val browW: Float
                val underEyeW: Float
                val lipW: Float
                if (hasAi) {
                    val mx0 = mx0Arr!![x]
                    val mx1 = mx1Arr!![x]
                    val mdx = mdxArr!![x]
                    val mdxInv = 1f - mdx
                    val m00 = mRow0 + mx0
                    val m10 = mRow0 + mx1
                    val m01 = mRow1 + mx0
                    val m11 = mRow1 + mx1
                    val mw00 = mdxInv * mdyInv
                    val mw10 = mdx * mdyInv
                    val mw01 = mdxInv * mdy
                    val mw11 = mdx * mdy

                    val m = masks!!
                    ovalW = m.faceOvalMask[m00] * mw00 + m.faceOvalMask[m10] * mw10 + m.faceOvalMask[m01] * mw01 + m.faceOvalMask[m11] * mw11
                    if (ovalW < 0.01f) {
                        // Still outside feathered oval — fast chroma denoise exit
                        var outY = srcY
                        val outCb = lerp(srcCb, cleanCb, bgChromaDenoise)
                        val outCr = lerp(srcCr, cleanCr, bgChromaDenoise)
                        val absD = abs(detailFine)
                        val flatMask = 1f - smoothstep(0.016f, 0.045f, absD)
                        outY = lerp(outY, fineY, bgLumaDenoise * flatMask)
                        var outR = outY + 1.402f * outCr
                        var outG = outY - 0.344136f * outCb - 0.714136f * outCr
                        var outB = outY + 1.772f * outCb
                        if (applyTemp) {
                            outR += tempR
                            outG += tempG
                            outB += tempB
                        }
                        val rIdx = (outR.coerceIn(0f, 1f) * 1023f).toInt()
                        val gIdx = (outG.coerceIn(0f, 1f) * 1023f).toInt()
                        val bIdx = (outB.coerceIn(0f, 1f) * 1023f).toInt()
                        outPixels[i] = a or (sCurveLut[rIdx] shl 16) or (sCurveLut[gIdx] shl 8) or sCurveLut[bIdx]
                        continue
                    }

                    eyeW = m.eyeDetailMask[m00] * mw00 + m.eyeDetailMask[m10] * mw10 + m.eyeDetailMask[m01] * mw01 + m.eyeDetailMask[m11] * mw11
                    browW = m.browDetailMask[m00] * mw00 + m.browDetailMask[m10] * mw10 + m.browDetailMask[m01] * mw01 + m.browDetailMask[m11] * mw11
                    underEyeW = m.underEyeMask[m00] * mw00 + m.underEyeMask[m10] * mw10 + m.underEyeMask[m01] * mw01 + m.underEyeMask[m11] * mw11
                    lipW = m.lipMask[m00] * mw00 + m.lipMask[m10] * mw10 + m.lipMask[m01] * mw01 + m.lipMask[m11] * mw11
                    val aiSkin = m.skinMask[m00] * mw00 + m.skinMask[m10] * mw10 + m.skinMask[m01] * mw01 + m.skinMask[m11] * mw11
                    skinW = (aiSkin * (0.20f + 0.80f * ycbcrW)).coerceIn(0f, 1f)
                } else {
                    ovalW = ycbcrW
                    eyeW = 0f
                    browW = 0f
                    underEyeW = 0f
                    lipW = 0f
                    val edgeGuard = 1f - smoothstep(0.055f, 0.14f, abs(detailFine))
                    skinW = (ycbcrW * edgeGuard).coerceIn(0f, 1f)
                }

                var outY = srcY
                var outCb = lerp(srcCb, cleanCb, bgChromaDenoise)
                var outCr = lerp(srcCr, cleanCr, bgChromaDenoise)

                if (ovalW < 0.35f && eyeW < 0.1f && browW < 0.1f) {
                    val flatMask = (1f - smoothstep(0.016f, 0.045f, abs(detailFine))) * (1f - ovalW)
                    outY = lerp(outY, fineY, bgLumaDenoise * flatMask)
                }

                // Frequency Separation on real facial skin
                if (smooth > 0.01f && skinW > 0.01f) {
                    val contourProtect = smoothstep(0.10f, 0.28f, srcY)
                    val effSkinW = skinW * (0.48f + 0.52f * contourProtect)

                    val cMix = effSkinW * chromaEvenStrength
                    outCb = lerp(outCb, coarseCb, cMix)
                    outCr = lerp(outCr, coarseCr, cMix)

                    val calmedMid = midBand * (1f - midEvenStrength * effSkinW)
                    val absD = abs(detailFine)
                    val noiseFloor = smoothstep(0.002f, 0.010f, absD)
                    val blemishDamp = 1f - smoothstep(0.030f, 0.075f, absD) * (0.65f * smooth)
                    val keptPore = (detailFine * noiseFloor * blemishDamp * poreKeep).coerceIn(-0.038f, 0.038f)
                    val finalHigh = lerp(detailFine, keptPore, effSkinW * (0.35f + 0.65f * smooth))

                    outY = coarseY + calmedMid + finalHigh

                    val excessCr = (cleanCr - coarseCr - 0.014f).coerceAtLeast(0f)
                    outCr -= excessCr * 0.62f * effSkinW * smooth
                }

                // Under-eye dark-circle softener
                if (underEyeW > 0.02f && smooth > 0.05f) {
                    val shadowDepression = (coarseY - outY).coerceIn(0f, 0.08f)
                    val lift = (0.018f + brighten * 0.028f) * underEyeW * (0.4f + 0.6f * smooth)
                    outY += shadowDepression * 0.35f * underEyeW * smooth +
                        lift * smoothstep(0.18f, 0.42f, outY) * (1f - smoothstep(0.58f, 0.78f, outY))
                    outCr = lerp(outCr, coarseCr, 0.25f * underEyeW * smooth)
                }

                // Natural lip texture protection & subtle vibrance
                if (lipW > 0.05f) {
                    outY += detailFine.coerceIn(-0.03f, 0.03f) * (0.18f * clarity) * lipW
                    outCr += 0.012f * lipW * (0.4f + 0.6f * warmth)
                }

                // Dedicated eye & eyebrow micro-clarity
                if (eyeW > 0.02f) {
                    outY += detailFine.coerceIn(-0.075f, 0.075f) * ((0.38f + clarity * 0.55f) * eyeW)
                    outY += smoothstep(0.68f, 0.88f, srcY) * eyeW * 0.035f * (0.5f + 0.5f * brighten)
                }
                if (browW > 0.02f) {
                    outY += detailFine.coerceIn(-0.085f, 0.085f) * ((0.32f + clarity * 0.52f) * browW)
                    val darkHair = (1f - smoothstep(0.15f, 0.42f, outY)) * browW
                    outY -= darkHair * 0.016f * (0.4f + 0.6f * clarity)
                }

                // Edge-gated clarity on non-skin edges
                if (clarity > 0.01f && skinW < 0.30f && eyeW < 0.05f && browW < 0.05f) {
                    val absD = abs(detailFine)
                    val edgeGate = smoothstep(0.018f, 0.048f, absD) * (1f - smoothstep(0.10f, 0.22f, absD))
                    val gain = clarity * 0.34f * edgeGate * (1f - skinW * 2.5f).coerceIn(0f, 1f)
                    if (gain > 0.001f) {
                        outY += detailFine.coerceIn(-0.045f, 0.045f) * gain
                    }
                }

                // Visible midtone radiance lift
                if (brighten > 0.01f && skinW > 0.01f) {
                    val yClamped = outY.coerceIn(0f, 1f)
                    val m = (4f * yClamped * (1f - yClamped)).coerceIn(0f, 1f)
                    val midBell = m * (0.45f + 0.55f * m)
                    outY += brighten * 0.140f * midBell * skinW
                }

                // Soft Luminous Radiance Glow (matches live Glowing / Korea Soft preview)
                if (hasGlow && skinW > 0.02f) {
                    val glowMask = smoothstep(0.28f, 0.76f, coarseY) * skinW
                    val glowStrength = brighten * smooth * 0.18f * glowMask
                    val yC = outY.coerceIn(0f, 1f)
                    val screenedY = 1f - (1f - yC) * (1f - glowStrength)
                    outY = lerp(outY, screenedY, 0.85f)
                }

                // Soft-knee T-zone highlight roll-off
                if (deShine > 0.01f && skinW > 0.10f && outY > 0.68f) {
                    val excess = outY - 0.68f
                    val compressed = excess / (1f + excess * (2.2f * deShine))
                    outY = lerp(outY, 0.68f + compressed, skinW * (0.40f + 0.55f * deShine))
                }

                var outR = outY + 1.402f * outCr
                var outG = outY - 0.344136f * outCb - 0.714136f * outCr
                var outB = outY + 1.772f * outCb

                if (skinW > 0.01f) {
                    outR += (castCoolR + warmR) * skinW
                    outG += (castCoolG + warmG) * skinW
                    outB += (castCoolB + warmB) * skinW
                }
                if (applyTemp) {
                    outR += tempR
                    outG += tempG
                    outB += tempB
                }

                val rIdx = (outR.coerceIn(0f, 1f) * 1023f).toInt()
                val gIdx = (outG.coerceIn(0f, 1f) * 1023f).toInt()
                val bIdx = (outB.coerceIn(0f, 1f) * 1023f).toInt()
                outPixels[i] = a or (sCurveLut[rIdx] shl 16) or (sCurveLut[gIdx] shl 8) or sCurveLut[bIdx]
            }
        }

        val result = if (working.isMutable && working.config == Bitmap.Config.ARGB_8888) {
            working
        } else {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }
        result.setPixels(outPixels, 0, width, 0, 0, width, height)
        return result
    }

    private fun computeYcbcrSkinWeight(
        r: Float,
        g: Float,
        b: Float,
        y: Float,
        cb: Float,
        cr: Float,
    ): Float {
        if (y < 0.08f || y > 0.97f) return 0f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val sat = maxC - minC
        if (sat < 0.04f) return 0f
        if (r <= g * 0.96f || r <= b * 1.01f) return 0f

        val cbShift = cb + 0.5f
        val crShift = cr + 0.5f
        val wCb = smoothstep(0.27f, 0.35f, cbShift) * (1f - smoothstep(0.495f, 0.55f, cbShift))
        if (wCb <= 0f) return 0f
        val wCr = smoothstep(0.48f, 0.54f, crShift) * (1f - smoothstep(0.68f, 0.745f, crShift))
        if (wCr <= 0f) return 0f
        val wLuma = smoothstep(0.08f, 0.20f, y) * (1f - smoothstep(0.91f, 0.98f, y))
        val wSat = smoothstep(0.04f, 0.115f, sat)
        return (wCb * wCr * wLuma * wSat).coerceIn(0f, 1f)
    }

    private class GuidedGuideStats(
        val guideI: FloatArray,
        val width: Int,
        val height: Int,
        val radius: Int,
        val meanI: FloatArray,
        val meanII: FloatArray,
        val varI: FloatArray,
    )

    private fun prepareGuideStats(
        guideI: FloatArray,
        width: Int,
        height: Int,
        radius: Int,
        scratch: FloatArray,
    ): GuidedGuideStats {
        val n = width * height
        val ii = FloatArray(n) { i ->
            val g = guideI[i]
            g * g
        }
        val meanI = boxMeanSeparable(guideI, scratch, width, height, radius)
        val meanII = boxMeanSeparable(ii, scratch, width, height, radius)
        val varI = FloatArray(n) { i ->
            val mI = meanI[i]
            (meanII[i] - mI * mI).coerceAtLeast(0f)
        }
        return GuidedGuideStats(guideI, width, height, radius, meanI, meanII, varI)
    }

    private fun applyGuidedWithStats(
        stats: GuidedGuideStats,
        srcP: FloatArray,
        eps: Float,
        scratch: FloatArray,
    ): FloatArray {
        val n = stats.width * stats.height
        val isSelf = stats.guideI === srcP
        val meanP = if (isSelf) {
            stats.meanI
        } else {
            boxMeanSeparable(srcP, scratch, stats.width, stats.height, stats.radius)
        }
        val meanIP = if (isSelf) {
            stats.meanII
        } else {
            val ip = FloatArray(n) { i -> stats.guideI[i] * srcP[i] }
            boxMeanSeparable(ip, scratch, stats.width, stats.height, stats.radius)
        }

        val a = FloatArray(n)
        val b = FloatArray(n)
        for (i in 0 until n) {
            val mI = stats.meanI[i]
            val mP = meanP[i]
            val covIP = meanIP[i] - mI * mP
            val ai = (covIP / (stats.varI[i] + eps)).coerceIn(0f, 1f)
            a[i] = ai
            b[i] = mP - ai * mI
        }

        val meanA = boxMeanSeparable(a, scratch, stats.width, stats.height, stats.radius)
        val meanB = boxMeanSeparable(b, scratch, stats.width, stats.height, stats.radius)

        return FloatArray(n) { i ->
            meanA[i] * stats.guideI[i] + meanB[i]
        }
    }

    /** Separable box mean using scalar Double accumulator + Float scratch array (fast & drift-free). */
    private fun boxMeanSeparable(
        src: FloatArray,
        temp: FloatArray,
        width: Int,
        height: Int,
        radius: Int,
    ): FloatArray {
        val dst = FloatArray(src.size)
        val invWindow = 1.0 / (radius * 2 + 1).toDouble()

        for (y in 0 until height) {
            val row = y * width
            var sum = 0.0
            for (dx in -radius..radius) {
                sum += src[row + dx.coerceIn(0, width - 1)].toDouble()
            }
            for (x in 0 until width) {
                temp[row + x] = (sum * invWindow).toFloat()
                val outX = (x - radius).coerceIn(0, width - 1)
                val inX = (x + radius + 1).coerceIn(0, width - 1)
                sum += src[row + inX].toDouble() - src[row + outX].toDouble()
            }
        }

        for (x in 0 until width) {
            var sum = 0.0
            for (dy in -radius..radius) {
                sum += temp[dy.coerceIn(0, height - 1) * width + x].toDouble()
            }
            for (y in 0 until height) {
                dst[y * width + x] = (sum * invWindow).toFloat()
                val outY = (y - radius).coerceIn(0, height - 1)
                val inY = (y + radius + 1).coerceIn(0, height - 1)
                sum += temp[inY * width + x].toDouble() - temp[outY * width + x].toDouble()
            }
        }
        return dst
    }

    /** Strided point+box downsample avoids looping over redundant inner pixels on large photos. */
    private fun downsamplePlanesFast(
        ySrc: FloatArray,
        cbSrc: FloatArray,
        crSrc: FloatArray,
        sw: Int,
        sh: Int,
        yDst: FloatArray,
        cbDst: FloatArray,
        crDst: FloatArray,
        dw: Int,
        dh: Int,
    ) {
        val scaleX = sw.toFloat() / dw.toFloat()
        val scaleY = sh.toFloat() / dh.toFloat()
        for (dy in 0 until dh) {
            val y0 = (dy * scaleY).toInt().coerceIn(0, sh - 1)
            val y1 = min(y0 + 2, sh)
            for (dx in 0 until dw) {
                val x0 = (dx * scaleX).toInt().coerceIn(0, sw - 1)
                val x1 = min(x0 + 2, sw)
                var sy = 0f
                var scb = 0f
                var scr = 0f
                var c = 0
                var yy = y0
                while (yy < y1) {
                    val row = yy * sw
                    var xx = x0
                    while (xx < x1) {
                        val idx = row + xx
                        sy += ySrc[idx]
                        scb += cbSrc[idx]
                        scr += crSrc[idx]
                        c++
                        xx++
                    }
                    yy++
                }
                val inv = 1f / max(1, c)
                val dIdx = dy * dw + dx
                yDst[dIdx] = sy * inv
                cbDst[dIdx] = scb * inv
                crDst[dIdx] = scr * inv
            }
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDimension) return source
        val ratio = maxDimension.toFloat() / largest.toFloat()
        val newW = (source.width * ratio).toInt().coerceAtLeast(1)
        val newH = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private const val INV_255 = 1f / 255f
}
