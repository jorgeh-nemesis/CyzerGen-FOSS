package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.biometric.BiometricManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.BiometricKeyManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.LocalHostActivity
import com.cyzer.cyzergen.ui.components.isBiometricCancellation
import com.cyzer.cyzergen.ui.components.enrollBiometric
import com.cyzer.cyzergen.ui.theme.CyzerGreen
import com.cyzer.cyzergen.util.SecureClipboard
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

@Composable
fun GeneratorScreen(
    preferencesManager: PreferencesManager,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    cardHazeState: HazeState,
    viewModel: GeneratorViewModel = viewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity: FragmentActivity? = LocalHostActivity.current
    val historyClearedMessage = stringResource(R.string.history_cleared)
    val biometricEnabledMessage = stringResource(R.string.wizard_biometric_success)
    val biometricUnavailableMessage = stringResource(R.string.wizard_biometric_error)
    val biometricTitle = stringResource(R.string.lbl_biometric_title)
    val biometricSubtitle = stringResource(R.string.lbl_biometric_subtitle)
    val biometricCancel = stringResource(R.string.lbl_cancel)
    val biometricNotEnrolledMessage = stringResource(R.string.wizard_biometric_not_enrolled)

    val uiState by viewModel.uiState.collectAsState()
    val preferencesLockEnabled by preferencesManager.isSecurityLockEnabled.collectAsState(initial = false)

    var showSetupWizard by remember { mutableStateOf(false) }
    var showDisableLockDialog by remember { mutableStateOf(false) }
    var showChangePinWizard by remember { mutableStateOf(false) }

    fun copyToClipboard(text: String) {
        // Confirmation is handled by the CopyButton icon morph + haptic, not a
        // snackbar. The clipboard auto-clears after 45s (see SecureClipboard).
        SecureClipboard.copy(context, text)
    }

    val neonGreen = CyzerGreen

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Cards scroll under the frosted top bar; the inset keeps the first card
                // clear of it at rest.
                .padding(top = contentPadding.calculateTopPadding())
                .padding(16.dp)
                .padding(bottom = contentPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            GeneratorOptions(
                state = uiState,
                onEvent = viewModel::onEvent,
                neonGreen = neonGreen,
                hazeState = cardHazeState
            )

            PasswordResultCard(
                state = uiState,
                onGenerate = { viewModel.onEvent(GeneratorEvent.Generate) },
                onCopy = { copyToClipboard(uiState.generatedPassword) },
                hazeState = cardHazeState
            )

            PasswordHistory(
                history = uiState.history,
                onClear = {
                    viewModel.onEvent(GeneratorEvent.ClearHistory)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(historyClearedMessage)
                    }
                },
                onCopy = { copyToClipboard(it) },
                neonGreen = neonGreen,
                hazeState = cardHazeState
            )

            SecuritySettingsCard(
                lockEnabled = preferencesLockEnabled,
                onChangePin = { showChangePinWizard = true },
                onToggleLock = { enabled ->
                    if (enabled) showSetupWizard = true else showDisableLockDialog = true
                },
                onBiometricToggle = { enabled ->
                    val keyManager = BiometricKeyManager(context.applicationContext)
                    if (enabled) {
                        val act = activity
                        if (act == null) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(biometricUnavailableMessage)
                            }
                        } else {
                            enrollBiometric(
                                activity = act,
                                keyManager = keyManager,
                                title = biometricTitle,
                                subtitle = biometricSubtitle,
                                negativeButton = biometricCancel,
                                onSuccess = {
                                    coroutineScope.launch {
                                        preferencesManager.setBiometricEnabled(true)
                                        snackbarHostState.showSnackbar(biometricEnabledMessage)
                                    }
                                },
                                onError = { code, _ ->
                                    if (!isBiometricCancellation(code)) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (code == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
                                                    biometricNotEnrolledMessage
                                                } else {
                                                    biometricUnavailableMessage
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        coroutineScope.launch {
                            keyManager.deleteKey()
                            preferencesManager.setBiometricEnabled(false)
                        }
                    }
                },
                preferencesManager = preferencesManager,
                neonGreen = neonGreen,
                hazeState = cardHazeState
            )
        }

        if (showSetupWizard) {
            PinSetupWizard(
                preferencesManager = preferencesManager,
                onSuccess = { showSetupWizard = false },
                onCancel = { showSetupWizard = false }
            )
        }

        if (showDisableLockDialog) {
            DisableLockConfirmDialog(
                onConfirmed = {
                    coroutineScope.launch { preferencesManager.setSecurityLockEnabled(false) }
                    showDisableLockDialog = false
                },
                onDismiss = { showDisableLockDialog = false },
                preferencesManager = preferencesManager
            )
        }

        if (showChangePinWizard) {
            ChangePinWizard(
                preferencesManager = preferencesManager,
                onSuccess = { showChangePinWizard = false },
                onCancel = { showChangePinWizard = false }
            )
        }

    }
}
