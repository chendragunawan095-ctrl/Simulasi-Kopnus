package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppPalette
import com.example.ui.theme.BatikMotif
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeBright
import com.example.ui.theme.KopOrangeDeep
import com.example.ui.theme.KopOrangeGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas Indonesian Batik watermark drawers:
 * - Kawung: Classic 4-petal interlocking rosette motif
 * - Parang: Iconic sweeping diagonal S-scroll ribbons
 * - Mega Mendung: Layered Cirebon cloud arcs
 * - Kawung & Parang: Subtle harmonious blend
 */
fun DrawScope.drawBatikWatermark(
    motif: BatikMotif,
    color: Color,
    alpha: Float,
    tileSizeDp: Float = 56f
) {
    if (motif == BatikMotif.NONE || alpha <= 0.001f) return
    when (motif) {
        BatikMotif.KAWUNG -> drawKawungPattern(color.copy(alpha = alpha), tileSizeDp.dp.toPx())
        BatikMotif.PARANG -> drawParangPattern(color.copy(alpha = alpha), tileSizeDp.dp.toPx())
        BatikMotif.MEGA_MENDUNG -> drawMegaMendungPattern(color.copy(alpha = alpha), (tileSizeDp * 1.35f).dp.toPx())
        BatikMotif.KAWUNG_PARANG -> {
            drawParangPattern(color.copy(alpha = alpha * 0.65f), (tileSizeDp * 1.15f).dp.toPx())
            drawKawungPattern(color.copy(alpha = alpha * 0.85f), tileSizeDp.dp.toPx())
        }
        BatikMotif.NONE -> Unit
    }
}

