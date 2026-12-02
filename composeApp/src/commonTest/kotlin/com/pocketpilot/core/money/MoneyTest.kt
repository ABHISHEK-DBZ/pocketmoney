package com.pocketpilot.core.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {

    @Test
    fun additionAndSubtractionUseExactMinorUnits() {
        val salary = Money.ofMajor(75_000L, CurrencyCode.INR)
        val bonus = Money.parse("5250.75", CurrencyCode.INR)
        val rent = Money.parse("18500.25", CurrencyCode.INR)

        val remaining = salary + bonus - rent
        assertEquals(61_750_50L, remaining.minorUnits)
        assertEquals("₹61,750.50", remaining.format())
    }

    @Test
    fun mixingCurrenciesThrowsCurrencyMismatchException() {
        val inr = Money.ofMajor(1000, CurrencyCode.INR)
        val usd = Money.ofMajor(10, CurrencyCode.USD)

        assertFailsWith<CurrencyMismatchException> { inr + usd }
        assertFailsWith<CurrencyMismatchException> { inr - usd }
        assertFailsWith<CurrencyMismatchException> { inr.compareTo(usd) }
    }

    @Test
    fun zeroAndNegativeValuesFormatCorrectly() {
        val zero = Money.zero(CurrencyCode.INR)
        val deficit = Money(-45_025L, CurrencyCode.USD)

        assertTrue(zero.isZero)
        assertEquals("₹0.00", zero.format())
        assertEquals("-$450.25", deficit.format())
        assertEquals("+$120.00", Money.ofMajor(120, CurrencyCode.USD).format(includeSign = true))
    }

    @Test
    fun maskedFormattingHidesActualAmount() {
        val balance = Money.ofMajor(125_000, CurrencyCode.INR)
        assertEquals("₹ ••••••", balance.format(masked = true))
    }

    @Test
    fun percentageBasisPointsRoundsHalfUp() {
        val amount = Money(10_005L, CurrencyCode.USD) // $100.05
        val tenPercent = amount.percentageBasisPoints(1_000) // 10.00% -> 1000.5 cents -> 1001
        assertEquals(1_001L, tenPercent.minorUnits)
    }

    @Test
    fun largeValuesDoNotLosePrecision() {
        val large = Money.parse("999999999999.99", CurrencyCode.USD)
        val oneCent = Money(1L, CurrencyCode.USD)
        assertEquals(100_000_000_000_000L, (large + oneCent).minorUnits)
    }

    @Test
    fun zeroDecimalCurrencyHandlesMinorUnitsCorrectly() {
        val jpy = Money.parse("12500", CurrencyCode.JPY)
        assertEquals(12_500L, jpy.minorUnits)
        assertEquals("¥12,500", jpy.format())
        assertFailsWith<IllegalArgumentException> {
            Money.parse("125.50", CurrencyCode.JPY)
        }
    }
}
