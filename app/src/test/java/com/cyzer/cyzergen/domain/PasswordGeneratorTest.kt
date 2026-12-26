package com.cyzer.cyzergen.domain

import org.junit.Test
import org.junit.Assert.*
import kotlin.math.log2

class PasswordGeneratorTest {
    private val generator = PasswordGenerator()

    @Test
    fun testCharacterClassGuarantee() {
        repeat(100) {
            val result = generator.generate(20, true, true, true, true, false)
            val pass = result.password
            assertTrue(pass.any { it in "abcdefghijklmnopqrstuvwxyz" })
            assertTrue(pass.any { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ" })
            assertTrue(pass.any { it in "0123456789" })
            assertTrue(pass.any { it in "!@#$%^&*()_+-=[]{}|;:,.<>?" })
        }
    }

    @Test
    fun testExcludeSimilar() {
        val similar = "il1Lo0O"
        val result = generator.generate(100, true, true, true, true, true)
        val pass = result.password
        assertTrue(pass.none { it in similar })
    }

    @Test
    fun testPassphraseMode() {
        val result = generator.generatePassphrase(5, "-", false)
        val words = result.password.split("-")
        assertEquals(5, words.size)
        assertTrue(result.precomputedEntropy!! > 0)
    }

    @Test
    fun testPassphraseStrengthThresholds() {
        // 3 words (~33 bits) is the rating Cyzer Pass mirrors for passphrases.
        val bitsPerWord = log2(2053.0)
        assertEquals(EntropyCalculator.Strength.WEAK, EntropyCalculator.getStrength(bitsPerWord * 3))
        assertEquals(EntropyCalculator.Strength.FAIR, EntropyCalculator.getStrength(bitsPerWord * 4))
        assertEquals(EntropyCalculator.Strength.STRONG, EntropyCalculator.getStrength(bitsPerWord * 6))
        assertEquals(EntropyCalculator.Strength.VERY_STRONG, EntropyCalculator.getStrength(bitsPerWord * 8))
    }

    @Test
    fun testPoolSize() {
        // Lower only: 26
        assertEquals(26, generator.generate(10, true, false, false, false, false).poolSize)
        // Lower + Digits: 26 + 10 = 36
        assertEquals(36, generator.generate(10, true, false, true, false, false).poolSize)
        // Similar characters are 7: i, l, 1, L, o, 0, O
        // All classes: 26+26+10+28 symbols? (wait, let's check PasswordGenerator pool)
        // lower=26, upper=26, digits=10, symbols=28 total=90
        // excludeSimilar:
        // lower: i, l (2)
        // upper: L, O (2)
        // digits: 1, 0 (2)
        // total similar = 6? wait, the string is "il1Lo0O" which is 7 chars.
        // i, l, 1, L, o, 0, O -> i, l, o are lower (3), L, O are upper (2), 1, 0 are digits (2).
        // 3+2+2 = 7. Correct.
    }
}
