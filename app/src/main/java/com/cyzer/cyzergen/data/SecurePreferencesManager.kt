package com.cyzer.cyzergen.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.mindrot.jbcrypt.BCrypt

class SecurePreferencesManager(val context: Context) : LockoutStore {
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

    // Lockout state is persisted next to the PIN hash so a restart cannot reset it. When the
    // Keystore-backed store is unavailable the PIN cannot be verified at all, so the in-memory
    // fallback below only keeps the counters consistent for the current process.
    private var memAttempts = 0
    private var memWall = 0L
    private var memElapsed = 0L
    private var memBoot = 0

    override var failedAttempts: Int
        get() = prefs?.getInt(KEY_ATTEMPTS, 0) ?: memAttempts
        set(value) { memAttempts = value; prefs?.edit()?.putInt(KEY_ATTEMPTS, value)?.commit() }

    override var wallDeadlineMs: Long
        get() = prefs?.getLong(KEY_WALL, 0L) ?: memWall
        set(value) { memWall = value; prefs?.edit()?.putLong(KEY_WALL, value)?.commit() }

    override var elapsedDeadlineMs: Long
        get() = prefs?.getLong(KEY_ELAPSED, 0L) ?: memElapsed
        set(value) { memElapsed = value; prefs?.edit()?.putLong(KEY_ELAPSED, value)?.commit() }

    override var bootCount: Int
        get() = prefs?.getInt(KEY_BOOT, 0) ?: memBoot
        set(value) { memBoot = value; prefs?.edit()?.putInt(KEY_BOOT, value)?.commit() }

    private companion object {
        const val KEY_ATTEMPTS = "failed_attempts"
        const val KEY_WALL = "lockout_wall_deadline"
        const val KEY_ELAPSED = "lockout_elapsed_deadline"
        const val KEY_BOOT = "lockout_boot_count"
    }

    fun hasPin(): Boolean = prefs?.getString("pin_hash", null) != null

    fun clearPin(): Boolean {
        val securePrefs = prefs ?: return false
        return try {
            memAttempts = 0; memWall = 0L; memElapsed = 0L; memBoot = 0
            securePrefs.edit()
                .remove("pin_hash")
                .remove(KEY_ATTEMPTS).remove(KEY_WALL).remove(KEY_ELAPSED).remove(KEY_BOOT)
                .commit()
        } catch (e: Exception) {
            false
        }
    }
}
