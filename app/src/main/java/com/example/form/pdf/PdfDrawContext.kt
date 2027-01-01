package com.example.form.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.form.data.FieldAdjustment
import com.example.form.model.FormKeys
import com.example.form.util.IndoFormat
import com.example.form.util.SignatureCodec
import com.example.form.util.SignatureSizeHelper
import java.util.Locale
import kotlin.math.roundToInt

private val PDF_UPPER_LOCALE: Locale = Locale.forLanguageTag("id-ID")

enum class DrawnElementKind(val label: String) {
    TEXT("Teks"),
    CHECK("Centang"),
    BOXED_DIGITS("Angka Kotak"),
    SIGNATURE("Tanda Tangan")
}

/**
 * Normalized bounding box of an element actually drawn on an A4 PDF page,
 * enabling interactive tap-to-select and drag-to-adjust manual positioning.
 */
data class DrawnElementMeta(
    val key: String,
    val label: String,
    val kind: DrawnElementKind,
    val leftN: Float,
    val topN: Float,
    val rightN: Float,
    val bottomN: Float,
    val isBoxedDigits: Boolean = false,
    val baseSizePt: Float = 0f,
    val defaultBold: Boolean = false
)

/**
 * Helper drawing context mapping normalized [0..1] template ratios onto the exact
 * aspect-fitted destination rectangle of an A4 page, plus printer mm calibration offset
 * and saved per-field manual adjustments (dx, dy, font scale, boxed-digit spacing).
 */
