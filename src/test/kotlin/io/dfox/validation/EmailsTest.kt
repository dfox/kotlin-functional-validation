package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.map
import com.github.michaelbull.result.unwrap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EmailsTest {

    private fun refused(string: String) = assertEquals(Err(InvalidEmail(string)), email(string))

    private fun passed(string: String) = assertEquals(Ok(string), email(string).map(Email::value))

    @Test
    fun `email passes a plain address`() {
        passed("ada@example.com")
    }

    @Test
    fun `email passes the symbols allowed before the at and dots between words`() {
        passed("ada.lovelace+news_1@example.com")
        passed("!#$%&'*/=?^`{|}~-@example.com")
    }

    @Test
    fun `email passes a domain without a dot`() {
        passed("ada@localhost")
    }

    @Test
    fun `email passes an international domain`() {
        passed("ada@bücher.de")
    }

    @Test
    fun `email passes any case and hyphens inside a label`() {
        passed("Ada@Mail-Server.Example.COM")
    }

    @Test
    fun `email refuses a string without an at`() {
        refused("ada.example.com")
    }

    @Test
    fun `email refuses nothing before the at`() {
        refused("@example.com")
    }

    @Test
    fun `email refuses nothing after the at`() {
        refused("ada@")
    }

    @Test
    fun `email refuses an empty string`() {
        refused("")
    }

    @Test
    fun `email refuses two ats`() {
        refused("ada@lovelace@example.com")
    }

    @Test
    fun `email refuses a dot at either end of the part before the at and two dots together`() {
        refused(".ada@example.com")
        refused("ada.@example.com")
        refused("ada..lovelace@example.com")
    }

    @Test
    fun `email refuses a quoted part and spaces`() {
        refused("\"ada lovelace\"@example.com")
        refused(" ada@example.com")
        refused("ada@example.com ")
    }

    @Test
    fun `email refuses a label that starts or ends with a hyphen`() {
        refused("ada@-example.com")
        refused("ada@example-.com")
    }

    @Test
    fun `email refuses an empty label and a trailing dot`() {
        refused("ada@example..com")
        refused("ada@example.com.")
    }

    @Test
    fun `email refuses an IP address in brackets`() {
        refused("ada@[192.168.0.1]")
    }

    @Test
    fun `email passes a part before the at of exactly 64 and refuses 65`() {
        passed("a".repeat(64) + "@example.com")
        refused("a".repeat(65) + "@example.com")
    }

    @Test
    fun `email passes a label of exactly 63 and refuses 64`() {
        passed("ada@" + "a".repeat(63) + ".com")
        refused("ada@" + "a".repeat(64) + ".com")
    }

    @Test
    fun `email passes an address of exactly 254 and refuses 255`() {
        val domain = listOf("a".repeat(63), "b".repeat(63), "c".repeat(63), "d".repeat(58)).joinToString(".")

        assertEquals(254, "ada@$domain".length)
        passed("ada@$domain")
        refused("adam@$domain")
    }

    @Test
    fun `email counts an international domain in its ASCII form`() {
        val ascii = "xn--bcher-kva"
        val rest = listOf("a".repeat(63), "b".repeat(63), "c".repeat(63), "d".repeat(41)).joinToString(".")
        val fits = "ada@bücher.$rest.de"

        assertEquals(254, "ada@$ascii.$rest.de".length)
        passed(fits)
        refused("adam@bücher.$rest.de")
    }

    @Test
    fun `email gives equal addresses for the same text and different ones for a different case`() {
        assertEquals(email("ada@example.com"), email("ada@example.com"))
        assertNotEquals(email("ada@example.com"), email("Ada@example.com"))
    }

    @Test
    fun `an email address prints as the address`() {
        assertEquals("ada@example.com", email("ada@example.com").unwrap().toString())
    }
}
