package com.pocketpilot.domain.bills

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

enum class BillType(val label: String) {
    ELECTRICITY("Electricity"),
    WATER("Water"),
    INTERNET("Internet"),
    MOBILE_RECHARGE("Mobile Recharge"),
    RENT("Rent"),
    INSURANCE("Insurance"),
    LOAN("Loan Repayment"),
    CREDIT_CARD_STATEMENT("Credit Card Statement"),
    CUSTOM("Custom");

    companion object {
        fun fromString(raw: String): BillType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class BillFrequency(val label: String) {
    ONE_TIME("One-time"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly");

    companion object {
        fun fromString(raw: String): BillFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class BillDisplayStatus(val label: String) {
    UPCOMING("Upcoming"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    PAID("Paid"),
    ARCHIVED("Archived"),
}

data class BillItem(
    val id: String,
    val title: String,
    val billType: BillType,
    val amount: Money,
    val dueAtEpochMs: Long,
    val frequency: BillFrequency,
    val accountId: String? = null,
    val accountName: String? = null,
    val providerReference: String = "",
    val isPaid: Boolean = false,
    val isArchived: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderLeadDays: Int = 3,
    val createdAtEpochMs: Long = 0L,
)

data class BillPaymentRecord(
    val id: String,
    val billId: String,
    val billTitle: String,
    val accountId: String,
    val accountName: String,
    val transactionId: String?,
    val transferId: String?,
    val amount: Money,
    val paidAtEpochMs: Long,
    val note: String,
)

enum class SubscriptionCycle(val label: String, val annualMultiplier: Long) {
    MONTHLY("Monthly", 12L),
    QUARTERLY("Quarterly", 4L),
    HALF_YEARLY("Half-Yearly", 2L),
    YEARLY("Yearly", 1L);

    companion object {
        fun fromString(raw: String): SubscriptionCycle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired");

    companion object {
        fun fromString(raw: String): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class SubscriptionTemplate(
    val label: String,
    val defaultName: String,
    val defaultProvider: String,
    val suggestedAmountMajor: Long,
    val defaultCycle: SubscriptionCycle,
) {
    STREAMING("Streaming", "Video Streaming", "StreamFlix", 499L, SubscriptionCycle.MONTHLY),
    CLOUD_STORAGE("Cloud Storage", "Cloud Backup 2TB", "CloudDrive", 650L, SubscriptionCycle.MONTHLY),
    PRODUCTIVITY("Productivity", "Pro Workspace Suite", "OfficeCloud", 4_999L, SubscriptionCycle.YEARLY),
    MEMBERSHIP("Membership", "Fitness Club", "FitLife", 1_500L, SubscriptionCycle.MONTHLY),
    CUSTOM("Custom", "", "", 299L, SubscriptionCycle.MONTHLY),
}

data class SubscriptionItem(
    val id: String,
    val name: String,
    val provider: String = "",
    val categoryId: String? = null,
    val categoryName: String? = null,
    val amount: Money,
    val cycle: SubscriptionCycle,
    val nextBillingEpochMs: Long,
    val trialEndEpochMs: Long? = null,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val reminderEnabled: Boolean = true,
    val reminderLeadDays: Int = 3,
    val createdAtEpochMs: Long = 0L,
)

data class SubscriptionCostSummary(
    val currency: CurrencyCode,
    val activeCount: Int,
    val monthlyEquivalent: Money,
    val annualTotal: Money,
    val trialExpiringSoonCount: Int,
)

object BillsSubscriptionsEngine {

    private const val DAY_MS = 86_400_000L

    fun computeBillStatus(
        bill: BillItem,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): BillDisplayStatus {
        if (bill.isArchived) return BillDisplayStatus.ARCHIVED
        if (bill.isPaid) return BillDisplayStatus.PAID

        val todayStart = Instant.fromEpochMilliseconds(nowEpochMs)
            .toLocalDateTime(timeZone).date.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val dueDateStart = Instant.fromEpochMilliseconds(bill.dueAtEpochMs)
            .toLocalDateTime(timeZone).date.atStartOfDayIn(timeZone).toEpochMilliseconds()

        return when {
            dueDateStart < todayStart -> BillDisplayStatus.OVERDUE
            dueDateStart <= todayStart + bill.reminderLeadDays * DAY_MS -> BillDisplayStatus.DUE_SOON
            else -> BillDisplayStatus.UPCOMING
        }
    }

    fun advanceDueDate(
        dueEpochMs: Long,
        frequency: BillFrequency,
        timeZone: TimeZone = TimeZone.UTC,
    ): Long {
        val date = Instant.fromEpochMilliseconds(dueEpochMs).toLocalDateTime(timeZone).date
        val next = when (frequency) {
            BillFrequency.ONE_TIME -> date
            BillFrequency.WEEKLY -> date.plus(7, DateTimeUnit.DAY)
            BillFrequency.MONTHLY -> date.plus(1, DateTimeUnit.MONTH)
            BillFrequency.QUARTERLY -> date.plus(3, DateTimeUnit.MONTH)
            BillFrequency.YEARLY -> date.plus(1, DateTimeUnit.YEAR)
        }
        return next.atStartOfDayIn(timeZone).toEpochMilliseconds() + 43_200_000L
    }

    fun advanceSubscriptionRenewal(
        nextBillingEpochMs: Long,
        cycle: SubscriptionCycle,
        timeZone: TimeZone = TimeZone.UTC,
    ): Long {
        val date = Instant.fromEpochMilliseconds(nextBillingEpochMs).toLocalDateTime(timeZone).date
        val next = when (cycle) {
            SubscriptionCycle.MONTHLY -> date.plus(1, DateTimeUnit.MONTH)
            SubscriptionCycle.QUARTERLY -> date.plus(3, DateTimeUnit.MONTH)
            SubscriptionCycle.HALF_YEARLY -> date.plus(6, DateTimeUnit.MONTH)
            SubscriptionCycle.YEARLY -> date.plus(1, DateTimeUnit.YEAR)
        }
        return next.atStartOfDayIn(timeZone).toEpochMilliseconds() + 43_200_000L
    }

    fun summarizeSubscriptions(
        subscriptions: List<SubscriptionItem>,
        currency: CurrencyCode,
        nowEpochMs: Long,
    ): SubscriptionCostSummary {
        val active = subscriptions.filter {
            it.status == SubscriptionStatus.ACTIVE && it.amount.currency == currency
        }
        val annualMinor = active.sumOf { it.amount.minorUnits * it.cycle.annualMultiplier }
        val monthlyMinor = annualMinor / 12L
        val trialsExpiringSoon = active.count { sub ->
            val trialEnd = sub.trialEndEpochMs
            trialEnd != null && trialEnd in nowEpochMs..(nowEpochMs + 7 * DAY_MS)
        }
        return SubscriptionCostSummary(
            currency = currency,
            activeCount = active.size,
            monthlyEquivalent = Money(monthlyMinor, currency),
            annualTotal = Money(annualMinor, currency),
            trialExpiringSoonCount = trialsExpiringSoon,
        )
    }

    fun totalMonthlyRecurringBills(
        bills: List<BillItem>,
        currency: CurrencyCode,
    ): Money {
        val active = bills.filter { !it.isArchived && it.amount.currency == currency && it.frequency != BillFrequency.ONE_TIME }
        val monthlyList = active.map { bill ->
            val minor = when (bill.frequency) {
                BillFrequency.WEEKLY -> bill.amount.minorUnits * 4L
                BillFrequency.MONTHLY -> bill.amount.minorUnits
                BillFrequency.QUARTERLY -> bill.amount.minorUnits / 3L
                BillFrequency.YEARLY -> bill.amount.minorUnits / 12L
                BillFrequency.ONE_TIME -> 0L
            }
            Money(minor, currency)
        }
        return monthlyList.sumOrZero(currency)
    }
}
