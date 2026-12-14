package com.cyzer.cyzergen.domain

/**
 * Shared character pools and pool-size math. Extracted from
 * [PasswordGenerator] so the ViewModel can compute a *preview* entropy from the
 * current options without actually generating a password.
 */
object CharacterPools {
    const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val DIGITS = "0123456789"
    const val SYMBOLS = "!@#$%^&*()_+-=[]{}|;:,.<>?"
    const val URL_SAFE_SYMBOLS = "-._~"

    /** Characters removed when "exclude similar" is on. */
    const val SIMILAR = "il1Lo0O"

    /**
     * Size of the combined character pool for the given option set.
     * This is the denominator for entropy: bits = length * log2(poolSize).
     */
    fun poolSize(
        useLower: Boolean,
        useUpper: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeSimilar: Boolean,
        symbolsPool: String = SYMBOLS
    ): Int {
        var pool = ""
        if (useLower) pool += LOWER
        if (useUpper) pool += UPPER
        if (useDigits) pool += DIGITS
        if (useSymbols) pool += symbolsPool
        if (excludeSimilar) pool = pool.filter { it !in SIMILAR }
        return pool.length
    }

    /** The pool as a string, after applying the exclude-similar filter. */
    fun poolString(
        useLower: Boolean,
        useUpper: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeSimilar: Boolean,
        symbolsPool: String = SYMBOLS
    ): String {
        var pool = ""
        if (useLower) pool += LOWER
        if (useUpper) pool += UPPER
        if (useDigits) pool += DIGITS
        if (useSymbols) pool += symbolsPool
        if (excludeSimilar) pool = pool.filter { it !in SIMILAR }
        return pool
    }

    /** Cleaned single-class pools used to guarantee one char from each enabled class. */
    fun cleanClassPool(raw: String, excludeSimilar: Boolean): String =
        if (excludeSimilar) raw.filter { it !in SIMILAR } else raw
}
