package com.pocketpilot.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionKind
import com.pocketpilot.feature.navigation.PocketPilotDestination
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToLong

/**
 * Floating pill-style bottom navigation dock inspired by modern fintech UI.
 * Features spring-press feedback, animated active pill, and zero text truncation.
 */
@Composable
fun PocketFloatingNavBar(
    destinations: List<PocketPilotDestination>,
    selected: PocketPilotDestination,
    onSelect: (PocketPilotDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = if (colors.isDark) Color(0xFF131F1A) else Color(0xFF0E1B14),
            border = BorderStroke(1.dp, if (colors.isDark) colors.cardBorder else Color(0xFF20362B)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val isSelected = dest == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF6FE38B) else Color.Transparent,
                        animationSpec = tween(motion.stateTransitionMs),
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF062114) else Color(0xFFA7B8AF),
                        animationSpec = tween(motion.stateTransitionMs),
                    )
                    val hPad by animateDpAsState(
                        targetValue = if (isSelected) 14.dp else 10.dp,
                        animationSpec = if (motion.reducedMotion) tween(0) else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )

                    Surface(
                        onClick = { onSelect(dest) },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(22.dp),
                        color = pillBg,
                        modifier = Modifier.pocketSpringPress(interaction, pressedScale = 0.92f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = hPad, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.compactLabel,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                            if (isSelected) {
                                Text(
                                    text = dest.compactLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF062114),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen expanding emerald circular reveal confirmation overlay
 * inspired by the reference video's transaction confirmation animation.
 */
@Composable
fun PocketSuccessRevealOverlay(
    amountText: String,
    subtitle: String,
    onDismiss: () -> Unit,
) {
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val revealProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val checkScale = remember { Animatable(if (reducedMotion) 1f else 0.4f) }
    val contentAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            launch {
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380),
                )
            }
            launch {
                contentAlpha.animateTo(1f, animationSpec = tween(durationMillis = 280, delayMillis = 120))
            }
            launch {
                checkScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 1.1f
            drawCircle(
                color = Color(0xFF15C65B),
                radius = maxRadius * revealProgress.value,
                center = Offset(size.width / 2f, size.height * 0.58f),
            )
        }

        Column(
            modifier = Modifier
                .padding(24.dp)
                .graphicsLayer { alpha = contentAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = checkScale.value
                        scaleY = checkScale.value
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Confirmed",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Text(
                text = amountText,
                style = PocketPilotThemeTokens.numeric.display.copy(fontSize = 36.sp),
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Tap anywhere to continue",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

/**
 * Tactile Quick Entry Modal with real-time calculator keypad (+, -, ×, ÷),
 * spring-pressed numeric keys, account/category selectors, and real SQLDelight saving.
 */
@Composable
fun PocketQuickCalculatorSheet(
    initialKind: TransactionKind,
    currency: CurrencyCode,
    accounts: List<FinancialAccount>,
    categories: List<Category>,
    onSave: (
        accountId: String,
        categoryId: String,
        kind: TransactionKind,
        amount: Money,
        title: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var kind by remember { mutableStateOf(initialKind) }
    var expression by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }

    val matchingCategories = remember(categories, kind) {
        categories.filter { it.kind == kind }.ifEmpty { categories }
    }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var selectedCategoryId by remember(matchingCategories) {
        mutableStateOf(matchingCategories.firstOrNull()?.id.orEmpty())
    }

    val evaluatedMajor = remember(expression) { evaluateSimpleExpression(expression) }
    val evaluatedMinor = remember(evaluatedMajor) {
        if (evaluatedMajor != null && evaluatedMajor > 0.0) (evaluatedMajor * 100.0).roundToLong() else 0L
    }
    val hasOperator = remember(expression) {
        expression.any { it == '+' || it == '-' || it == '×' || it == '÷' }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.deepSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header: Expense / Income toggle + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.elevatedSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(TransactionKind.EXPENSE to "Expense", TransactionKind.INCOME to "Income").forEach { (k, label) ->
                            val sel = kind == k
                            Surface(
                                onClick = { kind = k },
                                shape = RoundedCornerShape(11.dp),
                                color = if (sel) colors.emeraldAccent else Color.Transparent,
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.textMuted)
                    }
                }

                // Live animated amount display
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (expression.isBlank()) "${currency.symbol}0.00" else "${currency.symbol}$expression",
                        style = PocketPilotThemeTokens.numeric.display.copy(fontSize = 34.sp),
                        color = if (expression.isBlank()) colors.textMuted else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasOperator && evaluatedMinor > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.emeraldContainer,
                        ) {
                            Text(
                                text = "= ${Money(evaluatedMinor, currency).format()}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.Bold),
                                color = colors.emeraldAccent,
                            )
                        }
                    }
                }

                // Optional quick note/title + Account & Category pickers
                PocketTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = "Title (e.g., Coffee, Groceries, Salary)",
                )

                if (accounts.isNotEmpty()) {
                    AccountSelector(
                        accounts = accounts.map { it.id to it.name },
                        selectedId = selectedAccountId,
                        onSelect = { selectedAccountId = it },
                    )
                }

                if (matchingCategories.isNotEmpty()) {
                    CategorySelector(
                        categories = matchingCategories.map { it.id to it.name },
                        selectedId = selectedCategoryId,
                        onSelect = { selectedCategoryId = it },
                    )
                }

                // Calculator operators row (+, -, ×, ÷)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("+", "-", "×", "÷").forEach { op ->
                        KeypadButton(
                            label = op,
                            isOperator = true,
                            onClick = {
                                if (expression.isNotEmpty() && expression.last().isDigit()) {
                                    expression += op
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 3x4 Numeric keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(".", "0", "⌫"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowKeys.forEach { key ->
                                KeypadButton(
                                    label = key,
                                    isBackspace = key == "⌫",
                                    onClick = {
                                        when (key) {
                                            "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                            "." -> {
                                                val lastSeg = expression.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                                                if (!lastSeg.contains('.')) {
                                                    expression += if (lastSeg.isEmpty()) "0." else "."
                                                }
                                            }
                                            else -> if (expression.length < 18) expression += key
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                PrimaryButton(
                    text = if (evaluatedMinor > 0L) {
                        "Confirm ${Money(evaluatedMinor, currency).format()}"
                    } else {
                        "Enter Amount"
                    },
                    enabled = evaluatedMinor > 0L && selectedAccountId.isNotBlank() && selectedCategoryId.isNotBlank(),
                    onClick = {
                        val resolvedCat = matchingCategories.firstOrNull { it.id == selectedCategoryId }
                        val resolvedTitle = titleText.trim().ifBlank { resolvedCat?.name ?: kind.name }
                        onSave(
                            selectedAccountId,
                            selectedCategoryId,
                            kind,
                            Money(evaluatedMinor, currency),
                            resolvedTitle,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    isOperator: Boolean = false,
    isBackspace: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(14.dp),
        color = if (isOperator) colors.emeraldContainer else colors.elevatedSurface,
        modifier = modifier
            .height(48.dp)
            .pocketSpringPress(interaction, pressedScale = 0.92f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Backspace",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = label,
                    style = PocketPilotThemeTokens.numeric.title.copy(
                        fontWeight = if (isOperator) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isOperator) colors.emeraldAccent else colors.textPrimary,
                )
            }
        }
    }
}

/**
 * Evaluates simple left-to-right arithmetic expressions (e.g. "143×2", "500+120").
 */
private fun evaluateSimpleExpression(raw: String): Double? {
    if (raw.isBlank()) return null
    val cleaned = raw.trimEnd('+', '-', '×', '÷', '.')
    if (cleaned.isBlank()) return null

    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    cleaned.forEach { ch ->
        if (ch == '+' || ch == '-' || ch == '×' || ch == '÷') {
            if (current.isNotEmpty()) {
                tokens.add(current.toString())
                current.clear()
            }
            tokens.add(ch.toString())
        } else {
            current.append(ch)
        }
    }
    if (current.isNotEmpty()) tokens.add(current.toString())
    if (tokens.isEmpty()) return null

    var acc = tokens[0].toDoubleOrNull() ?: return null
    var i = 1
    while (i + 1 < tokens.size) {
        val op = tokens[i]
        val next = tokens[i + 1].toDoubleOrNull() ?: return null
        acc = when (op) {
            "+" -> acc + next
            "-" -> acc - next
            "×" -> acc * next
            "÷" -> if (next == 0.0) return null else acc / next
            else -> acc
        }
        i += 2
    }
    return acc
}
