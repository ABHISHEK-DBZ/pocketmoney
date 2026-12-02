package com.pocketpilot.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.intelligence.ai.AiConsentSettings
import com.pocketpilot.intelligence.ai.AiExecutionSource
import com.pocketpilot.intelligence.ai.AiMessage
import com.pocketpilot.intelligence.ai.AiMessageRole
import com.pocketpilot.intelligence.ai.HybridAiOrchestrator
import com.pocketpilot.intelligence.ai.LocalAiEngine
import com.pocketpilot.intelligence.ai.ReadOnlyFinancialTools
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    messages: List<AiMessage>,
    consent: AiConsentSettings,
    tools: ReadOnlyFinancialTools,
    repository: FinanceRepository,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val orchestrator = remember { HybridAiOrchestrator() }

    var inputQuery by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    fun submitQuestion(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || isThinking) return
        inputQuery = ""
        isThinking = true
        scope.launch {
            try {
                val now = Clock.System.now().toEpochMilliseconds()
                val userMsg = AiMessage(
                    id = "user-$now",
                    role = AiMessageRole.USER,
                    text = clean,
                    createdAtEpochMs = now,
                )
                repository.saveAIMessage(userMsg)
                val reply = orchestrator.ask(clean, consent, tools)
                repository.saveAIMessage(reply)
            } finally {
                isThinking = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PocketPilot AI Assistant", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge(
                        text = if (consent.cloudAiEnabled) "Cloud Consented + Local Fallback" else "Offline Local Mode (Default)",
                        containerColor = if (consent.cloudAiEnabled) colors.infoBlue else colors.emeraldAccent,
                        contentColor = if (consent.cloudAiEnabled) colors.infoBlue else colors.emeraldAccent,
                    )
                    MetricBadge(
                        text = "Read-Only",
                        containerColor = colors.textMuted,
                        contentColor = colors.textMuted,
                    )
                }
            }
            Row {
                PocketSecondaryButton(text = "Privacy", onClick = { showPrivacyDialog = true })
                IconButton(onClick = { showClearConfirm = true }, enabled = messages.isNotEmpty()) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear history", tint = colors.textMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    PocketEmptyState(
                        title = "Ask anything about your finances",
                        description = "All answers use deterministic local calculations from your stored data. The assistant is strictly read-only and never modifies accounts.",
                        icon = Icons.Outlined.AutoAwesome,
                    )
                }
                item {
                    Text("Suggested Questions", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LocalAiEngine.suggestedQuestions.forEach { q ->
                            FilterChip(
                                selected = false,
                                onClick = { submitQuestion(q) },
                                label = { Text(q) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == AiMessageRole.USER
                    PocketCard(
                        containerColor = if (isUser) colors.emeraldContainer else colors.deepSurface,
                        borderColor = if (isUser) colors.emeraldAccent.copy(alpha = 0.5f) else colors.cardBorder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isUser) "You" else "PocketPilot AI",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isUser) colors.emeraldAccent else colors.infoBlue,
                            )
                            if (!isUser) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MetricBadge(
                                        text = msg.source.label,
                                        containerColor = if (msg.source == AiExecutionSource.CLOUD_ENHANCED) colors.infoBlue else colors.emeraldAccent,
                                        contentColor = if (msg.source == AiExecutionSource.CLOUD_ENHANCED) colors.infoBlue else colors.emeraldAccent,
                                    )
                                    if (msg.isEstimate) {
                                        MetricBadge(
                                            text = "Estimate",
                                            containerColor = colors.warningAmber,
                                            contentColor = colors.warningAmber,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)

                        if (msg.calculations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(6.dp))
                            msg.calculations.forEach { step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(step.label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    Text(
                                        step.value,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }

                        if (msg.followUpPrompts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                msg.followUpPrompts.forEach { follow ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { submitQuestion(follow) },
                                        label = { Text(follow) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isThinking) {
                item { PocketLoadingState("Analyzing local financial records…") }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PocketTextField(
                value = inputQuery,
                onValueChange = { inputQuery = it },
                label = "Ask about spending, budgets, affordability, or goals",
                modifier = Modifier.weight(1f),
            )
            PocketPrimaryButton(
                text = "Ask",
                enabled = inputQuery.isNotBlank() && !isThinking,
                onClick = { submitQuestion(inputQuery) },
            )
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = colors.deepSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.emeraldAccent)
                    Text("AI Privacy & Consent Controls", color = colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Cloud AI is disabled by default. When enabled, only redacted summaries (savings rate %, top category shares, and alert counts) may be sent to a configured backend proxy — never passwords, tokens, or bank credentials.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Allow Optional Cloud AI", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Switch(
                            checked = consent.cloudAiEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.updateAIConsent(enabled, consent.redactSensitiveAmounts)
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mask Exact Balances in Cloud Context", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Switch(
                            checked = consent.redactSensitiveAmounts,
                            onCheckedChange = { redact ->
                                scope.launch {
                                    repository.updateAIConsent(consent.cloudAiEnabled, redact)
                                }
                            },
                        )
                    }
                    Text(
                        "Permissions: Strictly Read-Only. AI cannot create, edit, or delete financial records.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emeraldAccent,
                    )
                }
            },
            confirmButton = {
                PocketPrimaryButton(text = "Done", onClick = { showPrivacyDialog = false })
            },
        )
    }

    if (showClearConfirm) {
        PocketConfirmDialog(
            title = "Clear Conversation History",
            message = "Remove all AI conversation messages stored locally?",
            confirmLabel = "Clear",
            onConfirm = {
                showClearConfirm = false
                scope.launch { repository.clearAIConversations() }
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}
