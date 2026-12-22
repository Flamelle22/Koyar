package com.soft.koyar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.soft.koyar.R
import com.soft.koyar.data.model.BikeState

/**
 * Preview composable rendering the real lime/neon Rockrider mountain bike image
 * styled with a subtle drop glow behind it, along with headlight and brake light aura effects.
 */
@Composable
fun IsometricBikePreview(
    bikeState: BikeState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp),
        contentAlignment = Alignment.Center
    ) {
        // 1. Subtle drop glow & dynamic lighting Canvas layer behind bike
        Canvas(modifier = Modifier.matchParentSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f + 10f

            // Lime / Neon Yellow Drop Glow behind bike image
            val glowRadius = size.width * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFBCE22B).copy(alpha = if (bikeState.isLocked) 0.18f else 0.40f),
                        Color(0xFFBCE22B).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(centerX, centerY)
            )

            // Dynamic Front Headlight Beam (when lights: true)
            if (bikeState.isLightsOn) {
                val hlX = centerX + size.width * 0.26f
                val hlY = centerY - 20f

                drawCircle(
                    color = Color.White,
                    radius = 8f,
                    center = Offset(hlX, hlY)
                )

                val beamPath = Path().apply {
                    moveTo(hlX, hlY)
                    lineTo(hlX + 170f, hlY - 35f)
                    lineTo(hlX + 190f, hlY + 35f)
                    close()
                }

                drawPath(
                    path = beamPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        startX = hlX,
                        endX = hlX + 190f
                    )
                )
            }

            // Dynamic Rear Stop Light Glow (when break: true)
            if (bikeState.isBrakeOn) {
                val rearX = centerX - size.width * 0.28f
                val rearY = centerY - 15f
                val stopRed = Color(0xFFFF1744)

                drawCircle(
                    color = Color.White,
                    radius = 6f,
                    center = Offset(rearX, rearY)
                )
                drawCircle(
                    color = stopRed.copy(alpha = 0.9f),
                    radius = 16f,
                    center = Offset(rearX, rearY)
                )
                drawCircle(
                    color = stopRed.copy(alpha = 0.35f),
                    radius = 32f,
                    center = Offset(rearX, rearY)
                )
            }
        }

        // 2. High-Resolution Real Lime/Neon Rockrider Mountain Bike Image
        Image(
            painter = painterResource(id = R.drawable.rockridersbgnew),
            contentDescription = "Lime Neon Rockrider Mountain Bike",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(190.dp)
        )
    }
}
