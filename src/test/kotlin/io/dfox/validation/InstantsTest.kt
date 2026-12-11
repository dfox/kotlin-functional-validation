package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class InstantsTest {

    @Test
    fun `instant reads a time in UTC`() {
        assertEquals(Ok(LocalDateTime.of(2026, 12, 11, 9, 30).toInstant(ZoneOffset.UTC)), instant("2026-12-11T09:30:00Z"))
    }

    @Test
    fun `instant reads a time with an offset`() {
        assertEquals(Ok(Instant.parse("2026-12-11T07:30:00Z")), instant("2026-12-11T09:30:00+02:00"))
    }

    @Test
    fun `instant refuses a time without an offset`() {
        assertEquals(Err(InvalidInstant("2026-12-11T09:30:00")), instant("2026-12-11T09:30:00"))
    }

    @Test
    fun `instant refuses a date that doesn't exist`() {
        assertEquals(Err(InvalidInstant("2026-02-31T00:00:00Z")), instant("2026-02-31T00:00:00Z"))
    }

    @Test
    fun `instant refuses an empty string`() {
        assertEquals(Err(InvalidInstant("")), instant(""))
    }
}
