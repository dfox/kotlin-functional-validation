package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals

class SignsTest {

    @Test
    fun `not negative passes zero and refuses minus one for ints and longs`() {
        assertEquals(Ok(0), notNegative(0))
        assertEquals(Err(Negative(-1)), notNegative(-1))
        assertEquals(Ok(0L), notNegative(0L))
        assertEquals(Err(Negative(-1L)), notNegative(-1L))
    }

    @Test
    fun `not negative passes zero and minus zero for doubles and floats`() {
        assertEquals(Ok(0.0), notNegative(0.0))
        assertEquals(Ok(-0.0), notNegative(-0.0))
        assertEquals(Ok(-0.0f), notNegative(-0.0f))
    }

    @Test
    fun `not negative refuses a small negative and NaN for doubles and floats`() {
        assertEquals(Err(Negative(-0.1)), notNegative(-0.1))
        assertEquals(Err(Negative(Double.NaN)), notNegative(Double.NaN))
        assertEquals(Err(Negative(-0.1f)), notNegative(-0.1f))
        assertEquals(Err(Negative(Float.NaN)), notNegative(Float.NaN))
    }

    @Test
    fun `positive passes one and refuses zero for ints and longs`() {
        assertEquals(Ok(1), positive(1))
        assertEquals(Err(NotPositive(0)), positive(0))
        assertEquals(Ok(1L), positive(1L))
        assertEquals(Err(NotPositive(0L)), positive(0L))
    }

    @Test
    fun `positive passes a small positive for doubles and floats`() {
        assertEquals(Ok(0.1), positive(0.1))
        assertEquals(Ok(0.1f), positive(0.1f))
    }

    @Test
    fun `positive refuses minus zero and NaN for doubles and floats`() {
        assertEquals(Err(NotPositive(-0.0)), positive(-0.0))
        assertEquals(Err(NotPositive(Double.NaN)), positive(Double.NaN))
        assertEquals(Err(NotPositive(-0.0f)), positive(-0.0f))
        assertEquals(Err(NotPositive(Float.NaN)), positive(Float.NaN))
    }
}
