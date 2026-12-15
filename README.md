# Kotlin Functional Validation

Composable, railway-oriented validation functions for parsing input into always-valid values.

## Building

`./gradlew check` runs the tests, the source rules, the coverage check and the check of the public API. The API docs are built from the KDoc with `./gradlew dokkaGenerate`, and `./gradlew serveDocs` serves them on port 8000. The library is Apache 2.0 licensed.

A release is made by pushing a tag such as `v0.1.0`. CI runs the checks, then uploads the signed jars to Maven Central with the tag's version, where the release waits to be published from the Central Portal.

## Why?

Validation libraries typically check a value which already exists to ensure it holds some invariant(s). This is often done with annotations or some other mechanism. Here's an example of a sign-up form using Jakarta Bean Validation:

```kotlin
data class SignUp(
    @field:NotBlank @field:Size(max = 32) val username: String,
    @field:NotBlank @field:Email val email: String
)

val violations = validator.validate(SignUp(form.username, form.email))
```

This works, and is familiar, but it's possible for an invalid `SignUp` to exist. Nothing stops an invalid one from being passed somewhere before the validator runs, or without the validator running at all. Every function that takes a `SignUp` has to trust that someone checked it, or check it again. Nothing about the types ensures that it's valid.

If an object can exist in a state in which its invariants don't hold, it invariably leads to bugs.

Following a "parse don't validate" style, with strict invariants, reduces the possibility of error and often reduces duplicated code that checks the same values repeatedly.

## Always valid values

At the most basic level, always valid values start with using types instead of primitives for values which need to hold some invariants. Code that uses those values can assume they're correct, and the types give the values a meaning in the domain. Kotlin has a nice feature called a value class, where the compiler erases the box in most places. There's usually no extra allocation, so you get the checks almost for free. In other words, it's hard to find any drawbacks.

Using the sign-up example, we could create a Username type instead of using a primitive String. In the example, a Username must be not blank and have at most 32 characters which are only lowercase letters, digits or underscores. Let's see how this could be done using a simplistic example, where an init block checks the fields during construction:

```kotlin
@JvmInline
value class Username(val value: String) {

    init {
        if (value.isBlank()) {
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
        private const val MAX_LENGTH = 32
        private val FORMAT = Regex("[a-z0-9_]+")
    }
}
```

This works, but it can be improved. Firstly, the errors are a single exception type: `IllegalArgumentException`. It would be better to have exception types that describe the error and hold the values that explain why it failed, without needing to parse a magic string.

```kotlin
data object CannotBeBlank : Exception("Cannot be blank")

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : Exception("cannot be more than $expected characters in length but was $actual")

data class PatternMismatch(
    val expected: String,
    val actual: String
) : Exception("must match pattern $expected but was $actual")

@JvmInline
value class Username(val value: String) {

    init {
        if (value.isBlank()) {
            throw CannotBeBlank
        }
        if (value.length > MAX_LENGTH) {
            throw MaxLengthExceeded(MAX_LENGTH, value.length)
        }
        if (!value.matches(FORMAT)) {
            throw PatternMismatch(FORMAT.pattern, value)
        }
    }

    companion object {
        private const val MAX_LENGTH = 32
        private val FORMAT = Regex("[a-z0-9_]+")
    }
}
```

This works, but because the checks are done in the init block, we have to use exceptions. Exceptions are commonly used on the JVM for things like this, but they have some drawbacks. The biggest one is that exceptions stop the execution where they are thrown and continue it at a different part of the code. This can often obscure the program's logic. There is a performance cost as well, but that's negligible.

If we don't want to use exceptions, we could use return values. To do this, we'll need a factory function instead of the init block. To ensure that the instance cannot be created without calling the factory, we'll make the constructor private. A value class has no `copy` function, so there's no other way around the checks. Finally, we'll use a sealed type so we can return either the Username or one of the error types. A sealed type helps the compiler ensure all error types are handled.

```kotlin
sealed interface UsernameResult

data object CannotBeBlank : UsernameResult

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : UsernameResult

data class PatternMismatch(
    val expected: String,
    val actual: String
) : UsernameResult

@JvmInline
value class Username private constructor(val value: String) : UsernameResult {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private const val MAX_LENGTH = 32

        fun of(value: String): UsernameResult =
            if (value.isBlank()) {
                CannotBeBlank
            }
            else if (value.length > MAX_LENGTH) {
                MaxLengthExceeded(MAX_LENGTH, value.length)
            }
            else if (!value.matches(FORMAT)) {
                PatternMismatch(FORMAT.pattern, value)
            }
            else {
                Username(value)
            }
    }
}
```

