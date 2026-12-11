# Checks return results

Bad input isn't unusual. A form arrives with a blank name, a client sends an age of `-1`, someone pastes an email address with a space on the end. Every one of these is something the program expects and has to answer, so in this library a check never throws for it. It returns a `Result`: `Ok` with the value, or `Err` with an error saying what was wrong.

## Why not an exception

An exception says something has gone wrong that the code nearby can't deal with. Invalid input isn't that. The code that called the check is exactly the code that knows what to do: show the error beside the field, or answer the request with a 400. Throwing would send the error up past it, and the caller would have to catch it again straight away.

Exceptions also stop at the first one. A sign-up form with a blank username and a bad email address would report the username, the user would fix it, submit again, and only then hear about the email. A `Result` is a value, so we can hold several of them and look at them all before deciding anything, which is what `collect` does.

And an exception doesn't show in a function's type. `fun of(value: String): Username` might throw anything, and you'd only know from its docs. `fun of(value: String): Result<Username, ValidationError>` tells you, and the compiler won't let you use the `Username` until you've dealt with the error.

## What does throw

Some mistakes aren't bad input but bugs in the program calling the check, such as asking for a maximum length of `-1` or a range of sizes from 10 down to 1. No user could cause them, and no message to a user could fix them, so those checks throw `IllegalArgumentException` straight away, with a message saying what's wrong. Their KDoc says so with `@throws`.

## Chaining checks

Since every check returns a `Result`, kotlin-result's `andThen` chains them. Each check gets the value the one before it returned, and the first failure stops the chain:

```kotlin
fun age(input: String): Result<Int, ValidationError> =
    int(input).andThen { age -> between(age, 0..150) }
```

`int` reads the string, so `between` gets an `Int`, not a `String`. This is the point of a check returning the value rather than `true` or `false`: the next check works with what the last one found. `required` hands on the string with its spaces trimmed, and `decimal` hands on a `BigDecimal`.

`map` turns the checked value into the type you're building, as in `.map(::Username)`, and `mapError` changes the error if you need to. The functions that make a `Result`, such as `toErrorIf`, `toErrorUnless` and `toResultOr`, are how you write a check of your own.

## The error type

Each check fails with the narrowest error it can, such as `Result<String, MaxLengthExceeded>`, so the type says exactly what can go wrong. When you chain checks that fail in different ways, the result's error type widens to `ValidationError`, which every error implements, as `Username.of` does above. kotlin-result's `Result` is covariant in its error, so this happens without any conversion.

Next, [Errors are data](errors-are-data.md) explains what's inside those errors and how to turn them into messages.
