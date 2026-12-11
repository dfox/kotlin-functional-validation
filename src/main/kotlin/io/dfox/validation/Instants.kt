package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import java.time.DateTimeException
import java.time.Instant

/**
 * A string wasn't an instant in time.
 *
 * @property actual the string as it was given
 */
public data class InvalidInstant(
    val actual: String
) : ValidationError

/**
 * Reads an instant in ISO 8601, such as `2026-12-11T09:30:00Z`. It must have an offset from UTC,
 * such as `Z` or `+02:00`, since without one it doesn't say when it was, and a date that doesn't
 * exist, such as February 31, is refused rather than moved into March.
 *
 * @param string the text to read
 * @return the instant [string] names, or [InvalidInstant] if it isn't one
 */
public fun instant(string: String): Result<Instant, InvalidInstant> =
    try {
        Ok(Instant.parse(string))
    }
    // DateTimeParseException is the usual one, but its parent covers an instant beyond what Instant
    // can hold
    catch (_: DateTimeException) {
        Err(InvalidInstant(string))
    }
