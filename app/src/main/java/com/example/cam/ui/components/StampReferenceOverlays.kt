package com.example.cam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceEvaluation
import com.example.cam.data.model.GpsData
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.StampPreferences
import com.example.cam.data.model.VisitInfo
import com.example.cam.engine.SecurityLevel
import com.example.cam.ui.theme.StampCorporateNavy as CorporateNavy
import com.example.cam.ui.theme.GpsAmber
import com.example.cam.ui.theme.GpsCoral
import com.example.cam.ui.theme.GpsEmerald
import com.example.cam.ui.theme.JetBrainsMonoFamily
import com.example.cam.ui.theme.StampPosOrange as PosOrange
import com.example.cam.ui.theme.StampPosOrangeSoft as PosOrangeSoft
import com.example.cam.ui.theme.PureIvory
import com.example.cam.ui.theme.SoftFrost
import com.example.cam.ui.theme.SpaceGroteskFamily
import kotlin.math.cos
import kotlin.math.sin

private val FrostTopLight = Color(0xD8F2EEEA)
private val FrostBodyDark = Color(0xB83A3B3D)
private val FrostChipBg = Color(0xB8EAECEF)
private val FrostChipInk = Color(0xFF1E293B)
private val SlimBarBg = Color(0xD61F2329)
private val HudDarkBg = Color(0xDC0B1A2D)
private val HudHeaderBg = Color(0xEE112842)
private val CorpNavyBody = Color(0xF20D2D57)
private val MapCardBg = Color(0xEA172E4E)

/**
 * Official KOPNUSPOS wordmark image asset (mandatory exact lettering & swoop).
 * When placed over dark backgrounds, wraps the exact original orange + navy logo
 * inside a compact white pill so both colors stay 100% unaltered and razor-sharp.
 */
@Composable
internal fun KopnusposWordmark(
    height: Dp = 18.dp,
    onDarkBackground: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val logoImage: @Composable () -> Unit = {
        Image(
            painter = painterResource(id = R.drawable.ic_kopnuspos_wordmark),
            contentDescription = "KOPNUSPOS",
            contentScale = ContentScale.FillHeight,
            modifier = Modifier.height(height),
        )
    }
    if (onDarkBackground) {
        val hPad = (height * 0.34f).coerceAtLeast(4.dp)
        val vPad = (height * 0.18f).coerceAtLeast(2.dp)
        Box(
            modifier = modifier
                .clip(RoundedCornerShape((height * 0.42f).coerceAtLeast(4.dp)))
                .background(Color.White)
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = Alignment.Center,
        ) {
            logoImage()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            logoImage()
        }
    }
}

/**
 * 1) FROST_STAMP — Frosted glass card with light header, orange pill badge,
 *    coordinate/address/date-time body, and 3 light telemetry chips along the bottom.
 */
