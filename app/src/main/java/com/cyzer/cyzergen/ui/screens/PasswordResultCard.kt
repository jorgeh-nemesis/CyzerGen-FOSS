package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import com.cyzer.cyzergen.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.components.CopyButton
import com.cyzer.cyzergen.ui.components.StrengthMeter
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.cyzerHazedGlass
import dev.chrisbanes.haze.HazeState

@Composable
fun PasswordResultCard(
    state: GeneratorUiState,
    onGenerate: () -> Unit,
    onCopy: () -> Unit,
    hazeState: HazeState
) {
    val shape = MaterialTheme.shapes.large
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .cyzerHazedGlass(hazeState, shape),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Unmasked output, animated as a single container (fast fade + subtle slide)
            // so rapid Generate taps never queue dozens of per-character animations.
            AnimatedContent(
                targetState = state.generatedPassword,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                        slideInVertically(animationSpec = tween(160, easing = FastOutSlowInEasing)) { it / 6 })
                        .togetherWith(fadeOut(animationSpec = tween(100)))
                },
                label = "passwordReveal"
            ) { password ->
                Text(
                    text = password.ifEmpty { stringResource(R.string.lbl_entropy_fallback) },
                    color = CyzerColors.Accent,
                    fontSize = 20.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    softWrap = true
                )
            }

            StrengthMeter(entropy = state.previewEntropy)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onGenerate,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = CyzerColors.Accent),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        stringResource(R.string.btn_generate),
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily
                    )
                }
                CopyButton(
                    enabled = state.generatedPassword.isNotEmpty(),
                    onCopy = onCopy,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
