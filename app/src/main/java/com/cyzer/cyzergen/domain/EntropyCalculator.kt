package com.cyzer.cyzergen.domain

import kotlin.math.log2

object EntropyCalculator {
    fun calculateBits(password: String, charSetSize: Int): Double {
        if (password.isEmpty() || charSetSize <= 0) return 0.0
        return password.length * log2(charSetSize.toDouble())
    }

    enum class Strength { WEAK, FAIR, STRONG, VERY_STRONG }

    fun getStrength(entropy: Double): Strength = when {
        entropy < 40 -> Strength.WEAK
        entropy < 60 -> Strength.FAIR
        entropy < 80 -> Strength.STRONG
        else -> Strength.VERY_STRONG
    }
}
