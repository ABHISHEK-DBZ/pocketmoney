package com.pocketpilot.core.ui.charts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlin.math.PI
import kotlin.math.max

/**
 * Bankify-style smooth cubic Bezier area spline chart with soft emerald gradient fill.
 */
@Composable
fun SmoothAreaSplineChart(
    points: List<CashFlowPoint>,
    showIncome: Boolean = false,
    accentColor: Color = PocketPilotThemeTokens.colors.emeraldAccent,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    if (points.isEmpty()) return

    var appeared by remember(points) { mutableStateOf(motion.reducedMotion) }
    LaunchedEffect(points, motion.reducedMotion) { appeared = true }
    val animProgress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = motion.chartIntroMs),
    )

    val values = points.map { if (showIncome) it.incomeMinor else it.expenseMinor }
    val maxVal = max(1L, values.maxOrNull() ?: 1L).toFloat()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height
            val padY = 14.dp.toPx()
            val chartH = h - padY * 2f
            val stepX = if (points.size > 1) w / (points.size - 1) else w / 2f

            // Subtle horizontal gridlines
            listOf(0.25f, 0.55f, 0.85f).forEach { r ->
                drawLine(
                    color = colors.cardBorder.copy(alpha = 0.5f),
                    start = Offset(0f, h * r),
                    end = Offset(w, h * r),
                    strokeWidth = 1f,
                )
            }

            val coords = values.mapIndexed { idx, v ->
                val x = if (points.size > 1) idx * stepX else w / 2f
                val normalized = (v.toFloat() / maxVal) * animProgress
                val y = padY + chartH * (1f - normalized)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                        startY = 0f,
                        endY = h,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Highlight dot markers
            coords.forEach { pt ->
                drawCircle(color = colors.deepSurface, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = accentColor, radius = 3.2.dp.toPx(), center = pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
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

/**
 * Animated 240-degree radial arc gauge for Wellness score (0-100) and Budget utilization (%).
 */
@Composable
fun RadialScoreGauge(
    progressFraction: Float,
    centerValue: String,
    centerLabel: String,
    accentColor: Color = PocketPilotThemeTokens.colors.emeraldAccent,
    trackColor: Color = PocketPilotThemeTokens.colors.secondarySurface,
    textColor: Color = PocketPilotThemeTokens.colors.textPrimary,
    subtitleColor: Color = PocketPilotThemeTokens.colors.textMuted,
    size: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    val motion = PocketPilotThemeTokens.motion
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = motion.progressMs),
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 13.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Track arc (240 deg)
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // Active progress arc
            if (animated > 0.005f) {
                drawArc(
                    color = accentColor,
                    startAngle = 150f,
                    sweepAngle = 240f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = PocketPilotThemeTokens.numeric.display.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Color-coded circular category icon badge for Activity, Home, and Bills rows.
 */
@Composable
fun CategoryAvatarIcon(
    categoryName: String,
    isIncome: Boolean = false,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val (icon, tint) = resolveCategoryVisual(categoryName, isIncome)
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = tint.copy(alpha = 0.15f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = categoryName,
                tint = tint,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

private fun resolveCategoryVisual(name: String, isIncome: Boolean): Pair<ImageVector, Color> {
    val n = name.lowercase()
    return when {
        isIncome || n.contains("salary") || n.contains("income") || n.contains("freelance") ->
            Icons.Outlined.Payments to Color(0xFF1EC773)
        n.contains("food") || n.contains("dining") || n.contains("grocer") || n.contains("coffee") ->
            Icons.Outlined.Fastfood to Color(0xFFE68A2E)
        n.contains("transport") || n.contains("uber") || n.contains("fuel") || n.contains("car") ->
            Icons.Outlined.DirectionsCar to Color(0xFF3E8EF7)
        n.contains("shop") || n.contains("amazon") || n.contains("cloth") ->
            Icons.Outlined.ShoppingBag to Color(0xFF9B6BFF)
        n.contains("rent") || n.contains("hous") || n.contains("home") ->
            Icons.Outlined.Home to Color(0xFF2CB5A0)
        n.contains("bill") || n.contains("electric") || n.contains("util") || n.contains("internet") ->
            Icons.Outlined.ElectricBolt to Color(0xFFE5A524)
        n.contains("sub") || n.contains("netflix") || n.contains("cloud") || n.contains("stream") ->
            Icons.Outlined.Subscriptions to Color(0xFFE55365)
        n.contains("health") || n.contains("med") || n.contains("pharma") ->
            Icons.Outlined.LocalHospital to Color(0xFFEF5D7A)
        n.contains("travel") || n.contains("flight") || n.contains("hotel") ->
            Icons.Outlined.Flight to Color(0xFF2DA4E6)
        n.contains("edu") || n.contains("course") || n.contains("book") ->
            Icons.Outlined.School to Color(0xFF6B7CFF)
        n.contains("entertain") || n.contains("movie") ->
            Icons.Outlined.Movie to Color(0xFFD65DB1)
        else -> Icons.Outlined.ReceiptLong to Color(0xFF4CE88A)
    }
}

/**
 * Interactive 3D-projected Particle Globe microphone orb for Voice Entry.
 * Gently orbits in idle state and expands with reactive shockwaves & swirling particles when listening.
 */
@Composable
fun VoiceParticleGlobe(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion

    val infiniteTransition = rememberInfiniteTransition()
    val orbitPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 3200 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )
    val pulseWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )
    val energy by animateFloatAsState(
        targetValue = if (isListening) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280),
    )

    // Precompute 56 Fibonacci-sphere unit vectors once for zero-allocation 60/120fps rendering
    val spherePoints = remember {
        val count = 56
        val goldenAngle = (PI * (3.0 - kotlin.math.sqrt(5.0))).toFloat()
        List(count) { i ->
            val y = 1f - (i.toFloat() / (count - 1).toFloat()) * 2f
            val r = kotlin.math.sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            Triple(kotlin.math.cos(theta) * r, y, kotlin.math.sin(theta) * r)
        }
    }

    Box(
        modifier = modifier.size(176.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = 54.dp.toPx() + (12.dp.toPx() * energy)
            val rotAngle = if (reducedMotion) 0f else orbitPhase

            // Reactive shockwave rings when listening
            if (energy > 0.05f && !reducedMotion) {
                for (ring in 0..1) {
                    val p = (pulseWave + ring * 0.5f) % 1f
                    val ringRadius = baseRadius + 24.dp.toPx() * p
                    drawCircle(
                        color = Color(0xFF4CE88A).copy(alpha = (1f - p) * 0.35f * energy),
                        radius = ringRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // Soft radial core glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4CE88A).copy(alpha = 0.28f + 0.20f * energy),
                        Color(0xFF38BDF8).copy(alpha = 0.10f * energy),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = baseRadius * 1.45f,
                ),
                radius = baseRadius * 1.45f,
                center = Offset(cx, cy),
            )

            // 3D rotated particle sphere
            val cosA = kotlin.math.cos(rotAngle)
            val sinA = kotlin.math.sin(rotAngle)
            val tilt = 0.35f
            val cosT = kotlin.math.cos(tilt)
            val sinT = kotlin.math.sin(tilt)

            val screenPoints = spherePoints.mapIndexed { idx, (px, py, pz) ->
                val rx = px * cosA - pz * sinA
                val rz1 = px * sinA + pz * cosA
                val ry = py * cosT - rz1 * sinT
                val rz = py * sinT + rz1 * cosT

                val depth = ((rz + 1f) * 0.5f).coerceIn(0f, 1f)
                val wobble = if (energy > 0.05f && !reducedMotion) {
                    1f + 0.14f * energy * kotlin.math.sin(rotAngle * 3f + idx * 0.6f)
                } else {
                    1f
                }
                Triple(
                    Offset(cx + rx * baseRadius * wobble, cy + ry * baseRadius * wobble),
                    depth,
                    idx,
                )
            }

            // Subtle connecting constellation lines between nearby front-facing particles
            val maxLinkDistSq = (baseRadius * 0.48f) * (baseRadius * 0.48f)
            for (i in 0 until screenPoints.size) {
                val (p1, d1, _) = screenPoints[i]
                if (d1 < 0.48f) continue
                for (j in i + 1 until screenPoints.size) {
                    val (p2, d2, _) = screenPoints[j]
                    if (d2 < 0.48f) continue
                    val dx = p1.x - p2.x
                    val dy = p1.y - p2.y
                    val distSq = dx * dx + dy * dy
                    if (distSq < maxLinkDistSq) {
                        val linkAlpha = (1f - distSq / maxLinkDistSq) * (0.14f + 0.16f * energy)
                        drawLine(
                            color = Color(0xFFB5C982).copy(alpha = linkAlpha),
                            start = p1,
                            end = p2,
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
            }

            screenPoints.forEach { (pt, depth, idx) ->
                val dotRadius = (1.6.dp.toPx() + 2.2.dp.toPx() * depth) * (1f + 0.25f * energy)
                val dotColor = if (idx % 3 == 0) Color(0xFFB5C982) else Color(0xFF4CE88A)

                drawCircle(
                    color = dotColor.copy(alpha = (0.28f + 0.70f * depth)),
                    radius = dotRadius,
                    center = pt,
                )
            }
        }

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (isListening) Color(0xFF16A34A) else colors.emeraldAccent,
            shadowElevation = 6.dp,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = if (isListening) "Listening" else "Tap to speak",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun PulsingMicButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VoiceParticleGlobe(
        isListening = isListening,
        onClick = onClick,
        modifier = modifier,
    )
}
