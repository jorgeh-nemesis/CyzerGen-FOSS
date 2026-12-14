package com.cyzer.cyzergen

import com.cyzer.cyzergen.domain.PasswordGenerator
import com.cyzer.cyzergen.domain.EntropyCalculator
import org.junit.Test
import org.junit.Assert.*

class CyzerGenSecurityTest {

    @Test
    fun passwordGenerator_respectsExclusionRules() {
        val generator = PasswordGenerator()
        val similarChars = listOf('i', 'l', '1', 'L', 'o', '0', 'O')
        val result = generator.generate(
            length = 100,
            useLower = true,
            useUpper = true,
            useDigits = true,
            useSymbols = true,
            excludeSimilar = true
        )
        for (char in result.password) {
            assertFalse("Generated password contains excluded similar character: $char", similarChars.contains(char))
        }
    }

    @Test
    fun entropyCalculator_returnsMathematicalExpectedValues() {
        val entropy = EntropyCalculator.calculateBits("abcdefghijklmnop", 26)
        assertEquals(75.2, entropy, 0.5)
        val strength = EntropyCalculator.getStrength(entropy)
        assertEquals(EntropyCalculator.Strength.STRONG, strength)
    }
}
