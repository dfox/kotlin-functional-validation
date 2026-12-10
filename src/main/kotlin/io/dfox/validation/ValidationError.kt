package io.dfox.validation

/**
 * One thing a check found wrong, such as a string longer than it may be. Each is a data class or
 * data object holding the values a message needs, and never the message itself, which is the
 * caller's to write.
 *
 * Implement it to add errors of your own, so that your checks can be collected and tagged with a
 * field like the library's.
 */
public interface ValidationError : ValidationFailure
