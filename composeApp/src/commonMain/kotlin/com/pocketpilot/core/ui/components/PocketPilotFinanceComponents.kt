package com.pocketpilot.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CategoryAvatarIcon
import com.pocketpilot.core.ui.motion.AnimatedCurrencyAmount
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

@Composable
fun PocketPilotAppBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val colors = PocketPilotThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (leading != null) leading()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                actions()
            }
        }
    }
}

@Composable
fun CurrencyAmount(
    amount: Money,
    masked: Boolean = false,
    prefix: String = "",
    color: Color = PocketPilotThemeTokens.colors.textPrimary,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val style = if (large) PocketPilotThemeTokens.numeric.display else PocketPilotThemeTokens.numeric.body
    if (large) {
        AnimatedCurrencyAmount(
            amount = amount,
            masked = masked,
            prefix = prefix,
            color = color,
            style = style,
            modifier = modifier,
        )
    } else {
        Text(
            text = if (masked) amount.format(masked = true) else "$prefix${amount.format(masked = false)}",
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    }
}

@Composable
fun FinancialTrendBadge(
    deltaPercent: Double?,
    insufficientHistoryLabel: String = "",
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    if (deltaPercent == null) {
        return
    }
    val positive = deltaPercent >= 0.0
    val tint = if (positive) colors.incomeGreen else colors.expenseCoral
    val icon = if (positive) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown
    val roundedTenths = kotlin.math.round(deltaPercent * 10.0) / 10.0
    val sign = if (positive) "+" else ""
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
        color = tint.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = if (positive) "Upward trend" else "Downward trend", tint = tint, modifier = Modifier.size(14.dp))
            Text(
                text = "$sign$roundedTenths% vs prev",
                style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
            )
        }
    }
}

