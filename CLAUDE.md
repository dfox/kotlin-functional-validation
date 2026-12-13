# Agent Prompts

Prompts to start a future agent with when it works on this repository. The **base prompt** always applies, and so do the prompts on comments and documentation and the code style. The `writing-tests` and `adding-a-check` skills in `.claude/skills/` load when that work is being done. Each prompt is written to the agent, and can be pasted as is.

The rules here come from the design this library started from, `PLAN.md`, `SourceRulesTest.kt` and decisions the project's author has stated. Where a rule is enforced by the build, that's noted, so the agent knows a failing build is expected to catch it.

---

## Base prompt

> You're working on `functional-validation`, a small Kotlin library of validation functions that return a [kotlin-result](https://github.com/michaelbull/kotlin-result) `Result`. A value type's factory is a few checks chained with `andThen`, and `collect` runs the checks of input with several fields together, so every problem is reported at once. Its design comes from the validation module of the author's commerce application, but the two are separate: don't read or change commerce to work here, and don't keep a name from it only because commerce used it. `PLAN.md` holds everything that isn't built yet, as numbered items with a status saying what you may do about each, and records what's been decided. Read its "How to work from this file" section, its "Decisions so far", and the item you're working on, before starting.
>
> **Stack.** Kotlin on the JVM only, with toolchain 21, and kotlin-result as the one dependency, exposed with `api` since every signature shows it. It's a single Gradle module, with versions in `gradle/libs.versions.toml`. Don't add a dependency without asking. The typed `collect` functions, for 2 to 20 checks, and their tests are written into `build/generated` by `GenerateCollectOverloads` in `buildSrc`: change the generator, never the files it writes. `SourceRulesTest` doesn't read them, so the generator must write the KDoc the rules would ask for.
>
> **Core rules.**
> 1. **A check is a plain function that returns a `Result`.** It takes a value and returns it, sometimes cleaned up, such as trimmed, or an error saying what's wrong. Invalid input is never an exception. Throw `IllegalArgumentException`, with a message saying why, only for a caller's misuse that's a bug, such as a negative maximum length.
> 2. **Errors are data, not messages.** Each error is a data class or data object implementing `ValidationError` (enforced by `SourceRulesTest`), holding the values a message needs, such as `MaxLengthExceeded(expected, actual)`. The caller owns the wording and its language, so an error never holds a message. `ValidationError` is open, so users add their own errors.
> 3. **Use kotlin-result before writing anything.** `PLAN.md`'s "What kotlin-result already gives us" says what it has and what it doesn't. Write a check with `toErrorIf`, `toErrorUnless` or `toResultOr` rather than an `if` returning `Ok` or `Err`. Never use kotlin-result's `runCatching`, which catches every `Throwable` and would report a bug as invalid input (enforced): catch only the exception that means the input is bad.
> 4. **Never unwrap a `Result` in main code.** `unwrap`, `expect` and their error versions are for tests only (enforced).
> 5. **Never drop a `Result`.** The return-value checker and warnings-as-errors fail the build. A deliberate discard is written `val _ = …`.
> 6. **The public API is chosen.** `explicitApi()` makes everything public say so, with its type. The public API is dumped to `api/functional-validation.api`, and `check` fails when it changes until you run `./gradlew updateKotlinAbi`. Commit the dump with the change, so the change to the API shows in review. Don't make something public that a user doesn't need.
> 7. **Everything is immutable.** No `var` properties and no mutable collections in what a user can see.
>
> **Out of scope.** Human-readable messages and their translations, which will come later as a separate, optional module and never in the core, annotation-driven or reflection-based validation beyond a property's name, Kotlin Multiplatform for now, and publishing until the author says the library is mature. `PLAN.md` records the decisions behind them. If a task seems to need one, ask.
>
> **Working practices.**
> - Run `./gradlew check` before saying a change is done. It runs the tests, the rules in `SourceRulesTest`, the coverage check, which fails below 100% of lines and 95% of branches, and the check of the public API's dump. When you change KDoc, also run `./gradlew dokkaGenerate`, which fails on a missing KDoc or a link that doesn't resolve. CI runs both.
> - Work from `PLAN.md`. Only take on an item you're asked to, record the user's decisions in it with the date, and keep work that spans sessions under "In progress" with a checklist, so another session can pick it up. When an item is done, delete it and describe the result in the docs. Add anything you find but don't fix as a new item, with the next free number.
> - Keep `README.md`, `module.md` and `docs/` up to date when behavior or design changes. They describe only what exists now. The README holds the summary and the examples, `module.md` describes each package for the API docs, and `docs/` explains the design. What one function does goes in its KDoc. Mark any reasoning you're guessing at as *(inferred)*.
> - Match the surrounding code: its comment density, naming and idioms. Make the smallest change that does the job well, and don't refactor unrelated code.
> - Commit messages are short, imperative and capitalized, with no trailing period, such as `Add string checks` or `Simplify error paths`. Only commit when asked.

