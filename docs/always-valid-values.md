# Building values that are always valid

There are two ways to answer "is this input valid?" on the JVM. Most libraries let you build an object first and then ask whether it's valid. This library goes the other way. You give it the raw input, and it gives you back either a value that's known to be valid or every reason it isn't. This page explains why we chose that, how it compares with the libraries you may already know, and what it asks of you in return.

## Validating an object you already have

Picture a sign-up form where both the username and the email address are wrong. With Jakarta Bean Validation, the usual approach in Java, you'd write a class with annotations on its fields, build an instance from the form, and hand it to a validator:

```kotlin
data class SignUp(
    @field:NotBlank @field:Size(max = 32) val username: String,
    @field:NotBlank @field:Email val email: String
)

val violations = validator.validate(SignUp(form.username, form.email))
```

This works, and it's familiar. But the invalid `SignUp` exists. Nothing stops it from being passed somewhere before the validator runs, or without it running at all. Every function that takes a `SignUp` has to trust that someone checked it, and the type says nothing about whether they did. The `username` is still a `String`, so it can be mixed up with any other string.

Konform and Akkurate in Kotlin, and Spring's `Validator`, work the same way. Their checks are tests that answer yes or no about a value that's already there.

## Building only valid values

Here we check the input first and build the object only if every check passes. A value type gets a private constructor and a factory that returns a `Result`:

```kotlin
data object UsernameBlank : ValidationError

data class UsernameTooLong(val expected: Int, val actual: Int) : ValidationError

@ConsistentCopyVisibility
data class Username private constructor(val value: String) {

    companion object {

        fun of(value: String): Result<Username, ValidationError> =
            Ok(value.trim())
                .toErrorIf({ it.isEmpty() }) { UsernameBlank }
                .toErrorIf({ it.length > 32 }) { UsernameTooLong(32, it.length) }
                .map(::Username)
    }
}
```

The sign-up itself is then made from values that are already checked, with `collect` running both checks so the form can show both problems at once:

```kotlin
data class SignUp(val username: Username, val email: Email)

fun signUp(form: SignUpForm): Result<SignUp, Invalid> =
    collect(
        SignUp::username.field(Username.of(form.username)),
        SignUp::email.field(Email.of(form.email)),
        ::SignUp
    )
```

If you're holding a `SignUp`, it's valid. There's no other way to get one. A function that takes a `Username` can't be given a blank string or an email address by mistake, and it doesn't need to check again. This is often called "parse, don't validate", and it's why a check here returns the value, sometimes changed, rather than `true` or `false`. A check that trims a string returns the trimmed string, and one that reads a string as a UUID returns the `Uuid`. A yes-or-no test can't do that.

## How other libraries compare

We looked at about twenty Java and Kotlin libraries in December 2026. They fall into four groups.

| Approach | Libraries | What you get |
|---|---|---|
| Check an object that already exists | Jakarta Bean Validation and Hibernate Validator, Spring's `Validator`, OVal, Konform, Akkurate, KVerify | Many checks, but each is a yes-or-no test and can't change the value. An invalid object can exist. |
| Check in the constructor and throw | Valiktor, Guava's `Preconditions`, Commons Lang's `Validate` | Objects that are always valid, but bad input is an exception, and only the first problem is reported. |
| Parse a single value | Apache Commons Validator's routines, Guava's `tryParse`, libphonenumber, Kova's `transformTo` checks | Returns the parsed value, or `null` or an exception. Good parsers, but no way of building an object from several of them. |
| Build the object only when it's valid | YAVI 0.18, Arrow, Vavr's `Validation`, Functional Java | The same idea as this library. Arrow, Vavr and Functional Java give you the plumbing and no checks at all. YAVI has many checks, but its number checks only say that a string would parse, and don't give you the number. |

So the approach isn't new. Arrow users write factories like `Username.of` all the time. What's been missing in Kotlin is a set of ready-made checks built for it, where each one returns the value and fails with an error that's data.

## What changes when the value is always valid

Some habits of the first group don't carry over, and it's worth knowing why, since they explain choices that might otherwise look odd.

Annotation libraries let `null` pass every check except `@NotNull`. They have to, because a field of an existing object may be allowed to be null, and each annotation can't know. Here Kotlin's types do that job. A check of a `String` never sees a `null`, and an optional field is a `String?` that you decide what to do with before checking.

They also let an empty string pass format checks such as `@Email`, leaving emptiness to `@NotBlank`, because annotations are combined in any order. A chain of checks has a fixed order, so a format check here simply refuses an empty string.

A chain stops at its first failure. If a username is both blank and too long, you hear about it being blank. Hibernate would report both. We think one problem per field is what a form shows anyway, and `collect` still reports every field that's wrong.

Rules across fields, such as a password confirmation matching the password, run only once the fields themselves are valid. You `collect` the fields and then `andThen` the rule. YAVI 0.18 came to the same design, so that a rule about two fields never hides a problem with one of them.

## Keeping the promise

A value is only always valid if nothing can get around its factory, and there are three things to look out for.

The first is Kotlin's `copy`. A data class with a private constructor still has a public `copy`, which builds a new instance without any checks. `@ConsistentCopyVisibility` makes `copy` as private as the constructor. The library's own `Invalid` uses it, so that it can never be empty.

The second is a rule that changes over time. "The delivery date is in the future" is true when the order is placed and false a week later. If that check is in a value type's factory, an order read back from the database next week fails to load. The same goes for checks that depend on a list that changes, such as known top-level domains. Keep a factory to rules that are always true of the value, and check the others where the input arrives.

The third is data you've already stored. If you make a factory stricter, say by lowering a maximum length from 64 to 32, any value saved under the old rule no longer loads. So either only ever loosen a factory's rules, or give the type a second way in for reading your own stored data, such as an `internal` constructor that only your persistence code can reach.
