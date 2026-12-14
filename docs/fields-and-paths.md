# Fields and paths

An error such as `Required` says what's wrong but not where. On a form with six fields, "this is required" is no use unless it's shown beside the right one. Each error is therefore tagged with its field, and a nested error gets a whole path, such as `lines`, `1`, `quantity`.

## Tagging a check with its field

`field` wraps a check's error in a `FieldInvalid` that names the field. The usual way to call it is through the property the value is for:

```kotlin
SignUp::username.field(Username.of(form.username))
```

If `Username.of` fails with `Required`, this gives `FieldInvalid("username", Required)`. If it passes, the value comes through untouched.

We start from the property rather than a string for two reasons. Renaming the property in your IDE renames the field too, so the two can't drift apart. The check also has to be of the property's own type, so `SignUp::username.field(email(form.email))` doesn't compile, because `email` gives a `String` and `username` is a `Username`. That's why the property comes first, as in `SignUp::username.field(...)`, rather than `field(SignUp::username, ...)`. Taking the two together would let Kotlin widen both types to one they share, and the mistake would compile.

Where the field isn't a property, such as a query parameter or a key in a map, you name it with a string instead, as in `field("page", int(params.page))`.

## Paths

Tags stack up as an error passes outward. In the order from [Collecting every error](collecting-errors.md), a quantity of `0` in the second line is tagged `quantity` by the line's `collect`, then `1` by `each`, and then `lines` by the order's `collect`:

```
FieldInvalid("lines", FieldInvalid("1", FieldInvalid("quantity", NotPositive(0))))
```

That's exact, but it's awkward to work with. `flatten` turns any failure into a list of `ErrorAt`, each holding an error and the path to it, outermost first:

```kotlin
order(form, clock).onErr { invalid ->
    invalid.flatten().forEach { (path, error) -> println("${path.joinToString(".")}: $error") }
}
// lines.1.product: Required
// lines.1.quantity: NotPositive(actual=0)
// deliverOn: NotFuture(expected=2026-12-11, actual=2026-12-01)
```

The path is a list rather than a string, so you choose how to write it. It could be `lines.1.quantity` in a JSON pointer style, `lines[1].quantity` for a form library, or a nested lookup into your form's state. An error that was never tagged has an empty path, meaning it's about the input as a whole.

## Lists and maps

`each` runs a check on every element of a list and tags each error with the element's index. `eachValue` does the same for a map's values, tagging each error with its key's `toString`, so the name of a product in each language could fail as `name`, `es`. Both report every element that's wrong, not only the first. Both also give back the checked values in the same order, so they slot into a `collect` like any other check.

Next, [Answering an API request](api-responses.md) puts the paths and errors together into a response.
