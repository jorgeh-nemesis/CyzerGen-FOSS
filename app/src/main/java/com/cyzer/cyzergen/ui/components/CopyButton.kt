package com.cyzer.cyzergen.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.theme.CyzerColors
import kotlinx.coroutines.delay

/**
 * Copy control that mirrors Cyzer Pass's pattern: on press it fires a light
 * haptic, morphs the copy icon into a checkmark for ~1.2s, and tints it accent.
 * No toast/snackbar — the icon itself is the confirmation.
 */
@Composable
fun CopyButton(
    enabled: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var copied by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(copied) {
        if (copied) {
            delay(1200)
            copied = false
        }
    }

    OutlinedButton(
        onClick = {
            onCopy()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            copied = true
        },
        enabled = enabled,
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Crossfade(targetState = copied, label = "copyIcon") { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = stringResource(R.string.copy_password),
                    tint = if (isCopied) CyzerColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = if (copied) stringResource(R.string.copied) else stringResource(R.string.btn_copy),
                fontWeight = FontWeight.Bold,
                color = if (copied) CyzerColors.Accent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
