package com.cyzer.cyzergen.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import com.cyzer.cyzergen.data.AuthManager
import kotlinx.coroutines.delay

/**
 * Remaining PIN lockout in milliseconds (0 when not locked out), refreshed twice a second
 * while a lockout is active and whenever the persisted attempt counter changes.
 */
@Composable
fun rememberLockoutRemaining(authManager: AuthManager): State<Long> {
    val attempts by authManager.failedAttempts.collectAsState()
    val remaining = remember { mutableLongStateOf(authManager.lockoutRemainingMillis()) }
    LaunchedEffect(attempts) {
        while (true) {
            val value = authManager.lockoutRemainingMillis()
            remaining.longValue = value
            if (value <= 0L) break
            delay(500L)
        }
    }
    return remaining
}

/** Formats a lockout duration as m:ss, rounding up so the display never reads 0:00 while locked. */
fun formatLockoutRemaining(millis: Long): String {
    val totalSeconds = (millis + 999L) / 1000L
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}
