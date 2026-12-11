package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorIf
import com.github.michaelbull.result.toErrorUnless

/** A value was missing where one is required: `null`, or a string that was empty or only whitespace */
public data object Required : ValidationError

/**
 * Checks that a string has something in it other than whitespace. Whitespace is what Kotlin's
 * [Char.isWhitespace] says it is, which includes a non-breaking space.
 *
 * @param string the text to check
 * @return [string] with the whitespace at either end removed, or [Required] if nothing is left
 */
public fun required(string: String): Result<String, Required> =
    Ok(string.trim()).toErrorIf({ trimmed -> trimmed.isEmpty() }) { Required }

/**
 * A string was longer than it may be.
 *
 * @property expected the most code points it may have
 * @property actual how many it had
 */
public data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a string is no longer than a limit. Length is counted in code points, as a person
 * would count what they see, so an emoji such as 😀, which Kotlin's [String.length] counts as two,
 * counts as one. The string isn't normalised first, so an accented letter written as a letter and
 * an accent counts as two.
 *
 * @param string the text to check
 * @param length the most code points it may have
 * @return [string] unchanged, or [MaxLengthExceeded] if it's longer
 * @throws IllegalArgumentException if [length] is negative, which only a bug can cause
 */
public fun maxLength(string: String, length: Int): Result<String, MaxLengthExceeded> {
    require(length >= 0) { "A maximum length can't be negative: $length" }
    val actual = string.codePointLength()
    return Ok(string).toErrorIf({ actual > length }) { MaxLengthExceeded(length, actual) }
}

/**
 * A string was shorter than it must be.
 *
 * @property expected the fewest code points it must have
 * @property actual how many it had
 */
public data class MinLengthNotMet(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a string is at least a given length, counted in code points as [maxLength] counts
 * them.
 *
 * @param string the text to check
 * @param length the fewest code points it must have
 * @return [string] unchanged, or [MinLengthNotMet] if it's shorter
 * @throws IllegalArgumentException if [length] is negative, which only a bug can cause
 */
public fun minLength(string: String, length: Int): Result<String, MinLengthNotMet> {
    require(length >= 0) { "A minimum length can't be negative: $length" }
    val actual = string.codePointLength()
    return Ok(string).toErrorIf({ actual < length }) { MinLengthNotMet(length, actual) }
}

/**
 * A string's length was outside the range it must be in.
 *
 * @property expected the lengths it may have, in code points
 * @property actual how many it had
 */
public data class LengthOutOfRange(
    val expected: IntRange,
    val actual: Int
) : ValidationError

/**
 * Checks that a string's length is within a range, counted in code points as [maxLength] counts
 * them. It's one check rather than [minLength] and [maxLength] chained, so a message can give both
 * limits at once.
 *
 * @param string the text to check
 * @param range the lengths it may have, such as `3..20`
 * @return [string] unchanged, or [LengthOutOfRange] if its length is outside [range]
 * @throws IllegalArgumentException if [range] is empty or starts below zero, which only a bug can
 * cause
 */
public fun length(string: String, range: IntRange): Result<String, LengthOutOfRange> {
    require(!range.isEmpty() && range.first >= 0) { "A range of lengths must be non-empty and start at 0 or more: $range" }
    val actual = string.codePointLength()
    return Ok(string).toErrorUnless({ actual in range }) { LengthOutOfRange(range, actual) }
}

/**
 * A string didn't match the pattern it must.
 *
 * @property expected the pattern, as a regular expression
 * @property actual the string that didn't match it
 */
public data class PatternMismatch(
    val expected: String,
    val actual: String
) : ValidationError

/**
 * Checks that the whole of a string matches a pattern, not only part of it, so `[a-z]+` refuses
 * `abc1`.
 *
 * @param string the text to check
 * @param pattern the regular expression it must match from start to end
 * @return [string] unchanged, or [PatternMismatch] if it doesn't match
 */
public fun matches(string: String, pattern: Regex): Result<String, PatternMismatch> =
    Ok(string).toErrorUnless({ pattern.matches(it) }) { PatternMismatch(pattern.pattern, string) }

/**
 * A string didn't start with the text it must.
 *
 * @property expected the text it must start with
 * @property actual the string
 */
public data class PrefixMissing(
    val expected: String,
    val actual: String
) : ValidationError

/**
 * Checks that a string starts with some text, such as `+` for a phone number in international form.
 *
 * @param string the text to check
 * @param prefix the text it must start with
 * @param ignoreCase whether `A` and `a` count as the same, as Kotlin's [String.startsWith] counts them
 * @return [string] unchanged, or [PrefixMissing] if it doesn't start with [prefix]
 * @throws IllegalArgumentException if [prefix] is empty, so the check could never fail, which only a bug
 * can cause
 */
public fun startsWith(string: String, prefix: String, ignoreCase: Boolean = false): Result<String, PrefixMissing> {
    require(prefix.isNotEmpty()) { "A prefix can't be empty" }
    return Ok(string).toErrorUnless({ it.startsWith(prefix, ignoreCase) }) { PrefixMissing(prefix, string) }
}

/**
 * A string didn't end with the text it must.
 *
 * @property expected the text it must end with
 * @property actual the string
 */
public data class SuffixMissing(
    val expected: String,
    val actual: String
) : ValidationError

/**
 * Checks that a string ends with some text, such as `.pdf` for the name of a file.
 *
 * @param string the text to check
 * @param suffix the text it must end with
 * @param ignoreCase whether `A` and `a` count as the same, as Kotlin's [String.endsWith] counts them
 * @return [string] unchanged, or [SuffixMissing] if it doesn't end with [suffix]
 * @throws IllegalArgumentException if [suffix] is empty, so the check could never fail, which only a bug
 * can cause
 */
public fun endsWith(string: String, suffix: String, ignoreCase: Boolean = false): Result<String, SuffixMissing> {
    require(suffix.isNotEmpty()) { "A suffix can't be empty" }
    return Ok(string).toErrorUnless({ it.endsWith(suffix, ignoreCase) }) { SuffixMissing(suffix, string) }
}

/**
 * A string didn't contain the text it must.
 *
 * @property expected the text it must contain
 * @property actual the string
 */
public data class SubstringMissing(
    val expected: String,
    val actual: String
) : ValidationError

/**
 * Checks that a string contains some text anywhere in it. To need several pieces of text, chain a
 * check for each with `andThen`.
 *
 * @param string the text to check
 * @param substring the text it must contain
 * @param ignoreCase whether `A` and `a` count as the same, as Kotlin's [String.contains] counts them
 * @return [string] unchanged, or [SubstringMissing] if it doesn't contain [substring]
 * @throws IllegalArgumentException if [substring] is empty, so the check could never fail, which only a
 * bug can cause
 */
public fun contains(string: String, substring: String, ignoreCase: Boolean = false): Result<String, SubstringMissing> {
    require(substring.isNotEmpty()) { "A substring can't be empty" }
    return Ok(string).toErrorUnless({ it.contains(substring, ignoreCase) }) { SubstringMissing(substring, string) }
}

/**
 * How many code points this string has. A surrogate pair, such as an emoji, is one, and a surrogate
 * without its pair is one too, as Java's `String.codePointCount` counts them.
 */
private fun String.codePointLength(): Int =
    length - indices.count { i -> i > 0 && this[i].isLowSurrogate() && this[i - 1].isHighSurrogate() }
