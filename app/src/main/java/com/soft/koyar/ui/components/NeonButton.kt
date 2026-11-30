package com.soft.koyar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dark Smoked Frosted Glass Button with RoundedCornerShape(14.dp), 1px translucent white border,
 * clean white text/icons, and subtle gradient fill.
 */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    textColor: Color? = null,
    icon: ImageVector? = null,
    isFilled: Boolean = false,
    enabled: Boolean = true,
    cutCornerSize: Dp = 0.dp, // Kept for API compatibility if called with cutCornerSize
    paddingValues: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val shape = RoundedCornerShape(14.dp)

    val activeBorderColor = when {
        borderColor != null -> borderColor
        isFilled || isPressed -> Color(0xFFFFFFFF)
        else -> Color(0x66FFFFFF)
    }

    val currentBorderColor = when {
        !enabled -> Color(0x33FFFFFF)
        else -> activeBorderColor
    }

    val contentColor = when {
        !enabled -> Color(0x66FFFFFF)
        textColor != null -> textColor
        else -> Color(0xFFFFFFFF)
    }

    val modernBg = when {
        !enabled -> Color(0x440E0E14)
        isPressed || isFilled -> Color(0xEE2A2A3C)
        else -> null
    }

    val boxModifier = if (modernBg != null) {
        modifier.background(modernBg, shape)
    } else {
        modifier.background(
            brush = Brush.verticalGradient(
                listOf(Color(0xEE161622), Color(0xBB0A0A10))
            ),
            shape = shape
        )
    }

    Box(
        modifier = boxModifier
            .border(1.dp, currentBorderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(paddingValues),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }

            Text(
                text = text,
                color = contentColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}
