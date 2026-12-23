package com.cyzer.cyzergen.data

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.biometric.BiometricManager
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Owns the Android Keystore key that gates biometric unlock.
 *
 * The AES key requires user authentication for every use and is invalidated when a new
 * fingerprint is enrolled. Unlocking is only accepted after the system [androidx.biometric.BiometricPrompt]
 * has authenticated the user *with a CryptoObject wrapping a cipher from this key* and that
 * authenticated cipher has completed an operation ([confirmAuthenticated]); the Keystore refuses
 * the operation otherwise, so the prompt cannot be skipped by a modified UI flag.
 */
class BiometricKeyManager(private val context: Context) {

    private val tag = "BiometricKeyManager"

    /** True if strong biometric hardware is present and a fingerprint/face is enrolled. */
    fun canAuthenticate(): Boolean =
        BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    /** True if the Keystore key exists. It disappears once Android invalidates it. */
    fun isKeyAvailable(): Boolean = try {
        loadKeyStore().containsAlias(KEY_ALIAS)
    } catch (e: Exception) {
        Log.e(tag, "Failed to check key availability", e)
        false
    }

    /**
     * Replaces any existing key with a fresh authentication-bound key.
     * Returns false when the key cannot be created (for example no enrolled biometric).
     */
    fun createKey(): Boolean {
        return try {
            if (!canAuthenticate()) return false
            deleteKey()
            val builder = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
            }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(builder.build())
            generator.generateKey()
            true
        } catch (e: Exception) {
            Log.e(tag, "Failed to create biometric key", e)
            runCatching { deleteKey() }
            false
        }
    }

    /**
     * Returns a cipher initialised with the biometric key, ready to be wrapped in a
     * [androidx.biometric.BiometricPrompt.CryptoObject]. Returns null if the key is missing or was
     * invalidated; an invalidated key is deleted so callers fall back to the PIN.
     */
    fun createAuthCipher(): Cipher? {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, loadKey() ?: return null)
            cipher
        } catch (e: KeyPermanentlyInvalidatedException) {
            Log.w(tag, "Biometric key invalidated by a new enrollment")
            deleteKey()
            null
        } catch (e: Exception) {
            Log.e(tag, "Failed to initialise biometric cipher", e)
            null
        }
    }

    /**
     * Completes an operation on the cipher returned by the authenticated prompt. The Keystore only
     * allows this after a successful biometric authentication, so success proves it happened.
     */
    fun confirmAuthenticated(cipher: Cipher?): Boolean {
        if (cipher == null) return false
        return try {
            cipher.doFinal(ByteArray(1))
            true
        } catch (e: Exception) {
            Log.w(tag, "Authenticated cipher rejected")
            false
        }
    }

    fun deleteKey() {
        try {
            val keyStore = loadKeyStore()
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
            // The v1.0.0 key was not bound to user authentication; remove it if still present.
            if (keyStore.containsAlias(LEGACY_KEY_ALIAS)) keyStore.deleteEntry(LEGACY_KEY_ALIAS)
        } catch (e: Exception) {
            Log.e(tag, "Failed to delete biometric key", e)
        }
    }

    private fun loadKey(): SecretKey? =
        (loadKeyStore().getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey

    private fun loadKeyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "cyzergen_biometric_key_v2"
        const val LEGACY_KEY_ALIAS = "cyzergen_biometric_key"
    }
}
