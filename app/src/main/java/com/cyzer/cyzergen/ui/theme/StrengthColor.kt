package com.cyzer.cyzergen.ui.theme

import androidx.compose.ui.graphics.Color
import com.cyzer.cyzergen.domain.EntropyCalculator

/**
 * Maps the domain [EntropyCalculator.Strength] enum to the UI palette.
 * Keeping this in the theme layer means the domain stays free of Compose types.
 */
fun EntropyCalculator.Strength.toColor(): Color = when (this) {
    EntropyCalculator.Strength.WEAK -> CyzerColors.Danger
    EntropyCalculator.Strength.FAIR -> CyzerColors.Warning
    EntropyCalculator.Strength.STRONG -> CyzerColors.Accent
    EntropyCalculator.Strength.VERY_STRONG -> Color(0xFF00CFFF)
}
