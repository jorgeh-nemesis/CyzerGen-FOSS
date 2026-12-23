package com.cyzer.cyzergen.data

/** Persistence for the PIN attempt counter and lockout deadline. */
interface LockoutStore {
    var failedAttempts: Int
    var wallDeadlineMs: Long
    var elapsedDeadlineMs: Long
    var bootCount: Int
}

/** Time sources, injectable so the policy can be unit-tested without Android. */
interface LockoutClock {
    fun wallMs(): Long
    fun elapsedMs(): Long

    /** Number of boots since factory reset, or 0 when the platform does not report it. */
    fun bootCount(): Int
}

/**
 * Persisted exponential backoff for PIN attempts.
 *
 * A PIN may be wrong [ATTEMPTS_BEFORE_LOCKOUT] - 1 times for free; the [ATTEMPTS_BEFORE_LOCKOUT]th
 * failure starts a lockout of [BASE_DELAY_MS], and every failure after that doubles it, capped at
 * [MAX_DELAY_MS]. The counter and deadline live
 * in the store, so restarting the app does not reset them. Within one boot the deadline is
 * measured on the monotonic clock, so moving the wall clock forward does not shorten the wait;
 * across a reboot it falls back to the wall clock.
 */
class LockoutPolicy(
    private val store: LockoutStore,
    private val clock: LockoutClock
) {
    val failedAttempts: Int get() = store.failedAttempts

    fun remainingMillis(): Long {
        if (store.failedAttempts < ATTEMPTS_BEFORE_LOCKOUT) return 0L
        val sameBoot = store.bootCount != 0 && store.bootCount == clock.bootCount()
        val remaining = if (sameBoot) {
            store.elapsedDeadlineMs - clock.elapsedMs()
        } else {
            store.wallDeadlineMs - clock.wallMs()
        }
        // A rolled-back clock can never extend the wait beyond the policy maximum.
        return remaining.coerceIn(0L, MAX_DELAY_MS)
    }

    fun isLockedOut(): Boolean = remainingMillis() > 0L

    /** Records a wrong PIN and returns the lockout it triggered, in milliseconds (0 if none). */
    fun recordFailure(): Long {
        val attempts = store.failedAttempts + 1
        store.failedAttempts = attempts
        val delay = delayForAttempts(attempts)
        if (delay > 0L) {
            store.wallDeadlineMs = clock.wallMs() + delay
            store.elapsedDeadlineMs = clock.elapsedMs() + delay
            store.bootCount = clock.bootCount()
        }
        return delay
    }

    fun recordSuccess() {
        store.failedAttempts = 0
        store.wallDeadlineMs = 0L
        store.elapsedDeadlineMs = 0L
        store.bootCount = 0
    }

    companion object {
        const val ATTEMPTS_BEFORE_LOCKOUT = 5
        const val BASE_DELAY_MS = 30_000L
        const val MAX_DELAY_MS = 30 * 60_000L

        fun delayForAttempts(attempts: Int): Long {
            if (attempts < ATTEMPTS_BEFORE_LOCKOUT) return 0L
            val exponent = (attempts - ATTEMPTS_BEFORE_LOCKOUT).coerceAtMost(10)
            return (BASE_DELAY_MS shl exponent).coerceAtMost(MAX_DELAY_MS)
        }
    }
}
