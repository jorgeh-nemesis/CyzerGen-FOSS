package com.cyzer.cyzergen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cyzer.cyzergen.R

/**
 * Renders the masked PIN dots used by every PIN flow.
 *
 * [totalDigits] controls the spoken state description (for example
 * "3 of 6 digits entered") and can differ from the visible [dotCount] when the
 * lock screen grows its dots as the user types.
 */
@Composable
fun PinDots(
    value: String,
    modifier: Modifier = Modifier,
    dotCount: Int = 6,
    dotSize: Dp = 16.dp,
    isError: Boolean = false,
    totalDigits: Int = dotCount
) {
    val entered = value.length.coerceAtMost(totalDigits)
    val dotsState = stringResource(R.string.pin_dots_state_description, entered, totalDigits)
    val pinEntryLabel = stringResource(R.string.pin_entry_content_description)

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.semantics {
            contentDescription = pinEntryLabel
            stateDescription = dotsState
        }
    ) {
        repeat(dotCount) { index ->
            val isFilled = index < value.length
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(
                        when {
                            isError -> MaterialTheme.colorScheme.error
                            isFilled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                        }
                    )
            )
        }
    }
}

/**
 * Shared PIN buffering + keypad. The caller owns [value]; this component applies
 * the append/delete/clear rules and the [maxLength] cap so the four PIN flows
 * behave identically. Set [showDots] to false when the dots are rendered
 * separately (for example in the full-screen wizards' layout).
 */
@Composable
fun PinEntry(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxLength: Int = 6,
    showDots: Boolean = true,
    isError: Boolean = false,
    dotCount: Int = 6,
    dotSize: Dp = 16.dp,
    totalDigits: Int = dotCount,
    dotsModifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (showDots) {
            PinDots(
                value = value,
                dotCount = dotCount,
                dotSize = dotSize,
                isError = isError,
                totalDigits = totalDigits,
                modifier = dotsModifier
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        PinPad(
            onDigitClick = { digit ->
                if (enabled && value.length < maxLength) {
                    onValueChange(value + digit)
                }
            },
            onDeleteClick = {
                if (enabled && value.isNotEmpty()) {
                    onValueChange(value.dropLast(1))
                }
            },
            onClearClick = {
                if (enabled) {
                    onValueChange("")
                }
            },
            enabled = enabled
        )
    }
}