private fun DrawScope.drawKawungPattern(color: Color, tile: Float) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = (tile * 0.032f).coerceAtLeast(1f))
    val r = tile * 0.28f
    val cols = (w / tile).toInt() + 2
    val rows = (h / tile).toInt() + 2

    for (row in -1..rows) {
        for (col in -1..cols) {
            val cx = col * tile + if (row % 2 == 0) 0f else tile * 0.5f
            val cy = row * tile * 0.88f

            // Four interlocking Kawung petals angled diagonally
            for (k in 0 until 4) {
                val angle = (k * 90.0 + 45.0) * PI / 180.0
                val px = cx + cos(angle).toFloat() * r * 0.88f
                val py = cy + sin(angle).toFloat() * r * 0.88f
                drawCircle(
                    color = color,
                    radius = r * 0.62f,
                    center = Offset(px, py),
                    style = stroke
                )
            }
            // Delicate inner center diamond dot
            drawCircle(
                color = color.copy(alpha = color.alpha * 1.25f),
                radius = r * 0.14f,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawParangPattern(color: Color, tile: Float) {
    val w = size.width
    val h = size.height
    val strokeW = (tile * 0.055f).coerceAtLeast(1.4f)
    val bandGap = tile * 0.92f
    val count = ((w + h) / bandGap).toInt() + 3

    for (i in -2..count) {
        val startX = i * bandGap - h * 0.5f
        val path = Path()
        val steps = ((h * 1.4f) / (tile * 0.55f)).toInt() + 2
        for (s in 0..steps) {
            val t = s * tile * 0.55f
            val x = startX + t * 0.72f
            val y = -h * 0.1f + t * 0.72f
            if (s == 0) {
                path.moveTo(x, y)
            } else {
                val ctrlX = x - tile * 0.30f
                val ctrlY = y - tile * 0.04f
                path.quadraticTo(ctrlX, ctrlY, x, y)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Subtle accompanying parallel hairline ribbon
        val thinPath = Path()
        for (s in 0..steps) {
            val t = s * tile * 0.55f
            val x = startX + tile * 0.22f + t * 0.72f
            val y = -h * 0.1f + t * 0.72f
            if (s == 0) {
                thinPath.moveTo(x, y)
            } else {
                thinPath.quadraticTo(x - tile * 0.26f, y - tile * 0.03f, x, y)
            }
        }
        drawPath(
            path = thinPath,
            color = color.copy(alpha = color.alpha * 0.65f),
            style = Stroke(width = strokeW * 0.5f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawMegaMendungPattern(color: Color, tile: Float) {
    val w = size.width
    val h = size.height
    val rowHeight = tile * 0.68f
    val rows = (h / rowHeight).toInt() + 2
    val cols = (w / tile).toInt() + 2

    for (row in -1..rows) {
        val baseY = row * rowHeight
        val xShift = if (row % 2 == 0) 0f else tile * 0.5f
        for (col in -1..cols) {
            val cx = col * tile + xShift
            // 3 nested Cirebon cloud arcs per cluster
            for (ring in 1..3) {
                val rx = tile * 0.16f * ring
                val ry = rowHeight * 0.22f * ring
                val cloud = Path().apply {
                    moveTo(cx - rx, baseY)
                    cubicTo(
                        cx - rx * 0.75f, baseY - ry * 1.15f,
                        cx + rx * 0.75f, baseY - ry * 1.15f,
                        cx + rx, baseY
                    )
                }
                drawPath(
                    path = cloud,
                    color = color.copy(alpha = color.alpha * (1.15f - ring * 0.2f).coerceAtLeast(0.4f)),
                    style = Stroke(width = (tile * 0.028f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Adds a delicate Indonesian Batik shadow watermark to any container background.
 */
fun Modifier.batikWatermark(
    motif: BatikMotif,
    color: Color,
    alpha: Float = 0.055f,
    tileSizeDp: Float = 56f
): Modifier = if (motif == BatikMotif.NONE || alpha <= 0.001f) {
    this
} else {
    this.drawBehind {
        drawBatikWatermark(motif = motif, color = color, alpha = alpha, tileSizeDp = tileSizeDp)
    }
}

/**
 * Reusable Curved Accent & Dynamic decorative primitives shared across
 * Login AO, Simulasi, Laporan, Formulir, Alat, Kopnus Scan, KopnusCam, and Setelan screens.
 */

fun Modifier.authWaveBackdrop(
    palette: AppPalette? = null,
    batikMotif: BatikMotif = BatikMotif.KAWUNG
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val cDark = palette?.heroDark ?: KopNavyDark
    val cMid = palette?.heroMid ?: KopNavy
    val cLight = palette?.heroLight ?: KopNavyRoyal
    val cAccent = palette?.accent ?: KopOrange
    val cGlow = palette?.accentGlow ?: KopOrangeGlow
    val cBatik = palette?.batikHeaderColor ?: Color.White

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(cDark, cMid, cLight, cDark),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Delicate Indonesian Batik shadow pattern woven across the backdrop
    drawBatikWatermark(motif = batikMotif, color = cBatik, alpha = 0.065f, tileSizeDp = 58f)

    // Subtle warm ambient glow top-right
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cAccent.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(w * 0.92f, h * 0.08f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.92f, h * 0.08f)
    )

    // Soft secondary glow bottom-left
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cLight.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(w * 0.08f, h * 0.88f),
            radius = w * 0.85f
        ),
        radius = w * 0.85f,
        center = Offset(w * 0.08f, h * 0.88f)
    )

    // Fine flowing wave mesh lines (upper left to right)
    val lineCount = 8
    for (i in 0 until lineCount) {
        val offset = i * 11f
        val path = Path().apply {
            moveTo(-w * 0.05f, h * 0.12f + offset * 0.65f)
            cubicTo(
                w * 0.24f, h * 0.04f + offset * 1.15f,
                w * 0.52f, h * 0.24f - offset * 0.35f,
                w * 1.05f, h * 0.09f + offset * 0.8f
            )
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = (0.11f - i * 0.01f).coerceAtLeast(0.02f)),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Subtle secondary diagonal curves behind bottom half
    for (i in 0 until 5) {
        val offset = i * 16f
        val lowerPath = Path().apply {
            moveTo(-w * 0.05f, h * 0.72f + offset * 0.7f)
            cubicTo(
                w * 0.32f, h * 0.64f + offset,
                w * 0.68f, h * 0.86f - offset * 0.4f,
                w * 1.06f, h * 0.76f + offset * 0.6f
            )
        }
        drawPath(
            path = lowerPath,
            color = cGlow.copy(alpha = (0.065f - i * 0.01f).coerceAtLeast(0.015f)),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun AuthCardTopWaveRibbon(
    accentDeep: Color = KopOrangeDeep,
    accent: Color = KopOrange,
    accentBright: Color = KopOrangeBright,
    accentGlow: Color = KopOrangeGlow,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val backPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.96f)
            cubicTo(
                w * 0.76f, h * 1.02f,
                w * 0.58f, h * 0.42f,
                w * 0.34f, h * 0.46f
            )
            cubicTo(
                w * 0.16f, h * 0.48f,
                w * 0.06f, h * 0.28f,
                0f, h * 0.22f
            )
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.horizontalGradient(
                colors = listOf(accentGlow.copy(alpha = 0.28f), accentGlow.copy(alpha = 0.55f))
            )
        )

        val midPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.74f)
            cubicTo(
                w * 0.78f, h * 0.76f,
                w * 0.60f, h * 0.24f,
                w * 0.35f, h * 0.36f
            )
            cubicTo(
                w * 0.18f, h * 0.44f,
                w * 0.08f, h * 0.18f,
                0f, h * 0.14f
            )
            close()
        }
        drawPath(
            path = midPath,
            brush = Brush.horizontalGradient(
                colors = listOf(accentBright.copy(alpha = 0.42f), accent.copy(alpha = 0.76f))
            )
        )

        val frontPath = Path().apply {
            moveTo(w * 0.08f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.54f)
            cubicTo(
                w * 0.80f, h * 0.46f,
                w * 0.62f, h * 0.06f,
                w * 0.38f, h * 0.26f
            )
            cubicTo(
                w * 0.22f, h * 0.38f,
                w * 0.14f, h * 0.14f,
                w * 0.08f, 0f
            )
            close()
        }
        drawPath(
            path = frontPath,
            brush = Brush.linearGradient(
                colors = listOf(accentDeep, accent, accentBright),
                start = Offset(w * 0.2f, 0f),
                end = Offset(w, h * 0.5f)
            )
        )
    }
}

fun Modifier.cardTopRightSwoosh(
    primaryColor: Color = KopOrange,
    secondaryColor: Color = KopOrangeGlow,
    widthFraction: Float = 0.56f,
    heightFraction: Float = 0.60f,
    alphaScale: Float = 1f
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val startX = w * (1f - widthFraction)
    val maxY = h * heightFraction

    val outer = Path().apply {
        moveTo(startX - w * 0.08f, 0f)
        lineTo(w, 0f)
        lineTo(w, maxY * 1.15f)
        cubicTo(
            w * 0.90f, maxY * 0.72f,
            w * 0.72f, maxY * 0.28f,
            startX - w * 0.08f, 0f
        )
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.linearGradient(
            colors = listOf(
                secondaryColor.copy(alpha = 0.06f * alphaScale),
                secondaryColor.copy(alpha = 0.24f * alphaScale)
            ),
            start = Offset(startX, 0f),
            end = Offset(w, maxY)
        )
    )

    val mid = Path().apply {
        moveTo(startX + w * 0.04f, 0f)
        lineTo(w, 0f)
        lineTo(w, maxY * 0.85f)
        cubicTo(
            w * 0.88f, maxY * 0.45f,
            w * 0.72f, maxY * 0.14f,
            startX + w * 0.04f, 0f
        )
        close()
    }
    drawPath(
        path = mid,
        brush = Brush.linearGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.14f * alphaScale),
                primaryColor.copy(alpha = 0.58f * alphaScale)
            ),
            start = Offset(startX, 0f),
            end = Offset(w, maxY * 0.7f)
        )
    )

    val crisp = Path().apply {
        moveTo(w * 0.72f, 0f)
        lineTo(w, 0f)
        lineTo(w, maxY * 0.50f)
        cubicTo(
            w * 0.92f, maxY * 0.26f,
            w * 0.82f, maxY * 0.08f,
            w * 0.72f, 0f
        )
        close()
    }
    drawPath(
        path = crisp,
        brush = Brush.linearGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.42f * alphaScale),
                primaryColor.copy(alpha = 0.90f * alphaScale)
            ),
            start = Offset(w * 0.72f, 0f),
            end = Offset(w, maxY * 0.45f)
        )
    )
}

fun Modifier.dynamicCardWaveOverlay(
    accentColor: Color = Color.White,
    glowColor: Color = KopOrangeGlow,
    strength: Float = 1f,
    batikMotif: BatikMotif = BatikMotif.NONE,
    batikAlpha: Float = 0.085f
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    if (batikMotif != BatikMotif.NONE) {
        drawBatikWatermark(
            motif = batikMotif,
            color = accentColor,
            alpha = batikAlpha,
            tileSizeDp = 44f
        )
    }

    val waveA = Path().apply {
        moveTo(w * 0.28f, 0f)
        cubicTo(
            w * 0.44f, h * 0.48f,
            w * 0.74f, h * 0.18f,
            w * 1.04f, h * 0.62f
        )
        lineTo(w * 1.04f, 0f)
        close()
    }
    drawPath(
        path = waveA,
        color = accentColor.copy(alpha = 0.065f * strength)
    )

    val waveB = Path().apply {
        moveTo(w * 0.16f, h)
        cubicTo(
            w * 0.42f, h * 0.62f,
            w * 0.68f, h * 0.88f,
            w * 1.04f, h * 0.42f
        )
        lineTo(w * 1.04f, h)
        close()
    }
    drawPath(
        path = waveB,
        color = glowColor.copy(alpha = 0.10f * strength)
    )

    val line1 = Path().apply {
        moveTo(-w * 0.04f, h * 0.82f)
        cubicTo(
            w * 0.30f, h * 0.56f,
            w * 0.62f, h * 0.92f,
            w * 1.04f, h * 0.62f
        )
    }
    drawPath(
        path = line1,
        color = accentColor.copy(alpha = 0.14f * strength),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    val line2 = Path().apply {
        moveTo(w * 0.18f, h * 0.98f)
        cubicTo(
            w * 0.46f, h * 0.72f,
            w * 0.72f, h * 0.98f,
            w * 1.04f, h * 0.74f
        )
    }
    drawPath(
        path = line2,
        color = accentColor.copy(alpha = 0.09f * strength),
        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
    )
}

@Composable
fun CardLeftCurvedAccent(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.width(12.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.78f, 0f)
            quadraticTo(w * 0.32f, h * 0.08f, w * 0.38f, h * 0.18f)
            lineTo(w * 0.38f, h * 0.82f)
            quadraticTo(w * 0.32f, h * 0.92f, w * 0.85f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.92f), color, color.copy(alpha = 0.85f))
            )
        )
    }
}

fun Modifier.settingsRowCornerWave(
    accentColor: Color,
    alphaScale: Float = 1f
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    val topRight = Path().apply {
        moveTo(w * 0.72f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.72f)
        cubicTo(
            w * 0.95f, h * 0.34f,
            w * 0.84f, h * 0.12f,
            w * 0.72f, 0f
        )
        close()
    }
    drawPath(
        path = topRight,
        brush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.04f * alphaScale),
                accentColor.copy(alpha = 0.18f * alphaScale)
            ),
            start = Offset(w * 0.72f, 0f),
            end = Offset(w, h * 0.65f)
        )
    )

    val bottomLeft = Path().apply {
        moveTo(0f, h * 0.56f)
        lineTo(0f, h)
        lineTo(w * 0.24f, h)
        cubicTo(
            w * 0.10f, h * 0.92f,
            w * 0.04f, h * 0.74f,
            0f, h * 0.56f
        )
        close()
    }
    drawPath(
        path = bottomLeft,
        color = accentColor.copy(alpha = 0.12f * alphaScale)
    )
}

