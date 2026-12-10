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
}
