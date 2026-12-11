package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.andThen
import com.github.michaelbull.result.toErrorUnless
import com.github.michaelbull.result.toResultOr
import kotlin.enums.enumEntries
import kotlin.uuid.Uuid

// Kotlin's own `toIntOrNull` accepts a leading `+` and digits from any script, such as `١٢٣`, so
// the integer checks hold a string to this first. The string checks don't trim, so a caller with
// untidy input chains `required` in front.
private val INTEGER = Regex("-?[0-9]+")

/**
 * A string wasn't a whole number, or was one too big or too small for the type it was read into.
 *
 * @property actual the string as it was given
 */
public data class InvalidInteger(
    val actual: String
) : ValidationError

/**
 * Reads a whole number that fits in an [Int], such as a quantity typed into a form. It must be
 * digits from `0` to `9`, with an optional `-` in front, and nothing else: no `+`, no spaces and no
 * digits from other scripts.
 *
 * @param string the text to read
 * @return the number [string] holds, or [InvalidInteger] if it isn't one or doesn't fit in an [Int]
 */
public fun int(string: String): Result<Int, InvalidInteger> =
    integer(string).andThen { digits -> digits.toIntOrNull().toResultOr { InvalidInteger(string) } }

/**
 * Reads a whole number that fits in a [Long], written as [int] needs one.
 *
 * @param string the text to read
 * @return the number [string] holds, or [InvalidInteger] if it isn't one or doesn't fit in a [Long]
 */
public fun long(string: String): Result<Long, InvalidInteger> =
    integer(string).andThen { digits -> digits.toLongOrNull().toResultOr { InvalidInteger(string) } }

/** Refuses a string that isn't written as the integer checks need, before it's read */
private fun integer(string: String): Result<String, InvalidInteger> =
    Ok(string).toErrorUnless({ INTEGER.matches(it) }) { InvalidInteger(string) }

/**
 * A string wasn't a UUID.
 *
 * @property actual the string as it was given
 */
public data class InvalidUuid(
    val actual: String
) : ValidationError

/**
 * Reads a UUID, such as an ID in a URL, written in the usual form of 36 characters with dashes, such
 * as `550e8400-e29b-41d4-a716-446655440000`. Any version is accepted, including the time-ordered
 * version 7, and so are upper and lower case. The 32 digits without dashes aren't.
 *
 * @param string the text to read
 * @return the UUID [string] holds, or [InvalidUuid] if it isn't one
 */
public fun uuid(string: String): Result<Uuid, InvalidUuid> =
    Uuid.parseHexDashOrNull(string).toResultOr { InvalidUuid(string) }

/**
 * A string wasn't the name of one of an enum's entries.
 *
 * @property expected the names of the entries, in the order they're declared
 * @property actual the string as it was given
 */
public data class UnknownEnumValue(
    val expected: List<String>,
    val actual: String
) : ValidationError

/**
 * Reads the name of one of the entries of the enum [E], such as `ACTIVE` for a `Status`, as in
 * `enumValue<Status>(string)`. The name must match exactly, so `active` is refused. Where a client
 * sends another case, change it first, such as with `uppercase()`.
 *
 * @param string the text to read
 * @return the entry [string] names, or [UnknownEnumValue] listing every name if it names none
 */
public inline fun <reified E : Enum<E>> enumValue(string: String): Result<E, UnknownEnumValue> =
    enumEntries<E>().find { entry -> entry.name == string }
        .toResultOr { UnknownEnumValue(enumEntries<E>().map { entry -> entry.name }, string) }
