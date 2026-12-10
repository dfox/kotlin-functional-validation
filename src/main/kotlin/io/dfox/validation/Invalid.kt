package io.dfox.validation

/**
 * Every error found in something with several parts, such as a form's fields, so that all of them
 * can be reported at once rather than only the first. There's always at least one.
 *
 * @property errors each error, in the order the checks that found them were given
 */
// The copy would get around the constructor, which is private so errors can't be empty
@ConsistentCopyVisibility
public data class Invalid private constructor(
    val errors: List<ValidationError>
) : ValidationFailure {

    /**
     * Makes an [Invalid] from one error or more.
     *
     * @param error the first error
     * @param more any others, in order
     */
    public constructor(error: ValidationError, vararg more: ValidationError) : this(listOf(error) + more)

    internal companion object {

        /**
         * Makes an [Invalid] from a list of errors, if there are any.
         *
         * @param errors the errors, in order
         * @return an [Invalid] holding a copy of [errors], or `null` if [errors] is empty
         */
        fun of(errors: List<ValidationError>): Invalid? =
            if (errors.isEmpty()) {
                null
            }
            else {
                Invalid(errors.toList())
            }
    }
}
