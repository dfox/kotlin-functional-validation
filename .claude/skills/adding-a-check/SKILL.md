---
name: adding-a-check
description: "The recipe every validation check follows in this library: kotlin-result first, the error data class, the function, its KDoc, tests, the API dump and the docs. Use before adding or changing a check."
---

# Adding a check

You're adding a check, or changing one.

1. **Look in kotlin-result first.** `PLAN.md`'s "What kotlin-result already gives us" lists what it has. If kotlin-result already does the job with our error, document how in the README rather than writing a function.
2. **The error.** A data class implementing `ValidationError`, or a data object if it holds nothing, named for the condition found, such as `MaxLengthExceeded`. It holds the values a message needs, `expected` for the limit and `actual` for what was found, and no message. Reuse an existing error where it means the same thing. Its KDoc says what was wrong in the past tense, with an `@property` for each property.
3. **The function.** Named for what must be true, such as `maxLength` or `notNegative`, with the value first and what it's checked against after. It returns `Result<T, TheError>` with the narrowest error type, so a caller chaining it with `andThen` widens to `ValidationError` only where needed. Build it on kotlin-result's `toErrorIf`, `toErrorUnless` or `toResultOr` where they fit. Where the standard library throws for bad input, catch only that exception, never with `runCatching`. If an argument can only be wrong through a bug, such as a negative maximum, check it with `require` and say why in the message.
4. **The KDoc.** What it checks, in plain words, any edge case in a second paragraph, `@param` for each parameter, and an `@return` saying what passes and what it fails with, linking the error.
5. **The file.** Put it beside the checks of the same kind, such as `Strings.kt`, with its error beside it.
6. **The tests.** Follow the `writing-tests` skill: every way it passes and fails, at the boundaries.
7. **The API dump.** Run `./gradlew updateKotlinAbi` and check the change in `api/functional-validation.api` is only what you meant to add.
8. **The docs.** Add it to the README's list of checks, with a few words below the table if it needs explaining.
9. **Check.** Run `./gradlew check dokkaGenerate`.
