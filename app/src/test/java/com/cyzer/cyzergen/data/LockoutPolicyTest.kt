package com.cyzer.cyzergen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockoutPolicyTest {

    private class FakeStore : LockoutStore {
        override var failedAttempts = 0
        override var wallDeadlineMs = 0L
        override var elapsedDeadlineMs = 0L
        override var bootCount = 0
    }

    private class FakeClock(var wall: Long = 1_000_000L, var elapsed: Long = 5_000L, var boot: Int = 7) : LockoutClock {
        override fun wallMs() = wall
        override fun elapsedMs() = elapsed
        override fun bootCount() = boot
    }

    private fun policy(store: FakeStore = FakeStore(), clock: FakeClock = FakeClock()) = LockoutPolicy(store, clock)

    @Test
    fun fourWrongPinsStayFree() {
        val p = policy()
        repeat(4) { assertEquals(0L, p.recordFailure()) }
        assertFalse(p.isLockedOut())
    }

    @Test
    fun fifthWrongPinStartsAThirtySecondLockout() {
        val p = policy()
        repeat(4) { p.recordFailure() }
        assertEquals(30_000L, p.recordFailure())
        assertTrue(p.isLockedOut())
        assertEquals(30_000L, p.remainingMillis())
    }

    @Test
    fun lockoutDoublesAndIsCapped() {
        assertEquals(30_000L, LockoutPolicy.delayForAttempts(5))
        assertEquals(60_000L, LockoutPolicy.delayForAttempts(6))
        assertEquals(120_000L, LockoutPolicy.delayForAttempts(7))
        assertEquals(LockoutPolicy.MAX_DELAY_MS, LockoutPolicy.delayForAttempts(40))
    }

    @Test
    fun counterAndDeadlineSurviveARestart() {
        val store = FakeStore()
        val clock = FakeClock()
        val first = LockoutPolicy(store, clock)
        repeat(5) { first.recordFailure() }

        // A new policy over the same store models a fresh process after the app is restarted.
        val restarted = LockoutPolicy(store, clock)
        assertEquals(5, restarted.failedAttempts)
        assertTrue(restarted.isLockedOut())
    }

    @Test
    fun lockoutExpiresWithMonotonicTime() {
        val clock = FakeClock()
        val p = policy(clock = clock)
        repeat(5) { p.recordFailure() }
        clock.elapsed += 29_000L
        assertEquals(1_000L, p.remainingMillis())
        clock.elapsed += 1_000L
        assertFalse(p.isLockedOut())
    }

    @Test
    fun movingTheWallClockForwardDoesNotShortenTheWait() {
        val clock = FakeClock()
        val p = policy(clock = clock)
        repeat(5) { p.recordFailure() }
        clock.wall += 24 * 60 * 60 * 1000L
        assertTrue(p.isLockedOut())
        assertEquals(30_000L, p.remainingMillis())
    }

    @Test
    fun afterARebootTheWallClockDecidesAndIsCapped() {
        val store = FakeStore()
        val clock = FakeClock()
        val p = LockoutPolicy(store, clock)
        repeat(5) { p.recordFailure() }
        clock.boot = 8
        clock.elapsed = 100L
        clock.wall += 10_000L
        assertEquals(20_000L, p.remainingMillis())

        // Rolling the clock far back cannot extend the wait past the policy maximum.
        clock.wall -= 365L * 24 * 60 * 60 * 1000L
        assertEquals(LockoutPolicy.MAX_DELAY_MS, p.remainingMillis())
    }

    @Test
    fun successClearsEverything() {
        val store = FakeStore()
        val p = LockoutPolicy(store, FakeClock())
        repeat(6) { p.recordFailure() }
        p.recordSuccess()
        assertEquals(0, store.failedAttempts)
        assertFalse(p.isLockedOut())
    }
}