class PdfDrawContext(
    val canvas: Canvas,
    val dest: RectF,
    val payload: Map<String, String>,
    val offsetXPt: Float = 0f,
    val offsetYPt: Float = 0f,
    normalTypeface: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL),
    boldTypeface: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
    private val inkColor: Int = Color.rgb(12, 28, 56),
    private val fontSizeMultiplier: Float = 1.0f,
    private val pageKey: String = "",
    private val fieldAdjustments: Map<String, FieldAdjustment> = emptyMap(),
    private val recordElements: MutableList<DrawnElementMeta>? = null,
    private val stampAoSignature: Boolean = true,
    private val stampAdminSignature: Boolean = true,
    private val stampKacabSignature: Boolean = true
) {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        typeface = normalTypeface
    }

    private val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        typeface = boldTypeface
    }

    private val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val erasePaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    fun px(nx: Float): Float = dest.left + nx * dest.width() + offsetXPt
    fun py(ny: Float): Float = dest.top + ny * dest.height() + offsetYPt
    fun pw(nw: Float): Float = nw * dest.width()
    fun ph(nh: Float): Float = nh * dest.height()

    private fun makeFieldKey(tag: String, nx: Float, ny: Float): String =
        "$tag|${(nx * 1000f).roundToInt()}|${(ny * 1000f).roundToInt()}"

    private fun adjFor(key: String): FieldAdjustment = fieldAdjustments[key] ?: FieldAdjustment()

    private fun configureTextPaint(defaultBold: Boolean, adj: FieldAdjustment): Paint {
        val wantBold = when (adj.boldOverride) {
            1 -> true
            -1 -> false
            else -> defaultBold
        }
        val p = if (wantBold) boldPaint else textPaint
        p.isFakeBoldText = wantBold && !(p.typeface?.isBold ?: false)
        p.textSkewX = if (adj.italic) -0.22f else 0f
        return p
    }

    private fun recordBox(
        key: String,
        label: String,
        kind: DrawnElementKind,
        leftPx: Float,
        topPx: Float,
        rightPx: Float,
        bottomPx: Float,
        baseSizePt: Float = 0f,
        defaultBold: Boolean = false
    ) {
        val list = recordElements ?: return
        val w = dest.width().coerceAtLeast(1f)
        val h = dest.height().coerceAtLeast(1f)
        val lN = ((leftPx - dest.left) / w).coerceIn(0f, 1f)
        val tN = ((topPx - dest.top) / h).coerceIn(0f, 1f)
        val rN = ((rightPx - dest.left) / w).coerceIn(0f, 1f)
        val bN = ((bottomPx - dest.top) / h).coerceIn(0f, 1f)
        val cleanLabel = label.replace("\n", " ").trim().take(24).ifBlank { kind.label }
        list.add(
            DrawnElementMeta(
                key = key,
                label = cleanLabel,
                kind = kind,
                leftN = minOf(lN, rN),
                topN = minOf(tN, bN),
                rightN = maxOf(lN, rN),
                bottomN = maxOf(tN, bN),
                isBoxedDigits = kind == DrawnElementKind.BOXED_DIGITS,
                baseSizePt = baseSizePt,
                defaultBold = defaultBold
            )
        )
    }

    fun get(key: String): String = payload[key].orEmpty().trim()
    fun upper(key: String): String = get(key).uppercase()

    fun ttlCombined(placeKey: String = FormKeys.TEMPAT_LAHIR, dateKey: String = FormKeys.TGL_LAHIR): String {
        val place = get(placeKey)
        val date = get(dateKey)
        return when {
            place.isNotBlank() && date.isNotBlank() -> "$place, $date"
            place.isNotBlank() -> place
            else -> date
        }
    }

    fun fullAlamatKtp(): String {
        val base = get(FormKeys.ALAMAT_KTP)
        val rtRw = get(FormKeys.RT_RW_KTP).takeIf { it.isNotBlank() }?.let { "RT/RW $it" }.orEmpty()
        val kel = get(FormKeys.KEL_KTP).takeIf { it.isNotBlank() }?.let { "Kel. $it" }.orEmpty()
        val kec = get(FormKeys.KEC_KTP).takeIf { it.isNotBlank() }?.let { "Kec. $it" }.orEmpty()
        val kota = get(FormKeys.KOTA_KTP)
        return listOf(base, rtRw, kel, kec, kota).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun domisiliOrKtp(domKey: String, ktpKey: String): String {
        val same = get(FormKeys.DOMISILI_SAMA_KTP) != "false"
        return if (same) get(ktpKey) else get(domKey).ifBlank { get(ktpKey) }
    }

    fun fullAlamatDomisili(): String {
        if (get(FormKeys.DOMISILI_SAMA_KTP) != "false") return fullAlamatKtp()
        val base = get(FormKeys.ALAMAT_DOMISILI)
        val rtRw = get(FormKeys.RT_RW_DOMISILI).takeIf { it.isNotBlank() }?.let { "RT/RW $it" }.orEmpty()
        val kel = get(FormKeys.KEL_DOMISILI).takeIf { it.isNotBlank() }?.let { "Kel. $it" }.orEmpty()
        val kec = get(FormKeys.KEC_DOMISILI).takeIf { it.isNotBlank() }?.let { "Kec. $it" }.orEmpty()
        val kota = get(FormKeys.KOTA_DOMISILI)
        return listOf(base, rtRw, kel, kec, kota).filter { it.isNotBlank() }.joinToString(", ").ifBlank { fullAlamatKtp() }
    }

    fun kotaDanTanggalSurat(): String {
        val kota = get(FormKeys.KOTA_SURAT)
        val tgl = get(FormKeys.TGL_SURAT)
        return listOf(kota, tgl).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun drawText(
        text: String,
        nx: Float,
        ny: Float,
        sizePt: Float = 8.2f,
        maxWidthN: Float = 0.50f,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
        minSizePt: Float = 4.2f,
        maxHeightN: Float = 0f
    ) {
        if (text.isBlank()) return
        val upperText = text.uppercase(PDF_UPPER_LOCALE)
        val key = makeFieldKey("txt", nx, ny)
        val adj = adjFor(key)
        val enx = nx + adj.dxN
        val eny = ny + adj.dyN

        val p = configureTextPaint(bold, adj)
        p.textAlign = align
        p.textScaleX = 1.0f

        var sz = sizePt * fontSizeMultiplier * adj.sizeScale
        p.textSize = sz
        val maxW = pw(maxWidthN)
        val maxH = if (maxHeightN > 0f) ph(maxHeightN) else Float.MAX_VALUE

        // 1. Respect maximum vertical space if specified
        while (sz > minSizePt && maxH < Float.MAX_VALUE) {
            val fm = p.fontMetrics
            if ((fm.descent - fm.ascent) <= maxH) break
            sz = (sz - 0.25f).coerceAtLeast(minSizePt)
            p.textSize = sz
        }

        // 2. Smoothly shrink font size so text fits horizontally
        while (sz > minSizePt && maxW > 0f && p.measureText(upperText) > maxW) {
            sz = (sz - 0.25f).coerceAtLeast(minSizePt)
            p.textSize = sz
        }

        // 3. Gently condense letter width if still wider
        var measured = p.measureText(upperText)
        if (maxW > 0f && measured > maxW) {
            val scale = (maxW / measured).coerceIn(0.68f, 1.0f)
            p.textScaleX = scale
            measured = p.measureText(upperText)
        }

        val baseX = px(enx)
        val baseY = py(eny)
        val fm = p.fontMetrics
        val drawTextFinal = if (maxW > 0f && measured > maxW) {
            ellipsizeToWidth(upperText, p, maxW)
        } else {
            upperText
        }
        val actualW = p.measureText(drawTextFinal).coerceAtLeast(pw(0.025f))

        val clipLeft = when (align) {
            Paint.Align.LEFT -> baseX - 1f
            Paint.Align.CENTER -> baseX - maxW / 2f - 1f
            Paint.Align.RIGHT -> baseX - maxW - 1f
        }
        val clipRight = when (align) {
            Paint.Align.LEFT -> baseX + maxW + 1f
            Paint.Align.CENTER -> baseX + maxW / 2f + 1f
            Paint.Align.RIGHT -> baseX + 1f
        }
        val clipTop = baseY + fm.ascent - 1.5f
        val clipBottom = baseY + fm.descent + 1.5f

        canvas.save()
        if (maxW > 0f) {
            canvas.clipRect(clipLeft, clipTop, clipRight, clipBottom)
        }
        canvas.drawText(drawTextFinal, baseX, baseY, p)
        canvas.restore()
        p.textScaleX = 1.0f
        p.isFakeBoldText = false
        p.textSkewX = 0f

        val boxL = when (align) {
            Paint.Align.LEFT -> baseX
            Paint.Align.CENTER -> baseX - actualW / 2f
            Paint.Align.RIGHT -> baseX - actualW
        }
        val boxR = boxL + actualW
        recordBox(
            key = key,
            label = drawTextFinal,
            kind = DrawnElementKind.TEXT,
            leftPx = boxL - 2f,
            topPx = baseY + fm.ascent - 1f,
            rightPx = boxR + 2f,
            bottomPx = baseY + fm.descent + 1f,
            baseSizePt = sizePt * fontSizeMultiplier,
            defaultBold = bold
        )
    }

    fun drawWrapped(
        text: String,
        nx: Float,
        ny: Float,
        maxWidthN: Float,
        lineHeightN: Float = 0.015f,
        maxLines: Int = 2,
        sizePt: Float = 7.6f,
        bold: Boolean = false,
        minSizePt: Float = 4.0f
    ) {
        if (text.isBlank()) return
        val upperText = text.uppercase(PDF_UPPER_LOCALE)
        val key = makeFieldKey("wrap", nx, ny)
        val adj = adjFor(key)
        val enx = nx + adj.dxN
        val eny = ny + adj.dyN

        val p = configureTextPaint(bold, adj)
        p.textAlign = Paint.Align.LEFT
        p.textScaleX = 1.0f

        val maxW = pw(maxWidthN)
        val baseLineH = ph(lineHeightN)
        if (maxW <= 0f || maxLines <= 0) return

        var sz = sizePt * fontSizeMultiplier * adj.sizeScale
        var chosenLines: List<String> = emptyList()
        var chosenLineH = baseLineH

        while (true) {
            p.textSize = sz
            val fm = p.fontMetrics
            val minNaturalH = (fm.descent - fm.ascent) * 1.05f
            chosenLineH = if (minNaturalH < baseLineH) baseLineH else minNaturalH
            val totalAvailableH = baseLineH * maxLines
            if (maxLines > 1 && chosenLineH * (maxLines - 1) + (fm.descent - fm.ascent) > totalAvailableH * 1.05f) {
                chosenLineH = ((totalAvailableH - (fm.descent - fm.ascent)) / (maxLines - 1)).coerceAtLeast(minNaturalH * 0.92f)
            }

            val wrapped = wrapTextToWidth(upperText, p, maxW)
            val verticalFits = (wrapped.size - 1) * chosenLineH + (fm.descent - fm.ascent) <= totalAvailableH * 1.08f
            if ((wrapped.size <= maxLines && verticalFits) || sz <= minSizePt) {
                chosenLines = wrapped
                break
            }
            sz = (sz - 0.25f).coerceAtLeast(minSizePt)
        }

        if (chosenLines.size > maxLines) {
            p.textScaleX = 0.78f
            chosenLines = wrapTextToWidth(upperText, p, maxW)
        }

        val linesToDraw = if (chosenLines.size > maxLines) {
            val head = chosenLines.take(maxLines - 1)
            val tailMerged = chosenLines.drop(maxLines - 1).joinToString(" ")
            head + ellipsizeToWidth(tailMerged, p, maxW)
        } else {
            chosenLines
        }

        val baseX = px(enx)
        val baseY = py(eny)
        val fm = p.fontMetrics
        val clipTop = baseY + fm.ascent - 1.5f
        val clipBottom = baseY + (linesToDraw.size - 1).coerceAtLeast(0) * chosenLineH + fm.descent + 1.5f
        val maxLineW = linesToDraw.maxOfOrNull { p.measureText(it) }?.coerceAtLeast(pw(0.04f)) ?: maxW

        canvas.save()
        canvas.clipRect(baseX - 1f, clipTop, baseX + maxW + 1f, baseY + (maxLines - 1) * chosenLineH + fm.descent + 1.5f)
        linesToDraw.forEachIndexed { idx, line ->
            canvas.drawText(line, baseX, baseY + idx * chosenLineH, p)
        }
        canvas.restore()
        p.textScaleX = 1.0f
        p.isFakeBoldText = false
        p.textSkewX = 0f

        recordBox(
            key = key,
            label = upperText,
            kind = DrawnElementKind.TEXT,
            leftPx = baseX - 2f,
            topPx = clipTop,
            rightPx = baseX + maxLineW + 2f,
            bottomPx = clipBottom,
            baseSizePt = sizePt * fontSizeMultiplier,
            defaultBold = bold
        )
    }

    /**
     * Draw wrapped uppercase text strictly inside a cell rectangle [leftN, topN, rightN, bottomN],
     * automatically scaling font size down (and slightly condensing if needed) so every line stays
     * neatly padded inside the cell borders and vertically centered within the row.
     */
    fun drawWrappedInBox(
        text: String,
        leftN: Float,
        topN: Float,
        rightN: Float,
        bottomN: Float,
        padXN: Float = 0.006f,
        padYN: Float = 0.0025f,
        maxLines: Int = 3,
        sizePt: Float = 6.6f,
        minSizePt: Float = 3.5f,
        bold: Boolean = false,
        lineSpacingFactor: Float = 1.12f
    ) {
        if (text.isBlank() || maxLines <= 0) return
        val upperText = text.uppercase(PDF_UPPER_LOCALE)
        val key = makeFieldKey("wrap", leftN, topN)
        val adj = adjFor(key)

        val lN = leftN + adj.dxN
        val rN = rightN + adj.dxN
        val tN = topN + adj.dyN
        val bN = bottomN + adj.dyN

        val innerL = px(lN + padXN)
        val innerR = px(rN - padXN)
        val innerT = py(tN + padYN)
        val innerB = py(bN - padYN)
        val maxW = (innerR - innerL).coerceAtLeast(1f)
        val maxH = (innerB - innerT).coerceAtLeast(1f)

        val p = configureTextPaint(bold, adj)
        p.textAlign = Paint.Align.LEFT
        p.textScaleX = 1.0f

        var sz = sizePt * fontSizeMultiplier * adj.sizeScale
        var chosenLines: List<String> = emptyList()
        var chosenLineH = 0f

        while (true) {
            p.textSize = sz
            val fm = p.fontMetrics
            val glyphH = fm.descent - fm.ascent
            val lineH = glyphH * lineSpacingFactor
            val wrapped = wrapTextToWidth(upperText, p, maxW)
            val totalH = if (wrapped.isEmpty()) 0f else (wrapped.size - 1) * lineH + glyphH
            if ((wrapped.size <= maxLines && totalH <= maxH) || sz <= minSizePt) {
                chosenLines = wrapped
                chosenLineH = lineH
                break
            }
            sz = (sz - 0.2f).coerceAtLeast(minSizePt)
        }

        // If still overflowing at minSizePt, gently condense letter width to fit cleanly
        if (chosenLines.size > maxLines ||
            (chosenLines.isNotEmpty() && ((chosenLines.size - 1) * chosenLineH + (p.fontMetrics.descent - p.fontMetrics.ascent)) > maxH)
        ) {
            var scaleX = 0.92f
            while (scaleX >= 0.70f) {
                p.textScaleX = scaleX
                val wrapped = wrapTextToWidth(upperText, p, maxW)
                val fm = p.fontMetrics
                val totalH = if (wrapped.isEmpty()) 0f else (wrapped.size - 1) * chosenLineH + (fm.descent - fm.ascent)
                chosenLines = wrapped
                if (wrapped.size <= maxLines && totalH <= maxH) break
                scaleX -= 0.04f
            }
        }

        val linesToDraw = if (chosenLines.size > maxLines) {
            val head = chosenLines.take(maxLines - 1)
            val tailMerged = chosenLines.drop(maxLines - 1).joinToString(" ")
            head + ellipsizeToWidth(tailMerged, p, maxW)
        } else {
            chosenLines
        }
        if (linesToDraw.isEmpty()) {
            p.textScaleX = 1.0f
            p.isFakeBoldText = false
            p.textSkewX = 0f
            return
        }

        val fm = p.fontMetrics
        val glyphH = fm.descent - fm.ascent
        val blockH = (linesToDraw.size - 1) * chosenLineH + glyphH
        val startTop = innerT + ((maxH - blockH) / 2f).coerceAtLeast(0f)
        val firstBaseline = startTop - fm.ascent
        val maxLineW = linesToDraw.maxOfOrNull { p.measureText(it) }?.coerceAtMost(maxW) ?: maxW

        canvas.save()
        // Clip strictly inside the cell borders so text can never bleed into adjacent columns/rows
        canvas.clipRect(px(lN) + 1f, py(tN) + 1f, px(rN) - 1f, py(bN) - 1f)
        linesToDraw.forEachIndexed { idx, line ->
            canvas.drawText(line, innerL, firstBaseline + idx * chosenLineH, p)
        }
        canvas.restore()
        p.textScaleX = 1.0f
        p.isFakeBoldText = false
        p.textSkewX = 0f

        recordBox(
            key = key,
            label = upperText,
            kind = DrawnElementKind.TEXT,
            leftPx = innerL - 2f,
            topPx = startTop - 1f,
            rightPx = innerL + maxLineW + 2f,
            bottomPx = startTop + blockH + 1f,
            baseSizePt = sizePt * fontSizeMultiplier,
            defaultBold = bold
        )
    }

    private fun wrapTextToWidth(text: String, paint: Paint, maxW: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxW) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder()
                }
                if (paint.measureText(word) <= maxW) {
                    current.append(word)
                } else {
                    var start = 0
                    while (start < word.length) {
                        val count = paint.breakText(word, start, word.length, true, maxW, null).coerceAtLeast(1)
                        val chunk = word.substring(start, start + count)
                        if (start + count < word.length) {
                            lines.add(chunk)
                        } else {
                            current.append(chunk)
                        }
                        start += count
                    }
                }
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun ellipsizeToWidth(text: String, paint: Paint, maxW: Float): String {
        val ellipsis = "…"
        val ellW = paint.measureText(ellipsis)
        if (maxW <= ellW) return text.take(1)
        val count = paint.breakText(text, true, maxW - ellW, null).coerceAtLeast(0)
        return text.take(count).trimEnd() + ellipsis
    }

    fun drawCheck(nx: Float, ny: Float, sizePt: Float = 8.5f, active: Boolean) {
        if (!active) return
        val key = makeFieldKey("chk", nx, ny)
        val adj = adjFor(key)
        val cx = px(nx + adj.dxN)
        val cy = py(ny + adj.dyN)
        val sz = sizePt * adj.sizeScale
        checkPaint.strokeWidth = (sz * 0.16f).coerceAtLeast(1.2f)
        canvas.drawLine(cx - sz * 0.35f, cy, cx - sz * 0.08f, cy + sz * 0.30f, checkPaint)
        canvas.drawLine(cx - sz * 0.08f, cy + sz * 0.30f, cx + sz * 0.42f, cy - sz * 0.36f, checkPaint)

        val pad = maxOf(sz * 0.65f, 6f)
        recordBox(key, "Centang", DrawnElementKind.CHECK, cx - pad, cy - pad, cx + pad, cy + pad)
    }

    /** Draw a clean horizontal strikethrough line across an unchosen printed option (e.g. P / L, Sendiri / Janda / Duda). */
    fun drawStrikeThrough(
        leftN: Float,
        rightN: Float,
        ny: Float,
        label: String = "Coret",
        strokePt: Float = 1.6f
    ) {
        val key = makeFieldKey("stk", leftN, ny)
        val adj = adjFor(key)
        val cxN = (leftN + rightN) / 2f + adj.dxN
        val cyN = ny + adj.dyN
        val halfWN = ((rightN - leftN) / 2f) * adj.sizeScale
        val x1 = px(cxN - halfWN)
        val x2 = px(cxN + halfWN)
        val y = py(cyN)
        checkPaint.strokeWidth = (strokePt * adj.sizeScale).coerceAtLeast(1.1f)
        canvas.drawLine(x1, y, x2, y, checkPaint)

        val padY = maxOf(strokePt * 2.5f, 5f)
        recordBox(key, label, DrawnElementKind.CHECK, x1 - 2f, y - padY, x2 + 2f, y + padY)
    }

    /** Draw individual characters spaced evenly across a row of boxes (e.g. DD MM YYYY, NIK, NPWP). */
    fun drawSpacedChars(
        text: String,
        startNx: Float,
        ny: Float,
        stepNx: Float,
        sizePt: Float = 8.0f,
        fieldLabel: String? = null
    ) {
        val clean = text.trim().uppercase(PDF_UPPER_LOCALE)
        if (clean.isEmpty()) return
        val key = makeFieldKey("box", startNx, ny)
        val adj = adjFor(key)
        val eStartNx = startNx + adj.dxN
        val eNy = ny + adj.dyN
        val eStepNx = stepNx * adj.stepScale

        val boxW = pw(eStepNx) * 0.85f
        var sz = sizePt * fontSizeMultiplier * adj.sizeScale
        val p = configureTextPaint(defaultBold = true, adj = adj)
        p.textSize = sz
        p.textAlign = Paint.Align.CENTER
        while (sz > 4.2f && boxW > 0f && p.measureText("W") > boxW) {
            sz -= 0.25f
            p.textSize = sz
        }
        val baseY = py(eNy)
        clean.forEachIndexed { i, ch ->
            canvas.drawText(ch.toString(), px(eStartNx + i * eStepNx), baseY, p)
        }
        val fm = p.fontMetrics
        p.isFakeBoldText = false
        p.textSkewX = 0f
        val leftPx = px(eStartNx) - pw(eStepNx) * 0.5f
        val rightPx = px(eStartNx + (clean.length - 1).coerceAtLeast(0) * eStepNx) + pw(eStepNx) * 0.5f
        val displayLabel = if (!fieldLabel.isNullOrBlank()) "$fieldLabel: $clean" else "Kotak: $clean"
        recordBox(
            key = key,
            label = displayLabel,
            kind = DrawnElementKind.BOXED_DIGITS,
            leftPx = leftPx,
            topPx = baseY + fm.ascent - 1.5f,
            rightPx = rightPx,
            bottomPx = baseY + fm.descent + 1.5f,
            baseSizePt = sizePt * fontSizeMultiplier,
            defaultBold = true
        )
    }

    fun drawSignatureBox(sigKey: String, leftN: Float, topN: Float, rightN: Float, bottomN: Float, strokePt: Float = 1.4f) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) return
        val encoded = get(sigKey)
        if (encoded.isBlank()) return
        drawAdjustedSignature(sigKey, encoded, leftN, topN, rightN, bottomN, strokePt)
    }

    fun drawRoleSignatureBox(
        primaryKey: String,
        leftN: Float,
        topN: Float,
        rightN: Float,
        bottomN: Float,
        fallbackKey: String = FormKeys.SIG_PETUGAS,
        strokePt: Float = 1.4f
    ) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) return
        val allowed = when (primaryKey) {
            FormKeys.SIG_AO -> stampAoSignature
            FormKeys.SIG_ADMIN -> stampAdminSignature
            FormKeys.SIG_KACAB -> stampKacabSignature
            else -> true
        }
        if (!allowed) return
        val encoded = get(primaryKey).ifBlank { if (fallbackKey.isNotBlank()) get(fallbackKey) else "" }
        if (encoded.isBlank()) return
        drawAdjustedSignature(primaryKey, encoded, leftN, topN, rightN, bottomN, strokePt)
    }

    private fun payloadSizeScaleFor(labelKey: String): Float {
        val sizeKey = when (labelKey) {
            FormKeys.SIG_NASABAH -> FormKeys.SIG_NASABAH_SIZE
            FormKeys.SIG_PASANGAN -> FormKeys.SIG_PASANGAN_SIZE
            FormKeys.SIG_AO -> FormKeys.SIG_AO_SIZE
            FormKeys.SIG_ADMIN -> FormKeys.SIG_ADMIN_SIZE
            FormKeys.SIG_KACAB -> FormKeys.SIG_KACAB_SIZE
            else -> return 1f
        }
        val level = SignatureSizeHelper.parseLevel(payload[sizeKey])
        return SignatureSizeHelper.levelToScale(level)
    }

    private fun drawAdjustedSignature(
        labelKey: String,
        encoded: String,
        leftN: Float,
        topN: Float,
        rightN: Float,
        bottomN: Float,
        strokePt: Float
    ) {
        val key = makeFieldKey("sig", leftN, topN)
        val adj = adjFor(key)
        val baseScale = payloadSizeScaleFor(labelKey)
        val combinedScale = (baseScale * adj.sizeScale).coerceIn(0.35f, 2.80f)
        val cxN = (leftN + rightN) / 2f + adj.dxN
        val cyN = (topN + bottomN) / 2f + adj.dyN
        val halfWN = (((rightN - leftN) / 2f) * combinedScale).coerceAtMost(0.45f)
        val halfHN = (((bottomN - topN) / 2f) * combinedScale).coerceAtMost(0.30f)
        val rect = RectF(px(cxN - halfWN), py(cyN - halfHN), px(cxN + halfWN), py(cyN + halfHN))
        SignatureCodec.drawSignature(canvas, encoded, rect, strokePt * combinedScale)
        val friendly = when (labelKey) {
            FormKeys.SIG_NASABAH -> "TTD Nasabah"
            FormKeys.SIG_PASANGAN -> "TTD Pasangan"
            FormKeys.SIG_AO -> "TTD AO"
            FormKeys.SIG_ADMIN -> "TTD Admin"
            FormKeys.SIG_KACAB -> "TTD Kacab"
            else -> "Tanda Tangan"
        }
        recordBox(key, friendly, DrawnElementKind.SIGNATURE, rect.left, rect.top, rect.right, rect.bottom)
    }

    fun eraseRect(leftN: Float, topN: Float, rightN: Float, bottomN: Float) {
        canvas.drawRect(px(leftN), py(topN), px(rightN), py(bottomN), erasePaint)
    }

    fun drawRupiahAmount(key: String, nx: Float, ny: Float, sizePt: Float = 8.2f, maxWidthN: Float = 0.25f, bold: Boolean = false) {
        val amt = IndoFormat.parseLongSafe(get(key))
        if (amt <= 0L) return
        drawText(IndoFormat.formatRupiah(amt), nx, ny, sizePt = sizePt, maxWidthN = maxWidthN, bold = bold)
    }
}
