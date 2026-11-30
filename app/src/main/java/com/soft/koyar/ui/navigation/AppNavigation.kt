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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
 * Features 3-tab Bottom Navigation Bar ("Home", "Studio", "Personnalisation") in Dark Smoked Frosted Glass style.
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
                            ThreeTabBottomNavBar(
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
 * Bottom Navigation Bar with ONLY 3 tabs: "Home", "Studio", "Personnalisation" in Dark Smoked Frosted Glass style.
 */
@Composable
private fun ThreeTabBottomNavBar(
    currentScreen: Screen,
    onSelectTab: (Screen) -> Unit
) {
    val dividerColor = Color(0x66FFFFFF)
    val navBg = Color(0xEE0E0E14)

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = dividerColor
        )
        NavigationBar(
            containerColor = navBg,
            contentColor = Color.White,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val items = listOf(
                NavTabItem(Screen.Home, "Home", Icons.AutoMirrored.Rounded.DirectionsBike),
                NavTabItem(Screen.Studio, "Studio", Icons.Rounded.GridView),
                NavTabItem(Screen.Personalization, "Personnalisation", Icons.Rounded.Tune)
            )

            items.forEach { tab ->
                val isSelected = currentScreen == tab.screen || (tab.screen == Screen.Personalization && currentScreen == Screen.Dev)
                val itemShape = RoundedCornerShape(14.dp)
                val selectedBg = Color(0xEE2A2A3C)
                val selectedBorder = Color(0x99FFFFFF)

                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab.screen) },
                    icon = {
                        Box(
                            modifier = if (isSelected) {
                                Modifier
                                    .background(selectedBg, itemShape)
                                    .border(1.dp, selectedBorder, itemShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            } else Modifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (isSelected) Color.White else Color(0x99FFFFFF)
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tab.label,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    },
                    label = null,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color.Transparent,
                        selectedIconColor = Color.White,
                        unselectedIconColor = Color(0x99FFFFFF)
                    )
                )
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
                .background(Color(0xFFD32F2F), RoundedCornerShape(16.dp))
                .border(2.dp, Color.White, RoundedCornerShape(16.dp))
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
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )

                Text(
                    text = "URGENCE DÉTECTÉE !",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Appel automatique du $phoneNumber dans $secondsRemaining s...",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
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
                    borderColor = Color.White,
                    textColor = Color.Black,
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