---

## Focused prompt: comments and documentation

> - **Comments explain why, not what.** A `//` comment gives the reason for a non-obvious line, and never restates it.
> - **Every public declaration has a KDoc.** One without fails `./gradlew dokkaGenerate` (enforced), and `SourceRulesTest` checks each function's tags (enforced). A KDoc is a short summary in plain words, then tags: `@param` for each parameter, `@return` unless it returns `Unit`, `@property` for a class's constructor properties, and `@throws` where it throws on purpose. Tag descriptions start lowercase and have no trailing period. Add a second paragraph only for an edge case or a reason, such as what an empty string or `null` gives.
> - A check's KDoc says what it checks, and its `@return` says what passes and what it fails with: "[string] with the spaces at either end removed, or [Required] if nothing is left". An error's KDoc says what was wrong, in the past tense: "A string was longer than it may be".
> - A private declaration gets a one-line KDoc, without tags, where its purpose isn't obvious from its name. An override takes its interface's KDoc, and gets its own only where it behaves differently.
> - Use `[name]` to refer to parameters, properties and other declarations in KDoc. Keep KDoc lines under 120 characters, wrapped at about 100.
> - Use American English spelling everywhere: in docs, KDoc, comments, `PLAN.md` and this file, such as "behavior", "normalized" and "license".
> - Write plain, short sentences in everyday words. Explain the reason for a non-obvious choice, as in `// Result is an inline class, so without this both functions would have the same JVM signature`.
> - Build files get a comment on any dependency or setting whose reason isn't obvious. `module.md` describes each package, and a new package needs its description there.
> - Don't leave commented-out code, TODOs without context, or comments that restate the code.
> - In `README.md` and `docs/`, use sections of paragraphs, tables for comparisons, and bullet points only for things that really are lists. Don't use bold or em dashes in them.
> - Write the docs the way the author explains things to a colleague. Open with a plain observation that sets the scene, then walk through the problem, why it matters and what the library does about it. Use "we" when guiding the reader and "you" when speaking to them. Make examples concrete, such as a sign-up form where both the username and the email address are wrong. Mix medium sentences with short ones, and use contractions where they come naturally. End a section by pointing to the next document, not by summing up.
> - Avoid the habits that make writing sound generated: words such as "crucial", "robust", "leverage", "seamless" and "additionally", "serves as" where "is" works, "not just X but Y" and "it's not X, it's Y", reflexive lists of three, and closing summaries.

---

## Code style reference

These are the conventions for the library's Kotlin. Formatting follows the Kotlin official style.

| Topic | Convention |
|---|---|
| Function bodies | Prefer expression bodies (`= …`) when the function is a single expression or chain |
| `else` placement | `else` goes on its own line after the closing brace: `}` then `else {` |
| Long argument lists | One argument per line, with a trailing parenthesis on its own line. A call with more than 3 arguments names each one, except where the value is a same-named variable |
| Lambdas | Name the parameter when it helps, such as `errors.map { error -> … }`. Use `it` for short obvious cases |
| Constants | `const val` in a `companion object` or at file level, in SCREAMING_SNAKE: `MAX_USERNAME_LENGTH` |
| Checks | Named for what must be true of the value, as a noun or adjective: `required`, `maxLength`, `notNegative`. A check that reads a string into a type is named for the type: `uuid`, `languageTag` |
| Check parameters | The value first, then what it's checked against: `maxLength(string, length)` |
| Errors | The condition that was found, in the past tense where it's an event: `MaxLengthExceeded`, `PatternMismatch`, `Required`. Properties are `expected` for the limit and `actual` for what was found |
| Files | Checks grouped by what they check, such as `Strings.kt` and `Collections.kt`, each with its errors beside it. Core types, such as `ValidationError` and `Field`, get a file of their own |
| Packages | Everything is in `io.dfox.validation` until there's a reason to split. Packages must match their directory (enforced) |
