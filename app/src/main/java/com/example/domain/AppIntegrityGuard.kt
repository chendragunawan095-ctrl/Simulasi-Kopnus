package com.example.domain

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

/**
 * Verifies APK signing certificate integrity both at runtime (anti-tamper check for release builds)
 * and before launching an in-app update APK so re-signed or masquerading APKs are rejected.
 */
object AppIntegrityGuard {

    /**
     * Returns the SHA-256 hex digest (uppercase, no colons) of the currently installed app's
     * signing certificate, or empty string if unavailable.
     */
    fun getInstalledSigningSha256(context: Context): String {
        return try {
            val pm = context.packageManager
            val pkgInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
            extractPrimaryCertSha256(pkgInfo)
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Validates that a downloaded update APK matches our exact package name and signing certificate
     * (against both the currently installed app and optional metadata hash from version.json).
     */
    fun verifyUpdateApkAuthenticity(
        context: Context,
        apkFile: File,
        expectedManifestSigningSha256: String = ""
    ): Result<Unit> {
        return try {
            val pm = context.packageManager
            val archiveInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
            }
            if (archiveInfo == null) {
                return Result.failure(SecurityException("Paket APK pembaruan tidak dapat dibaca."))
            }
            if (archiveInfo.packageName != context.packageName) {
                return Result.failure(SecurityException("ID paket APK pembaruan tidak sesuai."))
            }

            val apkCert = extractPrimaryCertSha256(archiveInfo)
            val installedCert = getInstalledSigningSha256(context)
            if (apkCert.isEmpty() || installedCert.isEmpty()) {
                return Result.failure(SecurityException("Tanda tangan digital APK tidak dapat diverifikasi."))
            }
            if (!constantTimeEqualsHex(apkCert, installedCert)) {
                return Result.failure(SecurityException("Tanda tangan APK berbeda dari aplikasi terpasang. Pembaruan dibatalkan demi keamanan."))
            }

            val cleanMetaCert = expectedManifestSigningSha256.replace(":", "").trim().uppercase()
            if (cleanMetaCert.length == 64 && !constantTimeEqualsHex(apkCert, cleanMetaCert)) {
                return Result.failure(SecurityException("Sertifikat APK tidak cocok dengan data rilis resmi."))
            }
            Result.success(Unit)
        } catch (se: SecurityException) {
            Result.failure(se)
        } catch (_: Exception) {
            Result.failure(SecurityException("Verifikasi keaslian APK gagal."))
        }
    }

    /**
     * Checks for obvious release tampering (a non-debug build repackaged with FLAG_DEBUGGABLE
     * or missing a valid signing certificate). Never blocks legitimate debug builds.
     */
    fun isReleaseEnvironmentTampered(context: Context): Boolean {
        if (BuildConfig.DEBUG) return false
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable) return true
        val cert = getInstalledSigningSha256(context)
        return cert.isEmpty()
    }

    private fun extractPrimaryCertSha256(pkgInfo: PackageInfo): String {
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo ?: return ""
            val sigs = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            sigs?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null || certBytes.isEmpty()) return ""
        return MessageDigest.getInstance("SHA-256")
            .digest(certBytes)
            .joinToString("") { "%02X".format(it) }
    }

    private fun constantTimeEqualsHex(a: String, b: String): Boolean {
        val ba = a.uppercase().toByteArray(Charsets.UTF_8)
        val bb = b.uppercase().toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }
}
