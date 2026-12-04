package com.pocketpilot.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

/**
 * Vector PocketPilot AI brand mark matching the app icon:
 * Forest green rounded square with cream 'P', leaf accent, and three ascending growth bars.
 */
@Composable
fun PocketPilotBrandMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sx = w / 108f
        val sy = h / 108f

        // Forest green rounded badge
        drawRoundRect(
            color = Color(0xFF183B2D),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(24f * sx, 24f * sy),
        )
        drawRoundRect(
            color = Color(0xFFB5C982).copy(alpha = 0.65f),
            topLeft = Offset(2f * sx, 2f * sy),
            size = Size(w - 4f * sx, h - 4f * sy),
            cornerRadius = CornerRadius(22f * sx, 22f * sy),
            style = Stroke(width = 2f * sx),
        )

        // Cream 'P' stem & bowl
        val pPath = Path().apply {
            moveTo(30f * sx, 82f * sy)
            lineTo(38f * sx, 30f * sy)
            cubicTo(38.6f * sx, 27f * sy, 40.8f * sx, 25f * sy, 44f * sx, 25f * sy)
            lineTo(60f * sx, 25f * sy)
            cubicTo(73f * sx, 25f * sy, 80.5f * sx, 32f * sy, 79f * sx, 43f * sy)
            cubicTo(77.5f * sx, 53.5f * sy, 68.5f * sx, 60f * sy, 56f * sx, 60f * sy)
            lineTo(45f * sx, 60f * sy)
            lineTo(42f * sx, 82f * sy)
            close()

            moveTo(47.2f * sx, 49f * sy)
            lineTo(55.5f * sx, 49f * sy)
            cubicTo(62f * sx, 49f * sy, 65.8f * sx, 46.2f * sy, 66.5f * sx, 41.2f * sy)
            cubicTo(67.2f * sx, 36.8f * sx, 64.2f * sx, 34.2f * sy, 58f * sx, 34.2f * sy)
            lineTo(49.5f * sx, 34.2f * sy)
            close()
        }
        drawPath(path = pPath, color = Color(0xFFF5F3EB))

        // Leaf accent
        val leafPath = Path().apply {
            moveTo(31.8f * sx, 71f * sy)
            cubicTo(33.8f * sx, 56f * sy, 43.5f * sx, 44f * sy, 61f * sx, 43.5f * sy)
            cubicTo(57.5f * sx, 55.8f * sy, 46.5f * sx, 62.5f * sy, 36.2f * sx, 65.2f * sy)
            cubicTo(34.2f * sx, 66.8f * sy, 32.8f * sx, 68.8f * sy, 31.8f * sx, 71f * sy)
            close()
        }
        drawPath(path = leafPath, color = Color(0xFF74B843))

        // Three ascending growth bars
        drawRoundRect(
            color = Color(0xFFB5C982),
            topLeft = Offset(59f * sx, 69f * sy),
            size = Size(8.5f * sx, 13f * sy),
            cornerRadius = CornerRadius(3f * sx, 3f * sy),
        )
        drawRoundRect(
            color = Color(0xFF9BC55E),
            topLeft = Offset(70.5f * sx, 63f * sy),
            size = Size(8.5f * sx, 19f * sy),
            cornerRadius = CornerRadius(3f * sx, 3f * sy),
        )
        drawRoundRect(
            color = Color(0xFF82C341),
            topLeft = Offset(82f * sx, 55f * sy),
            size = Size(8.5f * sx, 27f * sy),
            cornerRadius = CornerRadius(3f * sx, 3f * sy),
        )
    }
}

@Composable
fun PocketPilotBrandHeader(
    showTagline: Boolean = true,
    markSize: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PocketPilotBrandMark(size = markSize)
        Column {
            Text(
                text = "PocketPilot AI",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            if (showTagline) {
                Text(
                    text = "Plan. Track. Grow.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}
