package com.pocketpilot.domain.notifications

import com.pocketpilot.domain.bills.BillDisplayStatus
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.sync.ConflictResolution
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncOpStatus
import com.pocketpilot.domain.sync.SyncOperationItem
import kotlinx.datetime.TimeZone

enum class AppNotificationType(val label: String, val isUrgent: Boolean) {
    UPCOMING_BILL("Upcoming Bill", false),
    OVERDUE_BILL("Overdue Bill", true),
    SUBSCRIPTION_RENEWAL("Renewal", false),
    BUDGET_WARNING("Budget 80%", false),
    BUDGET_EXCEEDED("Budget Exceeded", true),
    SAVINGS_MILESTONE("Goal Milestone", false),
    SYNC_FAILURE("Sync Failed", true),
    SYNC_CONFLICT("Sync Conflict", true),
    SECURITY_EVENT("Security", true),
}

data class AppNotificationItem(
    val id: String,
    val type: AppNotificationType,
    val title: String,
    val message: String,
    val createdAtEpochMs: Long,
    val isRead: Boolean,
    val deepLink: String,
    val entityId: String? = null,
    val dedupKey: String,
)

data class NotificationCandidate(
    val type: AppNotificationType,
    val title: String,
    val message: String,
    val createdAtEpochMs: Long,
    val deepLink: String,
    val entityId: String? = null,
    val dedupKey: String,
)

object NotificationEngine {

    private const val DAY_MS = 86_400_000L

    fun evaluateCandidates(
        bills: List<BillItem>,
        subscriptions: List<SubscriptionItem>,
        budgetOverview: BudgetOverview,
        goalEvaluations: List<GoalEvaluation>,
        syncOperations: List<SyncOperationItem>,
        syncConflicts: List<SyncConflictItem>,
        leadDays: Int,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): List<NotificationCandidate> {
        val out = mutableListOf<NotificationCandidate>()
        val windowMs = leadDays.coerceAtLeast(1) * DAY_MS

        // 1. Bills (overdue or due within leadDays)
        bills.filter { !it.isArchived && !it.isPaid }.forEach { bill ->
            val status = BillsSubscriptionsEngine.computeBillStatus(bill, nowEpochMs, timeZone)
            when (status) {
                BillDisplayStatus.OVERDUE -> out.add(
                    NotificationCandidate(
                        type = AppNotificationType.OVERDUE_BILL,
                        title = "Overdue: ${bill.title}",
                        message = "${bill.amount.format()} is overdue (${bill.billType.label}).",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "BILLS",
                        entityId = bill.id,
                        dedupKey = "bill_overdue|${bill.id}|${bill.dueAtEpochMs}",
                    ),
                )
                else -> {
                    if (bill.dueAtEpochMs - nowEpochMs <= windowMs) {
                        out.add(
                            NotificationCandidate(
                                type = AppNotificationType.UPCOMING_BILL,
                                title = "Upcoming Bill: ${bill.title}",
                                message = "${bill.amount.format()} due soon (${bill.billType.label}).",
                                createdAtEpochMs = nowEpochMs,
                                deepLink = "BILLS",
                                entityId = bill.id,
                                dedupKey = "bill_upcoming|${bill.id}|${bill.dueAtEpochMs}",
                            ),
                        )
                    }
                }
            }
        }

        // 2. Subscriptions renewing within leadDays
        subscriptions.filter { it.status == SubscriptionStatus.ACTIVE && it.reminderEnabled }.forEach { sub ->
            if (sub.nextBillingEpochMs - nowEpochMs <= windowMs) {
                out.add(
                    NotificationCandidate(
                        type = AppNotificationType.SUBSCRIPTION_RENEWAL,
                        title = "Renewal Soon: ${sub.name}",
                        message = "${sub.amount.format()} (${sub.cycle.label}) renews soon.",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "BILLS",
                        entityId = sub.id,
                        dedupKey = "sub_renew|${sub.id}|${sub.nextBillingEpochMs}",
                    ),
                )
            }
        }

        // 3. Budget thresholds (80% warning & 100% exceeded)
        budgetOverview.evaluations.forEach { eval ->
            when (eval.alertLevel) {
                BudgetAlertLevel.EXCEEDED_100 -> out.add(
                    NotificationCandidate(
                        type = AppNotificationType.BUDGET_EXCEEDED,
                        title = "Budget Exceeded: ${eval.definition.name}",
                        message = "Spent ${eval.spent.format()} of ${eval.effectiveLimit.format()} (${eval.utilizationPercent}%).",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "BUDGETS",
                        entityId = eval.definition.id,
                        dedupKey = "budget_exceeded|${eval.definition.id}|${eval.utilizationPercent / 10}",
                    ),
                )
                BudgetAlertLevel.WARNING_80 -> out.add(
                    NotificationCandidate(
                        type = AppNotificationType.BUDGET_WARNING,
                        title = "Budget Near Limit: ${eval.definition.name}",
                        message = "Reached ${eval.utilizationPercent}% (${eval.spent.format()} / ${eval.effectiveLimit.format()}).",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "BUDGETS",
                        entityId = eval.definition.id,
                        dedupKey = "budget_warn80|${eval.definition.id}",
                    ),
                )
                BudgetAlertLevel.OK -> Unit
            }
        }

        // 4. Savings goal milestones (50% and 100%)
        goalEvaluations.forEach { eval ->
            val pct = eval.progressPercent
            if (pct >= 100) {
                out.add(
                    NotificationCandidate(
                        type = AppNotificationType.SAVINGS_MILESTONE,
                        title = "Goal Reached: ${eval.goal.title}",
                        message = "Saved ${eval.goal.currentSavedAmount.format()} of ${eval.goal.targetAmount.format()}!",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "SAVINGS_GOALS",
                        entityId = eval.goal.id,
                        dedupKey = "goal_100|${eval.goal.id}",
                    ),
                )
            } else if (pct >= 50) {
                out.add(
                    NotificationCandidate(
                        type = AppNotificationType.SAVINGS_MILESTONE,
                        title = "Halfway Milestone: ${eval.goal.title}",
                        message = "You are $pct% toward ${eval.goal.targetAmount.format()}.",
                        createdAtEpochMs = nowEpochMs,
                        deepLink = "SAVINGS_GOALS",
                        entityId = eval.goal.id,
                        dedupKey = "goal_50|${eval.goal.id}",
                    ),
                )
            }
        }

        // 5. Sync failures & open conflicts
        val failedOps = syncOperations.count { it.status == SyncOpStatus.FAILED }
        if (failedOps > 0) {
            out.add(
                NotificationCandidate(
                    type = AppNotificationType.SYNC_FAILURE,
                    title = "Sync Retry Needed",
                    message = "$failedOps local change(s) failed to sync and remain safely queued.",
                    createdAtEpochMs = nowEpochMs,
                    deepLink = "SECURITY",
                    entityId = null,
                    dedupKey = "sync_fail|$failedOps",
                ),
            )
        }

        syncConflicts.filter { it.resolution == ConflictResolution.OPEN }.forEach { conflict ->
            out.add(
                NotificationCandidate(
                    type = AppNotificationType.SYNC_CONFLICT,
                    title = "Sync Conflict: ${conflict.entityType.name}",
                    message = "Review local vs. remote version for ${conflict.entityId}.",
                    createdAtEpochMs = nowEpochMs,
                    deepLink = "SECURITY",
                    entityId = conflict.id,
                    dedupKey = "sync_conflict|${conflict.id}",
                ),
            )
        }

        return out
    }
}
