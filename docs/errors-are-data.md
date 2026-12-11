# Errors are data

When a check fails, it doesn't tell you "Username must be at most 32 characters". It gives you `MaxLengthExceeded(expected = 32, actual = 40)`. That's on purpose, and this page explains why and what you do with it.

## Why not a message

A message has to be in someone's language, and in the tone of the product showing it. A library can't know either. A shop in Mexico wants Spanish, an API wants a short code a client can match on, and a log wants something else again. If the check wrote "must be at most 32 characters", every one of those callers would have to undo it.

So an error holds the values that a message would need and nothing more. `MaxLengthExceeded` has the limit and the length it found. `NotOneOf` has the values allowed and the one it got. `Required` holds nothing, because there's nothing more to say. Each property is named `expected` for what the check wanted and `actual` for what it found, so they read the same way everywhere.

Every error is a data class or data object implementing `ValidationError`. That means two errors with the same values are equal, which makes tests easy, as in `assertEquals(Err(MaxLengthExceeded(32, 40)), maxLength(name, 32))`, and that `toString` shows the values, which helps in a log.

## Writing the messages

Turning an error into a message is a `when` over its type, written once for your whole application:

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

`ValidationError` is open, since your own errors implement it too, so a `when` needs an `else`. That's also what keeps a new error added to the library from breaking your build. The `else` is a fallback a user will rarely see, as long as you give each error you use a message of its own.

A message often wants to name the field, as in "Your username is too long". The error doesn't know its field, which is what [Fields and paths](fields-and-paths.md) covers. Translations work the same way: look the wording up in a resource bundle by the error's type, and fill in its values.

## Your own errors

A check you write gets an error you write. Make it a data class, or a data object if it has nothing to hold, and implement `ValidationError`:

```kotlin
data class InvalidSku(val actual: String) : ValidationError
```

It then mixes freely with the library's own. `collect`, `field` and `flatten` treat it exactly the same, and your `message` function gives it its wording beside the others.

## One error or several

A check of one value fails with one `ValidationError`. A check of something with parts, such as `collect` or `each`, fails with an `Invalid`, which holds a list of errors that's never empty. Both are a `ValidationFailure`, so a function that takes any failure takes either. `Invalid` isn't itself a `ValidationError`, so it can't end up nested inside another error, and the errors in it are always the single ones you'd write a message for.

Next, [Collecting every error](collecting-errors.md) shows how several checks report together.
