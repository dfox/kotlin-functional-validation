package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getError
import com.github.michaelbull.result.map
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CollectionsTest {

    /** A line on an order, to check by its product */
    private data class Line(val product: String, val quantity: Int)

    @Test
    fun `not empty passes a list with one element and keeps its type`() {
        val result: Result<List<String>, Empty> = notEmpty(listOf("lamp"))

        assertEquals(Ok(listOf("lamp")), result)
    }

    @Test
    fun `not empty refuses an empty list`() {
        assertEquals(Err(Empty), notEmpty(emptyList<String>()))
    }

    @Test
    fun `not empty passes a map with one entry and refuses an empty one`() {
        assertEquals(Ok(mapOf("a" to 1)), notEmpty(mapOf("a" to 1)))
        assertEquals(Err(Empty), notEmpty(emptyMap<String, Int>()))
    }

    @Test
    fun `max size passes exactly the limit`() {
        assertEquals(Ok(listOf(1, 2)), maxSize(listOf(1, 2), 2))
    }

    @Test
    fun `max size refuses one element too many`() {
        assertEquals(Err(MaxSizeExceeded(expected = 2, actual = 3)), maxSize(listOf(1, 2, 3), 2))
    }

    @Test
    fun `max size passes a map at the limit and refuses one over`() {
        assertEquals(Ok(mapOf("a" to 1)), maxSize(mapOf("a" to 1), 1))
        assertEquals(Err(MaxSizeExceeded(expected = 1, actual = 2)), maxSize(mapOf("a" to 1, "b" to 2), 1))
    }

    @Test
    fun `max size throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { maxSize(listOf(1), -1) }
    }

    @Test
    fun `min size passes exactly the limit`() {
        assertEquals(Ok(setOf(1, 2)), minSize(setOf(1, 2), 2))
    }

    @Test
    fun `min size refuses one element too few`() {
        assertEquals(Err(MinSizeNotMet(expected = 2, actual = 1)), minSize(listOf(1), 2))
    }

    @Test
    fun `min size passes a map at the limit and refuses one under`() {
        assertEquals(Ok(mapOf("a" to 1)), minSize(mapOf("a" to 1), 1))
        assertEquals(Err(MinSizeNotMet(expected = 1, actual = 0)), minSize(emptyMap<String, Int>(), 1))
    }

    @Test
    fun `min size throws for a negative limit`() {
        assertFailsWith<IllegalArgumentException> { minSize(listOf(1), -1) }
    }

    @Test
    fun `size passes either end of the range`() {
        assertEquals(Ok(listOf(1)), size(listOf(1), 1..3))
        assertEquals(Ok(listOf(1, 2, 3)), size(listOf(1, 2, 3), 1..3))
    }

    @Test
    fun `size refuses one below and one above the range`() {
        assertEquals(Err(SizeOutOfRange(expected = 1..3, actual = 0)), size(emptyList<Int>(), 1..3))
        assertEquals(Err(SizeOutOfRange(expected = 1..3, actual = 4)), size(listOf(1, 2, 3, 4), 1..3))
    }

    @Test
    fun `size passes a map in the range and refuses one outside it`() {
        assertEquals(Ok(mapOf("a" to 1)), size(mapOf("a" to 1), 1..2))
        assertEquals(Err(SizeOutOfRange(expected = 1..2, actual = 0)), size(emptyMap<String, Int>(), 1..2))
    }

    @Test
    fun `size throws for an empty range`() {
        assertFailsWith<IllegalArgumentException> { size(listOf(1), 3..1) }
    }

    @Test
    fun `size throws for a range starting below zero`() {
        assertFailsWith<IllegalArgumentException> { size(listOf(1), -1..1) }
    }

    @Test
    fun `contains key passes a map with the key`() {
        assertEquals(Ok(mapOf("en" to "Lamp")), containsKey(mapOf("en" to "Lamp"), "en"))
    }

    @Test
    fun `contains key refuses a map without the key`() {
        assertEquals(Err(KeyMissing("en")), containsKey(mapOf("fr" to "Lampe"), "en"))
    }

    @Test
    fun `distinct passes a list with no repeats`() {
        assertEquals(Ok(listOf(1, 2, 3)), distinct(listOf(1, 2, 3)))
    }

    @Test
    fun `distinct lists each repeated element once in the order it first appeared`() {
        assertEquals(Err(Duplicated(listOf(2, 1))), distinct(listOf(2, 1, 2, 3, 1, 2)))
    }

    @Test
    fun `distinct compares with equals so big decimals of different scale differ`() {
        val amounts = listOf(BigDecimal("1.0"), BigDecimal("1.00"))

        assertEquals(Ok(amounts), distinct(amounts))
    }

    @Test
    fun `distinct by passes elements whose keys differ`() {
        val lines = listOf(Line("lamp", 1), Line("desk", 1))

        assertEquals(Ok(lines), distinctBy(lines) { line -> line.product })
    }

    @Test
    fun `distinct by lists each repeated key`() {
        val lines = listOf(Line("lamp", 1), Line("desk", 1), Line("lamp", 2))

        assertEquals(Err(Duplicated(listOf("lamp"))), distinctBy(lines) { line -> line.product })
    }

    @Test
    fun `each passes back every checked value in order`() {
        assertEquals(Ok(listOf("lamp", "desk")), each(listOf(" lamp", "desk ")) { name -> required(name) })
    }

    @Test
    fun `each passes an empty list`() {
        assertEquals(Ok(emptyList()), each(emptyList<String>()) { name -> required(name) })
    }

    @Test
    fun `each tags every error with its index`() {
        val result = each(listOf("", "lamp", " ")) { name -> required(name) }

        assertEquals(Err(Invalid(FieldInvalid("0", Required), FieldInvalid("2", Required))), result)
    }

    @Test
    fun `each gives an error inside an element a path through its index`() {
        val lines = listOf(Line("lamp", 1), Line("desk", 0))

        val result = each(lines) { line -> Line::quantity.field(positive(line.quantity)) }

        assertEquals(
            listOf(ErrorAt(listOf("1", "quantity"), NotPositive(0))),
            result.getError()?.flatten()
        )
    }

    @Test
    fun `each value passes back a map of the same keys in order`() {
        val names = mapOf("en" to " Lamp", "fr" to "Lampe ")

        val result = eachValue(names) { name -> required(name) }

        assertEquals(Ok(listOf("en" to "Lamp", "fr" to "Lampe")), result.map { it.toList() })
    }

    @Test
    fun `each value tags every error with its key`() {
        val names = mapOf("en" to "", "fr" to "Lampe", "de" to " ")

        val result = eachValue(names) { name -> required(name) }

        assertEquals(Err(Invalid(FieldInvalid("en", Required), FieldInvalid("de", Required))), result)
    }
}
