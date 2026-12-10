# Built-in checks of fluent and functional Java validation libraries

Scope: Java libraries only, as of 2026-12-10. Release dates come from the Maven Central directory listings (repo1.maven.org), which give exact timestamps; GitHub release pages omit the year for current-year releases.

Status summary:

| Library | Coordinates | Latest version | Released | Maintained? |
|---|---|---|---|---|
| YAVI | `am.ik.yavi:yavi` | 0.18.3 | 2026-12-08 | Yes, very active (0.17.2 to 0.18.3 in Oct to Dec 2026) |
| OVal | `net.sf.oval:oval` | 3.2.1 | 2021-09-09 | No. GitHub repo archived 2021-09-10 |
| Vavr | `io.vavr:vavr` | 1.1.0 | 2026-10-24 (Maven); GitHub page shows 10 Oct | Yes. 1.0.0 Feb 2026, work on 2.0.0 under way |
| Functional Java | `org.functionaljava:functionaljava` | 5.0 | 2022-02-11 | Dormant (no release since 2022) |
| java-fluent-validator (mvallim) | `com.github.mvallim:java-fluent-validator` | 1.10.1 | 2026-05-01 | Lightly maintained (previous release 1.10.0 in Dec 2021) |
| fluent-validator (neoremind / Baidu) | `com.baidu.unbiz:fluent-validator` | 1.0.9 | 2017-09-12 | No |
| valid4j | `org.valid4j:valid4j` | 0.5.0 | 2015-12-30 | No (last push Jan 2022) |
| Hamcrest (matchers used by valid4j) | `org.hamcrest:hamcrest` | 3.0 | 2024-08-01 | Slow |
| Validol | `com.github.wrong-about-everything:Validol` | 0.2.0 | unknown | Tiny (2 stars) |
| Apache Commons Validator (routines) | `commons-validator:commons-validator` | 1.11.0 | 2026-07-28 | Yes |

