package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LocalAccountInfo
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KopNavy
import com.example.ui.theme.KopOrange
import com.example.ui.theme.KopOrangeBright
import com.example.ui.theme.KopOrangeDeep
import com.example.ui.theme.KopOrangeGlow
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalAppThemeConfig

private enum class AuthMode { LOGIN, REGISTER, RECOVER }

@Composable
fun AuthGateScreen(
    accountInfo: LocalAccountInfo,
    errorText: String,
    recoveryCode: String?,
    recoveryUser: String,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onRecover: (String, String, String) -> Unit,
    onSaveRecoveryCard: (String, String) -> Unit,
    onDismissRecoveryCard: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onContinueWithoutAccount: () -> Unit,
    onExitApp: () -> Unit,
    onClearError: () -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var username by remember(accountInfo.username) { mutableStateOf(accountInfo.username) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recCodeInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val palette = LocalAppPalette.current
    val themeConfig = LocalAppThemeConfig.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .authWaveBackdrop(palette = palette, batikMotif = themeConfig.batikMotif)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .batikWatermark(
                            motif = themeConfig.batikMotif,
                            color = palette.batikColor,
                            alpha = if (palette.isDark) 0.04f else 0.03f,
                            tileSizeDp = 50f
                        )
                ) {
                    // Flowing layered curved wave ribbon pinned across the top of the card
                    AuthCardTopWaveRibbon(
                        accentDeep = palette.accentDeep,
                        accent = palette.accent,
                        accentBright = palette.accentBright,
                        accentGlow = palette.accentGlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .align(Alignment.TopCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_kopnuspos),
                            contentDescription = "Logo Kopnuspos",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(40.dp)
                        )

                        if (recoveryCode != null) {
                            Surface(
                                color = Color(0xFF16A34A).copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Kunci pemulihan & akun sudah tersimpan.",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF166534)
                                    )
                                }
                            }
                            Text(
                                text = "Kartu Pemulihan Akun",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Simpan kode pemulihan ini di tempat aman. Kode hanya ditampilkan sekali untuk mengatur ulang password jika lupa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = KopNavy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Username: $recoveryUser",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${recoveryCode.take(16)}\n${recoveryCode.drop(16)}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMono,
                                            color = KopOrangeGlow
                                        )
                                    )
                                }
                            }
                            Button(
                                onClick = { onSaveRecoveryCard(recoveryUser, recoveryCode) },
                                colors = ButtonDefaults.buttonColors(containerColor = KopOrange),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_recovery_card_button")
                            ) {
                                Text("Simpan Foto Kartu ke Galeri", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (recoveryUser.isNotBlank()) username = recoveryUser
                                    password = ""
                                    confirmPassword = ""
                                    mode = AuthMode.LOGIN
                                    onClearError()
                                    onDismissRecoveryCard()
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("finish_recovery_button")
                            ) {
                                Text("Kembali ke Halaman Login", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when (mode) {
                                        AuthMode.LOGIN -> "Login AO"
                                        AuthMode.REGISTER -> "Daftar Akun AO"
                                        AuthMode.RECOVER -> "Lupa Password"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (mode == AuthMode.LOGIN) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = KopOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (mode) {
                                    AuthMode.LOGIN -> "Masukkan username dan password akun lokal perangkat."
                                    AuthMode.REGISTER -> "Buat akun lokal untuk mengunci aplikasi & melindungi data nasabah."
                                    AuthMode.RECOVER -> "Masukkan kode pemulihan dari kartu pemulihan Anda."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it; onClearError() },
                                label = { Text("Username") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = KopOrange,
                                    unfocusedBorderColor = KopOrange.copy(alpha = 0.45f),
                                    focusedLabelColor = KopOrangeDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_username_input")
                            )

                            if (mode == AuthMode.RECOVER) {
                                OutlinedTextField(
                                    value = recCodeInput,
                                    onValueChange = { recCodeInput = it; onClearError() },
                                    label = { Text("Kode Pemulihan (32 karakter)") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = KopOrange,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_recovery_code_input")
                                )
                            }

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; onClearError() },
                                label = { Text(if (mode == AuthMode.RECOVER) "Password Baru" else "Password") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Tampilkan password"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = KopOrange,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedLabelColor = KopOrangeDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            if (mode == AuthMode.REGISTER) {
                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it; onClearError() },
                                    label = { Text("Ulangi Password") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = KopOrange,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_confirm_password_input")
                                )
                            }

                            if (errorText.isNotBlank()) {
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Start
                                )
                            }

                            Spacer(Modifier.height(2.dp))

                            // Glowing pill gradient primary submit button
                            Surface(
                                onClick = {
                                    when (mode) {
                                        AuthMode.LOGIN -> onLogin(username, password)
                                        AuthMode.REGISTER -> onRegister(username, password, confirmPassword)
                                        AuthMode.RECOVER -> onRecover(username, recCodeInput, password)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = RoundedCornerShape(999.dp),
                                        ambientColor = palette.accent.copy(alpha = 0.50f),
                                        spotColor = palette.accent.copy(alpha = 0.55f)
                                    )
                                    .testTag("auth_submit_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(palette.accentDeep, palette.accent, palette.accentBright)
                                            )
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = when (mode) {
                                                AuthMode.LOGIN -> "Masuk"
                                                AuthMode.REGISTER -> "Simpan Akun"
                                                AuthMode.RECOVER -> "Atur Ulang Password"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        if (mode == AuthMode.LOGIN) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (mode == AuthMode.LOGIN && accountInfo.hasAccount) {
                                TextButton(
                                    onClick = {
                                        mode = AuthMode.RECOVER
                                        password = ""
                                        onClearError()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("auth_forgot_button")
                                ) {
                                    Text(
                                        text = "Lupa Password?",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (mode == AuthMode.LOGIN && !accountInfo.hasAccount) {
                                TextButton(
                                    onClick = {
                                        mode = AuthMode.REGISTER
                                        password = ""
                                        confirmPassword = ""
                                        onClearError()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_go_register_button")
                                ) {
                                    Text(
                                        text = "Belum punya akun? Klik di sini untuk daftar",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            if (mode != AuthMode.LOGIN) {
                                TextButton(
                                    onClick = {
                                        mode = AuthMode.LOGIN
                                        password = ""
                                        confirmPassword = ""
                                        onClearError()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("auth_back_login_button")
                                ) {
                                    Text("Kembali ke Halaman Login", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            OutlinedButton(
                                onClick = onExitApp,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("auth_exit_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Keluar dari Aplikasi", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
