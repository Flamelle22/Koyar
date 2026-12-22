package com.soft.koyar.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.R
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.components.NeonCard
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Refactored Home Screen in Dark Automotive Style (Mini Countryman / BMW Automotive App UI aesthetics).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val themeColors = LocalKoyarColors.current

    // Enforce Portrait mode for Home screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { }
    }

    val connectionState by viewModel.connectionState.collectAsState()
    val bikeState by viewModel.bikeState.collectAsState()

    val isRefreshing = connectionState is ConnectionState.Connecting

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.connect() },
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header
            // Top-left: BLE connection icon
            // Top-center: Text "My fantastic bike"
            // Top-right: NO ICON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bleIcon = when (connectionState) {
                    is ConnectionState.Connected -> Icons.Rounded.BluetoothConnected
                    is ConnectionState.Connecting -> Icons.AutoMirrored.Rounded.BluetoothSearching
                    else -> Icons.Rounded.BluetoothDisabled
                }

                val bleTint = when (connectionState) {
                    is ConnectionState.Connected -> themeColors.primary
                    is ConnectionState.Connecting -> Color(0xCCFFFFFF)
                    else -> Color(0x66FFFFFF)
                }

                IconButton(
                    onClick = { viewModel.connect() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = bleIcon,
                        contentDescription = "BLE Connection",
                        tint = bleTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "My fantastic bike",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                // Top-right: NO ICON
                Spacer(modifier = Modifier.size(48.dp))
            }

            // 2. Hero Vehicle & Background Circle
            HeroVehicleView()

            // 3. Card Grid Layout (2x2 + 4 Quick Action Row + 2x2)

            // Row 1 (Status Cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1 (Statut): Lock state (Verrouillé / Déverrouillé) with lock & checkmark icons
                NeonCard(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Statut",
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )

                            Icon(
                                imageVector = if (bikeState.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (bikeState.isLocked) Color(0xFFFF5252) else themeColors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (bikeState.isLocked) Color(0xFFFF5252) else Color(0xFF00FF66),
                                modifier = Modifier.size(16.dp)
                            )

                            Text(
                                text = if (bikeState.isLocked) "Verrouillé" else "Déverrouillé",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Card 2 (Distance): Displays distance traveled (%.1f km.format(bikeState.distance))
                NeonCard(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Distance",
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )

                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = null,
                                tint = themeColors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "%.1f km".format(bikeState.distance),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Row 2 (4 Quick Action Buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Button 1 (LOCK): Lock icon, sends S:LOCK
                NeonButton(
                    text = "LOCK",
                    icon = Icons.Rounded.Lock,
                    onClick = { viewModel.sendLock() },
                    isFilled = bikeState.isLocked,
                    modifier = Modifier.weight(1f)
                )

                // Button 2 (UNLOCK): Unlock icon, sends S:UNLOCK
                NeonButton(
                    text = "UNLOCK",
                    icon = Icons.Rounded.LockOpen,
                    onClick = { viewModel.sendUnlock() },
                    isFilled = !bikeState.isLocked,
                    modifier = Modifier.weight(1f)
                )

                // Button 3 (HORN): Horn icon, sends "C:H"
                NeonButton(
                    text = "HORN",
                    icon = Icons.Rounded.Campaign,
                    onClick = { viewModel.sendCustomCommand("C:H") },
                    modifier = Modifier.weight(1f)
                )

                // Button 4 (LIGHTS): Headlight icon, toggles Code (L:LOW) / Off (L:OFF)
                NeonButton(
                    text = "LIGHTS",
                    icon = Icons.Rounded.LightMode,
                    onClick = {
                        if (bikeState.isLightsOn) {
                            viewModel.sendCustomCommand("L:OFF")
                        } else {
                            viewModel.sendCustomCommand("L:LOW")
                        }
                    },
                    isFilled = bikeState.isLightsOn,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 3 (Feature Cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 3 (Vitesse): Replaces Climatisation. Displays current speed (%.1f km/h.format(bikeState.speed))
                NeonCard(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vitesse",
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )

                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = themeColors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "%.1f km/h".format(bikeState.speed),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Card 4 (Commandes): Replaces Commandes ("Accès au Dashboard"). Clicking this card navigates to Dashboard screen
                NeonCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToDashboard() }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Commandes",
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )

                            Icon(
                                imageVector = Icons.Rounded.Dashboard,
                                contentDescription = null,
                                tint = themeColors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Accès au Dashboard",
                                color = themeColors.primary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold
                            )

                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = themeColors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Hero vehicle composable rendering a large dark teal/cyan accent circle in background (#004D40 / #0D3834 dark teal gradient)
 * with the real Rockrider PNG bike image resting naturally over a dark ground curve with a realistic drop shadow beneath it.
 * Note: Clicking the bike does NOT open the Dashboard.
 */
@Composable
private fun HeroVehicleView(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f - 10f

            // 1. Large dark teal/cyan accent circle in background (#004D40 / #0D3834 dark teal gradient)
            val circleRadius = size.width * 0.38f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF004D40),
                        Color(0xFF0D3834),
                        Color(0x0008080C)
                    ),
                    center = Offset(centerX, centerY),
                    radius = circleRadius
                ),
                radius = circleRadius,
                center = Offset(centerX, centerY)
            )

            // 2. Realistic ground curve beneath the bike
            val groundY = centerY + size.height * 0.22f
            val groundPath = Path().apply {
                moveTo(centerX - size.width * 0.45f, groundY)
                quadraticTo(
                    centerX, groundY + 25f,
                    centerX + size.width * 0.45f, groundY
                )
            }
            drawPath(
                path = groundPath,
                color = Color(0x44000000),
                style = Stroke(width = 6f)
            )

            // 3. Realistic drop shadow beneath wheels
            val shadowWidth = size.width * 0.70f
            val shadowHeight = 24f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xBB000000),
                        Color(0x44000000),
                        Color.Transparent
                    ),
                    center = Offset(centerX, groundY + 10f),
                    radius = shadowWidth / 2f
                ),
                topLeft = Offset(centerX - shadowWidth / 2f, groundY - shadowHeight / 2f + 10f),
                size = Size(shadowWidth, shadowHeight)
            )
        }

        // 4. Real Rockrider PNG bike image
        Image(
            painter = painterResource(id = R.drawable.rockridersbgnew),
            contentDescription = "Rockrider Bike",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(190.dp)
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
