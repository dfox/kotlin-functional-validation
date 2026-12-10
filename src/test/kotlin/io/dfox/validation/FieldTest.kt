package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldTest {

    /** Something with properties to tag checks with */
    private class User(val name: String, val nickname: String?)

    /** Errors of the test's own, as a user would add them */
    private data object Missing : ValidationError

    private data class TooLong(val actual: Int) : ValidationError

    @Test
    fun `a property passes a value through`() {
        assertEquals(Ok("ada"), User::name.field(Ok("ada")))
    }

    @Test
    fun `a property tags an error with its name`() {
        assertEquals(Err(FieldInvalid("name", Missing)), User::name.field(Err(Missing)))
    }

    @Test
    fun `a property tags each of several errors with its name`() {
        assertEquals(
            Err(Invalid(FieldInvalid("name", Missing), FieldInvalid("name", TooLong(40)))),
            User::name.field(Err(Invalid(Missing, TooLong(40))))
        )
    }

    @Test
    fun `a nullable property takes a check of its type without null`() {
        val check: Result<String, Missing> = Err(Missing)

        assertEquals(Err(FieldInvalid("nickname", Missing)), User::nickname.field(check))
    }

    @Test
    fun `a field inside another is tagged at each level`() {
        assertEquals(
            Err(FieldInvalid("translations", FieldInvalid("es", Missing))),
            field("translations", field("es", Err(Missing)))
        )
    }

    @Test
    fun `a name passes a value through`() {
        assertEquals(Ok(2), field("page", Ok(2)))
    }

    @Test
    fun `a name tags an error`() {
        assertEquals(Err(FieldInvalid("page", Missing)), field("page", Err(Missing)))
    }

    @Test
    fun `a name tags each of several errors`() {
        assertEquals(
            Err(Invalid(FieldInvalid("page", Missing), FieldInvalid("page", TooLong(3)))),
            field("page", Err(Invalid(Missing, TooLong(3))))
        )
    }
}
