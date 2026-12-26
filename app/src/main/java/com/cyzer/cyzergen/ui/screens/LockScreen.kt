package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.util.Log
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.AuthManager
import com.cyzer.cyzergen.data.BiometricKeyManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.BiometricUnlockButton
import com.cyzer.cyzergen.ui.components.CyzerGenWordmark
import com.cyzer.cyzergen.ui.components.PinDots
import com.cyzer.cyzergen.ui.components.PinEntry
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.cyzerGlass
import com.cyzer.cyzergen.ui.theme.cyzerLockAmbientBackground
import com.cyzer.cyzergen.ui.theme.rememberGlassEnabled
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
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

    val lockoutRemaining by rememberLockoutRemaining(authManager)
    val isLockedOut = lockoutRemaining > 0L
    val biometricEnabledPref by preferencesManager.isBiometricEnabled.collectAsState(initial = false)

    val glassEnabled = rememberGlassEnabled()
    val lockHazeState = rememberHazeState()
    val cardShape = RoundedCornerShape(26.dp)
    val cardModifier = if (glassEnabled) {
        Modifier
            .clip(cardShape)
            .hazeEffect(
                state = lockHazeState,
                style = HazeStyle(
                    backgroundColor = CyzerColors.GlassSheetFillBlurred,
                    blurRadius = 32.dp,
                    tint = HazeTint(CyzerColors.Background.copy(alpha = 0.35f))
                )
            )
            .cyzerGlass(cardShape, Color.Transparent)
    } else {
        Modifier.cyzerGlass(cardShape, CyzerColors.GlassCardFill)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Backdrop captured by Haze: obsidian canvas + soft signal blooms behind the card.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassEnabled) Modifier.hazeSource(lockHazeState) else Modifier)
                .cyzerLockAmbientBackground()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardModifier)
                .padding(horizontal = 22.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CyzerGenWordmark(fontSize = 30.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isVerifying) stringResource(R.string.lock_processing) else securityFeedbackMessage,
                fontSize = 14.sp,
                fontFamily = InterFontFamily,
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
                    text = stringResource(R.string.lock_too_many_attempts, formatLockoutRemaining(lockoutRemaining)),
                    color = MaterialTheme.colorScheme.error,
                    fontFamily = InterFontFamily,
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

            val keyManager = remember { BiometricKeyManager(context.applicationContext) }

            LaunchedEffect(biometricEnabledPref) {
                if (biometricEnabledPref && !keyManager.isKeyAvailable()) {
                    // Enabled in an older version (key not bound to authentication) or already
                    // invalidated by Android: require re-enrollment instead of trusting the flag.
                    keyManager.deleteKey()
                    preferencesManager.setBiometricEnabled(false)
                }
                keyAvailable = biometricEnabledPref && keyManager.isKeyAvailable() && keyManager.canAuthenticate()
            }

            val showBiometricButton = keyAvailable
            
            if (showBiometricButton) {
                Spacer(modifier = Modifier.height(16.dp))
                BiometricUnlockButton(
                    keyManager = keyManager,
                    onBiometricSuccess = {
                        // The Keystore already confirmed the authentication; a completed
                        // biometric unlock also clears any PIN lockout.
                        authManager.onBiometricUnlock()
                        onUnlockValidated()
                    },
                    onBiometricFailure = {
                        // Prompt errored — keep the PIN pad available
                        securityFeedbackMessage = context.getString(R.string.lock_denied)
                        validationFailureErrorState = true
                        if (!keyManager.isKeyAvailable()) {
                            // The key was invalidated (for example a new fingerprint was added).
                            keyAvailable = false
                            coroutineScope.launch { preferencesManager.setBiometricEnabled(false) }
                        }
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
                                    delay(300L)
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
                Text(stringResource(R.string.btn_continue), fontFamily = InterFontFamily)
            }
        }
      }
        }
    }
}