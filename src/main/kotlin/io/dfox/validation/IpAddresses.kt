package io.dfox.validation

import com.github.michaelbull.result.Result
import com.github.michaelbull.result.map
import com.github.michaelbull.result.toResultOr
import java.net.InetAddress

// A number from 0 to 255 with no leading zero, since some readers take `010` as octal
private const val OCTET = "(25[0-5]|2[0-4][0-9]|1[0-9][0-9]|[1-9]?[0-9])"
private val IPV4 = Regex("$OCTET(\\.$OCTET){3}")
private val HEX_GROUP = Regex("[0-9A-Fa-f]{1,4}")

private const val IPV6_BYTES = 16

/**
 * A string wasn't an IP address.
 *
 * @property actual the string as it was given
 */
public data class InvalidIpAddress(
    val actual: String
) : ValidationError

/**
 * Reads an IP address, such as `192.0.2.1` or `2001:db8::1`, into an [InetAddress]. It reads only the
 * numbers, so it never looks a name up, where Java's `InetAddress.getByName` would ask DNS about
 * anything that isn't an address.
 *
 * An IPv4 address is four numbers from 0 to 255 joined by dots, none with a leading zero, so `010.0.0.1`
 * is refused rather than guessed at. An IPv6 address is eight groups of up to four hex digits in either
 * case, joined by colons, with `::` standing for one or more groups of zeros once at most, and an IPv4
 * address allowed in place of the last two groups. Brackets, a zone such as `%eth0` and a prefix length
 * such as `/64` are refused. To take only one version, check for [java.net.Inet4Address] or
 * [java.net.Inet6Address] after. An IPv4 address written in IPv6 form, such as `::ffff:192.0.2.1`,
 * gives an [java.net.Inet4Address], as Java makes it. The string isn't trimmed.
 *
 * @param string the text to read
 * @return the address [string] holds, or [InvalidIpAddress] if it isn't one
 */
public fun ipAddress(string: String): Result<InetAddress, InvalidIpAddress> =
    (ipv4Bytes(string) ?: ipv6Bytes(string))
        .toResultOr { InvalidIpAddress(string) }
        .map { bytes -> InetAddress.getByAddress(bytes) }

/** The four bytes of the IPv4 address [string] holds, or `null` if it doesn't hold one */
private fun ipv4Bytes(string: String): ByteArray? =
    if (IPV4.matches(string)) {
        string.split('.').map { octet -> octet.toInt().toByte() }.toByteArray()
    }
    else {
        null
    }

/** The sixteen bytes of the IPv6 address [string] holds, or `null` if it doesn't hold one */
private fun ipv6Bytes(string: String): ByteArray? {
    val halves = string.split("::")
    val front = groupBytes(halves.first(), ipv4Allowed = halves.size == 1)
    val back = groupBytes(halves.last(), ipv4Allowed = true)
    return when {
        front == null || back == null -> null
        halves.size == 1 -> front.takeIf { it.size == IPV6_BYTES }?.toByteArray()
        // `::` must stand for at least one group, so the groups either side leave room for it
        halves.size == 2 && front.size + back.size < IPV6_BYTES ->
            buildList {
                addAll(front)
                addAll(List(IPV6_BYTES - front.size - back.size) { 0.toByte() })
                addAll(back)
            }.toByteArray()
        else -> null
    }
}

/**
 * The bytes of the groups in [part], a run of an IPv6 address with no `::` in it, or `null` if a group
 * isn't hex or [part] is malformed. Where [ipv4Allowed], the last group may be an IPv4 address.
 */
private fun groupBytes(part: String, ipv4Allowed: Boolean): List<Byte>? {
    val groups = if (part.isEmpty()) emptyList() else part.split(':')
    val ipv4 = groups.lastOrNull()?.takeIf { ipv4Allowed }?.let(::ipv4Bytes)?.toList()
    val hex = if (ipv4 == null) groups else groups.dropLast(1)
    return if (hex.all { group -> HEX_GROUP.matches(group) }) {
        hex.flatMap { group ->
            group.toInt(radix = 16).let {
                listOf((it shr 8).toByte(), it.toByte())
            }
        } + ipv4.orEmpty()
    }
    else {
        null
    }
}
