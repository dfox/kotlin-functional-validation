package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StringsTest {

    @Test
    fun `required passes text with the whitespace at either end removed`() {
        assertEquals(Ok("ada lovelace"), required("  ada lovelace\t\n"))
    }

    @Test
    fun `required refuses an empty string`() {
        assertEquals(Err(Required), required(""))
    }

    @Test
    fun `required refuses only whitespace`() {
        assertEquals(Err(Required), required(" \t\n "))
    }

    @Test
    fun `required refuses only non-breaking spaces`() {
        assertEquals(Err(Required), required("  "))
    }

    @Test
    fun `max length passes a string of exactly the limit`() {
        assertEquals(Ok("ada"), maxLength("ada", 3))
    }

    @Test
    fun `max length refuses a string one longer than the limit`() {
        assertEquals(Err(MaxLengthExceeded(expected = 3, actual = 4)), maxLength("adam", 3))
    }

    @Test
    fun `max length counts an emoji as one`() {
        assertEquals(Ok("hi😀"), maxLength("hi😀", 3))
    }

    @Test
    fun `max length counts a letter and a separate accent as two`() {
        assertEquals(Err(MaxLengthExceeded(expected = 1, actual = 2)), maxLength("é", 1))
    }

    @Test
    fun `max length counts surrogates in the wrong order as one each`() {
        assertEquals(Err(MaxLengthExceeded(expected = 1, actual = 2)), maxLength("\uDE00\uD83D", 1))
    }

    @Test
    fun `max length counts code points as Java does`() {
        val strings = listOf("", "a", "😀", "\uD83D", "\uDE00", "\uDE00\uD83D", "a😀\uD83Db\uDE00", "\uD83D😀")

        strings.forEach { string ->
            val java = string.codePointCount(0, string.length)
            val expected = if (java == 0) Ok(string) else Err(MaxLengthExceeded(expected = 0, actual = java))
            assertEquals(expected, maxLength(string, 0), "for ${string.map { it.code.toString(16) }}")
        }
    }

    @Test
    fun `max length passes an empty string for a limit of zero`() {
        assertEquals(Ok(""), maxLength("", 0))
    }

    @Test
    fun `max length throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { maxLength("ada", -1) }
    }

    @Test
    fun `min length passes a string of exactly the limit`() {
        assertEquals(Ok("ada"), minLength("ada", 3))
    }

    @Test
    fun `min length refuses a string one shorter than the limit`() {
        assertEquals(Err(MinLengthNotMet(expected = 3, actual = 2)), minLength("ad", 3))
    }

    @Test
    fun `min length counts an emoji as one`() {
        assertEquals(Err(MinLengthNotMet(expected = 2, actual = 1)), minLength("😀", 2))
    }

    @Test
    fun `min length throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { minLength("ada", -1) }
    }

    @Test
    fun `length passes a string at either end of the range`() {
        assertEquals(Ok("ab"), length("ab", 2..4))
        assertEquals(Ok("abcd"), length("abcd", 2..4))
    }

    @Test
    fun `length refuses a string shorter than the range`() {
        assertEquals(Err(LengthOutOfRange(expected = 2..4, actual = 1)), length("a", 2..4))
    }

    @Test
    fun `length refuses a string longer than the range`() {
        assertEquals(Err(LengthOutOfRange(expected = 2..4, actual = 5)), length("abcde", 2..4))
    }

    @Test
    fun `length counts an emoji as one`() {
        assertEquals(Ok("😀😀"), length("😀😀", 1..2))
    }

    @Test
    fun `length throws for an empty range`() {
        assertFailsWith<IllegalArgumentException> { length("ada", 4..2) }
    }

    @Test
    fun `length throws for a range starting below zero`() {
        assertFailsWith<IllegalArgumentException> { length("ada", -1..2) }
    }

    @Test
    fun `matches passes a string the whole pattern matches`() {
        assertEquals(Ok("abc"), matches("abc", Regex("[a-z]+")))
    }

    @Test
    fun `matches refuses a string the pattern matches only part of`() {
        assertEquals(Err(PatternMismatch(expected = "[a-z]+", actual = "abc1")), matches("abc1", Regex("[a-z]+")))
    }

    @Test
    fun `starts with passes a string that starts with the prefix`() {
        assertEquals(Ok("+44 20 7946 0958"), startsWith("+44 20 7946 0958", "+"))
    }

    @Test
    fun `starts with refuses a string that has the prefix only later`() {
        assertEquals(Err(PrefixMissing(expected = "+", actual = "020 +7946")), startsWith("020 +7946", "+"))
    }

    @Test
    fun `starts with minds case by default`() {
        assertEquals(Err(PrefixMissing(expected = "SKU-", actual = "sku-12")), startsWith("sku-12", "SKU-"))
    }

    @Test
    fun `starts with ignores case when asked`() {
        assertEquals(Ok("sku-12"), startsWith("sku-12", "SKU-", ignoreCase = true))
    }

    @Test
    fun `starts with throws for an empty prefix`() {
        assertFailsWith<IllegalArgumentException> { startsWith("ada", "") }
    }

    @Test
    fun `ends with passes a string that ends with the suffix`() {
        assertEquals(Ok("report.pdf"), endsWith("report.pdf", ".pdf"))
    }

    @Test
    fun `ends with refuses a string that has the suffix only earlier`() {
        assertEquals(Err(SuffixMissing(expected = ".pdf", actual = "report.pdf.exe")), endsWith("report.pdf.exe", ".pdf"))
    }

    @Test
    fun `ends with minds case by default`() {
        assertEquals(Err(SuffixMissing(expected = ".pdf", actual = "REPORT.PDF")), endsWith("REPORT.PDF", ".pdf"))
    }

    @Test
    fun `ends with ignores case when asked`() {
        assertEquals(Ok("REPORT.PDF"), endsWith("REPORT.PDF", ".pdf", ignoreCase = true))
    }

    @Test
    fun `ends with throws for an empty suffix`() {
        assertFailsWith<IllegalArgumentException> { endsWith("ada", "") }
    }

    @Test
    fun `contains passes a string with the substring in the middle`() {
        assertEquals(Ok("ada lovelace"), contains("ada lovelace", " "))
    }

    @Test
    fun `contains refuses a string without the substring`() {
        assertEquals(Err(SubstringMissing(expected = " ", actual = "ada")), contains("ada", " "))
    }

    @Test
    fun `contains minds case by default`() {
        assertEquals(Err(SubstringMissing(expected = "Love", actual = "ada lovelace")), contains("ada lovelace", "Love"))
    }

    @Test
    fun `contains ignores case when asked`() {
        assertEquals(Ok("ada lovelace"), contains("ada lovelace", "Love", ignoreCase = true))
    }

    @Test
    fun `contains throws for an empty substring`() {
        assertFailsWith<IllegalArgumentException> { contains("ada", "") }
    }
}
