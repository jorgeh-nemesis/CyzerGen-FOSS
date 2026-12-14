package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.AuthManager
import com.cyzer.cyzergen.data.BiometricKeyManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.CyzerGenWordmark
import com.cyzer.cyzergen.ui.components.PinDots
import com.cyzer.cyzergen.ui.components.PinEntry
import com.cyzer.cyzergen.ui.theme.CyzerColors
import kotlinx.coroutines.launch

enum class ChangePinStep { VERIFY_CURRENT, CREATE_NEW, CONFIRM_NEW, ENROLL_BIOMETRIC, REMOVE_BIOMETRIC }

@Composable
fun ChangePinWizard(
    preferencesManager: PreferencesManager,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    // Locale-wrapped context captured outside the dialog so inline
    // stringResource calls inside it still honor the in-app language.
    val localizedContext = LocalContext.current
    var currentStep by remember { mutableStateOf(ChangePinStep.VERIFY_CURRENT) }
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmedPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    val wizardErrorWrongPin = stringResource(R.string.wizard_error_wrong_pin)
    val wizardErrorShort = stringResource(R.string.wizard_error_short)
    val wizardErrorStorage = stringResource(R.string.wizard_error_storage)
    val wizardErrorMismatch = stringResource(R.string.wizard_error_mismatch)
    val wizardBiometricSuccess = stringResource(R.string.wizard_biometric_success)
    val wizardBiometricError = stringResource(R.string.wizard_biometric_error)

    val authManager = preferencesManager.authManager
    val failedAttempts by authManager.failedAttempts.collectAsState()
    val isVerificationLockedOut = failedAttempts >= AuthManager.MAX_FAILED_ATTEMPTS

    val displayInput = when (currentStep) {
        ChangePinStep.VERIFY_CURRENT -> currentPinInput
        ChangePinStep.CREATE_NEW -> newPinInput
        ChangePinStep.CONFIRM_NEW -> confirmedPinInput
        ChangePinStep.ENROLL_BIOMETRIC -> ""
        ChangePinStep.REMOVE_BIOMETRIC -> ""
    }

    fun updateInput(newValue: String) {
        when (currentStep) {
            ChangePinStep.VERIFY_CURRENT -> currentPinInput = newValue
            ChangePinStep.CREATE_NEW -> newPinInput = newValue
            ChangePinStep.CONFIRM_NEW -> confirmedPinInput = newValue
            ChangePinStep.ENROLL_BIOMETRIC -> Unit
            ChangePinStep.REMOVE_BIOMETRIC -> Unit
        }
        errorMessage = null
    }

    val verificationBlocked = currentStep == ChangePinStep.VERIFY_CURRENT && isVerificationLockedOut
    val keypadEnabled = !isVerifying && !verificationBlocked

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = SecureFlagPolicy.Inherit
        )
    ) {
        CompositionLocalProvider(LocalContext provides localizedContext) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CyzerColors.AccentSoft, Color.Transparent),
                            radius = 900f
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    CyzerGenWordmark(fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when (currentStep) {
                            ChangePinStep.VERIFY_CURRENT -> stringResource(R.string.wizard_verify_current)
                            ChangePinStep.CREATE_NEW -> stringResource(R.string.wizard_step_create)
                            ChangePinStep.CONFIRM_NEW -> stringResource(R.string.wizard_step_confirm)
                            ChangePinStep.ENROLL_BIOMETRIC -> stringResource(R.string.wizard_step_enroll_biometric)
                            ChangePinStep.REMOVE_BIOMETRIC -> stringResource(R.string.wizard_step_remove_biometric)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp,
                        color = CyzerColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    PinDots(
                        value = displayInput,
                        dotSize = 16.dp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                    Text(
                        text = stringResource(R.string.wizard_metrics_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace
                    )
                    errorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    PinEntry(
                        value = displayInput,
                        onValueChange = { updateInput(it) },
                        enabled = keypadEnabled,
                        showDots = false
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            Text(
                                stringResource(R.string.btn_abort),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                letterSpacing = 0.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = {
                                if (!isVerifying && !verificationBlocked) {
                                    when (currentStep) {
                                        ChangePinStep.VERIFY_CURRENT -> {
                                            isVerifying = true
                                            coroutineScope.launch {
                                                try {
                                                    if (authManager.verify(currentPinInput)) {
                                                        currentStep = ChangePinStep.CREATE_NEW
                                                    } else {
                                                        errorMessage = wizardErrorWrongPin
                                                        currentPinInput = ""
                                                    }
                                                } finally {
                                                    isVerifying = false
                                                }
                                            }
                                        }
                                        ChangePinStep.CREATE_NEW -> {
                                            if (newPinInput.length < 4) {
                                                errorMessage = wizardErrorShort
                                            } else {
                                                currentStep = ChangePinStep.CONFIRM_NEW
                                            }
                                        }
                                        ChangePinStep.CONFIRM_NEW -> {
                                            if (newPinInput == confirmedPinInput) {
                                                isVerifying = true
                                                coroutineScope.launch {
                                                    try {
                                                        if (preferencesManager.savePinHash(newPinInput)) {
                                                            onSuccess()
                                                        } else {
                                                            errorMessage = wizardErrorStorage
                                                            confirmedPinInput = ""
                                                        }
                                                    } finally {
                                                        isVerifying = false
                                                    }
                                                }
                                            } else {
                                                errorMessage = wizardErrorMismatch
                                                confirmedPinInput = ""
                                                newPinInput = ""
                                                currentStep = ChangePinStep.CREATE_NEW
                                            }
                                        }
                                        ChangePinStep.ENROLL_BIOMETRIC -> {
                                            // Enroll biometric
                                            val context = appContext
                                            coroutineScope.launch {
                                                val keyManager = BiometricKeyManager(context)
                                                if (keyManager.isKeyAvailable()) {
                                                    // Already enrolled
                                                    errorMessage = wizardBiometricSuccess
                                                    currentStep = ChangePinStep.CONFIRM_NEW
                                                } else {
                                                    // Start enrollment
                                                    val alias = keyManager.getOrCreateKey()
                                                    if (alias != null) {
                                                        preferencesManager.setBiometricEnabled(true)
                                                        errorMessage = wizardBiometricSuccess
                                                        currentStep = ChangePinStep.CONFIRM_NEW
                                                    } else {
                                                        errorMessage = wizardBiometricError
                                                    }
                                                }
                                            }
                                        }
                                        ChangePinStep.REMOVE_BIOMETRIC -> {
                                            // Remove biometric
                                            val context = appContext
                                            coroutineScope.launch {
                                                val keyManager = BiometricKeyManager(context)
                                                if (keyManager.isKeyAvailable()) {
                                                    keyManager.deleteKey()
                                                    preferencesManager.setBiometricEnabled(false)
                                                    errorMessage = wizardBiometricSuccess
                                                    currentStep = ChangePinStep.CONFIRM_NEW
                                                } else {
                                                    preferencesManager.setBiometricEnabled(false)
                                                    errorMessage = wizardBiometricSuccess
                                                    currentStep = ChangePinStep.CONFIRM_NEW
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            enabled = keypadEnabled && when (currentStep) {
                                ChangePinStep.VERIFY_CURRENT -> currentPinInput.length >= 4
                                ChangePinStep.CREATE_NEW -> newPinInput.length >= 4
                                ChangePinStep.CONFIRM_NEW -> confirmedPinInput.length >= 4
                                ChangePinStep.ENROLL_BIOMETRIC -> true
                                ChangePinStep.REMOVE_BIOMETRIC -> true
                            }
                        ) {
                            Text(
                                stringResource(R.string.btn_continue),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                letterSpacing = 0.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
