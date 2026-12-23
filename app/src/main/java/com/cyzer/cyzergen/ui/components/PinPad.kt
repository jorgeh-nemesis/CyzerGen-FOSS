package com.cyzer.cyzergen.ui.components

import com.cyzer.cyzergen.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.theme.CyzerColors

/**
 * Fixed 4x3 numeric keypad.
 *
 * This intentionally uses plain [Column]/[Row] layout instead of a
 * [androidx.compose.foundation.lazy.grid.LazyVerticalGrid]. The pad always has
 * twelve keys, and it is rendered inside vertically scrollable PIN screens;
 * a lazy vertical scroller nested in a scrollable parent is measured with
 * infinite height constraints and crashes with
 * "Vertically scrollable component was measured with an infinity maximum height constraints".
 */
@Composable
fun PinPad(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val clearLabel = stringResource(R.string.btn_clear)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KeyRow {
            DigitKey("1", enabled, onDigitClick)
            DigitKey("2", enabled, onDigitClick)
            DigitKey("3", enabled, onDigitClick)
        }
        KeyRow {
            DigitKey("4", enabled, onDigitClick)
            DigitKey("5", enabled, onDigitClick)
            DigitKey("6", enabled, onDigitClick)
        }
        KeyRow {
            DigitKey("7", enabled, onDigitClick)
            DigitKey("8", enabled, onDigitClick)
            DigitKey("9", enabled, onDigitClick)
        }
        KeyRow {
            TextKey(clearLabel, enabled, onClearClick)
            DigitKey("0", enabled, onDigitClick)
            DeleteKey(enabled, onDeleteClick)
        }
    }
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** Shared key cell; the clickable surface covers the whole 48dp+ target. */
@Composable
private fun RowScope.KeyCell(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CyzerColors.SurfaceElevated)
            .border(1.dp, CyzerColors.Outline, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun RowScope.DigitKey(digit: String, enabled: Boolean, onDigitClick: (String) -> Unit) {
    TextKey(digit, enabled) { onDigitClick(digit) }
}

@Composable
private fun RowScope.TextKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    KeyCell(enabled = enabled, onClick = onClick) {
        Text(
            text = label,
            color = CyzerColors.TextPrimary,
            fontSize = 24.sp,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
private fun RowScope.DeleteKey(enabled: Boolean, onClick: () -> Unit) {
    KeyCell(enabled = enabled, onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.btn_delete),
            tint = CyzerColors.TextPrimary
        )
    }
}
