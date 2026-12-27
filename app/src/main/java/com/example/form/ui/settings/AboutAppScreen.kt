package com.example.form.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.form.ui.theme.AmberContainer
import com.example.form.ui.theme.AmberDraft
import com.example.form.ui.theme.EmeraldContainer
import com.example.form.ui.theme.EmeraldReady
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.KopnusNavyDark
import com.example.form.ui.theme.KopnusNavyMid
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeBright
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark

private const val CREATOR_PHONE_DISPLAY = "085373185264"
private const val CREATOR_PHONE_WA = "6285373185264"
private const val CREATOR_EMAIL = "chendragunawan095@gmail.com"

@Composable
fun AboutAppScreen(onNavigateBack: () -> Unit) {
    BackHandler { onNavigateBack() }
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Gradient Navy Header with glowing Orange accent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.linearGradient(listOf(KopnusNavyDark, KopnusNavy, KopnusNavyMid)))
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(PosOrange.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(size.width * 0.90f, size.height * 0.15f),
                                radius = size.width * 0.56f
                            ),
                            radius = size.width * 0.56f,
                            center = Offset(size.width * 0.90f, size.height * 0.15f)
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(listOf(PosOrange, PosOrangeBright, Color.Transparent)),
                            topLeft = Offset(0f, size.height - 4.dp.toPx()),
                            size = Size(size.width, 4.dp.toPx())
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("about_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = "Tentang Aplikasi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(86.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.kopnuspos_app_logo),
                            contentDescription = "Logo KopnusForm",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "KopnusForm",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Input & Cetak Formulir Kredit KopnusPos",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = PosOrange.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, PosOrangeBright.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • 100% Offline • Android 32 & 64-bit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFDEC5),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Creator identity card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(KopnusNavy, PosOrange))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "DIBUAT OLEH",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PosOrangeDark
                                    )
                                    Text(
                                        text = "Cendra Gunawan",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = KopnusNavy
                                    )
                                    Text(
                                        text = "AO KopnusPos Muara Bungo",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Clickable WhatsApp row
                            ContactActionTile(
                                icon = Icons.Rounded.Chat,
                                iconBg = EmeraldContainer,
                                iconTint = EmeraldReady,
                                label = "Nomor HP / WhatsApp",
                                value = CREATOR_PHONE_DISPLAY,
                                actionHint = "Ketuk untuk membuka WhatsApp",
                                monoValue = true,
                                testTag = "about_whatsapp_button",
                                onClick = { openWhatsApp(context) }
                            )

                            // Clickable Gmail row
                            ContactActionTile(
                                icon = Icons.Rounded.Email,
                                iconBg = PosOrangeContainer,
                                iconTint = PosOrangeDark,
                                label = "Email (Gmail)",
                                value = CREATOR_EMAIL,
                                actionHint = "Ketuk untuk mengirim email lewat Gmail",
                                monoValue = false,
                                testTag = "about_email_button",
                                onClick = { openGmail(context) }
                            )
                        }
                    }
                }

                // Purpose & verification disclaimer
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberDraft.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = AmberDraft,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Tujuan & Verifikasi Internal",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberDraft
                                )
                                Text(
                                    text = "Dengan tujuan kebutuhan internal kopnus harap di verifikasi sesuai ketentuan yang berlaku.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF6B3404)
                                )
                            }
                        }
                    }
                }

                // Footer note
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = KopnusNavyContainer
                    ) {
                        Text(
                            text = "Seluruh data nasabah, tanda tangan, dan 14 template formulir A4 diproses lokal secara privat di perangkat Anda tanpa membutuhkan koneksi internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KopnusNavy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactActionTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    actionHint: String,
    monoValue: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = iconBg,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = if (monoValue) JetBrainsMono else MaterialTheme.typography.titleSmall.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = KopnusNavy
                )
                Text(
                    text = actionHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = iconTint,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Buka $label",
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun openWhatsApp(context: Context) {
    val message = Uri.encode("Halo Pak Cendra, saya ingin bertanya mengenai aplikasi KopnusForm.")
    val waUri = Uri.parse("https://wa.me/$CREATOR_PHONE_WA?text=$message")
    val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$CREATOR_PHONE_DISPLAY")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "WhatsApp tidak ditemukan di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openGmail(context: Context) {
    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$CREATOR_EMAIL")
        putExtra(Intent.EXTRA_SUBJECT, "KopnusForm - Pertanyaan / Masukan")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    // Try opening Gmail explicitly first
    val gmailIntent = Intent(emailIntent).apply {
        setPackage("com.google.android.gm")
    }
    try {
        context.startActivity(gmailIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent.createChooser(emailIntent, "Kirim email dengan"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Aplikasi Gmail / Email tidak ditemukan.", Toast.LENGTH_SHORT).show()
        }
    }
}
