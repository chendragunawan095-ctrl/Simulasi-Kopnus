package com.example.form.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.Base64
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Dual-format signature codec supporting BOTH:
 *  1) Vector finger-drawn strokes: "x1,y1;x2,y2|x3,y3;x4,y4" (normalized 0..1000)
 *  2) Background-removed gallery PNG images: "png:<base64>"
 */
object SignatureCodec {
    const val PNG_PREFIX = "png:"

    fun isImageSignature(encoded: String): Boolean = encoded.startsWith(PNG_PREFIX)

    fun decodeBitmap(encoded: String): Bitmap? {
        if (!isImageSignature(encoded)) return null
        return try {
            val bytes = Base64.decode(encoded.removePrefix(PNG_PREFIX), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun encode(strokes: List<List<Pair<Float, Float>>>): String {
        if (strokes.isEmpty()) return ""
        return strokes.filter { it.size >= 2 }.joinToString("|") { stroke ->
            stroke.joinToString(";") { (x, y) ->
                "${(x.coerceIn(0f, 1f) * 1000f).roundToInt()},${(y.coerceIn(0f, 1f) * 1000f).roundToInt()}"
            }
        }.take(6000)
    }

    fun decode(encoded: String): List<List<Pair<Float, Float>>> {
        if (encoded.isBlank() || isImageSignature(encoded)) return emptyList()
        return encoded.split("|").mapNotNull { strokeStr ->
            val pts = strokeStr.split(";").mapNotNull { ptStr ->
                val xy = ptStr.split(",")
                if (xy.size != 2) return@mapNotNull null
                val x = xy[0].toFloatOrNull() ?: return@mapNotNull null
                val y = xy[1].toFloatOrNull() ?: return@mapNotNull null
                (x / 1000f) to (y / 1000f)
            }
            pts.takeIf { it.size >= 2 }
        }
    }

    fun drawSignature(canvas: Canvas, encoded: String, target: RectF, strokeWidth: Float = 1.6f) {
        if (encoded.isBlank()) return
        if (isImageSignature(encoded)) {
            val bmp = decodeBitmap(encoded) ?: return
            val bmpW = bmp.width.toFloat().coerceAtLeast(1f)
            val bmpH = bmp.height.toFloat().coerceAtLeast(1f)
            val scale = min(target.width() / bmpW, target.height() / bmpH)
            val drawW = bmpW * scale
            val drawH = bmpH * scale
            val left = target.left + (target.width() - drawW) / 2f
            // Anchor slightly toward bottom line so signature sits naturally above the dotted line
            val top = target.top + (target.height() - drawH) * 0.65f
            val dst = RectF(left, top, left + drawW, top + drawH)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmp, null, dst, paint)
            bmp.recycle()
            return
        }

        val strokes = decode(encoded)
        if (strokes.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 36, 71) // Crisp Kopnuspos fountain-pen navy ink
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        for (stroke in strokes) {
            path.reset()
            val first = stroke.first()
            path.moveTo(target.left + first.first * target.width(), target.top + first.second * target.height())
            for (i in 1 until stroke.size) {
                val p = stroke[i]
                path.lineTo(target.left + p.first * target.width(), target.top + p.second * target.height())
            }
            canvas.drawPath(path, paint)
        }
    }

    /**
     * Render either a PNG-encoded signature or vector strokes into a transparent ARGB_8888 Bitmap
     * for reuse across reports and local PNG exports.
     */
    fun renderToBitmap(encoded: String, width: Int = 600, height: Int = 220): Bitmap? {
        if (encoded.isBlank()) return null
        if (isImageSignature(encoded)) {
            return decodeBitmap(encoded)
        }
        val strokes = decode(encoded)
        if (strokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val padX = width * 0.06f
        val padY = height * 0.08f
        drawSignature(
            canvas = canvas,
            encoded = encoded,
            target = RectF(padX, padY, width - padX, height - padY),
            strokeWidth = 5f
        )
        return bmp
    }
}
