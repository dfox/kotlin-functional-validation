package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorUnless

/**
 * A value was below the least it may be.
 *
 * @property expected the least it may be
 * @property actual the value
 */
public data class BelowMinimum<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that a value is at least a limit, such as an age of at least 18. The limit itself passes.
 *
 * For a [Double] or [Float], the overload for that type is used, which refuses NaN.
 *
 * @param value the value to check
 * @param min the least it may be
 * @return [value] unchanged, or [BelowMinimum] if it's less than [min]
 */
public fun <T : Comparable<T>> atLeast(value: T, min: T): Result<T, BelowMinimum<T>> =
    Ok(value).toErrorUnless({ it >= min }) { BelowMinimum(min, value) }

/**
 * A value was above the most it may be.
 *
 * @property expected the most it may be
 * @property actual the value
 */
public data class AboveMaximum<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that a value is at most a limit, such as a quantity of at most 99. The limit itself
 * passes.
 *
 * For a [Double] or [Float], the overload for that type is used, which refuses NaN.
 *
 * @param value the value to check
 * @param max the most it may be
 * @return [value] unchanged, or [AboveMaximum] if it's more than [max]
 */
public fun <T : Comparable<T>> atMost(value: T, max: T): Result<T, AboveMaximum<T>> =
    Ok(value).toErrorUnless({ it <= max }) { AboveMaximum(max, value) }

/**
 * A value was outside the range it must be in.
 *
 * @property expected the range, including both ends
 * @property actual the value
 */
public data class OutOfRange<T : Comparable<T>>(
    val expected: ClosedRange<T>,
    val actual: T
) : ValidationError

/**
 * Checks that a value is within a range, including both ends, such as `1..10`. It's one check
 * rather than [atLeast] and [atMost] chained, so a message can give both limits at once.
 *
 * A range of [Double] or [Float], such as `0.0..1.0`, refuses NaN, since such a range compares as
 * the numbers themselves do.
 *
 * @param value the value to check
 * @param range the values it may be
 * @return [value] unchanged, or [OutOfRange] if it's outside [range]
 * @throws IllegalArgumentException if [range] is empty, which only a bug can cause
 */
public fun <T : Comparable<T>> between(value: T, range: ClosedRange<T>): Result<T, OutOfRange<T>> {
    require(!range.isEmpty()) { "A range must not be empty: $range" }
    return Ok(value).toErrorUnless({ it in range }) { OutOfRange(range, value) }
}

/**
 * A value wasn't above a limit it must be above.
 *
 * @property expected the limit, which the value must be more than
 * @property actual the value
 */
public data class NotGreaterThan<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that a value is more than a limit, which itself doesn't pass, such as a weight greater
 * than 0. Use [atLeast] where the limit should pass.
 *
 * For a [Double] or [Float], the overload for that type is used, which refuses NaN.
 *
 * @param value the value to check
 * @param limit what it must be more than
 * @return [value] unchanged, or [NotGreaterThan] if it's [limit] or less
 */
public fun <T : Comparable<T>> greaterThan(value: T, limit: T): Result<T, NotGreaterThan<T>> =
    Ok(value).toErrorUnless({ it > limit }) { NotGreaterThan(limit, value) }

/**
 * A value wasn't below a limit it must be below.
 *
 * @property expected the limit, which the value must be less than
 * @property actual the value
 */
public data class NotLessThan<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that a value is less than a limit, which itself doesn't pass. Use [atMost] where the
 * limit should pass.
 *
 * For a [Double] or [Float], the overload for that type is used, which refuses NaN.
 *
 * @param value the value to check
 * @param limit what it must be less than
 * @return [value] unchanged, or [NotLessThan] if it's [limit] or more
 */
public fun <T : Comparable<T>> lessThan(value: T, limit: T): Result<T, NotLessThan<T>> =
    Ok(value).toErrorUnless({ it < limit }) { NotLessThan(limit, value) }
