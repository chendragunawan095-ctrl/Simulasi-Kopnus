package com.example.cam.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.StampPosition
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-resolution Android Canvas watermark renderers matching the 5 reference-modeled
 * Kopnuspos stamp layouts: FROST_STAMP, SLIM_RIBBON, TACTICAL_HUD, CORP_FRAME, and MAP_MODERN.
 * All text dynamically reflects app data (profile, activity, GPS, time, & verification).
 */
internal object StampReferenceStyles {

    private val ORANGE = Color.parseColor("#FF6B1A")
    private val ORANGE_LIGHT = Color.parseColor("#FF9A3C")
    private val ORANGE_DARK = Color.parseColor("#D94A00")
    private val NAVY = Color.parseColor("#0B2244")
    private val CORP_NAVY_BODY = Color.parseColor("#F20D2D57")
    private val FROST_TOP = Color.parseColor("#DCF2EEEA")
    private val FROST_BODY = Color.parseColor("#C23A3B3D")
    private val FROST_CHIP_BG = Color.parseColor("#CCEAECEF")
    private val FROST_CHIP_INK = Color.parseColor("#1E293B")
    private val SLIM_BG = Color.parseColor("#D81F2329")
    private val HUD_BG = Color.parseColor("#DE0B1A2D")
    private val HUD_HEADER = Color.parseColor("#F0112842")
    private val MAP_CARD_BG = Color.parseColor("#EC172E4E")
    private val WHITE = Color.parseColor("#F8FAFC")
    private val FROST = Color.parseColor("#E2ECFA")
    private val ORANGE_SOFT = Color.parseColor("#FFE4D6")
    private val EMERALD = Color.parseColor("#10B981")
    private val AMBER = Color.parseColor("#F59E0B")
    private val CORAL = Color.parseColor("#EF4444")

    /** 1) FROST_STAMP — Light frosted header + orange pill + dark glass body + 3 light chips. */
    fun drawFrostStamp(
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
        val cardW = w - margin * 2f
        val pad = 26f * s
        val headerH = 78f * s
        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis).uppercase()
        val coordsText = if (payload.gps.hasCoordinates) payload.gps.coordinatesFormatted else "Menunggu GPS…"
        val empName = payload.profile.displayName
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val badgeText = payload.activityNote.ifBlank { "GPS STAMP" }.uppercase()
        val extraLine = listOfNotNull(
            payload.visitInfo.summaryLine.takeIf { it.isNotBlank() },
            payload.geofence.statusText.takeIf { payload.geofence.isActive },
            payload.verificationCode.takeIf { payload.preferences.showVerificationCode && it.isNotBlank() },
        ).joinToString(" • ")

