package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimesTest {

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

    /** Noon on 11 December 2026 in UTC, as now for every time check */
    private val now = Instant.parse("2026-12-11T12:00:00Z")

    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    @Test
    fun `past passes an instant before now and refuses now itself`() {
        assertEquals(Ok(now.minusNanos(1)), past(now.minusNanos(1), clock))
        assertEquals(Err(NotPast(expected = now, actual = now)), past(now, clock))
    }

    @Test
    fun `past or present passes now itself and refuses an instant after now`() {
        assertEquals(Ok(now), pastOrPresent(now, clock))
        assertEquals(Err(NotPastOrPresent(expected = now, actual = now.plusNanos(1))), pastOrPresent(now.plusNanos(1), clock))
    }

    @Test
    fun `future passes an instant after now and refuses now itself`() {
        assertEquals(Ok(now.plusNanos(1)), future(now.plusNanos(1), clock))
        assertEquals(Err(NotFuture(expected = now, actual = now)), future(now, clock))
    }

    @Test
    fun `future or present passes now itself and refuses an instant before now`() {
        assertEquals(Ok(now), futureOrPresent(now, clock))
        assertEquals(Err(NotFutureOrPresent(expected = now, actual = now.minusNanos(1))), futureOrPresent(now.minusNanos(1), clock))
    }

    @Test
    fun `the time checks compare a date with today`() {
        val today = LocalDate.of(2026, 12, 11)

        assertEquals(Ok(today.minusDays(1)), past(today.minusDays(1), clock))
        assertEquals(Err(NotPast(expected = today, actual = today)), past(today, clock))
        assertEquals(Ok(today), pastOrPresent(today, clock))
        assertEquals(Ok(today.plusDays(1)), future(today.plusDays(1), clock))
        assertEquals(Err(NotFuture(expected = today, actual = today)), future(today, clock))
        assertEquals(Ok(today), futureOrPresent(today, clock))
    }

    @Test
    fun `the time checks take today from the clock's zone`() {
        val kiritimati = Clock.fixed(now, ZoneId.of("Pacific/Kiritimati"))
        val tomorrowInUtc = LocalDate.of(2026, 12, 12)

        assertEquals(Ok(tomorrowInUtc), pastOrPresent(tomorrowInUtc, kiritimati))
    }

    @Test
    fun `the time checks compare a local date and time with now`() {
        val noon = LocalDateTime.of(2026, 12, 11, 12, 0)

        assertEquals(Ok(noon.minusSeconds(1)), past(noon.minusSeconds(1), clock))
        assertEquals(Ok(noon), pastOrPresent(noon, clock))
        assertEquals(Ok(noon.plusSeconds(1)), future(noon.plusSeconds(1), clock))
        assertEquals(Err(NotFutureOrPresent(expected = noon, actual = noon.minusSeconds(1))), futureOrPresent(noon.minusSeconds(1), clock))
    }

    @Test
    fun `the time checks compare a time with an offset as an instant`() {
        val noonInParis = OffsetDateTime.of(2026, 12, 11, 13, 0, 0, 0, ZoneOffset.ofHours(1))

        assertEquals(Ok(noonInParis), pastOrPresent(noonInParis, clock))
        assertEquals(Ok(noonInParis), futureOrPresent(noonInParis, clock))
        assertEquals(Ok(noonInParis.minusSeconds(1)), past(noonInParis.minusSeconds(1), clock))
        assertEquals(Ok(noonInParis.plusSeconds(1)), future(noonInParis.plusSeconds(1), clock))
    }

    @Test
    fun `the time checks compare a time in a zone as an instant`() {
        val noonInTokyo = ZonedDateTime.of(2026, 12, 11, 21, 0, 0, 0, ZoneId.of("Asia/Tokyo"))

        assertEquals(Ok(noonInTokyo), pastOrPresent(noonInTokyo, clock))
        assertEquals(Ok(noonInTokyo), futureOrPresent(noonInTokyo, clock))
        assertEquals(Ok(noonInTokyo.minusSeconds(1)), past(noonInTokyo.minusSeconds(1), clock))
        assertEquals(Ok(noonInTokyo.plusSeconds(1)), future(noonInTokyo.plusSeconds(1), clock))
    }

    @Test
    fun `an error from a time in a zone holds now in the clock's zone`() {
        val noonInTokyo = ZonedDateTime.of(2026, 12, 11, 21, 0, 0, 0, ZoneId.of("Asia/Tokyo"))
        val noonInUtc = ZonedDateTime.of(2026, 12, 11, 12, 0, 0, 0, ZoneOffset.UTC)

        assertEquals(Err(NotPast(expected = noonInUtc, actual = noonInTokyo)), past(noonInTokyo, clock))
    }

    @Test
    fun `local date reads an ISO date`() {
        assertEquals(Ok(LocalDate.of(2026, 12, 11)), localDate("2026-12-11"))
    }

    @Test
    fun `local date refuses a day that doesn't exist`() {
        assertEquals(Err(InvalidDate("2026-02-31")), localDate("2026-02-31"))
    }

    @Test
    fun `local date reads February 29 only in a leap year`() {
        assertEquals(Ok(LocalDate.of(2028, 2, 29)), localDate("2028-02-29"))
        assertEquals(Err(InvalidDate("2026-02-29")), localDate("2026-02-29"))
    }

    @Test
    fun `local date refuses another format, a time and an empty string`() {
        assertEquals(Err(InvalidDate("11/12/2026")), localDate("11/12/2026"))
        assertEquals(Err(InvalidDate("2026-12-11T09:30")), localDate("2026-12-11T09:30"))
        assertEquals(Err(InvalidDate("")), localDate(""))
    }
}
