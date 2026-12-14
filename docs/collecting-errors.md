# Collecting every error

A chain of checks stops at the first failure, which is right for one value. A username that's blank doesn't need to be told it's also too short. A form holds several values, though, and stopping at the first would make someone fix their username and submit again before hearing about their email address. `collect` runs several checks together and reports everything at once.

## Checks of different types

Most forms have fields of different types, so `collect` takes each check separately, followed by a function that builds the result from their values:

```kotlin
fun signUp(form: SignUpForm): Result<SignUp, Invalid> =
    collect(
        SignUp::username.field(Username.of(form.username)),
        SignUp::email.field(email(form.email)),
        SignUp::age.field(int(form.age).andThen { age -> atLeast(age, 18) }),
        ::SignUp
    )
```

Every check runs, whatever the others did. If they all pass, `collect` calls `::SignUp` with their values in order, each with its own type. If any fail, it returns an `Invalid` holding every error in the order of the checks, and `::SignUp` is never called. A `SignUp` therefore only exists when all of its fields were valid.

There's a `collect` for 2 to 20 checks. The function at the end is usually a constructor, but any function that takes the values in order will do, including a lambda that builds something more involved.

kotlin-result has a similar function, `zipOrAccumulate`. We don't use it because it stops at five checks, and it doesn't flatten an `Invalid` from one check in among the others, which nesting needs.

## Checks of the same type

When the checks are all of one type and you don't know how many there'll be, `collect` also takes a list, and hands the values on as a list:

```kotlin
collect(tags.map { tag -> maxLength(tag, 20) }) { checked -> checked.toSet() }
```

For a list where each error should say which element it's about, `each` does the same job and tags each error with its index, as [Fields and paths](fields-and-paths.md) explains.

## Nesting

An order has lines, and each line has a product and a quantity. Each line is checked with its own `collect`, which fails with an `Invalid`, and the order's `collect` takes that `Invalid` as one of its checks:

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

The errors in an `Invalid` from a check are spread out among the others rather than kept as a group, so the order's `Invalid` is one flat list. Each error keeps the fields it was tagged with on the way out, which is how you can still tell that a missing product was in the second line.

## Rules across fields

Some rules are about two fields together, such as a password confirmation matching the password or an end date coming after a start date. These run after the fields themselves have been checked. You `collect` the fields, then call `andThen` with the rule on the value that `collect` built:

```kotlin
fun booking(form: BookingForm): Result<Booking, ValidationFailure> =
    collect(
        Booking::start.field(localDate(form.start)),
        Booking::end.field(localDate(form.end)),
        ::Booking
    ).andThen { booking -> Booking::end.field(greaterThan(booking.end, booking.start)).map { booking } }
```

The rule never runs on a field that's already invalid, so it can't report a confusing second problem about a date that couldn't be read. The cost is that someone with a bad start date and an end before it hears about the start date first, which we think is the right order.

Next, [Fields and paths](fields-and-paths.md) explains the `field` calls in these examples.
