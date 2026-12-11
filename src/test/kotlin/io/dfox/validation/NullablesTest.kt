package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals

class NullablesTest {

    @Test
    fun `not null passes a value and makes it not nullable`() {
        val nickname: String? = "ada"

        val result: Result<String, Required> = notNull(nickname)

        assertEquals(Ok("ada"), result)
    }

    @Test
    fun `not null refuses null`() {
        assertEquals(Err(Required), notNull<String>(null))
    }

    @Test
    fun `optional passes null through without running the check`() {
        var ran = false

        val result = optional(null as String?) { nickname ->
            ran = true
            required(nickname)
        }

        assertEquals(Ok(null), result)
        assertEquals(false, ran)
    }

    @Test
    fun `optional gives what the check gives for a value`() {
        assertEquals(Ok("ada"), optional(" ada ") { nickname -> required(nickname) })
        assertEquals(Err(Required), optional(" ") { nickname -> required(nickname) })
    }

    @Test
    fun `optional takes a blank string turned into null as left out`() {
        val input = "  "

        assertEquals(Ok(null), optional(input.ifBlank { null }) { nickname -> maxLength(nickname, 3) })
    }

    @Test
    fun `optional works inside a field and collect`() {
        class Input(val name: String, val nickname: String?)

        val input = Input("", null)

        val result = collect(
            Input::name.field(required(input.name)),
            Input::nickname.field(optional(input.nickname) { nickname -> required(nickname) })
        ) { name, nickname -> name to nickname }

        assertEquals(Err(Invalid(FieldInvalid("name", Required))), result)
    }
}
