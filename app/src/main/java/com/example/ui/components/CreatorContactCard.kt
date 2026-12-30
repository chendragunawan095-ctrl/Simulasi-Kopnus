package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.domain.LoanCalculator
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CREATOR_NAME_ROLE = "Cendra Gunawan — AO Muara Bungo"
private const val CREATOR_PHONE_DISPLAY = "085373185264"
private const val CREATOR_WHATSAPP_URL = "https://wa.me/6285373185264"
private const val CREATOR_EMAIL = "chendragunawan095@gmail.com"

@Composable
fun CreatorContactCard(
    adminRatePercent: Double,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(18.dp)

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("creator_contact_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Kontak Pembuat Aplikasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = CREATOR_NAME_ROLE,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Direct WhatsApp button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF16A34A).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { openCreatorWhatsApp(context) }
                        .testTag("creator_whatsapp_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF16A34A).copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Buka WhatsApp",
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = CREATOR_PHONE_DISPLAY,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF16A34A).copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "WhatsApp",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Direct Email button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KopOrange.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, KopOrange.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { openCreatorEmail(context) }
                        .testTag("creator_email_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(KopOrange.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = "Kirim Email",
                                tint = KopOrange,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = CREATOR_EMAIL,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = KopOrange,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Administrasi ${LoanCalculator.formatAdminRate(adminRatePercent)}% • Mode lokal offline Android • Pastikan hasil akhir diverifikasi dengan ketentuan resmi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Modern subtle wave + floating glow animation strictly inside the white card area
            CreatorCardBottomWaveAnimation(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
        }
    }
}

@Composable
private fun CreatorCardBottomWaveAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "creator_card_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val shimmer by infiniteTransition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_shimmer",
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val steps = 48

        // Back flowing translucent navy wave
        val backPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.56f +
                    sin((t * 2.1f * PI + phase).toDouble()).toFloat() * (h * 0.16f) +
                    cos((t * 1.1f * PI - phase * 0.5f).toDouble()).toFloat() * (h * 0.06f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    KopNavy.copy(alpha = 0.10f),
                    primaryColor.copy(alpha = 0.04f),
                ),
            ),
        )

        // Front flowing warm orange wave
        val frontCrest = Path()
        val frontFill = Path().apply { moveTo(0f, h) }
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val y = h * 0.68f +
                sin((t * 2.6f * PI - phase * 1.15f + 1.2f).toDouble()).toFloat() * (h * 0.13f)
            if (i == 0) frontCrest.moveTo(x, y) else frontCrest.lineTo(x, y)
            frontFill.lineTo(x, y)
        }
        frontFill.lineTo(w, h)
        frontFill.close()

        drawPath(
            path = frontFill,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    KopOrange.copy(alpha = 0.12f),
                    secondaryColor.copy(alpha = 0.08f),
                    KopNavy.copy(alpha = 0.12f),
                ),
            ),
        )

        // Shimmering ribbon line along front wave crest
        val centerX = w * shimmer
        drawPath(
            path = frontCrest,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    KopOrange.copy(alpha = 0.65f),
                    Color(0xFF16A34A).copy(alpha = 0.45f),
                    Color.Transparent,
                ),
                start = Offset(centerX - w * 0.28f, 0f),
                end = Offset(centerX + w * 0.28f, 0f),
            ),
            style = Stroke(width = 2.2.dp.toPx()),
        )

        // Three gentle floating accent dots inside the card
        val dotSpecs = listOf(
            Triple(0.18f, KopNavy.copy(alpha = 0.40f), 3.4f),
            Triple(0.52f, KopOrange.copy(alpha = 0.55f), 4.0f),
            Triple(0.82f, Color(0xFF16A34A).copy(alpha = 0.45f), 3.2f),
        )
        dotSpecs.forEachIndexed { idx, (xRatio, color, radiusDp) ->
            val bob = sin((phase + idx * 1.9f).toDouble()).toFloat() * (h * 0.10f)
            val pulse = 0.85f + 0.22f * cos((phase * 1.4f + idx * 1.3f).toDouble()).toFloat()
            val cx = w * xRatio
            val cy = h * 0.34f + bob
            val r = radiusDp.dp.toPx() * pulse
            drawCircle(color = color.copy(alpha = 0.16f), radius = r * 2.1f, center = Offset(cx, cy))
            drawCircle(color = color, radius = r, center = Offset(cx, cy))
        }
    }
}

private fun openCreatorWhatsApp(context: Context) {
    val waIntent = Intent(Intent.ACTION_VIEW, CREATOR_WHATSAPP_URL.toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: Exception) {
        val dialIntent = Intent(Intent.ACTION_DIAL, "tel:$CREATOR_PHONE_DISPLAY".toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(dialIntent) }
            .onFailure {
                Toast.makeText(context, "Tidak dapat membuka WhatsApp atau telepon.", Toast.LENGTH_SHORT).show()
            }
    }
}

private fun openCreatorEmail(context: Context) {
    val mailUri = Uri.parse(
        "mailto:$CREATOR_EMAIL?subject=${Uri.encode("Kopnus Credit Assistant")}",
    )
    val intent = Intent(Intent.ACTION_SENDTO, mailUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Kirim Email"))
    } catch (_: Exception) {
        Toast.makeText(context, "Aplikasi email tidak ditemukan di perangkat ini.", Toast.LENGTH_SHORT).show()
    }
}
