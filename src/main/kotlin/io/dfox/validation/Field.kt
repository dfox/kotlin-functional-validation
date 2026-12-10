package io.dfox.validation

import com.github.michaelbull.result.Result
import com.github.michaelbull.result.mapError
import kotlin.reflect.KProperty

/**
 * A property that checks can be tagged with, such as `User::name.field`. Calling it with a check,
 * as in `User::name.field(Username.of(name))`, tags the check's errors with the property's name.
 */
@JvmInline
public value class Field<T> internal constructor(private val name: String) {

    /**
     * Says which property a check is about, by tagging its errors with the property's name.
     *
     * @param result the check of the property's value, which must be of the property's own type
     * @return [result] unchanged if it passed, or its failure tagged as [field] tags it
     */
    public operator fun invoke(result: Result<T, ValidationFailure>): Result<T, ValidationFailure> =
        field(name, result)
}

/**
 * The property as a [Field], for tagging the check of its value. Prefer this to naming the field with
 * a string, since renaming the property can't break it.
 *
 * A function taking the property and the check together would let Kotlin widen their types to one
 * they share, so a check of the wrong type would still compile. Getting the [Field] first fixes its
 * type to the property's before the check is seen.
 */
public val <T> KProperty<T>.field: Field<T>
    get() = Field(name)

/**
 * Says which field a check is about, by tagging its errors with the field's name. Use it where the
 * field isn't a property, such as a map's key or a query parameter, and [KProperty.field] where it
 * is.
 *
 * @param name the field's name
 * @param result the check of the field's value
 * @return [result] unchanged if it passed, or its failure tagged with [name]: one error inside a
 * [FieldInvalid], or each error of an [Invalid] inside its own, still in an [Invalid]
 */
public fun <T> field(name: String, result: Result<T, ValidationFailure>): Result<T, ValidationFailure> =
    result.mapError { failure ->
        when (failure) {
            is ValidationError -> FieldInvalid(name, failure)
            is Invalid -> failure.map { error -> FieldInvalid(name, error) }
        }
    }
