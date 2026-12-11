package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ComparisonsTest {

    @Test
    fun `at least passes the limit itself`() {
        assertEquals(Ok(18), atLeast(18, 18))
    }

    @Test
    fun `at least refuses one below the limit`() {
        assertEquals(Err(BelowMinimum(expected = 18, actual = 17)), atLeast(17, 18))
    }

    @Test
    fun `at least compares anything comparable`() {
        assertEquals(Err(BelowMinimum(expected = "b", actual = "a")), atLeast("a", "b"))
    }

    @Test
    fun `at most passes the limit itself`() {
        assertEquals(Ok(99), atMost(99, 99))
    }

    @Test
    fun `at most refuses one above the limit`() {
        assertEquals(Err(AboveMaximum(expected = 99, actual = 100)), atMost(100, 99))
    }

    @Test
    fun `between passes either end of the range`() {
        assertEquals(Ok(1), between(1, 1..10))
        assertEquals(Ok(10), between(10, 1..10))
    }

    @Test
    fun `between refuses one below the range`() {
        assertEquals(Err(OutOfRange(expected = 1..10, actual = 0)), between(0, 1..10))
    }

    @Test
    fun `between refuses one above the range`() {
        assertEquals(Err(OutOfRange(expected = 1..10, actual = 11)), between(11, 1..10))
    }

    @Test
    fun `between refuses NaN for a range of doubles`() {
        val result = between(Double.NaN, 0.0..1.0)

        assertEquals(Err(OutOfRange(expected = 0.0..1.0, actual = Double.NaN)), result)
    }

    @Test
    fun `between throws for an empty range`() {
        assertFailsWith<IllegalArgumentException> { between(5, 10..1) }
    }

    @Test
    fun `greater than passes one above the limit`() {
        assertEquals(Ok(1), greaterThan(1, 0))
    }

    @Test
    fun `greater than refuses the limit itself`() {
        assertEquals(Err(NotGreaterThan(expected = 0, actual = 0)), greaterThan(0, 0))
    }

    @Test
    fun `less than passes one below the limit`() {
        assertEquals(Ok(9), lessThan(9, 10))
    }

    @Test
    fun `less than refuses the limit itself`() {
        assertEquals(Err(NotLessThan(expected = 10, actual = 10)), lessThan(10, 10))
    }
}
