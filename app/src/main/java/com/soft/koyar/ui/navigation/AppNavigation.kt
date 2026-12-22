package com.soft.koyar.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.ui.components.HaloEffectsOverlay
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.dashboard.DashboardScreen
import com.soft.koyar.ui.dev.DevScreen
import com.soft.koyar.ui.home.HomeScreen
import com.soft.koyar.ui.personalization.PersonalizationScreen
import com.soft.koyar.ui.studio.StudioScreen
import com.soft.koyar.ui.theme.KoyarTheme
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Main Navigation host managing transitions between Home, Studio, Personnalisation, Dev, and Dashboard screens.
 * Features Floating Dark Smoked Glass Bottom Navigation Bar with Active Accent Pill under selected tab.
 */
@Composable
fun AppNavigation(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val appTheme by viewModel.appTheme.collectAsState()
    val bikeState by viewModel.bikeState.collectAsState()

    val emergencyActive by viewModel.emergencyCountdownActive.collectAsState()
    val emergencySeconds by viewModel.emergencyCountdownSeconds.collectAsState()
    val emergencyContact1 by viewModel.emergencyContact1.collectAsState()

    KoyarTheme(appTheme = appTheme) {
        val themeColors = LocalKoyarColors.current
        val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
        val currentScreen = backStack.lastOrNull() ?: Screen.Home

        // Handle system back button when stack > 1
        BackHandler(enabled = backStack.size > 1) {
            backStack.removeLastOrNull()
        }

        val showBottomBar = currentScreen != Screen.Dashboard

        Box(modifier = modifier.fillMaxSize()) {
            HaloEffectsOverlay(bikeState = bikeState) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = themeColors.background,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = fadeIn() + slideInHorizontally { it },
                            exit = fadeOut() + slideOutHorizontally { it }
                        ) {
                            FloatingBottomNavBar(
                                currentScreen = currentScreen,
                                onSelectTab = { targetScreen ->
                                    if (currentScreen != targetScreen) {
                                        backStack.clear()
                                        backStack.add(targetScreen)
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally { width -> width }) togetherWith
                                        (fadeOut() + slideOutHorizontally { width -> -width })
                            },
                            label = "ScreenTransition"
                        ) { screen ->
                            when (screen) {
                                is Screen.Home -> {
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onNavigateToDashboard = {
                                            backStack.add(Screen.Dashboard)
                                        }
                                    )
                                }

                                is Screen.Studio -> {
                                    StudioScreen(
                                        viewModel = viewModel
                                    )
                                }

                                is Screen.Personalization -> {
                                    PersonalizationScreen(
                                        viewModel = viewModel,
                                        onNavigateToDev = {
                                            backStack.add(Screen.Dev)
                                        }
                                    )
                                }

                                is Screen.Dev -> {
                                    DevScreen(
                                        viewModel = viewModel
                                    )
                                }

                                is Screen.Dashboard -> {
                                    DashboardScreen(
                                        viewModel = viewModel,
                                        onBackToHome = {
                                            backStack.removeLastOrNull()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TOP-LEVEL 5-SECOND EMERGENCY COUNTDOWN OVERLAY
            AnimatedVisibility(
                visible = emergencyActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                EmergencyCountdownAlertOverlay(
                    secondsRemaining = emergencySeconds,
                    phoneNumber = emergencyContact1,
                    onCancel = { viewModel.cancelEmergencyCountdown() }
                )
            }
        }
    }
}

/**
 * Floating Dark Smoked Glass Bottom Navigation Bar with Active Accent Pill under selected tab.
 */
@Composable
private fun FloatingBottomNavBar(
    currentScreen: Screen,
    onSelectTab: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalKoyarColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xEE14141A), shape)
                .border(1.dp, Color(0x38FFFFFF), shape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                NavTabItem(Screen.Home, "Home", Icons.AutoMirrored.Rounded.DirectionsBike),
                NavTabItem(Screen.Studio, "Studio", Icons.Rounded.GridView),
                NavTabItem(Screen.Personalization, "Personnalisation", Icons.Rounded.Tune)
            )

            items.forEach { tab ->
                val isSelected = currentScreen == tab.screen || (tab.screen == Screen.Personalization && currentScreen == Screen.Dev)

                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab.screen) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) themeColors.primary else Color(0x99FFFFFF),
                            modifier = Modifier.size(22.dp)
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Active Accent Pill under selected tab
                    if (isSelected) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .background(themeColors.primary, RoundedCornerShape(2.dp))
                        )
                    } else {
                        Spacer(modifier = Modifier.height(7.dp))
                    }
                }
            }
        }
    }
}

/**
 * 5-second Emergency Countdown Alert Overlay with cancel button.
 */
@Composable
private fun EmergencyCountdownAlertOverlay(
    secondsRemaining: Int,
    phoneNumber: String,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(enabled = false) { }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(Color(0xEE14141A), RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFFFF5252), RoundedCornerShape(16.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Warning",
                    tint = Color(0xFFFF5252),
                    modifier = Modifier.size(48.dp)
                )

                Text(
                    text = "URGENCE DÉTECTÉE !",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Appel automatique du $phoneNumber dans $secondsRemaining s...",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = secondsRemaining.toString(),
                    color = Color.White,
                    fontSize = 48.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                NeonButton(
                    text = "ANNULER L'APPEL D'URGENCE",
                    onClick = onCancel,
                    isFilled = true,
                    borderColor = Color(0xFFFF5252),
                    textColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )
            }
        }
    }
}

private data class NavTabItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)
