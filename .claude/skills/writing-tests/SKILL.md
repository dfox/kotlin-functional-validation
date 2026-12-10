---
name: writing-tests
description: "Rules for writing or changing tests in this library: naming, what every check's tests cover, exact error values, and the source rules. Use before writing or changing any test."
---

# Tests

You're writing or changing tests.

- Use `kotlin.test` (`@Test`, `assertEquals`, `assertIs`, `assertFailsWith`). Don't add another test or assertion library.
- Name tests with a lowercase sentence in backticks saying what happens under what condition, such as `` `max length refuses a string one character too long` ``, without a `test` prefix, since `@Test` marks them (enforced). A name can't contain `.` `;` `:` `/` `\` `[` `]` `<` or `>`, which the JVM refuses.
- Each source file has a test class of the same name with `Test` on the end, such as `StringsTest` for `Strings.kt`.
- Test every check's pass and every way it fails. Test at the boundary: a string of exactly the maximum length passes and one more fails. Test the edge cases its KDoc names, such as trailing zeros or an exponent, one test each, named for the case.
- Where a check cleans up a value, such as trimming it, check the value it returns, not only that it passed.
- Compare whole values: `assertEquals(Ok("lamp"), required(" lamp "))` and `assertEquals(Err(MaxLengthExceeded(expected = 3, actual = 4)), maxLength("lamp", 3))`. A whole `Result` shows both sides when it fails, and checks that nothing else came back.
- `unwrap` and `getError` are fine in tests, but comparing the whole `Result` is clearer where it fits on a line.
- A check that throws for a caller's bug, such as a negative maximum, gets a test with `assertFailsWith<IllegalArgumentException>`.
- Coverage must stay at 100% of lines and 95% of branches, so new code needs its tests, guards included. Run `./gradlew check`, which runs the tests and the coverage check together.
- When you add a design rule that the compiler can't check, add it to `SourceRulesTest` using Konsist, with a KDoc saying why and an `additionalMessage` saying what to do instead. Konsist passes a rule on an empty list, so make sure a new rule finds what it's meant to: break the rule once on purpose and see it fail before relying on it.
