package com.cyzer.cyzergen.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.domain.EntropyCalculator
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.toColor
import kotlin.math.roundToInt

/**
 * Four-segment strength bar, ported from Cyzer Pass. The fill animates as the
 * user changes options so the meter feels live while dragging the slider.
 */
@Composable
fun StrengthMeter(
    entropy: Double,
    modifier: Modifier = Modifier
) {
    val strength = EntropyCalculator.getStrength(entropy)
    val activeSegments = when (strength) {
        EntropyCalculator.Strength.WEAK -> 1
        EntropyCalculator.Strength.FAIR -> 2
        EntropyCalculator.Strength.STRONG -> 3
        EntropyCalculator.Strength.VERY_STRONG -> 4
    }
    val color by animateColorAsState(
        targetValue = strength.toColor(),
        animationSpec = tween(220),
        label = "strengthColor"
    )
    val fillFraction by animateFloatAsState(
        targetValue = activeSegments / 4f,
        animationSpec = tween(220),
        label = "strengthFill"
    )
    val filledCount = (fillFraction * 4f).roundToInt()
    val labelRes = when (strength) {
        EntropyCalculator.Strength.WEAK -> R.string.strength_weak
        EntropyCalculator.Strength.FAIR -> R.string.strength_fair
        EntropyCalculator.Strength.STRONG -> R.string.strength_strong
        EntropyCalculator.Strength.VERY_STRONG -> R.string.strength_very_strong
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(4) { index ->
                val filled = index < filledCount
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (filled) color else CyzerColors.Outline)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.entropy_format, stringResource(labelRes), entropy.toInt()),
            color = color,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
