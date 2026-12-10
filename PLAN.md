# Plan

This file holds everything that isn't built yet: work in progress, what's planned or proposed, the questions still to decide, and what's out of scope. `README.md` and `docs/` describe only what the library does now, so when an item here is done, it leaves this file and its result goes into the docs.

The library starts from the design of `commerce-validation`, the validation module of the commerce application (`../commerce/commerce-validation`). We take its ideas, not its code: each piece is written again here, with its tests, and changed where a general library needs something a single application didn't.

## How to work from this file

This section is for agents as much as people. Read it, and the base prompt in `CLAUDE.md` once it exists, before starting on an item.

**Every item has a number**, such as #4, and a status. Numbers are never reused, so a reference to one stays unambiguous. The next free number is **#24**.

| Status | Meaning | What an agent does |
|---|---|---|
| **In progress** | Being built, possibly over several sessions | Carry on from the item's checklist, ticking steps off as they're done |
| **To decide** | A question only the user can answer, which other items wait on | Don't guess. Ask, and record the answer under the item's **Decisions** |
| **Planned** | The direction is decided, but nothing is built | Build it when asked, following the decisions in the item |
| **Proposed** | An idea that hasn't been agreed | Don't build it. Discuss it when asked, and record what's decided |
| **Open** | A problem worth fixing, with no fix decided | Fix it when asked, and ask if the fix needs a decision the item doesn't make |
| **Accepted** | A trade-off kept on purpose | Don't fix it unless asked. Keep it true when changing nearby code |
| **Out of scope** | Decided against | Don't build it, and avoid choices that would make it harder later. If a task seems to need it, ask |

