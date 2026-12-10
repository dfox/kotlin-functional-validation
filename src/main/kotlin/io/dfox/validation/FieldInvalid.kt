package io.dfox.validation

/**
 * Says which field an error is about. A field inside another is tagged at each level, so
 * `FieldInvalid("translations", FieldInvalid("es", FieldInvalid("name", Required)))` is the Spanish
 * name.
 *
 * @property field the field's name
 * @property error what was wrong with it
 */
public data class FieldInvalid(
    val field: String,
    val error: ValidationError
) : ValidationError
