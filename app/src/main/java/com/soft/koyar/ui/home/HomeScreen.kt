package com.soft.koyar.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.data.model.ConnectionState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import com.soft.koyar.ui.components.IsometricBikePreview
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

/**
 * Home Screen (Portrait) in Dark Smoked Frosted Glass style.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    val presets by viewModel.presets.collectAsState()

    val isConnected = connectionState is ConnectionState.Connected
    val isRefreshing = connectionState is ConnectionState.Connecting

    var showSeparateLockButtons by remember { mutableStateOf(false) }
    var isScreensaverPreview by remember { mutableStateOf(false) }

    LaunchedEffect(showSeparateLockButtons) {
        if (showSeparateLockButtons) {
            delay(2000L)
            showSeparateLockButtons = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.connect() },
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HeaderIconsOnly(
                    connectionState = connectionState,
                    isLocked = bikeState.isLocked,
                    onBleIconClick = { viewModel.connect() },
                    onLockIconClick = { viewModel.sendToggleLock() }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    DarkMatterCanvas(
                        isConnected = isConnected || isScreensaverPreview,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .combinedClickable(
                                onClick = { onNavigateToDashboard() },
                                onLongClick = { isScreensaverPreview = !isScreensaverPreview }
                            )
                    ) {
                        IsometricBikePreview(
                            bikeState = if (isScreensaverPreview) {
                                bikeState.copy(speed = 25f, isLightsOn = true, isBrakeOn = false)
                            } else {
                                bikeState
                            }
                        )
                    }

                    if (isScreensaverPreview) {
                        Text(
                            text = "SCREENSAVER ROUTE PREVIEW MODE",
                            color = themeColors.primary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "RSSI: ${if (isConnected) "${bikeState.rssi} dBm" else "DISCONNECTED"}  •  DIST: %.1f KM".format(bikeState.distance),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = showSeparateLockButtons,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonButton(
                                text = "LOCK",
                                icon = Icons.Rounded.Lock,
                                onClick = {
                                    viewModel.sendLock()
                                    showSeparateLockButtons = false
                                },
                                isFilled = bikeState.isLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )

                            NeonButton(
                                text = "UNLOCK",
                                icon = Icons.Rounded.LockOpen,
                                onClick = {
                                    viewModel.sendUnlock()
                                    showSeparateLockButtons = false
                                },
                                isFilled = !bikeState.isLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !showSeparateLockButtons,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .combinedClickable(
                                    onClick = { viewModel.sendToggleLock() },
                                    onLongClick = { showSeparateLockButtons = true }
                                )
                        ) {
                            NeonButton(
                                text = if (bikeState.isLocked) "VERROUILLÉ [MAINZ 2s]" else "DÉVERROUILLÉ [MAINZ 2s]",
                                icon = if (bikeState.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                onClick = { viewModel.sendToggleLock() },
                                isFilled = bikeState.isLocked,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                themeColors.background.copy(alpha = 0.7f),
                                themeColors.background
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayPresets = if (presets.size == 4) presets else com.soft.koyar.data.local.SettingsRepository.DEFAULT_PRESETS

                    displayPresets.forEach { preset ->
                        val presetModifier = Modifier
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xEE161622), Color(0xBB0A0A10))
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(12.dp))
                            .clickable { viewModel.sendPresetCommand(preset.command) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)

                        Box(
                            modifier = presetModifier
                        ) {
                            Text(
                                text = preset.name.ifBlank { "Preset ${preset.id}" },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIconsOnly(
    connectionState: ConnectionState,
    isLocked: Boolean,
    onBleIconClick: () -> Unit,
    onLockIconClick: () -> Unit
) {
    val themeColors = LocalKoyarColors.current

    val bleIcon = when (connectionState) {
        is ConnectionState.Connected -> Icons.Rounded.BluetoothConnected
        is ConnectionState.Connecting -> Icons.AutoMirrored.Rounded.BluetoothSearching
        else -> Icons.Rounded.BluetoothDisabled
    }

    val bleTint = when (connectionState) {
        is ConnectionState.Connected -> themeColors.primary
        is ConnectionState.Connecting -> themeColors.textSecondary
        else -> themeColors.textSecondary.copy(alpha = 0.5f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clickable { onBleIconClick() }
                .padding(8.dp)
        ) {
            Icon(
                imageVector = bleIcon,
                contentDescription = "BLE Connection",
                tint = bleTint,
                modifier = Modifier.size(26.dp)
            )
        }

        Box(
            modifier = Modifier
                .clickable { onLockIconClick() }
                .padding(8.dp)
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = "Lock Status",
                tint = themeColors.primary,
                modifier = Modifier.size(26.dp)
            )
        }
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
