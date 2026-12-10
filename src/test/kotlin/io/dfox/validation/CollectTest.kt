package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CollectTest {

    /** Errors of the test's own, as a user would add them */
    private data object Missing : ValidationError

    private data class TooLong(val actual: Int) : ValidationError

    /** Something made from checked values of different types */
    private data class User(val name: String, val age: Int)

    @Test
    fun `a list of checks passes every value in order`() {
        assertEquals(Ok(listOf("a", "b")), collect(listOf(Ok("a"), Ok("b"))) { it })
    }

    @Test
    fun `an empty list of checks passes nothing`() {
        assertEquals(Ok(emptyList()), collect(emptyList<Result<String, ValidationFailure>>()) { it })
    }

    @Test
    fun `a list of checks passes a null value`() {
        assertEquals(Ok(listOf(null, "b")), collect(listOf<Result<String?, ValidationFailure>>(Ok(null), Ok("b"))) { it })
    }

    @Test
    fun `a list of checks reports every error in order without collecting`() {
        var collected = false

        val result = collect(listOf(Err(Missing), Ok("b"), Err(TooLong(9)))) { collected = true }

        assertEquals(Err(Invalid(Missing, TooLong(9))), result)
        assertFalse(collected)
    }

    @Test
    fun `a list of checks reports each error of an invalid check on its own`() {
        assertEquals(
            Err(Invalid(Missing, TooLong(4), TooLong(5), Missing)),
            collect(listOf<Result<String, ValidationFailure>>(Err(Missing), Err(Invalid(TooLong(4), TooLong(5))), Err(Missing))) { it }
        )
    }

    @Test
    fun `checks of different types pass each value to its own parameter`() {
        assertEquals(Ok(User("ada", 36)), collect(Ok("ada"), Ok(36), ::User))
    }

    @Test
    fun `checks that pass and fail report only the errors in order`() {
        assertEquals(
            Err(Invalid(Missing, TooLong(9))),
            collect(Err(Missing), Ok("b"), Err(TooLong(9)), Ok(true)) { _, _, _, _ -> Unit }
        )
    }

    @Test
    fun `checks report an error after one that passed first`() {
        assertEquals(Err(Invalid(Missing)), collect(Ok("a"), Err(Missing)) { _, _ -> Unit })
    }

    @Test
    fun `checks report each error of an invalid check on its own`() {
        assertEquals(
            Err(Invalid(Missing, TooLong(4), TooLong(5))),
            collect(Err(Missing), Err(Invalid(TooLong(4), TooLong(5)))) { _, _ -> Unit }
        )
    }

    @Test
    fun `a collected check can be collected again with its fields tagged`() {
        val name = collect(Err(Missing), Err(TooLong(9))) { _, _ -> "ada" }

        assertEquals(
            Err(Invalid(FieldInvalid("name", Missing), FieldInvalid("name", TooLong(9)), Missing)),
            collect(field("name", name), Err(Missing)) { _, _ -> Unit }
        )
    }
}
