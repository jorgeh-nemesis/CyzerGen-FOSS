package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import com.cyzer.cyzergen.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.cyzerHazedGlass
import dev.chrisbanes.haze.HazeState

@Composable
fun GeneratorOptions(
    state: GeneratorUiState,
    onEvent: (GeneratorEvent) -> Unit,
    neonGreen: Color,
    hazeState: HazeState
) {
    var advancedExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Preset quick-select panel: frosted container so the presets read as part of
        // the card system instead of floating loose over the background.
        val presetShape = MaterialTheme.shapes.large
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .cyzerHazedGlass(hazeState, presetShape),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = presetShape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.lbl_presets),
                    color = CyzerColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetChip(
                        text = stringResource(R.string.preset_nist_strong),
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(GeneratorEvent.ApplyPreset(Preset.NIST_STRONG)) }
                    )
                    PresetChip(
                        text = stringResource(R.string.preset_memorable),
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(GeneratorEvent.ApplyPreset(Preset.MEMORABLE)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetChip(
                        text = stringResource(R.string.preset_pin_only),
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(GeneratorEvent.ApplyPreset(Preset.PIN_ONLY)) }
                    )
                    PresetChip(
                        text = stringResource(R.string.preset_url_safe),
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(GeneratorEvent.ApplyPreset(Preset.URL_SAFE)) }
                    )
                }
            }
        }

        // Password / Passphrase segmented control
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(stringResource(R.string.mode_password) to false, stringResource(R.string.mode_passphrase) to true).forEach { (label, mode) ->
                val selected = state.isPassphraseMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (selected) CyzerColors.Accent else CyzerColors.GlassLayerFill)
                        .border(
                            1.dp,
                            if (selected) Color.Transparent else CyzerColors.GlassLayerBorder,
                            RoundedCornerShape(28.dp)
                        )
                        .selectable(
                            selected = selected,
                            role = Role.Button,
                            onClick = { onEvent(GeneratorEvent.SetMode(mode)) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (selected) Color.Black else CyzerColors.TextPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Options card (character sets + length OR word count)
        val optionsShape = MaterialTheme.shapes.large
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .cyzerHazedGlass(hazeState, optionsShape),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = optionsShape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.isPassphraseMode) {
                    Text(
                        stringResource(R.string.lbl_character_sets),
                        color = CyzerColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily
                    )
                    Column(
                        modifier = Modifier.selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CharacterChip(stringResource(R.string.chip_lowercase), state.lowerCaseEnabled, Modifier.weight(1f)) {
                                onEvent(GeneratorEvent.SetCharacterSet(CharacterSet.LOWER, !state.lowerCaseEnabled))
                            }
                            CharacterChip(stringResource(R.string.chip_uppercase), state.upperCaseEnabled, Modifier.weight(1f)) {
                                onEvent(GeneratorEvent.SetCharacterSet(CharacterSet.UPPER, !state.upperCaseEnabled))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CharacterChip(stringResource(R.string.chip_digits), state.digitsEnabled, Modifier.weight(1f)) {
                                onEvent(GeneratorEvent.SetCharacterSet(CharacterSet.DIGITS, !state.digitsEnabled))
                            }
                            CharacterChip(stringResource(R.string.chip_symbols), state.symbolsEnabled, Modifier.weight(1f)) {
                                onEvent(GeneratorEvent.SetCharacterSet(CharacterSet.SYMBOLS, !state.symbolsEnabled))
                            }
                        }
                    }

                    // Length slider with live value
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.lbl_password_length),
                                color = CyzerColors.TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = InterFontFamily
                            )
                            Text(
                                state.passwordLength.toString(),
                                color = CyzerColors.Accent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                        Slider(
                            value = state.passwordLength.toFloat(),
                            onValueChange = { onEvent(GeneratorEvent.SetPasswordLength(it.toInt())) },
                            onValueChangeFinished = { onEvent(GeneratorEvent.Generate) },
                            valueRange = 8f..64f,
                            steps = 55,
                            colors = SliderDefaults.colors(
                                thumbColor = CyzerColors.Accent,
                                activeTrackColor = CyzerColors.Accent,
                                inactiveTrackColor = CyzerColors.Outline
                            )
                        )
                    }
                } else {
                    // Passphrase mode: word count slider + capitalize
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.lbl_word_count),
                                color = CyzerColors.TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = InterFontFamily
                            )
                            Text(
                                state.wordCount.toString(),
                                color = CyzerColors.Accent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                        Slider(
                            value = state.wordCount.toFloat(),
                            onValueChange = { onEvent(GeneratorEvent.SetWordCount(it.toInt())) },
                            onValueChangeFinished = { onEvent(GeneratorEvent.Generate) },
                            valueRange = 3f..10f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = CyzerColors.Accent,
                                activeTrackColor = CyzerColors.Accent,
                                inactiveTrackColor = CyzerColors.Outline
                            )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = state.capitalizeWords,
                                role = Role.Checkbox,
                                onValueChange = { onEvent(GeneratorEvent.SetCapitalizeWords(it)) }
                            )
                    ) {
                        Checkbox(
                            checked = state.capitalizeWords,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = CyzerColors.Accent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.chk_capitalize),
                            color = CyzerColors.TextPrimary,
                            fontSize = 13.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                }

                // Collapsible Advanced section (exclude-similar lives here in password mode)
                if (!state.isPassphraseMode) {
                    AdvancedSection(
                        expanded = advancedExpanded,
                        onToggle = { advancedExpanded = !advancedExpanded }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = state.excludeSimilar,
                                    role = Role.Checkbox,
                                    onValueChange = { onEvent(GeneratorEvent.SetExcludeSimilar(it)) }
                                )
                        ) {
                            Checkbox(
                                checked = state.excludeSimilar,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = CyzerColors.Accent)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.chk_exclude_similar),
                                color = CyzerColors.TextPrimary,
                                fontSize = 13.sp,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvancedSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.lbl_advanced),
                color = CyzerColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = CyzerColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) content()
    }
}

@Composable
private fun PresetChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CyzerColors.GlassLayerFill)
            .border(1.dp, CyzerColors.GlassLayerBorder, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = CyzerColors.TextPrimary,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CharacterChip(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) CyzerColors.AccentSoft else CyzerColors.GlassLayerFill)
            .border(
                1.dp,
                if (isSelected) CyzerColors.AccentBorder else CyzerColors.GlassLayerBorder,
                RoundedCornerShape(14.dp)
            )
            .selectable(
                selected = isSelected,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = if (isSelected) CyzerColors.Accent else CyzerColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 12.dp),
            fontFamily = InterFontFamily
        )
    }
}
