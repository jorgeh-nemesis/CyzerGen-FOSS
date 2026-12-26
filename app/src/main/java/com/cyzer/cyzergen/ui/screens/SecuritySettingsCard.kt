package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.cyzerHazedGlass
import dev.chrisbanes.haze.HazeState
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

@Composable
fun SecuritySettingsCard(
    lockEnabled: Boolean,
    onChangePin: () -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    preferencesManager: PreferencesManager,
    neonGreen: Color,
    hazeState: HazeState
) {
    val biometricEnabled by preferencesManager.isBiometricEnabled.collectAsState(initial = false)

    val shape = MaterialTheme.shapes.large
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .cyzerHazedGlass(hazeState, shape),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = lockEnabled,
                        role = Role.Switch,
                        onValueChange = onToggleLock
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.lbl_security_policies), style = MaterialTheme.typography.bodyMedium, color = neonGreen, fontWeight = FontWeight.Bold, fontFamily = InterFontFamily)
                    Text(stringResource(R.string.lbl_security_subtext), style = MaterialTheme.typography.labelSmall, color = CyzerColors.TextMuted, fontFamily = InterFontFamily)
                }
                Switch(
                    checked = lockEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neonGreen)
                )
            }

            if (lockEnabled) {
                TextButton(
                    onClick = onChangePin,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(stringResource(R.string.btn_change_pin), color = neonGreen, fontSize = 12.sp, fontFamily = InterFontFamily)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = biometricEnabled,
                            role = Role.Switch,
                            onValueChange = onBiometricToggle
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.lbl_biometric_unlock), style = MaterialTheme.typography.bodyMedium, color = neonGreen, fontWeight = FontWeight.Bold, fontFamily = InterFontFamily)
                        Text(stringResource(R.string.lbl_biometric_subtext), style = MaterialTheme.typography.labelSmall, color = CyzerColors.TextMuted, fontFamily = InterFontFamily)
                    }
                    Switch(
                        checked = biometricEnabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neonGreen)
                    )
                }
            }
        }
    }
}