        val coordsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 27f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 21f * s; typeface = bodyFont
        }
        val extraPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ORANGE_SOFT; textSize = 18.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val dtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 22f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }

        val innerW = (cardW - pad * 2f).toInt().coerceAtLeast(100)
        val coordsL = StampRenderer.buildStaticLayout("●  $coordsText • $empName", coordsPaint, innerW)
        val addrL = StampRenderer.buildStaticLayout(addrText, addrPaint, innerW - (24f * s).toInt())
        val extraL = if (extraLine.isNotBlank()) StampRenderer.buildStaticLayout(extraLine, extraPaint, innerW) else null

        val chipH = 44f * s
        val bodyH = pad + coordsL.height + 8f * s + addrL.height +
            (extraL?.let { 8f * s + it.height } ?: 0f) +
            14f * s + 28f * s + 18f * s + chipH + pad
        val totalH = headerH + bodyH
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val cardRect = RectF(margin, top, margin + cardW, top + totalH)
        val r = 28f * s

        canvas.save()
        val clipPath = Path().apply { addRoundRect(cardRect, r, r, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Header strip
        canvas.drawRect(margin, top, margin + cardW, top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST_TOP })
        val frostLogoH = 38f * s
        StampRenderer.drawWordmark(canvas, wordmark, margin + pad, top + (headerH - frostLogoH) / 2f, frostLogoH, onDarkPill = false)

        // Glowing orange pill badge on right
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 20f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val badgeW = badgePaint.measureText(badgeText) + 46f * s
        val badgeH = 44f * s
        val bRect = RectF(margin + cardW - pad - badgeW, top + (headerH - badgeH) / 2f, margin + cardW - pad, top + (headerH + badgeH) / 2f)
        canvas.drawRoundRect(
            bRect, 14f * s, 14f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(bRect.left, bRect.top, bRect.right, bRect.bottom, ORANGE_LIGHT, ORANGE, Shader.TileMode.CLAMP)
            },
        )
        canvas.drawRoundRect(
            bRect, 14f * s, 14f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#99FFFFFF"); style = Paint.Style.STROKE; strokeWidth = 1.6f * s },
        )
        canvas.drawText(badgeText, bRect.left + 23f * s, bRect.centerY() + 7f * s, badgePaint)

        // Dark frosted body
        canvas.drawRect(margin, top + headerH, margin + cardW, top + totalH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST_BODY })

        var cy = top + headerH + pad
        canvas.save(); canvas.translate(margin + pad, cy); coordsL.draw(canvas); canvas.restore()
        cy += coordsL.height + 6f * s
        canvas.save(); canvas.translate(margin + pad + 24f * s, cy); addrL.draw(canvas); canvas.restore()
        cy += addrL.height
        if (extraL != null) {
            cy += 8f * s
            canvas.save(); canvas.translate(margin + pad + 24f * s, cy); extraL.draw(canvas); canvas.restore()
            cy += extraL.height
        }
        cy += 16f * s
        val dateTimeStr = "$dateText   |   $timeText"
        canvas.drawText(dateTimeStr, margin + pad, cy + 20f * s, dtPaint)
        cy += 38f * s

        // 3 light frosted telemetry chips
        val chips = buildList {
            if (payload.preferences.showAltitude) add(payload.gps.altitude?.let { "Alt: ${it.toInt()}m MSL" } ?: "Alt: —")
            add(payload.gps.accuracyMeters?.let { "Akurasi: ±${it.toInt()}m" } ?: "Akurasi: —")
            if (payload.preferences.showCompass) add(if (payload.gps.compassLabel.isNotBlank()) "Arah: ${payload.gps.compassLabel}" else "Arah: —")
        }
        if (chips.isNotEmpty()) {
            val gap = 12f * s
            val cw = (cardW - pad * 2f - gap * (chips.size - 1)) / chips.size
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FROST_CHIP_INK; textSize = 18.5f * s; typeface = Typeface.create(displayFont, Typeface.BOLD); textAlign = Paint.Align.CENTER
            }
            chips.forEachIndexed { idx, label ->
                val cx = margin + pad + idx * (cw + gap)
                val cr = RectF(cx, cy, cx + cw, cy + chipH)
                canvas.drawRoundRect(cr, 12f * s, 12f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST_CHIP_BG })
                canvas.drawRoundRect(
                    cr, 12f * s, 12f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CFFFFFFF"); style = Paint.Style.STROKE; strokeWidth = 1.4f * s },
                )
                canvas.drawText(label, cr.centerX(), cr.centerY() + 6.5f * s, chipPaint)
            }
        }
        canvas.restore()

        // Crisp translucent outer border
        canvas.drawRoundRect(
            cardRect, r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AAFFFFFF"); style = Paint.Style.STROKE; strokeWidth = 2.4f * s },
        )
    }

    /** 2) SLIM_RIBBON — Sleek dark full-width bottom ribbon with crisp white top hairline. */
    fun drawSlimRibbonStamp(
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
        val barH = 92f * s
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) 0f else h - barH
        canvas.drawRect(0f, top, w, top + barH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SLIM_BG })
        canvas.drawRect(0f, top, w, top + 2f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#99FFFFFF") })

        val slimLogoH = 26f * s
        val slimPillH = slimLogoH + (slimLogoH * 0.18f).coerceAtLeast(3f) * 2f
        val wmW = StampRenderer.drawWordmark(canvas, wordmark, 26f * s, top + (barH - slimPillH) / 2f, slimLogoH, onDarkPill = true)
        val divX = 26f * s + wmW + 20f * s
        canvas.drawLine(divX, top + 20f * s, divX, top + barH - 20f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66FFFFFF"); strokeWidth = 1.6f * s
        })

        val badgeColor = when (payload.gps.security.level) {
            SecurityLevel.VERIFIED -> EMERALD
            SecurityLevel.WARNING -> AMBER
            SecurityLevel.FAKE_DETECTED -> CORAL
        }
        val badgeText = when (payload.gps.security.level) {
            SecurityLevel.VERIFIED -> "GPS: VERIFIED"
            SecurityLevel.WARNING -> "GPS: CEK"
            SecurityLevel.FAKE_DETECTED -> "GPS: FAKE!"
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 18.5f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val rightW = rightPaint.measureText(badgeText) + 46f * s
        canvas.drawCircle(w - rightW + 6f * s, top + barH * 0.5f, 6.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
        canvas.drawText(badgeText, w - rightW + 20f * s, top + barH * 0.5f + 6.5f * s, rightPaint)

        val textX = divX + 20f * s
        val title = listOfNotNull(
            payload.profile.displayName,
            payload.activityNote.takeIf { it.isNotBlank() },
            payload.verificationCode.takeIf { payload.preferences.showVerificationCode && it.isNotBlank() },
        ).joinToString(" • ").uppercase()
        val shortDate = IndonesianTimeFormatter.formatShortDate(payload.timestampMillis)
        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val addrShort = StampRenderer.resolveAddress(payload.gps).take(46)
        val sub = buildString {
            append(if (payload.gps.hasCoordinates) payload.gps.coordinatesFormatted else "Cari GPS")
            append(" • $addrShort • $shortDate $timeText")
            payload.gps.accuracyMeters?.let { append(" • ±${it.toInt()}m") }
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 19.5f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FROST; textSize = 16.5f * s; typeface = bodyFont
        }
        canvas.drawText(title, textX, top + 38f * s, titlePaint)
        canvas.drawText(sub, textX, top + 66f * s, subPaint)
    }

    /** 3) TACTICAL_HUD — Corner L-brackets, orange hazard stripes, crosshair & circular compass dial. */
    fun drawTacticalHudStamp(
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
        val headerH = 62f * s
        val bodyH = 156f * s
        val footerH = 40f * s
        val totalH = headerH + bodyH + footerH
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val rect = RectF(margin, top, margin + cardW, top + totalH)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(rect, 18f * s, 18f * s, Path.Direction.CW) })
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HUD_BG })

        // Subtle grid
        val gridP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A94A3B8"); strokeWidth = 1f }
        var gx = margin + 40f * s
        while (gx < rect.right) { canvas.drawLine(gx, top, gx, rect.bottom, gridP); gx += 40f * s }
        var gy = top + 40f * s
        while (gy < rect.bottom) { canvas.drawLine(margin, gy, rect.right, gy, gridP); gy += 40f * s }

        // Diagonal orange hazard stripes left edge
        val stripeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; strokeWidth = 5f * s }
        var sy = top + headerH + 14f * s
        while (sy < rect.bottom - footerH - 12f * s) {
            canvas.drawLine(margin + 6f * s, sy + 12f * s, margin + 17f * s, sy, stripeP)
            sy += 15f * s
        }

        // Angled top header panel
        canvas.drawRect(margin, top, rect.right, top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HUD_HEADER })
        canvas.drawLine(margin, top + headerH, rect.right, top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6694A3B8"); strokeWidth = 1.5f * s })
        val hudLogoH = 26f * s
        val hudPillH = hudLogoH + (hudLogoH * 0.18f).coerceAtLeast(3f) * 2f
        val wmW = StampRenderer.drawWordmark(canvas, wordmark, margin + 24f * s, top + (headerH - hudPillH) / 2f, hudLogoH, onDarkPill = true)

        val tagText = if (payload.activityNote.isNotBlank()) "GPS STAMP • ${payload.activityNote.uppercase()}" else "GPS STAMP • FIELD REPORT"
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 16.5f * s; typeface = Typeface.create(displayFont, Typeface.BOLD) }
        val tagW = tagPaint.measureText(tagText) + 28f * s
        val tagRect = RectF(margin + 24f * s + wmW + 18f * s, top + 12f * s, margin + 24f * s + wmW + 18f * s + tagW, top + headerH - 12f * s)
        canvas.drawRoundRect(tagRect, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38FF6B1A") })
        canvas.drawRoundRect(tagRect, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 2f * s })
        canvas.drawText(tagText, tagRect.left + 14f * s, tagRect.centerY() + 6f * s, tagPaint)

        // Left telemetry text block
        val bodyTop = top + headerH
        val latStr = payload.gps.latitude?.let { "%.6f".format(it) } ?: "—"
        val lonStr = payload.gps.longitude?.let { "%.6f".format(it) } ?: "—"
        val headingStr = if (payload.gps.compassLabel.isNotBlank()) payload.gps.compassLabel else "—"
        val elevStr = payload.gps.altitude?.let { "${it.toInt()} m MSL" } ?: "—"
        val addrText = StampRenderer.resolveAddress(payload.gps)
        val dtLine = "${IndonesianTimeFormatter.formatDate(payload.timestampMillis)} • ${IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)} • ${payload.profile.displayName}"

        val monoP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 18.5f * s; typeface = monoFont }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST; textSize = 17.5f * s; typeface = bodyFont }
        val orangeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE_SOFT; textSize = 16.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD) }
        val tx = margin + 32f * s
        canvas.drawText("LAT: $latStr   |   LON: $lonStr", tx, bodyTop + 36f * s, monoP)
        canvas.drawText("ARAH: $headingStr   |   ALT: $elevStr", tx, bodyTop + 66f * s, monoP)
        canvas.drawText(addrText.take(56), tx, bodyTop + 98f * s, subP)
        canvas.drawText(dtLine, tx, bodyTop + 128f * s, orangeP)

        // Circular compass radar on right
        val dialR = 64f * s
        val dialCx = rect.right - dialR - 26f * s
        val dialCy = bodyTop + bodyH * 0.5f
        canvas.drawCircle(dialCx, dialCy, dialR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B00F253E") })
        canvas.drawCircle(dialCx, dialCy, dialR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AA94A3B8"); style = Paint.Style.STROKE; strokeWidth = 2f * s })
        canvas.drawCircle(dialCx, dialCy, dialR * 0.68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5594A3B8"); style = Paint.Style.STROKE; strokeWidth = 1.2f * s })
        val deg = payload.gps.compassDegrees ?: 35f
        val rad = Math.toRadians((deg - 90f).toDouble())
        val tipX = dialCx + (cos(rad) * dialR * 0.78f).toFloat()
        val tipY = dialCy + (sin(rad) * dialR * 0.78f).toFloat()
        canvas.drawLine(dialCx, dialCy, tipX, tipY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; strokeWidth = 4f * s; strokeCap = Paint.Cap.ROUND })
        canvas.drawCircle(tipX, tipY, 5.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
        canvas.drawCircle(dialCx, dialCy, 7.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        canvas.drawCircle(dialCx, dialCy, 5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") })

        val dirP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13f * s; typeface = Typeface.create(displayFont, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        dirP.color = ORANGE; canvas.drawText("N", dialCx, dialCy - dialR + 15f * s, dirP)
        dirP.color = WHITE; canvas.drawText("S", dialCx, dialCy + dialR - 6f * s, dirP)

        // Subtle orange crosshair left of dial
        val chX = dialCx - dialR - 46f * s
        val chY = dialCy
        canvas.drawCircle(chX, chY, 16f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#55CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1.2f * s })
        canvas.drawLine(chX - 24f * s, chY, chX + 24f * s, chY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; strokeWidth = 2.2f * s })
        canvas.drawLine(chX, chY - 24f * s, chX, chY + 24f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; strokeWidth = 2.2f * s })

        // Footer bar
        val footerTop = rect.bottom - footerH
        canvas.drawLine(margin + 14f * s, footerTop, rect.right - 14f * s, footerTop, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5594A3B8"); strokeWidth = 1.2f * s })
        val accStr = payload.gps.accuracyMeters?.let { "±${"%.1f".format(it)} m" } ?: "—"
        val footerTxt = "AKURASI: $accStr   |   SKOR: ${payload.gps.security.trustScore}   |   KODE: ${payload.verificationCode.ifBlank { "—" }}"
        canvas.drawText(footerTxt, margin + 26f * s, footerTop + 26f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST; textSize = 15.5f * s; typeface = monoFont })
        canvas.restore()

        canvas.drawRoundRect(rect, 18f * s, 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8894A3B8"); style = Paint.Style.STROKE; strokeWidth = 2f * s })
    }

    /** 4) CORP_FRAME — White corporate header + deep navy 2-col body + solid orange frame. */
    fun drawCorpFrameStamp(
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
        val margin = 26f * s
        val cardW = w - margin * 2f
        val headerH = 74f * s
        val bodyH = 178f * s
        val totalH = headerH + bodyH
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH
        val rect = RectF(margin, top, margin + cardW, top + totalH)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(rect, 22f * s, 22f * s, Path.Direction.CW) })
        canvas.drawRect(margin, top, rect.right, top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        val corpLogoH = 36f * s
        val wmW = StampRenderer.drawWordmark(canvas, wordmark, margin + 28f * s, top + (headerH - corpLogoH) / 2f, corpLogoH, onDarkPill = false)
        val divX = margin + 28f * s + wmW + 20f * s
        canvas.drawLine(divX, top + 18f * s, divX, top + headerH - 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8"); strokeWidth = 2f * s })
        val title = (payload.activityNote.ifBlank { payload.profile.branch.ifBlank { "GPS STAMP" } }).uppercase()
        canvas.drawText(title, divX + 20f * s, top + headerH * 0.61f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A5F"); textSize = 24f * s; typeface = Typeface.create(displayFont, Typeface.BOLD)
        })

        canvas.drawRect(margin, top + headerH, rect.right, rect.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CORP_NAVY_BODY })

        val coords = if (payload.gps.hasCoordinates) payload.gps.coordinatesFormatted else "—"
        val alt = payload.gps.altitude?.let { "${it.toInt()}m MSL" } ?: "—"
        val dateText = IndonesianTimeFormatter.formatDate(payload.timestampMillis)
        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        val acc = payload.gps.accuracyMeters?.let { "± ${"%.1f".format(it)}m" } ?: "—"
        val addr = StampRenderer.resolveAddress(payload.gps).take(62)

        val lPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 18.5f * s; typeface = Typeface.create(bodyFont, Typeface.BOLD) }
        val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST; textSize = 18.5f * s; typeface = bodyFont }
        val x1 = margin + 28f * s
        val x2 = margin + cardW * 0.54f
        var y = top + headerH + 38f * s
        drawField(canvas, "KOORDINAT:", coords, x1, y, lPaint, vPaint)
        if (payload.preferences.showAltitude) drawField(canvas, "TINGGI:", alt, x2, y, lPaint, vPaint)
        y += 38f * s
        drawField(canvas, "LOKASI:", addr, x1, y, lPaint, vPaint)
        y += 38f * s
        drawField(canvas, "TANGGAL:", dateText, x1, y, lPaint, vPaint)
        drawField(canvas, "WAKTU:", timeText, x2, y, lPaint, vPaint)
        y += 38f * s
        drawField(canvas, "AKURASI:", acc, x1, y, lPaint, vPaint)
        drawField(canvas, "PEGAWAI:", payload.profile.displayName, x2, y, lPaint, vPaint)
        canvas.restore()

        canvas.drawRoundRect(rect, 22f * s, 22f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 4.5f * s })
    }

    private fun drawField(canvas: Canvas, label: String, value: String, x: Float, y: Float, lp: Paint, vp: Paint) {
        canvas.drawText(label, x, y, lp)
        canvas.drawText(value, x + lp.measureText(label) + 8f, y, vp)
    }

    /** 5) MAP_MODERN — Navy glass card with orange swoop backing & overlapping folded mini-map pin graphic. */
    fun drawMapModernStamp(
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
        val cardLeft = margin + 52f * s
        val cardW = w - margin - cardLeft
        val bodyH = 166f * s
        val headerH = 52f * s
        val totalH = headerH + 10f * s + bodyH
        val top = if (payload.preferences.position == StampPosition.TOP_LEFT) margin else h - margin - totalH

        // Top floating KOPNUSPOS wordmark pill on left
        val mapLogoH = 30f * s
        val wmW = StampRenderer.measureWordmarkWidth(wordmark, mapLogoH, onDarkPill = false)
        val wmBg = RectF(margin, top, margin + wmW + 32f * s, top + headerH)
        canvas.drawRoundRect(wmBg, 14f * s, 14f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5FFFFFF") })
        StampRenderer.drawWordmark(canvas, wordmark, wmBg.left + 16f * s, wmBg.centerY() - mapLogoH / 2f, mapLogoH, onDarkPill = false)

        // Top right navy pill with orange lip
        val badgeTitle = payload.activityNote.ifBlank { "GPS Map Camera" }
        val badgeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 19f * s; typeface = Typeface.create(displayFont, Typeface.BOLD) }
        val bw = badgeP.measureText(badgeTitle) + 46f * s
        val br = RectF(w - margin - bw, top + 2f * s, w - margin, top + headerH)
        val brLip = RectF(br.left + 4f * s, br.top + 4f * s, br.right + 4f * s, br.bottom + 4f * s)
        canvas.drawRoundRect(brLip, 22f * s, 22f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
        canvas.drawRoundRect(br, 22f * s, 22f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY })
        canvas.drawText(badgeTitle, br.left + 23f * s, br.centerY() + 7f * s, badgeP)

        // Main card + orange bottom accent
        val cardTop = top + headerH + 10f * s
        val cardRect = RectF(cardLeft, cardTop, cardLeft + cardW, cardTop + bodyH)
        val lipRect = RectF(cardLeft, cardTop + 6f * s, cardLeft + cardW, cardTop + bodyH + 6f * s)
        canvas.drawRoundRect(lipRect, 30f * s, 30f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
        canvas.drawRoundRect(cardRect, 30f * s, 30f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MAP_CARD_BG })
        canvas.drawRoundRect(cardRect, 30f * s, 30f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#99FFFFFF"); style = Paint.Style.STROKE; strokeWidth = 2f * s })

        val tx = cardLeft + 104f * s
        val maxTextW = (cardRect.right - tx - 24f * s).toInt().coerceAtLeast(100)
        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 20f * s; typeface = Typeface.create(displayFont, Typeface.BOLD) }
        val addrP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = FROST; textSize = 18f * s; typeface = bodyFont }
        val monoP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 17.5f * s; typeface = monoFont }
        val dtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; textSize = 19.5f * s; typeface = Typeface.create(displayFont, Typeface.BOLD) }
        val divP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#77FFFFFF"); strokeWidth = 1.4f * s }

        canvas.drawText("Lokasi • ${payload.profile.displayName}", tx, cardTop + 34f * s, titleP)
        val addrL = StampRenderer.buildStaticLayout(StampRenderer.resolveAddress(payload.gps), addrP, maxTextW)
        canvas.save(); canvas.translate(tx, cardTop + 42f * s); addrL.draw(canvas); canvas.restore()

        val latStr = payload.gps.latitude?.let { "%.4f°".format(it) } ?: "—"
        val lonStr = payload.gps.longitude?.let { "%.4f°".format(it) } ?: "—"
        canvas.drawLine(tx, cardTop + 98f * s, cardRect.right - 22f * s, cardTop + 98f * s, divP)
        canvas.drawText("Lat: $latStr   |   Lon: $lonStr", tx, cardTop + 121f * s, monoP)
        canvas.drawLine(tx, cardTop + 131f * s, cardRect.right - 22f * s, cardTop + 131f * s, divP)
        val shortDate = IndonesianTimeFormatter.formatShortDate(payload.timestampMillis)
        val timeText = IndonesianTimeFormatter.formatTime(payload.timestampMillis, payload.preferences.showSeconds)
        canvas.drawText("$shortDate  $timeText", tx, cardTop + 154f * s, dtP)

        // Folded map & glossy orange pin overlapping left side
        drawFoldedMapPin(canvas, margin, cardTop + bodyH - 134f * s, 140f * s, 136f * s)
    }

    private fun drawFoldedMapPin(canvas: Canvas, x: Float, y: Float, mw: Float, mh: Float) {
        val mapPath = Path().apply {
            moveTo(x + mw * 0.04f, y + mh * 0.84f)
            lineTo(x + mw * 0.20f, y + mh * 0.56f)
            lineTo(x + mw * 0.46f, y + mh * 0.60f)
            lineTo(x + mw * 0.72f, y + mh * 0.52f)
            lineTo(x + mw * 0.94f, y + mh * 0.80f)
            lineTo(x + mw * 0.68f, y + mh * 0.92f)
            lineTo(x + mw * 0.36f, y + mh * 0.84f)
            close()
        }
        canvas.drawPath(mapPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE; style = Paint.Style.STROKE; strokeWidth = 8f })
        canvas.drawPath(mapPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val park = Path().apply {
            moveTo(x + mw * 0.14f, y + mh * 0.81f)
            lineTo(x + mw * 0.24f, y + mh * 0.61f)
            lineTo(x + mw * 0.46f, y + mh * 0.64f)
            lineTo(x + mw * 0.40f, y + mh * 0.80f)
            close()
        }
        canvas.drawPath(park, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#65C43E") })

        val water = Path().apply {
            moveTo(x + mw * 0.48f, y + mh * 0.64f)
            lineTo(x + mw * 0.70f, y + mh * 0.57f)
            lineTo(x + mw * 0.85f, y + mh * 0.77f)
            lineTo(x + mw * 0.65f, y + mh * 0.86f)
            close()
        }
        canvas.drawPath(water, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B8CE8") })

        val roadP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 5f }
        canvas.drawLine(x + mw * 0.12f, y + mh * 0.72f, x + mw * 0.88f, y + mh * 0.68f, roadP)
        canvas.drawLine(x + mw * 0.38f, y + mh * 0.59f, x + mw * 0.56f, y + mh * 0.88f, roadP)
        canvas.drawPath(mapPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY; style = Paint.Style.STROKE; strokeWidth = 2.8f })

        val px = x + mw * 0.50f
        val py = y + mh * 0.30f
        val pr = mw * 0.21f
        val pinPath = Path().apply {
            moveTo(px, y + mh * 0.74f)
            cubicTo(px - pr * 0.4f, y + mh * 0.54f, px - pr, py + pr * 0.8f, px - pr, py)
            cubicTo(px - pr, py - pr * 0.9f, px + pr, py - pr * 0.9f, px + pr, py)
            cubicTo(px + pr, py + pr * 0.8f, px + pr * 0.4f, y + mh * 0.54f, px, y + mh * 0.74f)
            close()
        }
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 6f })
        canvas.drawPath(
            pinPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(px, py - pr, px, y + mh * 0.74f, intArrayOf(ORANGE_LIGHT, ORANGE, ORANGE_DARK), null, Shader.TileMode.CLAMP)
            },
        )
        canvas.drawCircle(px, py, pr * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }
}
