package io.dfox.validation

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.provider.hasValidKDocParamTags
import com.lemonappdev.konsist.api.ext.provider.hasValidKDocReturnTag
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/**
 * Rules about the code itself, which the compiler can't check. Each reads the code as Kotlin
 * declarations, so comments and strings can't break or satisfy a rule.
 */
class SourceRulesTest {

    private val production = Konsist.scopeFromProduction()

    /**
     * Calling unwrap means that the caller knows a result can't be an error, which is knowledge
     * that belongs with the type. The other accessors that throw for an error are the same thing,
     * and a wildcard import would hide any of them.
     */
    @Test
    fun `main code does not unwrap results`() {
        production.files
            .flatMap { it.imports }
            .assertFalse(additionalMessage = "Return the error, or make a function that can't fail") {
                it.name in UNWRAPS || (it.isWildcard && it.name.startsWith("$RESULT_PACKAGE."))
            }
    }

    /**
     * kotlin-result's runCatching catches every Throwable, so a check built on it would report a
     * bug, or the JVM running out of memory, as a validation error.
     */
    @Test
    fun `main code does not catch everything`() {
        production.files
            .flatMap { it.imports }
            .assertFalse(additionalMessage = "Catch only the exception that means the input is bad") {
                it.name == "$RESULT_PACKAGE.runCatching"
            }
    }

    /**
     * An error is a value a caller compares and reads, so it needs equality and a readable
     * toString, and must not change once made.
     */
    @Test
    fun `errors are data`() {
        production.classesAndObjects()
            .filter { it.hasParentWithName(VALIDATION_ERROR, indirectParents = true) }
            .assertTrue(additionalMessage = "Make it a data class or data object") {
                it.hasDataModifier
            }
    }

    /**
     * The API docs describe every function the library shows, so a user can follow them without
     * reading the code: what each parameter is, and what comes back. Dokka fails on a declaration
     * with no KDoc, and this checks the KDoc's tags. Private functions and overrides are left out,
     * since Dokka doesn't show the one and the other takes its interface's KDoc.
     */
    @Test
    fun `every function describes its parameters and result`() {
        production.functions()
            .filterNot { function -> function.hasPrivateModifier || function.hasOverrideModifier }
            .assertTrue(additionalMessage = "Give it a KDoc with @param for each parameter, and @return unless it returns Unit") {
                it.hasKDoc && it.hasValidKDocParamTags() && it.hasValidKDocReturnTag()
            }
    }

    /**
     * A test's name is the sentence its report shows, so it reads as one, in lowercase. @Test is
     * what marks a test, so a test prefix only gets in the way of reading it.
     */
    @Test
    fun `tests are named with sentences`() {
        Konsist.scopeFromTest().functions()
            .filter { function -> function.hasAnnotationWithName("Test") }
            .assertTrue(additionalMessage = "Name it with a lowercase sentence in backticks, without a test prefix") {
                val first = it.name.substringBefore(' ')
                // A sentence may start with an acronym, such as UUIDs
                val lowercase = first.first().isLowerCase() || first.removeSuffix("s").none { char -> char.isLowerCase() }
                it.name.contains(' ') && first != "test" && lowercase
            }
    }

    /** A file's package must say where it is, so it can be found from its name */
    @Test
    fun `packages match directories`() {
        Konsist.scopeFromProject().packages.assertTrue { it.hasMatchingPath }
    }

    /**
     * A file system that ignores case, such as macOS's by default, lets a package in a folder of
     * another case through the rule above, until a build on Linux can't find it
     */
    @Test
    fun `packages are lowercase`() {
        Konsist.scopeFromProject().packages.assertTrue(additionalMessage = "Name the package, and its folder, in lowercase") { pkg ->
            pkg.name == pkg.name.lowercase()
        }
    }

    private companion object {
        const val RESULT_PACKAGE = "com.github.michaelbull.result"

        const val VALIDATION_ERROR = "ValidationError"

        val UNWRAPS = listOf("unwrap", "unwrapError", "expect", "expectError")
            .map { "$RESULT_PACKAGE.$it" }
    }
}
