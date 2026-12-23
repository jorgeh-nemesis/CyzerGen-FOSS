package com.cyzer.cyzergen.ui.components

import com.cyzer.cyzergen.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.ui.theme.CyzerColors

/**
 * Two-tone "CyzerGen" wordmark — "Cyzer" in primary text and "Gen" in the
 * accent color, matching the Cyzer Pass lock screen. Shared by the app lock
 * screen and the PIN setup wizard so the brand reads identically everywhere.
 */
@Composable
fun CyzerGenWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 30.sp
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Cyzer",
            color = CyzerColors.TextPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize
        )
        Text(
            text = "Gen",
            color = CyzerColors.Accent,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize
        )
    }
}
