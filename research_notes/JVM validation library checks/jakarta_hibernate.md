# Jakarta Bean Validation 3.x and Hibernate Validator 9.x built-in constraints

Sources used, and how they were read:
- Jakarta Validation 3.1 specification (Final, released 2024-03-28), chapter 8 "Built-in Constraint definitions", which reproduces each annotation's Javadoc. Abbreviated below as [Spec 3.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1).
- Hibernate Validator reference guide, page title "Hibernate Validator 9.2.0.Final", section 2.3 "Built-in constraints". Abbreviated as [HV guide 9.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/). (The old docs.jboss.org URL now 301-redirects here.)
- Hibernate Validator source, `main` branch, shallow clone of commit `90308782` dated 2026-12-09, whose `pom.xml` says `10.0.0-SNAPSHOT`. Validator classes are under `engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/` (`bv/` for Jakarta constraints, `hv/` for Hibernate ones) and annotations under `engine/src/main/java/org/hibernate/validator/constraints/`. Abbreviated as [HV source](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator). Caveat: this is the post-9.2 main branch, so a detail read from source could differ from 9.2.0.Final in a few places, though every constraint in the source also appears in the 9.2 guide.
- [HV changelog](https://github.com/hibernate/hibernate-validator/blob/main/changelog.md): 9.2.0.Final released 2026-11-20; 9.1.0.Final released 2025-11-07.

## Q1. The full list of Jakarta built-in constraints and their exact semantics

### Takeaway
Jakarta Validation 3.1 defines 22 built-in constraints in `jakarta.validation.constraints`. Apart from `@NotNull`, `@NotEmpty` and `@NotBlank`, every one treats `null` as valid, so null handling is left to `@NotNull`. `@Size` counts UTF-16 `char`s, not code points; `@Min`/`@Max`/`@DecimalMin`/`@DecimalMax`/`@Digits` officially exclude `float`/`double` because of rounding. Hibernate Validator widens several to more types and treats NaN as always invalid.

### Cited Findings

General rules
- All built-in constraints are in `jakarta.validation.constraints`; providers must supply implementations, and those can be overridden by XML mapping — [Spec 3.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- Every constraint has the reserved attributes `message`, `groups` and `payload` (plus `validationAppliesTo` for cross-parameter ones); all other attributes are "constraint-specific" — [Spec 3.1 §3.1.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1); [HV guide 9.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/)
- The spec recommends that a constraint like `@Email` "return `true` on a null object", leaving null checks to `@NotNull` — [Spec 3.1 §3.4](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- Version history: Bean Validation 2.0 added `@Email`, `@NotEmpty`, `@NotBlank`, `@Positive`, `@PositiveOrZero`, `@Negative`, `@NegativeOrZero`, `@PastOrPresent`, `@FutureOrPresent`, and `java.time` support for `@Past`/`@Future` — [Spec 3.1 changelog section](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1). `inclusive` on `@DecimalMin`/`@DecimalMax` is `@since 1.1` — same source.
- HV allows some Jakarta constraints on more types than the spec requires (e.g. `@Max` on strings), noted as a portability risk — [HV guide 9.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/)

Catalogue (spec semantics, then HV implementation detail)

| Constraint | Types (spec; "+HV" = HV extras) | Parameters | Semantics and edge cases |
|---|---|---|---|
| `@Null` | any | none | Must be `null` |
| `@NotNull` | any | none | Must not be `null` |
| `@AssertTrue` | `boolean`, `Boolean` | none | Must be true; `null` valid |
| `@AssertFalse` | `boolean`, `Boolean` | none | Must be false; `null` valid |
| `@Min` | `BigDecimal`, `BigInteger`, `byte`, `short`, `int`, `long` and wrappers; +HV any `Number`, `CharSequence` (parsed numerically), `javax.money.MonetaryAmount` | `long value` | value >= min, inclusive; `null` valid. Spec: "`double` and `float` are not supported due to rounding errors (some providers might provide some approximative support)" |
| `@Max` | same as `@Min` | `long value` | value <= max, inclusive; `null` valid; same float note |
| `@DecimalMin` | `BigDecimal`, `BigInteger`, `CharSequence`, `byte`, `short`, `int`, `long` and wrappers; +HV any `Number`, `MonetaryAmount` | `String value` (BigDecimal string form), `boolean inclusive = true` | >= min if inclusive, > min if not; `null` valid; float note applies |
| `@DecimalMax` | same | `String value`, `boolean inclusive = true` | <= max if inclusive, < max if not |
| `@Negative` | `BigDecimal`, `BigInteger`, `byte`, `short`, `int`, `long`, `float`, `double` and wrappers; +HV `CharSequence`, any `Number`, `MonetaryAmount` | none | Strictly < 0 ("0 is considered as an invalid value"); `null` valid. Since 2.0 |
| `@NegativeOrZero` | same | none | <= 0; `null` valid. Since 2.0 |
| `@Positive` | same | none | Strictly > 0; `null` valid. Since 2.0 |
| `@PositiveOrZero` | same | none | >= 0; `null` valid. Since 2.0 |
| `@Size` | `CharSequence` (length), `Collection` (size), `Map` (size), arrays (length) | `int min = 0`, `int max = Integer.MAX_VALUE` | min <= size <= max, both inclusive; `null` valid |
| `@Digits` | `BigDecimal`, `BigInteger`, `CharSequence`, `byte`, `short`, `int`, `long` and wrappers; +HV any `Number`, `MonetaryAmount` | `int integer`, `int fraction` (both maxima) | At most `integer` integral digits and `fraction` fractional digits; `null` valid |
| `@Past` | 16 temporal types (see Q3); +HV Joda `ReadablePartial`/`ReadableInstant` | none | Strictly before now; `null` valid |
| `@PastOrPresent` | same | none | Before or equal to now; `null` valid. Since 2.0 |
| `@Future` | same | none | Strictly after now; `null` valid |
| `@FutureOrPresent` | same | none | After or equal to now; `null` valid. Since 2.0 |
| `@Pattern` | `CharSequence` | `String regexp`, `Pattern.Flag[] flags = {}` | Must match the Java regex (whole-string match); `null` valid. Flags: `UNIX_LINES`, `CASE_INSENSITIVE`, `COMMENTS`, `MULTILINE`, `DOTALL`, `UNICODE_CASE`, `CANON_EQ`, each mapped to the `java.util.regex.Pattern` constant |
| `@NotEmpty` | `CharSequence` (length), `Collection`, `Map`, arrays | none | Not `null` and size/length > 0. Since 2.0 |
| `@NotBlank` | `CharSequence` | none | Not `null` and "must contain at least one non-whitespace character". Since 2.0 |
| `@Email` | `CharSequence` | `String regexp = ".*"`, `Pattern.Flag[] flags = {}` | "Well-formed email address. Exact semantics of what makes up a valid email address are left to Jakarta Validation providers"; optional extra regexp must also match; `null` valid. Since 2.0 |

All rows: [Spec 3.1 ch. 8](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1) and [HV guide 9.2 §2.3.1](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/).

HV implementation details (edge cases)
- `@Size` on `CharSequence` uses `charSequence.length()`, i.e. UTF-16 code units, so an emoji outside the BMP counts as 2. HV throws at initialisation if `min < 0`, `max < 0` or `max < min` — [HV source: SizeValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/size/SizeValidatorForCharSequence.java)
- `@NotEmpty` on `CharSequence`: `null` invalid, otherwise `length() > 0`; a string of spaces passes — [HV source: NotEmptyValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/notempty/NotEmptyValidatorForCharSequence.java)
- `@NotBlank`: `null` invalid, otherwise `!charSequence.toString().isBlank()`. `String.isBlank()` uses `Character.isWhitespace`, so a non-breaking space (U+00A0) is not whitespace and a string of only NBSPs passes (inference from JDK semantics) — [HV source: NotBlankValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/NotBlankValidator.java). Note: the HV guide's description says "trimmed length is greater than 0", which is older wording; the code uses `isBlank()` — [HV guide 9.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/)
- `@AssertTrue`: `bool == null || bool` — [HV source: AssertTrueValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/AssertTrueValidator.java)
- NaN and infinities (HV, for `Double`/`Float`): `-Infinity` compares as less than any bound and `+Infinity` as greater; NaN is mapped to "less than" for `@Min`, `@DecimalMin`, `@Positive`, `@PositiveOrZero` and to "greater than" for `@Max`, `@DecimalMax`, `@Negative`, `@NegativeOrZero`. So NaN always fails, `+Infinity` passes `@Positive` and `@Min`, and `-Infinity` passes `@Negative` and `@Max` — [HV source: InfinityNumberComparatorHelper](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/InfinityNumberComparatorHelper.java), [NumberComparatorHelper](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/bound/NumberComparatorHelper.java), [NumberSignHelper](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/sign/NumberSignHelper.java), and the per-type `*ValidatorForDouble` classes
- Other `Number` subtypes (not the known ones) fall back to `doubleValue()` comparison — [HV source: NumberComparatorHelper](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/bound/NumberComparatorHelper.java)
- Numeric constraints on `CharSequence` (`@Min`, `@DecimalMin`, `@Positive`, ...) parse with `new BigDecimal(value.toString())`; a non-numeric string is invalid (`NumberFormatException` turns into a failed comparison/false). No trimming, so `" 5"` fails — [HV source: MinValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/bound/MinValidatorForCharSequence.java), [PositiveValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/number/sign/PositiveValidatorForCharSequence.java)
- `@Digits`: integer digits = `precision() - scale()`, fraction digits = `max(scale(), 0)`. For non-`BigDecimal` numbers HV first does `new BigDecimal(num.toString()).stripTrailingZeros()`; for `BigDecimal` and `CharSequence` it does not strip, so `BigDecimal("1.10")` has 2 fraction digits and fails `fraction = 1`. Non-numeric strings fail. Negative `integer`/`fraction` throw at initialisation — [HV source: DigitsValidatorForNumber](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/DigitsValidatorForNumber.java), [DigitsValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/DigitsValidatorForCharSequence.java)
- `@Pattern` compiles once at initialisation and uses `Matcher.matches()` (whole input), and adds the escaped regexp as the `regexp` message parameter — [HV source: PatternValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/PatternValidator.java)

Error data (message parameters): constraint attributes are exposed as message parameters, e.g. HV defaults `DecimalMin.message = must be greater than ${inclusive == true ? 'or equal to ' : ''}{value}`, `Digits.message = numeric value out of bounds (<{integer} digits>.<{fraction} digits> expected)`, `Size.message = size must be between {min} and {max}`, `Pattern.message = must match "{regexp}"`, `Email.message = must be a well-formed email address` — [HV source: ValidationMessages.properties](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/resources/org/hibernate/validator/ValidationMessages.properties). The violation also carries the invalid value (`${validatedValue}`) — same source (used by `Mod11Check.message`).

### Inferences
- A functional port needs to decide for each check whether `null` passes; Jakarta's convention (null passes everything except the three "not" checks) maps naturally onto nullable Kotlin types handled by a separate `required` check.
- The "expected/actual" error data the library wants corresponds to Jakarta's attributes (`min`, `max`, `value`, `inclusive`, `integer`, `fraction`, `regexp`) plus the validated value.
- `@Size` and `@Length` counting UTF-16 units rather than code points is a known divergence from what users usually mean by "characters"; HV added `@CodePointLength` for that (see Q2).

### Gaps
- I did not check whether a Jakarta Validation 4.0 spec has been finalised by late 2026; 3.1 (2024) is the latest I read. Its constraint list is unchanged from 2.0 as far as chapter 8 shows.
- I did not read every per-type validator (e.g. `MonetaryAmount`, `BigDecimal` `@DecimalMin` helper); behaviour stated for those is from the guide only.

## Q2. Extra constraints shipped by Hibernate Validator (9.2.0.Final, Nov 2026)

### Takeaway
HV 9.2 ships 41 general constraints plus 12 country-specific ones. 9.2 was a large release that added about two dozen constraints (string-content checks, IBAN/BIC, ISSN, hex, port, date-time format, password checks, Argentine/Brazilian/Paraguayan IDs). HV 9.0 removed its old duplicates of `@Email`, `@NotEmpty`, `@NotBlank` and the deprecated `@ModCheck`; `@SafeHtml` was removed earlier (7.0, after CVE-2019-10219).

### Cited Findings

Removed constraints
- 9.0 removed deprecated `org.hibernate.validator.constraints.ModCheck`, `NotEmpty`, `NotBlank` and `Email` (HV-2042, HV-2037, HV-2036, HV-2035) — [HV changelog](https://github.com/hibernate/hibernate-validator/blob/main/changelog.md)
- `@SafeHtml` was deprecated (HV-1740) after CVE-2019-10219 (HV-1739) and later removed (HV-1790) — [HV changelog](https://github.com/hibernate/hibernate-validator/blob/main/changelog.md)

General constraints. "Since" comes from each annotation's `@since` tag in [HV source](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator/constraints); blank means no tag (these are older, generally pre-6.0). Descriptions from [HV guide 9.2 §2.3.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/) unless another source is given.

| Constraint | Since | Types | Parameters (defaults) | Semantics and edge cases |
|---|---|---|---|---|
| `@Alphabetic` | 9.2 | `CharSequence` | none | Every char is `Character.isLetter(char)`; digits, whitespace, punctuation fail; `null` and empty valid |
| `@Alphanumeric` | 9.2 | `CharSequence` | none | Every char `Character.isLetterOrDigit(char)`; `null` and empty valid |
| `@BIC` | 9.2 | `CharSequence` | `allowLowercase=false`, `countryCodes={}`, `bankCodes={}` | ISO 9362 SWIFT code: length 8 or 11, ASCII letters/digits, alphanumeric institution prefix, valid ISO 3166-1 alpha-2 country; optional filtering by country and bank codes |
| `@BitcoinAddress` | 9.0.0 | `CharSequence` | `BitcoinAddressType[] value = ANY` | Valid Bitcoin address of the allowed types; `null` valid |
| `@CodePointLength` | (6.0.3 per validator `@version`) | `CharSequence` | `min=0`, `max=Integer.MAX_VALUE`, `normalizationStrategy=NONE` (`NFD`, `NFC`, `NFKD`, `NFKC`) | Optionally normalises, then counts `codePointCount`; min <= n <= max inclusive; `null` valid; throws if min/max negative or max < min — [HV source: CodePointLengthValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/CodePointLengthValidator.java) |
| `@Contains` | 9.2 | `CharSequence` | `String[] value`, `minRequired = MATCH_ALL`, `ignoreCase=false` | Contains all substrings by default; `minRequired=1` gives OR |
| `@CreditCardNumber` | | `CharSequence` | `ignoreNonDigitCharacters=false` | Luhn checksum only; "aims to check for user mistakes, not credit card validity" |
| `@Currency` | 5.4 | `javax.money.MonetaryAmount` | `String[] value` | Amount's currency unit is one of those listed |
| `@DateTimeFormat` | 9.2 | `CharSequence` | `pattern` (required), `locale={"ROOT"}`, `lenient=false` | Parses with `DateTimeFormatter` pattern; any of the locales may match; non-lenient rejects Feb 31, lenient rolls over (Feb 30 -> Mar 2); `null` valid; default ROOT locale doesn't handle month names |
| `@DurationMax` | | `java.time.Duration` | `days, hours, minutes, seconds, millis, nanos` (all 0), `inclusive=true` | Duration <= (or < if not inclusive) the sum of the parameters |
| `@DurationMin` | | `java.time.Duration` | same | Duration >= (or >) the sum |
| `@EAN` | | `CharSequence` | `type = EAN13` (`EAN13`, `EAN8`) | Valid EAN barcode |
| `@Encoding` | 9.2 | `CharSequence` | `charset` (required) | Every char encodable in the charset; `null` and empty valid; unpaired surrogates invalid; no normalisation; unknown charset throws at init |
| `@EndsWith` | 9.2 | `CharSequence` | `String[] value`, `ignoreCase=false` | Ends with at least one suffix; case-insensitive uses `Locale.ROOT` |
| `@Hexadecimal` | 9.2 | `CharSequence` | `letterCase=INSENSITIVE` (`LOWER_CASE`, `UPPER_CASE`), `strictness=STRICT` (`LENIENT` also accepts fullwidth digits/letters), `allowEmpty=false`, `prefix=""` | Only hex chars; `null` valid; empty invalid by default; prefixes `0x` and `#` matched exactly, other prefixes treated as an anchored regex |
| `@IBAN` | 9.2 | `CharSequence` | `allowLowercase=false` | Country-specific length and ISO 7064 MOD 97-10 check digits; spaces ignored |
| `@IpAddress` | 9.1 | `CharSequence` | `type = ANY` (IPv4, IPv6, ANY) | Valid IP address |
| `@ISBN` | 6.0.6 | `CharSequence` | `type = ISBN_13` (`ISBN_10`, `ISBN_13`, `ANY`) | Valid ISBN |
| `@ISSN` | 9.2 | `CharSequence` | `type = ISSN_13` (`ISSN_8`, `ISSN_13`, `ANY`) | Valid ISSN |
| `@Length` | | `CharSequence` | `min=0`, `max=Integer.MAX_VALUE` | `value.length()` (UTF-16 units) between min and max inclusive; `null` valid; throws if negative or max < min — [HV source: LengthValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/LengthValidator.java) |
| `@LowerCase` | 9.2 | `CharSequence` | none | All letters lowercase; non-letters ignored; `null` and empty valid |
| `@LuhnCheck` | | `CharSequence` | `startIndex=0`, `endIndex=MAX`, `checkDigitIndex=-1`, `ignoreNonDigitCharacters=true` | Luhn over a substring; check digit defaults to last in range |
| `@Mod10Check` | | `CharSequence` | `multiplier=3`, `weight=1`, start/end/checkDigitIndex, `ignoreNonDigitCharacters=true` | Generic mod 10 |
| `@Mod11Check` | | `CharSequence` | `threshold=MAX`, start/end/checkDigitIndex, `ignoreNonDigitCharacters=false`, `treatCheck10As='X'`, `treatCheck11As='0'`, `processingDirection=RIGHT_TO_LEFT` | Mod 11 with multiplier growth capped by threshold |
| `@Normalized` | 6.1.6 | `CharSequence` | `form = NFC` | `Normalizer.isNormalized(value, form)`; `null` valid — [HV source: NormalizedValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/NormalizedValidator.java) |
| `@NotCompromised` | 9.2.0 | `CharSequence`, `char[]` | `checker=""` | Password not in a breach per a registered `CompromisedPasswordChecker` bean; `null` valid |
| `@NullOrNotBlank` | 9.2 | `CharSequence` | none | `null`, or at least one non-whitespace char |
| `@NullOrNotEmpty` | 9.2 | `CharSequence`, `Collection`, `Map`, arrays | none | `null`, or not empty |
| `@Numeric` | 9.2 | `CharSequence` | none | Every char `Character.isDigit(char)`; any BMP Unicode decimal digit accepted, not just ASCII; signs, separators, whitespace fail; `null` and empty valid |
| `@ParameterScriptAssert` | | cross-parameter | `lang`, `script` | Script over method parameters (not listed in the guide's table) — [HV source](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator/constraints) |
| `@PasswordPolicy` | 9.2.0 | `CharSequence`, `char[]` | `value` = a `PasswordPolicyDefinition` class | Each failing rule gives its own violation; `null` valid |
| `@PasswordStrength` | 9.2.0 | `CharSequence`, `char[]` | `min` (required), `estimator=""` | Score from a registered `PasswordStrengthEstimator`; `null` valid |
| `@Port` | 9.2 | `BigDecimal`, `BigInteger`, `CharSequence`, integral primitives and wrappers | none | 0..65535 inclusive |
| `@Range` | | `BigDecimal`, `BigInteger`, `CharSequence`, integral primitives and wrappers | `long min=0`, `long max=Long.MAX_VALUE` | min <= value <= max inclusive |
| `@ScriptAssert` | 5.4 | any (class-level) | `lang`, `script`, `alias="_this"`, `reportOn=""` | JSR 223 script evaluates true |
| `@StartsWith` | 9.2 | `CharSequence` | `String[] value`, `ignoreCase=false` | Starts with at least one prefix (`Locale.ROOT` for case) |
| `@Trimmed` | 9.2 | `CharSequence` | none | No leading/trailing whitespace by `Character.isWhitespace(int)` (`String.strip()` semantics); `null` and empty valid |
| `@UniqueElements` | 6.0.5 | `Collection` | none | No two elements equal by `equals()`; `null` or size < 2 valid; duplicates reported as `{duplicates}` message parameter and as the violation's dynamic payload — [HV source: UniqueElementsValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/UniqueElementsValidator.java) |
| `@UpperCase` | 9.2 | `CharSequence` | none | All letters uppercase; non-letters ignored; `null` and empty valid |
| `@URL` | | `CharSequence` | `protocol=""`, `host=""`, `port=-1`, `regexp=".*"`, `flags={}` | Valid per RFC 2396 via `java.net.URL` constructor by default (a regex-based `RegexpURLValidator` can be configured); listed parts must match |
| `@UUID` | 8.0.0 | `CharSequence` | `allowEmpty=false`, `allowNil=true`, `version={1,2,3,4,5}` (allowed 1..15), `variant={0,1,2}`, `letterCase=LOWER_CASE` (`UPPER_CASE`, `INSENSITIVE`) | RFC 4122 form: exactly 36 chars, groups 8-4-4-4-12 of hex; `null` valid; empty valid only with `allowEmpty`; nil UUID allowed by default; default lowercase only — [HV source: UUIDValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/UUIDValidator.java), [UUID annotation](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/constraints/UUID.java) |

Country-specific constraints (all `CharSequence`) — [HV guide 9.2 §2.3.2.1](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/); since tags from [HV source](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator/constraints)

| Constraint | Country | Since | Notes |
|---|---|---|---|
| `@CNPJ` | Brazil | | Corporate taxpayer number; `format = NUMERIC` (default) or `ALPHANUMERIC` (the format replacing it from January 2026) |
| `@CPF` | Brazil | | Individual taxpayer number |
| `@RENAVAM` | Brazil | 9.2 | Vehicle registration; 11-digit and legacy 9-digit |
| `@TituloEleitoral` | Brazil | | Voter ID |
| `@CUIL` | Argentina | 9.2 | Labour identification code |
| `@CUIT` | Argentina | 9.2 | Tax identification code |
| `@INN` | Russia | | Taxpayer ID; `type = ANY` (`INDIVIDUAL`, `JURIDICAL`) |
| `@KorRRN` | South Korea | | Resident registration number; `validateCheckDigit = NEVER` (or `ALWAYS`) |
| `@NIP` | Poland | 5.4 | VAT number |
| `@PESEL` | Poland | 5.4 | National ID |
| `@REGON` | Poland | 5.4 | Taxpayer ID, 9 or 14 digits |
| `@RUC` | Paraguay | 9.2 | DNIT taxpayer number; base may contain ASCII letters |

Composition and error data
- Many HV constraints are composed of others and marked `@ReportAsSingleViolation` (e.g. `@DurationMin/Max`, `@Currency`, the Polish, Russian, Korean, Argentine and Paraguayan IDs), so a single violation is reported rather than one per composing constraint — [HV source annotations](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator/constraints)
- Default messages expose attributes, e.g. `Length.message = length must be between {min} and {max}`, `Range.message = must be between {min} and {max}`, `Contains.message = must contain {value}`, `Mod11Check.message = the check digit for ${validatedValue} is invalid, Modulo 11 checksum failed`, `DurationMin.message` built from `inclusive`, `days`, `hours`, ... with EL — [HV ValidationMessages.properties](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/resources/org/hibernate/validator/ValidationMessages.properties)
- Mod check base: digits extracted with `Character.isDigit`/`Character.digit`; when the check digit index lies inside the range HV throws at init; a non-digit that isn't ignored makes the value invalid — [HV source: ModCheckBase](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/ModCheckBase.java)

### Inferences
- `@Numeric` accepting any Unicode decimal digit (e.g. Arabic-Indic digits) while `@Digits`/`@Min` on strings go through `BigDecimal` means "numeric" means different things across constraints; a port should pick one definition deliberately.
- `@UUID` defaults exclude versions 6-8 (RFC 9562) and uppercase hex, which would surprise users validating modern time-ordered UUIDs.
- The 9.2 additions (`@Trimmed`, `@NullOrNotBlank`, `@StartsWith`, `@Hexadecimal`, `@IBAN` ...) show the kinds of small string checks users ask for.

### Gaps
- I didn't read every 9.2 validator's code (e.g. `@IBAN` country table, `@BitcoinAddress` type enum values, `@ISSN` "ISSN_13" meaning, `@IpAddress` enum names beyond ANY, `@URL` regex variant). Values for those come from the guide only.
- `@CodePointLength` has no `@since`; the validator's `@version 6.0.3` tag is the only hint.
- The guide gives no "since" for many older constraints; I did not trace them in the changelog.

## Q3. Temporal types for @Past/@Future and how "now" is determined

### Takeaway
The four temporal constraints accept 16 types: `Date`, `Calendar`, and 14 `java.time` types including partial ones (`LocalTime`, `MonthDay`, `Year`, `YearMonth`, `OffsetTime`) and non-ISO chronologies. "Now" comes from the `ClockProvider` on the `Validator`/`ValidatorFactory`, defaulting to `Clock.systemDefaultZone()`. "Present" is relative to the type's precision, so the whole current year counts as present for a `Year`. HV adds a configurable tolerance.

### Cited Findings
- Supported types: `java.util.Date`, `java.util.Calendar`, `java.time.Instant`, `LocalDate`, `LocalDateTime`, `LocalTime`, `MonthDay`, `OffsetDateTime`, `OffsetTime`, `Year`, `YearMonth`, `ZonedDateTime`, `java.time.chrono.HijrahDate`, `JapaneseDate`, `MinguoDate`, `ThaiBuddhistDate`; HV adds Joda `ReadablePartial` and `ReadableInstant` if Joda is on the classpath — [Spec 3.1 §8.15-8.18](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1); [HV guide 9.2](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/)
- "*Now* is defined by the `ClockProvider` attached to the `Validator` or `ValidatorFactory`. The default `clockProvider` defines the current time according to the virtual machine, applying the current default time zone if needed." — [Spec 3.1 ch. 8](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- `ConstraintValidatorContext.getClockProvider()` is never null; the default uses `Clock#systemDefaultZone()` — [Spec 3.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- "The notion of present is defined relatively to the type on which the constraint is used. For instance, if the constraint is on a `Year`, present would mean the whole current year." — [Spec 3.1 §8.16, §8.18](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- HV `java.time` validators build a reference value of the same type with `T.now(clock)` (e.g. `MonthDay.now(reference)`, `LocalTime.now(reference)`, `Year.now(reference)`) and compare with `compareTo`; `@Future` passes when result > 0, `@FutureOrPresent` when >= 0. So a `LocalTime` or `MonthDay` is compared within the day/year, with no date: 23:59 is "future" at noon and 00:01 is "past" — [HV source: AbstractJavaTimeValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/time/AbstractJavaTimeValidator.java), [FutureValidatorForLocalTime](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/time/future/FutureValidatorForLocalTime.java), [AbstractFutureOrPresentJavaTimeValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/time/futureorpresent/AbstractFutureOrPresentJavaTimeValidator.java)
- `Date`, `Calendar` and Joda instants are compared as epoch milliseconds against `referenceClock.millis()` — [HV source: AbstractEpochBasedTimeValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/time/AbstractEpochBasedTimeValidator.java)
- HV offsets the clock by a configurable "temporal validation tolerance" (`Clock.offset(clock, tolerance)`), negated for the "or present" variants, to absorb clock drift; the reference clock is captured in `initialize`, and a failing `ClockProvider` raises an "unable to get current time" exception — [HV source: AbstractJavaTimeValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/time/AbstractJavaTimeValidator.java)
- `null` is valid for all four — [Spec 3.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)

### Inferences
- A functional port can take a `Clock` (or `now` value) as a parameter, which is the same idea as `ClockProvider` but explicit and testable.
- For `OffsetDateTime`/`OffsetTime`, `compareTo` orders by instant then local time (JDK semantics), so equal instants at different offsets are not "equal" for `...OrPresent`; I did not verify how HV handles this beyond `compareTo`.

### Gaps
- I did not read the tolerance configuration property's exact name or default value (the code only shows `getTemporalValidationTolerance()`).
- `ZonedDateTime`/`OffsetDateTime` reference values: I didn't open those specific validators to confirm which zone `now` uses (presumably the clock's zone).

## Q4. Design points relevant to a functional library: message/parameter separation and email validation

### Takeaway
Jakarta separates the message template from the data: a constraint has a `message` template (default a resource-bundle key `<FQCN>.message`) and its attributes become interpolation parameters; validators can add parameters or dynamic payloads at runtime. HV's `@Email` is a pragmatic regex plus IDN domain check that is deliberately not RFC-complete: it accepts the empty string, quoted local parts and IP literals, caps the local part at 64 and the domain at 255.

### Cited Findings

Messages and parameters
- Every constraint must define `String message()`; the recommended default is the resource bundle key `<constraint FQCN>.message`, which the built-ins follow; interpolation is covered in §6.3 — [Spec 3.1 §3.1.1](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- Attributes other than the reserved ones are constraint-specific and are available to messages as `{attribute}`; HV also supports EL expressions `${...}`, e.g. `DecimalMin.message = must be greater than ${inclusive == true ? 'or equal to ' : ''}{value}` — [HV ValidationMessages.properties](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/resources/org/hibernate/validator/ValidationMessages.properties)
- Validators can add runtime parameters and structured data through `HibernateConstraintValidatorContext`: `@Pattern` adds `regexp`; `@UniqueElements` adds `duplicates` (comma-joined string) and attaches the list of duplicate elements as a dynamic payload — [HV source: PatternValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/PatternValidator.java), [UniqueElementsValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/hv/UniqueElementsValidator.java)
- Validators return only a `boolean`; the failing value, the constraint descriptor (with attributes) and the interpolated message are assembled by the engine into a `ConstraintViolation` — [HV source validators](https://github.com/hibernate/hibernate-validator/tree/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators) (inference from the `isValid(...): boolean` signatures)
- Invalid parameters (negative sizes, max < min, bad regex, unknown charset) throw at initialisation, not at validation — [HV source: SizeValidatorForCharSequence](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/size/SizeValidatorForCharSequence.java), [EmailValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/EmailValidator.java), [HV guide 9.2 (@Encoding)](https://docs.hibernate.org/stable/validator/reference/en-US/html_single/)

Email validation (HV)
- The spec leaves the definition to providers: "Exact semantics of what makes up a valid email address are left to Jakarta Validation providers" — [Spec 3.1 §8.22](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1)
- HV's Javadoc says an RFC 2822-complete regex is possible but impractical, so "this implementation is a trade-off trying to match most email while ignoring for example emails with double quotes or comments" — [HV source: AbstractEmailValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/AbstractEmailValidator.java)
- Algorithm: `null` or empty string is valid; split at the last `@` (no `@` -> invalid); local part at most 64 chars and matching dot-separated atoms of `[a-z0-9!#$%&'*+/=?^_\`{|}~\u0080-￿-]` or quoted strings (case-insensitive); domain checked by `DomainNameUtil.isValidEmailDomainAddress` — [HV source: AbstractEmailValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/AbstractEmailValidator.java)
- Domain: trailing dot invalid; converted with `IDN.toASCII` (failure invalid; also enforces 63-char labels); ASCII form at most 255 chars; must match dash-separated labels joined by dots, or `[IPv4]`, or `[IPv6:...]` — [HV source: DomainNameUtil](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/util/DomainNameUtil.java)
- The optional `regexp`/`flags` on `@Email` are only compiled when not the default and must also match the whole value — [HV source: EmailValidator](https://github.com/hibernate/hibernate-validator/blob/main/engine/src/main/java/org/hibernate/validator/internal/constraintvalidators/bv/EmailValidator.java)

### Inferences
- Known weaknesses visible from the code: the empty string passes `@Email` (needs `@NotBlank` alongside); a single-label domain such as `user@localhost` matches the domain pattern because nothing requires a dot or TLD; the domain label character class also allows `!#$%&'*+/=?^_\`{|}~`, which aren't valid in hostnames; non-BMP characters (outside `\u0080-￿`) in the local part are rejected because the class works on UTF-16 units; and the check is purely syntactic (no MX/deliverability).
- Jakarta's separation (template key + attributes + validated value) is close to the library's "errors are data" rule; the difference is that Jakarta carries a message template on the constraint, while the library leaves wording entirely to the caller.

### Gaps
- I didn't find or read published critiques of HV's email validator, so the weaknesses above are inferred from reading the regex, not tested.
- I didn't read spec §6.3 (message interpolation algorithm, escaping rules) in detail.
