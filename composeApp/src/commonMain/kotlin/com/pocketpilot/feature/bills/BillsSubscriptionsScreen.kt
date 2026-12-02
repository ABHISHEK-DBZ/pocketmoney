package com.pocketpilot.feature.bills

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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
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
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.bills.BillDisplayStatus
import com.pocketpilot.domain.bills.BillFrequency
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillPaymentRecord
import com.pocketpilot.domain.bills.BillType
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.bills.SubscriptionCycle
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import com.pocketpilot.domain.bills.SubscriptionTemplate
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.notifications.ReminderPlanner
import com.pocketpilot.domain.notifications.ReminderScheduleResult
import com.pocketpilot.domain.notifications.ReminderScheduler
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private enum class BillsSectionTab(val label: String) {
    BILLS("Bills"),
    SUBSCRIPTIONS("Subscriptions"),
    CALENDAR("Calendar & Reminders"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillsSubscriptionsScreen(
    bills: List<BillItem>,
    billPayments: List<BillPaymentRecord>,
    subscriptions: List<SubscriptionItem>,
    accounts: List<FinancialAccount>,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val nowMs = Clock.System.now().toEpochMilliseconds()
    val activeAccounts = accounts.filter { !it.isArchived }

    var activeTab by remember { mutableStateOf(BillsSectionTab.BILLS) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<BillDisplayStatus?>(null) }

    var showBillEditor by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillItem?>(null) }
    var payingBill by remember { mutableStateOf<BillItem?>(null) }
    var deletingBill by remember { mutableStateOf<BillItem?>(null) }

    var showSubEditor by remember { mutableStateOf(false) }
    var editingSub by remember { mutableStateOf<SubscriptionItem?>(null) }
    var deletingSub by remember { mutableStateOf<SubscriptionItem?>(null) }

    var reminderMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val subSummary = remember(subscriptions) {
        BillsSubscriptionsEngine.summarizeSubscriptions(subscriptions, CurrencyCode.INR, nowMs)
    }
    val plannedReminders = remember(bills, subscriptions) {
        ReminderPlanner.planReminders(bills, subscriptions, nowMs)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Bills & Subscriptions", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Reminders, payment history, and recurring commitments (no auto-debits)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeTab == BillsSectionTab.BILLS) {
                        PocketPrimaryButton(text = "Add Bill", onClick = {
                            editingBill = null
                            showBillEditor = true
                        })
                    } else if (activeTab == BillsSectionTab.SUBSCRIPTIONS) {
                        PocketPrimaryButton(text = "Add Subscription", onClick = {
                            editingSub = null
                            showSubEditor = true
                        })
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BillsSectionTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldAccent,
                        ),
                    )
                }
            }
        }

        if (errorMessage != null) {
            item {
                PocketCard(borderColor = colors.expenseCoral) {
                    Text(errorMessage!!, color = colors.expenseCoral, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        when (activeTab) {
            BillsSectionTab.BILLS -> {
                item {
                    PocketTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Search bills or provider reference",
                    )
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All") },
                        )
                        listOf(
                            BillDisplayStatus.OVERDUE,
                            BillDisplayStatus.DUE_SOON,
                            BillDisplayStatus.UPCOMING,
                            BillDisplayStatus.PAID,
                        ).forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st.label) },
                            )
                        }
                    }
                }

                val filteredBills = bills.filter { bill ->
                    val status = BillsSubscriptionsEngine.computeBillStatus(bill, nowMs)
                    val matchesQuery = searchQuery.isBlank() ||
                        bill.title.contains(searchQuery, ignoreCase = true) ||
                        bill.providerReference.contains(searchQuery, ignoreCase = true)
                    val matchesStatus = statusFilter == null || status == statusFilter
                    matchesQuery && matchesStatus
                }

                if (filteredBills.isEmpty()) {
                    item {
                        PocketEmptyState(
                            title = "No bills match your filter",
                            description = "Add electricity, rent, internet, loan, or credit card statement bills.",
                            icon = Icons.Outlined.Schedule,
                            actionLabel = "Add Bill",
                            onAction = {
                                editingBill = null
                                showBillEditor = true
                            },
                        )
                    }
                } else {
                    items(filteredBills, key = { it.id }) { bill ->
                        val status = BillsSubscriptionsEngine.computeBillStatus(bill, nowMs)
                        val statusColor = when (status) {
                            BillDisplayStatus.OVERDUE -> colors.expenseCoral
                            BillDisplayStatus.DUE_SOON -> colors.warningAmber
                            BillDisplayStatus.PAID -> colors.incomeGreen
                            BillDisplayStatus.UPCOMING -> colors.infoBlue
                            BillDisplayStatus.ARCHIVED -> colors.textMuted
                        }
                        val dueDate = Instant.fromEpochMilliseconds(bill.dueAtEpochMs)
                            .toLocalDateTime(TimeZone.UTC).date.toString()

                        PocketCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(bill.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        MetricBadge(text = status.label, containerColor = statusColor, contentColor = statusColor)
                                        MetricBadge(text = bill.billType.label, containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                                    }
                                    Text(
                                        "Due $dueDate • ${bill.frequency.label}" +
                                            (bill.accountName?.let { " • $it" } ?: "") +
                                            (if (bill.providerReference.isNotBlank()) " • Ref: ${bill.providerReference}" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        bill.amount.format(masked = isSensitiveHidden),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                    )
                                    Row {
                                        if (!bill.isPaid && activeAccounts.isNotEmpty()) {
                                            PocketSecondaryButton(text = "Mark Paid", onClick = { payingBill = bill })
                                        }
                                        IconButton(onClick = {
                                            editingBill = bill
                                            showBillEditor = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit bill", tint = colors.textSecondary)
                                        }
                                        IconButton(onClick = {
                                            scope.launch { repository.setBillArchived(bill.id, !bill.isArchived) }
                                        }) {
                                            Icon(Icons.Outlined.Archive, contentDescription = "Archive bill", tint = colors.textMuted)
                                        }
                                        IconButton(onClick = { deletingBill = bill }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete bill", tint = colors.expenseCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (billPayments.isNotEmpty()) {
                    item {
                        Text("Recent Bill Payment History", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    item {
                        PocketCard(modifier = Modifier.fillMaxWidth()) {
                            billPayments.take(8).forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(p.billTitle, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text(
                                            "Paid from ${p.accountName}${if (p.transferId != null) " (Credit settlement)" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                        )
                                    }
                                    Text(
                                        p.amount.format(masked = isSensitiveHidden),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.incomeGreen,
                                    )
                                }
                                if (idx < billPayments.take(8).lastIndex) {
                                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }

            BillsSectionTab.SUBSCRIPTIONS -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PocketCard(modifier = Modifier.weight(1f)) {
                            Text("Monthly Equivalent", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                subSummary.monthlyEquivalent.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                            )
                        }
                        PocketCard(modifier = Modifier.weight(1f)) {
                            Text("Annual Total (${subSummary.activeCount} active)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                subSummary.annualTotal.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.emeraldAccent,
                            )
                        }
                    }
                }

                if (subscriptions.isEmpty()) {
                    item {
                        PocketEmptyState(
                            title = "No subscriptions tracked",
                            description = "Track streaming, cloud storage, productivity, or gym memberships.",
                            actionLabel = "Add Subscription",
                            onAction = {
                                editingSub = null
                                showSubEditor = true
                            },
                        )
                    }
                } else {
                    items(subscriptions, key = { it.id }) { sub ->
                        val statusColor = when (sub.status) {
                            SubscriptionStatus.ACTIVE -> colors.emeraldAccent
                            SubscriptionStatus.PAUSED -> colors.warningAmber
                            SubscriptionStatus.CANCELLED, SubscriptionStatus.EXPIRED -> colors.expenseCoral
                        }
                        val nextDate = Instant.fromEpochMilliseconds(sub.nextBillingEpochMs)
                            .toLocalDateTime(TimeZone.UTC).date.toString()

                        PocketCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(sub.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        MetricBadge(text = sub.status.label, containerColor = statusColor, contentColor = statusColor)
                                        MetricBadge(text = sub.cycle.label, containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                                    }
                                    Text(
                                        "${sub.provider.ifBlank { "Custom" }} • Next renewal: $nextDate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        sub.amount.format(masked = isSensitiveHidden),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                    )
                                    IconButton(onClick = {
                                        editingSub = sub
                                        showSubEditor = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit subscription", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { deletingSub = sub }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete subscription", tint = colors.expenseCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BillsSectionTab.CALENDAR -> {
                item {
                    PocketCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local Reminder Scheduler", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "${plannedReminders.size} active reminder(s) planned from unpaid bills and active subscriptions",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                            }
                            PocketPrimaryButton(
                                text = "Sync Reminders",
                                onClick = {
                                    scope.launch {
                                        reminderMessage = when (val res = ReminderScheduler.scheduleReminders(plannedReminders)) {
                                            is ReminderScheduleResult.Scheduled -> "Confirmed ${res.count} local reminder(s) scheduled."
                                            is ReminderScheduleResult.PermissionDenied -> res.reason
                                            is ReminderScheduleResult.Unsupported -> res.reason
                                        }
                                    }
                                },
                            )
                        }
                        if (reminderMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(reminderMessage!!, style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
                        }
                    }
                }

                items(plannedReminders, key = { it.dedupKey }) { rem ->
                    val dateStr = Instant.fromEpochMilliseconds(rem.triggerAtEpochMs)
                        .toLocalDateTime(TimeZone.UTC).date.toString()
                    PocketCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.emeraldAccent)
                                Column {
                                    Text(rem.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(rem.body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                }
                            }
                            Text(dateStr, style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showBillEditor) {
        BillEditorDialog(
            initial = editingBill,
            accounts = activeAccounts,
            onDismiss = {
                showBillEditor = false
                editingBill = null
            },
            onSave = { title, type, amount, dueDaysFromNow, freq, accId, ref, remEnabled ->
                scope.launch {
                    try {
                        errorMessage = null
                        val dueMs = editingBill?.dueAtEpochMs ?: (nowMs + dueDaysFromNow * 86_400_000L)
                        if (editingBill == null) {
                            repository.createBill(title, type, amount, dueMs, freq, accId, ref, remEnabled)
                        } else {
                            repository.updateBill(
                                billId = editingBill!!.id,
                                title = title,
                                billType = type,
                                amount = amount,
                                dueAtEpochMs = dueMs,
                                frequency = freq,
                                accountId = accId,
                                providerReference = ref,
                                reminderEnabled = remEnabled,
                                reminderLeadDays = editingBill!!.reminderLeadDays,
                                isArchived = editingBill!!.isArchived,
                                isPaid = editingBill!!.isPaid,
                            )
                        }
                        showBillEditor = false
                        editingBill = null
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Failed to save bill"
                    }
                }
            },
        )
    }

    if (payingBill != null && activeAccounts.isNotEmpty()) {
        RecordBillPaymentDialog(
            bill = payingBill!!,
            accounts = activeAccounts.filter { it.currentBalance.currency == payingBill!!.amount.currency },
            onDismiss = { payingBill = null },
            onConfirmPay = { accId, note ->
                val targetBill = payingBill!!
                payingBill = null
                scope.launch {
                    try {
                        errorMessage = null
                        repository.recordBillPayment(targetBill.id, accId, targetBill.amount, note = note)
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Failed to record payment"
                    }
                }
            },
        )
    }

    if (deletingBill != null) {
        PocketConfirmDialog(
            title = "Delete Bill",
            message = "Delete '${deletingBill!!.title}' and its payment history?",
            confirmLabel = "Delete",
            onConfirm = {
                val id = deletingBill!!.id
                deletingBill = null
                scope.launch { repository.deleteBill(id) }
            },
            onDismiss = { deletingBill = null },
        )
    }

    if (showSubEditor) {
        SubscriptionEditorDialog(
            initial = editingSub,
            onDismiss = {
                showSubEditor = false
                editingSub = null
            },
            onSave = { name, provider, amount, cycle, status ->
                scope.launch {
                    try {
                        errorMessage = null
                        if (editingSub == null) {
                            repository.createSubscription(
                                name = name,
                                provider = provider,
                                categoryId = "cat-subs",
                                amount = amount,
                                cycle = cycle,
                                nextBillingEpochMs = nowMs + 14 * 86_400_000L,
                            )
                        } else {
                            repository.updateSubscription(
                                subscriptionId = editingSub!!.id,
                                name = name,
                                provider = provider,
                                categoryId = editingSub!!.categoryId,
                                amount = amount,
                                cycle = cycle,
                                nextBillingEpochMs = editingSub!!.nextBillingEpochMs,
                                trialEndEpochMs = editingSub!!.trialEndEpochMs,
                                status = status,
                                reminderEnabled = editingSub!!.reminderEnabled,
                                reminderLeadDays = editingSub!!.reminderLeadDays,
                            )
                        }
                        showSubEditor = false
                        editingSub = null
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Failed to save subscription"
                    }
                }
            },
        )
    }

    if (deletingSub != null) {
        PocketConfirmDialog(
            title = "Delete Subscription",
            message = "Delete subscription '${deletingSub!!.name}'?",
            confirmLabel = "Delete",
            onConfirm = {
                val id = deletingSub!!.id
                deletingSub = null
                scope.launch { repository.deleteSubscription(id) }
            },
            onDismiss = { deletingSub = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillEditorDialog(
    initial: BillItem?,
    accounts: List<FinancialAccount>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        type: BillType,
        amount: Money,
        dueDaysFromNow: Int,
        freq: BillFrequency,
        accountId: String?,
        ref: String,
        reminderEnabled: Boolean,
    ) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var billType by remember { mutableStateOf(initial?.billType ?: BillType.ELECTRICITY) }
    var currency by remember { mutableStateOf(initial?.amount?.currency ?: CurrencyCode.INR) }
    var amountText by remember {
        mutableStateOf(initial?.let { (it.amount.minorUnits / currency.minorFactor).toString() } ?: "")
    }
    var dueDaysText by remember { mutableStateOf("5") }
    var freq by remember { mutableStateOf(initial?.frequency ?: BillFrequency.MONTHLY) }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id) }
    var ref by remember { mutableStateOf(initial?.providerReference ?: "") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text(if (initial == null) "Add Bill" else "Edit Bill", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PocketTextField(value = title, onValueChange = { title = it }, label = "Bill Title")
                PocketTextField(value = amountText, onValueChange = { amountText = it }, label = "Amount (${currency.code})")
                if (initial == null) {
                    PocketTextField(value = dueDaysText, onValueChange = { dueDaysText = it }, label = "Due in (days)")
                }
                Text("Bill Type", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BillType.entries.forEach { t ->
                        FilterChip(selected = billType == t, onClick = { billType = t }, label = { Text(t.label) })
                    }
                }
                Text("Frequency", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BillFrequency.entries.forEach { f ->
                        FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.label) })
                    }
                }
                PocketTextField(value = ref, onValueChange = { ref = it }, label = "Provider / Reference (optional)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Enable reminder", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Save",
                enabled = title.isNotBlank() && amountText.isNotBlank(),
                onClick = {
                    val amount = Money.parse(amountText, currency)
                    val dueDays = dueDaysText.toIntOrNull() ?: 5
                    onSave(title, billType, amount, dueDays, freq, accountId, ref, reminderEnabled)
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordBillPaymentDialog(
    bill: BillItem,
    accounts: List<FinancialAccount>,
    onDismiss: () -> Unit,
    onConfirmPay: (accountId: String, note: String) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var payingAccId by remember { mutableStateOf(accounts.firstOrNull { !it.isLiability }?.id ?: accounts.first().id) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text("Confirm Bill Payment", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Record payment of ${bill.amount.format()} for '${bill.title}'? This updates the selected account balance locally and never initiates a real bank debit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = payingAccId == acc.id,
                            onClick = { payingAccId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }
                PocketTextField(value = note, onValueChange = { note = it }, label = "Payment note (optional)")
            }
        },
        confirmButton = {
            PocketPrimaryButton(text = "Confirm Paid", onClick = { onConfirmPay(payingAccId, note) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionEditorDialog(
    initial: SubscriptionItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, provider: String, amount: Money, cycle: SubscriptionCycle, status: SubscriptionStatus) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var provider by remember { mutableStateOf(initial?.provider ?: "") }
    var currency by remember { mutableStateOf(initial?.amount?.currency ?: CurrencyCode.INR) }
    var amountText by remember {
        mutableStateOf(initial?.let { (it.amount.minorUnits / currency.minorFactor).toString() } ?: "")
    }
    var cycle by remember { mutableStateOf(initial?.cycle ?: SubscriptionCycle.MONTHLY) }
    var status by remember { mutableStateOf(initial?.status ?: SubscriptionStatus.ACTIVE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text(if (initial == null) "Add Subscription" else "Edit Subscription", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial == null) {
                    Text("Templates", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubscriptionTemplate.entries.forEach { tpl ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (tpl != SubscriptionTemplate.CUSTOM) {
                                        name = tpl.defaultName
                                        provider = tpl.defaultProvider
                                        amountText = tpl.suggestedAmountMajor.toString()
                                        cycle = tpl.defaultCycle
                                    }
                                },
                                label = { Text(tpl.label) },
                            )
                        }
                    }
                }
                PocketTextField(value = name, onValueChange = { name = it }, label = "Subscription Name")
                PocketTextField(value = provider, onValueChange = { provider = it }, label = "Provider")
                PocketTextField(value = amountText, onValueChange = { amountText = it }, label = "Amount (${currency.code})")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubscriptionCycle.entries.forEach { c ->
                        FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.label) })
                    }
                }
                if (initial != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubscriptionStatus.entries.forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Save",
                enabled = name.isNotBlank() && amountText.isNotBlank(),
                onClick = {
                    val amount = Money.parse(amountText, currency)
                    onSave(name, provider, amount, cycle, status)
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}
