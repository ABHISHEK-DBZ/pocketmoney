package com.pocketpilot.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

/**
 * Responsive BalanceCard that adapts cleanly between Mobile (< 480dp: 2-col + savings bar)
 * and Desktop/Tablet (>= 480dp: 3-col row) with zero text overlap.
 */
@Composable
fun BalanceCard(
    totalBalance: Money,
    monthlyIncome: Money,
    monthlyExpenses: Money,
    monthlySavings: Money,
    savingsRatePercent: Int,
    netWorthDeltaPercent: Double?,
    masked: Boolean,
    hasData: Boolean,
    onToggleSensitive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    val animatedSavingsFraction by animateFloatAsState(
        targetValue = (savingsRatePercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = motion.progressMs),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
                ),
            )
            .padding(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "TOTAL BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CurrencyAmount(
                        amount = totalBalance,
                        masked = masked,
                        large = true,
                        color = Color.White,
                    )
                    FinancialTrendBadge(
                        deltaPercent = netWorthDeltaPercent,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onToggleSensitive,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (masked) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (masked) "Show balances" else "Hide balances",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (masked) "Show" else "Hide",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(14.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 460.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroSubStat(
                            label = "Income",
                            amount = monthlyIncome,
                            masked = masked,
                            accentColor = Color(0xFF6FE38B),
                            modifier = Modifier.weight(1f),
                        )
                        HeroSubStat(
                            label = "Expenses",
                            amount = monthlyExpenses,
                            masked = masked,
                            accentColor = Color(0xFFFF8A8A),
                            modifier = Modifier.weight(1f),
                        )
                        HeroSubStat(
                            label = "Savings ($savingsRatePercent%)",
                            amount = monthlySavings,
                            masked = masked,
                            accentColor = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroSubStat(
                                label = "Income",
                                amount = monthlyIncome,
                                masked = masked,
                                accentColor = Color(0xFF6FE38B),
                                modifier = Modifier.weight(1f),
                            )
                            HeroSubStat(
                                label = "Expenses",
                                amount = monthlyExpenses,
                                masked = masked,
                                accentColor = Color(0xFFFF8A8A),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(PocketPilotThemeTokens.radii.input))
                                .background(Color.White.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Savings ($savingsRatePercent%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CurrencyAmount(
                                    amount = monthlySavings,
                                    masked = masked,
                                    color = if (monthlySavings.minorUnits >= 0L) Color(0xFF6FE38B) else Color(0xFFFFD166),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedSavingsFraction },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = Color(0xFF6FE38B),
                                trackColor = Color.White.copy(alpha = 0.18f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubStat(
    label: String,
    amount: Money,
    masked: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PocketPilotThemeTokens.radii.input))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CurrencyAmount(
            amount = amount,
            masked = masked,
            color = accentColor,
        )
    }
}

/**
 * Clean, responsive AI InsightCard backed by real engine observations.
 */
@Composable
fun InsightCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    badgeText: String = "AI INSIGHT",
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = colors.emeraldContainer.copy(alpha = if (colors.isDark) 0.72f else 0.82f),
        borderColor = colors.emeraldAccent.copy(alpha = 0.35f),
    ) {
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
                Surface(
                    shape = CircleShape,
                    color = colors.emeraldAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.emeraldAccent,
                        modifier = Modifier.padding(6.dp).size(16.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            MetricBadge(
                text = badgeText,
                containerColor = colors.emeraldAccent,
                contentColor = colors.emeraldAccent,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            onClick = onAction,
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
            color = colors.emeraldAccent,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Responsive QuickActionTile:
 * - compactVertical = true for mobile grids (icon badge on top, crisp label below — never cramps)
 * - compactVertical = false for desktop/web panels (icon + title + subtitle + trailing arrow)
 */
@Composable
fun QuickActionTile(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    accentColor: Color = PocketPilotThemeTokens.colors.emeraldAccent,
    compactVertical: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    if (compactVertical) {
        PocketPilotCard(
            modifier = modifier,
            containerColor = colors.deepSurface,
            borderColor = colors.cardBorder,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
            onClick = onClick,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.padding(9.dp).size(20.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        PocketPilotCard(
            modifier = modifier,
            containerColor = colors.deepSurface,
            borderColor = colors.cardBorder,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            onClick = onClick,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.15f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
