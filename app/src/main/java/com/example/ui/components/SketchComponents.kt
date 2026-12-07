package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hand-inked sketchbook sheet container: solid fountain-pen border with an offset ink shadow
 * and optional hairline inner ruling.
 */
@Composable
fun SketchSheet(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 2.5.dp,
    cornerRadius: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val shadowColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val offsetPx = shadowOffset.toPx()
                val radiusPx = cornerRadius.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(offsetPx, offsetPx),
                    size = size,
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
    ) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = shape,
                color = containerColor,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth(),
                content = {
                    androidx.compose.foundation.layout.Column(content = content)
                }
            )
        } else {
            Surface(
                shape = shape,
                color = containerColor,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth(),
                content = {
                    androidx.compose.foundation.layout.Column(content = content)
                }
            )
        }
    }
}

/**
 * Hand-drawn dashed ink rule used between sketched sections.
 */
@Composable
fun SketchDashedRule(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f)
        )
    }
}

/**
 * Sketchbook section divider with a pen-drawn diamond nib marker.
 */
@Composable
fun SketchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Canvas(modifier = Modifier.size(10.dp)) {
            val mid = size.width / 2f
            drawLine(accentColor, Offset(mid, 0f), Offset(size.width, mid), 1.6.dp.toPx())
            drawLine(accentColor, Offset(size.width, mid), Offset(mid, size.height), 1.6.dp.toPx())
            drawLine(accentColor, Offset(mid, size.height), Offset(0f, mid), 1.6.dp.toPx())
            drawLine(accentColor, Offset(0f, mid), Offset(mid, 0f), 1.6.dp.toPx())
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = accentColor
        )
        SketchDashedRule(modifier = Modifier.weight(1f))
    }
}
