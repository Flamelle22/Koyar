package com.soft.koyar.ui.dashboard

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.soft.koyar.data.model.MediaState
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LightingGestureResult {
    LIGHT_LOW,
    LIGHT_HIGH,
    LIGHT_OFF,
    LIGHT_INHIBIT,
    TAP
}

fun calculateLightingGesture(
    deltaX: Float,
    deltaY: Float,
    durationMs: Long,
    minDragPx: Float
): LightingGestureResult {
    val distance = kotlin.math.hypot(deltaX, deltaY)
    val isVertical = kotlin.math.abs(deltaY) >= kotlin.math.abs(deltaX)

    if (distance > minDragPx && isVertical) {
        val isUp = deltaY < 0f
        val isShort = durationMs < 350L
        return if (isUp) {
            if (isShort) LightingGestureResult.LIGHT_LOW else LightingGestureResult.LIGHT_HIGH
        } else {
            if (isShort) LightingGestureResult.LIGHT_OFF else LightingGestureResult.LIGHT_INHIBIT
        }
    }
    return LightingGestureResult.TAP
}

/**
 * Dashboard Screen (Landscape / Full Screen) with Left-Handed Layout, Touch Zones, and Frosted Glass styling.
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

    BackHandler {
        onBackToHome()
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

    var feedbackText by remember { mutableStateOf<String?>(null) }
    val feedbackAlpha = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var feedbackJob by remember { mutableStateOf<Job?>(null) }

    fun triggerFeedback(text: String) {
        feedbackJob?.cancel()
        feedbackText = text
        feedbackJob = coroutineScope.launch {
            feedbackAlpha.snapTo(1f)
            feedbackAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1000)
            )
            feedbackText = null
        }
    }

    val density = LocalDensity.current
    val minDragPx = remember(density) { with(density) { 70.dp.toPx() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        DashboardMapView(
            modifier = Modifier.fillMaxSize(),
            speed = bikeState.speed
        )

        // Left 1/3 of screen = gesture zone for turn signal & lighting controls
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.33f)
                .align(Alignment.CenterStart)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startTime = System.currentTimeMillis()
                            val startPos = down.position
                            var endPos = startPos
                            val pointerId = down.id

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed) {
                                    break
                                }
                                endPos = change.position
                            }

                            val endTime = System.currentTimeMillis()
                            val durationMs = endTime - startTime
                            val deltaX = endPos.x - startPos.x
                            val deltaY = endPos.y - startPos.y

                            when (calculateLightingGesture(deltaX, deltaY, durationMs, minDragPx)) {
                                LightingGestureResult.LIGHT_LOW -> {
                                    viewModel.sendLightLow()
                                    triggerFeedback("CODE")
                                }
                                LightingGestureResult.LIGHT_HIGH -> {
                                    viewModel.sendLightHigh()
                                    triggerFeedback("PHARES")
                                }
                                LightingGestureResult.LIGHT_OFF -> {
                                    viewModel.sendLightOff()
                                    triggerFeedback("ÉTEINT")
                                }
                                LightingGestureResult.LIGHT_INHIBIT -> {
                                    viewModel.sendLightInhibit()
                                    triggerFeedback("INHIBITION")
                                }
                                LightingGestureResult.TAP -> {
                                    if (bikeState.turnSignal == "l") {
                                        viewModel.sendSignalStop()
                                    } else {
                                        viewModel.sendSignalLeft()
                                    }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (feedbackText != null && feedbackAlpha.value > 0f) {
                Text(
                    text = feedbackText!!,
                    color = Color.White.copy(alpha = feedbackAlpha.value),
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Right 1/3 of screen = toggle right turn signal (L:RIGHT)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.33f)
                .align(Alignment.CenterEnd)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (bikeState.turnSignal == "r") {
                        viewModel.sendSignalStop()
                    } else {
                        viewModel.sendSignalRight()
                    }
                }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Side: Turn Signal Active indicator
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = 24.dp, top = 8.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                if (leftSignalAlpha > 0.01f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Turn Signal Left",
                            tint = Color(0xFF00FF66).copy(alpha = leftSignalAlpha),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LEFT SIGNAL ACTIVE",
                            color = Color(0xFF00FF66).copy(alpha = leftSignalAlpha),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Right Side: Speed, Distance & Time, Media player (enlarged buttons, no text, no album art)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                if (rightSignalAlpha > 0.01f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "RIGHT SIGNAL ACTIVE",
                            color = Color(0xFF00FF66).copy(alpha = rightSignalAlpha),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Turn Signal Right",
                            tint = Color(0xFF00FF66).copy(alpha = rightSignalAlpha),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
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
                        fontSize = 42.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "KM/H",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.End) {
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

                    Column(horizontalAlignment = Alignment.End) {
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

                MultimediaControlSection(
                    mediaState = mediaState,
                    onPlayPauseToggle = { viewModel.togglePlayPause() },
                    onSkipPrevious = { viewModel.skipPrevious() },
                    onSkipNext = { viewModel.skipNext() }
                )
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

/**
 * Media player section with enlarged buttons, no text, and no album art.
 */
@Composable
private fun MultimediaControlSection(
    mediaState: MediaState,
    onPlayPauseToggle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val buttonBorderCol = Color(0x66FFFFFF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val btnBg = Color(0x99121218)

            // Previous button (enlarged)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(btnBg, shape)
                    .border(1.dp, buttonBorderCol, shape)
                    .clickable { onSkipPrevious() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous Track",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Play/Pause button (enlarged)
            val playBg = if (mediaState.isPlaying) Color(0xEE2A2A3C) else Color(0x99121218)
            val playBorderCol = if (mediaState.isPlaying) Color(0xFFFFFFFF) else buttonBorderCol

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(playBg, shape)
                    .border(1.dp, playBorderCol, shape)
                    .clickable { onPlayPauseToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play Pause",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Next button (enlarged)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(btnBg, shape)
                    .border(1.dp, buttonBorderCol, shape)
                    .clickable { onSkipNext() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next Track",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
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
