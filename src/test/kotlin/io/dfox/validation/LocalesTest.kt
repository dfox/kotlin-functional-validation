package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.util.Currency
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalesTest {

    @Test
    fun `language tag reads a language and region`() {
        assertEquals(Ok(Locale.of("es", "MX")), languageTag("es-MX"))
    }

    @Test
    fun `language tag reads any case`() {
        assertEquals(Ok(Locale.of("en", "US")), languageTag("EN-us"))
    }

    @Test
    fun `language tag refuses a tag with a part it can't read`() {
        assertEquals(Err(InvalidLanguageTag("es-MX-!!")), languageTag("es-MX-!!"))
    }

    @Test
    fun `language tag refuses an underscore`() {
        assertEquals(Err(InvalidLanguageTag("en_US")), languageTag("en_US"))
    }

    @Test
    fun `language tag refuses an empty string`() {
        assertEquals(Err(InvalidLanguageTag("")), languageTag(""))
    }

    @Test
    fun `language tag reads und as the root locale`() {
        assertEquals(Ok(Locale.ROOT), languageTag("und"))
    }

    @Test
    fun `has language passes a locale with a language`() {
        assertEquals(Ok(Locale.ENGLISH), hasLanguage(Locale.ENGLISH))
    }

    @Test
    fun `has language refuses the root locale`() {
        assertEquals(Err(LanguageMissing(Locale.ROOT)), hasLanguage(Locale.ROOT))
    }

    @Test
    fun `currency reads an upper case code`() {
        assertEquals(Ok(Currency.getInstance("USD")), currency("USD"))
    }

    @Test
    fun `currency refuses a lower case code`() {
        assertEquals(Err(UnknownCurrency("usd")), currency("usd"))
    }

    @Test
    fun `currency refuses a code that isn't a currency and an empty string`() {
        assertEquals(Err(UnknownCurrency("ABC")), currency("ABC"))
        assertEquals(Err(UnknownCurrency("")), currency(""))
    }
}
