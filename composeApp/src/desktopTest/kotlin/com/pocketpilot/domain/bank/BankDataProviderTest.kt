package com.pocketpilot.domain.bank

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BankDataProviderTest {

    @Test
    fun mockProviderEnforcesConsentMarksDemoDataAndSupportsFailureSimulation() = runTest {
        val mock = MockBankProvider()
        assertTrue(mock.checkAvailability().available)

        // Cannot fetch before consent is granted
        assertFailsWith<IllegalArgumentException> {
            mock.fetchAccounts(mock.getConsentStatus())
        }

        val granted = mock.approveMockConsent()
        assertEquals(BankConsentState.GRANTED, granted.state)
        val accounts = mock.fetchAccounts(granted)
        assertEquals(3, accounts.size)
        assertTrue(accounts.all { it.isDemoData })

        val txs = mock.fetchTransactions(accounts.first().externalId, granted)
        assertTrue(txs.isNotEmpty())
        assertTrue(txs.all { it.isDemoData })

        // Simulated sync failure
        mock.setSimulateFailure(true)
        assertFailsWith<IllegalStateException> {
            mock.fetchAccounts(granted)
        }
        mock.setSimulateFailure(false)

        // Revoking consent blocks further reads
        val revoked = mock.revokeConsent()
        assertEquals(BankConsentState.REVOKED, revoked.state)
        assertFailsWith<IllegalArgumentException> {
            mock.fetchAccounts(revoked)
        }
    }

    @Test
    fun accountAggregatorBoundaryIsReadOnlyAndDisabledUntilLicensed() = runTest {
        val aa = AccountAggregatorBoundaryProvider()
        assertFalse(aa.checkAvailability().available)
        assertFailsWith<UnsupportedOperationException> {
            aa.discoverAccounts()
        }
    }
}
