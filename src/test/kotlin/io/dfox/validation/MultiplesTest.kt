package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MultiplesTest {

    @Test
    fun `multiple of passes an int that is a multiple`() {
        assertEquals(Ok(12), multipleOf(12, 6))
    }

    @Test
    fun `multiple of refuses an int that is not a multiple`() {
        assertEquals(Err(NotMultipleOf(expected = 6, actual = 13)), multipleOf(13, 6))
    }

    @Test
    fun `multiple of passes a negative int that is a multiple`() {
        assertEquals(Ok(-12), multipleOf(-12, 6))
    }

    @Test
    fun `multiple of passes an int of zero`() {
        assertEquals(Ok(0), multipleOf(0, 6))
    }

    @Test
    fun `multiple of throws for an int divisor of zero`() {
        assertFailsWith<IllegalArgumentException> { multipleOf(12, 0) }
    }

    @Test
    fun `multiple of throws for a negative int divisor`() {
        assertFailsWith<IllegalArgumentException> { multipleOf(12, -6) }
    }

    @Test
    fun `multiple of passes a long that is a multiple`() {
        assertEquals(Ok(12_000_000_000L), multipleOf(12_000_000_000L, 6L))
    }

    @Test
    fun `multiple of refuses a long that is not a multiple`() {
        assertEquals(Err(NotMultipleOf(expected = 6L, actual = 12_000_000_001L)), multipleOf(12_000_000_001L, 6L))
    }

    @Test
    fun `multiple of throws for a long divisor of zero`() {
        assertFailsWith<IllegalArgumentException> { multipleOf(12L, 0L) }
    }
}