Sources: [YAVI on Maven Central](https://repo1.maven.org/maven2/am/ik/yavi/yavi/), [OVal on Maven Central](https://repo1.maven.org/maven2/net/sf/oval/oval/), [OVal GitHub releases page (archived notice)](https://github.com/sebthom/oval/releases), [Vavr on Maven Central](https://repo1.maven.org/maven2/io/vavr/vavr/), [Vavr releases](https://github.com/vavr-io/vavr/releases), [Functional Java on Maven Central](https://repo1.maven.org/maven2/org/functionaljava/functionaljava/), [java-fluent-validator on Maven Central](https://repo1.maven.org/maven2/com/github/mvallim/java-fluent-validator/), [fluent-validator on Maven Central](https://repo1.maven.org/maven2/com/baidu/unbiz/fluent-validator/), [valid4j on Maven Central](https://repo1.maven.org/maven2/org/valid4j/valid4j/), [Hamcrest on Maven Central](https://repo1.maven.org/maven2/org/hamcrest/hamcrest/), [Commons Validator on Maven Central](https://repo1.maven.org/maven2/commons-validator/commons-validator/).

---

## What is YAVI's complete set of built-in constraints, and which design features matter to a functional library?

### Takeaway
YAVI (0.18.3, Dec 2026, Java 21+) has the richest built-in catalogue of the fluent Java libraries: about 35 string checks (formats such as email, url/uri with protocol/host/port limits, ip/ipv4/ipv6, uuid, ulid, luhn, number-parse checks, strict date parsing, password policies), size checks that count code points after NFC normalization with opt-in grapheme (`emoji()`), byte (`asByteArray`) and variation-selector handling, numeric bounds/sign/`multipleOf`/`fractionDigits`/`integerDigits`, temporal past/future/before/after/between with injectable `Clock`, collection `unique`/`unique(key)`/`containsAll`, and map/array checks. Every violation carries a stable `messageKey`, positional `args()` and named `params()`, plus the violated value. 0.18 reworked the library around an input-first schema API that builds value objects only when every property is valid (parse, don't validate).

### Cited Findings

**General null/empty semantics**
- Classic `ValidatorBuilder` properties are valid when `null` and checks are skipped, except `notNull()`, `notBlank()` and `notEmpty()`. The 0.18 schema style (`Yavi.schema()`, `Yavi._string(...)`) rejects `null` with `object.notNull` unless `nullable()`, `optional()`, `defaultValue(...)` or `recover(...)` is declared. For strings, an empty value passes every format constraint; add `notEmpty()`/`notBlank()` to require content. — [YAVI Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- `required()` and `rejectingNull()` (0.18.0) distinguish an absent key from an explicit null. — [YAVI releases](https://github.com/making/yavi/releases)

**Object (all constraint types via the `Constraint` interface)**
- `notNull()` (`object.notNull`), `isNull()` (`object.isNull`), `equalTo(V other)` (`object.equalTo`, since 0.10.0), `oneOf(Collection<V>)` (`object.oneOf`, 0.10.0), `notOneOf(Collection<V>)` (`object.notOneOf`, 0.14.1). Custom: `predicate(Predicate<V>, ViolationMessage)`, `predicate(Predicate, messageKey, defaultMessageFormat)`, `predicate(CustomConstraint<V>)`; `predicateNullable(...)` variants also receive `null`. `message(String)` / `message(ViolationMessage)` override the last constraint's message keeping its args. `predicates(List)` (0.18) groups several predicates as one constraint. — [Constraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/Constraint.java)
- Other object-level message keys: `object.anyOf` ("must satisfy at least one of the {1} alternatives"), `object.type` ("must be of type {1}"), `object.required` ("is required"), `object.unknownProperty` ("is not a known property"). — [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- `_object` also supports `password(policy -> ...)` where a policy inspects the whole object. — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)

**CharSequence / String (`CharSequenceConstraint`)**
- Presence: `notEmpty()` (non-null, non-empty), `notBlank()` (non-null and at least one non-whitespace char per `Character.isWhitespace`, which includes the ideographic space). — [CharSequenceConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CharSequenceConstraint.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- Size (inherited from `ContainerConstraintBase`): `fixedSize(int)`, `greaterThan(int)`, `greaterThanOrEqual(int)`, `lessThan(int)`, `lessThanOrEqual(int)`. Keys `container.fixedSize`, `container.greaterThan`, etc.; messages carry the limit `{1}` and the actual size `{2}` ("The size of "{0}" must be less than {1}. The given size is {2}"). — [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- Substring/pattern (raw value, no normalization): `contains(CharSequence)`, `startsWith(CharSequence)` (0.10.0), `endsWith(CharSequence)` (0.10.0), `pattern(String)`, `pattern(Pattern)` (0.11.1), `pattern(Supplier<Pattern>)` (0.11.1; supplier called on every validation). Pattern requires a full match. — [CharSequenceConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CharSequenceConstraint.java)
- Formats (empty value is valid):
  - `email()`: case-insensitive pattern; domain a dotted hostname or IPv4 literal; local part excludes control chars, parens, angle brackets, `@`, comma, semicolon, colon, backslash, quotes, square brackets, whitespace.
  - `url()`: parsed with `java.net.URI` (not the deprecated `URL` constructor); since 0.17.0 rejects values that relied on trimming, unencoded characters, or an empty authority.
  - `url(b -> b.protocol(...).host(...).port(...).build())` (0.17.1): also restricts protocol, host (case-insensitive) and port; a missing port uses the protocol default. Keys `charSequence.url.protocol`/`.host`/`.port`.
  - `uri()` (0.18.0): absolute URI with any scheme; US-ASCII only; relative references rejected.
  - `uuid()` (0.10.0): 8-4-4-4-12 hex; version and variant not checked.
  - `ulid()` (0.18.0): 26 Crockford Base32 chars, first char 0 to 7, case-insensitive.
  - `ip()` (0.18.0, either family), `ipv4()` (0.7.0, dotted decimal), `ipv6()` (0.7.0; zone IDs and prefix lengths accepted).
  - `luhn()` (0.7.0): decimal digits only plus Luhn checksum; sum of zero rejected.
  — [CharSequenceConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CharSequenceConstraint.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- Number-representation checks (0.6.0; parse as given, no trimming; empty valid): `isByte()`, `isShort()`, `isInteger()`, `isLong()`, `isFloat()`, `isDouble()`, `isBigInteger()`, `isBigDecimal()`, implemented with `Byte.parseByte` ... `new BigDecimal(String)`. — [CharSequenceConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CharSequenceConstraint.java)
- Date parsing: `isoLocalDate()` (`uuuu-MM-dd`, `ResolverStyle.STRICT`, 0.12.1), `localDate(String pattern)` (STRICT; invalid pattern throws `IllegalArgumentException` at validation time). Message key `charSequence.localdate` carries the pattern `{1}` and the given value `{2}`. — same source; [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- A message key `charSequence.boolean` ("must be a valid representation of a boolean") exists in `ViolationMessage`, but no `isBoolean()` appears in the CharSequence source or the 0.18 catalogue I read. — [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- Password: `password(policy -> ...)` with `CharSequencePasswordPoliciesBuilder`: `uppercase()`/`uppercase(int)`, `lowercase()`/`lowercase(int)`, `alphabets()`/`alphabets(int)` (0.8.1), `numbers()`/`numbers(int)`, `symbols()`/`symbols(int)` (ASCII, not letters/digits/spaces), `strong()` = uppercase+lowercase+numbers+symbols; counts must be > 0. `required(...)` requires all listed policies (`password.required`), `optional(int, ...)` at least N (`password.optional`); custom `PasswordPolicy` instances allowed. An empty value is still checked; only `null` skipped. — [CharSequencePasswordPoliciesBuilder.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/password/CharSequencePasswordPoliciesBuilder.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)

**String length units: code points, graphemes, bytes, normalization, variation selectors**
- Size checks count Unicode code points after removing ignored variation selectors and normalizing; default form is NFC (a kana plus combining voiced mark counts as 2 after NFC, not 3). `normalizer(Form)` sets or (`null`) disables normalization; returns a new constraint, original unchanged. — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html); [CharSequenceConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CharSequenceConstraint.java)
- `emoji()` switches the following size check to extended grapheme clusters (ZWJ emoji sequences and `"\r\n"` count as one). The old `Emoji` class was removed in 0.18. — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- `variant(opts -> opts.ivs(...).svs(...).fvs(...))` removes ideographic, standardized and Mongolian free variation selectors before measuring. A value made only of ignored selectors is treated as empty. — same sources
- `asByteArray()` / `asByteArray(Charset)` (default UTF-8) then `fixedSize`/`greaterThan`/... measures encoded bytes; keys `byteSize.*` carry limit and actual size. — same sources; [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- `codePoints(...)` with a `CodePoints` set, `Set<Integer>`, an inclusive `(begin, end)` range or several `Range`s, then `.asWhiteList()` (all code points must be in the set) or `.asBlackList()` (none may be). Ready sets in `CodePoints`, `AsciiCodePoints`, `UnicodeCodePoints`. Violation lists the offending code points (`notAllowed` param). — same sources
- `normalizer`, `emoji` and `variant` are not constraints themselves; the size constraint after them reports. — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)

**Value transforms (0.18)**
- 0.18.0 added value transforms "trim, lower case, normalize"; the docs show `c.trim()` and `c.toLowerCase()` inside the constraint lambda, plus `preprocess(f)` (transform before constraints; null not transformed) and `map(f)` (convert the validated value to a domain type). — [YAVI releases](https://github.com/making/yavi/releases); [Value Objects and Transforms](https://yavi.ik.am/0.18/en/value-objects.html)

**Numbers**
- Integral (`Byte`, `Short`, `Integer`, `Long`, `BigInteger`) and `BigDecimal`: `greaterThan(min)`, `greaterThanOrEqual(min)`, `lessThan(max)`, `lessThanOrEqual(max)` (bound passed as message arg), `positive()` (> 0), `positiveOrZero()`, `negative()` (< 0), `negativeOrZero()` (sign checks since 0.10.0). `null` always passes. — [NumericConstraintBase.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/base/NumericConstraintBase.java)
- `multipleOf(V divisor)` (0.18.0; `ExactNumericConstraintBase`): Byte, Short, Integer, Long, BigInteger, BigDecimal only; divisor must be > 0 else `IllegalArgumentException`; zero is a multiple of everything. Excluded from Double/Float because binary fractions are inexact ("0.3 is not a multiple of 0.1"). — [ExactNumericConstraintBase.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/base/ExactNumericConstraintBase.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- `BigDecimal` only: `fractionDigits(max)` (at most max digits after the point; trailing zeros not counted), `integerDigits(max)` (at most max before the point; the zero in `0.5` not counted). Comparisons use `compareTo`, so scale is ignored; scale is not changed (use `preprocess`/`map`). — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- `Double`/`Float`: bounds and sign checks only, no `multipleOf`; `NaN` fails every bound and comparison. — same
- `Character`: comparisons and sign checks on the char's numeric value; zero is `Character.MIN_VALUE`. — same

**Boolean**: `notNull`, `isNull`, `isTrue()` (`boolean.isTrue`), `isFalse()` (`boolean.isFalse`). — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)

**Temporal** (`LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `ZonedDateTime`, `Instant`, `Year`, `YearMonth`)
- `past()`/`past(Clock)`, `pastOrPresent()`/`(Clock)`, `future()`/`(Clock)`, `futureOrPresent()`/`(Clock)`. No-arg forms use `Clock.systemDefaultZone()`; "now" is re-read each validation.
- `before(Supplier<V>)`, `beforeOrEqual`, `after`, `afterOrEqual`, each with a `boolean memoize` overload (0.11.1; default `true`, supplier called at most once per validation so the comparison and the message use the same value).
- `between(Supplier from, Supplier to)` (0.11.1): strict on both ends; `IllegalArgumentException` at evaluation if from > to.
- `fieldPredicate(TemporalField, LongPredicate)`: checks one field (key `temporal.field`, field as arg).
- `null` passes all temporal checks. — [TemporalConstraintBase.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/base/TemporalConstraintBase.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)

**Collections, arrays, maps, enums**
- Collection and arrays (`Object[]`, and each primitive array type): `notEmpty`, `fixedSize`, four size bounds (`min`/`max`, `actualSize` params), `contains(E)`, `unique()` (0.8.3; message lists duplicates), `unique(Function key)` (0.18.0; key `collection.uniqueBy`; null element has null key), `containsAll(Collection)` (0.14.3; message lists missing values). Null container valid except for `notEmpty`. — [CollectionConstraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/constraint/CollectionConstraint.java); [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- Map: `notEmpty`, `fixedSize`, size bounds, `containsKey(K)`, `containsValue(V)`. — [Built-in Constraints](https://yavi.ik.am/0.18/en/built-in-constraints.html)
- Enum: `notNull`, `isNull`, `oneOf(E...)` (list must not be empty). — same
- Optional: I found no `Optional`-typed constraint class in `am.ik.yavi.constraint`; optionality is handled at the schema level (`optional()`, `defaultValue`, `nestIfPresent`, `forEachIfPresent`). — [constraint package listing](https://github.com/making/yavi/tree/develop/src/main/java/am/ik/yavi/constraint); [Optional and Default Values index](https://yavi.ik.am/0.18/en/index.html)

**Errors carry arguments, not just messages**
- Each `ViolationMessage` has a stable `messageKey` (e.g. `numeric.greaterThan`, `container.lessThanOrEqual`, `charSequence.email`) and a default `MessageFormat` with positional args: `{0}` is the property name, then limits, then the actual value or size. — [ViolationMessage.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/ViolationMessage.java)
- `ConstraintViolation` exposes `name()` (path such as `tags[1]`), `path()` (`PathSegment.Property`/`Index`), `pointer()` (RFC 6901 JSON pointer), `messageKey()`, `message()`, `args()` (positional), `params()` (by name, e.g. `min`, `max`, `actualSize`, `duplicates`, `missing`, `notAllowed`), `violatedValue()`, `label()`. Immutable. `violations.details()` gives serialisable `ViolationDetail` records (`Simple`, `NoAlternativeMatched`) without the violated value; `messagesByName()`/`messagesByPointer()` give maps. An `anyOf` failure is `ConstraintViolation.NoAlternativeMatched` with one `ConstraintViolations` per alternative. — [Violations](https://yavi.ik.am/0.18/en/violations.html)
- A custom predicate implementing `ViolatedArguments` contributes its own args to the message. — [Constraint.java](https://raw.githubusercontent.com/making/yavi/develop/src/main/java/am/ik/yavi/core/Constraint.java)

**Composition: nesting, collections, conditions, cross-field, groups, fail-fast**
- `nest` / `nestIfPresent` (nested object; names like `country.name`), `forEach` / `forEachIfPresent` (each element of a collection, map value or array; names like `histories[0].revision`). — [Object Validation](https://yavi.ik.am/0.18/en/using-yavi.html)
- `constraintOnCondition(condition, builder)` with `ConstraintCondition.hasAttribute`/`hasAttributeWithValue`; `constraintOnGroup(group, builder)` with `ConstraintGroup.of("CREATE")` / `ConstraintGroup.DEFAULT`. — same
- `constraintOnTarget(predicate, name, key, message)`: cross-field rule over the whole object. In the 0.18 schema API, it runs only when every property is valid, so a cross-field rule never hides a field violation; all failing rules are reported. — [Cross-Field Rules](https://yavi.ik.am/0.18/en/cross-field-rules.html)
- `failFast(true)` stops at the first violation and propagates into nested validators; `conflictStrategy(NOOP|OVERRIDE)`. — [Object Validation](https://yavi.ik.am/0.18/en/using-yavi.html)

**Parse, don't validate**
- 0.18 is "input-first": a schema (`Yavi.schema()` with `_string`, `_integer` ... then `fromMap(Car::new)`) creates the object only when every property is valid; `validate()` returns a sealed `Validated<T>` (`Valid`/`Invalid`). The same schema reads maps, JSON trees and request parameters. — [YAVI README](https://raw.githubusercontent.com/making/yavi/develop/README.md)
- Fallible factories: `flatFromMap(f)` / `flatApply(f)` return `Validated.successWith(...)` or `Validated.failureWith(ViolationMessage.of(...))`; run only when all arguments are valid. — [Cross-Field Rules](https://yavi.ik.am/0.18/en/cross-field-rules.html)
- Domain primitive pattern: `public static final StringValidator<Email> VALIDATOR = Yavi._string("email", c -> c.trim().notBlank().email()).map(Email::new);` with a private constructor and `of(value) = VALIDATOR.validated(value)`; a schema can reuse it as `._string(Email.VALIDATOR)`. — [Value Objects and Transforms](https://yavi.ik.am/0.18/en/value-objects.html)
- Applicative accumulation: `a.combine(b).apply(ContactInfo::new)` (up to 16 inputs, `ValidatedCombiningN`), `Validations.combine(a, b).apply(f)`, `Validated.sequence/traverse/traverseIndexed/traverseOptional`. "every validation is executed and every violation is accumulated"; the function runs only when all are valid. — [Combining Results](https://yavi.ik.am/0.18/en/combining-validation-results.html)

### Inferences
- YAVI's message-arg conventions map closely onto a data-class error design: each check has a stable key plus named params (`min`, `max`, `actualSize`, `duplicates`, `missing`, `notAllowed`), which is the same information an `expected`/`actual` data class would carry.
- YAVI's string-size handling is the only one in this group that treats Unicode seriously (NFC by default, opt-in graphemes, bytes, variation selectors); the others measure `String.length()` UTF-16 units (inferred for mvallim and OVal; not verified in their source).
- Its design choices to note: empty strings pass format checks (presence is a separate check); `null` passes in classic mode; integer-only `multipleOf`; strict, exclusive `between` for temporals.

### Gaps
- Whether `charSequence.boolean` corresponds to a public check: not found in the sources read.
- The full list of 0.18 built-in transforms (beyond `trim`, `toLowerCase`, and "normalize" in release notes) was on the "Defining a Schema" page, which I did not fetch.
- The exact positional order of `args()` per constraint is not documented on the Violations page; it is inferred from the default message formats (`{0}` name, then limits, then actual).
- The older `ArgumentsValidatorBuilder` / `Arguments1..16` classic API was not confirmed in the 0.18 docs I read (the "Argument Validation" page exists but was not fetched).

---

## What does OVal's annotation set include?

### Takeaway
OVal 3.2.1 (Sept 2021, repo archived the next day) is annotation-driven, with about 40 constraints including several not in Bean Validation: `@HasSubstring`, `@MemberOf`/`@NotMemberOf`, `@MemberOfEnum`, `@NotMatchPattern`, `@EqualToField`/`@NotEqualToField`, `@InstanceOf`/`@InstanceOfAny`, `@NoSelfReference`, `@DateRange`/`@RelativeDateRange`, `@AssertURL`, `@NotNegative`, script-based `@Assert`, `@CheckWith`, `@ValidateWithMethod`. Every constraint shares `errorCode`, `message`, `severity`, `profiles`, `target`, `when` and `appliesTo`.

### Cited Findings
- Full list of constraint annotations in `net.sf.oval.constraint`: `@Assert`, `@AssertConstraintSet`, `@AssertFalse`, `@AssertFieldConstraints`, `@AssertNull`, `@AssertTrue`, `@AssertURL`, `@AssertValid`, `@CheckWith`, `@DateRange`, `@Digits`, `@Email`, `@EqualToField`, `@Future`, `@HasSubstring`, `@InstanceOf`, `@InstanceOfAny`, `@Length`, `@MatchPattern`, `@Max`, `@MaxLength`, `@MaxSize`, `@MemberOf`, `@MemberOfEnum`, `@Min`, `@MinLength`, `@MinSize`, `@NoSelfReference`, `@NotBlank`, `@NotEmpty`, `@NotEqual`, `@NotEqualToField`, `@NotMatchPattern`, `@NotMemberOf`, `@NotNegative`, `@NotNull`, `@Past`, `@Range`, `@RelativeDateRange`, `@Size`, `@ValidateWithMethod` (plus an `exclusion` subpackage not inspected). — [OVal constraint package](https://github.com/sebthom/oval/tree/master/src/main/java/net/sf/oval/constraint)
- Common attributes on each annotation: `appliesTo` (`ConstraintTarget[]`, default `VALUES`; for arrays/collections/maps chooses container, values (and keys) to check), `errorCode` (default the annotation's FQN, e.g. `net.sf.oval.constraint.DateRange`), `message` (default `<FQN>.violated`, a resource key), `profiles` (`String[]`), `severity` (`int`, default 0), `target` (path such as `owner.id` or `jxpath:owner/id` to validate a nested value), and `when` (script formula like `groovy:_this.amount > 10`, with `_this` and `_value`). Each is `@Repeatable` via a nested `.List`. Most constraints pass on `null`. — [DateRange.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/DateRange.java); [MatchPattern.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/MatchPattern.java)
- `@DateRange(min, max, format, tolerance)`: bounds are strings in a `SimpleDateFormat` `format` (default: locale format), special values `now`, `today`, `yesterday`, `tomorrow`; `tolerance` in ms for clock skew; empty bound means unchecked; null passes. — [DateRange.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/DateRange.java)
- `@RelativeDateRange(minus, plus, format, tolerance)`: ISO-8601 durations (`Duration.parse`) subtracted from / added to now; tolerance in seconds. — [RelativeDateRange.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/RelativeDateRange.java)
- `@AssertURL(connect = false, permittedURISchemes = {HTTP, HTTPS, FTP})`: optionally tries to connect to the URL. — [AssertURL.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/AssertURL.java)
- `@MemberOf(value: String[], ignoreCase = false)`: the value's string representation must be in the array (`@NotMemberOf` is the inverse). — [MemberOf.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/MemberOf.java)
- `@MatchPattern(pattern: String[], matchAll = true, flags: int[])`: several regexes, all or any must match. — [MatchPattern.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/MatchPattern.java)
- `@HasSubstring(value, ignoreCase = false)`. — [HasSubstring.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/HasSubstring.java)
- `@Email(allowPersonalName = true)`: accepts RFC 822 `"Personal Name <user@host.domain>"` by default. — [Email.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/Email.java)
- `@EqualToField(value, useGetter = false, declaringClass = Void.class)`: compares against another field of the same object (cross-field). — [EqualToField.java](https://raw.githubusercontent.com/sebthom/oval/master/src/main/java/net/sf/oval/constraint/EqualToField.java)
- User guide: `@Length(min, max)`; `@Min`/`@Max` with an `inclusive` flag; `@Range(min, max)`; `@Future`/`@Past` with `min`/`max` accepting `"now"`; `@Assert(expr, lang)` in BeanShell, Groovy, JEXL, JavaScript, MVEL, OGNL or Ruby with `_value`/`_this`; `@AssertValid` recurses into a referenced object; `@AssertFieldConstraints` applies a field's constraints to a parameter; `@CheckWith` references a class implementing `CheckWithCheck.SimpleCheck`; `@ValidateWithMethod(methodName, parameterType)` calls a boolean method on the same class. Messages always have `{context}` and `{invalidValue}` variables; custom checks add more via `createMessageVariables`. Profiles can be switched at runtime with `enableProfile`/`disableProfile`. Programming-by-contract via `@Guarded`, `@Pre`, `@Post`, `@PreValidateThis`, `@PostValidateThis` (AspectJ or Spring AOP). — [OVal User Guide](https://sebthom.github.io/oval/USERGUIDE.html)

### Inferences
- OVal's errors are code plus message-variable map plus severity, with a resource key per constraint; this is closer to YAVI's key+args than to Bean Validation's interpolated message, but values are untyped strings.
- Checks that OVal has and the others mostly lack: `@NotMemberOf`/`@NotEqual` (deny lists), `@InstanceOfAny`, `@NoSelfReference`, multi-pattern `@MatchPattern`, relative date windows (`@RelativeDateRange`), and a clock-skew tolerance.

### Gaps
- Exact attributes of `@Digits`, `@Length`, `@Size`, `@Range`, `@NotBlank`, `@NotEmpty`, `@InstanceOfAny`, `@NoSelfReference`, `@MemberOfEnum`, `@NotNegative` and the `exclusion` subpackage were not read from source (the user guide only names some attributes). The full `URIScheme` enum was not read. The meaning of `today`/`yesterday`/`tomorrow` is not defined in the Javadoc.
- Older OVal docs at oval.sourceforge.net redirect to a 404; the GitHub-hosted user guide was used instead.

---

## What do Vavr and Functional Java provide: combinators only, or built-in checks?

### Takeaway
Both provide only the `Validation` data type and combinators for accumulating errors, no domain checks. Functional Java's only "built-in checks" are `parseByte/Short/Int/Long/Float/Double` returning `Validation<NumberFormatException, X>`, and `condition(boolean, E, T)`. Vavr adds `Validation.cond()` in 0.11.0 and nothing else check-like.

### Cited Findings
- Vavr `io.vavr.control.Validation<E, T>`: statics `valid`, `invalid`, `fromEither`, `fromTry` (→ `Validation<Throwable,T>`), `sequence(Iterable)` (all errors collected into a `Seq`), `traverse`, `narrow`, `combine(v1..v8)` returning `Builder`, `Builder3` ... `Builder8`; instance `ap`, `bimap`, `combine`, `filter` (returns `Option`), `flatMap`, `fold`, `forEach`, `get`, `getError`, `getOrElseGet`, `map`, `mapError`, `orElse`, `peek`, `swap`, `toEither`, plus everything from `Value`. "Built-in checks: None." — [Vavr 0.10.4 Validation Javadoc](https://www.javadoc.io/static/io.vavr/vavr/0.10.4/io/vavr/control/Validation.html)
- Vavr 0.11.0 added `Validation.cond()` and for-comprehension support for Validations; 1.0.0 is a drop-in replacement for 0.11.0; 1.1.0 fixed a null check in `Validation#peek` and reduced allocation in `map`/`mapError`; maintainers are working on 2.0.0. — [Vavr releases](https://github.com/vavr-io/vavr/releases)
- Functional Java `fj.data.Validation<E, T>` ("Isomorphic to Either"): factories `success`, `fail`, `failNEL` (error as a one-element `NonEmptyList`), `condition(boolean, E, T)`, `validation(Either)`; parsers `parseByte`, `parseShort`, `parseInt`, `parseLong`, `parseFloat`, `parseDouble` (each also as an `F<String, Validation<...>>` constant), no boolean or char parsers; `fails`, `successes`, `partition`; `sequence(Semigroup<E>, List)` (cumulative) and `sequenceNonCumulative` (collects into `List<E>`); `accumulate(Semigroup<E>, va, ..., vh, f)` up to 8 validations with semigroup-combined errors, and list-based `accumulate(v2..v8, F8)` returning `Validation<List<E>, ...>`; `nel()` lifts the error to `NonEmptyList<E>`; `filter` returns `Option`, not a failure; `FailProjection` via `f()`. — [fj Validation.java](https://raw.githubusercontent.com/functionaljava/functionaljava/series/5.x/core/src/main/java/fj/data/Validation.java)

### Inferences
- These are the analogues of kotlin-result's `Result` + `zip`/`combine`; they offer no checks to copy, only API shapes: FJ's error accumulation is parameterised by a `Semigroup<E>` (or a `NonEmptyList`), Vavr's by `Seq<E>`, and both cap fixed-arity combine at 8.

### Gaps
- Vavr 1.x Javadoc could not be fetched (javadoc.io 404 for 1.0.0); the method list is from 0.10.4 plus release notes. The signature of `Validation.cond()` was not confirmed.

---

## What does java-fluent-validator (mvallim) provide?

### Takeaway
A .NET FluentValidation-style library (1.10.1, May 2026) whose built-ins are static `Predicate` factories, each usually overloaded to take a fixed value, a `Function<T, X>` extractor, or two extractors (built-in cross-field comparison). It covers strings (alpha/numeric/number/date-parse/size/contains/matches/equals/in-collection), any `Comparable`, collections, maps, objects, booleans, and seven date/time families. "Now" is read with `LocalDateTime.now()`, no `Clock`.

### Cited Findings
- `StringPredicate`: `isAlpha`, `isAlphaNumeric`, `isNumeric` (digits only, non-empty), `isNumber` (parses as `BigDecimal`), `isDate(pattern)`, `isDateTime(pattern)`, `isTime(pattern)` (strict resolution), `stringContains`, `stringMatches(regex)` (full match), `stringEmptyOrNull`, `stringEquals`, `stringEqualsIgnoreCase`, `stringSize(n)`, `stringSizeBetween(min, max)` (inclusive), `stringSizeGreaterThan`, `stringSizeGreaterThanOrEqual`, `stringSizeLessThan`, `stringSizeLessThanOrEqual` (each also comparing the lengths of two extracted strings), `stringInCollection` (fixed or extracted collection). — [StringPredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/StringPredicate.java)
- `ComparablePredicate` (any `Comparable`, so numbers, BigDecimal, temporals): `between` (exclusive, 8 overloads mixing fixed/extracted bounds), `betweenInclusive` (8 overloads), `equalTo`, `greaterThan`, `greaterThanOrEqual`, `lessThan`, `lessThanOrEqual` (each with fixed or extracted target). — [ComparablePredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/ComparablePredicate.java)
- `CollectionPredicate`: `empty` (null or empty), `hasAny`, `hasItem`, `hasItems` (all), `hasSize` (fixed or extracted), `hasSizeBetween` (Javadoc says exclusive), `hasSizeBetweenInclusive`. — [CollectionPredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/CollectionPredicate.java)
- `MapPredicate`: `mapGet(key, predicate)` (value at key satisfies predicate), `containsKey`, `containsValue`. — [MapPredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/MapPredicate.java)
- `ObjectPredicate`: `equalObject` (non-null and equal; fixed or two extractors), `instanceOf(Class)`, `nullValue`. `LogicalPredicate`: `isTrue`, `isFalse`, `not(predicate)`. — [ObjectPredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/ObjectPredicate.java); [LogicalPredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/LogicalPredicate.java)
- `LocalDatePredicate`: `localDateAfter`, `localDateAfterOrEqual`, `localDateBefore`, `localDateBeforeOrEqual`, `localDateBetween` (exclusive), `localDateBetweenOrEqual` (inclusive), `localDateEqualTo`, `localDateAfterToday`, `localDateAfterOrEqualToday`, `localDateBeforeToday`, `localDateBeforeOrEqualToday`, `localDateIsToday`. — [LocalDatePredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/LocalDatePredicate.java)
- `LocalDateTimePredicate`: the same set plus `localDateTimeAfterNow`, `localDateTimeBeforeNow`; "now" via `LocalDateTime.now()` called inside the lambda, no `Clock`. `LocalTimePredicate`: `localTimeAfterNow`, `localTimeBeforeNow`, `localTimeEqualTo`, `localTimeAfter(OrEqual)`, `localTimeBefore(OrEqual)`, `localTimeBetween(OrEqual)`. `DatePredicate`, `DateTimePredicate`, `TimePredicate`: `xBetween`, `xEqualTo`, `xGreaterThan(OrEqual)`, `xLessThan(OrEqual)`. — [LocalDateTimePredicate.java](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/src/main/java/br/com/fluentvalidator/predicate/LocalDateTimePredicate.java); [Predicate methods doc](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/documentation/6-predicate-methods.md)
- Builder: `ruleFor(getter)`, `must(predicate)`, `when(predicate)` (rule applies only if), `whenever(predicate)`, `withValidator(validator)` (nested), `withMessage`, `withCode`, `withFieldName`, `withAttempedValue` [sic] (each with a `Function<T, …>` form), `critical()` / `critical(Class<? extends ValidationException>)`, `handlerInvalidField(...)` returning `Collection<Error>`; errors are created as `Error.create(field, message, code, value)`. — [Builder methods doc](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/documentation/5-builder-methods.md); [README](https://raw.githubusercontent.com/mvallim/java-fluent-validator/master/README.md)
- A companion repo `mvallim/java-fluent-validator-predicates` is described as offering built-in predicates. — [search result listing](https://github.com/mvallim/java-fluent-validator)

### Inferences
- The two-extractor overloads are how this library does cross-field checks (e.g. `stringSizeLessThan(source, target)`, `localDateBefore(start, end)`), all as plain predicates. The Maven `0.0.2` (2023) directory under the same group is likely that companion artifact (unverified).
- Errors are message/code/field/attemptedValue, so limits are not carried as structured data.

### Gaps
- Whether `DatePredicate`/`DateTimePredicate`/`TimePredicate` take `String` dates with patterns was not verified. `ruleForEach` and `ValidationResult` were not documented on the pages read.

---

## What do neoremind fluent-validator and valid4j/Hamcrest provide?

### Takeaway
Neither has a useful catalogue of its own. neoremind/Baidu fluent-validator (1.0.9, 2017, dormant) is a chaining framework (`on`, `onEach`, `when`, `failFast`/`failOver`) where you write `Validator` classes or delegate to Hibernate Validator. valid4j (0.5.0, 2015) wraps Hamcrest matchers in `require`/`ensure`/`validate` and throws on the first failure, so it doesn't accumulate.

### Cited Findings
- fluent-validator: no built-in validators in core; you implement `Validator` or extend `ValidatorHandler`; `HibernateSupportedValidator` (module `fluent-validator-jsr303`) runs JSR 303 annotations. `ValidationError` has `errorMsg`, `field`, `invalidValue`, `errorCode`. `Result` (`isSuccess`, `getErrorMsgs`, `getErrorNumber`) or `ComplexResult` (errors plus time elapsed). `failFast()` vs `failOver()`, `when()` conditions, `onEach()` for Iterable/array elements, `putClosure2Context` for lazily computed shared values. — [neoremind/fluent-validator](https://github.com/neoremind/fluent-validator)
- valid4j: `require(value, matcher)`, `ensure(...)`, `validate(value, matcher, otherwiseThrowing(Ex.class))`; returns the value so it can be used inline; failures throw (`RequireViolation` etc.); relies on Hamcrest matchers. Successor `valid8j` swaps Hamcrest for pcond predicates. — [valid4j](https://github.com/valid4j/valid4j); [search results](https://www.github.com/moneyforward/valid8j)
- Hamcrest matchers (3.0, Aug 2024): logical `allOf`, `anyOf`, `not`; object `equalTo`, `hasToString`, `instanceOf`, `isCompatibleType`, `notNullValue`, `nullValue`, `sameInstance`; beans `hasProperty`; collections `array`, `hasEntry`, `hasKey`, `hasValue`, `hasItem`, `hasItems`, `hasItemInArray`; numbers `closeTo`, `greaterThan`, `greaterThanOrEqualTo`, `lessThan`, `lessThanOrEqualTo`; text `equalToIgnoringCase`, `equalToIgnoringWhiteSpace`, `containsString`, `startsWith`, `endsWith`. — [Hamcrest tutorial](https://hamcrest.org/JavaHamcrest/tutorial)

### Inferences
- Hamcrest's `closeTo` (tolerance comparison for floating point) and `equalToIgnoringWhiteSpace` are the only checks here not found in YAVI.

### Gaps
- The full Hamcrest 3.0 `Matchers` class has more than the tutorial lists (e.g. `emptyString`, `blankString`, `hasSize`, `matchesPattern`, `emptyIterable`, `oneOf`/`in`), recalled but not verified in this session.

---

## Which other actively used Java libraries in this style exist, and what checks do they offer?

### Takeaway
Validol (tiny, JSON-oriented) is a true parse-don't-validate design but has few checks. Apache Commons Validator (1.11.0, July 2026) isn't fluent, but its `routines` package is the most complete catalogue of format checks in Java (IBAN, ISBN, ISIN, ISSN, credit cards, domains/TLDs, check-digit algorithms) and a common source for others' checks. Other small fluent libraries (c0stra/fluent-validation-support, holmes-validation, bduisenov/validator) turned up but were not examined.

### Cited Findings
- Validol 0.2.0 blocks: `WellFormedJson`, `IsJsonObject`, `Required`, `IndexedValue`, `AsString`, `AsInteger`, `AsDate` (with `SimpleDateFormat`), `FastFail`, `NamedBlocOfNameds`, `NamedBlocOfUnnameds` (arrays, each element mapped by a closure), `UnnamedBlocOfNameds`, `SwitchTrue`/`Specific` (conditional branches). Each returns `Result<T>`, which holds the constructed object (e.g. `OrderRegistrationRequestData`) on success or an error structure on failure; validated values are passed into constructors of value objects. — [Validol Quick start](https://validol.readthedocs.io/en/latest/quick_start.html); [Validol on GitHub](https://github.com/wrong-about-everything/Validol)
- Apache Commons Validator 1.11.0 routines: `EmailValidator`, `UrlValidator` (scheme, authority, path, query, fragment), `DomainValidator` (domains and TLDs, updateable overrides), `InetAddressValidator`, `IBANValidator` (+ `IBANValidatorStatus`), `ISBNValidator` (10 and 13), `ISINValidator`, `ISSNValidator`, `CreditCardValidator` (with ranges), `CodeValidator` (format+length+check digit), `RegexValidator`, and parse-and-convert validators `Byte/Short/Integer/Long/Float/Double/BigInteger/BigDecimal/Currency/Percent/Date/Time/CalendarValidator`. Check digits: `ABANumber`, `CUSIP`, `EAN13`, `IBAN`, `ISBN`, `ISBN10`, `ISIN`, `Luhn`, `Modulus` (base), `Sedol`, `Verhoeff`. — [Commons Validator routines](https://commons.apache.org/proper/commons-validator/apidocs/org/apache/commons/validator/routines/package-summary.html)
- Other fluent Java libraries found by search: `c0stra/fluent-validation-support` ("ready to use procedural or fluent builders of various validation criteria"), `holmes-org/holmes-validation`, `bduisenov/validator` ("zero dependency, purely functional"). — [search results](https://github.com/holmes-org/holmes-validation)

### Inferences
- The number "validators" in Commons Validator return the parsed value or `null`, which is the same parse-to-type idea as YAVI's `isInteger()` family but returning the value (recalled; the summary page says "validates and converts").
- I found nothing called "jvalidations" or a distinct "Fluent Validation for Java" beyond mvallim's library.

### Gaps
- Status and checks of c0stra/fluent-validation-support, holmes-validation and bduisenov/validator were not examined. Validol's release date and the shape of its error structure are not documented on the pages read.
