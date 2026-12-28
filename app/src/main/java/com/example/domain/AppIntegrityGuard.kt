package com.example.domain

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest
import java.util.jar.JarFile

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
        return getInstalledSigningSha256s(context).firstOrNull().orEmpty()
    }

    /**
     * Returns all SHA-256 hex digests (uppercase, no colons) of the currently installed app's
     * signing certificates across API 28+ signingInfo and legacy signatures fallbacks.
     */
    private fun getInstalledSigningSha256s(context: Context): Set<String> {
        val pm = context.packageManager
        val out = linkedSetOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val info = getPackageInfoCompat(pm, context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                out.addAll(extractAllCertSha256s(info))
            } catch (_: Exception) {
                // Fall through to legacy GET_SIGNATURES
            }
        }
        if (out.isEmpty()) {
            try {
                @Suppress("DEPRECATION")
                val info = getPackageInfoCompat(pm, context.packageName, PackageManager.GET_SIGNATURES)
                out.addAll(extractAllCertSha256s(info))
            } catch (_: Exception) {
                // Ignore
            }
        }
        return out
    }

    /**
     * Returns all SHA-256 hex digests extracted from a downloaded APK file using multiple
     * Android APIs (GET_SIGNING_CERTIFICATES, GET_SIGNATURES, and verified JAR v1 certs)
     * to work around OEM bugs in PackageManager.getPackageArchiveInfo.
     */
    private fun getArchiveSigningSha256s(pm: PackageManager, apkFile: File): Set<String> {
        val out = linkedSetOf<String>()
        val path = apkFile.absolutePath

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val info = getPackageArchiveInfoCompat(pm, path, PackageManager.GET_SIGNING_CERTIFICATES)
                if (info != null) out.addAll(extractAllCertSha256s(info))
            } catch (_: Exception) {
                // Fall through
            }
        }
        if (out.isEmpty()) {
            try {
                @Suppress("DEPRECATION")
                val info = getPackageArchiveInfoCompat(pm, path, PackageManager.GET_SIGNATURES)
                if (info != null) out.addAll(extractAllCertSha256s(info))
            } catch (_: Exception) {
                // Fall through
            }
        }
        if (out.isEmpty()) {
            out.addAll(extractJarCertSha256s(apkFile))
        }
        return out
    }

    /**
     * Validates that a downloaded update APK matches our exact package name and signing certificate
     * (against both the currently installed app and optional metadata hash from version.json).
     */
    fun verifyUpdateApkAuthenticity(
        context: Context,
        apkFile: File,
        expectedManifestSigningSha256: String = "",
        fileSha256Verified: Boolean = false
    ): Result<Unit> {
        return try {
            val pm = context.packageManager
            val archiveInfo: PackageInfo? = getPackageArchiveInfoCompat(pm, apkFile.absolutePath, 0)
            if (archiveInfo == null) {
                return Result.failure(SecurityException("Paket APK pembaruan tidak dapat dibaca."))
            }
            if (archiveInfo.packageName != context.packageName) {
                return Result.failure(SecurityException("ID paket APK pembaruan tidak sesuai."))
            }

            val installedCerts = getInstalledSigningSha256s(context)
            val apkCerts = getArchiveSigningSha256s(pm, apkFile)
            val cleanMetaCert = expectedManifestSigningSha256.replace(":", "").trim().uppercase()

            if (installedCerts.isEmpty()) {
                return Result.failure(SecurityException("Tanda tangan aplikasi terpasang tidak dapat dibaca."))
            }

            if (apkCerts.isEmpty()) {
                // Workaround for OEM ROMs where getPackageArchiveInfo strips v2/v3 signingInfo:
                // only proceed if the full-file SHA-256 already matched AND the release manifest
                // signing cert matches the installed app; Android PackageInstaller still enforces
                // cryptographic signature matching before installing the update.
                val manifestMatchesInstalled =
                    cleanMetaCert.length == 64 && installedCerts.any { constantTimeEqualsHex(it, cleanMetaCert) }
                return when {
                    fileSha256Verified && manifestMatchesInstalled -> Result.success(Unit)
                    !fileSha256Verified -> Result.failure(
                        SecurityException("Tanda tangan APK tidak terbaca & hash rilis tidak tersedia. Silakan unduh dari browser.")
                    )
                    cleanMetaCert.length != 64 -> Result.failure(
                        SecurityException("Sertifikat rilis pada version.json tidak tersedia. Silakan unduh dari browser.")
                    )
                    else -> Result.failure(
                        SecurityException("Sertifikat rilis berbeda dari aplikasi terpasang.")
                    )
                }
            }

            val matchesInstalled = apkCerts.any { apkCert ->
                installedCerts.any { instCert -> constantTimeEqualsHex(apkCert, instCert) }
            }
            if (!matchesInstalled) {
                return Result.failure(
                    SecurityException("Tanda tangan APK berbeda dari aplikasi terpasang. Pembaruan dibatalkan demi keamanan.")
                )
            }

            if (cleanMetaCert.length == 64 && apkCerts.none { constantTimeEqualsHex(it, cleanMetaCert) }) {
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
        return getInstalledSigningSha256s(context).isEmpty()
    }

    private fun getPackageInfoCompat(pm: PackageManager, packageName: String, flags: Int): PackageInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, flags)
        }
    }

    private fun getPackageArchiveInfoCompat(pm: PackageManager, archivePath: String, flags: Int): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(archivePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(archivePath, flags)
        }
    }

    private fun extractAllCertSha256s(pkgInfo: PackageInfo): Set<String> {
        val out = linkedSetOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            if (signingInfo != null) {
                signingInfo.apkContentsSigners?.forEach { sig ->
                    sha256Hex(sig.toByteArray())?.let { out.add(it) }
                }
                signingInfo.signingCertificateHistory?.forEach { sig ->
                    sha256Hex(sig.toByteArray())?.let { out.add(it) }
                }
            }
        }
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.forEach { sig ->
            sha256Hex(sig.toByteArray())?.let { out.add(it) }
        }
        return out
    }

    private fun extractJarCertSha256s(apkFile: File): Set<String> {
        val out = linkedSetOf<String>()
        return try {
            JarFile(apkFile, true).use { jar ->
                val entry = jar.getJarEntry("AndroidManifest.xml") ?: return out
                jar.getInputStream(entry).use { input ->
                    val buf = ByteArray(8 * 1024)
                    while (input.read(buf) != -1) {
                        // Reading to EOF triggers JAR signature verification
                    }
                }
                entry.certificates?.forEach { cert ->
                    sha256Hex(cert.encoded)?.let { out.add(it) }
                }
            }
            out
        } catch (_: Exception) {
            out
        }
    }

    private fun sha256Hex(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02X".format(it) }
    }

    private fun constantTimeEqualsHex(a: String, b: String): Boolean {
        val ba = a.uppercase().toByteArray(Charsets.UTF_8)
        val bb = b.uppercase().toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }
}
