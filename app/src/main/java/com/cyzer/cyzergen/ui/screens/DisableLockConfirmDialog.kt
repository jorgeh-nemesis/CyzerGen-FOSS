package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.AuthManager
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.PinEntry
import kotlinx.coroutines.launch

@Composable
fun DisableLockConfirmDialog(
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit,
    preferencesManager: PreferencesManager
) {
    val coroutineScope = rememberCoroutineScope()
    var pinEntryBuffer by remember { mutableStateOf("") }
    var errorState by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    val authManager = preferencesManager.authManager
    val failedAttempts by authManager.failedAttempts.collectAsState()
    val isLockedOut = failedAttempts >= AuthManager.MAX_FAILED_ATTEMPTS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_confirm_identity_title), fontFamily = FontFamily.Monospace) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.dialog_confirm_identity_body), fontFamily = FontFamily.Monospace)

                PinEntry(
                    value = pinEntryBuffer,
                    onValueChange = { newValue ->
                        pinEntryBuffer = newValue
                        errorState = false
                    },
                    enabled = !isVerifying && !isLockedOut,
                    isError = errorState,
                    dotSize = 12.dp,
                    dotCount = 6
                )

                when {
                    isVerifying -> Text(
                        text = stringResource(R.string.lock_processing),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    isLockedOut -> Text(
                        text = stringResource(R.string.lock_too_many_attempts),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isVerifying && !isLockedOut) {
                        isVerifying = true
                        coroutineScope.launch {
                            try {
                                if (authManager.verify(pinEntryBuffer)) {
                                    onConfirmed()
                                } else {
                                    errorState = true
                                    pinEntryBuffer = ""
                                }
                            } finally {
                                isVerifying = false
                            }
                        }
                    }
                },
                enabled = pinEntryBuffer.length >= 4 && !isVerifying && !isLockedOut
            ) {
                Text(stringResource(R.string.btn_confirm), fontFamily = FontFamily.Monospace)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), fontFamily = FontFamily.Monospace)
            }
        },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.Inherit)
    )
}
