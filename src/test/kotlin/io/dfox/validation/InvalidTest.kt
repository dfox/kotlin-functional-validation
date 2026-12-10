package io.dfox.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InvalidTest {

    /** An error of the test's own, as a user would add one */
    private data class Odd(val actual: Int) : ValidationError

    @Test
    fun `holds every error it is made with in order`() {
        assertEquals(listOf(Odd(1), Odd(3), Odd(5)), Invalid(Odd(1), Odd(3), Odd(5)).errors)
    }

    @Test
    fun `holds one error on its own`() {
        assertEquals(listOf(Odd(1)), Invalid(Odd(1)).errors)
    }

    @Test
    fun `is made from a list of errors`() {
        assertEquals(Invalid(Odd(1), Odd(3)), Invalid.of(listOf(Odd(1), Odd(3))))
    }

    @Test
    fun `is not made from an empty list`() {
        assertNull(Invalid.of(emptyList()))
    }

    @Test
    fun `keeps its errors when the list it was made from changes`() {
        val errors = mutableListOf<ValidationError>(Odd(1))
        val invalid = Invalid.of(errors)

        errors.add(Odd(3))

        assertEquals(listOf(Odd(1)), invalid?.errors)
    }
}
