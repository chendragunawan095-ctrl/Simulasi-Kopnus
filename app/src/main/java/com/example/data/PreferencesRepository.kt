package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AoProfile
import com.example.domain.DEFAULT_ADMIN_RATE_PERCENT
import com.example.domain.LoanFormulaConfig
import com.example.domain.LocalAccountInfo
import com.example.form.util.SignatureSizeHelper
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.BatikMotif
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.dataStore by preferencesDataStore(name = "kopnuspos_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val APP_THEME_STYLE = stringPreferencesKey("app_theme_style")
        val BATIK_MOTIF = stringPreferencesKey("batik_motif")
        val ADMIN_RATE_PERCENT = doublePreferencesKey("admin_rate_percent")
        val LOAN_FORMULA_CONFIG_JSON = stringPreferencesKey("loan_formula_config_json")
        val AO_NAME = stringPreferencesKey("ao_name")
        val AO_PHONE = stringPreferencesKey("ao_phone")
        val AO_ROLE = stringPreferencesKey("ao_role")
        val AO_NIP = stringPreferencesKey("ao_nip")
        val AO_BRANCH = stringPreferencesKey("ao_branch")
        val AO_SIG_PATH = stringPreferencesKey("ao_sig_path")
        val AO_SIG_LOCKED = booleanPreferencesKey("ao_sig_locked")
        val AO_SIG_SIZE_LEVEL = intPreferencesKey("ao_sig_size_level")
        val AUTH_USER = stringPreferencesKey("auth_user")
        val AUTH_HASH = stringPreferencesKey("auth_hash")
        val AUTH_SALT = stringPreferencesKey("auth_salt")
        val RECOVERY_HASH = stringPreferencesKey("recovery_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.DARK_MODE] ?: false }

    val appThemeStyleFlow: Flow<AppThemeStyle> = context.dataStore.data.map {
        AppThemeStyle.fromId(it[Keys.APP_THEME_STYLE])
    }

    val batikMotifFlow: Flow<BatikMotif> = context.dataStore.data.map {
        BatikMotif.fromId(it[Keys.BATIK_MOTIF])
    }

    val adminRatePercentFlow: Flow<Double> = context.dataStore.data.map {
        it[Keys.ADMIN_RATE_PERCENT] ?: DEFAULT_ADMIN_RATE_PERCENT
    }

    val loanFormulaConfigFlow: Flow<LoanFormulaConfig> = context.dataStore.data.map {
        LoanFormulaConfig.fromJsonString(it[Keys.LOAN_FORMULA_CONFIG_JSON])
    }

    val aoProfileFlow: Flow<AoProfile> = context.dataStore.data.map { prefs ->
        AoProfile(
            name = prefs[Keys.AO_NAME] ?: "",
            phone = prefs[Keys.AO_PHONE] ?: "",
            role = (prefs[Keys.AO_ROLE] ?: "").ifBlank { "ACCOUNT OFFICER" },
            nip = prefs[Keys.AO_NIP] ?: "",
            branch = prefs[Keys.AO_BRANCH] ?: "",
            signaturePath = prefs[Keys.AO_SIG_PATH] ?: "",
            signatureLocked = prefs[Keys.AO_SIG_LOCKED] ?: false,
            signatureSizeLevel = SignatureSizeHelper.clamp(
                prefs[Keys.AO_SIG_SIZE_LEVEL] ?: SignatureSizeHelper.DEFAULT_LEVEL
            )
        )
    }

    suspend fun getAoProfileOnce(): AoProfile = aoProfileFlow.first()

    val accountInfoFlow: Flow<LocalAccountInfo> = context.dataStore.data.map { prefs ->
        val user = prefs[Keys.AUTH_USER].orEmpty()
        val hash = prefs[Keys.AUTH_HASH].orEmpty()
        LocalAccountInfo(hasAccount = user.isNotBlank() && hash.isNotBlank(), username = user)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun saveAppThemeStyle(style: AppThemeStyle, applyDefaultBatik: Boolean = true) {
        context.dataStore.edit {
            it[Keys.APP_THEME_STYLE] = style.id
            if (applyDefaultBatik) {
                it[Keys.BATIK_MOTIF] = style.defaultBatik.id
            }
        }
    }

    suspend fun saveBatikMotif(motif: BatikMotif) {
        context.dataStore.edit { it[Keys.BATIK_MOTIF] = motif.id }
    }

    suspend fun saveAdminRatePercent(ratePercent: Double) {
        context.dataStore.edit { it[Keys.ADMIN_RATE_PERCENT] = ratePercent }
    }

    suspend fun saveLoanFormulaConfig(config: LoanFormulaConfig) {
        context.dataStore.edit { it[Keys.LOAN_FORMULA_CONFIG_JSON] = config.toJsonString() }
    }

    suspend fun resetLoanFormulaConfig() {
        context.dataStore.edit { it.remove(Keys.LOAN_FORMULA_CONFIG_JSON) }
    }

    suspend fun saveAoProfile(
        name: String,
        phone: String,
        role: String = "ACCOUNT OFFICER",
        nip: String = "",
        branch: String = ""
    ) {
        context.dataStore.edit {
            it[Keys.AO_NAME] = name.trim()
            it[Keys.AO_PHONE] = phone.trim()
            it[Keys.AO_ROLE] = role.trim().ifEmpty { "ACCOUNT OFFICER" }
            it[Keys.AO_NIP] = nip.trim()
            it[Keys.AO_BRANCH] = branch.trim()
        }
    }

    suspend fun saveSignature(path: String, locked: Boolean) {
        context.dataStore.edit {
            it[Keys.AO_SIG_PATH] = path
            it[Keys.AO_SIG_LOCKED] = locked
        }
    }

    suspend fun setSignatureLocked(locked: Boolean) {
        context.dataStore.edit { it[Keys.AO_SIG_LOCKED] = locked }
    }

    suspend fun saveAoSignatureSizeLevel(level: Int) {
        context.dataStore.edit {
            it[Keys.AO_SIG_SIZE_LEVEL] = SignatureSizeHelper.clamp(level)
        }
    }

    /**
     * Registers a local AO account using PBKDF2-HMAC-SHA256 and returns the one-time
     * 32-hex-character recovery code to be shown on the recovery card.
     */
    suspend fun registerAccount(username: String, password: String): Result<String> {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Isi username dan password."))
        }
        val current = context.dataStore.data.first()
        if (!current[Keys.AUTH_USER].isNullOrBlank()) {
            return Result.failure(IllegalStateException("Akun lokal sudah terdaftar. Gunakan login atau lupa password."))
        }
        val passSalt = randomSaltBase64()
        val passHash = hashPbkdf2(cleanUser, password, passSalt)
        val recoveryCode = randomHex(16)
        val recSalt = randomSaltBase64()
        val recHash = hashPbkdf2(cleanUser, recoveryCode, recSalt)

        context.dataStore.edit {
            it[Keys.AUTH_USER] = cleanUser
            it[Keys.AUTH_SALT] = passSalt
            it[Keys.AUTH_HASH] = passHash
            it[Keys.RECOVERY_SALT] = recSalt
            it[Keys.RECOVERY_HASH] = recHash
        }
        return Result.success(recoveryCode)
    }

    suspend fun verifyLogin(username: String, password: String): Result<Unit> {
        val cleanUser = username.trim()
        val prefs = context.dataStore.data.first()
        val storedUser = prefs[Keys.AUTH_USER].orEmpty()
        val storedHash = prefs[Keys.AUTH_HASH].orEmpty()
        val storedSalt = prefs[Keys.AUTH_SALT].orEmpty()
        if (storedUser.isBlank() || storedHash.isBlank()) {
            return Result.failure(IllegalStateException("Belum ada akun lokal. Silakan daftar akun AO."))
        }
        val matched = cleanUser == storedUser && verifySecret(cleanUser, password, storedSalt, storedHash)
        return if (matched) {
            // Silently upgrade legacy SHA-256 hash to PBKDF2 on successful sign-in
            if (!storedHash.startsWith(PBKDF2_PREFIX)) {
                val upgradedSalt = randomSaltBase64()
                val upgradedHash = hashPbkdf2(cleanUser, password, upgradedSalt)
                context.dataStore.edit {
                    it[Keys.AUTH_SALT] = upgradedSalt
                    it[Keys.AUTH_HASH] = upgradedHash
                }
            }
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Username atau password salah."))
        }
    }

    suspend fun resetPasswordWithRecovery(
        username: String,
        recoveryCode: String,
        newPassword: String
    ): Result<Unit> {
        val cleanUser = username.trim()
        val cleanCode = recoveryCode.trim().lowercase()
        if (newPassword.isEmpty()) {
            return Result.failure(IllegalArgumentException("Isi password baru."))
        }
        val prefs = context.dataStore.data.first()
        val storedUser = prefs[Keys.AUTH_USER].orEmpty()
        val recHash = prefs[Keys.RECOVERY_HASH].orEmpty()
        val recSalt = prefs[Keys.RECOVERY_SALT].orEmpty()
        if (storedUser.isBlank() || cleanUser != storedUser || recHash.isBlank()) {
            return Result.failure(IllegalArgumentException("Kode pemulihan tidak sesuai. Password gagal diubah."))
        }
        if (!verifySecret(cleanUser, cleanCode, recSalt, recHash)) {
            return Result.failure(IllegalArgumentException("Kode pemulihan tidak sesuai. Password gagal diubah."))
        }
        val newSalt = randomSaltBase64()
        val newHash = hashPbkdf2(cleanUser, newPassword, newSalt)
        context.dataStore.edit {
            it[Keys.AUTH_SALT] = newSalt
            it[Keys.AUTH_HASH] = newHash
        }
        return Result.success(Unit)
    }

    private fun randomSaltBase64(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun randomHex(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private suspend fun verifySecret(user: String, secret: String, saltBase64: String, storedHash: String): Boolean =
        withContext(Dispatchers.Default) {
            when {
                storedHash.startsWith(PBKDF2_SHA256_PREFIX) || storedHash.startsWith(PBKDF2_SHA1_PREFIX) -> {
                    val isSha256 = storedHash.startsWith(PBKDF2_SHA256_PREFIX)
                    val parts = storedHash.split("$")
                    if (parts.size != 3) return@withContext false
                    val iterations = parts[1].toIntOrNull() ?: return@withContext false
                    val expectedHex = parts[2]
                    val algo = if (isSha256) ALGO_SHA256 else ALGO_SHA1
                    val computedHex = derivePbkdf2Hex(algo, user, secret, saltBase64, iterations)
                    computedHex.isNotEmpty() && constantTimeEquals(computedHex, expectedHex)
                }
                else -> constantTimeEquals(hashLegacySha256(user, secret, saltBase64), storedHash)
            }
        }

    private suspend fun hashPbkdf2(user: String, secret: String, saltBase64: String): String =
        withContext(Dispatchers.Default) {
            val useSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            val algo = if (useSha256) ALGO_SHA256 else ALGO_SHA1
            val prefix = if (useSha256) PBKDF2_SHA256_PREFIX else PBKDF2_SHA1_PREFIX
            val hex = derivePbkdf2Hex(algo, user, secret, saltBase64, PBKDF2_ITERATIONS)
            "$prefix$PBKDF2_ITERATIONS$$hex"
        }

    private fun derivePbkdf2Hex(
        algorithm: String,
        user: String,
        secret: String,
        saltBase64: String,
        iterations: Int
    ): String {
        val saltBytes = try {
            Base64.decode(saltBase64, Base64.NO_WRAP)
        } catch (_: Exception) {
            return ""
        }
        val combined = "$user\u0000$secret".toCharArray()
        val spec = PBEKeySpec(combined, saltBytes, iterations, PBKDF2_KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
            combined.fill('\u0000')
        }
    }

    private fun hashLegacySha256(user: String, secret: String, saltBase64: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val payload = "$saltBase64|$user\u0000$secret".toByteArray(Charsets.UTF_8)
        return md.digest(payload).joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val ba = a.toByteArray(Charsets.UTF_8)
        val bb = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }

    companion object {
        private const val PBKDF2_PREFIX = "pbkdf2"
        private const val PBKDF2_SHA256_PREFIX = "pbkdf2$"
        private const val PBKDF2_SHA1_PREFIX = "pbkdf2s1$"
        private const val ALGO_SHA256 = "PBKDF2WithHmacSHA256"
        private const val ALGO_SHA1 = "PBKDF2WithHmacSHA1"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 256
    }
}
