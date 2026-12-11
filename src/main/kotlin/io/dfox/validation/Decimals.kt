package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorIf
import com.github.michaelbull.result.toErrorUnless
import java.math.BigDecimal
import java.math.BigInteger

/**
 * Checks that a number isn't below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero
 */
public fun notNegative(value: BigDecimal): Result<BigDecimal, Negative<BigDecimal>> =
    Ok(value).toErrorUnless({ it.signum() >= 0 }) { Negative(value) }

/**
 * Checks that a number isn't below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero
 */
public fun notNegative(value: BigInteger): Result<BigInteger, Negative<BigInteger>> =
    Ok(value).toErrorUnless({ it.signum() >= 0 }) { Negative(value) }

/**
 * Checks that a number is above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below
 */
public fun positive(value: BigDecimal): Result<BigDecimal, NotPositive<BigDecimal>> =
    Ok(value).toErrorUnless({ it.signum() > 0 }) { NotPositive(value) }

/**
 * Checks that a number is above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below
 */
public fun positive(value: BigInteger): Result<BigInteger, NotPositive<BigInteger>> =
    Ok(value).toErrorUnless({ it.signum() > 0 }) { NotPositive(value) }

/**
 * A number had more decimal places than it may.
 *
 * @property expected the most places it may have
 * @property actual how many it had, not counting trailing zeros
 */
public data class MaxDecimalPlacesExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a number has no more than a given number of decimal places, such as two for a price
 * in dollars. Trailing zeros don't count, so `19.990` has two.
 *
 * @param value the number to check
 * @param places the most decimal places it may have
 * @return [value] unchanged, or [MaxDecimalPlacesExceeded] if it has more
 * @throws IllegalArgumentException if [places] is negative, which only a bug can cause
 */
public fun maxDecimalPlaces(value: BigDecimal, places: Int): Result<BigDecimal, MaxDecimalPlacesExceeded> {
    require(places >= 0) { "A number of decimal places can't be negative: $places" }
    val actual = value.stripTrailingZeros().scale()
    return Ok(value).toErrorIf({ actual > places }) { MaxDecimalPlacesExceeded(places, actual) }
}

/**
 * A number had more digits before its decimal point than it may.
 *
 * @property expected the most digits it may have
 * @property actual how many it had
 */
public data class MaxWholeDigitsExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a number has no more than a given number of digits before its decimal point. An
 * exponent counts, so `1E+3` has four. It's cheap even for a number such as `1E+1000000000`, so it
 * can be checked before work that would make such a number exact, which would take a huge amount of
 * memory.
 *
 * @param value the number to check
 * @param digits the most digits it may have before the decimal point
 * @return [value] unchanged, or [MaxWholeDigitsExceeded] if it has more
 * @throws IllegalArgumentException if [digits] is negative, which only a bug can cause
 */
public fun maxWholeDigits(value: BigDecimal, digits: Int): Result<BigDecimal, MaxWholeDigitsExceeded> {
    require(digits >= 0) { "A number of digits can't be negative: $digits" }
    val actual = value.precision() - value.scale()
    return Ok(value).toErrorIf({ actual > digits }) { MaxWholeDigitsExceeded(digits, actual) }
}