@Composable
internal fun FrostStampOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    activityNote: String,
    visitInfo: VisitInfo,
    geofence: GeofenceEvaluation,
    gps: GpsData,
    addrText: String,
    preferences: StampPreferences,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeLabel = activityNote.ifBlank { "GPS STAMP" }.uppercase()
    val coordsLabel = if (gps.hasCoordinates) gps.coordinatesFormatted else "Menunggu GPS…"
    val empSuffix = if (profile.hasValidName) profile.displayName else "Atur Nama"
    val altText = gps.altitude?.let { "Alt: ${it.toInt()}m" } ?: "Alt: —"
    val accText = gps.accuracyMeters?.let { "Akurasi: ±${it.toInt()}m" } ?: "Akurasi: —"
    val headingText = if (gps.compassLabel.isNotBlank()) "Arah: ${gps.compassLabel}" else "Arah: —"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        // Light frosted header with KOPNUSPOS wordmark + glowing orange pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FrostTopLight)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            KopnusposWordmark(height = 17.dp, onDarkBackground = false)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF7A29), PosOrange)))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SatelliteAlt,
                    contentDescription = null,
                    tint = PureIvory,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = badgeLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = PureIvory,
                    maxLines = 1,
                )
            }
        }
        // Semi-transparent glass body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FrostBodyDark)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PureIvory, modifier = Modifier.size(14.dp))
                Text(
                    text = "$coordsLabel • $empSuffix",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = PureIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = addrText,
                fontSize = 9.sp,
                color = PureIvory.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 19.dp),
            )
            if (visitInfo.hasContent || geofence.isActive) {
                Text(
                    text = listOfNotNull(
                        visitInfo.summaryLine.takeIf { it.isNotBlank() },
                        geofence.statusText.takeIf { geofence.isActive },
                    ).joinToString(" • "),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosOrangeSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 19.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 1.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = PureIvory, modifier = Modifier.size(12.dp))
                    Text(
                        text = dateText.uppercase(),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.8.sp,
                        color = PureIvory,
                        maxLines = 1,
                    )
                }
                Box(modifier = Modifier.width(1.dp).height(11.dp).background(Color.White.copy(alpha = 0.45f)))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = PureIvory, modifier = Modifier.size(12.dp))
                    Text(
                        text = timeText,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.8.sp,
                        color = PureIvory,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (preferences.showAltitude) {
                    FrostTelemetryChip(text = altText, modifier = Modifier.weight(1f))
                }
                FrostTelemetryChip(text = accText, modifier = Modifier.weight(1f))
                if (preferences.showCompass) {
                    FrostTelemetryChip(text = headingText, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FrostTelemetryChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(FrostChipBg)
            .border(0.8.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(7.dp))
            .padding(horizontal = 5.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 7.8.sp,
            color = FrostChipInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 2) SLIM_RIBBON — Ultra-sleek dark translucent full-width horizontal ribbon with crisp hairline
 *    border, italic KOPNUSPOS wordmark on left, inline telemetry in center, and verified badge on right.
 */
@Composable
internal fun SlimRibbonOverlayCard(
    timeText: String,
    timestampMillis: Long,
    profile: EmployeeProfile,
    activityNote: String,
    gps: GpsData,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortDate = IndonesianTimeFormatter.formatShortDate(timestampMillis)
    val secLabel = when (gps.security.level) {
        SecurityLevel.VERIFIED -> "GPS: VERIFIED"
        SecurityLevel.WARNING -> "GPS: CEK"
        SecurityLevel.FAKE_DETECTED -> "GPS: FAKE!"
    }
    val secColor = when (gps.security.level) {
        SecurityLevel.VERIFIED -> GpsEmerald
        SecurityLevel.WARNING -> GpsAmber
        SecurityLevel.FAKE_DETECTED -> GpsCoral
    }

    Column(
        modifier = modifier
            .background(SlimBarBg)
            .clickable(onClick = onEditProfileClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.55f)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KopnusposWordmark(height = 12.dp, onDarkBackground = true)
            Box(modifier = Modifier.width(1.dp).height(28.dp).background(Color.White.copy(alpha = 0.35f)))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = listOfNotNull(
                        if (profile.hasValidName) profile.displayName else "Atur Nama",
                        activityNote.takeIf { it.isNotBlank() },
                    ).joinToString(" • ").uppercase(),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = PureIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val infoLine = buildString {
                    if (gps.hasCoordinates) append(gps.coordinatesFormatted) else append("Cari GPS")
                    append(" • ")
                    append(addrText.take(28))
                    append(" • ")
                    append("$shortDate $timeText")
                    gps.accuracyMeters?.let { append(" • ±${it.toInt()}m") }
                }
                Text(
                    text = infoLine,
                    fontSize = 7.6.sp,
                    color = SoftFrost.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, tint = secColor, modifier = Modifier.size(12.dp))
                Text(
                    text = secLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.8.sp,
                    color = PureIvory,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 3) TACTICAL_HUD — High-tech dark navy field-report HUD with corner L-brackets,
 *    orange diagonal hazard stripes, angled header bar, crosshair, compass dial & footer bar.
 */
@Composable
internal fun TacticalHudOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    activityNote: String,
    geofence: GeofenceEvaluation,
    gps: GpsData,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagLabel = if (activityNote.isNotBlank()) "GPS STAMP • ${activityNote.uppercase()}" else "GPS STAMP • FIELD REPORT"
    val latStr = gps.latitude?.let { "%.6f".format(it) } ?: "—"
    val lonStr = gps.longitude?.let { "%.6f".format(it) } ?: "—"
    val headingStr = if (gps.compassLabel.isNotBlank()) gps.compassLabel else "—"
    val elevStr = gps.altitude?.let { "${it.toInt()} m MSL" } ?: "—"
    val accStr = gps.accuracyMeters?.let { "±${"%.1f".format(it)} m" } ?: "—"

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HudDarkBg)
            .border(1.dp, Color(0x8094A3B8), RoundedCornerShape(12.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        // Background tactical grid + hazard stripes + corner brackets
        Canvas(modifier = Modifier.matchParentSize()) {
            val gridColor = Color(0x1894A3B8)
            val step = 22.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7f)
                y += step
            }
            // Orange diagonal hazard strip on left edge
            val stripeTop = 36.dp.toPx()
            val stripeBottom = size.height - 24.dp.toPx()
            var sy = stripeTop
            while (sy < stripeBottom) {
                drawLine(
                    color = PosOrange,
                    start = Offset(3.dp.toPx(), sy + 6.dp.toPx()),
                    end = Offset(8.dp.toPx(), sy),
                    strokeWidth = 2.4.dp.toPx(),
                )
                sy += 7.dp.toPx()
            }
            // 4 corner L-brackets
            val bLen = 11.dp.toPx()
            val bStroke = 1.8.dp.toPx()
            val bColor = Color(0xCCCBD5E1)
            val pad = 4.dp.toPx()
            drawLine(bColor, Offset(pad, pad), Offset(pad + bLen, pad), bStroke)
            drawLine(bColor, Offset(pad, pad), Offset(pad, pad + bLen), bStroke)
            drawLine(bColor, Offset(size.width - pad, pad), Offset(size.width - pad - bLen, pad), bStroke)
            drawLine(bColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + bLen), bStroke)
            drawLine(bColor, Offset(pad, size.height - pad), Offset(pad + bLen, size.height - pad), bStroke)
            drawLine(bColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - bLen), bStroke)
            drawLine(bColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - bLen, size.height - pad), bStroke)
            drawLine(bColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - bLen), bStroke)
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            // Angled header bar
            Row(
                modifier = Modifier
                    .background(HudHeaderBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KopnusposWordmark(height = 13.dp, onDarkBackground = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PosOrange.copy(alpha = 0.22f))
                        .border(1.dp, PosOrange, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = tagLabel,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        color = PureIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color(0x6694A3B8)))

            // Main telemetry + crosshair + circular compass radar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 10.dp, top = 6.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                    Text(
                        text = "LAT: $latStr  |  LON: $lonStr",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 8.sp,
                        color = PureIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ARAH: $headingStr  |  ALT: $elevStr",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 7.8.sp,
                        color = SoftFrost,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = addrText,
                        fontSize = 8.sp,
                        color = PureIvory.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$dateText • $timeText • ${if (profile.hasValidName) profile.displayName else "Atur Nama"}",
                        fontSize = 7.6.sp,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Orange crosshair reticle
                Canvas(modifier = Modifier.size(26.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawCircle(Color(0x66CBD5E1), radius = size.minDimension * 0.36f, center = Offset(cx, cy), style = Stroke(1f))
                    drawLine(PosOrange, Offset(cx - 8.dp.toPx(), cy), Offset(cx + 8.dp.toPx(), cy), strokeWidth = 1.4.dp.toPx())
                    drawLine(PosOrange, Offset(cx, cy - 8.dp.toPx()), Offset(cx, cy + 8.dp.toPx()), strokeWidth = 1.4.dp.toPx())
                }

                // Circular compass radar dial
                TacticalCompassDial(gps = gps, size = 62.dp)
            }

            // Bottom thin footer bar
            HorizontalDivider(color = Color(0x5594A3B8), thickness = 0.8.dp, modifier = Modifier.padding(horizontal = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AKURASI: $accStr  |  SKOR: ${gps.security.trustScore}  |  ${if (geofence.isActive) geofence.statusText else gps.security.level.label.uppercase()}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 7.2.sp,
                    color = SoftFrost.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TacticalCompassDial(gps: GpsData, size: Dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension / 2f - 2.dp.toPx()
            drawCircle(Color(0xB00F253E), radius = r, center = Offset(cx, cy))
            drawCircle(Color(0xAA94A3B8), radius = r, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
            drawCircle(Color(0x5594A3B8), radius = r * 0.68f, center = Offset(cx, cy), style = Stroke(0.7.dp.toPx()))

            // Tick marks around rim
            for (i in 0 until 24) {
                val a = Math.toRadians((i * 15).toDouble())
                val len = if (i % 6 == 0) 4.dp.toPx() else 2.2.dp.toPx()
                drawLine(
                    color = if (i == 18) PosOrange else Color(0x99CBD5E1),
                    start = Offset(cx + (cos(a) * (r - len)).toFloat(), cy + (sin(a) * (r - len)).toFloat()),
                    end = Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                    strokeWidth = if (i % 6 == 0) 1.4.dp.toPx() else 0.8.dp.toPx(),
                )
            }

            // Orange directional heading needle
            val deg = gps.compassDegrees ?: 35f
            val rad = Math.toRadians((deg - 90f).toDouble())
            val tip = Offset(cx + (cos(rad) * r * 0.78f).toFloat(), cy + (sin(rad) * r * 0.78f).toFloat())
            drawLine(PosOrange, Offset(cx, cy), tip, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(PosOrange, radius = 3.dp.toPx(), center = tip)
            // Blue center dot
            drawCircle(PureIvory, radius = 4.2.dp.toPx(), center = Offset(cx, cy))
            drawCircle(Color(0xFF2563EB), radius = 2.8.dp.toPx(), center = Offset(cx, cy))
        }
        Text("N", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = PosOrange, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
        Text("S", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PureIvory, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
        Text("W", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PureIvory, modifier = Modifier.align(Alignment.CenterStart).padding(start = 5.dp))
        Text("E", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PureIvory, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 5.dp))
    }
}

/**
 * 4) CORP_FRAME — Corporate white header strip + deep navy 2-column icon body
 *    wrapped inside a crisp continuous orange border.
 */
@Composable
internal fun CorpFrameOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    activityNote: String,
    gps: GpsData,
    addrText: String,
    preferences: StampPreferences,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headerTitle = (activityNote.ifBlank { profile.branch.ifBlank { "GPS STAMP" } }).uppercase()
    val coordsVal = if (gps.hasCoordinates) gps.coordinatesFormatted else "—"
    val altVal = gps.altitude?.let { "${it.toInt()}m MSL" } ?: "—"
    val accVal = gps.accuracyMeters?.let { "± ${"%.1f".format(it)}m" } ?: "—"
    val empVal = if (profile.hasValidName) profile.displayName else "Atur Nama"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(2.dp, PosOrange, RoundedCornerShape(14.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        // White top header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PureIvory)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KopnusposWordmark(height = 16.dp, onDarkBackground = false)
            Box(modifier = Modifier.width(1.2.dp).height(20.dp).background(Color(0xFF94A3B8)))
            Text(
                text = headerTitle,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = Color(0xFF1E3A5F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Deep navy 2-column grid body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CorpNavyBody)
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CorpFieldRow(Icons.Rounded.LocationOn, "KOORDINAT:", coordsVal, Modifier.weight(1.25f))
                if (preferences.showAltitude) {
                    CorpFieldRow(Icons.Rounded.SatelliteAlt, "TINGGI:", altVal, Modifier.weight(0.75f))
                }
            }
            CorpFieldRow(Icons.Rounded.LocationOn, "LOKASI:", addrText, Modifier.fillMaxWidth(), maxLines = 2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CorpFieldRow(Icons.Rounded.CalendarMonth, "TANGGAL:", dateText, Modifier.weight(1.05f))
                CorpFieldRow(Icons.Rounded.Schedule, "WAKTU:", timeText, Modifier.weight(0.95f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CorpFieldRow(Icons.Rounded.MyLocation, "AKURASI:", accVal, Modifier.weight(0.90f))
                CorpFieldRow(Icons.Rounded.Person, "PEGAWAI:", empVal, Modifier.weight(1.10f))
            }
        }
    }
}

@Composable
private fun CorpFieldRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = PureIvory, modifier = Modifier.size(12.dp).padding(top = 1.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = PureIvory)) {
                    append("$label ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = SoftFrost)) {
                    append(value)
                }
            },
            fontSize = 8.3.sp,
            lineHeight = 11.sp,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 5) MAP_MODERN — Graphic folded colorful mini-map & glossy orange pin overlapping a
 *    deep navy-slate glass card with bold orange swoop accent & pill header.
 */
@Composable
internal fun MapModernOverlayCard(
    timeText: String,
    timestampMillis: Long,
    profile: EmployeeProfile,
    activityNote: String,
    gps: GpsData,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortDate = IndonesianTimeFormatter.formatShortDate(timestampMillis)
    val badgeTitle = activityNote.ifBlank { "GPS Map Camera" }
    val latStr = gps.latitude?.let { "%.4f°".format(it) } ?: "—"
    val lonStr = gps.longitude?.let { "%.4f°".format(it) } ?: "—"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEditProfileClick),
    ) {
        // Top brand + dark navy pill with orange lip
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.96f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                KopnusposWordmark(height = 14.dp, onDarkBackground = false)
            }
            Box {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 12.dp, bottomEnd = 14.dp, bottomStart = 6.dp))
                        .background(PosOrange),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 12.dp, bottomEnd = 14.dp, bottomStart = 6.dp))
                        .background(CorporateNavy)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PosOrange, modifier = Modifier.size(13.dp))
                    Box(modifier = Modifier.width(1.dp).height(11.dp).background(PureIvory.copy(alpha = 0.7f)))
                    Text(
                        text = badgeTitle,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = PureIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        // Main card with overlapping tilted folded map graphic
        Box(modifier = Modifier.fillMaxWidth()) {
            // Orange bottom/right accent backing
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 26.dp, top = 4.dp)
                    .offset(y = 2.5.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 14.dp, bottomEnd = 20.dp, bottomStart = 24.dp))
                    .background(PosOrange),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 26.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 14.dp, bottomEnd = 20.dp, bottomStart = 24.dp))
                    .background(MapCardBg)
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.55f),
                        RoundedCornerShape(topStart = 20.dp, topEnd = 14.dp, bottomEnd = 20.dp, bottomStart = 24.dp),
                    )
                    .padding(start = 48.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PosOrange, modifier = Modifier.size(15.dp).padding(top = 1.dp))
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(PureIvory.copy(alpha = 0.65f)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lokasi • ${if (profile.hasValidName) profile.displayName else "Atur Nama"}",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = PureIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = addrText,
                                fontSize = 8.2.sp,
                                color = SoftFrost,
                                maxLines = 2,
                                lineHeight = 10.5.sp,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    HorizontalDivider(color = PureIvory.copy(alpha = 0.45f), thickness = 0.7.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = PureIvory, modifier = Modifier.size(11.dp))
                        Text("Lat: $latStr", fontFamily = JetBrainsMonoFamily, fontSize = 7.8.sp, color = PureIvory, maxLines = 1)
                        Box(modifier = Modifier.width(0.8.dp).height(10.dp).background(PureIvory.copy(alpha = 0.55f)))
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = PureIvory, modifier = Modifier.size(11.dp))
                        Text("Lon: $lonStr", fontFamily = JetBrainsMonoFamily, fontSize = 7.8.sp, color = PureIvory, maxLines = 1)
                    }
                    HorizontalDivider(color = PureIvory.copy(alpha = 0.45f), thickness = 0.7.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = PureIvory, modifier = Modifier.size(11.dp))
                        Text(
                            text = "$shortDate  $timeText",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = PureIvory,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Overlapping custom folded map & glossy orange pin icon
            FoldedMapPinGraphic(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(width = 72.dp, height = 70.dp),
            )
        }
    }
}

