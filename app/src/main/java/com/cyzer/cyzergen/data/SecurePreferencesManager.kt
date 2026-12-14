package com.cyzer.cyzergen.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.mindrot.jbcrypt.BCrypt

class SecurePreferencesManager(val context: Context) {
    // Keystore-backed storage can fail after a restore or key invalidation.
    // Keep the app usable instead of crashing on launch; callers treat a null
    // store as "PIN unavailable" and fail closed.
    private val prefs: SharedPreferences? = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "cyzergen_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        null
    }

    fun savePinHash(pin: String): Boolean {
        val securePrefs = prefs ?: return false
        return try {
            securePrefs.edit()
                .putString("pin_hash", BCrypt.hashpw(pin, BCrypt.gensalt(12)))
                .commit()
        } catch (e: Exception) {
            false
        }
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs?.getString("pin_hash", null) ?: return false
        return try {
            BCrypt.checkpw(pin, stored)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun hasPin(): Boolean = prefs?.getString("pin_hash", null) != null

    fun clearPin(): Boolean {
        val securePrefs = prefs ?: return false
        return try {
            securePrefs.edit().remove("pin_hash").commit()
        } catch (e: Exception) {
            false
        }
    }
}