@Composable
fun PocketPilotMetricCard(
    title: String,
    value: String,
    badgeText: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            MetricBadge(text = badgeText, containerColor = badgeColor, contentColor = badgeColor)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = PocketPilotThemeTokens.numeric.title,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (supportingText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AccountBalanceCard(
    name: String,
    typeLabel: String,
    balance: Money,
    isLiability: Boolean,
    masked: Boolean = false,
    creditLimit: Money? = null,
    isArchived: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val badgeColor = if (isLiability) colors.expenseCoral else colors.incomeGreen
    val badgeText = if (isArchived) "Archived" else if (isLiability) "Liability" else "Asset"
    PocketPilotCard(
        modifier = modifier,
        containerColor = if (isArchived) colors.secondarySurface else colors.deepSurface,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.emeraldContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = colors.emeraldAccent,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(typeLabel, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                }
            }
            MetricBadge(text = badgeText, containerColor = badgeColor, contentColor = badgeColor)
        }
        Spacer(modifier = Modifier.height(10.dp))
        CurrencyAmount(
            amount = balance,
            masked = masked,
            color = if (isLiability) colors.expenseCoral else colors.textPrimary,
            large = false,
        )
        if (creditLimit != null && creditLimit.minorUnits > 0L) {
            val util = ((balance.minorUnits.toDouble() / creditLimit.minorUnits.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Limit: ${creditLimit.format(masked = masked)} • ${util.toInt()}% utilized",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
fun TransactionRow(
    title: String,
    subtitle: String,
    amount: Money,
    isIncome: Boolean,
    isTransfer: Boolean = false,
    masked: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val accentColor = when {
        isTransfer -> colors.infoBlue
        isIncome -> colors.incomeGreen
        else -> colors.expenseCoral
    }
    val icon = when {
        isTransfer -> Icons.Outlined.SwapHoriz
        isIncome -> Icons.Outlined.ArrowDownward
        else -> Icons.Outlined.ArrowUpward
    }
    val prefix = when {
        isTransfer -> ""
        isIncome -> "+"
        else -> "-"
    }
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                CategoryAvatarIcon(
                    categoryName = subtitle.substringBefore(" •").ifBlank { title },
                    isIncome = isIncome,
                    size = 40.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            CurrencyAmount(
                amount = amount,
                masked = masked,
                prefix = prefix,
                color = if (isIncome) colors.incomeGreen else if (isTransfer) colors.infoBlue else colors.textPrimary,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            color = Color.Transparent,
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
        ) {
            rowContent()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) { rowContent() }
    }
}

@Composable
fun TransactionGroupHeader(
    dateLabel: String,
    countLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(dateLabel, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        if (countLabel != null) {
            Text(countLabel, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
    }
}

@Composable
fun FilterBar(
    items: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { index, (label, selected) ->
            FilterChip(
                selected = selected,
                onClick = { onSelect(index) },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = 40.dp),
                shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.emeraldContainer,
                    selectedLabelColor = colors.emeraldAccent,
                ),
            )
        }
    }
}

@Composable
fun DateRangeSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterBar(
        items = options.mapIndexed { idx, label -> label to (idx == selectedIndex) },
        onSelect = onSelect,
        modifier = modifier,
    )
}

@Composable
fun BudgetProgress(
    title: String,
    spent: Money,
    limit: Money,
    utilizationPercent: Int,
    alertLabel: String? = null,
    masked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val targetFraction = (utilizationPercent / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = PocketPilotThemeTokens.motion.progressMs),
    )
    val barColor = when {
        utilizationPercent >= 100 -> colors.expenseCoral
        utilizationPercent >= 80 -> colors.warningAmber
        else -> colors.emeraldAccent
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${spent.format(masked = masked)} / ${limit.format(masked = masked)} ($utilizationPercent%)",
                style = PocketPilotThemeTokens.numeric.label,
                color = barColor,
                maxLines = 1,
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = colors.secondarySurface,
        )
        if (alertLabel != null) {
            Text(alertLabel, style = MaterialTheme.typography.labelSmall, color = barColor)
        }
    }
}

@Composable
fun GoalProgressCard(
    name: String,
    saved: Money,
    target: Money,
    progressPercent: Int,
    timelineLabel: String,
    masked: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val animatedProgress by animateFloatAsState(
        targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = PocketPilotThemeTokens.motion.progressMs),
    )
    PocketPilotCard(modifier = modifier, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            MetricBadge(
                text = "$progressPercent%",
                containerColor = if (progressPercent >= 100) colors.incomeGreen else colors.emeraldAccent,
                contentColor = if (progressPercent >= 100) colors.incomeGreen else colors.emeraldAccent,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = colors.emeraldAccent,
            trackColor = colors.secondarySurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${saved.format(masked = masked)} of ${target.format(masked = masked)}",
                style = PocketPilotThemeTokens.numeric.label,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = timelineLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CategoryBreakdown(
    items: List<Triple<String, Money, Color>>,
    masked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val total = items.sumOf { it.second.minorUnits }.coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (name, amount, color) ->
            val pct = ((amount.minorUnits * 100L) / total).toInt()
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                    Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${amount.format(masked = masked)} ($pct%)", style = PocketPilotThemeTokens.numeric.label, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun ChartLegend(
    entries: List<Pair<String, Color>>,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        entries.forEach { (label, dotColor) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun DatePickerField(
    label: String,
    valueText: String,
    onPresetSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PocketPilotCard(containerColor = colors.elevatedSurface) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(18.dp))
                Column {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(valueText, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
        }
        FilterBar(
            items = listOf("Today" to false, "Yesterday" to false, "-7 Days" to false, "+30 Days" to false),
            onSelect = { idx ->
                val offsetDays = when (idx) {
                    0 -> 0
                    1 -> -1
                    2 -> -7
                    else -> 30
                }
                onPresetSelect(offsetDays)
            },
        )
    }
}

@Composable
fun AccountSelector(
    accounts: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterBar(
        items = accounts.map { (id, name) -> name to (id == selectedId) },
        onSelect = { idx -> accounts.getOrNull(idx)?.let { onSelect(it.first) } },
        modifier = modifier,
    )
}

@Composable
fun CategorySelector(
    categories: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterBar(
        items = categories.map { (id, name) -> name to (id == selectedId) },
        onSelect = { idx -> categories.getOrNull(idx)?.let { onSelect(it.first) } },
        modifier = modifier,
    )
}

@Composable
fun NotificationBadge(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Box(modifier = modifier) {
        PocketIconButton(
            icon = Icons.Outlined.Notifications,
            contentDescription = if (unreadCount > 0) "Notifications, $unreadCount unread" else "Notifications, no unread",
            onClick = onClick,
            tint = colors.textPrimary,
        )
        if (unreadCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .semantics { contentDescription = "$unreadCount unread notifications" },
                shape = CircleShape,
                color = colors.expenseCoral,
            ) {
                Text(
                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun NotificationItem(
    title: String,
    message: String,
    typeLabel: String,
    timestampLabel: String,
    isRead: Boolean,
    isUrgent: Boolean,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val tint = if (isUrgent) colors.expenseCoral else colors.emeraldAccent
    PocketPilotCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (isRead) colors.deepSurface else colors.elevatedSurface,
        borderColor = if (isRead) colors.cardBorder else tint.copy(alpha = 0.45f),
        onClick = onOpen,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MetricBadge(text = typeLabel, containerColor = tint, contentColor = tint)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(timestampLabel, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                if (!isRead) {
                    Surface(
                        onClick = onMarkRead,
                        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
                        color = colors.emeraldContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Mark as read", tint = colors.emeraldAccent, modifier = Modifier.size(14.dp))
                            Text("Mark read", style = MaterialTheme.typography.labelSmall, color = colors.emeraldAccent)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Open details", style = MaterialTheme.typography.labelMedium, color = colors.emeraldAccent)
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(14.dp))
        }
    }
}
