package com.pocketpilot.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

@Composable
fun PocketPilotCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PocketPilotThemeTokens.colors.deepSurface,
    borderColor: Color = PocketPilotThemeTokens.colors.cardBorder,
    radius: Dp = PocketPilotThemeTokens.radii.card,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.pocketSpringPress(interactionSource, pressedScale = 0.982f),
            shape = shape,
            color = containerColor,
            border = border,
            interactionSource = interactionSource,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PocketPilotThemeTokens.colors.deepSurface,
    borderColor: Color = PocketPilotThemeTokens.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = PocketPilotCard(
    modifier = modifier,
    containerColor = containerColor,
    borderColor = borderColor,
    contentPadding = contentPadding,
    onClick = onClick,
    content = content,
)

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pocketSpringPress(interactionSource, pressedScale = 0.965f),
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.emeraldAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = colors.secondarySurface,
            disabledContentColor = colors.textMuted,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PocketPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) = PrimaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, isLoading = isLoading)

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PocketPilotThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pocketSpringPress(interactionSource, pressedScale = 0.97f),
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        border = BorderStroke(1.dp, colors.cardBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = colors.textPrimary,
            disabledContentColor = colors.textMuted,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PocketSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = SecondaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)

@Composable
fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pocketSpringPress(interactionSource, pressedScale = 0.965f),
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.expenseCoral,
            contentColor = Color.White,
            disabledContainerColor = colors.secondarySurface,
            disabledContentColor = colors.textMuted,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PocketIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PocketPilotThemeTokens.colors.textSecondary,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint)
    }
}

@Composable
fun PocketFab(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Add,
    contentDescription: String = text ?: "Add",
) {
    val colors = PocketPilotThemeTokens.colors
    if (text != null) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.card),
            containerColor = colors.emeraldAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(icon, contentDescription = null) },
            text = { Text(text, style = MaterialTheme.typography.titleMedium) },
        )
    } else {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.card),
            containerColor = colors.emeraldAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(icon, contentDescription = contentDescription)
        }
    }
}

@Composable
fun FormInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val colors = PocketPilotThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder) }) else null,
        singleLine = singleLine,
        isError = isError,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.emeraldAccent,
            unfocusedBorderColor = colors.cardBorder,
            focusedLabelColor = colors.emeraldAccent,
            unfocusedLabelColor = colors.textMuted,
            errorBorderColor = colors.expenseCoral,
            errorLabelColor = colors.expenseCoral,
        ),
    )
}

@Composable
fun PocketTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
) = FormInput(
    value = value,
    onValueChange = onValueChange,
    label = label,
    modifier = modifier,
    placeholder = placeholder,
    singleLine = singleLine,
    isError = isError,
    supportingText = supportingText,
)

@Composable
fun AmountInput(
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String,
    label: String = "Amount",
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    showKeypad: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { next ->
                val filtered = next.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) onValueChange(filtered)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            prefix = {
                Text(
                    text = "$currencySymbol ",
                    style = PocketPilotThemeTokens.numeric.title,
                    color = colors.textSecondary,
                )
            },
            textStyle = PocketPilotThemeTokens.numeric.title.copy(color = colors.textPrimary),
            singleLine = true,
            isError = isError,
            supportingText = supportingText?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.emeraldAccent,
                unfocusedBorderColor = colors.cardBorder,
                focusedLabelColor = colors.emeraldAccent,
                unfocusedLabelColor = colors.textMuted,
                errorBorderColor = colors.expenseCoral,
            ),
        )
        if (showKeypad) {
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "DEL"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { key ->
                            Surface(
                                onClick = {
                                    when (key) {
                                        "DEL" -> if (value.isNotEmpty()) onValueChange(value.dropLast(1))
                                        "." -> if (!value.contains(".")) onValueChange(if (value.isEmpty()) "0." else "$value.")
                                        else -> onValueChange(value + key)
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
                                color = colors.elevatedSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            imageVector = Icons.Outlined.Backspace,
                                            contentDescription = "Backspace",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = PocketPilotThemeTokens.numeric.title,
                                            color = colors.textPrimary,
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

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Search transactions, accounts…",
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = colors.textMuted) },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textMuted)
        },
        singleLine = true,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.emeraldAccent,
            unfocusedBorderColor = colors.cardBorder,
            focusedContainerColor = colors.deepSurface,
            unfocusedContainerColor = colors.deepSurface,
        ),
    )
}

@Composable
fun MetricBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
        color = containerColor.copy(alpha = 0.14f),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            if (isDestructive) {
                DestructiveButton(text = confirmLabel, onClick = onConfirm)
            } else {
                PrimaryButton(text = confirmLabel, onClick = onConfirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(dismissLabel, color = colors.textSecondary)
            }
        },
    )
}