We've now achieved good type safety and an always valid value. Unfortunately now the error types and the value type implement `UsernameResult`. Using return values in this way is good practice, but it tends to produce an explosion of types. Java and Kotlin don't have union types. Because of this, it's not possible to reuse the error types for other classes.

There is another way to achieve a union type: with a discriminated union. This will allow us to create a common set of reusable error types and remove the requirement that the value type implements the root type.

The [kotlin-result](https://github.com/michaelbull/kotlin-result) library provides the `Result` class which is a discriminated union:

```kotlin
interface ValidationError

data object CannotBeBlank : ValidationError

data class MaxLengthExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

data class PatternMismatch(
    val expected: String,
    val actual: String
) : ValidationError

@JvmInline
value class Username private constructor(val value: String) {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private const val MAX_LENGTH = 32

        fun of(value: String): Result<Username, ValidationError> =
            if (value.isBlank()) {
                Err(CannotBeBlank)
            }
            else if (value.length > MAX_LENGTH) {
                Err(MaxLengthExceeded(MAX_LENGTH, value.length))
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

Better, but we can take things a step further by using the monadic behavior of `Result`. We'll add some reusable validation functions. The error types are left out for brevity, and `CannotBeBlank` is now called `Required`:

```kotlin
fun required(string: String): Result<String, Required> =
    Ok(string.trim()).toErrorIf({ trimmed -> trimmed.isEmpty() }) { Required }

fun maxLength(string: String, length: Int): Result<String, MaxLengthExceeded> {
    require(length >= 0) { "A maximum length can't be negative: $length" }
    val actual = string.codePointCount(0, string.length)
    return Ok(string).toErrorIf({ actual > length }) { MaxLengthExceeded(length, actual) }
}

fun matches(string: String, pattern: Regex): Result<String, PatternMismatch> =
    Ok(string).toErrorUnless({ pattern.matches(it) }) { PatternMismatch(pattern.pattern, string) }

@JvmInline
value class Username private constructor(val value: String) {

    companion object {

        private val FORMAT = Regex("[a-z0-9_]+")
        private const val MAX_LENGTH = 32

        fun of(value: String): Result<Username, ValidationError> =
            required(value)
                .andThen { trimmed -> maxLength(trimmed, MAX_LENGTH) }
                .andThen { trimmed -> matches(trimmed, FORMAT) }
                .map(::Username)
    }
}
```

The code is clear and concise, and it makes the same checks as the previous examples, with two small differences. Lengths are counted in code points, so an emoji counts as one character. `required` trims the string as well as checking it isn't blank, passing on the trimmed value. So a check can _transform_ a value as it checks it.

## Complex types

When instantiating a complex type, we'd like the ability to accumulate all of the errors which occurred during construction, rather than short-circuiting on the first error. 

Consider the original example, which is a sign-up form from an API request. We'd like to parse both the username and email from strings into types from the API request, which could have been created from some submitted JSON. The SignUp will be valid, because it can only be created from valid values.

This library also includes a `collect` function, which takes 2 to 20 `Result`s, and a function, producing the result of the function if all the `Result`s are `Ok`, or an `Invalid` containing all of the error values found.

```kotlin
data class SignUpForm(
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

`collect` is also fully type safe, so if you use the `.field` extension property with the `KProperty` of the field type, it will ensure that the `Result` argument types match, also reducing the possibility of errors.

Every check runs, whatever the others did. If they all pass, `collect` calls `::SignUp` with their values in order, each with its own type. If any fail, `::SignUp` is never called. The function at the end is usually a constructor, but any function that takes the values in order will do, including a lambda that builds something more involved.

When the checks are all of one type and you don't know how many there'll be, `collect` also takes a list, and hands the values on as a list:

```kotlin
collect(tags.map { tag -> maxLength(tag, 20) }) { checked -> checked.toSet() }
```

kotlin-result has a similar function, `zipOrAccumulate`. We don't use it because it stops at five checks, and it doesn't flatten an `Invalid` from one check in among the others, which nesting needs.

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
| `email(string)` | `Email` | `InvalidEmail` |
| `enumValue<E>(string)` | an entry of `E` | `UnknownEnumValue` |
| `localDate(string)` | `LocalDate` | `InvalidDate` |
| `instant(string)` | `Instant` | `InvalidInstant` |
| `languageTag(string)` | `Locale` | `InvalidLanguageTag` |
| `hasLanguage(locale)` | the `Locale` | `LanguageMissing` |
| `currency(string)` | `Currency` | `UnknownCurrency` |
| `uri(string, schemes)`, as in `uri(link, setOf("https"))` | `URI` | `InvalidUri`, `SchemeNotAllowed` |
| `ipAddress(string)` | `InetAddress` | `InvalidIpAddress` |

Parsing is strict, so chain `required` in front where the input may have spaces around it. Numbers take only the digits 0 to 9 and an optional leading minus, and a date that doesn't exist, such as February 31, is refused rather than moved into March. `email`, `uri` and `ipAddress` only read the text, so none of them connects to anything or asks DNS about a name. An `Email` keeps the address as it was written, case included, and prints as the address.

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

`toErrorIf` refuses a value that meets a condition and `toErrorUnless` one that doesn't, and `toResultOr` turns a `null` into an error, which is how the library's own checks are written. Avoid kotlin-result's `runCatching` for input that throws when it's bad, since it catches every exception, bugs included. Catch only the one that means the input is bad.

## Errors are data

When a check fails, it gives you `MaxLengthExceeded(expected = 32, actual = 40)` rather than "Username must be at most 32 characters". This is a conscious choice in the design. There may be an optional module in the future which adds localized messages.

A simplistic way to turn an error into a message is using a `when` over its type, written once for your whole application:

```kotlin
fun message(error: ValidationError): String =
    when (error) {
        Required -> "This is required"
        is MaxLengthExceeded -> "Use at most ${error.expected} characters"
        is InvalidEmail -> "That doesn't look like an email address"
        is UsernameTaken -> "${error.actual} is taken"
        else -> "This isn't valid"
    }
```

## Fields and paths

An error such as `Required` says what's wrong but not where. On a form with six fields, "this is required" is no use unless it's shown beside the right input. Each error is therefore tagged with its field, and a nested error can be transformed to provide a path to the field.

Calling `SignUp::username.field(Username.of(form.username))` with an invalid username returns `FieldInvalid("username", Required)`. Tags stack up as an error passes outward.

In the following example, an order has lines, and each line has a product and a quantity. Each line is checked with its own `collect`, which fails with an `Invalid`, and the order's `collect` takes that `Invalid` as one of its checks:

```kotlin
fun line(form: LineForm): Result<Line, Invalid> =
    collect(
        Line::product.field(required(form.product)),
        Line::quantity.field(int(form.quantity).andThen { quantity -> positive(quantity) }),
        ::Line
    )

fun order(form: OrderForm, clock: Clock): Result<Order, Invalid> =
    collect(
        Order::lines.field(notEmpty(form.lines).andThen { lines -> each(lines, ::line) }),
        Order::deliverOn.field(localDate(form.deliverOn).andThen { date -> future(date, clock) }),
        ::Order
    )
```

`each` runs a check on every element of a list and tags each error with the element's index. So an error in an order line will have nested `FieldInvalid` instances:

```
FieldInvalid("lines", FieldInvalid("1", FieldInvalid("quantity", NotPositive(0))))
```

`flatten` turns each of these into an `ErrorAt`, holding the error and its path, outermost first.

Printing the order's errors the way we printed the sign-up's would result in:

```
lines.1.product: Required
lines.1.quantity: NotPositive(actual=0)
deliverOn: NotFuture(expected=2026-12-11, actual=2026-12-01)
```

The path is a list rather than a string, so you choose how to write it. It could be `lines.1.quantity`, `lines[1].quantity` for a form library, or a nested lookup into your form's state. An error that was never tagged has an empty path, meaning it's about the input as a whole.

## Rules across fields

Some invariants require checking multiple fields together, such as an end date coming after a start date. These run after the fields themselves have been checked. You `collect` the fields, then call `andThen` with the rule on the value that `collect` built:

```kotlin
fun booking(form: BookingForm): Result<Booking, ValidationFailure> =
    collect(
        Booking::start.field(localDate(form.start)),
        Booking::end.field(localDate(form.end)),
        ::Booking
    ).andThen { booking -> 
        Booking::end.field(greaterThan(booking.end, booking.start))
            .map { booking } 
    }
```

The rule never runs on a field that's already invalid, so it can't report a confusing second problem about a date that couldn't be read.

## Answering an API request

An API that refuses a request should say why in a form a client program can act on, not only a person reading it. That usually means a 400 response listing each problem with the field it's about and a code the client can match. The library doesn't know your framework or the shape of your response, but `flatten` gives you what you need to build one in a few lines:

```kotlin
data class Problem(val field: String, val code: String)

fun problems(invalid: Invalid): List<Problem> =
    invalid.flatten().map { (path, error) -> Problem(path.joinToString("."), code(error)) }

fun code(error: ValidationError): String =
    when (error) {
        Required -> "required"
        is MaxLengthExceeded -> "too_long"
        is BelowMinimum<*> -> "too_small"
        else -> "invalid"
    }
```

For the sign-up form with a blank username and an email of `ada`, that gives:

```json
[
  { "field": "username", "code": "required" },
  { "field": "email", "code": "invalid" }
]
```

It's tempting to use the error's class name, `error::class.simpleName`, as the code and skip writing the `when`, but we'd advise against it. Your clients will match on the codes, which makes them part of your API. A class name ties them to this library's names, so a rename here would become a breaking change in your API.

In the sign-up form example, you'd check the request at the edge of your application, before anything else sees it:

```kotlin
fun handle(request: SignUpForm): Response =
    signUp(request).fold(
        success = { signUp -> created(accounts.open(signUp)) },
        failure = { invalid -> badRequest(problems(invalid)) }
    )
```

Past that point, the code works with a `SignUp` made of checked values and never needs to ask again whether they're valid.

## Compared with Kova

Of the libraries we looked at, [Kova](https://github.com/komapper/kova) is the closest to this one in what it's trying to do. Its checks hand back the value rather than answering yes or no, so `transformToInt` gives you an `Int`. It builds an object only once every part of it is valid, and it reports every field that's wrong with a path. The two libraries get there differently, because Kova keeps the state of a validation in a shared context and this library doesn't keep any.

Kova's own comparison page has this example, which builds a `User` from a raw name and age:

```kotlin
context(_: Validation)
fun buildUser(rawName: String, rawAge: String): User {
    val name by capture { rawName.ensureNotBlank() }
    val age by capture { rawAge.transformToInt().ensurePositive() }
    return User(name, age)
}

val result = tryValidate { buildUser("", "invalid") }
```

Written with this library, the same function looks like this:

```kotlin
fun buildUser(rawName: String, rawAge: String): Result<User, Invalid> =
    collect(
        User::name.field(required(rawName)),
        User::age.field(int(rawAge).andThen { age -> positive(age) }),
        ::User
    )

val result = buildUser("", "invalid")
```

Both report that the name is missing and that the age isn't a number, under the paths `name` and `age`. Kova's version reads like ordinary code with no `Result` in sight. Ours says in its return type that it can fail, and how. They don't give back quite the same name, though. Kova's `ensureNotBlank` only checks the string and returns it as it was, so `" Ada "` keeps its spaces unless you trim it yourself, where our `required` returns `"Ada"`.

### Where the state lives

The first line of Kova's version, `context(_: Validation)`, uses Kotlin's context parameters to ask for a `Validation` object without taking it as an argument. Kova's checks, such as `ensureNotBlank` and `capture`, all ask for one as well, which is why `buildUser` has to. That object is created by `tryValidate` or `validate`, so a function that validates can only run inside one of them.

The context does the work a `Result` would otherwise do. When a check fails, it records the error in the context along with the path it's at, rather than giving your code an error. `capture` stops that one property from failing the rest, so the age is still checked after the name has failed *(inferred)*. The context also carries settings that change how checks behave. These are whether to stop at the first error, the clock that the date checks read, and a logger. They're given to `tryValidate` once, and every check inside picks them up.

The design buys real convenience, but it means a check's behavior depends on more than its arguments. Whether `buildUser` reports one error or two depends on how it was called. Its signature doesn't say whether it can fail, only that it needs the context. Testing a single check means setting up a validation to run it in.

### Just functions

This library tries to be as simple as it can be. A check is a plain function that takes a value and returns a `Result` holding either that value or an error. There's no context, no scope to run in, and nothing to configure. A check of a date in the past takes the `Clock` as an argument, like any other value it needs. To get only the first error you chain checks with `andThen`, and to get all of them you use `collect`. Each choice is made where you can see it, not in a setting further up.

Checks are only functions and kotlin-result's `andThen`, `map` and `mapError` allow for very flexible composition. This library adds `collect`, `field` and `each` for the few things `kotlin-result` doesn't do. Your own checks are written the same way as the library's, and can call it or be called by it without any setup. A test of a check is a call and an assertion.

The price is some ceremony. You write `andThen` where Kova would write a plain call, and a form's checks go into `collect` rather than a block of `val`s. We think that's worth paying for code where what a function needs is in its parameters, and how it can fail is in its return type.

| | Kova | This library |
|---|---|---|
| A check returns | The value, recording any error in the context | A `Result` holding the value or the error |
| Several fields | `capture` inside `tryValidate` or `validate` | `collect` |
| Shared state | A `Validation` context, made by `tryValidate` or `validate` | None |
| Settings | Fail fast, clock and logger in `ValidationConfig` | Arguments to each check, such as a `Clock` |
| A function that can fail says so | Only by needing the context | In its return type |
| Errors | Messages, from a `ResourceBundle` | Data, with the wording left to you |