@Composable
private fun FoldedMapPinGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Folded map outer white shadow border
        val mapPath = Path().apply {
            moveTo(w * 0.04f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.56f)
            lineTo(w * 0.46f, h * 0.60f)
            lineTo(w * 0.72f, h * 0.52f)
            lineTo(w * 0.94f, h * 0.80f)
            lineTo(w * 0.68f, h * 0.92f)
            lineTo(w * 0.36f, h * 0.84f)
            close()
        }
        // Subtle orange shadow lip beneath folded map
        drawPath(mapPath, color = PosOrange, style = Stroke(width = 4.dp.toPx()))
        drawPath(mapPath, color = Color.White)

        // Inner map color quadrants (blue water, green park, sunny yellow block)
        val parkPath = Path().apply {
            moveTo(w * 0.14f, h * 0.81f)
            lineTo(w * 0.24f, h * 0.61f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.40f, h * 0.80f)
            close()
        }
        drawPath(parkPath, color = Color(0xFF65C43E))

        val waterPath = Path().apply {
            moveTo(w * 0.48f, h * 0.64f)
            lineTo(w * 0.70f, h * 0.57f)
            lineTo(w * 0.85f, h * 0.77f)
            lineTo(w * 0.65f, h * 0.86f)
            close()
        }
        drawPath(waterPath, color = Color(0xFF2B8CE8))

        val yellowPath = Path().apply {
            moveTo(w * 0.66f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.70f)
            lineTo(w * 0.86f, h * 0.78f)
            lineTo(w * 0.68f, h * 0.86f)
            close()
        }
        drawPath(yellowPath, color = Color(0xFFFACC15))

        // Crisp white roads across the map
        drawLine(Color.White, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.88f, h * 0.68f), strokeWidth = 2.6.dp.toPx())
        drawLine(Color.White, Offset(w * 0.38f, h * 0.59f), Offset(w * 0.56f, h * 0.88f), strokeWidth = 2.4.dp.toPx())
        drawPath(mapPath, color = CorporateNavy, style = Stroke(width = 1.4.dp.toPx()))

        // Glossy orange location pin rising above map center
        val px = w * 0.50f
        val py = h * 0.30f
        val pr = w * 0.21f
        val pinPath = Path().apply {
            moveTo(px, h * 0.74f)
            cubicTo(px - pr * 0.4f, h * 0.54f, px - pr, py + pr * 0.8f, px - pr, py)
            cubicTo(px - pr, py - pr * 0.9f, px + pr, py - pr * 0.9f, px + pr, py)
            cubicTo(px + pr, py + pr * 0.8f, px + pr * 0.4f, h * 0.54f, px, h * 0.74f)
            close()
        }
        drawPath(pinPath, color = Color.White, style = Stroke(width = 3.2.dp.toPx()))
        drawPath(
            pinPath,
            brush = Brush.verticalGradient(listOf(Color(0xFFFF9A3C), PosOrange, Color(0xFFD94A00))),
        )
        drawCircle(Color.White, radius = pr * 0.45f, center = Offset(px, py))
    }
}
