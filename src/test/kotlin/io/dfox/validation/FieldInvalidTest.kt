package io.dfox.validation

import kotlin.test.Test
import kotlin.test.assertEquals

class FieldInvalidTest {

    /** An error of the test's own, as a user would add one */
    private data object Missing : ValidationError

    @Test
    fun `a field inside another is tagged at each level`() {
        val spanishName = FieldInvalid("translations", FieldInvalid("es", FieldInvalid("name", Missing)))

        assertEquals("translations", spanishName.field)
        assertEquals(FieldInvalid("es", FieldInvalid("name", Missing)), spanishName.error)
    }
}
