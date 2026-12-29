package com.example.cam.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.StampPosition

/**
 * Additional high-resolution Canvas watermark renderers for Kopnuspos Cam:
 * POS_OFFICIAL, COMPLETE_PRO, GAUL_VIBE, POLAROID, and BADGE_SEAL.
 */
internal object StampExtraStyles {

    private val ORANGE = Color.parseColor("#FF6B1A")
    private val ORANGE_SOFT = Color.parseColor("#FFE6D6")
    private val NAVY_DEEP = Color.parseColor("#F20B2244")
    private val OBSIDIAN = Color.parseColor("#E806152B")
    private val CREAM = Color.parseColor("#FFF7EF")
    private val CREAM_BORDER = Color.parseColor("#F3C7A3")
    private val INK_NAVY = Color.parseColor("#0B2244")
    private val INK_MUTED = Color.parseColor("#334F73")
    private val ORANGE_BRIGHT = Color.parseColor("#FF934F")
    private val EMERALD = Color.parseColor("#10B981")
    private val AMBER = Color.parseColor("#F59E0B")
    private val CORAL = Color.parseColor("#EF4444")
    private val WHITE = Color.parseColor("#F8FAFC")
    private val FROST = Color.parseColor("#E2ECFA")
    private val MUTED = Color.parseColor("#B5C8E3")
    private val DIVIDER = Color.parseColor("#3DFF6B1A")

