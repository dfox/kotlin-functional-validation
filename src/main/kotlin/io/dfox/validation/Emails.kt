package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.map
import com.github.michaelbull.result.toErrorUnless
import java.net.IDN

// The longest address SMTP can carry, and the longest part before the `@`, from RFC 5321
private const val MAX_EMAIL_LENGTH = 254
private const val MAX_LOCAL_PART_LENGTH = 64

// Words of the characters RFC 5322 allows unquoted, joined by single dots
private const val ATOM = "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+"
private val LOCAL_PART = Regex("$ATOM(\\.$ATOM)*")

// A label of a domain in ASCII: letters, digits and hyphens, not starting or ending with a hyphen,
// and at most 63 long
private val LABEL = Regex("[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?")

/**
 * An email address, made only by [email], so that holding one means it's written as an address.
 *
 * @property value the address as it was given, with its case unchanged
 */
@JvmInline
public value class Email internal constructor(public val value: String) {

    /**
     * The address itself, so it can go straight into a string template.
     *
     * @return [value]
     */
    override fun toString(): String = value
}

/**
 * A string wasn't an email address.
 *
 * @property actual the string as it was given
 */
public data class InvalidEmail(
    val actual: String
) : ValidationError

/**
 * Checks that a string is written as an email address, such as `ada@example.com`. It checks only how
 * it's written, so it can't tell whether the address exists or takes mail, and it has no list of
 * top-level domains, which would go out of date.
 *
 * The part before the `@` is words of letters, digits and the symbols RFC 5322 allows, such as `+`
 * and `_`, joined by single dots. Quoted parts, such as `"ada lovelace"@example.com`, aren't
 * accepted. The domain is labels of letters, digits and hyphens, joined by dots. It needn't have a
 * dot, so `ada@localhost` passes, as Hibernate Validator's `@Email` lets it. An international domain,
 * such as `bücher.de`, is accepted, and counted as its ASCII form, `xn--bcher-kva.de`. The address
 * may be at most 254 characters, and the part before the `@` at most 64, as SMTP needs. Case doesn't
 * matter, and the string isn't trimmed.
 *
 * @param string the text to check
 * @return [string] as an [Email], or [InvalidEmail] if it isn't written as an email address
 */
public fun email(string: String): Result<Email, InvalidEmail> =
    Ok(string).toErrorUnless({ isEmail(it) }) { InvalidEmail(string) }.map(::Email)

/** Whether [string] is written as [email] needs */
private fun isEmail(string: String): Boolean {
    val at = string.lastIndexOf('@')
    val localPart = string.substring(0, at.coerceAtLeast(0))
    val domain = asciiDomain(string.substring(at + 1))
    return at > 0 &&
        localPart.length <= MAX_LOCAL_PART_LENGTH &&
        LOCAL_PART.matches(localPart) &&
        domain != null &&
        domain.split('.').all { label -> LABEL.matches(label) } &&
        localPart.length + 1 + domain.length <= MAX_EMAIL_LENGTH
}

/** The ASCII form of [domain], or `null` if it can't have one, such as when a label is too long */
private fun asciiDomain(domain: String): String? =
    try {
        IDN.toASCII(domain)
    }
    catch (_: IllegalArgumentException) {
        null
    }
