package com.example.cam.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceEvaluation
import com.example.cam.data.model.GpsData
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.StampPosition
import com.example.cam.data.model.StampPreferences
import com.example.cam.data.model.StampStyle
import com.example.cam.data.model.VisitInfo
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class StampPayload(
    val timestampMillis: Long,
    val gps: GpsData,
    val profile: EmployeeProfile,
    val activityNote: String,
    val visitInfo: VisitInfo,
    val geofence: GeofenceEvaluation,
    val verificationCode: String,
    val securityLevelLabel: String,
    val preferences: StampPreferences,
)

object StampRenderer {

    private val ORANGE = Color.parseColor("#FF6B1A")
    private val NAVY_GLASS = Color.parseColor("#DB06152B")
    private val NAVY_SOLID = Color.parseColor("#F00B2244")
    private val RADAR_BG = Color.parseColor("#E606152B")
    private val WHITE = Color.parseColor("#F8FAFC")
    private val FROST = Color.parseColor("#E2ECFA")
    private val MUTED = Color.parseColor("#B5C8E3")
    private val EMERALD = Color.parseColor("#10B981")
    private val AMBER = Color.parseColor("#F59E0B")
    private val CORAL = Color.parseColor("#EF4444")
    private val BORDER_GLASS = Color.parseColor("#80FF6B1A")
    private val DIVIDER = Color.parseColor("#3DFF6B1A")
    private val GRID_LINE = Color.parseColor("#33FF8847")

    @Volatile
    private var cachedWordmark: Bitmap? = null

    @Volatile
    private var cachedDisplayFont: Typeface? = null

    @Volatile
    private var cachedBodyFont: Typeface? = null

    @Volatile
    private var cachedMonoFont: Typeface? = null

    private fun getFontCached(
        context: Context,
        resId: Int,
        fallback: Typeface,
        getter: () -> Typeface?,
        setter: (Typeface) -> Unit,
    ): Typeface {
        getter()?.let { return it }
        return synchronized(this) {
            getter() ?: (ResourcesCompat.getFont(context.applicationContext, resId) ?: fallback).also(setter)
        }
    }

