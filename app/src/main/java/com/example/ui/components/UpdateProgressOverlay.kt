package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.domain.ApkDownloadState
import com.example.domain.AppUpdateInstaller
import com.example.domain.InstallProgressEvent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val UpdateSuccessGreen = Color(0xFF16A34A)
private val UpdateSuccessGreenLight = Color(0xFFDCFCE7)

/**
 * Full Play Store-style animated modal overlay for:
 * 1) Downloading update inside private app storage
 * 2) Preparing & installing via Android PackageInstaller session (pulsing rings + live checklist)
 * 3) Celebrating completion with a spring-animated self-drawing checkmark
 */
@Composable
fun UpdateProcessModalOverlay(
    targetVersionName: String?,
    downloadState: ApkDownloadState,
    installEvent: InstallProgressEvent,
    onCancelDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onDismissError: () -> Unit
) {
    val showForDownload = downloadState is ApkDownloadState.Downloading
    val showForInstall = installEvent is InstallProgressEvent.PreparingSession ||
        installEvent is InstallProgressEvent.AwaitingConfirmation ||
        installEvent is InstallProgressEvent.Cancelled ||
        installEvent is InstallProgressEvent.Failed

    if (!showForDownload && !showForInstall) return

    Dialog(
        onDismissRequest = {
            if (installEvent is InstallProgressEvent.Cancelled || installEvent is InstallProgressEvent.Failed) {
                onDismissError()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = installEvent is InstallProgressEvent.Cancelled || installEvent is InstallProgressEvent.Failed,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("update_process_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when {
                    installEvent is InstallProgressEvent.PreparingSession ||
                        installEvent is InstallProgressEvent.AwaitingConfirmation -> {
                        InstallingPulseVisual(
                            awaitingConfirm = installEvent is InstallProgressEvent.AwaitingConfirmation
                        )
                        Text(
                            text = if (installEvent is InstallProgressEvent.AwaitingConfirmation) {
                                "Konfirmasi Pembaruan"
                            } else {
                                "Memasang Pembaruan..."
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (installEvent is InstallProgressEvent.AwaitingConfirmation) {
                                "Ketuk tombol Update pada jendela konfirmasi Android. Setelah selesai, aplikasi akan otomatis bersih dan siap digunakan."
                            } else {
                                "Menyiapkan pembaruan${targetVersionName?.let { " v$it" }.orEmpty()} secara aman tanpa menghapus data Anda."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        UpdateStepChecklist(
                            step1Done = true,
                            step2Active = true,
                            step3Done = false
                        )
                        if (installEvent is InstallProgressEvent.AwaitingConfirmation) {
                            TextButton(
                                onClick = onDismissError,
                                modifier = Modifier.testTag("update_modal_hide_button")
                            ) {
                                Text("Sembunyikan")
                            }
                        }
                    }

                    installEvent is InstallProgressEvent.Cancelled -> {
                        ErrorPulseVisual(isCancelled = true)
                        Text(
                            text = "Pembaruan Dibatalkan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tidak ada perubahan pada aplikasi Anda. Anda dapat langsung melanjutkan pemasangan kapan saja.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismissError,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_modal_close_button")
                            ) {
                                Text("Tutup")
                            }
                            Button(
                                onClick = onRetryInstall,
                                colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("update_modal_retry_install_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pasang Lagi")
                            }
                        }
                    }

                    installEvent is InstallProgressEvent.Failed -> {
                        ErrorPulseVisual(isCancelled = false)
                        Text(
                            text = "Pembaruan Belum Berhasil",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = installEvent.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismissError,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_modal_close_button")
                            ) {
                                Text("Tutup")
                            }
                            Button(
                                onClick = onRetryInstall,
                                colors = ButtonDefaults.buttonColors(containerColor = KopOrange, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("update_modal_retry_install_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }

                    downloadState is ApkDownloadState.Downloading -> {
                        val animProgress by animateFloatAsState(
                            targetValue = downloadState.progress ?: 0f,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "dlProgress"
                        )
                        DownloadingOrbitVisual(
                            progress = if (downloadState.progress != null) animProgress else null
                        )
                        Text(
                            text = "Mengunduh Pembaruan...",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Menyimpan sementara di ruang aman aplikasi${targetVersionName?.let { " (v$it)" }.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (downloadState.progress != null) {
                                LinearProgressIndicator(
                                    progress = { animProgress },
                                    color = KopOrange,
                                    trackColor = KopOrange.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = KopOrange,
                                    trackColor = KopOrange.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (downloadState.totalBytes > 0L) {
                                        "${AppUpdateInstaller.formatMegabytes(downloadState.downloadedBytes)} / ${AppUpdateInstaller.formatMegabytes(downloadState.totalBytes)}"
                                    } else {
                                        AppUpdateInstaller.formatMegabytes(downloadState.downloadedBytes)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = downloadState.progress?.let { "${(it * 100).toInt()}%" } ?: "…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = KopOrange
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onCancelDownload,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_modal_cancel_download_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Batalkan")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Celebratory animated dialog displayed right after the app updates and reopens,
 * confirming the new version is active, data is safe, and temporary APK files were wiped.
 */
@Composable
fun UpdateCompletedDialog(
    onDismiss: () -> Unit
) {
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { startAnim = true }

    val circleScale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "completeCircleScale"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 520, delayMillis = 160, easing = FastOutSlowInEasing),
        label = "completeCheckProgress"
    )
    val burstProgress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 680, delayMillis = 80, easing = FastOutSlowInEasing),
        label = "completeBurstProgress"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("update_completed_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f
                        val dotAlpha = (1f - burstProgress * 0.7f).coerceIn(0f, 1f)
                        if (burstProgress > 0.05f && dotAlpha > 0.05f) {
                            val dist = maxR * (0.58f + burstProgress * 0.36f)
                            val dotColors = listOf(UpdateSuccessGreen, KopOrange, KopNavy)
                            for (i in 0 until 8) {
                                val angle = (i * 45.0) * PI / 180.0
                                val px = center.x + (cos(angle) * dist).toFloat()
                                val py = center.y + (sin(angle) * dist).toFloat()
                                drawCircle(
                                    color = dotColors[i % dotColors.size].copy(alpha = dotAlpha),
                                    radius = if (i % 2 == 0) 5.5f else 4f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(84.dp)
                            .scale(circleScale)
                            .clip(CircleShape)
                            .background(UpdateSuccessGreenLight)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(UpdateSuccessGreen)
                        ) {
                            Canvas(modifier = Modifier.size(36.dp)) {
                                val checkPath = Path().apply {
                                    moveTo(size.width * 0.16f, size.height * 0.52f)
                                    lineTo(size.width * 0.42f, size.height * 0.78f)
                                    lineTo(size.width * 0.86f, size.height * 0.24f)
                                }
                                val measure = PathMeasure()
                                measure.setPath(checkPath, false)
                                val segment = Path()
                                measure.getSegment(0f, measure.length * checkProgress, segment, true)
                                drawPath(
                                    path = segment,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 9f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Pembaruan Selesai!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UpdateSuccessGreenLight
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = UpdateSuccessGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "Aplikasi sudah memakai versi terbaru. Seluruh data tetap aman dan file pembaruan sementara telah dihapus otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                UpdateStepChecklist(
                    step1Done = true,
                    step2Active = false,
                    step3Done = true
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UpdateSuccessGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("update_completed_done_button")
                ) {
                    Text("Mulai Gunakan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DownloadingOrbitVisual(progress: Float?) {
    val infinite = rememberInfiniteTransition(label = "dlOrbit")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "dlSpin"
    )
    val bob by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dlBob"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(92.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            val inset = 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = KopOrange.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
            if (progress != null) {
                drawArc(
                    color = KopOrange,
                    startAngle = -90f,
                    sweepAngle = (progress * 360f).coerceAtLeast(8f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
            } else {
                drawArc(
                    color = KopOrange,
                    startAngle = spin,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(KopOrange.copy(alpha = 0.12f))
        ) {
            Icon(
                imageVector = Icons.Rounded.FileDownload,
                contentDescription = "Mengunduh pembaruan",
                tint = KopOrange,
                modifier = Modifier
                    .size(30.dp)
                    .graphicsLayer { translationY = bob.dp.toPx() }
            )
        }
    }
}

@Composable
private fun InstallingPulseVisual(awaitingConfirm: Boolean) {
    val infinite = rememberInfiniteTransition(label = "instPulse")
    val ring1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing)),
        label = "ring1"
    )
    val ring2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = FastOutSlowInEasing),
            initialStartOffset = androidx.compose.animation.core.StartOffset(800)
        ),
        label = "ring2"
    )
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "instSweep"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(104.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = 29.dp.toPx()
            val maxR = size.minDimension / 2f
            drawCircle(
                color = KopNavy.copy(alpha = (1f - ring1) * 0.25f),
                radius = baseR + (maxR - baseR) * ring1,
                center = center
            )
            drawCircle(
                color = KopOrange.copy(alpha = (1f - ring2) * 0.24f),
                radius = baseR + (maxR - baseR) * ring2,
                center = center
            )
            if (!awaitingConfirm) {
                val inset = 14.dp.toPx()
                drawArc(
                    color = KopOrange,
                    startAngle = sweep,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (awaitingConfirm) KopOrange else KopNavy)
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "Memasang pembaruan",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun ErrorPulseVisual(isCancelled: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(
                if (isCancelled) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.errorContainer
            )
    ) {
        Icon(
            imageVector = if (isCancelled) Icons.Rounded.Close else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (isCancelled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun UpdateStepChecklist(
    step1Done: Boolean,
    step2Active: Boolean,
    step3Done: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChecklistRow("Unduhan selesai", done = step1Done, active = false)
            ChecklistRow("Memproses pemasangan", done = step3Done, active = step2Active)
            ChecklistRow("Hapus file sementara otomatis", done = step3Done, active = false)
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    done: Boolean,
    active: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(
                    when {
                        done -> UpdateSuccessGreen
                        active -> KopOrange.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
        ) {
            when {
                done -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                active -> CircularProgressIndicator(
                    color = KopOrange,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active || done) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active || done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
