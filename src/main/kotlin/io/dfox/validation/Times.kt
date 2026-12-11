package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorUnless
import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZonedDateTime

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

/**
 * A string wasn't a date.
 *
 * @property actual the string as it was given
 */
public data class InvalidDate(
    val actual: String
) : ValidationError

/**
 * Reads a date in ISO 8601, such as `2026-12-11`, with no time or offset. A date that doesn't exist,
 * such as February 31 or February 29 in a year that isn't a leap year, is refused rather than moved
 * to another day.
 *
 * @param string the text to read
 * @return the date [string] names, or [InvalidDate] if it isn't one
 */
public fun localDate(string: String): Result<LocalDate, InvalidDate> =
    try {
        // The ISO format resolves strictly, so it refuses a day that doesn't exist
        Ok(LocalDate.parse(string))
    }
    catch (_: DateTimeException) {
        Err(InvalidDate(string))
    }

// The time checks. Each reads now from a Clock the caller passes, with no default, so a test can fix
// the time. A value that passes one today can fail it tomorrow, so they check input, such as a date of
// birth in a request, and don't belong in a value type's factory: see docs/always-valid-values.md.
// LocalDate and LocalDateTime are compared with now in the clock's zone. OffsetDateTime and
// ZonedDateTime are compared as instants, so the same moment in two zones is equal.

/**
 * A time wasn't before the time it was checked at.
 *
 * @property expected the time it was checked at, read from the clock
 * @property actual the time that was checked
 */
public data class NotPast<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that an instant is before now, as [clock] tells it.
 *
 * @param value the instant to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPast] if it isn't before now
 */
public fun past(value: Instant, clock: Clock): Result<Instant, NotPast<Instant>> =
    compare(value, Instant.now(clock), Instant::compareTo, ::isPast, ::NotPast)

/**
 * Checks that a date is before today, as [clock] tells it in its zone.
 *
 * @param value the date to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPast] if it isn't before today
 */
public fun past(value: LocalDate, clock: Clock): Result<LocalDate, NotPast<LocalDate>> =
    compare(value, LocalDate.now(clock), LocalDate::compareTo, ::isPast, ::NotPast)

/**
 * Checks that a date and time is before now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPast] if it isn't before now
 */
public fun past(value: LocalDateTime, clock: Clock): Result<LocalDateTime, NotPast<LocalDateTime>> =
    compare(value, LocalDateTime.now(clock), LocalDateTime::compareTo, ::isPast, ::NotPast)

/**
 * Checks that a date and time is before now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPast] if it isn't before now
 */
public fun past(value: OffsetDateTime, clock: Clock): Result<OffsetDateTime, NotPast<OffsetDateTime>> =
    compare(value, OffsetDateTime.now(clock), ::byInstant, ::isPast, ::NotPast)

/**
 * Checks that a date and time is before now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPast] if it isn't before now
 */
public fun past(value: ZonedDateTime, clock: Clock): Result<ZonedDateTime, NotPast<ZonedDateTime>> =
    compare(value, ZonedDateTime.now(clock), ::byInstant, ::isPast, ::NotPast)

/**
 * A time was after the time it was checked at.
 *
 * @property expected the time it was checked at, read from the clock
 * @property actual the time that was checked
 */
public data class NotPastOrPresent<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that an instant is before now or now itself, as [clock] tells it.
 *
 * @param value the instant to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPastOrPresent] if it's after now
 */
public fun pastOrPresent(value: Instant, clock: Clock): Result<Instant, NotPastOrPresent<Instant>> =
    compare(value, Instant.now(clock), Instant::compareTo, ::isPastOrPresent, ::NotPastOrPresent)

/**
 * Checks that a date is before today or today itself, as [clock] tells it in its zone.
 *
 * @param value the date to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPastOrPresent] if it's after today
 */
public fun pastOrPresent(value: LocalDate, clock: Clock): Result<LocalDate, NotPastOrPresent<LocalDate>> =
    compare(value, LocalDate.now(clock), LocalDate::compareTo, ::isPastOrPresent, ::NotPastOrPresent)

/**
 * Checks that a date and time is before now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPastOrPresent] if it's after now
 */
public fun pastOrPresent(value: LocalDateTime, clock: Clock): Result<LocalDateTime, NotPastOrPresent<LocalDateTime>> =
    compare(value, LocalDateTime.now(clock), LocalDateTime::compareTo, ::isPastOrPresent, ::NotPastOrPresent)

/**
 * Checks that a date and time is before now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPastOrPresent] if it's after now
 */
public fun pastOrPresent(value: OffsetDateTime, clock: Clock): Result<OffsetDateTime, NotPastOrPresent<OffsetDateTime>> =
    compare(value, OffsetDateTime.now(clock), ::byInstant, ::isPastOrPresent, ::NotPastOrPresent)

/**
 * Checks that a date and time is before now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotPastOrPresent] if it's after now
 */
public fun pastOrPresent(value: ZonedDateTime, clock: Clock): Result<ZonedDateTime, NotPastOrPresent<ZonedDateTime>> =
    compare(value, ZonedDateTime.now(clock), ::byInstant, ::isPastOrPresent, ::NotPastOrPresent)

