package io.dfox.validation

/**
 * What a check found wrong: either one [ValidationError], or several in an [Invalid]. A check of one
 * value fails with one error, and a check of something with fields of its own, such as `collect`,
 * with several. Both can be collected together, since `collect` takes either.
 *
 * It's sealed, so an [Invalid] is never a [ValidationError], and a group of errors can't end up
 * inside a [FieldInvalid] or another [Invalid].
 */
public sealed interface ValidationFailure
