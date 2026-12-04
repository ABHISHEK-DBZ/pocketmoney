package com.pocketpilot.core.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/**
 * Staggered spring-physics entrance reveal for cards, rows, and sections.
 * Automatically disables motion when Reduce Motion is enabled.
 */
@Composable
fun PocketPhysicsReveal(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    if (reducedMotion) {
        Box(modifier = modifier) { content() }
        return
    }

    val progress = remember { Animatable(if (index > 2) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (index <= 2) {
            val staggerMs = index * 16L
            if (staggerMs > 0L) delay(staggerMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            this.alpha = p
            this.translationY = (1f - p) * 12f
        },
    ) {
        content()
    }
}

/**
 * Spring-physics tactile press modifier for buttons, cards, and interactive tiles.
 */
fun Modifier.pocketSpringPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smoothly animates financial Money values using spring/tween interpolation + tabular numerals.
 */
@Composable
fun AnimatedCurrencyAmount(
    amount: Money,
    masked: Boolean = false,
    prefix: String = "",
    color: Color = PocketPilotThemeTokens.colors.textPrimary,
    style: TextStyle = PocketPilotThemeTokens.numeric.body,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    if (reducedMotion || masked) {
        AnimatedContent(
            targetState = masked,
            transitionSpec = {
                fadeIn(tween(if (reducedMotion) 0 else 160)) togetherWith fadeOut(tween(if (reducedMotion) 0 else 160))
            },
        ) { isMasked ->
            Text(
                text = if (isMasked) amount.format(masked = true) else "$prefix${amount.format(masked = false)}",
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }
        return
    }

    val animatedMinor = remember(amount.currency) { Animatable(amount.minorUnits.toFloat()) }
    LaunchedEffect(amount.minorUnits) {
        animatedMinor.animateTo(
            targetValue = amount.minorUnits.toFloat(),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    val displayMoney = Money(animatedMinor.value.roundToLong(), amount.currency)
    Text(
        text = "$prefix${displayMoney.format(masked = false)}",
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Editorial animated heading/text transition for greetings, status labels, and counters.
 */
@Composable
fun AnimatedEditorialText(
    text: String,
    color: Color = PocketPilotThemeTokens.colors.textPrimary,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 4 }) togetherWith
                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 4 })
            }
        },
        modifier = modifier,
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Hardware-friendly spring-animated linear progress bar for budgets, goals, and habit scores.
 */
@Composable
fun PocketAnimatedProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color = PocketPilotThemeTokens.colors.secondarySurface,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
    )
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .fillMaxHeight()
                .clip(RoundedCornerShape(height / 2))
                .background(animatedColor),
        )
    }
}

/**
 * Spring-animated circular arc gauge for Wellness Score & Goal completion rings.
 */
@Composable
fun PocketAnimatedScoreRing(
    progress: Float,
    accentColor: Color,
    trackColor: Color = PocketPilotThemeTokens.colors.secondarySurface,
    size: Dp = 96.dp,
    strokeWidth: Dp = 10.dp,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit = {},
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            )
        },
    )
    val animatedColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240),
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = animatedColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        centerContent()
    }
}
