package com.soft.koyar.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.soft.koyar.ui.theme.LocalKoyarColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    var angle: Float,
    var radiusFraction: Float,
    var speed: Float,
    var size: Float,
    var alpha: Float,
    val phase: Float
)

/**
 * Custom Canvas rendering a "Dark Matter" particle cloud behind the bike.
 * - Disconnected: Compact, slow-moving particle cluster.
 * - Connected: Wider, dynamic rotating spherical particle cloud with glowing particles.
 */
@Composable
fun DarkMatterCanvas(
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalKoyarColors.current
    val accentColor = themeColors.primary

    // Generate 45 dynamic particles
    val particles = remember {
        List(45) {
            Particle(
                angle = Random.nextFloat() * 2f * Math.PI.toFloat(),
                radiusFraction = Random.nextFloat(),
                speed = 0.2f + Random.nextFloat() * 0.8f,
                size = 2f + Random.nextFloat() * 4f,
                alpha = 0.3f + Random.nextFloat() * 0.7f,
                phase = Random.nextFloat() * 2f * Math.PI.toFloat()
            )
        }
    }

    var time by remember { mutableFloatStateOf(0f) }

    // Continuous animation loop using frame time
    LaunchedEffect(Unit) {
        val startTime = System.nanoTime()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                time = (frameTimeNanos - startTime) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)

        // Radial Cloud Parameters
        val baseRadius = if (isConnected) size.minDimension * 0.42f else size.minDimension * 0.24f
        val rotationSpeed = if (isConnected) 0.8f else 0.2f

        // Draw central core glow
        val coreRadius = if (isConnected) 40f else 20f
        drawCircle(
            color = accentColor.copy(alpha = if (isConnected) 0.15f else 0.08f),
            radius = coreRadius * 2.5f,
            center = center
        )
        drawCircle(
            color = accentColor.copy(alpha = if (isConnected) 0.35f else 0.18f),
            radius = coreRadius,
            center = center
        )

        // Draw Particles
        for (particle in particles) {
            val dynamicAngle = particle.angle + time * rotationSpeed * particle.speed
            val expansionWave = sin(time * 2f + particle.phase) * 0.1f
            val r = (particle.radiusFraction + expansionWave).coerceIn(0.05f, 1.0f) * baseRadius

            val px = center.x + r * cos(dynamicAngle)
            val py = center.y + r * sin(dynamicAngle) * 0.7f // Slight vertical compression for isometric depth

            val pulsingAlpha = (particle.alpha * (0.6f + 0.4f * sin(time * 3f + particle.phase))).coerceIn(0.1f, 1f)

            // Outer glow
            drawCircle(
                color = accentColor.copy(alpha = pulsingAlpha * 0.3f),
                radius = particle.size * 2f,
                center = Offset(px, py)
            )
            // Core particle
            drawCircle(
                color = accentColor.copy(alpha = pulsingAlpha),
                radius = particle.size,
                center = Offset(px, py)
            )
        }
    }
}
