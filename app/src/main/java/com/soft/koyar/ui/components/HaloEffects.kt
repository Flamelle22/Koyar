package com.soft.koyar.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.soft.koyar.data.model.BikeState

/**
 * Renders overlay glowing halo visual effects for turn signals (green on left/right edges)
 * and brake halo (red on bottom edge) with smooth fade-in / fade-out animations.
 */
@Composable
fun HaloEffectsOverlay(
    bikeState: BikeState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Main Screen Content
        content()

        // Turn Signal Pulsing Halo Animation (Green) at exactly 1.54 Hz (~649ms period)
        val infiniteTransition = rememberInfiniteTransition(label = "TurnSignalPulse")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 325, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "TurnSignalPulseAlpha"
        )

        val isLeftSignal = bikeState.turnSignal == "l"
        val isRightSignal = bikeState.turnSignal == "r"

        val leftAlpha by animateFloatAsState(
            targetValue = if (isLeftSignal) pulseAlpha else 0f,
            animationSpec = tween(durationMillis = 250),
            label = "LeftSignalAlpha"
        )

        val rightAlpha by animateFloatAsState(
            targetValue = if (isRightSignal) pulseAlpha else 0f,
            animationSpec = tween(durationMillis = 250),
            label = "RightSignalAlpha"
        )

        // Left Turn Signal Halo (Green #00FF66 / #00E65B)
        if (leftAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(90.dp)
                    .align(Alignment.CenterStart)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF00FF66).copy(alpha = leftAlpha),
                                Color(0xFF00FF66).copy(alpha = leftAlpha * 0.4f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Right Turn Signal Halo (Green #00FF66 / #00E65B)
        if (rightAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(90.dp)
                    .align(Alignment.CenterEnd)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF00FF66).copy(alpha = rightAlpha * 0.4f),
                                Color(0xFF00FF66).copy(alpha = rightAlpha)
                            )
                        )
                    )
            )
        }

        // Brake Halo (Red #FF1744 / #FF0033)
        val brakeAlpha by animateFloatAsState(
            targetValue = if (bikeState.isBrakeOn) 0.9f else 0f,
            animationSpec = tween(durationMillis = 200),
            label = "BrakeHaloAlpha"
        )

        if (brakeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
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