    fun drawPosOfficialStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        wordmark: Bitmap?,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val margin = 24f * s
        val cardW = w - margin * 2f
        val pad = 22f * s
        val headerH = 54f * s
        val stripeH = 8f * s
        val showMap = payload.preferences.showMiniMap
        val mapSize = if (showMap) 128f * s else 0f
        val mapGap = if (showMap) 16f * s else 0f
        val colGap = 20f * s
        val usableW = cardW - pad * 2f - colGap - mapSize - mapGap
        val leftW = (usableW * 0.42f).toInt().coerceAtLeast(80)
        val rightW = (usableW * 0.58f).toInt().coerceAtLeast(100)

        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val empName = payload.profile.displayName
        val empMeta = StampRenderer.buildEmployeeMeta(payload.profile)
        val gpsLine = StampRenderer.buildGpsLine(payload.gps, payload.preferences)
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val verifyLine = StampRenderer.buildVerifyLine(payload)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_NAVY; textSize = 21f * s; typeface = Typeface.create(displayFont, Typeface.BOLD); letterSpacing = 0.06f
        }
        val brandSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 14f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 36f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 17.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 22f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 16.5f * s; typeface = bodyFont
        }
        val gpsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.hasCoordinates) EMERALD else AMBER; textSize = 16f * s; typeface = monoFont
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 16f * s; typeface = bodyFont
        }
        val geoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.geofence.insideRadius) EMERALD else AMBER; textSize = 15.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val verifyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.security.isBlocked) CORAL else Color.parseColor("#86EFAC"); textSize = 14.5f * s; typeface = monoFont
        }
        val visitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 16f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }

        val nameL = StampRenderer.buildStaticLayout(empName, namePaint, leftW)
        val metaL = if (empMeta.isNotBlank()) StampRenderer.buildStaticLayout(empMeta, metaPaint, leftW) else null
        val visitL = if (payload.visitInfo.hasContent) StampRenderer.buildStaticLayout(payload.visitInfo.summaryLine, visitPaint, rightW) else null
        val gpsL = StampRenderer.buildStaticLayout(gpsLine, gpsPaint, rightW)
        val addrL = StampRenderer.buildStaticLayout(addrText, addrPaint, rightW)
        val geoL = if (payload.geofence.isActive) StampRenderer.buildStaticLayout("◎ ${payload.geofence.statusText}", geoPaint, rightW) else null
        val verifyL = if (verifyLine.isNotBlank()) StampRenderer.buildStaticLayout(verifyLine, verifyPaint, rightW) else null

        val leftH = 40f * s + 24f * s + 10f * s + nameL.height + (metaL?.let { 3f * s + it.height } ?: 0f)
        val rightH = (if (payload.activityNote.isNotBlank()) 34f * s else 0f) +
            (visitL?.let { it.height + 4f * s } ?: 0f) +
            gpsL.height + 4f * s + addrL.height +
            (geoL?.let { 4f * s + it.height } ?: 0f) +
            (verifyL?.let { 5f * s + it.height } ?: 0f)
        val bodyH = maxOf(leftH, rightH, mapSize) + pad * 2f
        val totalH = stripeH + headerH + bodyH

        val left = margin
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val cardRect = RectF(left, top, left + cardW, top + totalH)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(cardRect, 18f * s, 18f * s, Path.Direction.CW) })

        // Top orange official accent bar
        canvas.drawRect(left, top, left + cardW, top + stripeH, Paint().apply { color = ORANGE })
        // Crisp light letterhead strip
        val hdrTop = top + stripeH
        canvas.drawRect(left, hdrTop, left + cardW, hdrTop + headerH, Paint().apply { color = WHITE })
        val posLogoH = 29f * s
        val wmW = StampRenderer.drawWordmark(canvas, wordmark, left + pad, hdrTop + (headerH - posLogoH) / 2f, posLogoH, onDarkPill = false)
        val corpTextPaint = Paint(brandPaint).apply { textSize = 16.5f * s; letterSpacing = 0.04f }
        canvas.drawText("• KOPERASI NUSANTARA POS", left + pad + wmW + 10f * s, hdrTop + 32f * s, corpTextPaint)
        val rightTag = "DOKUMEN RESMI LAPANGAN"
        canvas.drawText(
            rightTag,
            left + cardW - pad - brandSubPaint.measureText(rightTag),
            hdrTop + 32f * s,
            brandSubPaint,
        )

        // Navy content body
        val bodyTop = hdrTop + headerH
        canvas.drawRect(left, bodyTop, left + cardW, top + totalH, Paint().apply { color = NAVY_DEEP })

        var ly = bodyTop + pad
        canvas.drawText(timeText, left + pad, ly + 30f * s, timePaint)
        ly += 40f * s
        canvas.drawText(dateText, left + pad, ly + 15f * s, datePaint)
        ly += 24f * s
        canvas.save(); canvas.translate(left + pad, ly + 6f * s); nameL.draw(canvas); canvas.restore()
        ly += 6f * s + nameL.height
        if (metaL != null) {
            ly += 3f * s
            canvas.save(); canvas.translate(left + pad, ly); metaL.draw(canvas); canvas.restore()
        }

        val divX = left + pad + leftW + colGap * 0.5f
        canvas.drawLine(divX, bodyTop + pad, divX, top + totalH - pad, Paint().apply { color = DIVIDER; strokeWidth = 1.5f * s })

        val rx = left + pad + leftW + colGap
        var ry = bodyTop + pad
        if (payload.activityNote.isNotBlank()) {
            StampRenderer.drawTagPill(canvas, rx, ry, payload.activityNote, s, bodyFont)
            ry += 34f * s
        }
        if (visitL != null) {
            canvas.save(); canvas.translate(rx, ry); visitL.draw(canvas); canvas.restore()
            ry += visitL.height + 4f * s
        }
        canvas.save(); canvas.translate(rx, ry); gpsL.draw(canvas); canvas.restore()
        ry += gpsL.height + 4f * s
        canvas.save(); canvas.translate(rx, ry); addrL.draw(canvas); canvas.restore()
        ry += addrL.height
        if (geoL != null) {
            ry += 4f * s
            canvas.save(); canvas.translate(rx, ry); geoL.draw(canvas); canvas.restore()
            ry += geoL.height
        }
        if (verifyL != null) {
            ry += 5f * s
            canvas.save(); canvas.translate(rx, ry); verifyL.draw(canvas); canvas.restore()
        }

        if (showMap) {
            val mapLeft = left + cardW - pad - mapSize
            val mapTop = bodyTop + (bodyH - mapSize) / 2f
            StampRenderer.drawMiniMapRadar(
                canvas,
                RectF(mapLeft, mapTop, mapLeft + mapSize, mapTop + mapSize),
                s,
                payload.gps,
                payload.geofence,
                monoFont,
            )
        }
        canvas.restore()

        canvas.drawRoundRect(
            cardRect,
            18f * s,
            18f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 2f * s },
        )
    }

    fun drawCompleteProStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        wordmark: Bitmap?,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val margin = 24f * s
        val cardW = w - margin * 2f
        val pad = 20f * s
        val hdrH = 42f * s
        val showMap = payload.preferences.showMiniMap
        val mapSize = if (showMap) 142f * s else 0f
        val mapGap = if (showMap) 16f * s else 0f
        val textW = (cardW - pad * 2f - mapSize - mapGap).toInt().coerceAtLeast(100)

        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val dmsLine = if (payload.gps.hasCoordinates) "DMS: ${payload.gps.latDms}   ${payload.gps.lonDms}" else "DMS: —"
        val decLine = "DEC: ${StampRenderer.buildGpsLine(payload.gps, payload.preferences)}"
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val empLine = "${payload.profile.displayName}  •  ${payload.activityNote}"
        val empMeta = StampRenderer.buildEmployeeMeta(payload.profile)
        val verifyLine = StampRenderer.buildVerifyLine(payload)

        val hdrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 15.5f * s; typeface = Typeface.create(monoFont, Typeface.BOLD); letterSpacing = 0.08f
        }
        val secColor = if (payload.gps.security.isBlocked) CORAL else EMERALD
        val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secColor; textSize = 14.5f * s; typeface = Typeface.create(monoFont, Typeface.BOLD)
        }
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 36f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 17f * s; typeface = bodyFont
        }
        val empPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 20f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 15.5f * s; typeface = bodyFont
        }
        val visitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 15.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.hasCoordinates) EMERALD else AMBER; textSize = 15.5f * s; typeface = monoFont
        }
        val dmsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 15f * s; typeface = monoFont
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 15.5f * s; typeface = bodyFont
        }
        val geoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.geofence.insideRadius) EMERALD else AMBER; textSize = 15f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }

        val empL = StampRenderer.buildStaticLayout(empLine, empPaint, textW)
        val metaL = if (empMeta.isNotBlank()) StampRenderer.buildStaticLayout(empMeta, metaPaint, textW) else null
        val visitL = if (payload.visitInfo.hasContent) StampRenderer.buildStaticLayout(payload.visitInfo.summaryLine, visitPaint, textW) else null
        val decL = StampRenderer.buildStaticLayout(decLine, monoPaint, textW)
        val dmsL = StampRenderer.buildStaticLayout(dmsLine, dmsPaint, textW)
        val addrL = StampRenderer.buildStaticLayout(addrText, addrPaint, textW)
        val geoL = if (payload.geofence.isActive) StampRenderer.buildStaticLayout("◎ ${payload.geofence.statusText}", geoPaint, textW) else null
        val verifyL = if (verifyLine.isNotBlank()) StampRenderer.buildStaticLayout(verifyLine, secPaint, textW) else null

        var bodyContentH = 40f * s + 22f * s + 8f * s + empL.height
        if (metaL != null) bodyContentH += 2f * s + metaL.height
        if (visitL != null) bodyContentH += 4f * s + visitL.height
        bodyContentH += 8f * s + decL.height + 2f * s + dmsL.height + 4f * s + addrL.height
        if (geoL != null) bodyContentH += 4f * s + geoL.height
        if (verifyL != null) bodyContentH += 5f * s + verifyL.height

        val bodyH = maxOf(bodyContentH, mapSize) + pad * 1.6f
        val totalH = hdrH + bodyH
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val cardRect = RectF(margin, top, margin + cardW, top + totalH)

        canvas.drawRoundRect(cardRect, 18f * s, 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN })
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(cardRect, 18f * s, 18f * s, Path.Direction.CW) })
        canvas.drawRect(margin, top, margin + cardW, top + hdrH, Paint().apply { color = Color.parseColor("#FF102844") })
        val proLogoH = 19f * s
        val proPillH = proLogoH + (proLogoH * 0.18f).coerceAtLeast(3f) * 2f
        val proWmW = StampRenderer.drawWordmark(canvas, wordmark, margin + pad, top + (hdrH - proPillH) / 2f, proLogoH, onDarkPill = true)
        canvas.drawText("• TELEMETRI LENGKAP", margin + pad + proWmW + 10f * s, top + 26f * s, hdrPaint)
        val badgeText = "SKOR ${payload.gps.security.trustScore}"
        canvas.drawText(badgeText, margin + cardW - pad - secPaint.measureText(badgeText), top + 26f * s, secPaint)
        canvas.restore()

        canvas.drawRoundRect(
            cardRect,
            18f * s,
            18f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#99FF6B1A"); style = Paint.Style.STROKE; strokeWidth = 2f * s },
        )

        var y = top + hdrH + pad * 0.8f
        val x = margin + pad
        canvas.drawText(timeText, x, y + 30f * s, timePaint)
        y += 39f * s
        canvas.drawText(dateText, x, y + 14f * s, datePaint)
        y += 22f * s
        canvas.drawLine(x, y + 2f * s, x + textW, y + 2f * s, Paint().apply { color = DIVIDER; strokeWidth = 1f * s })
        y += 8f * s

        canvas.save(); canvas.translate(x, y); empL.draw(canvas); canvas.restore()
        y += empL.height
        if (metaL != null) {
            y += 2f * s; canvas.save(); canvas.translate(x, y); metaL.draw(canvas); canvas.restore(); y += metaL.height
        }
        if (visitL != null) {
            y += 4f * s; canvas.save(); canvas.translate(x, y); visitL.draw(canvas); canvas.restore(); y += visitL.height
        }
        y += 8f * s
        canvas.save(); canvas.translate(x, y); decL.draw(canvas); canvas.restore()
        y += decL.height + 2f * s
        canvas.save(); canvas.translate(x, y); dmsL.draw(canvas); canvas.restore()
        y += dmsL.height + 4f * s
        canvas.save(); canvas.translate(x, y); addrL.draw(canvas); canvas.restore()
        y += addrL.height
        if (geoL != null) {
            y += 4f * s; canvas.save(); canvas.translate(x, y); geoL.draw(canvas); canvas.restore(); y += geoL.height
        }
        if (verifyL != null) {
            y += 5f * s; canvas.save(); canvas.translate(x, y); verifyL.draw(canvas); canvas.restore()
        }

        if (showMap) {
            val mapLeft = margin + cardW - pad - mapSize
            val mapTop = top + hdrH + (bodyH - mapSize) / 2f
            StampRenderer.drawMiniMapRadar(
                canvas,
                RectF(mapLeft, mapTop, mapLeft + mapSize, mapTop + mapSize),
                s,
                payload.gps,
                payload.geofence,
                monoFont,
            )
        }
    }

    fun drawGaulVibeStamp(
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
        val maxW = (w - margin * 2f).toInt().coerceAtLeast(100)
        val isTop = payload.preferences.position == StampPosition.TOP_LEFT
        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatShortDate(payload.timestampMillis)
        val nameText = payload.profile.displayName
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val gpsShort = if (payload.gps.hasCoordinates) payload.gps.coordinatesFormatted else "Lagi cari GPS…"

        val stickerText = "ON DUTY • GASPOL!"
        val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 19f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val actPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_NAVY; textSize = 17f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 44f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
            setShadowLayer(8f * s, 0f, 3f * s, Color.parseColor("#B3000000"))
        }
        val namePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_NAVY; textSize = 20f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val locPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 16f * s; typeface = bodyFont
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 14.5f * s; typeface = monoFont
        }

        val locBlock = buildString {
            append(addrText)
            if (payload.visitInfo.hasContent) append("\n${payload.visitInfo.summaryLine}")
            if (payload.geofence.isActive) append("\n◎ ${payload.geofence.statusText}")
        }
        val locL = StampRenderer.buildStaticLayout(locBlock, locPaint, (maxW - 36f * s).toInt().coerceAtLeast(80))
        val gpsL = StampRenderer.buildStaticLayout("📍 $gpsShort", monoPaint, (maxW - 36f * s).toInt().coerceAtLeast(80))

        val pillRowH = 42f * s
        val nameRowH = 42f * s
        val locBoxH = locL.height + gpsL.height + 28f * s
        val totalH = pillRowH + 10f * s + 48f * s + 8f * s + nameRowH + 10f * s + locBoxH

        var y = if (isTop) margin else h - margin - totalH

        // Row 1: tilted orange pop sticker + teal activity capsule
        val sw = stickerPaint.measureText(stickerText) + 32f * s
        canvas.save()
        canvas.rotate(-2f, margin + sw / 2f, y + pillRowH / 2f)
        canvas.drawRoundRect(RectF(margin, y, margin + sw, y + pillRowH), 21f * s, 21f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
        canvas.drawText(stickerText, margin + 16f * s, y + 27f * s, stickerPaint)
        canvas.restore()

        val actX = margin + sw + 12f * s
        val actText = payload.activityNote.ifBlank { "On Duty" }
        val aw = actPaint.measureText(actText) + 28f * s
        if (actX + aw <= w - margin) {
            canvas.save()
            canvas.rotate(1.5f, actX + aw / 2f, y + pillRowH / 2f)
            canvas.drawRoundRect(RectF(actX, y + 2f * s, actX + aw, y + pillRowH - 2f * s), 20f * s, 20f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE_BRIGHT })
            canvas.drawText(actText, actX + 14f * s, y + 26f * s, actPaint)
            canvas.restore()
        }
        y += pillRowH + 10f * s

        // Row 2: bold playful time + date
        canvas.drawText("$timeText  •  $dateText", margin, y + 36f * s, timePaint)
        y += 48f * s + 8f * s

        // Row 3: white capsule name tag
        val nw = (namePillPaint.measureText(nameText) + 34f * s).coerceAtMost(maxW.toFloat())
        canvas.drawRoundRect(RectF(margin, y, margin + nw, y + nameRowH), 21f * s, 21f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        canvas.drawText(nameText, margin + 17f * s, y + 27f * s, namePillPaint)
        y += nameRowH + 10f * s

        // Row 4: dark translucent capsule for address & coordinates
        val locRect = RectF(margin, y, margin + maxW, y + locBoxH)
        canvas.drawRoundRect(locRect, 18f * s, 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC0D2137") })
        canvas.drawRoundRect(
            locRect,
            18f * s,
            18f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 2.2f * s },
        )
        canvas.save(); canvas.translate(margin + 18f * s, y + 12f * s); locL.draw(canvas); canvas.restore()
        canvas.save(); canvas.translate(margin + 18f * s, y + 16f * s + locL.height); gpsL.draw(canvas); canvas.restore()
    }

    fun drawPolaroidStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        wordmark: Bitmap?,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val sidePad = 32f * s
        val topPad = 24f * s
        val botPad = 28f * s
        val textW = (w - sidePad * 2f).toInt().coerceAtLeast(100)

        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val gpsLine = StampRenderer.buildGpsLine(payload.gps, payload.preferences)
        val verifyLine = StampRenderer.buildVerifyLine(payload)

        val stampMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 16f * s; typeface = Typeface.create(displayFont, Typeface.BOLD); letterSpacing = 0.14f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_NAVY; textSize = 30f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_NAVY; textSize = 24f * s; typeface = Typeface.create(monoFont, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_MUTED; textSize = 17f * s; typeface = bodyFont
        }
        val gpsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C2410C"); textSize = 15.5f * s; typeface = monoFont
        }
        val verifyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 14f * s; typeface = Typeface.create(monoFont, Typeface.BOLD)
        }

        val infoLine = listOf(payload.activityNote, payload.visitInfo.summaryLine).filter { it.isNotBlank() }.joinToString("  •  ")
        val infoL = if (infoLine.isNotBlank()) StampRenderer.buildStaticLayout(infoLine, subPaint, textW) else null
        val addrL = StampRenderer.buildStaticLayout(addrText, subPaint, textW)
        val gpsL = StampRenderer.buildStaticLayout(gpsLine, gpsPaint, textW)
        val verifyL = if (verifyLine.isNotBlank()) StampRenderer.buildStaticLayout(verifyLine, verifyPaint, textW) else null

        val frameH = topPad + 24f * s + 38f * s + 10f * s +
            (infoL?.let { it.height + 4f * s } ?: 0f) +
            addrL.height + 4f * s + gpsL.height +
            (verifyL?.let { 5f * s + it.height } ?: 0f) + botPad
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) 0f else h - frameH

        // Warm cream polaroid strip
        canvas.drawRect(0f, top, w, top + frameH, Paint().apply { color = CREAM })
        canvas.drawLine(0f, top, w, top, Paint().apply { color = CREAM_BORDER; strokeWidth = 3f * s })

        var y = top + topPad
        StampRenderer.drawWordmark(canvas, wordmark, sidePad, y - 4f * s, 26f * s, onDarkPill = false)
        val dateW = subPaint.measureText(dateText)
        canvas.drawText(dateText, w - sidePad - dateW, y + 16f * s, subPaint)
        y += 26f * s

        canvas.drawText(payload.profile.displayName, sidePad, y + 28f * s, titlePaint)
        val tw = timePaint.measureText(timeText)
        canvas.drawText(timeText, w - sidePad - tw, y + 26f * s, timePaint)
        y += 40f * s

        canvas.drawLine(sidePad, y, w - sidePad, y, Paint().apply { color = CREAM_BORDER; strokeWidth = 1.5f * s })
        y += 8f * s

        if (infoL != null) {
            canvas.save(); canvas.translate(sidePad, y); infoL.draw(canvas); canvas.restore()
            y += infoL.height + 4f * s
        }
        canvas.save(); canvas.translate(sidePad, y); addrL.draw(canvas); canvas.restore()
        y += addrL.height + 4f * s
        canvas.save(); canvas.translate(sidePad, y); gpsL.draw(canvas); canvas.restore()
        if (verifyL != null) {
            y += gpsL.height + 5f * s
            canvas.save(); canvas.translate(sidePad, y); verifyL.draw(canvas); canvas.restore()
        }
    }

    fun drawBadgeSealStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: Float,
        payload: StampPayload,
        wordmark: Bitmap?,
        displayFont: Typeface,
        bodyFont: Typeface,
        monoFont: Typeface,
    ) {
        val margin = 28f * s
        val pad = 20f * s
        val sealDia = 154f * s
        val gap = 16f * s
        val maxCardW = (w - margin * 2f - sealDia - gap).coerceAtLeast(180f)
        val textW = (maxCardW - pad * 2f).toInt().coerceAtLeast(100)

        val timeShort = IndonesianTimeFormatter.formatTime(payload.timestampMillis, showSeconds = false).substringBefore(" ")
        val dateShort = IndonesianTimeFormatter.formatShortDate(payload.timestampMillis)
        val empMeta = StampRenderer.buildEmployeeMeta(payload.profile)
        val gpsLine = StampRenderer.buildGpsLine(payload.gps, payload.preferences)
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val verifyLine = StampRenderer.buildVerifyLine(payload)

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 22f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 15.5f * s; typeface = bodyFont
        }
        val gpsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.gps.hasCoordinates) EMERALD else AMBER; textSize = 15.5f * s; typeface = monoFont
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 15.5f * s; typeface = bodyFont
        }
        val verifyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 14.5f * s; typeface = monoFont
        }

        val nameL = StampRenderer.buildStaticLayout(payload.profile.displayName, namePaint, textW)
        val metaL = if (empMeta.isNotBlank()) StampRenderer.buildStaticLayout(empMeta, metaPaint, textW) else null
        val gpsL = StampRenderer.buildStaticLayout(gpsLine, gpsPaint, textW)
        val addrL = StampRenderer.buildStaticLayout(addrText, addrPaint, textW)
        val verifyL = if (verifyLine.isNotBlank()) StampRenderer.buildStaticLayout(verifyLine, verifyPaint, textW) else null

        var contentH = nameL.height +
            (metaL?.let { 2f * s + it.height } ?: 0f) +
            (if (payload.activityNote.isNotBlank()) 34f * s else 0f) +
            6f * s + gpsL.height + 3f * s + addrL.height +
            (verifyL?.let { 4f * s + it.height } ?: 0f)
        val totalH = maxOf(sealDia, contentH + pad * 2f)
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH

        // Draw circular official postmark seal on left
        val cx = margin + sealDia / 2f
        val cy = top + totalH / 2f
        val r = sealDia / 2f
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY_DEEP })
        canvas.drawCircle(
            cx,
            cy,
            r - 3f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 4f * s },
        )
        canvas.drawCircle(
            cx,
            cy,
            r - 13f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ORANGE_SOFT; style = Paint.Style.STROKE; strokeWidth = 1.6f * s
                pathEffect = DashPathEffect(floatArrayOf(6f * s, 5f * s), 0f)
            },
        )
        val sealTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE; textSize = 13f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER; letterSpacing = 0.08f
        }
        val sealTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 31f * s; typeface = Typeface.create(monoFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sealBotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD; textSize = 11.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sealDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 12f * s; typeface = bodyFont; textAlign = Paint.Align.CENTER
        }
        StampRenderer.drawWordmarkCentered(canvas, wordmark, cx, cy - 46f * s, 11.5f * s, onDarkPill = true)
        canvas.drawText(timeShort, cx, cy + 8f * s, sealTimePaint)
        canvas.drawText(dateShort, cx, cy + 28f * s, sealDatePaint)
        canvas.drawText("✓ TERVERIFIKASI", cx, cy + 47f * s, sealBotPaint)

        // Draw companion navy card on right
        val cardLeft = margin + sealDia + gap
        val cardRect = RectF(cardLeft, top, cardLeft + maxCardW, top + totalH)
        canvas.drawRoundRect(cardRect, 18f * s, 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN })
        canvas.drawRoundRect(
            cardRect,
            18f * s,
            18f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#59F26522"); style = Paint.Style.STROKE; strokeWidth = 1.6f * s },
        )

        var y = top + (totalH - contentH) / 2f
        val x = cardLeft + pad
        canvas.save(); canvas.translate(x, y); nameL.draw(canvas); canvas.restore()
        y += nameL.height
        if (metaL != null) {
            y += 2f * s; canvas.save(); canvas.translate(x, y); metaL.draw(canvas); canvas.restore(); y += metaL.height
        }
        if (payload.activityNote.isNotBlank()) {
            y += 6f * s
            StampRenderer.drawTagPill(canvas, x, y, payload.activityNote, s, bodyFont)
            y += 28f * s
        }
        y += 6f * s
        canvas.save(); canvas.translate(x, y); gpsL.draw(canvas); canvas.restore()
        y += gpsL.height + 3f * s
        canvas.save(); canvas.translate(x, y); addrL.draw(canvas); canvas.restore()
        if (verifyL != null) {
            y += addrL.height + 4f * s
            canvas.save(); canvas.translate(x, y); verifyL.draw(canvas); canvas.restore()
        }
    }
}
