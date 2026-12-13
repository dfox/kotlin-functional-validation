# Kotlin Functional Validation

A small Kotlin library of validation checks that return a [kotlin-result](https://github.com/michaelbull/kotlin-result) `Result`. You give a check the raw input, and it gives you back the value, sometimes cleaned up, or an error saying what's wrong. Chain a few checks with `andThen` and you have a value type that can only be built when it's valid. Run the checks of a whole form with `collect` and you hear about every field that's wrong at once, not only the first.

## A value that's always valid

Here's a username that must be there, at most 32 characters, and only lowercase letters, digits and underscores. The constructor is private, so `Username.of` is the only way to get one.

```kotlin
@ConsistentCopyVisibility
data class Username private constructor(val value: String) {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")

        fun of(value: String): Result<Username, ValidationError> =
            required(value)
                .andThen { trimmed -> maxLength(trimmed, 32) }
                .andThen { trimmed -> matches(trimmed, FORMAT) }
                .map(::Username)
    }
}
```

`required` trims the string and refuses one with nothing left, so the checks after it see the trimmed value. The chain stops at the first check that fails, and its error says what went wrong, such as `MaxLengthExceeded(expected = 32, actual = 40)`.

## Every problem with a form at once

A sign-up form has a username, an email address, an age and an optional nickname. `collect` runs every check, tags each error with its field, and builds the `SignUp` only if they all pass.

```kotlin
data class SignUp(val username: Username, val email: String, val age: Int, val nickname: String?)

fun signUp(form: SignUpForm): Result<SignUp, Invalid> =
    collect(
        SignUp::username.field(Username.of(form.username)),
        SignUp::email.field(email(form.email)),
        SignUp::age.field(int(form.age).andThen { age -> atLeast(age, 18) }),
        SignUp::nickname.field(optional(form.nickname) { nickname -> maxLength(nickname, 20) }),
        ::SignUp
    )
```

If the username is blank, the email is `ada` and the age is `17`, the result is an `Invalid` holding all three errors. `flatten` turns it into a list of each error and the path of fields it's about, ready to show beside each field or to send back from an API:

```kotlin
signUp(form).onErr { invalid ->
    invalid.flatten().forEach { (path, error) -> println("${path.joinToString(".")}: $error") }
}
// username: Required
// email: InvalidEmail(actual=ada)
// age: BelowMinimum(expected=18, actual=17)
```

Errors are data, never messages, so the wording and its language are yours. The [docs](#further-reading) explain how to turn them into messages or an API's response.

## The checks

Each check takes the value first and what it's checked against after, and fails with the error in the second column, which holds what a message needs.

### Presence and strings

| Check | Fails with |
|---|---|
| `notNull(value)` | `Required` |
| `optional(value) { check }` runs `check` only when the value isn't `null` | whatever `check` fails with |
| `required(string)` trims it and needs something left | `Required` |
| `maxLength(string, length)`, `minLength(string, length)` | `MaxLengthExceeded`, `MinLengthNotMet` |
| `length(string, range)` | `LengthOutOfRange` |
| `matches(string, regex)` needs the whole string to match | `PatternMismatch` |
| `startsWith(string, prefix)`, `endsWith(string, suffix)` | `PrefixMissing`, `SuffixMissing` |
| `contains(string, substring)` | `SubstringMissing` |
| `email(string)` | `InvalidEmail` |

Lengths are counted in code points, so an emoji counts as one character, as a person would count it. `startsWith`, `endsWith` and `contains` mind case unless given `ignoreCase = true`, as Kotlin's own functions do.

### Numbers and comparisons

| Check | Fails with |
|---|---|
| `atLeast(value, min)`, `atMost(value, max)` | `BelowMinimum`, `AboveMaximum` |
| `between(value, range)`, as in `between(age, 18..120)` | `OutOfRange` |
| `greaterThan(value, limit)`, `lessThan(value, limit)` | `NotGreaterThan`, `NotLessThan` |
| `positive(value)`, `notNegative(value)` | `NotPositive`, `Negative` |
| `negative(value)`, `notPositive(value)` | `NotNegative`, `Positive` |
| `maxDecimalPlaces(decimal, places)` | `MaxDecimalPlacesExceeded` |
| `maxWholeDigits(decimal, digits)` | `MaxWholeDigitsExceeded` |
| `multipleOf(value, divisor)`, as in `multipleOf(price, BigDecimal("0.05"))` | `NotMultipleOf` |
| `oneOf(value, allowed)`, `notOneOf(value, forbidden)` | `NotOneOf`, `Forbidden` |

The comparisons take anything `Comparable`, including dates and times. Bounds include their limit, except for `greaterThan` and `lessThan`. The checks of a `Double` or `Float` refuse NaN. The sign checks take `Int`, `Long`, `Double`, `Float`, `BigDecimal` and `BigInteger`, and `multipleOf` takes all of those but `Double` and `Float`, whose rounding would make `0.3` fail as a multiple of `0.1`.

### Collections and maps

| Check | Fails with |
|---|---|
| `notEmpty(collection)` | `Empty` |
| `maxSize(collection, size)`, `minSize(collection, size)` | `MaxSizeExceeded`, `MinSizeNotMet` |
| `size(collection, range)` | `SizeOutOfRange` |
| `distinct(collection)`, `distinctBy(collection) { key }` | `Duplicated`, listing what's repeated |
| `containsKey(map, key)` | `KeyMissing` |
| `each(list) { check }` | an `Invalid`, each error tagged with its index |
| `eachValue(map) { check }` | an `Invalid`, each error tagged with its key |

The size checks work on maps too, and give back what they were given with its own type.

### Reading strings into types

| Check | Returns | Fails with |
|---|---|---|
| `int(string)`, `long(string)` | `Int`, `Long` | `InvalidInteger` |
| `decimal(string)` | `BigDecimal` | `InvalidDecimal` |
| `uuid(string)` | `Uuid` | `InvalidUuid` |
| `enumValue<E>(string)` | an entry of `E` | `UnknownEnumValue` |
| `localDate(string)` | `LocalDate` | `InvalidDate` |
| `instant(string)` | `Instant` | `InvalidInstant` |
| `languageTag(string)` | `Locale` | `InvalidLanguageTag` |
| `hasLanguage(locale)` | the `Locale` | `LanguageMissing` |
| `currency(string)` | `Currency` | `UnknownCurrency` |
| `uri(string, schemes)`, as in `uri(link, setOf("https"))` | `URI` | `InvalidUri`, `SchemeNotAllowed` |
| `ipAddress(string)` | `InetAddress` | `InvalidIpAddress` |

These are strict. They read the whole string or refuse it, never part of it, and they don't trim, so chain `required` in front where the input may have spaces round it. Numbers take only the digits 0 to 9 and an optional leading minus, and a date that doesn't exist, such as 31 February, is refused rather than moved into March. `uri` and `ipAddress` only read the text, so neither connects to anything or asks DNS about a name.

### Times

| Check | Fails with |
|---|---|
| `past(value, clock)`, `pastOrPresent(value, clock)` | `NotPast`, `NotPastOrPresent` |
| `future(value, clock)`, `futureOrPresent(value, clock)` | `NotFuture`, `NotFutureOrPresent` |

They take an `Instant`, `LocalDate`, `LocalDateTime`, `OffsetDateTime` or `ZonedDateTime`, and a `Clock` to say when now is, so a test can fix it. Use them where input arrives, not in a value type's factory, since a date that's in the future today won't be next month.

### Your own checks

A check is just a function that returns a `Result`, so writing your own is a few lines, and kotlin-result has most of what you need. Give it an error of your own that implements `ValidationError`:

```kotlin
data class UsernameTaken(val actual: String) : ValidationError

fun available(username: Username, users: UserRepository): Result<Username, UsernameTaken> =
    Ok(username).toErrorIf({ users.exists(it) }) { UsernameTaken(it.value) }
```

`toErrorIf` and `toErrorUnless` refuse a value that meets a condition, and `toResultOr` turns a `null` into an error, which is how the library's own checks are written. Avoid kotlin-result's `runCatching` for input that throws when it's bad, since it catches every exception, bugs included. Catch only the one that means the input is bad.

## Further reading

The `docs/` folder explains the design, a page at a time, in this order.

- [Building values that are always valid](docs/always-valid-values.md) compares this approach with the other JVM libraries.
- [Compared with Kova](docs/compared-with-kova.md) looks at the library closest to this one, and how its shared context differs from plain functions.
- [Checks return results](docs/checks-return-results.md) says why a check never throws for bad input.
- [Errors are data](docs/errors-are-data.md) shows how to turn errors into messages.
- [Collecting every error](docs/collecting-errors.md) covers `collect` and rules across fields.
- [Fields and paths](docs/fields-and-paths.md) explains `field`, `each` and `flatten`.
- [Answering an API request](docs/api-responses.md) turns errors into a response.

The API docs are built from the KDoc with `./gradlew dokkaGenerate`, and `./gradlew serveDocs` serves them on port 8000.

## Building

`./gradlew check` runs the tests, the source rules, the coverage check and the check of the public API. The library is Apache 2.0 licensed.
