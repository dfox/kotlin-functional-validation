package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toResultOr

/**
 * Checks that a value is there, such as a field a client may leave out of a request. It's
 * kotlin-result's `toResultOr` with [Required] as the error, so a missing value reads the same as an
 * empty string does to [required].
 *
 * @param value the value to check
 * @return [value], no longer nullable, or [Required] if it's `null`
 */
public fun <T : Any> notNull(value: T?): Result<T, Required> =
    value.toResultOr { Required }

/**
 * Runs a check only when a value is there, so a field that may be left out needs no `if` around its
 * check, as in `optional(input.nickname) { nickname -> Nickname.of(nickname) }`.
 *
 * Only `null` counts as left out. Where an empty string means the same, as it often does from a
 * form, turn it into `null` first, such as with `ifBlank { null }`.
 *
 * @param value the value to check, or `null` if it was left out
 * @param check the check to run on [value] when it's there
 * @return what [check] gives for [value], or `null` if [value] is `null`
 */
public fun <T : Any, R, E> optional(value: T?, check: (value: T) -> Result<R, E>): Result<R?, E> =
    if (value == null) {
        Ok(null)
    }
    else {
        check(value)
    }
