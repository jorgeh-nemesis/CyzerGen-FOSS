package com.cyzer.cyzergen.domain

import java.security.SecureRandom
import kotlin.math.log2

data class GenerationResult(val password: String, val poolSize: Int, val precomputedEntropy: Double? = null)

class PasswordGenerator {
    private val random = SecureRandom()

    fun generate(
        length: Int,
        useLower: Boolean,
        useUpper: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeSimilar: Boolean,
        symbolsPool: String = CharacterPools.SYMBOLS
    ): GenerationResult {
        val pool = CharacterPools.poolString(useLower, useUpper, useDigits, useSymbols, excludeSimilar, symbolsPool)
        if (pool.isEmpty()) return GenerationResult("", 0)

        // Guarantee at least one from each enabled class
        val guaranteed = mutableListOf<Char>()
        val cleanLower = if (useLower) CharacterPools.cleanClassPool(CharacterPools.LOWER, excludeSimilar) else ""
        val cleanUpper = if (useUpper) CharacterPools.cleanClassPool(CharacterPools.UPPER, excludeSimilar) else ""
        val cleanDigits = if (useDigits) CharacterPools.cleanClassPool(CharacterPools.DIGITS, excludeSimilar) else ""
        val cleanSymbols = if (useSymbols) symbolsPool else ""

        if (cleanLower.isNotEmpty()) guaranteed.add(cleanLower[random.nextInt(cleanLower.length)])
        if (cleanUpper.isNotEmpty()) guaranteed.add(cleanUpper[random.nextInt(cleanUpper.length)])
        if (cleanDigits.isNotEmpty()) guaranteed.add(cleanDigits[random.nextInt(cleanDigits.length)])
        if (cleanSymbols.isNotEmpty()) guaranteed.add(cleanSymbols[random.nextInt(cleanSymbols.length)])

        val remainingSize = (length - guaranteed.size).coerceAtLeast(0)
        val remaining = (1..remainingSize).map { pool[random.nextInt(pool.length)] }

        val combined = (guaranteed + remaining).toMutableList()
        combined.shuffle(random)

        val resultPassword = combined.take(length).joinToString("")
        return GenerationResult(resultPassword, pool.length)
    }

    fun generatePassphrase(
        wordCount: Int,
        separator: String = "-",
        capitalize: Boolean = false
    ): GenerationResult {
        val words = (1..wordCount).map {
            val word = WORD_LIST[random.nextInt(WORD_LIST.size)]
            if (capitalize) word.replaceFirstChar { it.uppercase() } else word
        }
        val passphrase = words.joinToString(separator)
        // Entropy: log2(WORD_LIST.size) bits per word
        val bitsPerWord = log2(WORD_LIST.size.toDouble())
        val entropyBits = (bitsPerWord * wordCount)
        return GenerationResult(passphrase, WORD_LIST.size, entropyBits)
    }
}
