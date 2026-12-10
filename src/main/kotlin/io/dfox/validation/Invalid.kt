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

    /**
     * Changes each error, such as to tag it with a field.
     *
     * @param transform makes the new error from each old one
     * @return an [Invalid] holding what [transform] made of each error, in the same order
     */
    internal fun map(transform: (ValidationError) -> ValidationError): Invalid =
        Invalid(errors.map(transform))

    /**
     * Joins two [Invalid]s, such as those of two checks that both failed.
     *
     * @param other the errors to put after these
     * @return an [Invalid] holding these errors, then [other]'s
     */
    internal operator fun plus(other: Invalid): Invalid =
        Invalid(errors + other.errors)

    internal companion object {

        /**
         * Makes an [Invalid] from any failure, so that it can be joined with others.
         *
         * @param failure what a check found wrong
         * @return an [Invalid] holding [failure] if it's one error, or [failure] itself if it's
         * already an [Invalid]
         */
        fun of(failure: ValidationFailure): Invalid =
            when (failure) {
                is ValidationError -> Invalid(failure)
                is Invalid -> failure
            }
    }
}
