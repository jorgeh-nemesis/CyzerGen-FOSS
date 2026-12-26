package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.theme.CyzerColors
import com.cyzer.cyzergen.ui.theme.CyzerGreen
import com.cyzer.cyzergen.ui.theme.DarkSlate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(preferencesManager: PreferencesManager) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabLabels = listOf(stringResource(R.string.tab_generator), stringResource(R.string.tab_nist))
    val neonGreen = CyzerGreen
    val darkBackground = DarkSlate
    val coroutineScope = rememberCoroutineScope()
    
    var isTogglingLocale by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "CyzerGen",
                        color = neonGreen,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (!isTogglingLocale) {
                                isTogglingLocale = true
                                coroutineScope.launch {
                                    val current = preferencesManager.selectedLocale.first()
                                    val new = if (current == "en") "pt-BR" else "en"
                                    preferencesManager.setSelectedLocale(new)
                                    isTogglingLocale = false
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = stringResource(R.string.lbl_lang_toggle),
                            tint = neonGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = neonGreen,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = neonGreen
                        )
                    }
                },
                divider = { HorizontalDivider(color = CyzerColors.Outline) }
            ) {
                tabLabels.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                fontFamily = InterFontFamily,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        selectedContentColor = neonGreen,
                        unselectedContentColor = Color.Gray
                    )
                }
            }
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(animationSpec = tween(180, easing = FastOutSlowInEasing)) { it / 4 })
                        .togetherWith(fadeOut(animationSpec = tween(120)))
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> GeneratorScreen(preferencesManager)
                    1 -> NistScreen()
                }
            }
        }
    }
}
