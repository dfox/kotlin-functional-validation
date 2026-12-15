# Plan

This file holds everything that isn't built yet: work in progress, what's planned or proposed, the questions still to decide, and what's out of scope. `README.md` describes only what the library does now, so when an item here is done, it leaves this file and its result goes into the README.

The library starts from the design of `commerce-validation`, the validation module of the commerce application (`../commerce/commerce-validation`). We take its ideas, not its code: each piece is written again here, with its tests, and changed where a general library needs something a single application didn't.

## How to work from this file

This section is for agents as much as people. Read it, and the base prompt in `CLAUDE.md` once it exists, before starting on an item.

**Every item has a number**, such as #4, and a status. Numbers are never reused, so a reference to one stays unambiguous. The next free number is **#29**.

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

**Finishing an item.** Delete it rather than marking it done: the README describes the result, and git keeps the history. Update `README.md`, and run `./gradlew check`.

**Finding a gap.** Anything found but not fixed gets a new item, with the next free number, in the section for its area. Update the next free number above.

**Each item says** its status and area on the line under its heading, what it's about and why it matters, a direction if there is one, and any decisions made.

## Decisions so far

- *2026-12-10*: the library is built on [kotlin-result](https://github.com/michaelbull/kotlin-result). Every check returns its `Result`, and the library adds nothing that kotlin-result already has.
- *2026-12-10*: the design follows `commerce-validation`, but nothing is copied over wholesale. Each piece is rewritten, with its tests and KDoc, as it's reached in the plan.
- *2026-12-10*: the repository is set up for agents from the start, as commerce is, with `CLAUDE.md`, this file and skills in `.claude/skills/`, written fresh for a library rather than copied from an application.
- *2026-12-10*: the group is `io.dfox`, the artifact `functional-validation`, and the package `io.dfox.validation`.
- *2026-12-10*: JVM only for now. Everything that needs `java.*`, such as `BigDecimal`, `Currency` and `Locale`, goes in files of its own, so a common core could be split out for Kotlin Multiplatform later without changing the API.
- *2026-12-10*: a check of one value returns one error. Several errors are carried by a non-empty list type of our own, which every multi-field check returns and `collect` accepts beside a single error. It replaces commerce's `ValidationErrors` wrapper, `asOneError` and the `@JvmName` overload of `forField`.
- *2026-12-10*: the non-empty list of errors is called `Invalid`. It and `ValidationError` are the two kinds of a sealed `ValidationFailure`, so `collect` can take either, and since `Invalid` isn't a `ValidationError`, a group of errors can't end up inside a `FieldInvalid` or another `Invalid`. `Invalid.of`, which makes one from a list and answers `null` for an empty one, is internal until a user needs it.
- *2026-12-10*: tagging with a field, through `User::name.field(check)` or `field(name, check)`, takes and returns any `ValidationFailure`, so one function handles one error and an `Invalid`, without commerce's `@JvmName` overload. The cost is that a tagged check's error type is `ValidationFailure`, not the narrower one it had, which `collect` doesn't mind. There's no `forField` extension as well, so there's one way to do it.
- *2026-12-10*: `collect` fails with an `Invalid`, and spreads an `Invalid` from a check among the other errors, so a collected check can be tagged with a field and collected again. The typed versions, for 2 to 20 checks, are written by `GenerateCollectOverloads` in `buildSrc` into `build/generated`, with a test of each. Each starts from its collector taking one value at a time and takes one `accumulate` step for each check, so there are no casts and no unchecked reads of a `Result`'s value.
- *2026-12-10*: no human-readable errors or i18n in the core. Messages and their translations will be a separate, optional module, added later (#23).
- *2026-12-10*: `failure.flatten()` turns any failure into a list of `ErrorAt(path, error)`, one for each error, in order. The path is a list of field names, outermost first, and empty for an error never tagged with a field. It's a list rather than a string, so the caller picks the separator, and it holds no text, so it stays in the core rather than the messages module (#23).
- *2026-12-10*: string lengths are counted in code points, so an emoji counts as one, with no normalizing first, so a letter and a separate accent count as two. The count is our own rather than Java's `codePointCount`, to keep the checks free of `java.*`, and a test holds it to Java's. `required` trims what Kotlin's `Char.isWhitespace` calls whitespace, which includes a non-breaking space. The string checks are `required`, `maxLength`, `minLength`, `length` in a range and `matches`, failing with `Required`, `MaxLengthExceeded`, `MinLengthNotMet`, `LengthOutOfRange` and `PatternMismatch`.
- *2026-12-10*: number bounds include their limit by default: `atLeast`, `atMost` and `between`, which takes a `ClosedRange` such as `1..10`. The exclusive ones have names of their own, `greaterThan` and `lessThan`, rather than a flag. They're `atLeast` and `atMost` rather than `min` and `max`, which read as `kotlin.math.min`. `Double` and `Float` have overloads that compare the numbers themselves, so NaN fails every bound and -0.0 equals 0.0, and Kotlin picks them over the generic ones. A NaN limit is a bug and throws. `notNegative` and `positive` cover `Int`, `Long`, `Double`, `Float`, `BigDecimal` and `BigInteger`, and `maxDecimalPlaces` and `maxWholeDigits` cover `BigDecimal`, in `Decimals.kt` beside the other checks that need `java.math`.
- *2026-12-11*: the collection checks are `notEmpty`, `maxSize`, `minSize` and `size` in a range, each for a `Collection` and for a `Map`, failing with `Empty`, `MaxSizeExceeded`, `MinSizeNotMet` and `SizeOutOfRange`, and each returning what it's given with its own type. `containsKey` fails with `KeyMissing`. Commerce's `uniqueKey`, which checked one key against the others, became `distinct` and `distinctBy` over the whole collection, failing with one `Duplicated` that lists each repeated element or key once, in the order it first appeared, as Hibernate Validator and YAVI report duplicates. `each` runs a check on every element of a list and `eachValue` on every value of a map, collecting every error, each tagged with its index or the key's `toString` as a field, so `flatten` gives paths such as `items`, `2`, `quantity`.
- *2026-12-11*: the parsing checks are `int` and `long` (`InvalidInteger`), `decimal` (`InvalidDecimal`), `uuid` (`InvalidUuid`), `languageTag` (`InvalidLanguageTag`), `hasLanguage` (`LanguageMissing`), `currency` (`UnknownCurrency`) and `instant` (`InvalidInstant`). None trims, so untidy input has `required` chained in front, and each refuses an empty string. `int`, `long` and `decimal` take ASCII digits with an optional leading `-` and nothing else: no `+`, as Guava refuses it, and no digits from other scripts, which Kotlin's `toIntOrNull` would quietly accept. Too big a number for the type is the same `InvalidInteger`. `decimal` takes no exponent, so `1E+1000000000` can't cost memory, and keeps the places it was written with. `uuid` takes any version and either case, but only the form with dashes. `languageTag` keeps the whole tag, extensions included, where commerce dropped them. `currency` takes an upper-case ISO 4217 code, from the JDK's data. `instant` needs an offset and refuses a date that doesn't exist. Each check that needs `java.*` is in a file of its own: `Locales.kt`, `Times.kt` and `Decimals.kt`.
- *2026-12-11*: `notNull(value)` is written rather than only documented, though it's kotlin-result's `toResultOr` with `Required`, since every other library has a check by that name. It fails with `Required`, so a missing value and a blank string read the same. `optional(value) { check }` runs a check only when a value isn't `null`, and gives `Ok(null)` when it is, which kotlin-result has nothing for: its `transpose` goes the other way. Only `null` counts as left out; a caller turns a blank string into `null` first, such as with `ifBlank { null }`.
- *2026-12-11*: the time checks are `past`, `pastOrPresent`, `future` and `futureOrPresent`, each for `Instant`, `LocalDate`, `LocalDateTime`, `OffsetDateTime` and `ZonedDateTime`, and each taking a `java.time.Clock` with no default. Not `LocalTime`, whose future wraps round at midnight. They fail with `NotPast`, `NotPastOrPresent`, `NotFuture` and `NotFutureOrPresent`, holding the time read from the clock as `expected`. Dates and local times are compared with now in the clock's zone, and times with an offset or zone as instants, so the same moment in two zones is equal. There's no `before` or `after` a given time, since `lessThan` and `greaterThan` already take any `Comparable`. They're in `Times.kt` beside `instant`, which moved there from `Instants.kt`.
- *2026-12-11*: the first version matches the checks other libraries share (#28). `oneOf` and `notOneOf` take a `Set` and fail with `NotOneOf` and `Forbidden`, each throwing for an empty set, in `Membership.kt`. `enumValue<E>(string)` needs the exact name of an entry and fails with `UnknownEnumValue`, listing every name. `localDate` reads ISO 8601 dates only, with no pattern, and refuses a day that doesn't exist, failing with `InvalidDate`. `negative` and `notPositive` finish the signs, for the same types, failing with `NotNegative` and `Positive`. `email` checks only how an address is written: dot-atom words before the `@`, with no quoted parts; a domain of labels that needn't have a dot, as Hibernate Validator allows `ada@localhost`; international domains through `java.net.IDN`, counted in their ASCII form; at most 254 characters, and 64 before the `@`; no IP address in brackets and no list of top-level domains. It fails with `InvalidEmail`, in `Emails.kt`.
- *2026-12-11*: the first version is finished (#1). The README lists every check with its error and shows a value type and a form, and `docs/` explains the design in six pages, read in order: always-valid values, checks returning results, errors as data, collecting errors, fields and paths, and answering an API request. Their examples were compiled and run before they were written in.
- *2026-12-11*: the first checks from #26. `startsWith`, `endsWith` and `contains` take `ignoreCase` as Kotlin's own functions do, throw for empty text, and fail with `PrefixMissing`, `SuffixMissing` and `SubstringMissing`. `multipleOf` takes `Int`, `Long`, `BigInteger` and `BigDecimal`, never `Double` or `Float`, needs a divisor above zero and fails with `NotMultipleOf`. The `BigDecimal` one compares by value and never divides, so a huge exponent costs nothing. `uri(string, schemes)` reads an absolute URI with `java.net.URI`, compares the scheme ignoring case, needs no host, and fails with `InvalidUri` or `SchemeNotAllowed`, throwing for an empty set of schemes. `ipAddress` reads IPv4 or IPv6 into an `InetAddress` from its own parse, never DNS, refusing leading zeros in IPv4, brackets, zones and prefix lengths, and fails with `InvalidIpAddress`. They're in `Strings.kt`, `Multiples.kt` with `Decimals.kt`, `Uris.kt` and `IpAddresses.kt`.
- *2026-12-13*: the docs compare the library with Kova, the closest in intent: both return the checked value and build an object only when it's valid. Kova keeps errors, paths and settings in a shared `Validation` context given through context parameters, where this library stays plain functions returning a `Result`, with no shared state, and settings such as a `Clock` passed as arguments.
- *2026-12-14*: `docs/` is folded into the README, which now holds the whole design, from always-valid values through to the comparison with Kova, saying each thing once.
- *2026-12-14*: `email` returns an `Email` rather than the string, since a checked address should be a type of its own, as the README's always-valid values say. It's the one value type the library defines, made only by `email` through an internal constructor, and a value class holding the address as given, with no change of case, whose `toString` is the address. It's not one of commerce's domain types, so the decision below still holds for those.
- *2026-12-10*: there's one open `ValidationError` interface, which a user's own errors implement, rather than a type parameter for any error type. Revisit only if someone needs otherwise.
- *2026-12-10*: nothing is published until the library is mature (#13).
- *2026-12-15*: the library is ready to publish, to Maven Central (#13).
- *2026-12-10*: coverage is measured with Kover rather than JaCoCo, since it understands Kotlin's inline functions, which kotlin-result and our checks lean on. The public API is checked with the Kotlin Gradle plugin's own ABI validation, which replaces the separate binary-compatibility validator.
- *2026-12-10*: commerce's domain types don't come across, such as `Sku` or `Product`. The library holds checks and errors, and its examples and tests use neutral types of their own, such as a `Username` or a `User`. That includes `Money`: the library has no money type of its own (see below).
- *2026-12-11*: no money type of our own, following the other libraries. None of those surveyed defines one: Hibernate Validator and Valiktor check JavaMoney's `MonetaryAmount` (and Valiktor Joda-Money's `Money`) from another library. Checks for an existing money type would come later as a separate, optional module (#24), so the core doesn't depend on a money library. The core's `BigDecimal` checks, `maxDecimalPlaces`, `maxWholeDigits` and the signs and bounds, already cover an amount held as a number.
- *2026-12-10*: commerce doesn't move onto this library for now, and the two stay separate. So we're free to rename and reshape anything from commerce, and the first version doesn't have to cover everything commerce uses.

## What we keep from commerce-validation

This is the design we start from, so a later session doesn't have to read commerce to know it. Commerce doesn't use this library and stays separate, so names and shapes here can change wherever there's a reason.

- **A check is a plain function** that takes a value and returns `Result<T, SomeError>`: the value, sometimes cleaned up (`required` trims it), or a small data class saying what's wrong, with the expected and actual values a message needs. No exceptions, no annotations, no reflection beyond a property's name.
- **Checks chain with kotlin-result's `andThen`**, so a value type's factory is a few lines, such as a `Username`'s: `maxLength(value, 32).andThen { matches(value, FORMAT) }.map(::Username)`.
- **Errors are data, not messages.** The caller owns the wording, so an error holds only what's needed to write one, such as `MaxLengthExceeded(expected, actual)`. Commerce turned them into API problems with a stable code and the field's path.
- **`FieldInvalid` says which field an error is about**, and nests, so an error in the Spanish name is `FieldInvalid("translations", FieldInvalid("es", FieldInvalid("name", Required)))`, which reads as `translations.es.name`.
- **`User::name.field(check)` tags a check with a property's name.** Starting from the `KProperty` means renaming the property can't break it, and getting the `Field<T>` first fixes its type before the check is seen, so a check of the wrong type doesn't compile. A function taking both at once would let Kotlin widen them to a type they share.
- **`collect` runs every check and reports every error**, so a form can mark every wrong field at once. It takes a list, and has overloads for 2 to 20 checks that hand each value to the collector with its own type.
- **Several errors travel as one** (`ValidationErrors`), so that a value with fields of its own can be collected with others, and `collect` spreads them out again.

## What we change

Commerce's module served one application, and some of its choices only work there. These are the known differences, each with its item below.

- `ValidationError` is a sealed interface, so no other module can add an error. A library's users must be able to. Done: `ValidationError` is open.
- `ValidationErrors` is a wrapper that "never reaches a result", which is a promise only the code keeps, and `forField`, `asOneError` and the `@JvmName` overload exist to move between one error and several. Done: `Invalid` replaces them, and tagging and collecting take either.
- The `collect` overloads are 1,161 lines written by hand, each casting to `Any` and back. Done: they're generated, since kotlin-result's `zipOrAccumulate` can't replace them.
- Turning nested `FieldInvalid` into paths such as `translations.es.name` was done by hand in commerce's HTTP layer. Every user would write it again, so the library should. Done: `flatten`.
- The checks were the ones commerce needed. A library needs the obvious set around them, such as `minLength` beside `maxLength` (#8 to #11).

## What kotlin-result already gives us

We read kotlin-result 2.3.1, the latest release, on 2026-12-10, to find what the library doesn't need to write. The rule is to use kotlin-result wherever it does the job, and write our own only where it doesn't.

| We need | kotlin-result has | Use it? |
|---|---|---|
| Chaining checks | `andThen`, `map`, `mapError` | Yes, as commerce does |
| A check that refuses a value meeting a condition | `toErrorIf` and `toErrorUnless`, as in `Ok(string).toErrorIf({ it.length > max }) { MaxLengthExceeded(max, it.length) }` | Yes, in place of commerce's `if`/`else` returning `Ok` or `Err` |
| Reading something that answers `null` for bad input | `toResultOr`, as in `Uuid.parseOrNull(string).toResultOr { InvalidUuid(string) }` | Yes |
| A value that's ok but null | `toErrorIfNull` | No: `notNull` wraps `toResultOr` instead, since its input is a plain `T?`, not a `Result` |
| Collecting every error from a list | `allOk`, `filterOk`, `filterErr`, `partition` | Yes, `filterOk` and `filterErr` inside `collect` |
| Collecting every error from typed checks | `zipOrAccumulate`, 2 to 5 checks only | No. It stops at 5 checks, returns a plain `List`, doesn't spread an `Invalid` out, and takes each check as a lambda for no gain |
| Reading something that throws for bad input | `runCatching`, which catches every `Throwable` | No. It would turn a bug into a validation error. Catch only the exception that means bad input, as `languageTag` does |
| Accumulating in a block | `binding`, which stops at the first error | No, it can't accumulate (#21) |
| A non-empty list, field paths, the checks themselves | Nothing | We write these |

## In progress

### #13. Publishing

**In progress** · Build

The library is published to Maven Central as `io.dfox:functional-validation`. The build is set up: the `com.vanniktech.maven.publish` plugin makes the sources jar, a Javadoc jar from Dokka and the POM, and signs them, and `.github/workflows/publish.yml` uploads a release when a tag such as `v0.1.0` is pushed, taking the version from the tag. What's left needs the user's accounts.

- [x] Build: plugin, POM, sources and Javadoc jars, signing, version from the tag
- [x] CI: a workflow that runs `check` and uploads on a `v*` tag
- [x] Claim the `io.dfox` namespace on central.sonatype.com, verified with a DNS TXT record
- [x] Make a GPG signing key and send its public key to a keyserver, such as keys.openpgp.org
- [x] Generate a user token on the Central Portal
- [x] Add the GitHub secrets `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` (the token), `SIGNING_KEY` (the ASCII-armored private key) and `SIGNING_KEY_PASSWORD`
- [ ] Push the tag `v0.1.0`, check the upload in the Central Portal and publish it there
- [ ] Add how to depend on the library to the README, once it's on Maven Central, and delete this item

**Decisions.** *2026-12-10: nothing is published until the library is mature.* *2026-12-15: publish to Maven Central through the Central Portal, with the `com.vanniktech.maven.publish` plugin, since plain `maven-publish` can't upload to the Portal. A release's version comes from its tag, passed as `-PreleaseVersion`, and builds without one are `0.1.0-SNAPSHOT`. CI uploads a release but doesn't publish it: that's done by hand in the Portal, since a published release can't be changed or removed.*

## Planned

Nothing is planned. Pick from [Proposed](#proposed) with the user.

## Proposed

### #23. Messages and translations, as a separate module

**Proposed** · Messages · later

The library stays free of human-readable text and of i18n: errors hold the values a message needs, and never the message. Turning errors into text, and translating it, would come later as a separate, optional module, such as `functional-validation-messages`, that a user adds only if they want it. The core never depends on it, and nothing in the core is shaped for it beyond what errors already hold. Don't build any of it, or add messages, locales or resource bundles to the core, until the user asks.

**Decisions.** *2026-12-10: no human-readable errors in the core for now. Messages and i18n will be a separate, optional module, added later.*

### #24. Money checks, as a separate module

**Proposed** · Checks · later

The library has no money type of its own. As Valiktor's `valiktor-javamoney` and `valiktor-jodamoney` modules did, checks for an existing money type would go in a separate, optional module, such as `functional-validation-javamoney`, which a user adds only if they use that library. The core never depends on it. Not part of the first version, and don't build it until the user asks.

What it might hold, from Valiktor and Hibernate Validator's `@Currency`: the amount's currency is one of a list, or isn't (`CurrencyNotAllowed(expected, actual)`); the amount has no more decimal places than its currency allows, which is the useful part of commerce's `money` check; and the signs, bounds and digit counts, by reusing the core's `BigDecimal` checks on the amount rather than writing them again. Questions for when it's picked up:

- **Which library.** JavaMoney (JSR 354, with Moneta as its usual implementation) is what Hibernate Validator supports. Joda-Money is smaller and also common. One module for each, or JavaMoney only.
- **Comparing across currencies.** `MonetaryAmount.compareTo` throws for amounts in different currencies, so a bound in another currency needs an error such as `CurrencyMismatch` rather than a throw.
- **Currencies with no fixed number of decimal places**, such as gold (`XAU`), whose `defaultFractionDigits` is -1: refuse them, or take the places from the caller.

**Decisions.** *2026-12-11: no money type of our own, following the other libraries. Money checks would be an optional module for an existing money library. This replaces the earlier plan for a `Money` type in the core.*

### #21. A builder for multi-field checks

**Proposed** · Errors

Something such as `validate { val name = User::name.field(Username.of(name)).bind() ... }` that accumulates errors rather than stopping at the first, as kotlin-result's `binding` does. It would remove the limit on the number of fields `collect` has, but accumulating needs every value after a failure to be a placeholder, which is hard to make safe. Worth trying only after #6.

### #22. Checks that suspend

**Proposed** · Checks

Checks that need I/O, such as a username that mustn't already be taken. kotlin-result-coroutines has `runSuspendCatching` and operators on `Flow`, but nothing for accumulating errors, so it wouldn't give us much. 

### #26. More checks from other libraries

**Proposed** · Checks

A survey of about twenty Java and Kotlin libraries in December 2026 lists the checks they have that we don't, each with the libraries that have it and the decisions it needs. It's in `reports/JVM validation library checks.md`, with sources in `research_notes/`. Of its common ones, the string, multiple, URI and IP address checks are built. Those left are check digits such as Luhn and ISBN, `exactLength`, `allowedCharacters`, `boolean`, `double`, `hostname`, `countryCode`, `finite`, `equalTo`, and readers for the other `java.time` types. Pick which to build. Checks that need data that changes, such as a list of top-level domains, IBAN formats, card prefixes or phone numbering, stay out or take the data from the caller.

### #27. Reading stored values back

**Proposed** · Docs

A value type built only through its factory can't be read back from a database if its rules have got stricter since the value was saved, such as a maximum length lowered from 64 to 32. The README's "Keeping values valid" says to only loosen a factory's rules, or to give the type a second way in for stored data. Decide whether the library should offer anything more, such as a fuller pattern, or whether that's enough.

## Out of scope

Nothing has been decided against yet.
