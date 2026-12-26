package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.cyzerHazedGlass
import dev.chrisbanes.haze.HazeState

data class NistItem(val title: String, val body: String)

@Composable
fun NistScreen(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    cardHazeState: HazeState
) {
    val nistItems = listOf(
        NistItem(stringResource(R.string.nist_title_1), stringResource(R.string.nist_body_1)),
        NistItem(stringResource(R.string.nist_title_2), stringResource(R.string.nist_body_2)),
        NistItem(stringResource(R.string.nist_title_3), stringResource(R.string.nist_body_3))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(nistItems) { item ->
            val shape = MaterialTheme.shapes.large
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .cyzerHazedGlass(cardHazeState, shape),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = shape,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, color = CyzerColors.Accent, style = MaterialTheme.typography.titleMedium)
                    Text(item.body, color = CyzerColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
