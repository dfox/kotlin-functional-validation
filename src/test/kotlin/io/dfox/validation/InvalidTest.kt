package io.dfox.validation

import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `is made from one error`() {
        assertEquals(Invalid(Odd(1)), Invalid.of(Odd(1)))
    }

    @Test
    fun `is made from an invalid as it is`() {
        assertEquals(Invalid(Odd(1), Odd(3)), Invalid.of(Invalid(Odd(1), Odd(3))))
    }

    @Test
    fun `joins another after its own errors`() {
        assertEquals(Invalid(Odd(1), Odd(3), Odd(5)), Invalid(Odd(1)) + Invalid(Odd(3), Odd(5)))
    }

    @Test
    fun `changes each error in order`() {
        assertEquals(Invalid(Odd(3), Odd(5)), Invalid(Odd(1), Odd(3)).map { error -> Odd((error as Odd).actual + 2) })
    }
}
