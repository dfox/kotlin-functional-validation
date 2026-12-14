package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.filterErr
import com.github.michaelbull.result.filterOk
import com.github.michaelbull.result.fold
import com.github.michaelbull.result.mapEither

/**
 * Runs several checks of the same type and reports every problem they find at once, rather than only
 * the first, so someone filling in a form sees everything to fix. Where the checks are of values of
 * different types, the `collect` that takes each check on its own hands each value to the collector
 * with its own type.
 *
 * Each error of a check that fails with an [Invalid] is reported on its own, beside the others.
 *
 * @param checks the checks, each of one value
 * @param collector makes the result from the checks' values, in the order of [checks]
 * @return what [collector] makes, if every check passed, or an [Invalid] holding every error the
 * checks found, in the order of [checks]
 */
public fun <T, R> collect(
    checks: List<Result<T, ValidationFailure>>,
    collector: (values: List<T>) -> R
): Result<R, Invalid> {
    val failures = checks.filterErr()
    return if (failures.isEmpty()) {
        Ok(collector(checks.filterOk()))
    }
    else {
        Err(failures.map(Invalid::of).reduce(Invalid::plus))
    }
}

/**
 * One step of collecting: gives the value of [check] to the function this holds, or adds the
 * failure of [check] to those found so far. Each typed `collect` starts from its collector, taking
 * one value at a time, and takes one step for each check, so every check is run and every value
 * keeps its own type.
 *
 * @param check the next check
 * @return the function applied to [check]'s value, if this and [check] both passed, or every error
 * found so far
 */
internal fun <A, B> Result<(A) -> B, Invalid>.accumulate(
    check: Result<A, ValidationFailure>
): Result<B, Invalid> =
    fold(
        success = { transform -> check.mapEither(transform, Invalid::of) },
        failure = { invalid ->
            Err(
                check.fold(
                    success = { invalid },
                    failure = { failure -> invalid + Invalid.of(failure) }
                )
            )
        }
    )
