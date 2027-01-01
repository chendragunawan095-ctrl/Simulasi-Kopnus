package com.example.cam.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceEvaluation
import com.example.cam.data.model.GpsData
import com.example.cam.data.model.IndonesianTimeFormatter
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

private val OrangeBrightAccent = Color(0xFFFF934F)
private val PolaroidCream = Color(0xFFFFF7EF)
private val PolaroidBorder = Color(0xFFF3C7A3)
private val InkMuted = Color(0xFF334F73)
private val OrangeDeepInk = Color(0xFFC2410C)
private val OfficialBodyBg = Color(0xF20B2244)
private val ProCardBg = Color(0xEA06152B)
private val ProHeaderBg = Color(0xFF102E59)

@Composable
internal fun PosOfficialOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    metaText: String,
    activityNote: String,
    visitInfo: VisitInfo,
    geofence: GeofenceEvaluation,
    gps: GpsData,
    gpsLine: String,
    addrText: String,
    showMiniMap: Boolean,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.2.dp, PosOrange, RoundedCornerShape(14.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(PosOrange))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PureIvory)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                KopnusposWordmark(height = 13.5.dp, onDarkBackground = false)
                Text(
                    text = "• KOPERASI NUSANTARA POS",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.2.sp,
                    color = CorporateNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "RESMI",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                color = PosOrange,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(OfficialBodyBg)
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(0.43f)) {
                Text(
                    text = timeText,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = PureIvory,
                    maxLines = 1,
                )
                Text(
                    text = dateText,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosOrangeSoft,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (profile.hasValidName) PureIvory else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaText.isNotBlank() && profile.hasValidName) {
                    Text(
                        text = metaText,
                        fontSize = 8.sp,
                        color = SoftFrost.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(54.dp)
                    .background(Color.White.copy(alpha = 0.2f)),
            )
            Column(modifier = Modifier.weight(0.57f)) {
                if (activityNote.isNotBlank()) {
                    Text(
                        text = activityNote,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PosOrange)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
                if (visitInfo.hasContent) {
                    Text(
                        text = visitInfo.summaryLine,
                        fontSize = 8.sp,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = gpsLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = if (gps.hasCoordinates) GpsEmerald else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = addrText,
                    fontSize = 8.sp,
                    color = SoftFrost.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (geofence.isActive) {
                    Text(
                        text = "◎ ${geofence.statusText}",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                        maxLines = 1,
                    )
                }
            }
            if (showMiniMap) {
                MiniMapRadarCompose(gps = gps, geofence = geofence, size = 52.dp)
            }
        }
    }
}

@Composable
internal fun CompleteProOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    metaText: String,
    activityNote: String,
    visitInfo: VisitInfo,
    geofence: GeofenceEvaluation,
    gps: GpsData,
    gpsLine: String,
    addrText: String,
    showMiniMap: Boolean,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val secColor = when (gps.security.level) {
        SecurityLevel.VERIFIED -> GpsEmerald
        SecurityLevel.WARNING -> GpsAmber
        SecurityLevel.FAKE_DETECTED -> GpsCoral
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ProCardBg)
            .border(1.2.dp, PosOrange.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ProHeaderBg)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                KopnusposWordmark(height = 10.dp, onDarkBackground = true)
                Text(
                    text = "• TELEMETRI LENGKAP",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    color = PosOrange,
                    maxLines = 1,
                )
            }
            Text(
                text = "SKOR ${gps.security.trustScore}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                color = secColor,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$timeText • $dateText",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = PureIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai"} • $activityNote",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PureIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaText.isNotBlank() && profile.hasValidName) {
                    Text(
                        text = metaText,
                        fontSize = 8.sp,
                        color = SoftFrost.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (visitInfo.hasContent) {
                    Text(
                        text = visitInfo.summaryLine,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 3.dp))
                Text(
                    text = "DEC: $gpsLine",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = if (gps.hasCoordinates) GpsEmerald else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (gps.hasCoordinates) "DMS: ${gps.latDms}  ${gps.lonDms}" else "DMS: —",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = PosOrangeSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = addrText,
                    fontSize = 8.sp,
                    color = SoftFrost.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (geofence.isActive) {
                    Text(
                        text = "◎ ${geofence.statusText}",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                        maxLines = 1,
                    )
                }
            }
            if (showMiniMap) {
                MiniMapRadarCompose(gps = gps, geofence = geofence, size = 56.dp)
            }
        }
    }
}

