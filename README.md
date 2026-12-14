# Kotlin Functional Validation

Composable, railway-oriented validation functions for parsing input into always-valid values.

# Why?

Validation libraries typically check a value which already exists to ensure it holds some invariant(s). This is often done with annotations or some other mechanism. Here's an example of a signup form using Jakarta Bean Validation:

```kotlin
data class SignUp(
    @field:NotBlank @field:Size(max = 32) val username: String,
    @field:NotBlank @field:Email val email: String
)

val violations = validator.validate(SignUp(form.username, form.email))
```

This works, and is familiar, but it's possible for an invalid `SignUp` to exist. Nothing stops an invalid one from being passed somewhere before the validator runs, or without the validator running at all. Every function that takes a `SignUp` has to trust that someone checked it, or check it again. Nothing about the types ensure that it's valid. 

If an object can exist in a state in which its invariants don't hold, it invariably leads to bugs. 

Following a "parse don't validate" style, with strict invariants, reduces the possibility of error and often reduces duplicated code that checks the same values repeatedly. 

## Always valid values

At the most basic level, always valid values start with using types instead of primitives for values which need to hold some invariants. This not only ensures that when those values are used, they can be assumed to be correct, but also it can give those values important meaning in the domain. Kotlin has a nice feature called a value class which means that the compiler essentially erases the box. This means there is no additional memory allocation and you get the checks essentially for free. In other words, it's hard to find any drawbacks.

Using the signup example, we could create a Username type instead of using a primitive String. In the example, a Username must be not blank and have at most 32 characters which are only lowercase letters, digits or underscores. Let's see how this could be done using a simplistic example, where an init block checks the fields during construction:

```kotlin
value class Username private constructor(val value: String) {
    
    init {
        if (value.isBlank) {
            throw IllegalArgumentException("cannot be blank")
        }
        if (value.length > MAX_LENGTH) {
            throw IllegalArgumentException("cannot be more than $MAX_LENGTH characters in length")
        }
        if (!value.matches(FORMAT)) {
            throw IllegalArgumentException("must be only lowercase letters, digits or underscores")
        }
    }

    companion object {
        private val MAX_LENGTH = 32
        private val FORMAT = Regex("[a-z0-9_]+")
    }
}
```

This works, but it can be improved. Firstly, the errors are a single exception type: `IllegalArgumentException`. It would be better if we could use some exception types to both describe the error, but also provide information about why it failed without needing to parse a magic string. Also, it's possible to subvert the checks using the `copy` constructor, but we'll accept that for now.

```kotlin
data object CannotBeBlank : Exception("Cannot be blank")

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : Exception("cannot be more than $expected characters in length but was $actual")

public data class PatternMismatch(
    val expected: String,
    val actual: String
) : Exception("must match pattern $expected but was $actual")

value class Username(val value: String) {
    
    init {
        if (value.isBlank) {
            throw CannotBeBlank()
        }
        if (value.length > MAX_LENGTH) {
            throw MaxLengthExceeded(MAX_LENGTH, value.length)
        }
        if (!value.matches(FORMAT)) {
            throw PatternMismatch(FORMAT, value)
        }
    }

    companion object {
        private val MAX_LENGTH = 32
        private val FORMAT = Regex("[a-z0-9_]+")
    }
}
```

This works, but because the checks are done in the init block, we have to use exceptions. Exceptions are commonly used on the JVM for things like this, but they have some drawbacks. The biggest one is that exceptions stop the execution where they are thrown and continue it at a different part of the code. This can often obscure the program's logic. There is a performance cost as well, but that's negligible. 

If we don't want to use exceptions, we could use return values. To do this, we'll need a factory function instead of the init block. To ensure that the instance cannot be created without calling the factory, we'll make the constructor private. We'll also use the `@ConsistentCopyVisibility` annotation to ensure the `copy` constructor can't be used to subvert the checks. Finally, we'll use a sealed type so we can return either the Username or one of the error types. A sealed type helps the compiler ensure all error types are handled. 

