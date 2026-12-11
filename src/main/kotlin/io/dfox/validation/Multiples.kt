package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorUnless

/**
 * A number wasn't a multiple of what it must be.
 *
 * @property expected the number it must be a multiple of
 * @property actual the number
 */
public data class NotMultipleOf<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that a number is a whole multiple of another, such as a quantity sold in boxes of six. Zero
 * is a multiple of every number, and a negative number is a multiple as its positive is, so `-12` is
 * a multiple of `6`.
 *
 * @param value the number to check
 * @param divisor the number it must be a multiple of
 * @return [value] unchanged, or [NotMultipleOf] if it isn't a multiple of [divisor]
 * @throws IllegalArgumentException if [divisor] isn't above zero, which only a bug can cause
 */
public fun multipleOf(value: Int, divisor: Int): Result<Int, NotMultipleOf<Int>> {
    require(divisor > 0) { "A divisor must be above zero: $divisor" }
    return Ok(value).toErrorUnless({ it % divisor == 0 }) { NotMultipleOf(divisor, value) }
}

/**
 * Checks that a number is a whole multiple of another, as the [Int] version does.
 *
 * @param value the number to check
 * @param divisor the number it must be a multiple of
 * @return [value] unchanged, or [NotMultipleOf] if it isn't a multiple of [divisor]
 * @throws IllegalArgumentException if [divisor] isn't above zero, which only a bug can cause
 */
public fun multipleOf(value: Long, divisor: Long): Result<Long, NotMultipleOf<Long>> {
    require(divisor > 0) { "A divisor must be above zero: $divisor" }
    return Ok(value).toErrorUnless({ it % divisor == 0L }) { NotMultipleOf(divisor, value) }
}
