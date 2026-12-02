package com.pocketpilot.core.money

import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * Supported ISO-4217 currencies with their minor unit scale and display symbol.
 */
@Serializable
enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val minorDigits: Int,
) {
    INR("INR", "₹", 2),
    USD("USD", "$", 2),
    EUR("EUR", "€", 2),
    GBP("GBP", "£", 2),
    JPY("JPY", "¥", 0);

    val minorFactor: Long
        get() = when (minorDigits) {
            0 -> 1L
            2 -> 100L
            else -> {
                var factor = 1L
                repeat(minorDigits) { factor *= 10L }
                factor
            }
        }

    companion object {
        fun fromCode(code: String): CurrencyCode =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
                ?: throw IllegalArgumentException("Unsupported currency code: $code")
    }
}

class CurrencyMismatchException(
    expected: CurrencyCode,
    actual: CurrencyCode,
) : IllegalArgumentException("Cannot combine ${expected.code} with ${actual.code}")

/**
 * Exact monetary representation using integer minor units (e.g., paise/cents).
 * Never uses Float or Double for financial arithmetic.
 */
@Serializable
data class Money(
    val minorUnits: Long,
    val currency: CurrencyCode,
) : Comparable<Money> {

    val isZero: Boolean get() = minorUnits == 0L
    val isPositive: Boolean get() = minorUnits > 0L
    val isNegative: Boolean get() = minorUnits < 0L

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(addExact(minorUnits, other.minorUnits), currency)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(subtractExact(minorUnits, other.minorUnits), currency)
    }

    operator fun unaryMinus(): Money {
        check(minorUnits != Long.MIN_VALUE) { "Cannot negate Long.MIN_VALUE" }
        return Money(-minorUnits, currency)
    }

    fun abs(): Money = if (minorUnits < 0L) -this else this

    /**
     * Multiplies by an integer scalar without floating-point arithmetic.
     */
    operator fun times(factor: Long): Money =
        Money(multiplyExact(minorUnits, factor), currency)

    /**
     * Computes a percentage in basis points (100 bps = 1%, 10_000 bps = 100%)
     * using integer division with half-up rounding.
     */
    fun percentageBasisPoints(basisPoints: Int): Money {
        val numerator = multiplyExact(minorUnits, basisPoints.toLong())
        val divisor = 10_000L
        val quotient = numerator / divisor
        val remainder = abs(numerator % divisor)
        val rounded = if (remainder * 2L >= divisor) {
            if (numerator >= 0L) quotient + 1L else quotient - 1L
        } else {
            quotient
        }
        return Money(rounded, currency)
    }

    /**
     * Computes integer percentage (0..100+) of this amount relative to [total] in basis points.
     * Returns 0 if [total] is zero.
     */
    fun ratioBasisPointsOf(total: Money): Int {
        requireSameCurrency(total)
        if (total.minorUnits == 0L) return 0
        return ((minorUnits * 10_000L) / total.minorUnits).toInt()
    }

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return minorUnits.compareTo(other.minorUnits)
    }

    fun format(
        includeSign: Boolean = false,
        masked: Boolean = false,
    ): String {
        if (masked) return "${currency.symbol} ••••••"

        val sign = when {
            minorUnits < 0L -> "-"
            includeSign && minorUnits > 0L -> "+"
            else -> ""
        }
        val absMinor = if (minorUnits == Long.MIN_VALUE) Long.MAX_VALUE else abs(minorUnits)
        val factor = currency.minorFactor
        val major = absMinor / factor
        val minor = absMinor % factor

        val majorFormatted = formatWithGrouping(major, currency)
        return if (currency.minorDigits == 0) {
            "$sign${currency.symbol}$majorFormatted"
        } else {
            val minorStr = minor.toString().padStart(currency.minorDigits, '0')
            "$sign${currency.symbol}$majorFormatted.$minorStr"
        }
    }

    private fun requireSameCurrency(other: Money) {
        if (currency != other.currency) {
            throw CurrencyMismatchException(currency, other.currency)
        }
    }

    companion object {
        fun zero(currency: CurrencyCode): Money = Money(0L, currency)

        fun ofMajor(major: Long, currency: CurrencyCode): Money =
            Money(multiplyExact(major, currency.minorFactor), currency)

        /**
         * Parses a decimal string such as "1250.50" or "-42.5" into exact minor units
         * without converting through Float or Double.
         */
        fun parse(raw: String, currency: CurrencyCode): Money {
            val trimmed = raw.trim().replace(",", "")
            require(trimmed.isNotEmpty()) { "Amount cannot be empty" }

            val isNegative = trimmed.startsWith("-")
            val unsigned = when {
                trimmed.startsWith("-") || trimmed.startsWith("+") -> trimmed.substring(1)
                else -> trimmed
            }
            require(unsigned.isNotEmpty()) { "Invalid monetary amount: $raw" }

            val parts = unsigned.split('.')
            require(parts.size <= 2) { "Invalid monetary amount: $raw" }

            val majorPart = if (parts[0].isEmpty()) 0L else parts[0].toLong()
            val minorPart = if (parts.size == 2) {
                val frac = parts[1]
                require(frac.all { it.isDigit() }) { "Invalid fractional digits: $raw" }
                require(frac.length <= currency.minorDigits) {
                    "Too many decimal places for ${currency.code}: $raw"
                }
                if (currency.minorDigits == 0) {
                    0L
                } else {
                    frac.padEnd(currency.minorDigits, '0').toLong()
                }
            } else {
                0L
            }

            val total = addExact(multiplyExact(majorPart, currency.minorFactor), minorPart)
            return Money(if (isNegative) -total else total, currency)
        }

        private fun formatWithGrouping(value: Long, currency: CurrencyCode): String {
            val digits = value.toString()
            if (digits.length <= 3) return digits
            if (currency == CurrencyCode.INR) {
                // Indian numbering system: 12,34,567
                val lastThree = digits.takeLast(3)
                val remaining = digits.dropLast(3)
                val groupedRemaining = remaining.reversed().chunked(2).joinToString(",").reversed()
                return "$groupedRemaining,$lastThree"
            }
            return digits.reversed().chunked(3).joinToString(",").reversed()
        }

        private fun addExact(a: Long, b: Long): Long {
            val r = a + b
            if (((a xor r) and (b xor r)) < 0L) {
                throw ArithmeticException("Long overflow in Money addition")
            }
            return r
        }

        private fun subtractExact(a: Long, b: Long): Long {
            val r = a - b
            if (((a xor b) and (a xor r)) < 0L) {
                throw ArithmeticException("Long overflow in Money subtraction")
            }
            return r
        }

        private fun multiplyExact(a: Long, b: Long): Long {
            if (a == 0L || b == 0L) return 0L
            val r = a * b
            if (r / b != a || (a == Long.MIN_VALUE && b == -1L)) {
                throw ArithmeticException("Long overflow in Money multiplication")
            }
            return r
        }
    }
}

fun Iterable<Money>.sumOrZero(currency: CurrencyCode): Money =
    fold(Money.zero(currency)) { acc, item -> acc + item }
