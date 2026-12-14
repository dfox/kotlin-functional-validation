# Answering an API request

An API that refuses a request should say why in a form a client program can act on, not only a person reading it. That usually means a 400 response listing each problem with the field it's about and a code the client can match. The library doesn't know your framework or the shape of your response, but `flatten` gives you what you need to build one in a few lines.

## From errors to problems

Say each problem in your response has the field's path and a code:

```kotlin
data class Problem(val field: String, val code: String)

fun problems(invalid: Invalid): List<Problem> =
    invalid.flatten().map { (path, error) -> Problem(path.joinToString("."), code(error)) }
```

The code comes from a `when` over the error's type, just as a message does in [Errors are data](errors-are-data.md):

```kotlin
fun code(error: ValidationError): String =
    when (error) {
        Required -> "required"
        is MaxLengthExceeded -> "too_long"
        is BelowMinimum<*> -> "too_small"
        else -> "invalid"
    }
```

For the sign-up form with a blank username, an email of `ada` and an age of `17`, that gives:

```json
[
  { "field": "username", "code": "required" },
  { "field": "email", "code": "invalid" },
  { "field": "age", "code": "too_small" }
]
```

## Codes you choose

It's tempting to use the error's class name, `error::class.simpleName`, as the code and skip writing the `when`, but we'd advise against it. Your clients will match on the codes, which makes them part of your API. A class name ties them to this library's names, so a rename here would become a breaking change in your API. A `when` keeps the codes yours. It also lets you give two errors the same code where your clients don't need them told apart.

The same goes for the values. If a client wants the limit so it can say "at most 32 characters" itself, add it to the problem from the error's properties, as in `is MaxLengthExceeded -> Problem(field, "too_long", mapOf("max" to error.expected))`. Use the names your API uses rather than passing the error through.

## Where it fits

The usual shape is to check the request at the edge of your application, before anything else sees it, and to answer straight away if it's invalid:

```kotlin
fun handle(request: SignUpForm): Response =
    signUp(request).fold(
        success = { signUp -> created(accounts.open(signUp)) },
        failure = { invalid -> badRequest(problems(invalid)) }
    )
```

Past that point, the code works with a `SignUp` made of checked values and never needs to ask again whether they're valid. That idea is where [Building values that are always valid](always-valid-values.md) starts, and where this set of pages began.
