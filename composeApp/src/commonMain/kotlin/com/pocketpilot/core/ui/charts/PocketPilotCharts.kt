package com.pocketpilot.core.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlin.math.max

data class CashFlowPoint(
    val label: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

data class CategorySlice(
    val name: String,
    val amountMinor: Long,
    val formattedAmount: String,
    val color: Color,
)

@Composable
fun CashFlowBarChart(
    points: List<CashFlowPoint>,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    if (points.isEmpty()) return

    var appeared by remember(points) { mutableStateOf(motion.reducedMotion) }
    LaunchedEffect(points, motion.reducedMotion) {
        appeared = true
    }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = motion.chartIntroMs),
    )

    val maxMinor = max(1L, points.maxOf { max(it.incomeMinor, it.expenseMinor) })

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = colors.incomeGreen, label = "Income")
            LegendDot(color = colors.expenseCoral, label = "Expenses")
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
        ) {
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.26f).coerceIn(8f, 24f)
            val gap = barWidth * 0.32f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            listOf(0.25f, 0.5f, 0.75f).forEach { ratio ->
                val y = size.height * ratio
                drawLine(
                    color = colors.cardBorder.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                    pathEffect = dashEffect,
                )
            }

            drawLine(
                color = colors.cardBorder,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 2f,
            )

            points.forEachIndexed { index, point ->
                val centerX = slotWidth * index + slotWidth / 2f
                val incomeHeight = (point.incomeMinor.toFloat() / maxMinor.toFloat()) * (size.height - 10f) * progress
                val expenseHeight = (point.expenseMinor.toFloat() / maxMinor.toFloat()) * (size.height - 10f) * progress

                if (incomeHeight > 0f) {
                    drawRoundRect(
                        color = colors.incomeGreen,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incomeHeight),
                        size = Size(barWidth, incomeHeight),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
                if (expenseHeight > 0f) {
                    drawRoundRect(
                        color = colors.expenseCoral,
                        topLeft = Offset(centerX + gap / 2f, size.height - expenseHeight),
                        size = Size(barWidth, expenseHeight),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = PocketPilotThemeTokens.numeric.label,
                    color = colors.textMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ExpenseDonutChart(
    slices: List<CategorySlice>,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    val total = slices.sumOf { it.amountMinor }.coerceAtLeast(1L)

    var appeared by remember(slices) { mutableStateOf(motion.reducedMotion) }
    LaunchedEffect(slices, motion.reducedMotion) {
        appeared = true
    }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = motion.chartIntroMs),
    )

    val donutSlot: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(134.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(124.dp)) {
                val strokeWidth = 20.dp.toPx()
                drawArc(
                    color = colors.elevatedSurface,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                var startAngle = -90f
                slices.forEach { slice ->
                    val sweep = (slice.amountMinor.toFloat() / total.toFloat()) * 360f * progress
                    if (sweep > 0f) {
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(80.dp),
            ) {
                Text(
                    text = centerTitle,
                    style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = centerSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val legendSlot: @Composable (Modifier) -> Unit = { legMod ->
        Column(
            modifier = legMod,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            slices.forEach { slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(slice.color),
                        )
                        Text(
                            text = slice.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = slice.formattedAmount,
                        style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    // Responsive layout: stack vertically on narrow Android screens (< 340dp) so legend never collides!
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth < 340.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                donutSlot()
                legendSlot(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                donutSlot()
                legendSlot(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun GoalProgressBar(
    progressFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = motion.progressMs),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.elevatedSurface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = PocketPilotThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}
