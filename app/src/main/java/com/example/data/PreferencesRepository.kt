package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AoProfile
import com.example.domain.DEFAULT_ADMIN_RATE_PERCENT
import com.example.domain.LocalAccountInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore by preferencesDataStore(name = "kopnuspos_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ADMIN_RATE_PERCENT = doublePreferencesKey("admin_rate_percent")
        val AO_NAME = stringPreferencesKey("ao_name")
        val AO_PHONE = stringPreferencesKey("ao_phone")
        val AO_SIG_PATH = stringPreferencesKey("ao_sig_path")
        val AO_SIG_LOCKED = booleanPreferencesKey("ao_sig_locked")
        val AUTH_USER = stringPreferencesKey("auth_user")
        val AUTH_HASH = stringPreferencesKey("auth_hash")
        val AUTH_SALT = stringPreferencesKey("auth_salt")
        val RECOVERY_HASH = stringPreferencesKey("recovery_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.DARK_MODE] ?: false }

    val adminRatePercentFlow: Flow<Double> = context.dataStore.data.map {
        it[Keys.ADMIN_RATE_PERCENT] ?: DEFAULT_ADMIN_RATE_PERCENT
    }

    val aoProfileFlow: Flow<AoProfile> = context.dataStore.data.map { prefs ->
        AoProfile(
            name = prefs[Keys.AO_NAME] ?: "",
            phone = prefs[Keys.AO_PHONE] ?: "",
            signaturePath = prefs[Keys.AO_SIG_PATH] ?: "",
            signatureLocked = prefs[Keys.AO_SIG_LOCKED] ?: false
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

    suspend fun saveAdminRatePercent(ratePercent: Double) {
        context.dataStore.edit { it[Keys.ADMIN_RATE_PERCENT] = ratePercent }
    }

    suspend fun saveAoProfile(name: String, phone: String) {
        context.dataStore.edit {
            it[Keys.AO_NAME] = name.trim()
            it[Keys.AO_PHONE] = phone.trim()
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

    /**
     * Registers a local AO account using salted SHA-256 and returns the one-time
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
        val passHash = hashSalted(cleanUser, password, passSalt)
        val recoveryCode = randomHex(16)
        val recSalt = randomSaltBase64()
        val recHash = hashSalted(cleanUser, recoveryCode, recSalt)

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
        val computed = hashSalted(cleanUser, password, storedSalt)
        return if (cleanUser == storedUser && constantTimeEquals(computed, storedHash)) {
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
        val computedRec = hashSalted(cleanUser, cleanCode, recSalt)
        if (!constantTimeEquals(computedRec, recHash)) {
            return Result.failure(IllegalArgumentException("Kode pemulihan tidak sesuai. Password gagal diubah."))
        }
        val newSalt = randomSaltBase64()
        val newHash = hashSalted(cleanUser, newPassword, newSalt)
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

    private fun hashSalted(user: String, secret: String, saltBase64: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val payload = "$saltBase64|$user\u0000$secret".toByteArray(Charsets.UTF_8)
        return md.digest(payload).joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val ba = a.toByteArray(Charsets.UTF_8)
        val bb = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }
}
