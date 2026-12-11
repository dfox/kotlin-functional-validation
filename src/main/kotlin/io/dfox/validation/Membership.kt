package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorIf
import com.github.michaelbull.result.toErrorUnless

/**
 * A value wasn't one of those allowed.
 *
 * @property expected the values allowed
 * @property actual the value
 */
public data class NotOneOf<T>(
    val expected: Set<T>,
    val actual: T
) : ValidationError

/**
 * Checks that a value is one of a set, such as a country a shop sends to. Values are compared with
 * `equals`, so a `BigDecimal` of `1.0` isn't one of a set holding `1.00`.
 *
 * @param value the value to check
 * @param allowed the values it may be
 * @return [value] unchanged, or [NotOneOf] if it isn't in [allowed]
 * @throws IllegalArgumentException if [allowed] is empty, so nothing could pass, which only a bug can
 * cause
 */
public fun <T> oneOf(value: T, allowed: Set<T>): Result<T, NotOneOf<T>> {
    require(allowed.isNotEmpty()) { "A set of values allowed can't be empty" }
    return Ok(value).toErrorUnless({ it in allowed }) { NotOneOf(allowed, value) }
}

/**
 * A value was one of those it mustn't be.
 *
 * @property expected the values it mustn't be
 * @property actual the value
 */
public data class Forbidden<T>(
    val expected: Set<T>,
    val actual: T
) : ValidationError

/**
 * Checks that a value isn't one of a set, such as a username that's reserved. Values are compared
 * with `equals`, as [oneOf] compares them.
 *
 * @param value the value to check
 * @param forbidden the values it mustn't be
 * @return [value] unchanged, or [Forbidden] if it's in [forbidden]
 * @throws IllegalArgumentException if [forbidden] is empty, so the check could never fail, which only
 * a bug can cause
 */
public fun <T> notOneOf(value: T, forbidden: Set<T>): Result<T, Forbidden<T>> {
    require(forbidden.isNotEmpty()) { "A set of values forbidden can't be empty" }
    return Ok(value).toErrorIf({ it in forbidden }) { Forbidden(forbidden, value) }
}