```kotlin
sealed interface UsernameResult

data object CannotBeBlank : UsernameResult

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : UsernameResult

public data class PatternMismatch(
    val expected: String,
    val actual: String
) : UsernameResult

@ConsistentCopyVisibility
data class Username private constructor(val value: String) : UsernameResult {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private val MAX_LENGTH = 32
        
        fun of(value: String): UsernameResult =
            if (value.isBlank) {
                CannotBeBlank
            }
            else if (value.length > MAX_LENGTH) {
                MaxLengthExceeded(MAX_LENGTH, value)
            }
            else if (!value.matches(FORMAT)) {
                PatternMismatch(FORMAT.pattern, value)
            }
            else {
                Username(value)
            }
        }
    }
}
```

We've now achieved good type safety and an always valid value. Unfortunately now the error types and the value type implement `UsernameResult`. Using return values in this way is good practice, but it tends to produce an explosion of types. Java and Kotlin don't have union types. Because of this, it's not possible to reuse the error types for other classes. 

There is another way to achieve a union type: with a discriminated union. This will allow us to create a common set of reusable error types and remove the requirement that the value object implements the root type.

The `kotlin-result` library provides the `Result` class which is a discriminated union:

```kotlin
sealed interface ValidationError

data object CannotBeBlank : ValidationError

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

public data class PatternMismatch(
    val expected: String,
    val actual: String
) : ValidationError

@ConsistentCopyVisibility
data class Username private constructor(val value: String) {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private val MAX_LENGTH = 32

        fun of(value: String): Result<Username, ValidationError> =
            if (value.isBlank) {
                Err(CannotBeBlank)
            }
            else if (value.length > MAX_LENGTH) {
                Err(MaxLengthExceeded(MAX_LENGTH, value))
            }
            else if (!value.matches(FORMAT)) {
                Err(PatternMismatch(FORMAT.pattern, value))
            }
            else {
                Ok(Username(value))
            }

    }
}
```

Better, but we can take things a step further by leveraging the monadic behavior of `Result`. The error types are left out here for brevity, but we'll add some reusable validation functions:

```kotlin
fun required(string: String): Result<String, Required> =
    Ok(string.trim()).toErrorIf({ trimmed -> trimmed.isEmpty() }) { Required }

fun maxLength(string: String, length: Int): Result<String, MaxLengthExceeded> {
    require(length >= 0) { "A maximum length can't be negative: $length" }
    val actual = string.codePointLength()
    return Ok(string).toErrorIf({ actual > length }) { MaxLengthExceeded(length, actual) }
}

fun matches(string: String, pattern: Regex): Result<String, PatternMismatch> =
    Ok(string).toErrorUnless({ pattern.matches(it) }) { PatternMismatch(pattern.pattern, string) }

@ConsistentCopyVisibility
data class Username private constructor(val value: String) {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private val MAX_LENGTH = 32

        fun of(value: String): Result<Username, ValidationError> =
            required(value)
                .andThen { trimmed -> maxLength(trimmed, MAX_LENGTH) }
                .andThen { trimmed -> matches(trimmed, FORMAT) }
                .map(::Username)
    }
}
```

The code is clear and concise and performs the same as the previous examples. An interesting feature is also added here. The `required` function not only checks that the string is not blank, but it trims it, passing on the trimmed value. So we not only have a way to check values, but also _transform_ them. 

## Complex types

When instantiating a complex type, we'd like the ability to accumulate all of the errors which occurred during construction, rather than short-circuiting on the first error. Consider the original example, which is a signup form from an API request. We'd like to parse both the username and email from strings into types from the API request, which could have been created from some submitted JSON. The SignUp will be valid, because it can only be created from valid values. 

This library also includes a `collect` function, which takes 1-20 `Result`s, and a function, producing the result of the function if all the `Result`s are `Ok`, or an `Invalid` containing all of the error values found. 

```kotlin
data class SignUpInput(
    val username: String,
    val email: String
)

data class SignUp(val username: Username, val email: Email)

fun signUp(form: SignUpForm): Result<SignUp, Invalid> =
    collect(
        SignUp::username.field(Username.of(form.username)),
        SignUp::email.field(email(form.email)),
        ::SignUp
    )
```

