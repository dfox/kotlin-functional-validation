package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorUnless

/**
 * A number was below zero where it mustn't be.
 *
 * @property actual the number
 */
public data class Negative<T>(
    val actual: T
) : ValidationError

/**
 * A number was zero or below where it must be above zero.
 *
 * @property actual the number
 */
public data class NotPositive<T>(
    val actual: T
) : ValidationError

/**
 * Checks that a number isn't below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero
 */
public fun notNegative(value: Int): Result<Int, Negative<Int>> =
    Ok(value).toErrorUnless({ it >= 0 }) { Negative(value) }

/**
 * Checks that a number isn't below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero
 */
public fun notNegative(value: Long): Result<Long, Negative<Long>> =
    Ok(value).toErrorUnless({ it >= 0 }) { Negative(value) }

/**
 * Checks that a number isn't below zero. NaN is refused, and -0.0 counts as zero, so it passes.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero or NaN
 */
public fun notNegative(value: Double): Result<Double, Negative<Double>> =
    Ok(value).toErrorUnless({ it >= 0.0 }) { Negative(value) }

/**
 * Checks that a number isn't below zero. NaN is refused, and -0.0 counts as zero, so it passes.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Negative] if it's below zero or NaN
 */
public fun notNegative(value: Float): Result<Float, Negative<Float>> =
    Ok(value).toErrorUnless({ it >= 0.0f }) { Negative(value) }

/**
 * Checks that a number is above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below
 */
public fun positive(value: Int): Result<Int, NotPositive<Int>> =
    Ok(value).toErrorUnless({ it > 0 }) { NotPositive(value) }

/**
 * Checks that a number is above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below
 */
public fun positive(value: Long): Result<Long, NotPositive<Long>> =
    Ok(value).toErrorUnless({ it > 0 }) { NotPositive(value) }

/**
 * Checks that a number is above zero. NaN is refused, and so is -0.0, which counts as zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below, or NaN
 */
public fun positive(value: Double): Result<Double, NotPositive<Double>> =
    Ok(value).toErrorUnless({ it > 0.0 }) { NotPositive(value) }

/**
 * Checks that a number is above zero. NaN is refused, and so is -0.0, which counts as zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotPositive] if it's zero or below, or NaN
 */
public fun positive(value: Float): Result<Float, NotPositive<Float>> =
    Ok(value).toErrorUnless({ it > 0.0f }) { NotPositive(value) }
