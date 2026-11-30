package com.soft.koyar.ui.dashboard

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.soft.koyar.data.model.MediaState
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dashboard Screen (Landscape / Full Screen) in Dark Smoked Frosted Glass style.
 */
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeColors = LocalKoyarColors.current

    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }

        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        insetsController?.apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.syncClock()
    }

    val bikeState by viewModel.bikeState.collectAsState()
    val mediaState by viewModel.mediaState.collectAsState()

    val contact1 by viewModel.emergencyContact1.collectAsState()
    val contact2 by viewModel.emergencyContact2.collectAsState()
    val contact3 by viewModel.emergencyContact3.collectAsState()

    var isEmergencyBtnActive by remember { mutableStateOf(false) }
    var isEmergencyFullscreenView by remember { mutableStateOf(false) }

    BackHandler {
        if (isEmergencyFullscreenView) {
            isEmergencyFullscreenView = false
            isEmergencyBtnActive = false
        } else {
            onBackToHome()
        }
    }

    val brakeAlpha by animateFloatAsState(
        targetValue = if (bikeState.isBrakeOn) 0.9f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "BrakeHalo"
    )

    val leftSignalAlpha by animateFloatAsState(
        targetValue = if (bikeState.turnSignal == "l") 1.0f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "LeftSignal"
    )

    val rightSignalAlpha by animateFloatAsState(
        targetValue = if (bikeState.turnSignal == "r") 1.0f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "RightSignal"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        DashboardMapView(
            modifier = Modifier.fillMaxSize(),
            speed = bikeState.speed
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "SPEED",
                        color = themeColors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "%.1f".format(bikeState.speed),
                        color = themeColors.textPrimary,
                        fontSize = 38.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "KM/H",
                        color = themeColors.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DIST",
                            color = themeColors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "%.1f KM".format(bikeState.distance),
                            color = themeColors.textPrimary,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column {
                        Text(
                            text = "TIME",
                            color = themeColors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        RealTimeClock()
                    }
                }

                if (leftSignalAlpha > 0.01f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Turn Signal Left",
                            tint = Color(0xFF00FF66).copy(alpha = leftSignalAlpha),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LEFT SIGNAL",
                            color = Color(0xFF00FF66).copy(alpha = leftSignalAlpha),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                MultimediaControlSection(
                    mediaState = mediaState,
                    onPlayPauseToggle = { viewModel.togglePlayPause() },
                    onSkipPrevious = { viewModel.skipPrevious() },
                    onSkipNext = { viewModel.skipNext() }
                )
            }

            Spacer(modifier = Modifier.weight(0.8f))

            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LIGHTING",
                        color = themeColors.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeonButton(
                            text = "Code",
                            icon = Icons.Rounded.FlashOn,
                            onClick = { viewModel.sendLightLow() },
                            modifier = Modifier.weight(1f)
                        )

                        NeonButton(
                            text = "Phares",
                            icon = Icons.Rounded.FlashOn,
                            onClick = { viewModel.sendLightHigh() },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeonButton(
                            text = "Éteint",
                            icon = Icons.Rounded.FlashOff,
                            onClick = { viewModel.sendLightOff() },
                            modifier = Modifier.weight(1f)
                        )

                        NeonButton(
                            text = "Inhibe",
                            onClick = { viewModel.sendLightInhibit() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 1.dp,
                    color = Color(0x66FFFFFF)
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (rightSignalAlpha > 0.01f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "RIGHT SIGNAL",
                                color = Color(0xFF00FF66).copy(alpha = rightSignalAlpha),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Turn Signal Right",
                                tint = Color(0xFF00FF66).copy(alpha = rightSignalAlpha),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NeonButton(
                            text = "← L",
                            onClick = { viewModel.sendSignalLeft() },
                            modifier = Modifier.weight(1f)
                        )

                        EmergencyStopButton(
                            isEmergency = isEmergencyBtnActive,
                            onStopClick = { viewModel.sendSignalStop() },
                            onHold2sEmergency = { isEmergencyBtnActive = true },
                            onHold4sFullscreen = {
                                isEmergencyFullscreenView = true
                            },
                            modifier = Modifier.weight(1.8f)
                        )

                        NeonButton(
                            text = "R →",
                            onClick = { viewModel.sendSignalRight() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (brakeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFF1744).copy(alpha = brakeAlpha * 0.4f),
                                Color(0xFFFF1744).copy(alpha = brakeAlpha)
                            )
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = isEmergencyFullscreenView,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            EmergencyFullscreenOverlay(
                contact1 = contact1,
                contact2 = contact2,
                contact3 = contact3,
                onCallContact = { num -> viewModel.dialEmergencyContact(num) },
                onDismiss = {
                    isEmergencyFullscreenView = false
                    isEmergencyBtnActive = false
                }
            )
        }
    }
}

@Composable
private fun EmergencyStopButton(
    isEmergency: Boolean,
    onStopClick: () -> Unit,
    onHold2sEmergency: () -> Unit,
    onHold4sFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var holdDurationMs by remember { mutableStateOf(0L) }
    val shape = RoundedCornerShape(14.dp)

    val bgModifier = if (isEmergency) {
        Modifier.background(Color(0xFFFF1744), shape)
    } else {
        Modifier.background(
            brush = Brush.verticalGradient(
                listOf(Color(0xEE161622), Color(0xBB0A0A10))
            ),
            shape = shape
        )
    }

    val borderColor = if (isEmergency) Color(0xFFFF1744) else Color(0x66FFFFFF)
    val contentColor = Color.White

    Box(
        modifier = modifier
            .height(44.dp)
            .then(bgModifier)
            .border(1.dp, borderColor, shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        onStopClick()
                    },
                    onPress = {
                        val startTime = System.currentTimeMillis()
                        try {
                            awaitRelease()
                        } finally {
                            val elapsed = System.currentTimeMillis() - startTime
                            holdDurationMs = elapsed
                            if (elapsed >= 4000L) {
                                onHold4sFullscreen()
                            } else if (elapsed >= 2000L) {
                                onHold2sEmergency()
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isEmergency) Icons.Rounded.Warning else Icons.Rounded.Stop,
                contentDescription = "Stop Emergency",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isEmergency) "EMERGENCY" else "STOP",
                color = contentColor,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmergencyFullscreenOverlay(
    contact1: String,
    contact2: String,
    contact3: String,
    onCallContact: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFD32F2F))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Emergency Alert",
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )

            Text(
                text = "EMERGENCY MODE ACTIVE",
                color = Color.White,
                fontSize = 22.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Select contact to call directly (Hold 2s for Contact 3)",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            EmergencyContactRow(
                label = "CONTACT 1 (Direct Call)",
                number = contact1,
                onClick = { onCallContact(contact1) }
            )

            EmergencyContactRow(
                label = "CONTACT 2 (Direct Call)",
                number = contact2,
                onClick = { onCallContact(contact2) }
            )

            val contactShape = RoundedCornerShape(14.dp)
            val contactBorderColor = Color(0x66FFFFFF)
            val contactBg = Color(0xCC0E0E14)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(contactBg, contactShape)
                    .border(1.dp, contactBorderColor, contactShape)
                    .combinedClickable(
                        onClick = { },
                        onLongClick = { onCallContact(contact3) }
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CONTACT 3 (LONG PRESS 2s)",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = contact3.ifBlank { "Not set" },
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            NeonButton(
                text = "CANCEL EMERGENCY VIEW",
                onClick = onDismiss,
                isFilled = false,
                textColor = Color.White,
                borderColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmergencyContactRow(
    label: String,
    number: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val borderColor = Color(0x66FFFFFF)
    val bg = Color(0xCC0E0E14)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, shape)
            .border(1.dp, borderColor, shape)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = number.ifBlank { "Not set" },
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = "Call",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun RealTimeClock(modifier: Modifier = Modifier) {
    val themeColors = LocalKoyarColors.current
    var currentTime by remember { mutableStateOf(getFormattedTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = getFormattedTime()
            delay(1000L)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "Clock",
            tint = themeColors.textPrimary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = currentTime,
            color = themeColors.textPrimary,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MultimediaControlSection(
    mediaState: MediaState,
    onPlayPauseToggle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val borderCol = Color(0x66FFFFFF)
    val buttonBorderCol = Color(0x66FFFFFF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val albumArtBg = Color(0xCC0E0E14)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(albumArtBg, shape)
                        .border(1.dp, borderCol, shape),
                    contentAlignment = Alignment.Center
                ) {
                    if (mediaState.albumArtBitmap != null) {
                        Image(
                            bitmap = mediaState.albumArtBitmap.asImageBitmap(),
                            contentDescription = "Album Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Album Art",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = mediaState.trackTitle,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mediaState.artist,
                        color = Color(0xCCFFFFFF),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val btnBg = Color(0xCC0E0E14)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(btnBg, shape)
                        .border(1.dp, buttonBorderCol, shape)
                        .clickable { onSkipPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }

                val playBg = if (mediaState.isPlaying) Color(0xEE2A2A3C) else Color(0xCC0E0E14)
                val playBorderCol = if (mediaState.isPlaying) Color(0xFFFFFFFF) else buttonBorderCol

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(playBg, shape)
                        .border(1.dp, playBorderCol, shape)
                        .clickable { onPlayPauseToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play Pause",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }


                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(btnBg, shape)
                        .border(1.dp, buttonBorderCol, shape)
                        .clickable { onSkipNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Track",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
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

private fun getFormattedTime(): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return sdf.format(Date())
}
