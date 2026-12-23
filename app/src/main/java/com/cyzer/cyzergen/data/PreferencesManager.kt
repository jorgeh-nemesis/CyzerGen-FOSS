package com.cyzer.cyzergen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("cyzergen_settings")

class PreferencesManager(private val context: Context) {

    private val securePrefs = SecurePreferencesManager(context)

    /** Shared PIN verifier: used by the lock screen and every in-app auth prompt. */
    val authManager = AuthManager(securePrefs)

    companion object {
        val SECURITY_LOCK_ENABLED = booleanPreferencesKey("security_lock_enabled")
        val SELECTED_LOCALE = stringPreferencesKey("selected_locale")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BIOMETRIC_AUTH_ENABLED = booleanPreferencesKey("biometric_auth_enabled")
    }

    val isSecurityLockEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[SECURITY_LOCK_ENABLED] ?: false }

    val selectedLocale: Flow<String> = context.dataStore.data
        .map { prefs -> prefs[SELECTED_LOCALE] ?: "en" }

    val isBiometricEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[BIOMETRIC_ENABLED] ?: false }

    val isBiometricAuthEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[BIOMETRIC_AUTH_ENABLED] ?: false }

    suspend fun setSecurityLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SECURITY_LOCK_ENABLED] = enabled
            if (!enabled) prefs[BIOMETRIC_ENABLED] = false
        }
        if (!enabled) {
            withContext(Dispatchers.IO) {
                securePrefs.clearPin()
                BiometricKeyManager(context).deleteKey()
            }
        }
    }

    suspend fun setSelectedLocale(localeCode: String) {
        context.dataStore.edit { prefs -> prefs[SELECTED_LOCALE] = localeCode }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setBiometricAuthEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[BIOMETRIC_AUTH_ENABLED] = enabled
        }
    }

    suspend fun savePinHash(pin: String): Boolean = withContext(Dispatchers.IO) {
        securePrefs.savePinHash(pin)
    }

    suspend fun hasPinConfigured(): Boolean = withContext(Dispatchers.IO) {
        securePrefs.hasPin()
    }
}
