package com.pocketpilot.feature.voice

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketErrorState
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionKind
import com.pocketpilot.domain.voice.SpeechRecognitionResult
import com.pocketpilot.domain.voice.SpeechRecognizer
import com.pocketpilot.domain.voice.VoiceTransactionDraft
import com.pocketpilot.domain.voice.VoiceTransactionParser
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

private val VOICE_EXAMPLES = listOf(
    "Spent 250 rupees on food today.",
    "Received 15,000 rupees salary yesterday.",
    "Paid 800 rupees for electricity.",
    "Spent 120 rupees on Uber.",
    "Received 2,500 rupees from Rahul.",
    "Bought groceries for 1,200 rupees using credit card.",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceEntryScreen(
    accounts: List<FinancialAccount>,
    categories: List<Category>,
    repository: FinanceRepository,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val activeAccounts = accounts.filter { !it.isArchived }

    var transcript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var speechStatusMessage by remember { mutableStateOf<String?>(null) }
    var speechErrorMessage by remember { mutableStateOf<String?>(null) }
    var savedSuccessMessage by remember { mutableStateOf<String?>(null) }

    var draft by remember { mutableStateOf<VoiceTransactionDraft?>(null) }
    var editKind by remember { mutableStateOf(TransactionKind.EXPENSE) }
    var editTitle by remember { mutableStateOf("") }
    var editAmountText by remember { mutableStateOf("") }
    var editAccountId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id ?: "") }
    var editCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id ?: "") }
    var editNotes by remember { mutableStateOf("") }

    var duplicateCount by remember { mutableStateOf(0) }
    var showConfirmSave by remember { mutableStateOf(false) }

    fun applyParsedTranscript(text: String) {
        transcript = text
        savedSuccessMessage = null
        val parsed = VoiceTransactionParser.parse(
            transcript = text,
            defaultCurrency = CurrencyCode.INR,
            accounts = activeAccounts,
            categories = categories,
            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
        )
        draft = parsed
        editKind = parsed.kind
        editTitle = parsed.title
        editAmountText = parsed.amount?.let {
            val factor = it.currency.minorFactor
            val major = it.minorUnits / factor
            val minor = it.minorUnits % factor
            if (minor == 0L) major.toString() else "$major.${minor.toString().padStart(2, '0')}"
        } ?: ""
        editAccountId = parsed.accountId ?: activeAccounts.firstOrNull()?.id.orEmpty()
        editCategoryId = parsed.categoryId ?: categories.firstOrNull { it.kind == parsed.kind }?.id.orEmpty()
        editNotes = parsed.notes
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice Transaction Entry", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Speak or type naturally — review and confirm before saving",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                MetricBadge(
                    text = if (SpeechRecognizer.isNativeSpeechSupported()) "Mic Supported" else "Manual Fallback Ready",
                    containerColor = if (SpeechRecognizer.isNativeSpeechSupported()) colors.emeraldAccent else colors.infoBlue,
                    contentColor = if (SpeechRecognizer.isNativeSpeechSupported()) colors.emeraldAccent else colors.infoBlue,
                )
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("1. Voice or Text Input", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    PocketPrimaryButton(
                        text = if (isListening) "Listening…" else "Speak Now",
                        enabled = !isListening,
                        onClick = {
                            isListening = true
                            speechErrorMessage = null
                            speechStatusMessage = null
                            scope.launch {
                                when (val res = SpeechRecognizer.recognizeOnce()) {
                                    is SpeechRecognitionResult.Success -> {
                                        speechStatusMessage = "Speech captured locally."
                                        applyParsedTranscript(res.transcript)
                                    }
                                    is SpeechRecognitionResult.PermissionDenied -> {
                                        speechErrorMessage = res.reason
                                    }
                                    is SpeechRecognitionResult.Unavailable -> {
                                        speechErrorMessage = res.reason
                                    }
                                    is SpeechRecognitionResult.Error -> {
                                        speechErrorMessage = res.message
                                    }
                                    SpeechRecognitionResult.Cancelled -> {
                                        speechStatusMessage = "Voice capture cancelled."
                                    }
                                }
                                isListening = false
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                PocketTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = "Transaction sentence",
                    placeholder = "e.g. Spent 250 rupees on food today.",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketSecondaryButton(
                        text = "Parse Text",
                        enabled = transcript.isNotBlank(),
                        onClick = { applyParsedTranscript(transcript) },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Quick Examples", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VOICE_EXAMPLES.forEach { sample ->
                        FilterChip(
                            selected = false,
                            onClick = { applyParsedTranscript(sample) },
                            label = { Text(sample) },
                        )
                    }
                }
            }
        }

        if (isListening) {
            item { PocketLoadingState("Listening for speech…") }
        }
        if (speechStatusMessage != null) {
            item {
                PocketCard(borderColor = colors.infoBlue) {
                    Text(speechStatusMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.infoBlue)
                }
            }
        }
        if (speechErrorMessage != null) {
            item { PocketErrorState(message = speechErrorMessage!!) }
        }
        if (savedSuccessMessage != null) {
            item {
                PocketCard(containerColor = colors.elevatedSurface, borderColor = colors.emeraldAccent) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.emeraldAccent)
                        Text(savedSuccessMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.emeraldAccent)
                    }
                }
            }
        }

        if (draft != null) {
            item {
                val selectedAcc = activeAccounts.firstOrNull { it.id == editAccountId } ?: activeAccounts.firstOrNull()
                val currency = selectedAcc?.currentBalance?.currency ?: CurrencyCode.INR
                val matchingCategories = categories.filter { it.kind == editKind }

                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("2. Review & Edit Draft (Confirmation Required)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (draft!!.clarificationNeeded != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warningAmber)
                            Text(draft!!.clarificationNeeded!!, style = MaterialTheme.typography.labelMedium, color = colors.warningAmber)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionKind.entries.forEach { k ->
                            FilterChip(
                                selected = editKind == k,
                                onClick = {
                                    editKind = k
                                    categories.firstOrNull { it.kind == k }?.let { editCategoryId = it.id }
                                },
                                label = { Text(k.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    PocketTextField(value = editTitle, onValueChange = { editTitle = it }, label = "Description / Title")
                    Spacer(modifier = Modifier.height(8.dp))
                    PocketTextField(
                        value = editAmountText,
                        onValueChange = { editAmountText = it },
                        label = "Amount (${currency.code})",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Account", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = editAccountId == acc.id,
                                onClick = { editAccountId = acc.id },
                                label = { Text(acc.name) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingCategories.forEach { cat ->
                            FilterChip(
                                selected = editCategoryId == cat.id,
                                onClick = { editCategoryId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    PocketTextField(value = editNotes, onValueChange = { editNotes = it }, label = "Notes")
                    Spacer(modifier = Modifier.height(12.dp))
                    PocketPrimaryButton(
                        text = "Confirm & Save Transaction",
                        enabled = editTitle.isNotBlank() && editAmountText.isNotBlank() && selectedAcc != null,
                        onClick = {
                            scope.launch {
                                val parsedMoney = runCatching { Money.parse(editAmountText, currency) }.getOrNull()
                                if (parsedMoney == null || !parsedMoney.isPositive) {
                                    speechErrorMessage = "Please enter a valid positive amount."
                                    return@launch
                                }
                                duplicateCount = repository.findPotentialDuplicates(
                                    accountId = selectedAcc!!.id,
                                    kind = editKind,
                                    amount = parsedMoney,
                                    title = editTitle,
                                    occurredAtEpochMs = draft!!.occurredAtEpochMs,
                                ).size
                                showConfirmSave = true
                            }
                        },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showConfirmSave && draft != null) {
        val selectedAcc = activeAccounts.firstOrNull { it.id == editAccountId } ?: activeAccounts.first()
        val parsedMoney = Money.parse(editAmountText, selectedAcc.currentBalance.currency)
        val dupNote = if (duplicateCount > 0) " Warning: $duplicateCount potential duplicate(s) already exist today." else ""
        PocketConfirmDialog(
            title = "Confirm Transaction",
            message = "Save ${editKind.name}: '$editTitle' for ${parsedMoney.format()} in '${selectedAcc.name}'?$dupNote",
            confirmLabel = "Save",
            onConfirm = {
                showConfirmSave = false
                scope.launch {
                    repository.addTransaction(
                        accountId = selectedAcc.id,
                        categoryId = editCategoryId,
                        kind = editKind,
                        amount = parsedMoney,
                        title = editTitle,
                        notes = editNotes,
                        tags = listOf("voice-entry"),
                        occurredAtEpochMs = draft!!.occurredAtEpochMs,
                    )
                    savedSuccessMessage = "Saved '$editTitle' (${parsedMoney.format()}) to ${selectedAcc.name}."
                    draft = null
                    transcript = ""
                }
            },
            onDismiss = { showConfirmSave = false },
        )
    }
}
