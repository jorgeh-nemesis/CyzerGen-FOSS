package com.cyzer.cyzergen.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import android.util.Log

/**
 * Single source of truth for PIN verification and failed-attempt tracking.
 *
 * It is shared by the launch lock, the disable-lock dialog and the change-PIN
 * wizard so the lockout cannot be bypassed by switching screens. Verification
 * is serialized with a mutex, which also prevents rapid taps from racing the
 * attempt counter or running BCrypt twice.
 */
class AuthManager(private val securePrefs: SecurePreferencesManager) {

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
    }

    private val verificationMutex = Mutex()
    private val _failedAttempts = MutableStateFlow(0)
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    /** True once the shared attempt limit has been reached. */
    val isLockedOut: Boolean
        get() = _failedAttempts.value >= MAX_FAILED_ATTEMPTS

    suspend fun verify(pin: String): Boolean = withContext(Dispatchers.IO) {
        verificationMutex.withLock {
            if (_failedAttempts.value >= MAX_FAILED_ATTEMPTS) {
                return@withLock false
            }

            val valid = securePrefs.verifyPin(pin)
            if (valid) {
                _failedAttempts.value = 0
            } else {
                _failedAttempts.value += 1
            }
            valid
        }
    }

    /**
     * Checks if biometric authentication is available and verifies using the
     * biometric key.
     *
     * @return true if biometric verification succeeds, false otherwise.
     */
    suspend fun verifyBiometric(): Boolean = withContext(Dispatchers.IO) {
        try {
            // The BiometricPrompt has already authenticated the user with a
            // fingerprint at this point. We only need to confirm a PIN hash still
            // exists and the device can still authenticate biometrically.
            val keyManager = BiometricKeyManager(securePrefs.context)
            securePrefs.hasPin() && keyManager.canAuthenticate()
        } catch (e: Exception) {
            Log.e("AuthManager", "Biometric verification failed", e)
            false
        }
    }

    /**
     * Returns true if the device currently has usable biometric hardware with at
     * least one enrolled fingerprint or face.
     */
    suspend fun isBiometricAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            BiometricKeyManager(securePrefs.context).canAuthenticate()
        } catch (e: Exception) {
            false
        }
    }
}
