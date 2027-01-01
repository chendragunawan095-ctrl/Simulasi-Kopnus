package com.example.cam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceEvaluation
import com.example.cam.data.model.GpsData
import com.example.cam.data.model.IndonesianTimeFormatter
import com.example.cam.data.model.StampPosition
import com.example.cam.data.model.StampPreferences
import com.example.cam.data.model.StampStyle
import com.example.cam.data.model.VisitInfo
import com.example.cam.engine.SecurityLevel
import com.example.cam.ui.theme.StampCorporateNavy as CorporateNavy
import com.example.cam.ui.theme.StampGlassBorder as GlassBorder
import com.example.cam.ui.theme.StampGlassDark as GlassDark
import com.example.cam.ui.theme.StampGlassDarkStrong as GlassDarkStrong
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

@Composable
fun KopnusposEmblemBadge(
    modifier: Modifier = Modifier,
    sizeDp: Int = 24,
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(PosOrange),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = "Logo Kopnuspos",
            tint = PureIvory,
            modifier = Modifier.size((sizeDp * 0.68f).dp),
        )
    }
}

@Composable
fun LiveStampOverlay(
    timestampMillis: Long,
    gps: GpsData,
    profile: EmployeeProfile,
    activityNote: String,
    visitInfo: VisitInfo = VisitInfo(),
    geofence: GeofenceEvaluation = GeofenceEvaluation(),
    preferences: StampPreferences,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeText = IndonesianTimeFormatter.formatTime(timestampMillis, preferences.showSeconds)
    val dateText = IndonesianTimeFormatter.formatDate(timestampMillis)
    val metaText = listOfNotNull(
        profile.nip.takeIf { it.isNotBlank() }?.let { "NIP $it" },
        profile.role.takeIf { it.isNotBlank() },
        profile.branch.takeIf { it.isNotBlank() },
    ).joinToString(" • ")

    val gpsLine = buildString {
        if (gps.hasCoordinates) {
            append(gps.coordinatesFormatted)
            gps.accuracyMeters?.let { append(" • ±${it.toInt()}m") }
            if (preferences.showAltitude) gps.altitude?.let { append(" • ${it.toInt()} mdpl") }
            if (preferences.showCompass && gps.compassLabel.isNotBlank()) append(" • ${gps.compassLabel}")
        } else {
            append("Menunggu sinyal GPS…")
        }
    }

    val addrText = gps.fullAddress.ifBlank {
        if (gps.hasCoordinates) "Koordinat terkunci • Alamat menyusul saat online"
        else "Aktifkan GPS agar alamat tampil otomatis"
    }

    val alignment = when (preferences.position) {
        StampPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        StampPosition.TOP_LEFT -> Alignment.TopStart
        StampPosition.BOTTOM_LEFT -> Alignment.BottomStart
        StampPosition.BOTTOM_FULL -> Alignment.BottomCenter
    }

    Box(modifier = modifier) {
        when (preferences.style) {
            StampStyle.FROST_STAMP -> FrostStampOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                addrText = addrText,
                preferences = preferences,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.SLIM_RIBBON -> SlimRibbonOverlayCard(
                timeText = timeText,
                timestampMillis = timestampMillis,
                profile = profile,
                activityNote = activityNote,
                gps = gps,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth(),
            )
            StampStyle.TACTICAL_HUD -> TacticalHudOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                activityNote = activityNote,
                geofence = geofence,
                gps = gps,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.CORP_FRAME -> CorpFrameOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                activityNote = activityNote,
                gps = gps,
                addrText = addrText,
                preferences = preferences,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.MAP_MODERN -> MapModernOverlayCard(
                timeText = timeText,
                timestampMillis = timestampMillis,
                profile = profile,
                activityNote = activityNote,
                gps = gps,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.POS_OFFICIAL -> PosOfficialOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                metaText = metaText,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                gpsLine = gpsLine,
                addrText = addrText,
                showMiniMap = preferences.showMiniMap,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.GLASS -> GlassStampCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                metaText = metaText,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                gpsLine = gpsLine,
                addrText = addrText,
                isFullWidth = preferences.position == StampPosition.BOTTOM_FULL,
                showLogo = preferences.showLogo,
                showMiniMap = preferences.showMiniMap,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(alignment)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
            StampStyle.COMPLETE_PRO -> CompleteProOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                metaText = metaText,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                gpsLine = gpsLine,
                addrText = addrText,
                showMiniMap = preferences.showMiniMap,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
            StampStyle.BANNER -> OfficialBannerStamp(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                metaText = metaText,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                gpsLine = gpsLine,
                addrText = addrText,
                showMiniMap = preferences.showMiniMap,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(
                        if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter
                        else Alignment.BottomCenter,
                    )
                    .fillMaxWidth(),
            )
            StampStyle.MINIMAL -> MinimalStampCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gpsLine = gpsLine,
                addrText = addrText,
                isRightAligned = preferences.position == StampPosition.BOTTOM_RIGHT,
                isTop = preferences.position == StampPosition.TOP_LEFT,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(alignment)
                    .fillMaxWidth(),
            )
            StampStyle.GAUL_VIBE -> GaulVibeOverlayCard(
                timestampMillis = timestampMillis,
                timeText = timeText,
                profile = profile,
                activityNote = activityNote,
                visitInfo = visitInfo,
                geofence = geofence,
                gps = gps,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
            StampStyle.POLAROID -> PolaroidOverlayCard(
                timeText = timeText,
                dateText = dateText,
                profile = profile,
                activityNote = activityNote,
                visitInfo = visitInfo,
                gpsLine = gpsLine,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth(),
            )
            StampStyle.BADGE_SEAL -> BadgeSealOverlayCard(
                timestampMillis = timestampMillis,
                profile = profile,
                metaText = metaText,
                activityNote = activityNote,
                gps = gps,
                gpsLine = gpsLine,
                addrText = addrText,
                onEditProfileClick = onEditProfileClick,
                modifier = Modifier
                    .align(if (preferences.position == StampPosition.TOP_LEFT) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun GlassStampCard(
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
    isFullWidth: Boolean,
    showLogo: Boolean,
    showMiniMap: Boolean,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassDark,
        modifier = modifier
            .then(if (isFullWidth) Modifier.fillMaxWidth() else Modifier.widthIn(max = 310.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onEditProfileClick),
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(PosOrange),
            )
            Spacer(modifier = Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = timeText,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = PureIvory,
                        maxLines = 1,
                    )
                    if (showLogo && !showMiniMap) {
                        KopnusposWordmark(height = 10.dp, onDarkBackground = true)
                    }
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosOrange,
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = if (profile.hasValidName) PosOrange else GpsAmber,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = if (profile.hasValidName) profile.displayName else "Ketuk untuk atur Nama Pegawai",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 10.sp,
                        color = if (profile.hasValidName) PureIvory else GpsAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (metaText.isNotBlank() && profile.hasValidName) {
                    Text(
                        text = metaText,
                        fontSize = 8.sp,
                        color = SoftFrost.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (activityNote.isNotBlank() || visitInfo.hasContent) {
                    Text(
                        text = listOfNotNull(
                            activityNote.takeIf { it.isNotBlank() },
                            visitInfo.summaryLine.takeIf { it.isNotBlank() },
                        ).joinToString(" • "),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = gpsLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 7.8.sp,
                    color = if (gps.hasCoordinates) GpsEmerald else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = addrText,
                    fontSize = 7.8.sp,
                    color = SoftFrost.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (geofence.isActive) {
                    Text(
                        text = "◎ ${geofence.statusText}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                        maxLines = 1,
                    )
                }
                val secColor = when (gps.security.level) {
                    SecurityLevel.VERIFIED -> GpsEmerald
                    SecurityLevel.WARNING -> GpsAmber
                    SecurityLevel.FAKE_DETECTED -> GpsCoral
                }
                Text(
                    text = "✓ ${gps.security.level.label.uppercase()} • SKOR ${gps.security.trustScore}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = secColor,
                    maxLines = 1,
                )
            }
            if (showMiniMap) {
                Spacer(modifier = Modifier.width(8.dp))
                MiniMapRadarCompose(
                    gps = gps,
                    geofence = geofence,
                    size = 64.dp,
                )
            }
        }
    }
}

@Composable
private fun OfficialBannerStamp(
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
            .background(GlassDarkStrong)
            .clickable(onClick = onEditProfileClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(PosOrange),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(0.45f)) {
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
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosOrange,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (profile.hasValidName) PureIvory else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaText.isNotBlank() && profile.hasValidName) {
                    Text(
                        text = metaText,
                        fontSize = 8.5.sp,
                        color = SoftFrost.copy(alpha = 0.8f),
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
            Column(modifier = Modifier.weight(0.55f)) {
                if (activityNote.isNotBlank()) {
                    Text(
                        text = activityNote.uppercase(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PosOrange.copy(alpha = 0.85f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                if (visitInfo.hasContent) {
                    Text(
                        text = visitInfo.summaryLine,
                        fontSize = 8.5.sp,
                        color = PosOrangeSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = gpsLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.5.sp,
                    color = if (gps.hasCoordinates) GpsEmerald else GpsAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = addrText,
                    fontSize = 8.5.sp,
                    color = SoftFrost.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (geofence.isActive) {
                    Text(
                        text = "◎ ${geofence.statusText}",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                        maxLines = 1,
                    )
                }
            }
            if (showMiniMap) {
                MiniMapRadarCompose(gps = gps, geofence = geofence, size = 54.dp)
            }
        }
    }
}

@Composable
private fun MinimalStampCard(
    timeText: String,
    dateText: String,
    profile: EmployeeProfile,
    activityNote: String,
    visitInfo: VisitInfo,
    geofence: GeofenceEvaluation,
    gpsLine: String,
    addrText: String,
    isRightAligned: Boolean,
    isTop: Boolean,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 2f), blurRadius = 8f)
    val textAlign = if (isRightAligned) TextAlign.End else TextAlign.Start
    val hAlign = if (isRightAligned) Alignment.End else Alignment.Start
    val gradient = if (isTop) {
        Brush.verticalGradient(listOf(CorporateNavy.copy(alpha = 0.72f), Color.Transparent))
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, CorporateNavy.copy(alpha = 0.8f)))
    }

    Column(
        modifier = modifier
            .background(gradient)
            .clickable(onClick = onEditProfileClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = hAlign,
    ) {
        Text(text = timeText, style = MaterialTheme.typography.headlineSmall.copy(shadow = shadow), color = PureIvory, textAlign = textAlign)
        Text(text = dateText, style = MaterialTheme.typography.labelMedium.copy(shadow = shadow), color = PosOrange, textAlign = textAlign)
        Text(
            text = listOf(if (profile.hasValidName) profile.displayName else "Atur Nama Pegawai", activityNote)
                .filter { it.isNotBlank() }.joinToString(" • "),
            style = MaterialTheme.typography.titleSmall.copy(shadow = shadow),
            color = PureIvory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
        )
        if (visitInfo.hasContent) {
            Text(
                text = visitInfo.summaryLine,
                style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
                color = PosOrangeSoft,
                maxLines = 1,
                textAlign = textAlign,
            )
        }
        Text(
            text = gpsLine,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.5.sp,
            color = SoftFrost,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
        )
        if (addrText.isNotBlank()) {
            Text(
                text = addrText,
                fontSize = 9.sp,
                color = SoftFrost.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
            )
        }
        if (geofence.isActive) {
            Text(
                text = "◎ ${geofence.statusText}",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (geofence.insideRadius) GpsEmerald else GpsAmber,
                style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
            )
        }
    }
}

@Composable
fun MiniMapRadarCompose(
    gps: GpsData,
    geofence: GeofenceEvaluation,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xE60A192A))
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val gridColor = Color(0x335DA3E5)
            val step = w / 4f
            for (i in 1..3) {
                drawLine(gridColor, Offset(step * i, 0f), Offset(step * i, h), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, step * i), Offset(w, step * i), strokeWidth = 1f)
            }
            val center = Offset(w / 2f, h / 2f)
            val ringColor = if (geofence.isActive && !geofence.insideRadius) GpsAmber else GpsEmerald
            drawCircle(ringColor.copy(alpha = 0.55f), radius = w * 0.24f, center = center, style = Stroke(width = 1.5f))
            drawCircle(ringColor.copy(alpha = 0.28f), radius = w * 0.40f, center = center, style = Stroke(width = 1.2f))

            val deg = gps.compassDegrees ?: 0f
            val rad = Math.toRadians((-deg - 90f).toDouble())
            val tip = Offset(
                center.x + (cos(rad) * w * 0.34f).toFloat(),
                center.y + (sin(rad) * h * 0.34f).toFloat(),
            )
            drawLine(PosOrange, center, tip, strokeWidth = 2.2f)

            drawCircle(PosOrange.copy(alpha = 0.3f), radius = w * 0.14f, center = center)
            drawCircle(PosOrange, radius = w * 0.075f, center = center)
            drawCircle(PureIvory, radius = w * 0.03f, center = center)
        }
        Text(
            text = "U",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = PureIvory,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 4.dp, top = 2.dp),
        )
        Text(
            text = gps.accuracyMeters?.let { "±${it.toInt()}m" } ?: "GPS",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 7.sp,
            color = SoftFrost,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 2.dp),
        )
    }
}

@Composable
fun GpsStatusChip(
    gps: GpsData,
    modifier: Modifier = Modifier,
) {
    val dotColor = when {
        gps.security.level == SecurityLevel.FAKE_DETECTED -> GpsCoral
        gps.security.level == SecurityLevel.WARNING -> GpsAmber
        gps.hasCoordinates && (gps.accuracyMeters ?: 999f) <= 25f -> GpsEmerald
        else -> GpsAmber
    }
    val label = when {
        gps.security.level == SecurityLevel.FAKE_DETECTED -> "FAKE GPS!"
        gps.status == com.example.cam.data.model.GpsStatus.PERMISSION_REQUIRED -> "Izin GPS"
        gps.status == com.example.cam.data.model.GpsStatus.LOCATION_DISABLED -> "GPS Mati"
        gps.hasCoordinates && gps.security.level == SecurityLevel.VERIFIED ->
            "GPS Asli ±${gps.accuracyMeters?.toInt() ?: "?"}m"
        gps.hasCoordinates -> "Cek GPS ±${gps.accuracyMeters?.toInt() ?: "?"}m"
        else -> "Cari GPS…"
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(GlassDark)
            .border(1.dp, GlassBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = PureIvory,
        )
    }
}