@Composable
fun PocketConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
) = ConfirmationDialog(
    title = title,
    message = message,
    confirmLabel = confirmLabel,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
    dismissLabel = dismissLabel,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketBottomSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = colors.deepSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
            content()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmationSheet(
    title: String,
    summaryLines: List<Pair<String, String>>,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketBottomSheet(onDismissRequest = onDismiss, title = title) {
        PocketPilotCard(containerColor = colors.elevatedSurface) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summaryLines.forEach { (k, v) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        Text(v, style = PocketPilotThemeTokens.numeric.body, color = colors.textPrimary)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = "Review / Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
            if (isDestructive) {
                DestructiveButton(text = confirmLabel, onClick = onConfirm, modifier = Modifier.weight(1f))
            } else {
                PrimaryButton(text = confirmLabel, onClick = onConfirm, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun PocketSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val colors = PocketPilotThemeTokens.colors
    Snackbar(
        snackbarData = data,
        modifier = modifier,
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        containerColor = colors.elevatedSurface,
        contentColor = colors.textPrimary,
        actionColor = colors.emeraldAccent,
    )
}

@Composable
fun LoadingSkeleton(
    modifier: Modifier = Modifier,
    lines: Int = 3,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(lines) { idx ->
                val widthFraction = when (idx % 3) {
                    0 -> 0.55f
                    1 -> 0.9f
                    else -> 0.72f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(widthFraction)
                        .height(if (idx == 0) 18.dp else 14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.secondarySurface),
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.emeraldContainer,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.emeraldAccent,
                    modifier = Modifier.padding(10.dp).size(26.dp),
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, textAlign = TextAlign.Center)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun PocketEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) = EmptyState(
    title = title,
    description = description,
    modifier = modifier,
    icon = icon,
    actionLabel = actionLabel,
    onAction = onAction,
)

@Composable
fun PocketLoadingState(
    label: String = "Loading financial data…",
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.emeraldAccent,
                strokeWidth = 2.5.dp,
            )
            Spacer(modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        LoadingSkeleton(lines = 3)
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = colors.expenseCoral.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Error",
                    tint = colors.expenseCoral,
                )
                Text(
                    text = "Unable to load data",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.expenseCoral,
                )
            }
            Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            if (onRetry != null) {
                SecondaryButton(text = "Retry", onClick = onRetry)
            }
        }
    }
}

@Composable
fun PocketErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) = ErrorState(message = message, onRetry = onRetry, modifier = modifier)

@Composable
fun OfflineStatusBanner(
    statusLabel: String,
    detail: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
) {
    val colors = PocketPilotThemeTokens.colors
    val tint = if (isWarning) colors.warningAmber else colors.infoBlue
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.CloudOff,
                contentDescription = statusLabel,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(statusLabel, style = MaterialTheme.typography.labelMedium, color = tint)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
    }
}

enum class SyncDisplayState(val label: String) {
    LOCAL_ONLY("Local Only"),
    OFFLINE("Offline Mode"),
    SERVER_DISCONNECTED("Server Disconnected"),
    SYNC_PENDING("Sync Pending"),
    SYNCING("Syncing"),
    SYNCHRONIZED("Synchronized"),
    CONFLICT("Conflict"),
    SERVER_NOT_CONFIGURED("Server Not Configured"),
}

@Composable
fun SyncStatusIndicator(
    state: SyncDisplayState,
    pendingCount: Int = 0,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val tint by animateColorAsState(
        targetValue = when (state) {
            SyncDisplayState.SYNCHRONIZED -> colors.incomeGreen
            SyncDisplayState.SYNCING -> colors.infoBlue
            SyncDisplayState.SYNC_PENDING -> colors.warningAmber
            SyncDisplayState.CONFLICT -> colors.expenseCoral
            SyncDisplayState.LOCAL_ONLY,
            SyncDisplayState.OFFLINE,
            SyncDisplayState.SERVER_DISCONNECTED,
            SyncDisplayState.SERVER_NOT_CONFIGURED -> colors.textMuted
        },
        animationSpec = tween(durationMillis = PocketPilotThemeTokens.motion.stateTransitionMs),
    )
    val icon = when (state) {
        SyncDisplayState.SYNCHRONIZED -> Icons.Outlined.CloudDone
        SyncDisplayState.SYNCING -> Icons.Outlined.Sync
        SyncDisplayState.CONFLICT -> Icons.Outlined.WarningAmber
        else -> Icons.Outlined.CloudOff
    }
    val label = if (pendingCount > 0 && state == SyncDisplayState.SYNC_PENDING) {
        "${state.label} ($pendingCount)"
    } else {
        state.label
    }
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.heightIn(min = 36.dp),
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
            color = tint.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.smallControl),
            color = tint.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
            content = content,
        )
    }
}
