package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.map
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
 * Checks that a number is below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above
 */
public fun negative(value: BigDecimal): Result<BigDecimal, NotNegative<BigDecimal>> =
    Ok(value).toErrorUnless({ it.signum() < 0 }) { NotNegative(value) }

/**
 * Checks that a number is below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above
 */
public fun negative(value: BigInteger): Result<BigInteger, NotNegative<BigInteger>> =
    Ok(value).toErrorUnless({ it.signum() < 0 }) { NotNegative(value) }

/**
 * Checks that a number isn't above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero
 */
public fun notPositive(value: BigDecimal): Result<BigDecimal, Positive<BigDecimal>> =
    Ok(value).toErrorUnless({ it.signum() <= 0 }) { Positive(value) }

/**
 * Checks that a number isn't above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero
 */
public fun notPositive(value: BigInteger): Result<BigInteger, Positive<BigInteger>> =
    Ok(value).toErrorUnless({ it.signum() <= 0 }) { Positive(value) }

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

/**
 * Checks that a number is a whole multiple of another, such as a price in steps of `0.05`. It's
 * compared by value, so `0.50` is a multiple of `0.5`. Zero is a multiple of every number, and a
 * negative number is a multiple as its positive is. It's cheap even for a number such as
 * `1E+1000000000`, since it never divides.
 *
 * @param value the number to check
 * @param divisor the number it must be a multiple of
 * @return [value] unchanged, or [NotMultipleOf] if it isn't a multiple of [divisor]
 * @throws IllegalArgumentException if [divisor] isn't above zero, which only a bug can cause
 */
public fun multipleOf(value: BigDecimal, divisor: BigDecimal): Result<BigDecimal, NotMultipleOf<BigDecimal>> {
    require(divisor.signum() > 0) { "A divisor must be above zero: $divisor" }
    return Ok(value).toErrorUnless({ isMultipleOf(it, divisor) }) { NotMultipleOf(divisor, value) }
}

/**
 * Checks that a number is a whole multiple of another, as the [Int] version does.
 *
 * @param value the number to check
 * @param divisor the number it must be a multiple of
 * @return [value] unchanged, or [NotMultipleOf] if it isn't a multiple of [divisor]
 * @throws IllegalArgumentException if [divisor] isn't above zero, which only a bug can cause
 */
public fun multipleOf(value: BigInteger, divisor: BigInteger): Result<BigInteger, NotMultipleOf<BigInteger>> {
    require(divisor.signum() > 0) { "A divisor must be above zero: $divisor" }
    return Ok(value).toErrorUnless({ it.mod(divisor).signum() == 0 }) { NotMultipleOf(divisor, value) }
}

/**
 * Whether [value] is a whole multiple of [divisor], worked out on their digits without dividing, since
 * `1E+1000000000` divided by `0.01` would be a billion digits long
 */
private fun isMultipleOf(value: BigDecimal, divisor: BigDecimal): Boolean {
    // Without trailing zeros, value is a × 10^-s and divisor is d × 10^-t, where neither a nor d ends in 0.
    // Their quotient is a × 10^(t - s) / d. If s > t, that's a / (d × 10^(s - t)), and a can't be
    // divided by 10, so it isn't whole. Otherwise it's whole when d divides a × 10^(t - s), which
    // modPow tells us without making 10^(t - s).
    val a = value.stripTrailingZeros()
    val d = divisor.stripTrailingZeros()
    // As a Long, since two scales near Int's limits would overflow
    val shift = d.scale().toLong() - a.scale()
    val digits = d.unscaledValue()
    return value.signum() == 0 ||
        shift >= 0 &&
        a.unscaledValue().multiply(BigInteger.TEN.modPow(shift.toBigInteger(), digits)).mod(digits).signum() == 0
}

// Only plain digits and a point, so no exponent: `1E+1000000000` would take a huge amount of memory to
// make exact, and nobody types one into a form.
private val DECIMAL = Regex("-?[0-9]+(\\.[0-9]+)?")

/**
 * A string wasn't a decimal number.
 *
 * @property actual the string as it was given
 */
public data class InvalidDecimal(
    val actual: String
) : ValidationError

/**
 * Reads a decimal number, such as a price typed into a form, into a [BigDecimal], keeping every
 * place it was written with, so `19.90` keeps its scale of two. It must be digits from `0` to `9`,
 * with an optional `-` in front and an optional point followed by more digits, and nothing else: no
 * `+`, no exponent, no spaces, no separators such as `,` and no digits from other scripts.
 *
 * @param string the text to read
 * @return the number [string] holds, or [InvalidDecimal] if it isn't one
 */
public fun decimal(string: String): Result<BigDecimal, InvalidDecimal> =
    Ok(string).toErrorUnless({ DECIMAL.matches(it) }) { InvalidDecimal(string) }.map { it.toBigDecimal() }
