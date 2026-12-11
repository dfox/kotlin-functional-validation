package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FloatingPointTest {

    @Test
    fun `at least passes a double at the limit and refuses one below`() {
        assertEquals(Ok(1.5), atLeast(1.5, 1.5))
        assertEquals(Err(BelowMinimum(expected = 1.5, actual = 1.4)), atLeast(1.4, 1.5))
    }

    @Test
    fun `at least refuses a double that is NaN`() {
        assertEquals(Err(BelowMinimum(expected = 0.0, actual = Double.NaN)), atLeast(Double.NaN, 0.0))
    }

    @Test
    fun `at least counts a double of minus zero as zero`() {
        assertEquals(Ok(-0.0), atLeast(-0.0, 0.0))
    }

    @Test
    fun `at least throws for a double limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { atLeast(1.0, Double.NaN) }
    }

    @Test
    fun `at least passes a float at the limit and refuses NaN`() {
        assertEquals(Ok(1.5f), atLeast(1.5f, 1.5f))
        assertEquals(Err(BelowMinimum(expected = 0.0f, actual = Float.NaN)), atLeast(Float.NaN, 0.0f))
    }

    @Test
    fun `at least throws for a float limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { atLeast(1.0f, Float.NaN) }
    }

    @Test
    fun `at most passes a double at the limit and refuses one above`() {
        assertEquals(Ok(1.5), atMost(1.5, 1.5))
        assertEquals(Err(AboveMaximum(expected = 1.5, actual = 1.6)), atMost(1.6, 1.5))
    }

    @Test
    fun `at most refuses a double that is NaN`() {
        assertEquals(Err(AboveMaximum(expected = 1.0, actual = Double.NaN)), atMost(Double.NaN, 1.0))
    }

    @Test
    fun `at most throws for a double limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { atMost(1.0, Double.NaN) }
    }

    @Test
    fun `at most passes a float at the limit and refuses NaN`() {
        assertEquals(Ok(1.5f), atMost(1.5f, 1.5f))
        assertEquals(Err(AboveMaximum(expected = 1.0f, actual = Float.NaN)), atMost(Float.NaN, 1.0f))
    }

    @Test
    fun `at most throws for a float limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { atMost(1.0f, Float.NaN) }
    }

    @Test
    fun `greater than refuses a double at the limit and NaN`() {
        assertEquals(Ok(0.1), greaterThan(0.1, 0.0))
        assertEquals(Err(NotGreaterThan(expected = 0.0, actual = 0.0)), greaterThan(0.0, 0.0))
        assertEquals(Err(NotGreaterThan(expected = 0.0, actual = Double.NaN)), greaterThan(Double.NaN, 0.0))
    }

    @Test
    fun `greater than throws for a double limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { greaterThan(1.0, Double.NaN) }
    }

    @Test
    fun `greater than refuses a float at the limit and NaN`() {
        assertEquals(Ok(0.1f), greaterThan(0.1f, 0.0f))
        assertEquals(Err(NotGreaterThan(expected = 0.0f, actual = Float.NaN)), greaterThan(Float.NaN, 0.0f))
    }

    @Test
    fun `greater than throws for a float limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { greaterThan(1.0f, Float.NaN) }
    }

    @Test
    fun `less than refuses a double at the limit and NaN`() {
        assertEquals(Ok(0.9), lessThan(0.9, 1.0))
        assertEquals(Err(NotLessThan(expected = 1.0, actual = 1.0)), lessThan(1.0, 1.0))
        assertEquals(Err(NotLessThan(expected = 1.0, actual = Double.NaN)), lessThan(Double.NaN, 1.0))
    }

    @Test
    fun `less than throws for a double limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { lessThan(1.0, Double.NaN) }
    }

    @Test
    fun `less than refuses a float at the limit and NaN`() {
        assertEquals(Ok(0.9f), lessThan(0.9f, 1.0f))
        assertEquals(Err(NotLessThan(expected = 1.0f, actual = Float.NaN)), lessThan(Float.NaN, 1.0f))
    }

    @Test
    fun `less than throws for a float limit that is NaN`() {
        assertFailsWith<IllegalArgumentException> { lessThan(1.0f, Float.NaN) }
    }
}
