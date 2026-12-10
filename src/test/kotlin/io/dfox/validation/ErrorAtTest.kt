package io.dfox.validation

import kotlin.test.Test
import kotlin.test.assertEquals

class ErrorAtTest {

    /** Errors of the test's own, as a user would add them */
    private data object Missing : ValidationError

    private data class TooLong(val actual: Int) : ValidationError

    @Test
    fun `an error without a field has an empty path`() {
        assertEquals(listOf(ErrorAt(emptyList(), Missing)), Missing.flatten())
    }

    @Test
    fun `an error tagged with a field has the field as its path`() {
        assertEquals(listOf(ErrorAt(listOf("name"), Missing)), FieldInvalid("name", Missing).flatten())
    }

    @Test
    fun `fields inside each other make one path from the outermost in`() {
        assertEquals(
            listOf(ErrorAt(listOf("translations", "es", "name"), Missing)),
            FieldInvalid("translations", FieldInvalid("es", FieldInvalid("name", Missing))).flatten()
        )
    }

    @Test
    fun `each error of an invalid has its own path in order`() {
        val invalid = Invalid(
            FieldInvalid("name", Missing),
            TooLong(9),
            FieldInvalid("address", FieldInvalid("city", TooLong(80)))
        )

        assertEquals(
            listOf(
                ErrorAt(listOf("name"), Missing),
                ErrorAt(emptyList(), TooLong(9)),
                ErrorAt(listOf("address", "city"), TooLong(80))
            ),
            invalid.flatten()
        )
    }
}
