package com.pocketpilot.domain.bank

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.TransactionKind

enum class BankProviderKind(val label: String) {
    MANUAL("Manual Account"),
    CSV("CSV Statement"),
    MOCK_DEMO("Mock / Demo Bank"),
    ACCOUNT_AGGREGATOR_BOUNDARY("Account Aggregator (Boundary)");

    companion object {
        fun fromString(raw: String): BankProviderKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class BankConsentState(val label: String) {
    PENDING("Pending"),
    GRANTED("Granted"),
    REVOKED("Revoked");

    companion object {
        fun fromString(raw: String): BankConsentState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

data class BankConsentMetadata(
    val providerId: String,
    val purpose: String,
    val scope: String,
    val state: BankConsentState,
    val validUntilEpochMs: Long?,
)

data class ProviderAvailability(
    val available: Boolean,
    val reason: String,
)

data class DiscoveredBankAccount(
    val externalId: String,
    val institutionName: String,
    val accountName: String,
    val accountType: AccountType,
    val balance: Money,
    val isDemoData: Boolean,
)

data class DiscoveredBankTransaction(
    val externalId: String,
    val accountExternalId: String,
    val title: String,
    val kind: TransactionKind,
    val amount: Money,
    val occurredAtEpochMs: Long,
    val isDemoData: Boolean,
)

data class BankConnectionRecord(
    val id: String,
    val providerName: String,
    val kind: BankProviderKind,
    val consentState: BankConsentState,
    val lastSyncedEpochMs: Long?,
    val syncStatus: String,
)

/**
 * Provider-independent read-only bank integration interface.
 * Never collects net-banking passwords, OTPs, or PINs, and never initiates payments.
 */
interface BankDataProvider {
    val providerId: String
    val providerName: String
    val kind: BankProviderKind

    fun checkAvailability(): ProviderAvailability
    suspend fun discoverAccounts(): List<DiscoveredBankAccount>
    suspend fun fetchAccounts(consent: BankConsentMetadata): List<DiscoveredBankAccount>
    suspend fun fetchTransactions(accountExternalId: String, consent: BankConsentMetadata): List<DiscoveredBankTransaction>
    fun getConsentStatus(): BankConsentMetadata
    fun revokeConsent(): BankConsentMetadata
    fun getSyncStatus(): String
}

class ManualBankProvider : BankDataProvider {
    override val providerId: String = "manual-local"
    override val providerName: String = "Manual Accounts (Offline)"
    override val kind: BankProviderKind = BankProviderKind.MANUAL

    override fun checkAvailability(): ProviderAvailability =
        ProviderAvailability(true, "Always available offline.")

    override suspend fun discoverAccounts(): List<DiscoveredBankAccount> = emptyList()
    override suspend fun fetchAccounts(consent: BankConsentMetadata): List<DiscoveredBankAccount> = emptyList()
    override suspend fun fetchTransactions(accountExternalId: String, consent: BankConsentMetadata): List<DiscoveredBankTransaction> = emptyList()

    override fun getConsentStatus(): BankConsentMetadata = BankConsentMetadata(
        providerId = providerId,
        purpose = "Local user-entered accounts",
        scope = "LOCAL_ONLY",
        state = BankConsentState.GRANTED,
        validUntilEpochMs = null,
    )

    override fun revokeConsent(): BankConsentMetadata = getConsentStatus()
    override fun getSyncStatus(): String = "Local-only"
}

class CsvBankProvider : BankDataProvider {
    override val providerId: String = "csv-importer"
    override val providerName: String = "CSV Statement Importer"
    override val kind: BankProviderKind = BankProviderKind.CSV

    override fun checkAvailability(): ProviderAvailability =
        ProviderAvailability(true, "Ready to parse bank statement CSV files.")

    override suspend fun discoverAccounts(): List<DiscoveredBankAccount> = emptyList()
    override suspend fun fetchAccounts(consent: BankConsentMetadata): List<DiscoveredBankAccount> = emptyList()
    override suspend fun fetchTransactions(accountExternalId: String, consent: BankConsentMetadata): List<DiscoveredBankTransaction> = emptyList()

    override fun getConsentStatus(): BankConsentMetadata = BankConsentMetadata(
        providerId = providerId,
        purpose = "User-selected CSV statement import",
        scope = "READ_ONLY_FILE",
        state = BankConsentState.GRANTED,
        validUntilEpochMs = null,
    )

    override fun revokeConsent(): BankConsentMetadata = getConsentStatus()
    override fun getSyncStatus(): String = "User-triggered CSV import"
}

/**
 * Deterministic simulated bank provider for development & demonstrations.
 * All records are explicitly tagged with isDemoData = true.
 */
class MockBankProvider(
    override val providerId: String = "mock-demo-bank",
    override val providerName: String = "Demo National Bank (Simulated)",
    private var simulateSyncFailure: Boolean = false,
) : BankDataProvider {
    override val kind: BankProviderKind = BankProviderKind.MOCK_DEMO
    private var consentState: BankConsentState = BankConsentState.PENDING
    private var lastStatus: String = "Not connected (DEMO DATA)"

    fun setSimulateFailure(fail: Boolean) {
        simulateSyncFailure = fail
    }

    fun approveMockConsent(): BankConsentMetadata {
        consentState = BankConsentState.GRANTED
        lastStatus = "Connected (DEMO DATA)"
        return getConsentStatus()
    }

    override fun checkAvailability(): ProviderAvailability =
        ProviderAvailability(true, "Deterministic demo provider ready (no real bank connectivity).")

    override suspend fun discoverAccounts(): List<DiscoveredBankAccount> = sampleAccounts()

    override suspend fun fetchAccounts(consent: BankConsentMetadata): List<DiscoveredBankAccount> {
        require(consent.state == BankConsentState.GRANTED) { "Consent is not granted" }
        if (simulateSyncFailure) {
            lastStatus = "Mock sync failed (simulated network error)"
            throw IllegalStateException("Simulated mock bank sync failure")
        }
        lastStatus = "Synced DEMO DATA"
        return sampleAccounts()
    }

    override suspend fun fetchTransactions(
        accountExternalId: String,
        consent: BankConsentMetadata,
    ): List<DiscoveredBankTransaction> {
        require(consent.state == BankConsentState.GRANTED) { "Consent is not granted" }
        if (simulateSyncFailure) {
            lastStatus = "Mock transaction fetch failed"
            throw IllegalStateException("Simulated mock bank transaction failure")
        }
        val baseMs = 1_700_000_000_000L
        return listOf(
            DiscoveredBankTransaction("demo-tx-1", accountExternalId, "Demo Grocery Mart", TransactionKind.EXPENSE, Money.ofMajor(1_250, CurrencyCode.INR), baseMs, isDemoData = true),
            DiscoveredBankTransaction("demo-tx-2", accountExternalId, "Demo Payroll Credit", TransactionKind.INCOME, Money.ofMajor(45_000, CurrencyCode.INR), baseMs - 86_400_000L, isDemoData = true),
            DiscoveredBankTransaction("demo-tx-3", accountExternalId, "Demo Utility Bill", TransactionKind.EXPENSE, Money.ofMajor(950, CurrencyCode.INR), baseMs - 172_800_000L, isDemoData = true),
        )
    }

    override fun getConsentStatus(): BankConsentMetadata = BankConsentMetadata(
        providerId = providerId,
        purpose = "Read-only demo account & transaction preview",
        scope = "READ_ONLY_DEMO",
        state = consentState,
        validUntilEpochMs = null,
    )

    override fun revokeConsent(): BankConsentMetadata {
        consentState = BankConsentState.REVOKED
        lastStatus = "Consent revoked (DEMO DATA)"
        return getConsentStatus()
    }

    override fun getSyncStatus(): String = lastStatus

    private fun sampleAccounts(): List<DiscoveredBankAccount> = listOf(
        DiscoveredBankAccount("demo-sav-01", "Demo National Bank", "Demo Savings Plus", AccountType.SAVINGS, Money.ofMajor(85_000, CurrencyCode.INR), isDemoData = true),
        DiscoveredBankAccount("demo-cur-01", "Demo National Bank", "Demo Current Account", AccountType.CURRENT, Money.ofMajor(42_000, CurrencyCode.INR), isDemoData = true),
        DiscoveredBankAccount("demo-cc-01", "Demo National Bank", "Demo Rewards Credit", AccountType.CREDIT, Money.ofMajor(6_500, CurrencyCode.INR), isDemoData = true),
    )
}

/**
 * Regulatory & protocol boundary for future Account Aggregator integration.
 * PocketPilot is NOT a licensed Financial Information User (FIU) and does not claim live AA connectivity.
 */
class AccountAggregatorBoundaryProvider : BankDataProvider {
    override val providerId: String = "aa-boundary"
    override val providerName: String = "Account Aggregator (Protocol Boundary)"
    override val kind: BankProviderKind = BankProviderKind.ACCOUNT_AGGREGATOR_BOUNDARY

    override fun checkAvailability(): ProviderAvailability = ProviderAvailability(
        available = false,
        reason = "Integration boundary only. Requires RBI Account Aggregator Directions 2025 / ReBIT / Sahamati FIU onboarding and legal review.",
    )

    override suspend fun discoverAccounts(): List<DiscoveredBankAccount> =
        throw UnsupportedOperationException(checkAvailability().reason)

    override suspend fun fetchAccounts(consent: BankConsentMetadata): List<DiscoveredBankAccount> =
        throw UnsupportedOperationException(checkAvailability().reason)

    override suspend fun fetchTransactions(accountExternalId: String, consent: BankConsentMetadata): List<DiscoveredBankTransaction> =
        throw UnsupportedOperationException(checkAvailability().reason)

    override fun getConsentStatus(): BankConsentMetadata = BankConsentMetadata(
        providerId = providerId,
        purpose = "Read-only Financial Information User (FIU) boundary",
        scope = "READ_ONLY_AA_BOUNDARY",
        state = BankConsentState.PENDING,
        validUntilEpochMs = null,
    )

    override fun revokeConsent(): BankConsentMetadata = getConsentStatus().copy(state = BankConsentState.REVOKED)
    override fun getSyncStatus(): String = "Boundary only — live AA disabled"
}
