package com.pocketpilot.feature.voice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.VoiceParticleGlobe
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketErrorState
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketResponsivePage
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

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Voice Entry",
                subtitle = "Speak naturally to parse and confirm transactions",
            )
        }
        item {
            val heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(heroGradient)
                    .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Text(
                            text = if (isListening) "Listening… Speak now" else if (SpeechRecognizer.isNativeSpeechSupported()) "Voice Orb Ready" else "Text Mode",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF4CE88A),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    VoiceParticleGlobe(
                        isListening = isListening,
                        onClick = {
                            if (isListening) return@VoiceParticleGlobe
                            isListening = true
                            speechErrorMessage = null
                            speechStatusMessage = null
                            scope.launch {
                                when (val res = SpeechRecognizer.recognizeOnce()) {
                                    is SpeechRecognitionResult.Success -> {
                                        speechStatusMessage = "Speech captured."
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

                    Text(
                        text = if (isListening) "Listening… Speak clearly" else "Tap the orb to speak a transaction",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                    Text(
                        text = "Example: \"I spent 500 rupees on food\" • \"Received 15000 rupees salary\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    Text(
                        text = "On-device parsing • Audio is never stored",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5C982),
                    )
                }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                PocketTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = "Or type naturally",
                    placeholder = "e.g. Coffee 150 today",
                )
                Spacer(modifier = Modifier.height(10.dp))
                PocketSecondaryButton(
                    text = "Parse Text",
                    enabled = transcript.isNotBlank(),
                    onClick = { applyParsedTranscript(transcript) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Try an example", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                val shortExamples = listOf(
                    "Food ₹250" to "Spent 250 rupees on food today.",
                    "Salary ₹15,000" to "Received 15,000 rupees salary yesterday.",
                    "Uber ₹120" to "Spent 120 rupees on Uber.",
                )
                FilterBar(
                    items = shortExamples.map { it.first to false },
                    onSelect = { idx -> applyParsedTranscript(shortExamples[idx].second) },
                )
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
