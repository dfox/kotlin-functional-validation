package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorIf
import com.github.michaelbull.result.toResultOr
import java.util.Currency
import java.util.IllformedLocaleException
import java.util.Locale

/**
 * A string wasn't a well-formed language tag.
 *
 * @property actual the string as it was given
 */
public data class InvalidLanguageTag(
    val actual: String
) : ValidationError

/**
 * Reads a BCP 47 language tag, such as `es-MX`, into a [Locale]. It's strict where
 * [Locale.forLanguageTag] isn't: that quietly drops what it can't read, turning `es-MX-!!` into
 * `es-MX`, where this refuses the whole tag. Case doesn't matter, so `EN-us` reads as `en-US`, but
 * the parts must be split with `-`, so `en_US` is refused. A tag with no language, such as `und`, is
 * well formed, so chain [hasLanguage] where one is needed.
 *
 * @param string the text to read
 * @return the locale [string] names, or [InvalidLanguageTag] if it isn't well formed
 */
public fun languageTag(string: String): Result<Locale, InvalidLanguageTag> =
    try {
        Ok(Locale.Builder().setLanguageTag(string).build())
    }
    catch (_: IllformedLocaleException) {
        Err(InvalidLanguageTag(string))
    }

/**
 * A locale had no language.
 *
 * @property actual the locale
 */
public data class LanguageMissing(
    val actual: Locale
) : ValidationError

/**
 * Checks that a locale has a language. [Locale.ROOT], which the tag `und` reads as, has none.
 *
 * @param locale the locale to check
 * @return [locale] unchanged, or [LanguageMissing] if it has no language
 */
public fun hasLanguage(locale: Locale): Result<Locale, LanguageMissing> =
    Ok(locale).toErrorIf({ it.language.isEmpty() }) { LanguageMissing(locale) }

/**
 * A string wasn't the code of a currency.
 *
 * @property actual the string as it was given
 */
public data class UnknownCurrency(
    val actual: String
) : ValidationError

// The JDK's currency data changes with its version, so a currency added or withdrawn shows up when
// the JDK is upgraded.
private val CURRENCIES: Map<String, Currency> by lazy {
    Currency.getAvailableCurrencies().associateBy { currency -> currency.currencyCode }
}

/**
 * Reads an ISO 4217 currency code, such as `USD`, into a [Currency]. The code must be in upper case,
 * as ISO writes it, so `usd` is refused. The currencies known are those of the JDK running it.
 *
 * @param string the text to read
 * @return the currency [string] is the code of, or [UnknownCurrency] if it isn't the code of one
 */
public fun currency(string: String): Result<Currency, UnknownCurrency> =
    CURRENCIES[string].toResultOr { UnknownCurrency(string) }
