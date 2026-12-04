package com.pocketpilot.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.motion.AnimatedEditorialText
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.AppThemeMode
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Centered responsive page container for all PocketPilot feature screens.
 * Keeps desktop/web layouts balanced at <= 1280dp max width with generous whitespace,
 * while staying edge-to-edge responsive on mobile screens.
 */
@Composable
fun PocketResponsivePage(
    modifier: Modifier = Modifier,
    verticalSpacing: androidx.compose.ui.unit.Dp = 14.dp,
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val horizontalPadding = if (maxWidth >= 840.dp) 24.dp else 16.dp
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 1280.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 8.dp,
                bottom = 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content,
        )
    }
}

/**
 * Consistent editorial header for feature screens with animated title transition.
 */
@Composable
fun PocketPageHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPhysicsReveal(index = 0, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AnimatedEditorialText(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.size(12.dp))
                trailing()
            }
        }
    }
}

/**
 * Visual Theme Mode selector cards (Light / Dark / System) with spring physics.
 */
@Composable
fun ThemeModeSelectorRow(
    selected: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        Triple(AppThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
        Triple(AppThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
        Triple(AppThemeMode.SYSTEM, "System", Icons.Outlined.DesktopWindows),
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        options.forEach { (mode, label, icon) ->
            SelectableOptionTile(
                label = label,
                icon = icon,
                selected = mode == selected,
                onClick = { onSelect(mode) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Visual Background Ambience 4-tile selector (Off, Calm Ambient, Snow Globe, Study Focus)
 * plus live animated preview card.
 */
@Composable
fun AmbientModeSelectorPanel(
    selected: AmbientMode,
    onSelect: (AmbientMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion

    val options = listOf(
        Triple(AmbientMode.OFF, "Off", Icons.Outlined.Block),
        Triple(AmbientMode.CALM_AMBIENT, "Calm Ambient", Icons.Outlined.Air),
        Triple(AmbientMode.SNOW_GLOBE, "Snow Globe", Icons.Outlined.AcUnit),
        Triple(AmbientMode.STUDY_FOCUS, "Study Focus", Icons.Outlined.MenuBook),
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cols = if (maxWidth < 400.dp) 2 else 4
            val rows = options.chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { (mode, label, icon) ->
                            SelectableOptionTile(
                                label = label,
                                icon = icon,
                                selected = mode == selected,
                                showCheckBadge = true,
                                onClick = { onSelect(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Live animated preview card for the selected ambient mode
        AmbientModePreviewBanner(
            mode = selected,
            reducedMotion = reducedMotion,
        )
    }
}

@Composable
private fun SelectableOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    showCheckBadge: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.emeraldContainer else colors.elevatedSurface.copy(alpha = 0.7f),
        animationSpec = tween(motion.stateTransitionMs),
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.emeraldAccent else colors.cardBorder,
        animationSpec = tween(motion.stateTransitionMs),
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.5.dp else 1.dp,
        animationSpec = if (motion.reducedMotion) tween(0) else spring(stiffness = Spring.StiffnessMedium),
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.card),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier.pocketSpringPress(interactionSource, pressedScale = 0.96f),
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp)) {
            if (showCheckBadge && selected) {
                Surface(
                    shape = CircleShape,
                    color = colors.emeraldAccent,
                    modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = if (showCheckBadge) 4.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) colors.emeraldAccent else colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun AmbientModePreviewBanner(
    mode: AmbientMode,
    reducedMotion: Boolean,
) {
    val colors = PocketPilotThemeTokens.colors
    var phase by remember(mode) { mutableFloatStateOf(0f) }
    LaunchedEffect(mode, reducedMotion) {
        if (mode != AmbientMode.OFF && !reducedMotion) {
            while (true) {
                delay(48L)
                phase = (phase + 0.025f) % (2f * PI.toFloat())
            }
        }
    }

    val flakes = remember {
        List(22) { idx ->
            Triple(
                ((idx * 31 + 9) % 90) / 100f + 0.05f,
                ((idx * 47 + 13) % 85) / 100f + 0.05f,
                1.4f + (idx % 3) * 0.7f,
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.card),
        color = colors.darkBrand,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(84.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h * 0.46f
                    val r = w * 0.40f

                    when (mode) {
                        AmbientMode.OFF -> {
                            drawRoundRect(
                                color = Color(0xFF1F382C),
                                size = size,
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                            drawCircle(
                                color = Color(0xFFB5C982).copy(alpha = 0.25f),
                                radius = r * 0.6f,
                                center = Offset(cx, h / 2f),
                            )
                        }
                        AmbientMode.CALM_AMBIENT -> {
                            val ox = cx + cos(phase) * w * 0.14f
                            val oy = cy + sin(phase) * h * 0.14f
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFB5C982).copy(alpha = 0.42f), Color(0xFF12261E)),
                                    center = Offset(ox, oy),
                                    radius = w * 0.85f,
                                ),
                            )
                        }
                        AmbientMode.SNOW_GLOBE -> {
                            drawCircle(
                                brush = Brush.verticalGradient(listOf(Color(0xFF163228), Color(0xFF2B5644))),
                                radius = r,
                                center = Offset(cx, cy),
                            )
                            drawArc(
                                color = Color(0xFFECEFE8),
                                startAngle = 20f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(cx - r, cy - r),
                                size = Size(r * 2f, r * 2f),
                            )
                            listOf(-0.24f, 0f, 0.24f).forEachIndexed { idx, xOff ->
                                val tx = cx + r * xOff
                                val th = if (idx == 1) r * 0.62f else r * 0.46f
                                val ty = cy + r * 0.56f
                                val p = Path().apply {
                                    moveTo(tx, ty - th)
                                    lineTo(tx - th * 0.38f, ty)
                                    lineTo(tx + th * 0.38f, ty)
                                    close()
                                }
                                drawPath(p, color = if (idx == 1) Color(0xFF1E4D38) else Color(0xFF2D654B))
                            }
                            flakes.forEachIndexed { idx, (fx, fy, fr) ->
                                val yProg = (fy + phase * (0.12f + (idx % 3) * 0.04f)) % 0.85f
                                val xWobble = sin(phase * 1.3f + idx) * 2.5f
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = fr,
                                    center = Offset(cx - r * 0.65f + fx * r * 1.3f + xWobble, cy - r * 0.7f + yProg * r * 1.35f),
                                )
                            }
                            drawCircle(
                                color = Color(0xFFB5C982).copy(alpha = 0.55f),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = Color(0xFF0E2119),
                                topLeft = Offset(cx - r * 0.68f, cy + r * 0.72f),
                                size = Size(r * 1.36f, r * 0.32f),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                        AmbientMode.STUDY_FOCUS -> {
                            drawRect(color = Color(0xFF14271F))
                            for (wave in 0..2) {
                                val yBase = h * (0.35f + wave * 0.22f)
                                val path = Path().apply {
                                    moveTo(0f, yBase)
                                    for (x in 0..w.toInt() step 8) {
                                        val y = yBase + sin(phase + x * 0.08f + wave * 1.1f) * 6f
                                        lineTo(x.toFloat(), y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFFB5C982).copy(alpha = 0.32f + wave * 0.12f),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFF5F3EB),
                )
                Text(
                    text = if (reducedMotion && mode != AmbientMode.OFF) {
                        "${mode.description} (Paused while Reduce Motion is active)"
                    } else {
                        mode.description
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD2DDD1),
                )
            }
        }
    }
}
