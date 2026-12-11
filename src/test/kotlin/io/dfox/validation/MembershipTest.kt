package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MembershipTest {

    private val countries = setOf("GB", "IE", "US")

    @Test
    fun `one of passes a value in the set`() {
        assertEquals(Ok("IE"), oneOf("IE", countries))
    }

    @Test
    fun `one of refuses a value not in the set`() {
        assertEquals(Err(NotOneOf(expected = countries, actual = "FR")), oneOf("FR", countries))
    }

    @Test
    fun `one of compares with equals so big decimals of different scale differ`() {
        val amounts = setOf(BigDecimal("1.00"))

        assertEquals(Err(NotOneOf(expected = amounts, actual = BigDecimal("1.0"))), oneOf(BigDecimal("1.0"), amounts))
    }

    @Test
    fun `one of throws for an empty set`() {
        assertFailsWith<IllegalArgumentException> { oneOf("GB", emptySet()) }
    }

    @Test
    fun `not one of passes a value not in the set`() {
        assertEquals(Ok("ada"), notOneOf("ada", setOf("admin", "root")))
    }

    @Test
    fun `not one of refuses a value in the set`() {
        val reserved = setOf("admin", "root")

        assertEquals(Err(Forbidden(expected = reserved, actual = "root")), notOneOf("root", reserved))
    }

    @Test
    fun `not one of throws for an empty set`() {
        assertFailsWith<IllegalArgumentException> { notOneOf("ada", emptySet()) }
    }
}
