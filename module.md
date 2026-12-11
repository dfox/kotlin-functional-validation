# Module functional-validation

Validation functions that return a [kotlin-result](https://github.com/michaelbull/kotlin-result) `Result`, and the errors they return. A value type's factory is a few checks chained with `andThen`, and `collect` runs the checks of input with several fields together, so every problem is reported at once rather than only the first.

# Package io.dfox.validation

Each check takes a value and returns it, sometimes cleaned up, or the `ValidationError` that says what's wrong with it. An error holds only the values a message needs, such as the most characters a string may have and how many it had, and never the message itself, which is the caller's to write. A check of something with several parts fails with an `Invalid` holding every error it found, and `FieldInvalid` says which field an error is about. A check is tagged with its field through the property, as in `User::name.field(Username.of(name))`, so renaming the property can't break it, and a check of the wrong type doesn't compile. `flatten` turns a failure into each error with the path of fields it's about, such as `["translations", "es", "name"]`, for reporting each beside its field.

The checks are grouped by what they check: strings and presence (`required`, `maxLength`, `matches`, `email`, `notNull`, `optional`), numbers and comparisons (`atLeast`, `between`, `positive`, `maxDecimalPlaces`, `oneOf`), collections and maps (`notEmpty`, `maxSize`, `distinct`, `containsKey`, `each`, `eachValue`), reading strings into types (`int`, `decimal`, `uuid`, `enumValue`, `localDate`, `instant`, `languageTag`, `currency`), and times against a clock (`past`, `future` and their "or present" forms). Each reads its input strictly and refuses rather than reading part of it.
