package com.cyzer.cyzergen.contract

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Versioned contract between Cyzer Gen and Cyzer Pass for generating a password.
 *
 * Cyzer Pass starts [ACTION_GENERATE_PASSWORD] on [CALLER_PACKAGE] for result; Cyzer Gen answers
 * with [EXTRA_GENERATED_PASSWORD] (plus [EXTRA_CONTRACT_VERSION]) on `RESULT_OK`, or with
 * [EXTRA_ERROR] on `RESULT_CANCELED`. Bump [CONTRACT_VERSION] for any incompatible change and
 * keep this file in sync with the copy in the Cyzer Pass repository.
 *
 * Only the Cyzer Pass package signed with the Cyzer suite certificate may call in. The caller is
 * checked before any generation happens and before any secret is returned.
 */
object GeneratePasswordContract {
    const val CONTRACT_VERSION = 1

    const val ACTION_GENERATE_PASSWORD = "com.cyzer.cyzergen.action.GENERATE_PASSWORD"
    const val EXTRA_CONTRACT_VERSION = "com.cyzer.cyzergen.extra.CONTRACT_VERSION"
    const val EXTRA_GENERATED_PASSWORD = "com.cyzer.cyzergen.extra.GENERATED_PASSWORD"
    const val EXTRA_ERROR = "com.cyzer.cyzergen.extra.ERROR"

    const val ERROR_NOT_AUTHORIZED = "not_authorized"
    const val ERROR_UNSUPPORTED_VERSION = "unsupported_version"

    /** Only this package, signed with the Cyzer suite certificate, may request a password. */
    const val CALLER_PACKAGE = "com.cyzer.cyzerpass"

    /** SHA-256 of the Cyzer suite signing certificate (lower-case hex, no separators). */
    const val SUITE_CERT_SHA256 = "57ad4c6e22752ed499cf37d5adff8f066f900868aeeeff943ba234875fb20a5c"

    fun isSupportedRequest(version: Int): Boolean = version == CONTRACT_VERSION

    /**
     * True only when [callerPackage] is exactly [CALLER_PACKAGE] and that package is currently
     * signed with the Cyzer suite certificate. Never trust the package name alone: anyone can
     * pick a label, but not the signing key.
     */
    fun isTrustedCaller(context: Context, callerPackage: String?): Boolean {
        if (callerPackage != CALLER_PACKAGE) return false
        val signerCertificates = runCatching {
            currentSignerCertificates(context.packageManager, callerPackage)
        }.getOrNull() ?: return false
        return signerCertificates.any(::matchesSuiteCertificate)
    }

    private fun currentSignerCertificates(
        packageManager: PackageManager,
        packageName: String
    ): List<ByteArray> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() }.orEmpty()
        }
    }
}

/** True when the DER-encoded certificate hashes to the pinned Cyzer suite certificate. */
internal fun matchesSuiteCertificate(certificateDer: ByteArray): Boolean =
    sha256Hex(certificateDer) == GeneratePasswordContract.SUITE_CERT_SHA256

internal fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    val hex = "0123456789abcdef"
    val out = StringBuilder(digest.size * 2)
    for (byte in digest) {
        val value = byte.toInt() and 0xFF
        out.append(hex[value ushr 4]).append(hex[value and 0x0F])
    }
    return out.toString()
}
