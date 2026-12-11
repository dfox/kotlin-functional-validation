package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecimalsTest {

    @Test
    fun `not negative passes zero and refuses below it for big numbers`() {
        assertEquals(Ok(BigDecimal("0.00")), notNegative(BigDecimal("0.00")))
        assertEquals(Err(Negative(BigDecimal("-0.01"))), notNegative(BigDecimal("-0.01")))
        assertEquals(Ok(BigInteger.ZERO), notNegative(BigInteger.ZERO))
        assertEquals(Err(Negative(BigInteger.ONE.negate())), notNegative(BigInteger.ONE.negate()))
    }

    @Test
    fun `positive passes above zero and refuses zero for big numbers`() {
        assertEquals(Ok(BigDecimal("0.01")), positive(BigDecimal("0.01")))
        assertEquals(Err(NotPositive(BigDecimal("0.00"))), positive(BigDecimal("0.00")))
        assertEquals(Ok(BigInteger.ONE), positive(BigInteger.ONE))
        assertEquals(Err(NotPositive(BigInteger.ZERO)), positive(BigInteger.ZERO))
    }

    @Test
    fun `max decimal places passes exactly the limit`() {
        assertEquals(Ok(BigDecimal("19.99")), maxDecimalPlaces(BigDecimal("19.99"), 2))
    }

    @Test
    fun `max decimal places refuses one place too many`() {
        assertEquals(Err(MaxDecimalPlacesExceeded(expected = 2, actual = 3)), maxDecimalPlaces(BigDecimal("19.999"), 2))
    }

    @Test
    fun `max decimal places does not count trailing zeros`() {
        assertEquals(Ok(BigDecimal("19.990")), maxDecimalPlaces(BigDecimal("19.990"), 2))
    }

    @Test
    fun `max decimal places passes a number with an exponent and no places`() {
        assertEquals(Ok(BigDecimal("1E+3")), maxDecimalPlaces(BigDecimal("1E+3"), 0))
    }

    @Test
    fun `max decimal places throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { maxDecimalPlaces(BigDecimal.ONE, -1) }
    }

    @Test
    fun `max whole digits passes exactly the limit`() {
        assertEquals(Ok(BigDecimal("999.5")), maxWholeDigits(BigDecimal("999.5"), 3))
    }

    @Test
    fun `max whole digits refuses one digit too many`() {
        assertEquals(Err(MaxWholeDigitsExceeded(expected = 3, actual = 4)), maxWholeDigits(BigDecimal("1000"), 3))
    }

    @Test
    fun `max whole digits counts an exponent`() {
        assertEquals(Err(MaxWholeDigitsExceeded(expected = 3, actual = 4)), maxWholeDigits(BigDecimal("1E+3"), 3))
    }

    @Test
    fun `max whole digits refuses a huge exponent without making it exact`() {
        val huge = BigDecimal("1E+1000000000")

        assertEquals(Err(MaxWholeDigitsExceeded(expected = 30, actual = 1_000_000_001)), maxWholeDigits(huge, 30))
    }

    @Test
    fun `max whole digits passes a number below one`() {
        assertEquals(Ok(BigDecimal("0.001")), maxWholeDigits(BigDecimal("0.001"), 0))
    }

    @Test
    fun `max whole digits throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { maxWholeDigits(BigDecimal.ONE, -1) }
    }

    @Test
    fun `decimal reads a number and keeps its places`() {
        assertEquals(Ok(BigDecimal("19.90")), decimal("19.90"))
        assertEquals(Ok(BigDecimal("-3")), decimal("-3"))
    }

    @Test
    fun `decimal refuses an exponent`() {
        assertEquals(Err(InvalidDecimal("1E+1000000000")), decimal("1E+1000000000"))
    }

    @Test
    fun `decimal refuses a point without digits on both sides`() {
        assertEquals(Err(InvalidDecimal(".5")), decimal(".5"))
        assertEquals(Err(InvalidDecimal("5.")), decimal("5."))
    }

    @Test
    fun `decimal refuses a plus, a comma and spaces`() {
        assertEquals(Err(InvalidDecimal("+1")), decimal("+1"))
        assertEquals(Err(InvalidDecimal("1,000")), decimal("1,000"))
        assertEquals(Err(InvalidDecimal(" 1")), decimal(" 1"))
    }

    @Test
    fun `decimal refuses an empty string`() {
        assertEquals(Err(InvalidDecimal("")), decimal(""))
    }

    @Test
    fun `negative passes below zero and refuses zero for big numbers`() {
        assertEquals(Ok(BigDecimal("-0.01")), negative(BigDecimal("-0.01")))
        assertEquals(Err(NotNegative(BigDecimal("0.00"))), negative(BigDecimal("0.00")))
        assertEquals(Ok(BigInteger.ONE.negate()), negative(BigInteger.ONE.negate()))
        assertEquals(Err(NotNegative(BigInteger.ZERO)), negative(BigInteger.ZERO))
    }

    @Test
    fun `not positive passes zero and refuses above it for big numbers`() {
        assertEquals(Ok(BigDecimal("0.00")), notPositive(BigDecimal("0.00")))
        assertEquals(Err(Positive(BigDecimal("0.01"))), notPositive(BigDecimal("0.01")))
        assertEquals(Ok(BigInteger.ZERO), notPositive(BigInteger.ZERO))
        assertEquals(Err(Positive(BigInteger.ONE)), notPositive(BigInteger.ONE))
    }

    @Test
    fun `multiple of passes a big decimal that is a multiple`() {
        assertEquals(Ok(BigDecimal("19.95")), multipleOf(BigDecimal("19.95"), BigDecimal("0.05")))
    }

    @Test
    fun `multiple of refuses a big decimal that is not a multiple`() {
        assertEquals(
            Err(NotMultipleOf(expected = BigDecimal("0.05"), actual = BigDecimal("19.99"))),
            multipleOf(BigDecimal("19.99"), BigDecimal("0.05"))
        )
    }

    @Test
    fun `multiple of compares big decimals by value whatever their scale`() {
        assertEquals(Ok(BigDecimal("0.50")), multipleOf(BigDecimal("0.50"), BigDecimal("0.5")))
    }

    @Test
    fun `multiple of refuses a big decimal with more places than the divisor`() {
        assertEquals(
            Err(NotMultipleOf(expected = BigDecimal("0.25"), actual = BigDecimal("0.125"))),
            multipleOf(BigDecimal("0.125"), BigDecimal("0.25"))
        )
    }

    @Test
    fun `multiple of passes a big decimal with fewer places than the divisor`() {
        assertEquals(Ok(BigDecimal("1.5")), multipleOf(BigDecimal("1.5"), BigDecimal("0.25")))
    }

    @Test
    fun `multiple of handles a divisor with trailing zeros`() {
        assertEquals(Ok(BigDecimal("300")), multipleOf(BigDecimal("300"), BigDecimal("100")))
        assertEquals(
            Err(NotMultipleOf(expected = BigDecimal("100"), actual = BigDecimal("50"))),
            multipleOf(BigDecimal("50"), BigDecimal("100"))
        )
    }

    @Test
    fun `multiple of passes a big decimal of zero`() {
        assertEquals(Ok(BigDecimal("0.000")), multipleOf(BigDecimal("0.000"), BigDecimal("100")))
    }

    @Test
    fun `multiple of passes a negative big decimal that is a multiple`() {
        assertEquals(Ok(BigDecimal("-0.15")), multipleOf(BigDecimal("-0.15"), BigDecimal("0.05")))
    }

    @Test
    fun `multiple of is quick for a big decimal with a huge exponent`() {
        assertEquals(Ok(BigDecimal("1E+1000000000")), multipleOf(BigDecimal("1E+1000000000"), BigDecimal("0.01")))
        assertEquals(
            Err(NotMultipleOf(expected = BigDecimal("3"), actual = BigDecimal("1E+1000000000"))),
            multipleOf(BigDecimal("1E+1000000000"), BigDecimal("3"))
        )
    }

    @Test
    fun `multiple of throws for a big decimal divisor of zero`() {
        assertFailsWith<IllegalArgumentException> { multipleOf(BigDecimal.ONE, BigDecimal("0.00")) }
    }

    @Test
    fun `multiple of passes a big integer that is a multiple and refuses one that is not`() {
        assertEquals(Ok(BigInteger("-12")), multipleOf(BigInteger("-12"), BigInteger("6")))
        assertEquals(
            Err(NotMultipleOf(expected = BigInteger("6"), actual = BigInteger("13"))),
            multipleOf(BigInteger("13"), BigInteger("6"))
        )
    }

    @Test
    fun `multiple of throws for a big integer divisor of zero`() {
        assertFailsWith<IllegalArgumentException> { multipleOf(BigInteger.ONE, BigInteger.ZERO) }
    }
}
