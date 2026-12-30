package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AuthTransitionEvent
import com.example.ui.WelcomeVoiceSpeaker
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopNavyRoyal
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeBright
import com.example.ui.theme.KopOrangeDeep
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.KopSuccess
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen dynamic curved transition overlay played after successful AO Login
 * or Logout, synchronized with the synthesized ringtone and Indonesian voice greeting.
 */
@Composable
fun AuthTransitionOverlay(
    event: AuthTransitionEvent?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(360, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        if (event != null) {
            when (event) {
                is AuthTransitionEvent.LoginSuccess -> {
                    AuthTransitionCardContent(
                        isLogin = true,
                        title = "Selamat Datang, ${WelcomeVoiceSpeaker.extractSpokenName(event.username)}!",
                        subtitle = "Login berhasil • Selamat bertugas hari ini",
                        badgeLabel = "LOGIN BERHASIL",
                        durationMs = 1850L,
                        eventKey = event.eventId,
                        onFinished = onFinished
                    )
                }

                is AuthTransitionEvent.LogoutSuccess -> {
                    AuthTransitionCardContent(
                        isLogin = false,
                        title = "Terima Kasih!",
                        subtitle = "Terima kasih telah menggunakan aplikasi ini",
                        badgeLabel = "LOGOUT BERHASIL",
                        durationMs = 2350L,
                        eventKey = event.eventId,
                        onFinished = onFinished
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthTransitionCardContent(
    isLogin: Boolean,
    title: String,
    subtitle: String,
    badgeLabel: String,
    durationMs: Long,
    eventKey: Long,
    onFinished: () -> Unit
) {
    val badgeScale = remember(eventKey) { Animatable(0.35f) }
    val contentAlpha = remember(eventKey) { Animatable(0f) }
    val ringExpand = remember(eventKey) { Animatable(0.25f) }
    val progressBar = remember(eventKey) { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "auth_wave_phase")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    LaunchedEffect(eventKey) {
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        launch {
            ringExpand.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }
        launch {
            progressBar.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs.toInt() - 200, easing = FastOutSlowInEasing)
            )
        }
        delay(durationMs)
        onFinished()
    }

    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current
    val accentMain = if (isLogin) palette.accent else palette.accentGlow
    val badgeCircleColors = if (isLogin) {
        listOf(palette.accentDeep, palette.accent, palette.accentBright)
    } else {
        listOf(palette.heroLight, palette.heroMid, palette.accent)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (isLogin) "auth_login_success_overlay" else "auth_logout_success_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Animated themed curved background canvas with Batik shadow watermark
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isLogin) {
                        listOf(palette.heroDark, palette.heroMid, palette.heroLight)
                    } else {
                        listOf(palette.heroDark, palette.heroDark, palette.heroMid)
                    }
                )
            )

            drawBatikWatermark(
                motif = themeConfig.batikMotif,
                color = palette.batikHeaderColor,
                alpha = 0.08f,
                tileSizeDp = 56f
            )

            // Ambient glowing radial orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentMain.copy(alpha = if (isLogin) 0.30f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.5f, h * 0.44f)
            )

            // Top sweeping curved ribbon
            val topRibbon = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.20f + sin(wavePhase.toDouble()).toFloat() * 14f)
                cubicTo(
                    w * 0.68f, h * 0.12f - sin(wavePhase.toDouble() + 1.0).toFloat() * 18f,
                    w * 0.30f, h * 0.26f + sin(wavePhase.toDouble()).toFloat() * 12f,
                    0f, h * 0.16f
                )
                close()
            }
            drawPath(
                path = topRibbon,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        KopOrange.copy(alpha = 0.28f),
                        KopOrangeBright.copy(alpha = 0.18f),
                        Color.Transparent
                    )
                )
            )

            // Bottom flowing double wave curves
            val wave1 = Path().apply {
                val baseY = h * 0.80f
                moveTo(0f, baseY)
                cubicTo(
                    w * 0.32f, baseY - 38f + sin(wavePhase.toDouble()).toFloat() * 16f,
                    w * 0.66f, baseY + 34f - sin(wavePhase.toDouble() + 0.8).toFloat() * 14f,
                    w, baseY - 12f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = wave1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        KopOrange.copy(alpha = 0.26f),
                        KopOrangeGlow.copy(alpha = 0.18f),
                        KopNavyRoyal.copy(alpha = 0.32f)
                    )
                )
            )

            val crestLine = Path().apply {
                val baseY = h * 0.80f
                moveTo(0f, baseY)
                cubicTo(
                    w * 0.32f, baseY - 38f + sin(wavePhase.toDouble()).toFloat() * 16f,
                    w * 0.66f, baseY + 34f - sin(wavePhase.toDouble() + 0.8).toFloat() * 14f,
                    w, baseY - 12f
                )
            }
            drawPath(
                path = crestLine,
                brush = Brush.horizontalGradient(
                    colors = listOf(KopOrange, KopOrangeGlow, Color.White.copy(alpha = 0.4f))
                ),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated expanding glow ring + central badge icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension * 0.48f
                    val ringRadius = (maxR * ringExpand.value).coerceAtMost(maxR * 1.15f)
                    val ringAlpha = (1f - (ringExpand.value - 0.25f) / 1.4f).coerceIn(0f, 0.7f)

                    drawCircle(
                        color = accentMain.copy(alpha = ringAlpha * 0.45f),
                        radius = ringRadius,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = maxR * 0.84f
                    )
                    drawCircle(
                        color = accentMain.copy(alpha = 0.25f),
                        radius = maxR * 0.84f,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(badgeCircleColors))
                ) {
                    Icon(
                        imageVector = if (isLogin) Icons.Rounded.Check else Icons.Rounded.WavingHand,
                        contentDescription = if (isLogin) "Login berhasil" else "Sampai jumpa",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Surface(
                color = if (isLogin) KopSuccess.copy(alpha = 0.24f) else KopOrange.copy(alpha = 0.24f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLogin) Color(0xFF9DF7C9) else KopOrangeGlow,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.86f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            // Sleek dynamic progress pill
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressBar.value.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(KopOrangeDeep, KopOrange, KopOrangeGlow)
                            )
                        )
                )
            }

            Spacer(Modifier.height(4.dp))

            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = KopOrangeGlow.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
