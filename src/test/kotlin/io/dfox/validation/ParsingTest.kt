package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ParsingTest {

    @Test
    fun `int reads digits with or without a minus`() {
        assertEquals(Ok(42), int("42"))
        assertEquals(Ok(-7), int("-7"))
        assertEquals(Ok(7), int("007"))
    }

    @Test
    fun `int reads the largest and smallest ints`() {
        assertEquals(Ok(Int.MAX_VALUE), int("2147483647"))
        assertEquals(Ok(Int.MIN_VALUE), int("-2147483648"))
    }

    @Test
    fun `int refuses one past the largest int`() {
        assertEquals(Err(InvalidInteger("2147483648")), int("2147483648"))
    }

    @Test
    fun `int refuses an empty string`() {
        assertEquals(Err(InvalidInteger("")), int(""))
    }

    @Test
    fun `int refuses a plus and spaces`() {
        assertEquals(Err(InvalidInteger("+5")), int("+5"))
        assertEquals(Err(InvalidInteger(" 5")), int(" 5"))
        assertEquals(Err(InvalidInteger("5 ")), int("5 "))
    }

    @Test
    fun `int refuses digits from other scripts`() {
        assertEquals(Err(InvalidInteger("١٢٣")), int("١٢٣"))
    }

    @Test
    fun `int refuses a decimal and a lone minus`() {
        assertEquals(Err(InvalidInteger("1.5")), int("1.5"))
        assertEquals(Err(InvalidInteger("-")), int("-"))
    }

    @Test
    fun `long reads past the largest int`() {
        assertEquals(Ok(2147483648L), long("2147483648"))
    }

    @Test
    fun `long refuses one past the largest long`() {
        assertEquals(Err(InvalidInteger("9223372036854775808")), long("9223372036854775808"))
    }

    @Test
    fun `long refuses a plus`() {
        assertEquals(Err(InvalidInteger("+5")), long("+5"))
    }

    @Test
    fun `uuid reads the form with dashes`() {
        val result = uuid("550e8400-e29b-41d4-a716-446655440000")

        assertEquals(Ok(Uuid.parse("550e8400-e29b-41d4-a716-446655440000")), result)
    }

    @Test
    fun `uuid reads upper case and version 7`() {
        val result = uuid("0193B5A0-8C4F-7D2E-9A1B-3C4D5E6F7A8B")

        assertEquals(Ok(Uuid.parse("0193b5a0-8c4f-7d2e-9a1b-3c4d5e6f7a8b")), result)
    }

    @Test
    fun `uuid refuses the digits without dashes`() {
        val digits = "550e8400e29b41d4a716446655440000"

        assertEquals(Err(InvalidUuid(digits)), uuid(digits))
    }

    @Test
    fun `uuid refuses an empty string and one character short`() {
        assertEquals(Err(InvalidUuid("")), uuid(""))
        assertEquals(Err(InvalidUuid("550e8400-e29b-41d4-a716-44665544000")), uuid("550e8400-e29b-41d4-a716-44665544000"))
    }

    private enum class Status { ACTIVE, SUSPENDED }

    @Test
    fun `enum value reads the exact name of an entry`() {
        assertEquals(Ok(Status.SUSPENDED), enumValue<Status>("SUSPENDED"))
    }

    @Test
    fun `enum value refuses another case and lists every name`() {
        assertEquals(Err(UnknownEnumValue(listOf("ACTIVE", "SUSPENDED"), "active")), enumValue<Status>("active"))
    }

    @Test
    fun `enum value refuses an empty string`() {
        assertEquals(Err(UnknownEnumValue(listOf("ACTIVE", "SUSPENDED"), "")), enumValue<Status>(""))
    }
}
