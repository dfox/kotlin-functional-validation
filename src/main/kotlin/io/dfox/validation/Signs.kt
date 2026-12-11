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

/**
 * A number was zero or above where it must be below zero.
 *
 * @property actual the number
 */
public data class NotNegative<T>(
    val actual: T
) : ValidationError

/**
 * A number was above zero where it mustn't be.
 *
 * @property actual the number
 */
public data class Positive<T>(
    val actual: T
) : ValidationError

/**
 * Checks that a number is below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above
 */
public fun negative(value: Int): Result<Int, NotNegative<Int>> =
    Ok(value).toErrorUnless({ it < 0 }) { NotNegative(value) }

/**
 * Checks that a number is below zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above
 */
public fun negative(value: Long): Result<Long, NotNegative<Long>> =
    Ok(value).toErrorUnless({ it < 0 }) { NotNegative(value) }

/**
 * Checks that a number is below zero. NaN is refused, and so is -0.0, which counts as zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above, or NaN
 */
public fun negative(value: Double): Result<Double, NotNegative<Double>> =
    Ok(value).toErrorUnless({ it < 0.0 }) { NotNegative(value) }

/**
 * Checks that a number is below zero. NaN is refused, and so is -0.0, which counts as zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [NotNegative] if it's zero or above, or NaN
 */
public fun negative(value: Float): Result<Float, NotNegative<Float>> =
    Ok(value).toErrorUnless({ it < 0.0f }) { NotNegative(value) }

/**
 * Checks that a number isn't above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero
 */
public fun notPositive(value: Int): Result<Int, Positive<Int>> =
    Ok(value).toErrorUnless({ it <= 0 }) { Positive(value) }

/**
 * Checks that a number isn't above zero.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero
 */
public fun notPositive(value: Long): Result<Long, Positive<Long>> =
    Ok(value).toErrorUnless({ it <= 0 }) { Positive(value) }

/**
 * Checks that a number isn't above zero. NaN is refused, and -0.0 counts as zero, so it passes.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero or NaN
 */
public fun notPositive(value: Double): Result<Double, Positive<Double>> =
    Ok(value).toErrorUnless({ it <= 0.0 }) { Positive(value) }

/**
 * Checks that a number isn't above zero. NaN is refused, and -0.0 counts as zero, so it passes.
 *
 * @param value the number to check
 * @return [value] unchanged, or [Positive] if it's above zero or NaN
 */
public fun notPositive(value: Float): Result<Float, Positive<Float>> =
    Ok(value).toErrorUnless({ it <= 0.0f }) { Positive(value) }
