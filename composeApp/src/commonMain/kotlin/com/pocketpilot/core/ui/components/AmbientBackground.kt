package com.pocketpilot.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AmbientMode(val label: String, val description: String) {
    OFF("Off", "Clean static surface with zero background motion"),
    CALM_AMBIENT("Calm Ambient", "Soft slow emerald glow across dark and light themes"),
    SNOW_GLOBE("Snow Globe", "Gentle drifting snowfall ambience for dark and light themes"),
    STUDY_FOCUS("Minimal Waves", "Subtle flowing atmospheric lines"),
}

/**
 * Accessible animated toggle with spring thumb motion and reduced-motion fallback.
 */
@Composable
fun PocketToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescriptionText: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.secondarySurface
            checked -> colors.emeraldAccent
            else -> colors.cardBorder
        },
        animationSpec = tween(durationMillis = motion.stateTransitionMs),
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (motion.reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(trackColor)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCheckedChange(!checked) }
            .semantics { contentDescription = "$contentDescriptionText, ${if (checked) "on" else "off"}" }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.offset(x = thumbOffset).size(24.dp),
            shape = CircleShape,
            color = if (checked) Color.White else colors.deepSurface,
            border = BorderStroke(1.dp, colors.cardBorder.copy(alpha = 0.4f)),
            content = {},
        )
    }
}

/**
 * Subtle decorative ambient layer that pauses when hidden or when reducedMotion is enabled.
 * Never placed over financial numbers, forms, or confirmation dialogs.
 */
@Composable
fun AmbientBackgroundLayer(
    mode: AmbientMode,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    if (mode == AmbientMode.OFF || !isVisible || reducedMotion) return

    val infiniteTransition = rememberInfiniteTransition()
    val phaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )

    val particles = remember {
        List(16) { idx ->
            Triple(
                ((idx * 37) % 100) / 100f,
                ((idx * 53) % 100) / 100f,
                1.5f + (idx % 3) * 0.7f,
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val phase = phaseState.value
        when (mode) {
            AmbientMode.OFF -> Unit
            AmbientMode.CALM_AMBIENT -> {
                val cx = size.width * (0.35f + 0.12f * cos(phase))
                val cy = size.height * (0.28f + 0.08f * sin(phase))
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.emeraldAccent.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.maxDimension * 0.6f,
                    ),
                )
            }
            AmbientMode.SNOW_GLOBE -> {
                val tint = if (colors.isDark) Color(0xFFDCEFE4) else colors.emeraldAccent
                particles.forEachIndexed { idx, (xFrac, yFrac, r) ->
                    val y = ((yFrac + phase / (2f * PI.toFloat())) % 1f) * size.height
                    val x = (xFrac * size.width) + sin(phase + idx) * 10f
                    drawCircle(
                        color = tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                        radius = r.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }
            AmbientMode.STUDY_FOCUS -> {
                val c1 = colors.emeraldAccent.copy(alpha = 0.06f)
                val c2 = colors.infoBlue.copy(alpha = 0.05f)
                drawCircle(
                    color = c1,
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.25f + cos(phase) * 20f, size.height * 0.3f),
                )
                drawCircle(
                    color = c2,
                    radius = size.minDimension * 0.35f,
                    center = Offset(size.width * 0.78f + sin(phase) * 20f, size.height * 0.65f),
                )
            }
        }
    }
}
