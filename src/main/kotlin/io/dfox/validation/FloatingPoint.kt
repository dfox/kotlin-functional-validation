// Kotlin orders a Double or Float that's compared as a Comparable with NaN above every number, so
// the generic checks would let NaN pass atLeast and greaterThan. These compare the numbers
// themselves, where NaN is neither more nor less than anything, so it fails every check, and -0.0
// counts as equal to 0.0.
package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorUnless

/**
 * Checks that a number is at least a limit, as the generic [atLeast] does, but refusing NaN.
 *
 * @param value the number to check
 * @param min the least it may be
 * @return [value] unchanged, or [BelowMinimum] if it's less than [min] or NaN
 * @throws IllegalArgumentException if [min] is NaN, which only a bug can cause
 */
public fun atLeast(value: Double, min: Double): Result<Double, BelowMinimum<Double>> {
    require(!min.isNaN()) { "A minimum can't be NaN" }
    return Ok(value).toErrorUnless({ it >= min }) { BelowMinimum(min, value) }
}

/**
 * Checks that a number is at least a limit, as the generic [atLeast] does, but refusing NaN.
 *
 * @param value the number to check
 * @param min the least it may be
 * @return [value] unchanged, or [BelowMinimum] if it's less than [min] or NaN
 * @throws IllegalArgumentException if [min] is NaN, which only a bug can cause
 */
public fun atLeast(value: Float, min: Float): Result<Float, BelowMinimum<Float>> {
    require(!min.isNaN()) { "A minimum can't be NaN" }
    return Ok(value).toErrorUnless({ it >= min }) { BelowMinimum(min, value) }
}

/**
 * Checks that a number is at most a limit, as the generic [atMost] does, but refusing NaN.
 *
 * @param value the number to check
 * @param max the most it may be
 * @return [value] unchanged, or [AboveMaximum] if it's more than [max] or NaN
 * @throws IllegalArgumentException if [max] is NaN, which only a bug can cause
 */
public fun atMost(value: Double, max: Double): Result<Double, AboveMaximum<Double>> {
    require(!max.isNaN()) { "A maximum can't be NaN" }
    return Ok(value).toErrorUnless({ it <= max }) { AboveMaximum(max, value) }
}

/**
 * Checks that a number is at most a limit, as the generic [atMost] does, but refusing NaN.
 *
 * @param value the number to check
 * @param max the most it may be
 * @return [value] unchanged, or [AboveMaximum] if it's more than [max] or NaN
 * @throws IllegalArgumentException if [max] is NaN, which only a bug can cause
 */
public fun atMost(value: Float, max: Float): Result<Float, AboveMaximum<Float>> {
    require(!max.isNaN()) { "A maximum can't be NaN" }
    return Ok(value).toErrorUnless({ it <= max }) { AboveMaximum(max, value) }
}

/**
 * Checks that a number is more than a limit, as the generic [greaterThan] does, but refusing NaN.
 *
 * @param value the number to check
 * @param limit what it must be more than
 * @return [value] unchanged, or [NotGreaterThan] if it's [limit] or less, or NaN
 * @throws IllegalArgumentException if [limit] is NaN, which only a bug can cause
 */
public fun greaterThan(value: Double, limit: Double): Result<Double, NotGreaterThan<Double>> {
    require(!limit.isNaN()) { "A limit can't be NaN" }
    return Ok(value).toErrorUnless({ it > limit }) { NotGreaterThan(limit, value) }
}

/**
 * Checks that a number is more than a limit, as the generic [greaterThan] does, but refusing NaN.
 *
 * @param value the number to check
 * @param limit what it must be more than
 * @return [value] unchanged, or [NotGreaterThan] if it's [limit] or less, or NaN
 * @throws IllegalArgumentException if [limit] is NaN, which only a bug can cause
 */
public fun greaterThan(value: Float, limit: Float): Result<Float, NotGreaterThan<Float>> {
    require(!limit.isNaN()) { "A limit can't be NaN" }
    return Ok(value).toErrorUnless({ it > limit }) { NotGreaterThan(limit, value) }
}

/**
 * Checks that a number is less than a limit, as the generic [lessThan] does, but refusing NaN.
 *
 * @param value the number to check
 * @param limit what it must be less than
 * @return [value] unchanged, or [NotLessThan] if it's [limit] or more, or NaN
 * @throws IllegalArgumentException if [limit] is NaN, which only a bug can cause
 */
public fun lessThan(value: Double, limit: Double): Result<Double, NotLessThan<Double>> {
    require(!limit.isNaN()) { "A limit can't be NaN" }
    return Ok(value).toErrorUnless({ it < limit }) { NotLessThan(limit, value) }
}

/**
 * Checks that a number is less than a limit, as the generic [lessThan] does, but refusing NaN.
 *
 * @param value the number to check
 * @param limit what it must be less than
 * @return [value] unchanged, or [NotLessThan] if it's [limit] or more, or NaN
 * @throws IllegalArgumentException if [limit] is NaN, which only a bug can cause
 */
public fun lessThan(value: Float, limit: Float): Result<Float, NotLessThan<Float>> {
    require(!limit.isNaN()) { "A limit can't be NaN" }
    return Ok(value).toErrorUnless({ it < limit }) { NotLessThan(limit, value) }
}
