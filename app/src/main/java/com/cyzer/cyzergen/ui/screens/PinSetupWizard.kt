package com.cyzer.cyzergen.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.fragment.app.FragmentActivity
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.BiometricKeyManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.LocalHostActivity
import com.cyzer.cyzergen.ui.components.CyzerGenWordmark
import com.cyzer.cyzergen.ui.components.PinDots
import com.cyzer.cyzergen.ui.components.PinEntry
import com.cyzer.cyzergen.ui.components.isBiometricCancellation
import com.cyzer.cyzergen.ui.components.promptBiometricEnrollment
import com.cyzer.cyzergen.ui.theme.CyzerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class WizardStep { CREATE_PIN, CONFIRM_PIN, ENROLL_BIOMETRIC }

@Composable
fun PinSetupWizard(
    preferencesManager: PreferencesManager,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    // Capture the locale-wrapped context *outside* the dialog. stringResource
    // calls made inline inside a Compose Dialog can lose the in-app locale
    // override, so we re-provide it to the dialog content below.
    val localizedContext = LocalContext.current
    val activity: FragmentActivity? = LocalHostActivity.current
    var currentStep by remember { mutableStateOf(WizardStep.CREATE_PIN) }
    var pinInput by remember { mutableStateOf("") }
    var confirmedPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val wizardMetricsHint = stringResource(R.string.wizard_metrics_hint)
    val wizardErrorShort = stringResource(R.string.wizard_error_short)
    val wizardErrorMismatch = stringResource(R.string.wizard_error_mismatch)
    val wizardErrorStorage = stringResource(R.string.wizard_error_storage)
    val biometricEnrollDescription = stringResource(R.string.biometric_enroll_description)
    val wizardBiometricSuccess = stringResource(R.string.wizard_biometric_success)
    val wizardBiometricError = stringResource(R.string.wizard_biometric_error)
    val biometricTitle = stringResource(R.string.lbl_biometric_title)
    val biometricSubtitle = stringResource(R.string.lbl_biometric_subtitle)
    val biometricCancel = stringResource(R.string.lbl_cancel)
    val biometricNotEnrolled = stringResource(R.string.wizard_biometric_not_enrolled)

    val displayInput = when (currentStep) {
        WizardStep.CREATE_PIN -> pinInput
        WizardStep.CONFIRM_PIN -> confirmedPinInput
        WizardStep.ENROLL_BIOMETRIC -> ""
    }

    // The wizard is a full-screen Compose dialog. On API levels where androidx.biometric
    // renders the prompt as a DialogFragment in the activity window, that prompt ends up
    // *below* this dialog and the user never sees it. Hide the wizard while the prompt is
    // on screen, then bring it back if the user backs out.
    var showWizard by remember { mutableStateOf(true) }
    var promptPending by remember { mutableStateOf(false) }

    LaunchedEffect(promptPending) {
        if (!promptPending) return@LaunchedEffect
        val host = activity
        if (host == null) {
            promptPending = false
            showWizard = true
            errorMessage = wizardBiometricError
            return@LaunchedEffect
        }
        // Let the dialog window finish tearing down first.
        delay(200)
        promptBiometricEnrollment(
            activity = host,
            title = biometricTitle,
            subtitle = biometricSubtitle,
            negativeButton = biometricCancel,
            onSuccess = {
                coroutineScope.launch {
                    // The Keystore key only marks enrollment; never fail the setup
                    // after the user has successfully scanned.
                    runCatching { BiometricKeyManager(appContext).getOrCreateKey() }
                    preferencesManager.setBiometricEnabled(true)
                    promptPending = false
                    onSuccess()
                }
            },
            onError = { code, _ ->
                promptPending = false
                showWizard = true
                errorMessage = when {
                    isBiometricCancellation(code) -> null
                    code == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> biometricNotEnrolled
                    else -> wizardBiometricError
                }
            }
        )
    }

    if (showWizard) {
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
                verticalArrangement = if (currentStep == WizardStep.ENROLL_BIOMETRIC) {
                    Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                } else {
                    Arrangement.spacedBy(20.dp)
                },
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
                            WizardStep.CREATE_PIN -> stringResource(R.string.wizard_step_create)
                            WizardStep.CONFIRM_PIN -> stringResource(R.string.wizard_step_confirm)
                            WizardStep.ENROLL_BIOMETRIC -> stringResource(R.string.wizard_step_enroll_biometric)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp,
                        color = CyzerColors.TextSecondary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    if (currentStep == WizardStep.ENROLL_BIOMETRIC) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(CyzerColors.SurfaceElevated)
                                .border(1.5.dp, CyzerColors.AccentBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = null,
                                tint = CyzerColors.Accent,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = biometricEnrollDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyzerColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        PinDots(
                            value = displayInput,
                            dotSize = 16.dp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                        Text(
                            text = wizardMetricsHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            fontFamily = FontFamily.Monospace
                        )
                    }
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
                    if (currentStep != WizardStep.ENROLL_BIOMETRIC) {
                        PinEntry(
                            value = displayInput,
                            onValueChange = { newValue ->
                                if (currentStep == WizardStep.CREATE_PIN) {
                                    pinInput = newValue
                                } else if (currentStep == WizardStep.CONFIRM_PIN) {
                                    confirmedPinInput = newValue
                                }
                                errorMessage = null
                            },
                            showDots = false
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (currentStep == WizardStep.ENROLL_BIOMETRIC) {
                            OutlinedButton(
                                onClick = onSuccess,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_skip),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    letterSpacing = 0.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_abort),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    letterSpacing = 0.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = {
                                when (currentStep) {
                                    WizardStep.CREATE_PIN -> {
                                        if (pinInput.length < 4) {
                                            errorMessage = wizardErrorShort
                                        } else {
                                            currentStep = WizardStep.CONFIRM_PIN
                                        }
                                    }
                                    WizardStep.CONFIRM_PIN -> {
                                        if (pinInput == confirmedPinInput) {
                                            coroutineScope.launch {
                                                if (preferencesManager.savePinHash(pinInput)) {
                                                    preferencesManager.setSecurityLockEnabled(true)
                                                    currentStep = WizardStep.ENROLL_BIOMETRIC
                                                } else {
                                                    errorMessage = wizardErrorStorage
                                                    pinInput = ""
                                                    confirmedPinInput = ""
                                                    currentStep = WizardStep.CREATE_PIN
                                                }
                                            }
                                        } else {
                                            errorMessage = wizardErrorMismatch
                                            confirmedPinInput = ""
                                            pinInput = ""
                                            currentStep = WizardStep.CREATE_PIN
                                        }
                                    }
                                    WizardStep.ENROLL_BIOMETRIC -> {
                                        // Hide the dialog first, then launch the prompt
                                        // from the LaunchedEffect above.
                                        showWizard = false
                                        promptPending = true
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            enabled = when (currentStep) {
                                WizardStep.CREATE_PIN -> pinInput.length >= 4
                                WizardStep.CONFIRM_PIN -> confirmedPinInput.length >= 4
                                WizardStep.ENROLL_BIOMETRIC -> true
                            }
                        ) {
                            Text(
                                text = if (currentStep == WizardStep.ENROLL_BIOMETRIC) {
                                    stringResource(R.string.btn_scan_fingerprint)
                                } else {
                                    stringResource(R.string.btn_continue)
                                },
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
}