fun Modifier.formHeroHeaderDecoration(
    palette: AppPalette? = null,
    batikMotif: BatikMotif = BatikMotif.KAWUNG
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val cDark = palette?.heroDark ?: KopNavyDark
    val cMid = palette?.heroMid ?: KopNavy
    val cLight = palette?.heroLight ?: KopNavyRoyal
    val cAccent = palette?.accent ?: KopOrange
    val cAccentDeep = palette?.accentDeep ?: KopOrangeDeep
    val cAccentBright = palette?.accentBright ?: KopOrangeBright
    val cGlow = palette?.accentGlow ?: KopOrangeGlow
    val cBatik = palette?.batikHeaderColor ?: Color.White

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(cDark, cMid, cLight),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    drawBatikWatermark(motif = batikMotif, color = cBatik, alpha = 0.075f, tileSizeDp = 42f)

    drawCircle(
        color = Color.White.copy(alpha = 0.055f),
        radius = h * 1.15f,
        center = Offset(w * 0.18f, -h * 0.35f)
    )
    drawCircle(
        color = cAccent.copy(alpha = 0.14f),
        radius = h * 0.95f,
        center = Offset(w * 0.96f, h * 0.15f)
    )

    val ribbonOuter = Path().apply {
        moveTo(w * 0.36f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.64f)
        cubicTo(
            w * 0.86f, h * 0.34f,
            w * 0.62f, h * 0.22f,
            w * 0.36f, 0f
        )
        close()
    }
    drawPath(
        path = ribbonOuter,
        brush = Brush.horizontalGradient(
            colors = listOf(cAccent.copy(alpha = 0.25f), cGlow.copy(alpha = 0.55f))
        )
    )

    val ribbonCore = Path().apply {
        moveTo(w * 0.50f, 0f)
        lineTo(w * 0.92f, 0f)
        cubicTo(
            w * 0.82f, h * 0.20f,
            w * 0.66f, h * 0.24f,
            w * 0.50f, 0f
        )
        close()
    }
    drawPath(
        path = ribbonCore,
        brush = Brush.linearGradient(
            colors = listOf(cAccentDeep, cAccent, cAccentBright),
            start = Offset(w * 0.5f, 0f),
            end = Offset(w * 0.92f, h * 0.25f)
        )
    )

    val fineArc = Path().apply {
        moveTo(w * 0.30f, 0f)
        cubicTo(
            w * 0.58f, h * 0.26f,
            w * 0.84f, h * 0.18f,
            w, h * 0.58f
        )
    }
    drawPath(
        path = fineArc,
        color = Color.White.copy(alpha = 0.20f),
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

@Composable
fun CurvedHeaderBottomWave(
    surfaceColor: Color,
    accentDeep: Color = KopOrangeDeep,
    accent: Color = KopOrange,
    accentBright: Color = KopOrangeBright,
    accentGlow: Color = KopOrangeGlow,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.height(22.dp)) {
        val w = size.width
        val h = size.height

        val orangeWave = Path().apply {
            moveTo(0f, h * 0.04f)
            cubicTo(
                w * 0.26f, h * 0.82f,
                w * 0.58f, h * 0.92f,
                w, h * 0.08f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = orangeWave,
            brush = Brush.horizontalGradient(
                colors = listOf(accentDeep, accent, accentBright, accent)
            )
        )

        val bgWave = Path().apply {
            moveTo(0f, h * 0.52f)
            cubicTo(
                w * 0.24f, h * 1.05f,
                w * 0.56f, h * 0.24f,
                w, h * 0.56f
            )
            lineTo(w, h + 1f)
            lineTo(0f, h + 1f)
            close()
        }
        drawPath(path = bgWave, color = surfaceColor)

        val crest = Path().apply {
            moveTo(w * 0.42f, h * 0.62f)
            cubicTo(
                w * 0.62f, h * 0.14f,
                w * 0.82f, h * 0.18f,
                w, h * 0.42f
            )
        }
        drawPath(
            path = crest,
            brush = Brush.horizontalGradient(
                colors = listOf(accent.copy(alpha = 0.0f), accentGlow, accent)
            ),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SectionTitleAccent(
    accentDeep: Color = KopOrangeDeep,
    accent: Color = KopOrange,
    accentBright: Color = KopOrangeBright,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(accentDeep, accent, accentBright)))
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
    }
}

@Composable
fun HeaderWaveSubtitleFlourish(
    color: Color = Color.White.copy(alpha = 0.72f),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.width(42.dp).height(10.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.6f)
            cubicTo(
                w * 0.25f, h * 0.05f,
                w * 0.50f, h * 1.05f,
                w * 0.78f, h * 0.42f
            )
            quadraticTo(w * 0.90f, h * 0.22f, w, h * 0.35f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun GlowingPillDot(
    color: Color = KopOrange,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}