@Composable
internal fun GaulVibeOverlayCard(
    timestampMillis: Long,
    timeText: String,
    profile: EmployeeProfile,
    activityNote: String,
    visitInfo: VisitInfo,
    geofence: GeofenceEvaluation,
    gps: GpsData,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortDate = IndonesianTimeFormatter.formatShortDate(timestampMillis)
    val shadow = Shadow(color = Color.Black.copy(alpha = 0.78f), offset = Offset(0f, 2f), blurRadius = 6f)
    Column(
        modifier = modifier.clickable(onClick = onEditProfileClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .rotate(-2f)
                    .clip(CircleShape)
                    .background(PosOrange)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "ON DUTY • GASPOL!",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = PureIvory,
                )
            }
            if (activityNote.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .rotate(1.5f)
                        .clip(CircleShape)
                        .background(OrangeBrightAccent)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = activityNote,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = CorporateNavy,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = "$timeText  •  $shortDate",
            style = TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PureIvory,
                shadow = shadow,
            ),
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(PureIvory)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(
                text = if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                color = CorporateNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CorporateNavy.copy(alpha = 0.90f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.4.dp, PosOrange, RoundedCornerShape(12.dp)),
        ) {
            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                Text(
                    text = addrText,
                    fontSize = 8.5.sp,
                    color = PureIvory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (visitInfo.hasContent) {
                    Text(
                        text = visitInfo.summaryLine,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (geofence.isActive) {
                    Text(
                        text = "◎ ${geofence.statusText}",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                        maxLines = 1,
                    )
                }
                Text(
                    text = if (gps.hasCoordinates) gps.coordinatesFormatted else "Lagi cari GPS…",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = PosOrangeSoft,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun PolaroidOverlayCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    activityNote: String,
    visitInfo: VisitInfo,
    gpsLine: String,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(PolaroidCream)
            .clickable(onClick = onEditProfileClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        HorizontalDivider(color = PolaroidBorder, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KopnusposWordmark(height = 12.5.dp, onDarkBackground = false)
            Text(
                text = dateText,
                fontSize = 8.sp,
                color = InkMuted,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = CorporateNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = timeText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = CorporateNavy,
                maxLines = 1,
            )
        }
        HorizontalDivider(color = PolaroidBorder, modifier = Modifier.padding(vertical = 2.dp))
        Text(
            text = listOf(activityNote, visitInfo.summaryLine).filter { it.isNotBlank() }.joinToString(" • "),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = addrText,
            fontSize = 8.sp,
            color = InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = gpsLine,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.sp,
            color = OrangeDeepInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun BadgeSealOverlayCard(
    timestampMillis: Long,
    profile: EmployeeProfile,
    metaText: String,
    activityNote: String,
    gps: GpsData,
    gpsLine: String,
    addrText: String,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeShort = IndonesianTimeFormatter.formatTime(timestampMillis, showSeconds = false).substringBefore(" ")
    val shortDate = IndonesianTimeFormatter.formatShortDate(timestampMillis)

    Row(
        modifier = modifier.clickable(onClick = onEditProfileClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(OfficialBodyBg),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(color = PosOrange, style = Stroke(width = 3.dp.toPx()))
                drawCircle(
                    color = PosOrangeSoft,
                    radius = (size.minDimension / 2f) - 6.dp.toPx(),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                    ),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                KopnusposWordmark(height = 7.5.dp, onDarkBackground = true)
                Text(
                    text = timeShort,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = PureIvory,
                )
                Text(
                    text = shortDate,
                    fontSize = 6.5.sp,
                    color = SoftFrost,
                )
                Text(
                    text = "✓ VALID",
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.5.sp,
                    color = GpsEmerald,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ProCardBg)
                .border(1.dp, PosOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = PureIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaText.isNotBlank() && profile.hasValidName) {
                Text(
                    text = metaText,
                    fontSize = 8.sp,
                    color = SoftFrost.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (activityNote.isNotBlank()) {
                Text(
                    text = activityNote,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = PosOrangeSoft,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PosOrange)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
            Text(
                text = gpsLine,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 8.sp,
                color = if (gps.hasCoordinates) GpsEmerald else GpsAmber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = addrText,
                fontSize = 8.sp,
                color = SoftFrost.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
