# Compared with Kova

Of the libraries we looked at, [Kova](https://github.com/komapper/kova) is the closest to this one in what it's trying to do. Its checks hand back the value rather than answering yes or no, so `transformToInt` gives you an `Int`. It builds an object only once every part of it is valid, and it reports every field that's wrong, each with a path. If you've read [Building values that are always valid](always-valid-values.md), that's the same idea. Where the two differ is in how they get there, and that comes down to one thing: Kova keeps the state of a validation in a shared context, and this library has no state at all.

## The same function, twice

Here's the example from Kova's own comparison page. It builds a `User` from a raw name and age:

```kotlin
context(_: Validation)
fun buildUser(rawName: String, rawAge: String): User {
    val name by capture { rawName.ensureNotBlank() }
    val age by capture { rawAge.transformToInt().ensurePositive() }
    return User(name, age)
}

val result = tryValidate { buildUser("", "invalid") }
```

And here it is with this library:

```kotlin
fun buildUser(rawName: String, rawAge: String): Result<User, Invalid> =
    collect(
        User::name.field(required(rawName)),
        User::age.field(int(rawAge).andThen { age -> positive(age) }),
        ::User
    )

val result = buildUser("", "invalid")
```

Both report that the name is missing and that the age isn't a number, under the paths `name` and `age`. Kova's version reads like ordinary code, with no `Result` in sight. Ours says in its return type that it can fail, and how.

They don't give back quite the same name, though. Kova's `ensureNotBlank` only checks the string, and returns it as it was, so `" Ada "` keeps its spaces unless you trim it yourself first. Our `required` trims it and returns `"Ada"`, because a check here can clean a value up as well as check it.

## Where the state lives

That first line, `context(_: Validation)`, is the difference. It uses Kotlin's context parameters to ask for a `Validation` object without taking it as an argument. Kova's checks, such as `ensureNotBlank` and `capture`, all ask for one too, which is why `buildUser` has to. Something has to create that object, and that's `tryValidate` or `validate`, so a function that validates can only run inside one of them.

The context does the work a `Result` would otherwise do. When a check fails, it doesn't give your code an error. It records the error in the context, along with the path it's at, and `capture` stops that one property from failing the rest, so the age is still checked after the name has failed *(inferred)*. The context also carries settings that change how checks behave: whether to stop at the first error, the clock that the date checks read, and a logger. They're given to `tryValidate` once, and every check inside picks them up.

This is a reasonable design, and it buys real convenience. But it means a check's behavior depends on more than its arguments. Whether `buildUser` reports one error or two depends on how it was called, and a function's signature doesn't say whether it can fail, only that it needs the context. To test a single check, you have to set up a validation to run it in.

## Just functions

This library tries to be as simple as it can be. A check is a plain function. It takes a value and returns a `Result` holding either that value or an error, and that's all it does. There's no context, no scope to run in, and nothing to configure. A check of a date in the past takes the `Clock` as an argument, like any other value it needs. If you want the first error only, you chain checks with `andThen`; if you want all of them, you use `collect`. Each choice is made where you can see it, not in a setting further up.

Because checks are only functions, you put them together with the tools you already have. kotlin-result's `andThen`, `map` and `mapError` do most of it, and the library adds `collect`, `field` and `each` for the few things kotlin-result doesn't do. Your own checks are written the same way as the library's, and call it, or are called by it, without any setup. A test of a check is a call and an assertion.

The price is some ceremony. You write `andThen` where Kova would write a plain call, and a form's checks go into `collect` rather than a block of `val`s. We think that's worth paying for code where nothing is hidden: what a function needs is in its parameters, and how it can fail is in its return type.

## Errors and messages

The two also differ in what an error is. Kova's failures come back as messages, with their text read from a `ResourceBundle` for the default locale. Here an error is data, such as `MaxLengthExceeded(expected = 32, actual = 40)`, and the caller writes the message in whatever language it needs. [Errors are data](errors-are-data.md) explains why.

## Side by side

| | Kova | This library |
|---|---|---|
| A check returns | The value, recording any error in the context | A `Result` holding the value or the error |
| Several fields | `capture` inside `tryValidate` or `validate` | `collect` |
| Shared state | A `Validation` context, made by `tryValidate` or `validate` | None |
| Settings | Fail fast, clock and logger in `ValidationConfig` | Arguments to each check, such as a `Clock` |
| A function that can fail says so | Only by needing the context | In its return type |
| Errors | Messages, from a `ResourceBundle` | Data, with the wording left to you |

Next, [Checks return results](checks-return-results.md) explains why a check never throws for bad input.
