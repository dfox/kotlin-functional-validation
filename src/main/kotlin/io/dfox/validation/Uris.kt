package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.andThen
import com.github.michaelbull.result.toErrorUnless
import com.github.michaelbull.result.toResultOr
import java.net.URI
import java.net.URISyntaxException

/**
 * A string wasn't an absolute URI.
 *
 * @property actual the string as it was given
 */
public data class InvalidUri(
    val actual: String
) : ValidationError

/**
 * A URI's scheme wasn't one of those allowed.
 *
 * @property expected the schemes allowed, as they were given
 * @property actual the URI's scheme
 */
public data class SchemeNotAllowed(
    val expected: Set<String>,
    val actual: String
) : ValidationError

/**
 * Reads an absolute URI, such as `https://example.com/about`, into a [URI], and checks its scheme is
 * one of those allowed. It only reads the string, so it never connects to anything or looks a name up.
 *
 * It's read by [URI]'s own rules, from RFC 2396, so a space or other character that should have been
 * escaped is refused, and so is a relative reference such as `/about`, which has no scheme. Schemes are
 * compared ignoring case. A host isn't needed, so `mailto:ada@example.com` passes where `mailto` is
 * allowed, and so does `https:example.com`. Check [URI.host] after where one must be given. The
 * string isn't trimmed.
 *
 * @param string the text to read
 * @param schemes the schemes allowed, such as `https`
 * @return the URI [string] holds, or [InvalidUri] if it isn't an absolute URI, or [SchemeNotAllowed]
 * if its scheme isn't in [schemes]
 * @throws IllegalArgumentException if [schemes] is empty, so nothing could pass, which only a bug can
 * cause
 */
public fun uri(string: String, schemes: Set<String>): Result<URI, ValidationError> {
    require(schemes.isNotEmpty()) { "A set of schemes allowed can't be empty" }
    return absoluteUri(string).andThen { uri ->
        Ok(uri).toErrorUnless({ schemes.any { scheme -> scheme.equals(uri.scheme, ignoreCase = true) } }) {
            SchemeNotAllowed(schemes, uri.scheme)
        }
    }
}

/** [string] read as a [URI], or [InvalidUri] if it can't be read or has no scheme */
private fun absoluteUri(string: String): Result<URI, InvalidUri> =
    parseUri(string)?.takeIf { it.isAbsolute }.toResultOr { InvalidUri(string) }

/** [string] read as a [URI], or `null` if it can't be */
private fun parseUri(string: String): URI? =
    try {
        URI(string)
    }
    catch (_: URISyntaxException) {
        null
    }
