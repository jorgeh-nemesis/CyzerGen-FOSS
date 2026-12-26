package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.components.StrengthMeter
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.CyzerGreen
import com.cyzer.cyzergen.ui.theme.InterFontFamily
import com.cyzer.cyzergen.ui.theme.JetBrainsMonoFontFamily
import com.cyzer.cyzergen.ui.theme.cyzerHazedGlass
import com.cyzer.cyzergen.ui.theme.cyzerLockAmbientBackground
import com.cyzer.cyzergen.ui.theme.rememberGlassEnabled
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Focused generator shown when Cyzer Pass asks for a password.
 *
 * Unlike the main screen it has no clipboard action and no persisted history: the only way out
 * with the secret is the "Use password" button, which hands it straight back to Cyzer Pass
 * through the activity result.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratePasswordScreen(
    onUsePassword: (String) -> Unit,
    onCancel: () -> Unit,
    viewModel: GeneratorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val glassEnabled = rememberGlassEnabled()
    val hazeState = rememberHazeState()
    val cardHazeState = rememberHazeState()
    val accent = CyzerColors.Accent

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassEnabled) Modifier.hazeSource(cardHazeState) else Modifier)
                .cyzerLockAmbientBackground()
        )
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = if (glassEnabled) {
                        Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = CyzerColors.GlassBarFill,
                                blurRadius = 24.dp,
                                tint = HazeTint(CyzerColors.Background.copy(alpha = 0.45f))
                            )
                        )
                    } else {
                        Modifier
                    }
                ) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.generate_password_title),
                                    color = accent,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                                Text(
                                    text = stringResource(R.string.generate_password_subtitle),
                                    color = CyzerColors.TextSecondary,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onCancel) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.lbl_cancel),
                                    tint = accent
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = CyzerColors.Outline)
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassEnabled) Modifier.hazeSource(hazeState) else Modifier)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = padding.calculateTopPadding())
                        .padding(16.dp)
                        .padding(bottom = padding.calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    ExternalResultCard(
                        state = uiState,
                        onRegenerate = { viewModel.onEvent(GeneratorEvent.Generate) },
                        onUse = { onUsePassword(uiState.generatedPassword) },
                        hazeState = cardHazeState
                    )
                    GeneratorOptions(
                        state = uiState,
                        onEvent = viewModel::onEvent,
                        neonGreen = CyzerGreen,
                        hazeState = cardHazeState
                    )
                }
            }
        }
    }
}

@Composable
private fun ExternalResultCard(
    state: GeneratorUiState,
    onRegenerate: () -> Unit,
    onUse: () -> Unit,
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
            Text(
                text = state.generatedPassword.ifEmpty { stringResource(R.string.lbl_entropy_fallback) },
                color = CyzerColors.Accent,
                fontSize = 20.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                softWrap = true
            )

            StrengthMeter(entropy = state.previewEntropy)

            // Stacked full-width actions: "REGENERATE" / "GERAR NOVAMENTE" do not fit in a
            // half-width button at this type size and used to wrap mid-word.
            Button(
                onClick = onUse,
                enabled = state.generatedPassword.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CyzerColors.Accent),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    stringResource(R.string.btn_use_password),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            OutlinedButton(
                onClick = onRegenerate,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyzerColors.AccentBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyzerColors.Accent)
            ) {
                Text(
                    stringResource(R.string.btn_regenerate),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
