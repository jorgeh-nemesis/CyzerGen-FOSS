package com.cyzer.cyzergen.domain

import org.junit.Test
import org.junit.Assert.*

class EntropyCalculatorTest {

    @Test
    fun testVeryStrongTier() {
        val entropy = 85.0
        assertEquals(EntropyCalculator.Strength.VERY_STRONG, EntropyCalculator.getStrength(entropy))
    }

    @Test
    fun testKnownValues() {
        // 16 chars from pool of 95 -> 16 * log2(95) ~= 16 * 6.5698 ~= 105.1
        val entropy = EntropyCalculator.calculateBits("a".repeat(16), 95)
        assertTrue(entropy >= 104.0)
    }

    @Test
    fun testEmptyPassword() {
        assertEquals(0.0, EntropyCalculator.calculateBits("", 95), 0.0)
    }
}
