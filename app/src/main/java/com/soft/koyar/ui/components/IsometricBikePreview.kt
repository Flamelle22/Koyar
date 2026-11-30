package com.soft.koyar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.ui.theme.PureBlack
import com.soft.koyar.ui.theme.PureWhite
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas composable rendering an ultra-minimalist modern geometric bike schema.
 * Features clear frame geometry, handlebar, saddle, wheels with spokes.
 * Dynamically emits bright white front beam when [BikeState.isLightsOn] (`light:true`)
 * and glowing red/white stop light aura when [BikeState.isBrakeOn] (`break:true`).
 */
@Composable
fun IsometricBikePreview(
    bikeState: BikeState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(PureBlack, CutCornerShape(0.dp))
            .border(1.dp, PureWhite, CutCornerShape(0.dp))
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f + 10f

            // 1. Draw Minimalist Grid Floor
            drawMinimalGrid(centerX, centerY)

            // 2. Draw Dynamic Front Headlight Beam (emitting bright white beam when light:true)
            if (bikeState.isLightsOn) {
                drawFrontLightBeam(centerX, centerY)
            }

            // 3. Draw Dynamic Rear Brake Stop Light (glowing red/white when break:true)
            if (bikeState.isBrakeOn) {
                drawRearBrakeStopLight(centerX, centerY)
            }

            // 4. Draw Geometric Minimalist Bike Schema with Spokes
            drawGeometricBikeSchema(centerX, centerY)

            // 5. Draw Lock Shield Indicator
            drawLockIndicator(centerX, centerY, bikeState.isLocked)
        }

        // Status Tag Overlay
        val statusText = when {
            bikeState.isSirenOn -> "SIREN ACTIVE"
            bikeState.isLocked -> "LOCKED"
            else -> "UNLOCKED"
        }

        Text(
            text = statusText,
            color = PureWhite,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(PureBlack, CutCornerShape(0.dp))
                .border(1.dp, PureWhite, CutCornerShape(0.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun DrawScope.drawMinimalGrid(centerX: Float, centerY: Float) {
    val gridRadius = 130f
    val step = 26f
    val gridColor = Color.White.copy(alpha = 0.12f)

    for (i in -4..4) {
        val offset = i * step
        drawLine(
            color = gridColor,
            start = Offset(centerX - gridRadius + offset, centerY - (gridRadius - offset) * 0.4f),
            end = Offset(centerX + gridRadius + offset, centerY + (gridRadius + offset) * 0.4f),
            strokeWidth = 1f
        )
        drawLine(
            color = gridColor,
            start = Offset(centerX - gridRadius - offset, centerY + (gridRadius - offset) * 0.4f),
            end = Offset(centerX + gridRadius - offset, centerY - (gridRadius + offset) * 0.4f),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawFrontLightBeam(centerX: Float, centerY: Float) {
    val hlX = centerX + 55f
    val hlY = centerY - 42f

    // Bright White Beam Polygon
    val beamPath = Path().apply {
        moveTo(hlX, hlY)
        lineTo(hlX + 175f, hlY - 40f)
        lineTo(hlX + 190f, hlY + 35f)
        lineTo(hlX + 40f, hlY + 35f)
        close()
    }

    val beamBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.95f),
            Color.White.copy(alpha = 0.35f),
            Color.Transparent
        ),
        start = Offset(hlX, hlY),
        end = Offset(hlX + 190f, hlY)
    )

    drawPath(path = beamPath, brush = beamBrush)

    // Concentric bright white focal rays
    for (i in -3..3) {
        drawLine(
            color = Color.White.copy(alpha = 0.9f),
            start = Offset(hlX, hlY),
            end = Offset(hlX + 175f, hlY + i * 12f),
            strokeWidth = 1.5f
        )
    }

    // Headlight Lens Core Glow
    drawCircle(
        color = Color.White,
        radius = 6f,
        center = Offset(hlX, hlY)
    )
}

private fun DrawScope.drawRearBrakeStopLight(centerX: Float, centerY: Float) {
    val rearX = centerX - 54f
    val rearY = centerY - 38f
    val stopRed = Color(0xFFFF2222)

    // Concentric glowing stop light rings (Red & White core)
    for (r in 1..5) {
        drawCircle(
            color = if (r == 1) Color.White else stopRed.copy(alpha = 0.9f / r),
            radius = r * 7f,
            center = Offset(rearX, rearY),
            style = Stroke(width = 2.5f)
        )
    }

    // Dynamic expanding rear stop light beam rays
    for (i in -3..3) {
        drawLine(
            color = if (i == 0) Color.White else stopRed,
            start = Offset(rearX, rearY),
            end = Offset(rearX - 55f, rearY + i * 9f),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawGeometricBikeSchema(centerX: Float, centerY: Float) {
    val rearWheel = Offset(centerX - 65f, centerY + 10f)
    val frontWheel = Offset(centerX + 65f, centerY - 15f)
    val bottomBracket = Offset(centerX - 10f, centerY + 5f)
    val seatPost = Offset(centerX - 35f, centerY - 45f)
    val seatSaddle = Offset(centerX - 38f, centerY - 55f)
    val headTube = Offset(centerX + 40f, centerY - 40f)
    val handlebars = Offset(centerX + 42f, centerY - 58f)

    // 1. Wheels with Spokes
    drawWheelWithSpokes(rearWheel, radius = 30f)
    drawWheelWithSpokes(frontWheel, radius = 30f)

    // 2. Frame Tubes (Sharp geometric PureWhite lines)
    val framePath = Path().apply {
        // Chain stay (rear hub to bottom bracket)
        moveTo(rearWheel.x, rearWheel.y)
        lineTo(bottomBracket.x, bottomBracket.y)
        // Seat tube (bottom bracket to seat post node)
        lineTo(seatPost.x, seatPost.y)
        // Seat stay (seat post node to rear hub)
        lineTo(rearWheel.x, rearWheel.y)
        // Down tube (bottom bracket to head tube node)
        moveTo(bottomBracket.x, bottomBracket.y)
        lineTo(headTube.x, headTube.y)
        // Top tube (seat post node to head tube node)
        moveTo(seatPost.x, seatPost.y)
        lineTo(headTube.x, headTube.y)
        // Fork (head tube node to front wheel hub)
        moveTo(headTube.x, headTube.y)
        lineTo(frontWheel.x, frontWheel.y)
        // Stem (head tube node to handlebars)
        moveTo(headTube.x, headTube.y)
        lineTo(handlebars.x, handlebars.y)
        // Seat post tube (seat node to saddle)
        moveTo(seatPost.x, seatPost.y)
        lineTo(seatSaddle.x, seatSaddle.y)
    }

    drawPath(
        path = framePath,
        color = PureWhite,
        style = Stroke(width = 3f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
    )

    // Handlebar bar & grips
    drawLine(
        color = PureWhite,
        start = Offset(handlebars.x - 14f, handlebars.y + 4f),
        end = Offset(handlebars.x + 14f, handlebars.y - 4f),
        strokeWidth = 3f
    )

    // Sleek Saddle Geometry
    val saddlePath = Path().apply {
        moveTo(seatSaddle.x - 14f, seatSaddle.y + 2f)
        lineTo(seatSaddle.x + 10f, seatSaddle.y - 4f)
        lineTo(seatSaddle.x - 2f, seatSaddle.y - 7f)
        close()
    }
    drawPath(saddlePath, color = PureWhite)

    // Crankset / Pedal Assembly
    drawCircle(color = PureWhite, radius = 8f, center = bottomBracket, style = Stroke(width = 2f))
    drawLine(
        color = PureWhite,
        start = Offset(bottomBracket.x - 6f, bottomBracket.y - 8f),
        end = Offset(bottomBracket.x + 6f, bottomBracket.y + 8f),
        strokeWidth = 2f
    )

    // Joint Nodes
    val nodes = listOf(rearWheel, frontWheel, bottomBracket, seatPost, headTube, handlebars)
    for (node in nodes) {
        drawCircle(color = PureWhite, radius = 4f, center = node)
        drawCircle(color = PureBlack, radius = 2f, center = node)
    }
}

private fun DrawScope.drawWheelWithSpokes(center: Offset, radius: Float) {
    // Outer Rim
    drawCircle(
        color = PureWhite,
        radius = radius,
        center = center,
        style = Stroke(width = 2.5f)
    )

    // Inner Hub
    drawCircle(
        color = PureWhite,
        radius = 4f,
        center = center
    )

    // 8 Spokes Radiating from Hub to Rim
    val numSpokes = 8
    val spokeColor = Color.White.copy(alpha = 0.5f)
    for (i in 0 until numSpokes) {
        val angle = i * (2 * Math.PI / numSpokes)
        val endX = center.x + radius * cos(angle).toFloat()
        val endY = center.y + (radius * 0.6f) * sin(angle).toFloat()
        drawLine(
            color = spokeColor,
            start = center,
            end = Offset(endX, endY),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawLockIndicator(centerX: Float, centerY: Float, isLocked: Boolean) {
    val shieldPath = Path()
    val radius = 72f
    val sides = 6
    for (i in 0 until sides) {
        val angle = i * (2 * Math.PI / sides) - Math.PI / 2
        val x = centerX + radius * cos(angle).toFloat()
        val y = centerY - 10f + (radius * 0.55f) * sin(angle).toFloat()
        if (i == 0) shieldPath.moveTo(x, y) else shieldPath.lineTo(x, y)
    }
    shieldPath.close()

    drawPath(
        path = shieldPath,
        color = PureWhite,
        style = Stroke(
            width = 1.5f,
            pathEffect = if (isLocked) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    )
}
