package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.util.Log
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.AuthManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.BiometricUnlockButton
import com.cyzer.cyzergen.ui.components.CyzerGenWordmark
import com.cyzer.cyzergen.ui.components.PinDots
import com.cyzer.cyzergen.ui.components.PinEntry
import com.cyzer.cyzergen.ui.theme.CyzerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LockScreen(
    authManager: AuthManager,
    preferencesManager: PreferencesManager,
    onUnlockValidated: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var pinEntryBuffer by remember { mutableStateOf("") }
    var validationFailureErrorState by remember { mutableStateOf(false) }
    var securityFeedbackMessage by remember { mutableStateOf(context.getString(R.string.lock_prompt_pin)) }
    var isVerifying by remember { mutableStateOf(false) }

    val failedAttempts by authManager.failedAttempts.collectAsState()
    val isLockedOut = failedAttempts >= AuthManager.MAX_FAILED_ATTEMPTS
    val biometricEnabledPref by preferencesManager.isBiometricEnabled.collectAsState(initial = false)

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
            CyzerGenWordmark(fontSize = 30.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isVerifying) stringResource(R.string.lock_processing) else securityFeedbackMessage,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                color = when {
                    isVerifying -> MaterialTheme.colorScheme.primary
                    validationFailureErrorState -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onBackground
                },
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        // Dynamic dots: at least 4 while typing, never more than 6.
        PinDots(
            value = pinEntryBuffer,
            dotCount = pinEntryBuffer.length.coerceIn(4, 6),
            dotSize = 14.dp,
            isError = validationFailureErrorState,
            totalDigits = 6,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            if (isLockedOut) {
                Text(
                    text = stringResource(R.string.lock_too_many_attempts),
                    color = MaterialTheme.colorScheme.error,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            PinEntry(
                value = pinEntryBuffer,
                onValueChange = { newValue ->
                    pinEntryBuffer = newValue
                    validationFailureErrorState = false
                    securityFeedbackMessage = context.getString(R.string.lock_prompt_pin)
                },
                showDots = false,
                enabled = !isLockedOut && !isVerifying
            )

            // Show biometric button if available and enabled by the user
            var keyAvailable by remember { mutableStateOf(false) }

            LaunchedEffect(biometricEnabledPref) {
                keyAvailable = biometricEnabledPref && authManager.isBiometricAvailable()
            }

            val showBiometricButton = keyAvailable
            
            if (showBiometricButton) {
                Spacer(modifier = Modifier.height(16.dp))
                BiometricUnlockButton(
                    onBiometricSuccess = {
                        coroutineScope.launch {
                            try {
                                if (authManager.verifyBiometric()) {
                                    onUnlockValidated()
                                } else {
                                    // Biometric failed, fall back to PIN
                                    securityFeedbackMessage = context.getString(R.string.lock_denied)
                                    validationFailureErrorState = true
                                }
                            } catch (e: Exception) {
                                Log.e("LockScreen", "Biometric failed", e)
                                securityFeedbackMessage = context.getString(R.string.lock_denied)
                                validationFailureErrorState = true
                            }
                        }
                    },
                    onBiometricFailure = {
                        // Prompt cancelled or errored — keep the PIN pad available
                        securityFeedbackMessage = context.getString(R.string.lock_denied)
                        validationFailureErrorState = true
                    },
                    iconTint = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    if (pinEntryBuffer.length >= 4 && !isLockedOut && !isVerifying) {
                        isVerifying = true
                        coroutineScope.launch {
                            try {
                                val isValid = authManager.verify(pinEntryBuffer)
                                if (isValid) {
                                    onUnlockValidated()
                                } else {
                                    validationFailureErrorState = true
                                    securityFeedbackMessage = context.getString(R.string.lock_denied)
                                    val attempts = authManager.failedAttempts.value
                                    val delayMs = 100L * (1L shl attempts.coerceAtMost(10))
                                    delay(delayMs)
                                    pinEntryBuffer = ""
                                }
                            } finally {
                                isVerifying = false
                            }
                        }
                    }
                },
                enabled = pinEntryBuffer.length >= 4 && !isLockedOut && !isVerifying,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Text(stringResource(R.string.btn_continue), fontFamily = FontFamily.Monospace)
            }
        }
    }
}