    internal fun getWordmarkBitmap(context: Context): Bitmap? {
        cachedWordmark?.takeIf { !it.isRecycled }?.let { return it }
        return synchronized(this) {
            cachedWordmark?.takeIf { !it.isRecycled } ?: runCatching {
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.applicationContext.resources, R.drawable.ic_kopnuspos_wordmark, opts)
            }.getOrNull()?.also { cachedWordmark = it }
        }
    }

    /**
     * Draws the exact official KOPNUSPOS wordmark preserving aspect ratio and colors.
     * When [onDarkPill] is true, backs the transparent PNG with a crisp white rounded pill
     * so orange + deep navy lettering stays 100% unaltered and legible on dark surfaces.
     * Returns the total rendered width (including pill padding when enabled).
     */
    internal fun drawWordmark(
        canvas: Canvas,
        wordmark: Bitmap?,
        left: Float,
        top: Float,
        heightPx: Float,
        onDarkPill: Boolean = false,
    ): Float {
        if (wordmark == null || wordmark.isRecycled || wordmark.height <= 0) return 0f
        val aspect = wordmark.width.toFloat() / wordmark.height.toFloat()
        val logoW = heightPx * aspect
        val hPad = if (onDarkPill) (heightPx * 0.34f).coerceAtLeast(6f) else 0f
        val vPad = if (onDarkPill) (heightPx * 0.18f).coerceAtLeast(3f) else 0f
        val totalW = logoW + hPad * 2f
        val totalH = heightPx + vPad * 2f
        if (onDarkPill) {
            val pillRect = RectF(left, top, left + totalW, top + totalH)
            canvas.drawRoundRect(
                pillRect,
                (heightPx * 0.42f).coerceAtLeast(5f),
                (heightPx * 0.42f).coerceAtLeast(5f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE },
            )
        }
        val dst = RectF(left + hPad, top + vPad, left + hPad + logoW, top + vPad + heightPx)
        val src = Rect(0, 0, wordmark.width, wordmark.height)
        canvas.drawBitmap(wordmark, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return totalW
    }

    internal fun measureWordmarkWidth(wordmark: Bitmap?, heightPx: Float, onDarkPill: Boolean = false): Float {
        if (wordmark == null || wordmark.isRecycled || wordmark.height <= 0) return 0f
        val logoW = heightPx * (wordmark.width.toFloat() / wordmark.height.toFloat())
        val hPad = if (onDarkPill) (heightPx * 0.34f).coerceAtLeast(6f) else 0f
        return logoW + hPad * 2f
    }

    internal fun drawWordmarkCentered(
        canvas: Canvas,
        wordmark: Bitmap?,
        centerX: Float,
        top: Float,
        heightPx: Float,
        onDarkPill: Boolean = false,
    ): Float {
        val totalW = measureWordmarkWidth(wordmark, heightPx, onDarkPill)
        return drawWordmark(canvas, wordmark, centerX - totalW / 2f, top, heightPx, onDarkPill)
    }

    fun renderStamp(
        context: Context,
        baseBitmap: Bitmap,
        payload: StampPayload,
        mutateInPlace: Boolean = false,
    ): Bitmap {
        val output = if (mutateInPlace && baseBitmap.isMutable && baseBitmap.config == Bitmap.Config.ARGB_8888) {
            baseBitmap
        } else {
            baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        }
        val canvas = Canvas(output)
        val w = output.width.toFloat()
        val h = output.height.toFloat()
        val s = (min(w, h) / 1080f).coerceAtLeast(0.5f)

        val displayFont = getFontCached(context, R.font.space_grotesk, Typeface.DEFAULT_BOLD, { cachedDisplayFont }) { cachedDisplayFont = it }
        val bodyFont = getFontCached(context, R.font.plus_jakarta_sans, Typeface.DEFAULT, { cachedBodyFont }) { cachedBodyFont = it }
        val monoFont = getFontCached(context, R.font.jetbrains_mono, Typeface.MONOSPACE, { cachedMonoFont }) { cachedMonoFont = it }
        val wordmark = getWordmarkBitmap(context)

        val skipCornerPill = payload.preferences.style in setOf(
            StampStyle.FROST_STAMP,
            StampStyle.SLIM_RIBBON,
            StampStyle.TACTICAL_HUD,
            StampStyle.CORP_FRAME,
            StampStyle.MAP_MODERN,
            StampStyle.POS_OFFICIAL,
            StampStyle.POLAROID,
            StampStyle.BADGE_SEAL,
        )
        if (payload.preferences.showLogo && payload.preferences.position != StampPosition.TOP_LEFT && !skipCornerPill) {
            drawCornerBrandPill(canvas, w, s, wordmark, bodyFont)
        }

        when (payload.preferences.style) {
            StampStyle.FROST_STAMP -> StampReferenceStyles.drawFrostStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.SLIM_RIBBON -> StampReferenceStyles.drawSlimRibbonStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.TACTICAL_HUD -> StampReferenceStyles.drawTacticalHudStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.CORP_FRAME -> StampReferenceStyles.drawCorpFrameStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.MAP_MODERN -> StampReferenceStyles.drawMapModernStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.POS_OFFICIAL -> StampExtraStyles.drawPosOfficialStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.GLASS -> drawGlassCardStamp(canvas, w, h, s, payload, displayFont, bodyFont, monoFont)
            StampStyle.COMPLETE_PRO -> StampExtraStyles.drawCompleteProStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.MINIMAL -> drawMinimalStamp(canvas, w, h, s, payload, displayFont, bodyFont, monoFont)
            StampStyle.BANNER -> drawOfficialBannerStamp(canvas, w, h, s, payload, displayFont, bodyFont, monoFont)
            StampStyle.GAUL_VIBE -> StampExtraStyles.drawGaulVibeStamp(canvas, w, h, s, payload, displayFont, bodyFont, monoFont)
            StampStyle.POLAROID -> StampExtraStyles.drawPolaroidStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
            StampStyle.BADGE_SEAL -> StampExtraStyles.drawBadgeSealStamp(canvas, w, h, s, payload, wordmark, displayFont, bodyFont, monoFont)
        }

        return output
    }

    private fun drawCornerBrandPill(
        canvas: Canvas,
        w: Float,
        s: Float,
        wordmark: Bitmap?,
        bodyFont: Typeface,
    ) {
        val margin = 28f * s
        val logoH = 26f * s
        val wmW = measureWordmarkWidth(wordmark, logoH, onDarkPill = false)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2244")
            textSize = 12f * s
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val sub = "GPS TERVERIFIKASI"
        val contentW = maxOf(wmW, subPaint.measureText(sub))
        val padH = 18f * s
        val pillW = contentW + padH * 2f
        val pillH = 62f * s
        val rect = RectF(w - margin - pillW, margin, w - margin, margin + pillH)

        canvas.drawRoundRect(rect, 18f * s, 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            rect,
            18f * s,
            18f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ORANGE
                style = Paint.Style.STROKE
                strokeWidth = 2f * s
            },
        )
        drawWordmarkCentered(canvas, wordmark, rect.centerX(), rect.top + 11f * s, logoH, onDarkPill = false)
        val subW = subPaint.measureText(sub)
        canvas.drawText(sub, rect.centerX() - subW / 2f, rect.top + 52f * s, subPaint)
    }

    private fun drawGlassCardStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val margin = 28f * s
        val pad = 24f * s
        val maxCardW = when (payload.preferences.position) {
            StampPosition.BOTTOM_FULL -> w - (margin * 2f)
            else -> (w * 0.84f).coerceAtMost(w - margin * 2f)
        }
        val showMap = payload.preferences.showMiniMap
        val mapSize = if (showMap) (152f * s).coerceAtMost(maxCardW * 0.28f) else 0f
        val mapGap = if (showMap) 18f * s else 0f
        val innerW = (maxCardW - pad * 2f - 14f * s - mapSize - mapGap).toInt().coerceAtLeast(100)

        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val empName = payload.profile.displayName
        val empMeta = buildEmployeeMeta(payload.profile)
        val gpsLine = buildGpsLine(payload.gps, payload.preferences)
        val addressText = payload.gps.fullAddress.ifBlank {
            if (payload.gps.hasCoordinates) "Koordinat terkunci • Alamat menyusul saat online"
            else "Sinyal GPS belum tersedia saat pengambilan"
        }
        val visitLine = payload.visitInfo.summaryLine
        val verifyLine = buildVerifyLine(payload)

        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE
            textSize = 44f * s
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE
            textSize = 22f * s
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE
            textSize = 26f * s
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST
            textSize = 18f * s
            typeface = bodyFont
        }
        val visitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE4D6")
            textSize = 18f * s
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val gpsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.hasCoordinates) EMERALD else AMBER
            textSize = 18f * s
            typeface = monoFont
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 17.5f * s
            typeface = bodyFont
        }
        val geoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.geofence.insideRadius) EMERALD else AMBER
            textSize = 17f * s
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val verifyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.security.isBlocked) CORAL else Color.parseColor("#86EFAC")
            textSize = 16f * s
            typeface = monoFont
        }

        val nameLayout = buildStaticLayout(empName, namePaint, innerW)
        val metaLayout = if (empMeta.isNotBlank()) buildStaticLayout(empMeta, metaPaint, innerW) else null
        val visitLayout = if (visitLine.isNotBlank()) buildStaticLayout(visitLine, visitPaint, innerW) else null
        val gpsLayout = buildStaticLayout(gpsLine, gpsPaint, innerW)
        val addrLayout = buildStaticLayout(addressText, addrPaint, innerW)
        val geoLayout = if (payload.geofence.isActive) buildStaticLayout("◎ ${payload.geofence.statusText}", geoPaint, innerW) else null
        val verifyLayout = if (verifyLine.isNotBlank()) buildStaticLayout(verifyLine, verifyPaint, innerW) else null

        var textH = 48f * s + 26f * s + 14f * s + nameLayout.height
        if (metaLayout != null) textH += 3f * s + metaLayout.height
        if (payload.activityNote.isNotBlank()) textH += 38f * s
        if (visitLayout != null) textH += 5f * s + visitLayout.height
        textH += 10f * s + gpsLayout.height + 4f * s + addrLayout.height
        if (geoLayout != null) textH += 4f * s + geoLayout.height
        if (verifyLayout != null) textH += 6f * s + verifyLayout.height

        val totalH = maxOf(textH, mapSize) + pad * 2f
        val left = if (payload.preferences.position == StampPosition.BOTTOM_RIGHT) w - margin - maxCardW else margin
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val rect = RectF(left, top, left + maxCardW, top + totalH)

        canvas.drawRoundRect(rect, 22f * s, 22f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY_GLASS })
        canvas.drawRoundRect(
            rect,
            22f * s,
            22f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BORDER_GLASS
                style = Paint.Style.STROKE
                strokeWidth = 2f * s
            },
        )
        canvas.drawRoundRect(
            RectF(left + 10f * s, top + 18f * s, left + 18f * s, top + totalH - 18f * s),
            4f * s,
            4f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE },
        )

        val x = left + pad + 10f * s
        var y = top + pad

        canvas.drawText(timeText, x, y + 36f * s, timePaint)
        y += 48f * s
        canvas.drawText(dateText, x, y + 18f * s, datePaint)
        y += 26f * s

        canvas.drawLine(
            x,
            y + 6f * s,
            x + innerW,
            y + 6f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIVIDER; strokeWidth = 1.5f * s },
        )
        y += 14f * s

        canvas.save(); canvas.translate(x, y); nameLayout.draw(canvas); canvas.restore()
        y += nameLayout.height
        if (metaLayout != null) {
            y += 3f * s
            canvas.save(); canvas.translate(x, y); metaLayout.draw(canvas); canvas.restore()
            y += metaLayout.height
        }
        if (payload.activityNote.isNotBlank()) {
            y += 8f * s
            drawTagPill(canvas, x, y, payload.activityNote, s, bodyFont)
            y += 30f * s
        }
        if (visitLayout != null) {
            y += 5f * s
            canvas.save(); canvas.translate(x, y); visitLayout.draw(canvas); canvas.restore()
            y += visitLayout.height
        }
        y += 10f * s
        canvas.save(); canvas.translate(x, y); gpsLayout.draw(canvas); canvas.restore()
        y += gpsLayout.height + 4f * s
        canvas.save(); canvas.translate(x, y); addrLayout.draw(canvas); canvas.restore()
        y += addrLayout.height
        if (geoLayout != null) {
            y += 4f * s
            canvas.save(); canvas.translate(x, y); geoLayout.draw(canvas); canvas.restore()
            y += geoLayout.height
        }
        if (verifyLayout != null) {
            y += 6f * s
            canvas.save(); canvas.translate(x, y); verifyLayout.draw(canvas); canvas.restore()
        }

        if (showMap) {
            val mapLeft = rect.right - pad - mapSize
            val mapTop = rect.top + (totalH - mapSize) / 2f
            drawMiniMapRadar(
                canvas = canvas,
                rect = RectF(mapLeft, mapTop, mapLeft + mapSize, mapTop + mapSize),
                s = s,
                gps = payload.gps,
                geofence = payload.geofence,
                monoFont = monoFont,
            )
        }
    }

    private fun drawOfficialBannerStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val padH = 28f * s
        val padV = 22f * s
        val gap = 18f * s
        val showMap = payload.preferences.showMiniMap
        val mapSize = if (showMap) 128f * s else 0f
        val availW = w - padH * 2f - gap - if (showMap) mapSize + gap else 0f
        val leftColW = (availW * 0.46f).toInt()
        val rightColW = (availW * 0.54f).toInt()

        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val empName = payload.profile.displayName
        val empMeta = buildEmployeeMeta(payload.profile)
        val visitLine = payload.visitInfo.summaryLine
        val gpsLine = buildGpsLine(payload.gps, payload.preferences)
        val addressText = payload.gps.fullAddress.ifBlank {
            if (payload.gps.hasCoordinates) "Koordinat terkunci • Alamat menyusul"
            else "Sinyal GPS belum tersedia"
        }
        val verifyLine = buildVerifyLine(payload)

        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 40f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 19f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 23f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 17f * s; typeface = bodyFont
        }
        val visitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE4D6"); textSize = 16.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val gpsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.hasCoordinates) EMERALD else AMBER; textSize = 16.5f * s; typeface = monoFont
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 16.5f * s; typeface = bodyFont
        }
        val geoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.geofence.insideRadius) EMERALD else AMBER; textSize = 16f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val verifyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.security.isBlocked) CORAL else Color.parseColor("#86EFAC"); textSize = 15f * s; typeface = monoFont
        }

        val nameLayout = buildStaticLayout(empName, namePaint, leftColW)
        val metaLayout = if (empMeta.isNotBlank()) buildStaticLayout(empMeta, metaPaint, leftColW) else null
        val visitLayout = if (visitLine.isNotBlank()) buildStaticLayout(visitLine, visitPaint, rightColW) else null
        val gpsLayout = buildStaticLayout(gpsLine, gpsPaint, rightColW)
        val addrLayout = buildStaticLayout(addressText, addrPaint, rightColW)
        val geoLayout = if (payload.geofence.isActive) buildStaticLayout("◎ ${payload.geofence.statusText}", geoPaint, rightColW) else null
        val verifyLayout = if (verifyLine.isNotBlank()) buildStaticLayout(verifyLine, verifyPaint, rightColW) else null

        val leftH = 42f * s + 24f * s + 8f * s + nameLayout.height + (metaLayout?.let { 3f * s + it.height } ?: 0f)
        val rightH = (if (payload.activityNote.isNotBlank()) 36f * s else 0f) +
            (visitLayout?.let { it.height + 4f * s } ?: 0f) +
            gpsLayout.height + 4f * s + addrLayout.height +
            (geoLayout?.let { 4f * s + it.height } ?: 0f) +
            (verifyLayout?.let { 4f * s + it.height } ?: 0f)
        val bannerH = maxOf(leftH, rightH, mapSize) + padV * 2f
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) 0f else h - bannerH

        canvas.drawRect(0f, top, w, top + bannerH, Paint().apply { color = NAVY_SOLID })
        val stripeH = 6f * s
        val stripeY = if (payload.preferences.position == StampPosition.TOP_LEFT) top + bannerH - stripeH else top
        canvas.drawRect(0f, stripeY, w, stripeY + stripeH, Paint().apply { color = ORANGE })

        var ly = top + padV
        canvas.drawText(timeText, padH, ly + 33f * s, timePaint)
        ly += 42f * s
        canvas.drawText(dateText, padH, ly + 18f * s, datePaint)
        ly += 30f * s
        canvas.save(); canvas.translate(padH, ly); nameLayout.draw(canvas); canvas.restore()
        ly += nameLayout.height
        if (metaLayout != null) {
            ly += 3f * s
            canvas.save(); canvas.translate(padH, ly); metaLayout.draw(canvas); canvas.restore()
        }

        val divX = padH + leftColW + gap * 0.5f
        canvas.drawLine(divX, top + padV, divX, top + bannerH - padV, Paint().apply { color = DIVIDER; strokeWidth = 1.5f * s })

        val rx = padH + leftColW + gap
        var ry = top + padV
        if (payload.activityNote.isNotBlank()) {
            drawTagPill(canvas, rx, ry, payload.activityNote, s, bodyFont)
            ry += 36f * s
        }
        if (visitLayout != null) {
            canvas.save(); canvas.translate(rx, ry); visitLayout.draw(canvas); canvas.restore()
            ry += visitLayout.height + 4f * s
        }
        canvas.save(); canvas.translate(rx, ry); gpsLayout.draw(canvas); canvas.restore()
        ry += gpsLayout.height + 4f * s
        canvas.save(); canvas.translate(rx, ry); addrLayout.draw(canvas); canvas.restore()
        ry += addrLayout.height
        if (geoLayout != null) {
            ry += 4f * s
            canvas.save(); canvas.translate(rx, ry); geoLayout.draw(canvas); canvas.restore()
            ry += geoLayout.height
        }
        if (verifyLayout != null) {
            ry += 4f * s
            canvas.save(); canvas.translate(rx, ry); verifyLayout.draw(canvas); canvas.restore()
        }

        if (showMap) {
            val mapLeft = w - padH - mapSize
            val mapTop = top + (bannerH - mapSize) / 2f
            drawMiniMapRadar(
                canvas = canvas,
                rect = RectF(mapLeft, mapTop, mapLeft + mapSize, mapTop + mapSize),
                s = s,
                gps = payload.gps,
                geofence = payload.geofence,
                monoFont = monoFont,
            )
        }
    }

    private fun drawMinimalStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val margin = 32f * s
        val maxW = (w - margin * 2f).toInt().coerceAtLeast(100)
        val isTop = payload.preferences.position == StampPosition.TOP_LEFT
        val isRight = payload.preferences.position == StampPosition.BOTTOM_RIGHT

        val scrimH = h * 0.30f
        canvas.drawRect(
            0f,
            if (isTop) 0f else h - scrimH,
            w,
            if (isTop) scrimH else h,
            Paint().apply {
                shader = if (isTop) {
                    LinearGradient(0f, 0f, 0f, scrimH, Color.parseColor("#B809131E"), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(0f, h - scrimH, 0f, h, Color.TRANSPARENT, Color.parseColor("#CC09131E"), Shader.TileMode.CLAMP)
                }
            },
        )

        val align = if (isRight) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 52f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
            setShadowLayer(8f * s, 0f, 2f * s, Color.BLACK)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 22f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
            setShadowLayer(6f * s, 0f, 2f * s, Color.BLACK)
        }
        val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 22f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
            setShadowLayer(6f * s, 0f, 2f * s, Color.BLACK)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 18f * s; typeface = monoFont
            setShadowLayer(6f * s, 0f, 2f * s, Color.BLACK)
        }

        val lines = buildList {
            add(buildStaticLayout(IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds), timePaint, maxW, align))
            add(buildStaticLayout(IndonesianTimeFormatter.formatDate(payload.timestampMillis), datePaint, maxW, align))
            add(buildStaticLayout(listOf(payload.profile.displayName, payload.activityNote).filter { it.isNotBlank() }.joinToString(" • "), infoPaint, maxW, align))
            if (payload.visitInfo.hasContent) add(buildStaticLayout(payload.visitInfo.summaryLine, infoPaint, maxW, align))
            add(buildStaticLayout(buildGpsLine(payload.gps, payload.preferences), subPaint, maxW, align))
            if (payload.gps.fullAddress.isNotBlank()) add(buildStaticLayout(payload.gps.fullAddress, subPaint, maxW, align))
            if (payload.geofence.isActive) add(buildStaticLayout(payload.geofence.statusText, subPaint, maxW, align))
            val verify = buildVerifyLine(payload)
            if (verify.isNotBlank()) add(buildStaticLayout(verify, subPaint, maxW, align))
        }

        val totalH = lines.sumOf { it.height } + (lines.size - 1) * 4f * s
        var y = if (isTop) margin else h - margin - totalH
        lines.forEach { layout ->
            canvas.save(); canvas.translate(margin, y); layout.draw(canvas); canvas.restore()
            y += layout.height + 4f * s
        }
    }

    internal fun drawMiniMapRadar(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        gps: GpsData,
        geofence: GeofenceEvaluation,
        monoFont: Typeface,
    ) {
        val corner = 16f * s
        canvas.drawRoundRect(rect, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RADAR_BG })
        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Grid lines
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID_LINE; strokeWidth = 1f * s }
        val step = rect.width() / 5f
        for (i in 1..4) {
            canvas.drawLine(rect.left + step * i, rect.top, rect.left + step * i, rect.bottom, gridPaint)
            canvas.drawLine(rect.left, rect.top + step * i, rect.right, rect.top + step * i, gridPaint)
        }

        val cx = rect.centerX()
        val cy = rect.centerY()
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (geofence.isActive && !geofence.insideRadius) Color.parseColor("#66F59E0B") else Color.parseColor("#6610B981")
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * s
        }
        canvas.drawCircle(cx, cy, rect.width() * 0.22f, ringPaint)
        canvas.drawCircle(cx, cy, rect.width() * 0.38f, Paint(ringPaint).apply { alpha = 85 })

        // Compass arrow
        val deg = gps.compassDegrees ?: 0f
        val rad = Math.toRadians((-deg - 90f).toDouble())
        val nx = cx + (cos(rad) * rect.width() * 0.34f).toFloat()
        val ny = cy + (sin(rad) * rect.width() * 0.34f).toFloat()
        canvas.drawLine(cx, cy, nx, ny, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; strokeWidth = 2f * s })
        canvas.drawText(
            "U",
            rect.right - 20f * s,
            rect.top + 19f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 13f * s; typeface = Typeface.create(monoFont, Typeface.BOLD) },
        )

        // Glowing center GPS pin
        canvas.drawCircle(cx, cy, 13f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4DF26522") })
        canvas.drawCircle(cx, cy, 6.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
        canvas.drawCircle(cx, cy, 2.8f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })

        // Mini coordinate label
        val coordChip = gps.accuracyMeters?.let { "±${it.toInt()}m" } ?: "GPS"
        canvas.drawText(
            coordChip,
            rect.left + 8f * s,
            rect.bottom - 8f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST; textSize = 11.5f * s; typeface = monoFont },
        )
        canvas.restore()

        canvas.drawRoundRect(
            rect,
            corner,
            corner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BORDER_GLASS
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * s
            },
        )
    }

    internal fun drawTagPill(canvas: Canvas, x: Float, y: Float, text: String, s: Float, bodyFont: Typeface) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE4D6")
            textSize = 16.5f * s
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val tw = textPaint.measureText(text)
        val rect = RectF(x, y, x + tw + 22f * s, y + 28f * s)
        canvas.drawRoundRect(rect, 14f * s, 14f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9F26522") })
        canvas.drawText(text, x + 11f * s, y + 19.5f * s, textPaint)
    }

    internal fun drawEmblemBadge(canvas: Canvas, left: Float, top: Float, size: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.28f, size * 0.28f, bgPaint)
        val cx = left + size * 0.5f
        val cy = top + size * 0.44f
        val r = size * 0.24f
        val pinPath = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
            moveTo(cx - r * 0.72f, cy + r * 0.52f)
            lineTo(cx, top + size * 0.84f)
            lineTo(cx + r * 0.72f, cy + r * 0.52f)
            close()
        }
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        canvas.drawCircle(cx, cy, r * 0.44f, bgPaint)
    }

    internal fun resolveAddress(gps: GpsData): String {
        return gps.fullAddress.ifBlank {
            if (gps.hasCoordinates) "Koordinat terkunci • Alamat menyusul saat online"
            else "Sinyal GPS belum tersedia saat pengambilan"
        }
    }

    internal fun buildEmployeeMeta(profile: EmployeeProfile): String {
        return listOf(
            profile.nip.takeIf { it.isNotBlank() }?.let { "NIP $it" },
            profile.role.takeIf { it.isNotBlank() },
            profile.branch.takeIf { it.isNotBlank() },
        ).filterNotNull().joinToString(" • ")
    }

    internal fun buildGpsLine(gps: GpsData, prefs: StampPreferences): String {
        if (!gps.hasCoordinates) return "GPS: Menunggu sinyal lokasi"
        val parts = mutableListOf(gps.coordinatesFormatted)
        gps.accuracyMeters?.let { parts.add("±${it.toInt()}m") }
        if (prefs.showAltitude) gps.altitude?.let { parts.add("${it.toInt()} mdpl") }
        if (prefs.showCompass && gps.compassLabel.isNotBlank()) parts.add(gps.compassLabel)
        return parts.joinToString("  •  ")
    }

    internal fun buildVerifyLine(payload: StampPayload): String {
        if (!payload.preferences.showVerificationCode) return ""
        return buildString {
            append("✓ ")
            append(payload.securityLevelLabel.uppercase())
            if (payload.verificationCode.isNotBlank()) {
                append(" • ")
                append(payload.verificationCode)
            }
        }
    }

    internal fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(2f, 1.06f)
            .build()
    }
}
