import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/**
 * Writes a `collect` for each number of checks from 2 to [maxChecks], each handing every check's
 * value to the collector with its own type, and a test of each. They differ only in how many checks
 * they take, so they're written from one pattern rather than kept by hand, where a mistake in one
 * of nineteen would be easy to miss.
 */
@CacheableTask
abstract class GenerateCollectOverloads : DefaultTask() {

    /** The most checks a collect takes */
    @get:Input
    abstract val maxChecks: Property<Int>

    /** Where the functions are written, as a source directory of the library */
    @get:OutputDirectory
    abstract val mainDirectory: DirectoryProperty

    /** Where their tests are written, as a source directory of the tests */
    @get:OutputDirectory
    abstract val testDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val counts = 2..maxChecks.get()
        write(mainDirectory, "CollectOverloads.kt", counts.joinToString("\n", prefix = MAIN_HEADER) { function(it) })
        write(testDirectory, "CollectOverloadsTest.kt", counts.joinToString("\n", prefix = TEST_HEADER, postfix = "}\n") { tests(it) })
    }

    private fun write(directory: DirectoryProperty, name: String, content: String) {
        val packageDirectory = directory.get().asFile.resolve(PACKAGE.replace('.', '/'))
        packageDirectory.deleteRecursively()
        packageDirectory.mkdirs()
        packageDirectory.resolve(name).writeText(content)
    }

    /** The collect that takes [count] checks */
    private fun function(count: Int): String {
        val numbers = 1..count
        val params = numbers.joinToString("\n") { " * @param check$it the ${ORDINALS[it - 1]} check" }
        val types = numbers.joinToString(", ") { "T$it" }
        val checks = numbers.joinToString(",\n") { "    check$it: Result<T$it, ValidationFailure>" }
        // The collector taking one value at a time, such as { v1: T1 -> { v2: T2 -> collector(v1, v2) } }
        val curried = numbers.joinToString(" ") { "{ v$it: T$it ->" } +
            " collector(${numbers.joinToString(", ") { "v$it" }}) " +
            "}".repeat(count).toList().joinToString(" ")
        val steps = numbers.joinToString("\n") { "        .accumulate(check$it)" }
        return """
            |/**
            | * Runs ${CARDINALS[count - 1]} checks and reports every problem they find at once, rather than only the first,
            | * handing each check's value to [collector] with its own type.
            | *
            | * Each error of a check that fails with an [Invalid] is reported on its own, beside the others.
            | *
            |$params
            | * @param collector makes the result from each check's value, in order
            | * @return what [collector] makes, if every check passed, or an [Invalid] holding every error the
            | * checks found, in order
            | */
            |public fun <$types, R> collect(
            |$checks,
            |    collector: ($types) -> R
            |): Result<R, Invalid> =
            |    Ok($curried)
            |$steps
            |""".trimMargin()
    }

    /** The tests of the collect that takes [count] checks */
    private fun tests(count: Int): String {
        val numbers = 1..count
        val oks = numbers.joinToString(", ") { "Ok($it)" }
        val errs = numbers.joinToString(", ") { "Err(Wrong($it))" }
        val values = numbers.joinToString(", ") { "v$it" }
        val wrongs = numbers.joinToString(", ") { "Wrong($it)" }
        return """
            |    @Test
            |    fun `collecting $count checks passes each value to its own parameter`() {
            |        assertEquals(Ok((1..$count).toList()), collect($oks) { $values -> listOf($values) })
            |    }
            |
            |    @Test
            |    fun `collecting $count checks reports every error in order`() {
            |        assertEquals(Err(Invalid($wrongs)), collect($errs) { ${numbers.joinToString(", ") { "_" }} -> Unit })
            |    }
            |""".trimMargin()
    }

    private companion object {
        const val PACKAGE = "io.dfox.validation"

        const val MAIN_HEADER = """// Written by GenerateCollectOverloads in buildSrc, so change that rather than this
package $PACKAGE

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result

"""

        const val TEST_HEADER = """// Written by GenerateCollectOverloads in buildSrc, so change that rather than this
package $PACKAGE

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import kotlin.test.Test
import kotlin.test.assertEquals

/** An error saying which check found it */
private data class Wrong(val check: Int) : ValidationError

class CollectOverloadsTest {
"""

        val CARDINALS = listOf(
            "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
            "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty"
        )

        val ORDINALS = listOf(
            "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth",
            "eleventh", "twelfth", "thirteenth", "fourteenth", "fifteenth", "sixteenth", "seventeenth",
            "eighteenth", "nineteenth", "twentieth"
        )
    }
}
