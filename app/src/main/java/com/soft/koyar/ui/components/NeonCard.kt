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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Premium Dark Smoked Glass Container / Card with 1px fine translucent white border and 16.dp rounded corners
 * (Mini Countryman / BMW Automotive UI aesthetics).
 */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val actualBorderColor = borderColor ?: Color(0x38FFFFFF)
    val actualBgColor = backgroundColor ?: Color(0xEE14141A)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(actualBgColor, shape)
            .border(borderWidth, actualBorderColor, shape)
            .padding(contentPadding),
        content = content
    )
}
