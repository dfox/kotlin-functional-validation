package io.dfox.validation

/**
 * One error with the fields it's about, from the outermost in, such as `["translations", "es",
 * "name"]` for the Spanish name. The path is a list, so the caller can join it as it likes, such as
 * `translations.es.name` for a form, or a JSON pointer for an API.
 *
 * @property path the names of the fields the error sits under, outermost first, or empty if it was
 * never tagged with a field
 * @property error what was wrong, never a [FieldInvalid], since those make up [path]
 */
public data class ErrorAt(
    val path: List<String>,
    val error: ValidationError
)

/**
 * Every error in this failure with the path of fields it's about, for reporting each on its own,
 * such as beside a form's field. A [FieldInvalid] inside another becomes one path.
 *
 * @return each error with its path, in the order they were found
 */
public fun ValidationFailure.flatten(): List<ErrorAt> =
    when (this) {
        is ValidationError -> listOf(at(emptyList()))
        is Invalid -> errors.map { error -> error.at(emptyList()) }
    }

/** This error with its path, after the fields in [path] that it already sits under */
private tailrec fun ValidationError.at(path: List<String>): ErrorAt =
    when (this) {
        is FieldInvalid -> error.at(path + field)
        else -> ErrorAt(path, this)
    }
