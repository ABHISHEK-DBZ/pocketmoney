package com.pocketpilot.core.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlin.math.hypot

/**
 * Single GPU-composited circular veil overlay for butter-smooth Dark <-> Light transitions.
 * Zero recompositions during animation; reads Animatable strictly in draw phase.
 */
@Composable
fun ThemeTransitionOverlay(
    triggerKey: Int,
    targetDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    if (triggerKey == 0 || reducedMotion) return

    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        )
    }

    val veilColor = if (targetDark) Color(0xFF09110E) else Color(0xFFF4F7F5)
    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 1.15f
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f
        drawCircle(
            color = veilColor.copy(alpha = alpha),
            radius = maxRadius * p,
            center = Offset(size.width * 0.88f, size.height * 0.06f),
        )
    }
}