/**
 * A time wasn't after the time it was checked at.
 *
 * @property expected the time it was checked at, read from the clock
 * @property actual the time that was checked
 */
public data class NotFuture<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that an instant is after now, as [clock] tells it.
 *
 * @param value the instant to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFuture] if it isn't after now
 */
public fun future(value: Instant, clock: Clock): Result<Instant, NotFuture<Instant>> =
    compare(value, Instant.now(clock), Instant::compareTo, ::isFuture, ::NotFuture)

/**
 * Checks that a date is after today, as [clock] tells it in its zone.
 *
 * @param value the date to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFuture] if it isn't after today
 */
public fun future(value: LocalDate, clock: Clock): Result<LocalDate, NotFuture<LocalDate>> =
    compare(value, LocalDate.now(clock), LocalDate::compareTo, ::isFuture, ::NotFuture)

/**
 * Checks that a date and time is after now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFuture] if it isn't after now
 */
public fun future(value: LocalDateTime, clock: Clock): Result<LocalDateTime, NotFuture<LocalDateTime>> =
    compare(value, LocalDateTime.now(clock), LocalDateTime::compareTo, ::isFuture, ::NotFuture)

/**
 * Checks that a date and time is after now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFuture] if it isn't after now
 */
public fun future(value: OffsetDateTime, clock: Clock): Result<OffsetDateTime, NotFuture<OffsetDateTime>> =
    compare(value, OffsetDateTime.now(clock), ::byInstant, ::isFuture, ::NotFuture)

/**
 * Checks that a date and time is after now, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFuture] if it isn't after now
 */
public fun future(value: ZonedDateTime, clock: Clock): Result<ZonedDateTime, NotFuture<ZonedDateTime>> =
    compare(value, ZonedDateTime.now(clock), ::byInstant, ::isFuture, ::NotFuture)

/**
 * A time was before the time it was checked at.
 *
 * @property expected the time it was checked at, read from the clock
 * @property actual the time that was checked
 */
public data class NotFutureOrPresent<T>(
    val expected: T,
    val actual: T
) : ValidationError

/**
 * Checks that an instant is after now or now itself, as [clock] tells it.
 *
 * @param value the instant to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFutureOrPresent] if it's before now
 */
public fun futureOrPresent(value: Instant, clock: Clock): Result<Instant, NotFutureOrPresent<Instant>> =
    compare(value, Instant.now(clock), Instant::compareTo, ::isFutureOrPresent, ::NotFutureOrPresent)

/**
 * Checks that a date is after today or today itself, as [clock] tells it in its zone.
 *
 * @param value the date to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFutureOrPresent] if it's before today
 */
public fun futureOrPresent(value: LocalDate, clock: Clock): Result<LocalDate, NotFutureOrPresent<LocalDate>> =
    compare(value, LocalDate.now(clock), LocalDate::compareTo, ::isFutureOrPresent, ::NotFutureOrPresent)

/**
 * Checks that a date and time is after now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFutureOrPresent] if it's before now
 */
public fun futureOrPresent(value: LocalDateTime, clock: Clock): Result<LocalDateTime, NotFutureOrPresent<LocalDateTime>> =
    compare(value, LocalDateTime.now(clock), LocalDateTime::compareTo, ::isFutureOrPresent, ::NotFutureOrPresent)

/**
 * Checks that a date and time is after now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFutureOrPresent] if it's before now
 */
public fun futureOrPresent(value: OffsetDateTime, clock: Clock): Result<OffsetDateTime, NotFutureOrPresent<OffsetDateTime>> =
    compare(value, OffsetDateTime.now(clock), ::byInstant, ::isFutureOrPresent, ::NotFutureOrPresent)

/**
 * Checks that a date and time is after now or now itself, as [clock] tells it.
 *
 * @param value the date and time to check
 * @param clock gives the time now
 * @return [value] unchanged, or [NotFutureOrPresent] if it's before now
 */
public fun futureOrPresent(value: ZonedDateTime, clock: Clock): Result<ZonedDateTime, NotFutureOrPresent<ZonedDateTime>> =
    compare(value, ZonedDateTime.now(clock), ::byInstant, ::isFutureOrPresent, ::NotFutureOrPresent)

/** Compares [value] with [now] by [order], and fails with what [error] makes unless [passes] */
private fun <T, E> compare(
    value: T,
    now: T,
    order: (T, T) -> Int,
    passes: (Int) -> Boolean,
    error: (expected: T, actual: T) -> E
): Result<T, E> =
    Ok(value).toErrorUnless({ passes(order(it, now)) }) { error(now, value) }

// One function for each way of passing, rather than a lambda in each check, so each comparison is one
// branch to cover rather than twenty
private fun isPast(order: Int): Boolean = order < 0

private fun isPastOrPresent(order: Int): Boolean = order <= 0

private fun isFuture(order: Int): Boolean = order > 0

private fun isFutureOrPresent(order: Int): Boolean = order >= 0

/** Orders two times by the instant they name, whatever their zones */
private fun byInstant(first: OffsetDateTime, second: OffsetDateTime): Int =
    first.toInstant().compareTo(second.toInstant())

/** Orders two times by the instant they name, whatever their zones */
private fun byInstant(first: ZonedDateTime, second: ZonedDateTime): Int =
    first.toInstant().compareTo(second.toInstant())
