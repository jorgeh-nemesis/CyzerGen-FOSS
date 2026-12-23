package com.cyzer.cyzergen.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Single source of truth for PIN verification and failed-attempt tracking.
 *
 * It is shared by the launch lock, the disable-lock dialog and the change-PIN
 * wizard so the lockout cannot be bypassed by switching screens. Verification
 * is serialized with a mutex, which also prevents rapid taps from racing the
 * attempt counter or running BCrypt twice. The counter and lockout deadline are
 * persisted (see [LockoutPolicy]), so restarting the app does not reset them.
 */
class AuthManager(
    private val securePrefs: SecurePreferencesManager,
    private val policy: LockoutPolicy = LockoutPolicy(securePrefs, AndroidLockoutClock(securePrefs.context))
) {
    private val verificationMutex = Mutex()
    private val _failedAttempts = MutableStateFlow(policy.failedAttempts)

    /** Persisted number of consecutive wrong PINs. Re-read [lockoutRemainingMillis] when it changes. */
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    /** Milliseconds until PIN entry is allowed again, or 0 when not locked out. */
    fun lockoutRemainingMillis(): Long = policy.remainingMillis()

    val isLockedOut: Boolean
        get() = policy.isLockedOut()

    suspend fun verify(pin: String): Boolean = withContext(Dispatchers.IO) {
        verificationMutex.withLock {
            if (policy.isLockedOut()) {
                return@withLock false
            }

            val valid = securePrefs.verifyPin(pin)
            if (valid) {
                policy.recordSuccess()
            } else {
                policy.recordFailure()
            }
            _failedAttempts.value = policy.failedAttempts
            valid
        }
    }

    /** A completed Keystore-bound biometric unlock is a valid credential and clears the lockout. */
    fun onBiometricUnlock() {
        policy.recordSuccess()
        _failedAttempts.value = policy.failedAttempts
    }
}