**Starting an item.** Only take on an item the user has asked for. If it waits on a **To decide** item, settle that first. If the work will take more than one session, or more than a few steps, move it to [In progress](#in-progress) with a checklist, so a session that stops part way can be picked up by another.

**Recording decisions.** When the user decides something, write it under the item's **Decisions**, with the date, such as *2026-12-10: kotlin-result is the Result library*. Decisions are what a later agent can't work out from the code. When a **To decide** item is answered, move what it decided into the items that depend on it and delete it.

**Finishing an item.** Delete it rather than marking it done: the docs describe the result, and git keeps the history. Update `README.md` and `docs/`, and run `./gradlew check`.

**Finding a gap.** Anything found but not fixed gets a new item, with the next free number, in the section for its area. Update the next free number above.

**Each item says** its status and area on the line under its heading, what it's about and why it matters, a direction if there is one, and any decisions made.

## Decisions so far

- *2026-12-10*: the library is built on [kotlin-result](https://github.com/michaelbull/kotlin-result). Every check returns its `Result`, and the library adds nothing that kotlin-result already has.
- *2026-12-10*: the design follows `commerce-validation`, but nothing is copied over wholesale. Each piece is rewritten, with its tests and KDoc, as it's reached in the plan.
- *2026-12-10*: the repository is set up for agents from the start, as commerce is, with `CLAUDE.md`, this file and skills in `.claude/skills/`, written fresh for a library rather than copied from an application.
- *2026-12-10*: the group is `io.dfox`, the artifact `functional-validation`, and the package `io.dfox.validation`.
- *2026-12-10*: JVM only for now. Everything that needs `java.*`, such as `BigDecimal`, `Currency` and `Locale`, goes in files of its own, so a common core could be split out for Kotlin Multiplatform later without changing the API.
- *2026-12-10*: a check of one value returns one error. Several errors are carried by a non-empty list type of our own, which every multi-field check returns and `collect` accepts beside a single error. It replaces commerce's `ValidationErrors` wrapper, `asOneError` and the `@JvmName` overload of `forField`.
- *2026-12-10*: there's one open `ValidationError` interface, which a user's own errors implement, rather than a type parameter for any error type. Revisit only if someone needs otherwise.
- *2026-12-10*: nothing is published until the library is mature (#13).
- *2026-12-10*: commerce doesn't move onto this library for now, and the two stay separate. So we're free to rename and reshape anything from commerce, and the first version doesn't have to cover everything commerce uses.

## What we keep from commerce-validation

This is the design we start from, so a later session doesn't have to read commerce to know it. Commerce doesn't use this library and stays separate, so names and shapes here can change wherever there's a reason.

- **A check is a plain function** that takes a value and returns `Result<T, SomeError>`: the value, sometimes cleaned up (`required` trims it, `money` sets its scale), or a small data class saying what's wrong, with the expected and actual values a message needs. No exceptions, no annotations, no reflection beyond a property's name.
- **Checks chain with kotlin-result's `andThen`**, so a value type's factory is a few lines, as `Sku.of` is: `maxLength(value, 64).andThen { matches(value, FORMAT) }.map(::Sku)`.
- **Errors are data, not messages.** The caller owns the wording, so an error holds only what's needed to write one, such as `MaxLengthExceeded(expected, actual)`. Commerce turned them into API problems with a stable code and the field's path.
- **`FieldInvalid` says which field an error is about**, and nests, so an error in the Spanish name is `FieldInvalid("translations", FieldInvalid("es", FieldInvalid("name", Required)))`, which reads as `translations.es.name`.
- **`Product::sku.field(check)` tags a check with a property's name.** Starting from the `KProperty` means renaming the property can't break it, and getting the `Field<T>` first fixes its type before the check is seen, so a check of the wrong type doesn't compile. A function taking both at once would let Kotlin widen them to a type they share.
- **`collect` runs every check and reports every error**, so a form can mark every wrong field at once. It takes a list, and has overloads for 2 to 20 checks that hand each value to the collector with its own type.
- **Several errors travel as one** (`ValidationErrors`), so that a value with fields of its own can be collected with others, and `collect` spreads them out again.

## What we change

Commerce's module served one application, and some of its choices only work there. These are the known differences, each with its item below.

- `ValidationError` is a sealed interface, so no other module can add an error. A library's users must be able to (#4).
- `ValidationErrors` is a wrapper that "never reaches a result", which is a promise only the code keeps, and `forField`, `asOneError` and the `@JvmName` overload exist to move between one error and several (#4).
- The `collect` overloads are 1,161 lines written by hand, each casting to `Any` and back. They should be generated, or replaced by something kotlin-result now has (#6).
- Turning nested `FieldInvalid` into paths such as `translations.es.name` was done by hand in commerce's HTTP layer. Every user would write it again, so the library should (#7).
- The checks were the ones commerce needed. A library needs the obvious set around them, such as `minLength` beside `maxLength` (#8 to #11).

## In progress

### #1. Building the first version

**In progress** · Everything

The order to build in. Each step is its own item, and the steps before #4 settle what the rest depend on. Tick a step off here, and delete its item, when it's done. Publishing (#13) isn't part of the first version.

- [x] Answer the questions to decide (2026-12-10, recorded in [Decisions so far](#decisions-so-far))
- [ ] #2 The build
- [ ] #3 The agent setup
- [ ] #4 The error model
- [ ] #5 Fields
- [ ] #6 Collecting errors
- [ ] #7 Error paths
- [ ] #8 String checks
- [ ] #9 Number checks
- [ ] #10 Collection and map checks
- [ ] #11 Parsing checks
- [ ] #12 README and docs

## Planned

### #2. The build

**Planned** · Build

A single-module Gradle build in Kotlin DSL, for the JVM only, with group `io.dfox`, artifact `functional-validation` and package `io.dfox.validation`, with a version catalog in `gradle/libs.versions.toml`. No `build-logic` until there's a second module. The settings that made commerce safe carry over, each with a comment saying why:

- Kotlin on the JVM toolchain 21, `allWarningsAsErrors`, and `-Xreturn-value-checker=full`, so a dropped `Result` fails the build.
- `explicitApi()`, since a library's public API should be chosen, not fallen into.
- kotlin-result as an `api` dependency, since every public signature exposes it.
- `kotlin.test` on JUnit 5.
- Dokka with `failOnWarning` and `reportUndocumented`, so a missing KDoc or a broken link fails.
- JaCoCo or Kover with a coverage threshold in `check`.
- Konsist for the rules the compiler can't check, in a `SourceRulesTest` (#3).
- The binary-compatibility validator, so a change to the public API shows up in review as a change to the API dump.
- A GitHub Actions workflow running `./gradlew check` and Dokka on every push and pull request.

### #3. The agent setup

**Planned** · Agents

Written fresh, following commerce's shape:

- `CLAUDE.md` with a base prompt saying what the library is, its core rules (recoverable failures are `Result`s, no exceptions for invalid input, never unwrap in main code, never drop a `Result`, errors are data), the working practices (run `./gradlew check`, work from this file, commit messages), and focused prompts on KDoc and code style.
- `.claude/skills/writing-tests/SKILL.md` for how checks are tested: every check's pass and each way it fails, exact error values, edge cases named in the test.
- `.claude/skills/adding-a-check/SKILL.md` for the recipe every check follows: the error data class with the values a message needs, the function, KDoc, tests, and a line in the docs.
- `SourceRulesTest` enforcing what's written in `CLAUDE.md` where Konsist can: no `unwrap` or `expect` in main code, every error is a data class or data object implementing `ValidationError`, every public check returns a `Result`, test names are sentences.
- `.claude/settings.json` allowing the read-only Gradle and git commands an agent runs all the time.

### #4. The error model

**Planned** · Errors

`ValidationError` becomes an open interface, so users can add their own, and the library has no type parameter for the error type. `FieldInvalid` stays, nesting as before. Several errors are carried by a non-empty list type of our own, with a name still to choose, such as `Invalid`, holding at least one `ValidationError`. Every multi-field check returns it, and it replaces commerce's `ValidationErrors`, `asOneError` and the `@JvmName` overload of `forField`. Every built-in error is a data class or data object with the values a message needs, and none holds a message.

### #5. Fields

**Planned** · Errors · waits on #4

`KProperty<T>.field` and `Field<T>`, as in commerce, with the reason for getting the `Field` first in its KDoc. A `field(name, check)` for a name that isn't a property, such as a map's key or a query parameter. Tagging a result that holds several errors tags each, as `forField` did, and keeps them in the non-empty list type from #4.

### #6. Collecting errors

**Planned** · Errors · waits on #4

`collect` over a list, and typed overloads, each accepting a check that returns one error or the non-empty list type from #4, for 2 to 20 checks. kotlin-result has `zipOrAccumulate`, which accumulates errors for a few results. Check how far it goes and whether `collect` can be built on it. Whatever covers the larger counts should be generated by a Gradle task into the build directory, or written once with a script and checked in with a test that it's up to date, rather than kept by hand, and without casting to `Any`. Nested errors are spread out, as commerce does, so a result never holds a group inside a group.

### #7. Error paths

**Planned** · Errors · waits on #4

A function that turns an error, or several, into a flat list of each leaf error with its path, such as `["translations", "es", "name"]` with `Required`, so a caller can write `translations.es.name` or a JSON pointer as it likes. Commerce did this by hand in `FieldProblem.toApi`. The path is a list, not a string, so the library doesn't pick the separator.

### #8. String checks

**Planned** · Checks

`required` (trims, and refuses what's left empty), `maxLength`, `minLength`, `length` in a range, `matches` a pattern. Decide whether length counts characters or code points, and say so in the KDoc.

### #9. Number checks

**Planned** · Checks

Generic over `Comparable`: `min`, `max`, `between`. Signs: `notNegative`, `positive`. For `BigDecimal`: `maxDecimalPlaces` and `maxWholeDigits`, with commerce's edge cases (trailing zeros don't count, an exponent does). `money` against a `Currency`, with commerce's limit on whole digits so `1e1000000000` can't take a huge amount of memory.

### #10. Collection and map checks

**Planned** · Checks

`containsKey`, `uniqueKey`, `notEmpty`, `maxSize`, `minSize`, and checking every element of a list or every value of a map, tagging each error with its index or key, so a path reads `items.2.quantity`.

### #11. Parsing checks

**Planned** · Checks

Checks that read a string into a type: `uuid`, `languageTag` (strict, unlike `Locale.forLanguageTag`), `hasLanguage`, and probably `int`, `long`, `decimal`, `currency` and `instant`. Each refuses rather than quietly reading part of its input.

### #12. README and docs

**Planned** · Docs

The README says what the library is for and shows a value type's factory and a multi-field `collect` in a few lines each. `docs/` explains the design: why checks return `Result`s, why errors are data, why `field` starts from a property, how several errors are collected, and how to turn errors into an API's answer. Dokka builds the API docs from KDoc, with each package described in `module.md`.

## Proposed

### #13. Publishing

**Proposed** · Build

Not part of the first version. Don't add publishing until the user says the library is mature. When it is, it would be `maven-publish` with sources and KDoc jars, a POM naming the Apache 2.0 licence, and somewhere to publish to, still to choose: Maven Central needs the `io.dfox` namespace verified and signed artifacts. Releases would be tagged, and CI would publish from a tag.

**Decisions.** *2026-12-10: nothing is published until the library is mature.*

### #20. Checking nullable values

**Proposed** · Checks

`notNull` turning a `T?` into a `T` or a `Required`, and a way to run a check only when a value is present, so an optional field doesn't need an `if` around its check.

### #21. A builder for multi-field checks

**Proposed** · Errors

Something such as `validate { val sku = Product::sku.field(Sku.of(sku)).bind() ... }` that accumulates errors rather than stopping at the first, as kotlin-result's `binding` does. It would remove the limit on the number of fields `collect` has, but accumulating needs every value after a failure to be a placeholder, which is hard to make safe. Worth trying only after #6.

### #22. Checks that suspend

**Proposed** · Checks

Checks that need I/O, such as a SKU that must be unique. kotlin-result-coroutines would be the base. Commerce kept such checks in its services, not its validation, which may be the right answer here too.

## Out of scope

### #23. Messages and translations

**Out of scope** · Errors

Errors hold no messages. The caller owns the wording, and its language, as commerce's frontend did. The library only makes sure each error holds the values a message needs.
