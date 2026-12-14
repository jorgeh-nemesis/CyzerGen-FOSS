package com.cyzer.cyzergen.ui.screens

enum class CharacterSet { LOWER, UPPER, DIGITS, SYMBOLS }

/** Quick one-tap configurations shown as chips above the character sets. */
enum class Preset { NIST_STRONG, MEMORABLE, PIN_ONLY, URL_SAFE }

/**
 * Immutable snapshot rendered by the generator screen.
 */
data class GeneratorUiState(
    val isPassphraseMode: Boolean = false,
    val lowerCaseEnabled: Boolean = true,
    val upperCaseEnabled: Boolean = true,
    val digitsEnabled: Boolean = true,
    val symbolsEnabled: Boolean = false,
    val excludeSimilar: Boolean = true,
    val passwordLength: Int = 16,
    val wordCount: Int = 5,
    val capitalizeWords: Boolean = false,
    val generatedPassword: String = "",
    val charsetSize: Int = 0,
    val entropy: Double = 0.0,
    val history: List<String> = emptyList(),
    /** Entropy the current options would produce, updated live as options change. */
    val previewEntropy: Double = 0.0,
    /** URL-safe symbol pool is used instead of the full symbol pool when active. */
    val useUrlSafeSymbols: Boolean = false
) {
    val enabledCharacterSetCount: Int
        get() = listOf(lowerCaseEnabled, upperCaseEnabled, digitsEnabled, symbolsEnabled).count { it }
}

/**
 * All mutations the generator screen can request. The ViewModel is the only
 * place that turns these events into new [GeneratorUiState] instances.
 */
sealed interface GeneratorEvent {
    data class SetMode(val passphrase: Boolean) : GeneratorEvent
    data class SetCharacterSet(val set: CharacterSet, val enabled: Boolean) : GeneratorEvent
    data class SetExcludeSimilar(val enabled: Boolean) : GeneratorEvent
    data class SetPasswordLength(val length: Int) : GeneratorEvent
    data class SetWordCount(val count: Int) : GeneratorEvent
    data class SetCapitalizeWords(val enabled: Boolean) : GeneratorEvent
    data class ApplyPreset(val preset: Preset) : GeneratorEvent
    data object Generate : GeneratorEvent
    data object ClearHistory : GeneratorEvent
}
