package com.pocketpilot.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.feature.navigation.PocketPilotDestination
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Interactive Snow Globe / Focus Mode card for the desktop & web sidebar.
 * Respects Reduce Motion and toggles AmbientMode.SNOW_GLOBE <-> AmbientMode.OFF.
 */
@Composable
fun PocketSnowGlobeWidget(
    ambientMode: AmbientMode,
    onToggleSnowGlobe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val isSnowGlobeOn = ambientMode == AmbientMode.SNOW_GLOBE

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isSnowGlobeOn, reducedMotion) {
        if (isSnowGlobeOn && !reducedMotion) {
            while (true) {
                delay(48L)
                phase = (phase + 0.025f) % (2f * PI.toFloat())
            }
        }
    }

    val flakes = remember {
        List(16) { idx ->
            Triple(
                ((idx * 29 + 11) % 80) / 100f + 0.1f,
                ((idx * 43 + 7) % 70) / 100f + 0.1f,
                1.4f + (idx % 3) * 0.7f,
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.card),
        color = colors.elevatedSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSnowGlobeOn) colors.emeraldAccent.copy(alpha = 0.45f) else colors.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h * 0.46f
                    val r = w * 0.42f

                    // Dome sky
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = if (isSnowGlobeOn) {
                                listOf(Color(0xFF1A3A2E), Color(0xFF285040))
                            } else {
                                listOf(colors.secondarySurface, colors.deepSurface)
                            },
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                    )

                    // Snowy ground
                    drawArc(
                        color = Color(0xFFE7ECE4),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                    )

                    // Pine trees
                    val treePositions = listOf(-0.24f, 0f, 0.24f)
                    treePositions.forEachIndexed { idx, xOff ->
                        val tx = cx + r * xOff
                        val th = if (idx == 1) r * 0.62f else r * 0.46f
                        val ty = cy + r * 0.56f
                        val treePath = Path().apply {
                            moveTo(tx, ty - th)
                            lineTo(tx - th * 0.38f, ty)
                            lineTo(tx + th * 0.38f, ty)
                            close()
                        }
                        drawPath(
                            path = treePath,
                            color = if (idx == 1) Color(0xFF245740) else Color(0xFF336B50),
                        )
                    }

                    // Drifting snowflakes
                    if (isSnowGlobeOn) {
                        flakes.forEachIndexed { idx, (fx, fy, fr) ->
                            val yProg = (fy + phase * (0.12f + (idx % 3) * 0.04f)) % 0.85f
                            val xWobble = sin(phase * 1.4f + idx) * 2.5f
                            val px = cx - r * 0.65f + fx * r * 1.3f + xWobble
                            val py = cy - r * 0.72f + yProg * r * 1.35f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.82f),
                                radius = fr,
                                center = Offset(px, py),
                            )
                        }
                    }

                    // Glass rim & base
                    drawCircle(
                        color = colors.cardBorder,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF183B2D),
                        topLeft = Offset(cx - r * 0.68f, cy + r * 0.72f),
                        size = Size(r * 1.36f, r * 0.34f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Snow Globe",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = if (isSnowGlobeOn) "Ambience Active" else "Ambience Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
                PocketToggle(
                    checked = isSnowGlobeOn,
                    onCheckedChange = onToggleSnowGlobe,
                    contentDescriptionText = "Toggle Snow Globe ambience",
                )
            }
        }
    }
}

private data class CommandSearchEntry(
    val title: String,
    val subtitle: String,
    val badge: String,
    val destination: PocketPilotDestination,
)

/**
 * Interactive Ctrl+K / Search palette searching pages, transactions, accounts, and bills.
 */
@Composable
fun PocketCommandSearchDialog(
    accounts: List<FinancialAccount>,
    transactions: List<TransactionItem>,
    bills: List<BillItem>,
    onNavigate: (PocketPilotDestination) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var query by remember { mutableStateOf("") }

    val results = remember(query, accounts, transactions, bills) {
        val q = query.trim().lowercase()
        val pageEntries = PocketPilotDestination.entries
            .filter { it != PocketPilotDestination.MORE }
            .map { dest ->
                CommandSearchEntry(
                    title = dest.label,
                    subtitle = "Navigate to ${dest.label}",
                    badge = "Page",
                    destination = dest,
                )
            }
        val accountEntries = accounts.map { acc ->
            CommandSearchEntry(
                title = acc.name,
                subtitle = "${acc.type.label} • ${acc.currentBalance.format()}",
                badge = "Account",
                destination = PocketPilotDestination.ACCOUNTS,
            )
        }
        val txEntries = transactions.take(40).map { tx ->
            CommandSearchEntry(
                title = tx.title,
                subtitle = "${tx.kind.name.lowercase().replaceFirstChar { it.uppercase() }} • ${tx.amount.format()}",
                badge = "Transaction",
                destination = PocketPilotDestination.TRANSACTIONS,
            )
        }
        val billEntries = bills.map { bill ->
            CommandSearchEntry(
                title = bill.title,
                subtitle = "Bill • ${bill.amount.format()}",
                badge = "Bill",
                destination = PocketPilotDestination.BILLS,
            )
        }
        val all = pageEntries + accountEntries + billEntries + txEntries
        if (q.isBlank()) {
            pageEntries.take(8)
        } else {
            all.filter {
                it.title.lowercase().contains(q) ||
                    it.subtitle.lowercase().contains(q) ||
                    it.badge.lowercase().contains(q)
            }.take(12)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.featureCard),
            color = colors.deepSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Quick Search",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close search", tint = colors.textMuted)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search pages, transactions, accounts, bills...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.emeraldAccent) },
                    singleLine = true,
                    shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.emeraldAccent,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedContainerColor = colors.elevatedSurface,
                        unfocusedContainerColor = colors.elevatedSurface,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.cardBorder)
                Spacer(modifier = Modifier.height(8.dp))

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No matching pages or ledger entries.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(results) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(PocketPilotThemeTokens.radii.input))
                                    .clickable {
                                        onNavigate(item.destination)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
                                color = colors.elevatedSurface.copy(alpha = 0.65f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MetricBadge(
                                            text = item.badge,
                                            containerColor = colors.emeraldAccent,
                                            contentColor = colors.emeraldAccent,
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
