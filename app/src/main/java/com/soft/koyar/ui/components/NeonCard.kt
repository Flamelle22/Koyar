package com.soft.koyar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dark Smoked Frosted Glass Container / Card with 1px translucent white border and 16.dp rounded corners.
 */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    borderWidth: Dp = 1.dp,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val actualBorderColor = borderColor ?: Color(0x66FFFFFF)

    val cardModifier = if (backgroundColor == null) {
        modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    listOf(Color(0xEE161622), Color(0xBB0A0A10))
                ),
                shape = shape
            )
    } else {
        modifier
            .fillMaxWidth()
            .background(backgroundColor, shape)
    }

    Box(
        modifier = cardModifier
            .border(borderWidth, actualBorderColor, shape)
            .padding(contentPadding),
        content = content
    )
}
