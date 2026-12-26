package com.cyzer.cyzergen.ui.screens

import com.cyzer.cyzergen.ui.theme.InterFontFamily
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.cyzer.cyzergen.ui.theme.cyzerLockAmbientBackground
import com.cyzer.cyzergen.ui.theme.rememberGlassEnabled
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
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
    val glassEnabled = rememberGlassEnabled()
    val hazeState = rememberHazeState()
    // Separate state for the cards: they frost the soft ambient blooms painted behind
    // the screen so they read as frosted glass rather than flat plastic sheen.
    val cardHazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            Column(
                modifier = if (glassEnabled) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = CyzerColors.GlassBarFill,
                            blurRadius = 24.dp,
                            tint = HazeTint(CyzerColors.Background.copy(alpha = 0.45f))
                        )
                    )
                } else {
                    Modifier
                }
            ) {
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
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    modifier = if (glassEnabled) {
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = CyzerColors.GlassCardFill,
                                    blurRadius = 22.dp,
                                    tint = HazeTint(CyzerColors.Background.copy(alpha = 0.4f))
                                )
                            )
                            .border(1.dp, CyzerColors.GlassLayerBorder, RoundedCornerShape(14.dp))
                    } else {
                        Modifier
                    },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = if (glassEnabled) Color.Transparent else CyzerColors.SurfaceHighlight,
                    contentColor = CyzerColors.TextPrimary,
                    actionColor = CyzerColors.Accent
                )
            }
        },
        containerColor = Color.Transparent
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Backdrop captured by the cards' Haze: obsidian canvas + soft signal blooms.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassEnabled) Modifier.hazeSource(cardHazeState) else Modifier)
                    .cyzerLockAmbientBackground()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassEnabled) Modifier.hazeSource(hazeState) else Modifier)
            ) {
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
                    0 -> GeneratorScreen(
                        preferencesManager = preferencesManager,
                        snackbarHostState = snackbarHostState,
                        contentPadding = padding,
                        cardHazeState = cardHazeState
                    )
                    1 -> NistScreen(
                        contentPadding = padding,
                        cardHazeState = cardHazeState
                    )
                }
            }
            }
        }
    }
}
