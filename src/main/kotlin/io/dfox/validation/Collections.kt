package io.dfox.validation

import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.toErrorIf
import com.github.michaelbull.result.toErrorUnless

// Each check of a collection's size has a twin for a map, since a map isn't a collection. Both
// return what they're given with its own type, so a `List<String>` comes back as one.

/** A collection or map was empty where it must have something in it */
public data object Empty : ValidationError

/**
 * Checks that a collection has at least one element.
 *
 * @param collection the collection to check
 * @return [collection] unchanged, or [Empty] if it has nothing in it
 */
public fun <C : Collection<*>> notEmpty(collection: C): Result<C, Empty> =
    Ok(collection).toErrorIf({ it.isEmpty() }) { Empty }

/**
 * Checks that a map has at least one entry.
 *
 * @param map the map to check
 * @return [map] unchanged, or [Empty] if it has nothing in it
 */
public fun <M : Map<*, *>> notEmpty(map: M): Result<M, Empty> =
    Ok(map).toErrorIf({ it.isEmpty() }) { Empty }

/**
 * A collection or map had more elements than it may.
 *
 * @property expected the most it may have
 * @property actual how many it had
 */
public data class MaxSizeExceeded(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a collection has no more than a given number of elements.
 *
 * @param collection the collection to check
 * @param size the most elements it may have
 * @return [collection] unchanged, or [MaxSizeExceeded] if it has more
 * @throws IllegalArgumentException if [size] is negative, which only a bug can cause
 */
public fun <C : Collection<*>> maxSize(collection: C, size: Int): Result<C, MaxSizeExceeded> =
    maxSize(collection, collection.size, size)

/**
 * Checks that a map has no more than a given number of entries.
 *
 * @param map the map to check
 * @param size the most entries it may have
 * @return [map] unchanged, or [MaxSizeExceeded] if it has more
 * @throws IllegalArgumentException if [size] is negative, which only a bug can cause
 */
public fun <M : Map<*, *>> maxSize(map: M, size: Int): Result<M, MaxSizeExceeded> =
    maxSize(map, map.size, size)

private fun <T> maxSize(value: T, actual: Int, size: Int): Result<T, MaxSizeExceeded> {
    require(size >= 0) { "A maximum size can't be negative: $size" }
    return Ok(value).toErrorIf({ actual > size }) { MaxSizeExceeded(size, actual) }
}

/**
 * A collection or map had fewer elements than it must.
 *
 * @property expected the fewest it must have
 * @property actual how many it had
 */
public data class MinSizeNotMet(
    val expected: Int,
    val actual: Int
) : ValidationError

/**
 * Checks that a collection has at least a given number of elements.
 *
 * @param collection the collection to check
 * @param size the fewest elements it must have
 * @return [collection] unchanged, or [MinSizeNotMet] if it has fewer
 * @throws IllegalArgumentException if [size] is negative, which only a bug can cause
 */
public fun <C : Collection<*>> minSize(collection: C, size: Int): Result<C, MinSizeNotMet> =
    minSize(collection, collection.size, size)

/**
 * Checks that a map has at least a given number of entries.
 *
 * @param map the map to check
 * @param size the fewest entries it must have
 * @return [map] unchanged, or [MinSizeNotMet] if it has fewer
 * @throws IllegalArgumentException if [size] is negative, which only a bug can cause
 */
public fun <M : Map<*, *>> minSize(map: M, size: Int): Result<M, MinSizeNotMet> =
    minSize(map, map.size, size)

private fun <T> minSize(value: T, actual: Int, size: Int): Result<T, MinSizeNotMet> {
    require(size >= 0) { "A minimum size can't be negative: $size" }
    return Ok(value).toErrorIf({ actual < size }) { MinSizeNotMet(size, actual) }
}

/**
 * A collection or map's size was outside the range it must be in.
 *
 * @property expected the sizes it may have
 * @property actual how many elements it had
 */
public data class SizeOutOfRange(
    val expected: IntRange,
    val actual: Int
) : ValidationError

/**
 * Checks that a collection's size is within a range. It's one check rather than [minSize] and
 * [maxSize] chained, so a message can give both limits at once.
 *
 * @param collection the collection to check
 * @param range the sizes it may have, such as `1..10`
 * @return [collection] unchanged, or [SizeOutOfRange] if its size is outside [range]
 * @throws IllegalArgumentException if [range] is empty or starts below zero, which only a bug can
 * cause
 */
public fun <C : Collection<*>> size(collection: C, range: IntRange): Result<C, SizeOutOfRange> =
    size(collection, collection.size, range)

/**
 * Checks that a map's number of entries is within a range. It's one check rather than [minSize] and
 * [maxSize] chained, so a message can give both limits at once.
 *
 * @param map the map to check
 * @param range the sizes it may have, such as `1..10`
 * @return [map] unchanged, or [SizeOutOfRange] if its size is outside [range]
 * @throws IllegalArgumentException if [range] is empty or starts below zero, which only a bug can
 * cause
 */
public fun <M : Map<*, *>> size(map: M, range: IntRange): Result<M, SizeOutOfRange> =
    size(map, map.size, range)

private fun <T> size(value: T, actual: Int, range: IntRange): Result<T, SizeOutOfRange> {
    require(!range.isEmpty() && range.first >= 0) { "A range of sizes must be non-empty and start at 0 or more: $range" }
    return Ok(value).toErrorUnless({ actual in range }) { SizeOutOfRange(range, actual) }
}

/**
 * A map didn't have a key it must.
 *
 * @property expected the key that was missing
 */
public data class KeyMissing<K>(
    val expected: K
) : ValidationError

/**
 * Checks that a map has a key.
 *
 * @param map the map to check
 * @param key the key it must have
 * @return [map] unchanged, or [KeyMissing] if it doesn't have [key]
 */
public fun <M : Map<K, *>, K> containsKey(map: M, key: K): Result<M, KeyMissing<K>> =
    Ok(map).toErrorUnless({ key in it }) { KeyMissing(key) }

/**
 * Something appeared more than once where each must be different.
 *
 * @property actual each thing that appeared more than once, once each, in the order it first
 * appeared
 */
public data class Duplicated<T>(
    val actual: List<T>
) : ValidationError

/**
 * Checks that no element of a collection appears more than once. Elements are compared with
 * `equals`, so a `BigDecimal` of `1.0` and one of `1.00` are different.
 *
 * @param collection the collection to check
 * @return [collection] unchanged, or [Duplicated] listing each element that appears more than once
 */
public fun <C : Collection<T>, T> distinct(collection: C): Result<C, Duplicated<T>> =
    distinctBy(collection) { it }

/**
 * Checks that no two elements of a collection have the same key, such as two line items for one
 * product, or two language tags that read as the same locale.
 *
 * @param collection the collection to check
 * @param selector gives each element's key
 * @return [collection] unchanged, or [Duplicated] listing each key that more than one element has
 */
public fun <C : Collection<T>, T, K> distinctBy(collection: C, selector: (element: T) -> K): Result<C, Duplicated<K>> {
    val duplicates = collection.groupingBy(selector).eachCount().filterValues { count -> count > 1 }.keys.toList()
    return Ok(collection).toErrorIf({ duplicates.isNotEmpty() }) { Duplicated(duplicates) }
}

/**
 * Runs a check on every element of a list and reports every problem found, not only the first. Each
 * error is tagged with its element's index, as [field] tags one with a name, so an error in the
 * third item of a property `items` has the path `items`, `2`.
 *
 * @param list the elements to check
 * @param check the check to run on each element
 * @return the checked values in the order of [list], if every element passed, or an [Invalid]
 * holding every error found, in the order of [list]
 */
public fun <T, R> each(list: List<T>, check: (element: T) -> Result<R, ValidationFailure>): Result<List<R>, Invalid> =
    collect(list.mapIndexed { index, element -> field(index.toString(), check(element)) }) { values -> values }

/**
 * Runs a check on every value of a map and reports every problem found, not only the first. Each
 * error is tagged with its value's key, through the key's `toString`, as [field] tags one with a
 * name.
 *
 * @param map the values to check
 * @param check the check to run on each value
 * @return a map of the same keys, in the same order, to the checked values, if every value passed,
 * or an [Invalid] holding every error found, in the order of [map]
 */
public fun <K, V, R> eachValue(map: Map<K, V>, check: (value: V) -> Result<R, ValidationFailure>): Result<Map<K, R>, Invalid> {
    val keys = map.keys.toList()
    val checks = map.map { (key, value) -> field(key.toString(), check(value)) }
    return collect(checks) { values -> keys.zip(values).toMap() }
}
