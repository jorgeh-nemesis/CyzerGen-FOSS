package com.cyzer.cyzergen.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.biometric.BiometricManager
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Manages the Keystore-backed key that marks biometric unlock as enrolled.
 *
 * A hardware-backed AES key is created in Android Keystore when the user opts in.
 * The actual authentication gate is the system [androidx.biometric.BiometricPrompt];
 * the key's presence tells us that enrollment completed successfully and that the
 * feature should be offered on the lock screen.
 */
class BiometricKeyManager(private val context: Context) {

    private val biometricManager = BiometricManager.from(context)
    private val keyAlias = "cyzergen_biometric_key"
    private val tag = "BiometricKeyManager"

    /** Returns true if the device can perform biometric authentication. */
    fun canAuthenticate(): Boolean {
        return biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Returns true if biometric hardware is present and the key exists. */
    fun isKeyAvailable(): Boolean {
        return try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            keyStore.containsAlias(keyAlias)
        } catch (e: Exception) {
            Log.e(tag, "Failed to check key availability", e)
            false
        }
    }

    /**
     * Creates or retrieves the biometric key.
     * Returns the key's alias if successful, or null if creation fails.
     */
    suspend fun getOrCreateKey(): String? {
        return try {
            if (!canAuthenticate()) {
                Log.w(tag, "No strong biometric available")
                return null
            }

            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                Log.d(tag, "Key already exists")
                return keyAlias
            }

            Log.d(tag, "Creating new biometric key")
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
            )
            val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()

            keyGenerator.init(keyGenParameterSpec)
            keyGenerator.generateKey()

            Log.d(tag, "Biometric key created successfully")
            keyAlias
        } catch (e: Exception) {
            Log.e(tag, "Failed to create biometric key", e)
            null
        }
    }

    /**
     * Deletes the biometric key.
     */
    suspend fun deleteKey() {
        try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
                Log.d(tag, "Biometric key deleted successfully")
            } else {
                Log.d(tag, "Key not found to delete")
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to delete biometric key", e)
        }
    }

    /**
     * Returns the biometric secret key, or null if unavailable.
     */
    fun getSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        } catch (e: Exception) {
            Log.e(tag, "Failed to load secret key", e)
            null
        }
    }
}