If the username is blank and the email is `ada`, the result is an `Invalid` holding both errors. `flatten` turns it into a list of each error with the path of the corresponding fields. Because every error is a simple data structure, there's full flexibility on how to transform them for your use case.

```kotlin
signUp(form).onErr { invalid ->
    invalid.flatten().forEach { (path, error) -> println("${path.joinToString(".")}: $error") }
}
// username: Required
// email: InvalidEmail(actual=ada)
```

`collect` is also fully type safe, so if you use the `.field` extension function with the `KProperty` of the field type, it will ensure that the `Result` argument types match, also reducing the possibility of errors. 

## The checks

Each check takes the value first and what it's checked against after, and fails with the error in the second column, which holds what a message needs.

### Presence and strings

| Check | Fails with |
|---|---|
| `notNull(value)` | `Required` |
| `optional(value) { check }` runs `check` only when the value isn't `null` | whatever `check` fails with |
| `required(string)` trims it and ensures it's not empty | `Required` |
| `maxLength(string, length)`, `minLength(string, length)` | `MaxLengthExceeded`, `MinLengthNotMet` |
| `length(string, range)` | `LengthOutOfRange` |
| `matches(string, regex)` ensures the string matches the regex | `PatternMismatch` |
| `startsWith(string, prefix)`, `endsWith(string, suffix)` | `PrefixMissing`, `SuffixMissing` |
| `contains(string, substring)` | `SubstringMissing` |
| `email(string)` | `InvalidEmail` |

Lengths are counted in code points, so an emoji counts as one character. `startsWith`, `endsWith` and `contains` mind case unless given `ignoreCase = true`.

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

The size checks work on maps too.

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

Parsing is strict, so chain `required` in front where the input may have spaces round it. Numbers take only the digits 0 to 9 and an optional leading minus, and a date that doesn't exist, such as 31 February, is refused rather than moved into March. `uri` and `ipAddress` only read the text, so neither connects to anything or asks DNS about a name.

### Times

| Check | Fails with |
|---|---|
| `past(value, clock)`, `pastOrPresent(value, clock)` | `NotPast`, `NotPastOrPresent` |
| `future(value, clock)`, `futureOrPresent(value, clock)` | `NotFuture`, `NotFutureOrPresent` |

They take an `Instant`, `LocalDate`, `LocalDateTime`, `OffsetDateTime` or `ZonedDateTime`, and a `Clock` to say when now is.

### Your own checks

A check is just a function that returns a `Result`, so writing your own is a few lines. `kotlin-result` has most of what you need. Give it an error of your own that implements `ValidationError`:

```kotlin
data class UsernameTaken(val actual: String) : ValidationError

fun available(username: Username, users: UserRepository): Result<Username, UsernameTaken> =
    Ok(username).toErrorIf({ users.exists(it) }) { UsernameTaken(it.value) }
```

`toErrorIf` and `toErrorUnless` refuse a value that meets a condition, and `toResultOr` turns a `null` into an error, which is how the library's own checks are written. Avoid kotlin-result's `runCatching` for input that throws when it's bad, since it catches every exception, bugs included. Catch only the one that means the input is bad.

## Further reading

The `docs/` folder explains the design, a page at a time, in this order.

- [Compared with Kova](docs/compared-with-kova.md) looks at the library closest to this one, and how its shared context differs from plain functions.
- [Errors are data](docs/errors-are-data.md) shows how to turn errors into messages.
- [Collecting every error](docs/collecting-errors.md) covers `collect` and rules across fields.
- [Fields and paths](docs/fields-and-paths.md) explains `field`, `each` and `flatten`.
- [Answering an API request](docs/api-responses.md) turns errors into a response.

The API docs are built from the KDoc with `./gradlew dokkaGenerate`, and `./gradlew serveDocs` serves them on port 8000.

## Building

`./gradlew check` runs the tests, the source rules, the coverage check and the check of the public API. The library is Apache 2.0 licensed.
