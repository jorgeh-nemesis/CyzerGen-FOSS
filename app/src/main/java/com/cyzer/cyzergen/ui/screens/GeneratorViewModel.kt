package com.cyzer.cyzergen.ui.screens

import androidx.lifecycle.ViewModel
import com.cyzer.cyzergen.domain.CharacterPools
import com.cyzer.cyzergen.domain.EntropyCalculator
import com.cyzer.cyzergen.domain.PasswordGenerator
import com.cyzer.cyzergen.domain.WORD_LIST
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.log2

class GeneratorViewModel : ViewModel() {
    private val passwordGenerator = PasswordGenerator()

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    init {
        recomputePreview()
        generate()
    }

    fun onEvent(event: GeneratorEvent) {
        when (event) {
            is GeneratorEvent.SetMode -> {
                _uiState.update { it.copy(isPassphraseMode = event.passphrase) }
                recomputePreview()
                generate()
            }
            is GeneratorEvent.SetCharacterSet -> toggleCharacterSet(event)
            is GeneratorEvent.SetExcludeSimilar -> {
                _uiState.update { it.copy(excludeSimilar = event.enabled) }
                recomputePreview()
                generate()
            }
            is GeneratorEvent.SetPasswordLength -> {
                _uiState.update { it.copy(passwordLength = event.length) }
                recomputePreview()
            }
            is GeneratorEvent.SetWordCount -> {
                _uiState.update { it.copy(wordCount = event.count) }
                recomputePreview()
            }
            is GeneratorEvent.SetCapitalizeWords -> {
                _uiState.update { it.copy(capitalizeWords = event.enabled) }
                recomputePreview()
                generate()
            }
            is GeneratorEvent.ApplyPreset -> applyPreset(event.preset)
            GeneratorEvent.Generate -> generate()
            GeneratorEvent.ClearHistory -> clearHistory()
        }
    }

    private fun toggleCharacterSet(event: GeneratorEvent.SetCharacterSet) {
        val state = _uiState.value
        val currentlyEnabled = when (event.set) {
            CharacterSet.LOWER -> state.lowerCaseEnabled
            CharacterSet.UPPER -> state.upperCaseEnabled
            CharacterSet.DIGITS -> state.digitsEnabled
            CharacterSet.SYMBOLS -> state.symbolsEnabled
        }

        // Never allow the last active character set to be turned off.
        if (currentlyEnabled && !event.enabled && state.enabledCharacterSetCount <= 1) return

        _uiState.update { current ->
            when (event.set) {
                CharacterSet.LOWER -> current.copy(lowerCaseEnabled = event.enabled)
                CharacterSet.UPPER -> current.copy(upperCaseEnabled = event.enabled)
                CharacterSet.DIGITS -> current.copy(digitsEnabled = event.enabled)
                CharacterSet.SYMBOLS -> current.copy(symbolsEnabled = event.enabled)
            }
        }
        recomputePreview()
        generate()
    }

    private fun applyPreset(preset: Preset) {
        _uiState.update { current ->
            when (preset) {
                // Length over forced complexity, as the NIST tab explains: a long random string of
                // letters and digits, with no required symbols.
                Preset.NIST_STRONG -> current.copy(
                    isPassphraseMode = false,
                    passwordLength = 24,
                    lowerCaseEnabled = true,
                    upperCaseEnabled = true,
                    digitsEnabled = true,
                    symbolsEnabled = false,
                    excludeSimilar = false,
                    useUrlSafeSymbols = false
                )
                Preset.MEMORABLE -> current.copy(
                    isPassphraseMode = true,
                    wordCount = 5,
                    capitalizeWords = true,
                    useUrlSafeSymbols = false
                )
                Preset.PIN_ONLY -> current.copy(
                    isPassphraseMode = false,
                    passwordLength = 6,
                    lowerCaseEnabled = false,
                    upperCaseEnabled = false,
                    digitsEnabled = true,
                    symbolsEnabled = false,
                    excludeSimilar = false,
                    useUrlSafeSymbols = false
                )
                Preset.URL_SAFE -> current.copy(
                    isPassphraseMode = false,
                    passwordLength = 16,
                    lowerCaseEnabled = true,
                    upperCaseEnabled = true,
                    digitsEnabled = true,
                    symbolsEnabled = true,
                    excludeSimilar = true,
                    useUrlSafeSymbols = true
                )
            }
        }
        recomputePreview()
        generate()
    }

    /** Effective symbol pool for the current options. */
    private fun symbolsPool(state: GeneratorUiState): String =
        if (state.useUrlSafeSymbols) CharacterPools.URL_SAFE_SYMBOLS else CharacterPools.SYMBOLS

    /**
     * Recomputes the entropy the current options would produce, without
     * generating a password. This drives the live strength meter while the user
     * drags the slider / toggles chips.
     */
    private fun recomputePreview() {
        _uiState.update { state ->
            val preview = if (state.isPassphraseMode) {
                log2(WORD_LIST.size.toDouble()) * state.wordCount
            } else {
                val pool = CharacterPools.poolSize(
                    useLower = state.lowerCaseEnabled,
                    useUpper = state.upperCaseEnabled,
                    useDigits = state.digitsEnabled,
                    useSymbols = state.symbolsEnabled,
                    excludeSimilar = state.excludeSimilar,
                    symbolsPool = symbolsPool(state)
                )
                if (pool <= 0) 0.0 else state.passwordLength * log2(pool.toDouble())
            }
            state.copy(previewEntropy = preview)
        }
    }

    /**
     * Drops everything sensitive held in memory (the current secret and the recent list) and
     * starts a fresh one. Called when the app locks so nothing generated earlier is visible
     * after the next unlock.
     */
    fun resetSession() {
        _uiState.update { it.copy(generatedPassword = "", history = emptyList()) }
        generate()
    }

    private fun clearHistory() {
        _uiState.update { current ->
            current.copy(
                history = if (current.generatedPassword.isEmpty()) {
                    emptyList()
                } else {
                    listOf(current.generatedPassword)
                }
            )
        }
    }

    private fun generate() {
        val state = _uiState.value

        val result = if (state.isPassphraseMode) {
            passwordGenerator.generatePassphrase(
                wordCount = state.wordCount,
                capitalize = state.capitalizeWords
            )
        } else {
            passwordGenerator.generate(
                length = state.passwordLength,
                useLower = state.lowerCaseEnabled,
                useUpper = state.upperCaseEnabled,
                useDigits = state.digitsEnabled,
                useSymbols = state.symbolsEnabled,
                excludeSimilar = state.excludeSimilar,
                symbolsPool = symbolsPool(state)
            )
        }

        val entropy = result.precomputedEntropy
            ?: EntropyCalculator.calculateBits(result.password, result.poolSize)

        _uiState.update { current ->
            val history = if (result.password.isNotEmpty()) {
                (listOf(result.password) + current.history).take(5)
            } else {
                current.history
            }
            current.copy(
                generatedPassword = result.password,
                charsetSize = result.poolSize,
                entropy = entropy,
                previewEntropy = entropy,
                history = history
            )
        }
    }
}
