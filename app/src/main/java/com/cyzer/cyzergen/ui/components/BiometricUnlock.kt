package com.cyzer.cyzergen.ui.components

import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.LocalHostActivity

private const val TAG = "BiometricUnlock"

/**
 * A button that triggers biometric authentication using the Android Biometric API.
 *
 * The hosting activity comes from [LocalHostActivity] rather than [androidx.compose.ui.platform.LocalContext]
 * because the app wraps the context in a locale-aware [android.content.ContextWrapper] and renders
 * parts of the UI inside Compose dialogs, where activity resolution through the context is unreliable.
 */
@Composable
fun BiometricUnlockButton(
    onBiometricSuccess: () -> Unit,
    onBiometricFailure: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Fingerprint,
    iconContentDescription: String = stringResource(R.string.lbl_biometric_unlock),
    iconTint: Color = Color.White
) {
    val activity = LocalHostActivity.current
    val canAuthenticate = remember(activity) {
        activity != null && biometricStatus(activity) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val title = stringResource(R.string.lbl_biometric_title)
    val subtitle = stringResource(R.string.lbl_biometric_subtitle)
    val negative = stringResource(R.string.lbl_cancel)

    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, iconTint, RoundedCornerShape(8.dp))
            .clickable(
                enabled = enabled && canAuthenticate,
                onClick = {
                    val host = activity
                    if (host == null) {
                        onBiometricFailure()
                        return@clickable
                    }
                    showBiometricPrompt(
                        activity = host,
                        title = title,
                        subtitle = subtitle,
                        negativeButton = negative,
                        onSuccess = onBiometricSuccess,
                        onError = { errorCode, _ ->
                            // Backing out of the prompt is not a failed unlock; the
                            // PIN keypad stays available either way.
                            if (!isBiometricCancellation(errorCode)) onBiometricFailure()
                        }
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = iconContentDescription,
            tint = iconTint,
            modifier = Modifier.size(36.dp)
        )
    }
}

/** Biometric classes accepted by both the capability check and the prompt. */
private val BIOMETRIC_AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK

/** Returns the [BiometricManager] availability status for this device. */
fun biometricStatus(context: android.content.Context): Int =
    BiometricManager.from(context).canAuthenticate(BIOMETRIC_AUTHENTICATORS)

/** True for prompt error codes that mean the user dismissed the prompt. */
fun isBiometricCancellation(errorCode: Int): Boolean =
    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
        errorCode == BiometricPrompt.ERROR_CANCELED

/**
 * Shows the system biometric prompt. [onSuccess] fires only after the user has actually
 * authenticated with their fingerprint or face.
 *
 * [onError] receives the raw prompt error code; use [isBiometricCancellation] to tell a
 * user-initiated dismissal apart from a genuine failure.
 */
fun promptBiometricEnrollment(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButton: String,
    onSuccess: () -> Unit,
    onError: (Int, CharSequence) -> Unit
) = showBiometricPrompt(activity, title, subtitle, negativeButton, onSuccess, onError)

private fun showBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButton: String,
    onSuccess: () -> Unit,
    onError: (Int, CharSequence) -> Unit
) {
    val status = biometricStatus(activity)
    if (status != BiometricManager.BIOMETRIC_SUCCESS) {
        Log.w(TAG, "Biometric unavailable, status=$status")
        onError(status, "")
        return
    }

    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationFailed() {
                // A single non-matching scan; the prompt stays open for a retry.
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                Log.w(TAG, "Biometric prompt error $errorCode: $errString")
                onError(errorCode, errString)
            }
        }
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButton)
            .setAllowedAuthenticators(BIOMETRIC_AUTHENTICATORS)
            .build()
    )
}
