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
import androidx.compose.material.icons.rounded.Key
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
import com.example.ui.theme.KopNavyDark
import com.example.ui.theme.KopOrange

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
    onContinueWithoutAccount: () -> Unit,
    onExitApp: () -> Unit,
    onClearError: () -> Unit
) {
    var mode by remember(accountInfo.hasAccount) {
        mutableStateOf(if (accountInfo.hasAccount) AuthMode.LOGIN else AuthMode.REGISTER)
    }
    var username by remember(accountInfo.username) { mutableStateOf(accountInfo.username) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recCodeInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(KopNavyDark, KopNavy, Color(0xFF173A6D))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(KopOrange, RoundedCornerShape(2.dp))
                    )
                    Image(
                        painter = painterResource(id = R.drawable.logo_kopnuspos),
                        contentDescription = "Logo Kopnuspos",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(38.dp)
                    )

                    if (recoveryCode != null) {
                        Text(
                            text = "Kartu Pemulihan Akun",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Simpan kode pemulihan ini di tempat aman. Kode hanya ditampilkan sekali untuk mengatur ulang password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = KopNavy,
                            shape = RoundedCornerShape(14.dp),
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
                                        color = Color(0xFFFFD8B8)
                                    )
                                )
                            }
                        }
                        Button(
                            onClick = { onSaveRecoveryCard(recoveryUser, recoveryCode) },
                            colors = ButtonDefaults.buttonColors(containerColor = KopOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_recovery_card_button")
                        ) {
                            Text("Simpan Foto Kartu ke Galeri")
                        }
                        OutlinedButton(
                            onClick = onDismissRecoveryCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("finish_recovery_button")
                        ) {
                            Text("Lanjut ke Aplikasi")
                        }
                    } else {
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> "Login AO"
                                AuthMode.REGISTER -> "Daftar Akun AO"
                                AuthMode.RECOVER -> "Lupa Password"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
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
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_recovery_code_input")
                            )
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; onClearError() },
                            label = { Text(if (mode == AuthMode.RECOVER) "Password Baru" else "Password") },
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        if (mode == AuthMode.REGISTER) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it; onClearError() },
                                label = { Text("Ulangi Password") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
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

                        Button(
                            onClick = {
                                when (mode) {
                                    AuthMode.LOGIN -> onLogin(username, password)
                                    AuthMode.REGISTER -> onRegister(username, password, confirmPassword)
                                    AuthMode.RECOVER -> onRecover(username, recCodeInput, password)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KopOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_button")
                        ) {
                            Text(
                                text = when (mode) {
                                    AuthMode.LOGIN -> "Masuk"
                                    AuthMode.REGISTER -> "Simpan Akun"
                                    AuthMode.RECOVER -> "Atur Ulang Password"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (mode == AuthMode.LOGIN && accountInfo.hasAccount) {
                                TextButton(
                                    onClick = {
                                        mode = AuthMode.RECOVER
                                        password = ""
                                        onClearError()
                                    },
                                    modifier = Modifier.testTag("auth_forgot_button")
                                ) {
                                    Text("Lupa Password?")
                                }
                            } else {
                                Spacer(Modifier.height(1.dp))
                            }
                            if (mode != AuthMode.LOGIN && accountInfo.hasAccount) {
                                TextButton(
                                    onClick = {
                                        mode = AuthMode.LOGIN
                                        password = ""
                                        onClearError()
                                    },
                                    modifier = Modifier.testTag("auth_back_login_button")
                                ) {
                                    Text("Kembali ke Login")
                                }
                            }
                        }

                        if (!accountInfo.hasAccount) {
                            TextButton(
                                onClick = onContinueWithoutAccount,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("auth_skip_register_button")
                            ) {
                                Text("Lanjut Tanpa Password")
                            }
                        }

                        OutlinedButton(
                            onClick = onExitApp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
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
                            Text("Keluar dari Aplikasi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
