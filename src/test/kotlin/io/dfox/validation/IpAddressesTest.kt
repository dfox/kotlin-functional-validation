package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.unwrap
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class IpAddressesTest {

    private fun address(vararg bytes: Int): InetAddress =
        InetAddress.getByAddress(bytes.map { it.toByte() }.toByteArray())

    private fun refuses(string: String) {
        assertEquals(Err(InvalidIpAddress(string)), ipAddress(string))
    }

    @Test
    fun `ip address reads an ipv4 address`() {
        assertEquals(Ok(address(192, 0, 2, 1)), ipAddress("192.0.2.1"))
    }

    @Test
    fun `ip address reads the lowest and highest ipv4 addresses`() {
        assertEquals(Ok(address(0, 0, 0, 0)), ipAddress("0.0.0.0"))
        assertEquals(Ok(address(255, 255, 255, 255)), ipAddress("255.255.255.255"))
    }

    @Test
    fun `ip address refuses an ipv4 number above 255`() {
        refuses("256.0.0.1")
    }

    @Test
    fun `ip address refuses an ipv4 number with a leading zero`() {
        refuses("010.0.0.1")
    }

    @Test
    fun `ip address refuses an ipv4 address with too few or too many numbers`() {
        refuses("192.0.2")
        refuses("192.0.2.1.5")
    }

    @Test
    fun `ip address refuses a host name without looking it up`() {
        refuses("localhost")
    }

    @Test
    fun `ip address reads a full ipv6 address`() {
        assertEquals(
            Ok(address(0x20, 0x01, 0x0d, 0xb8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1)),
            ipAddress("2001:0db8:0000:0000:0000:0000:0000:0001")
        )
    }

    @Test
    fun `ip address reads ipv6 groups in either case`() {
        assertEquals(ipAddress("2001:db8::abcd"), ipAddress("2001:DB8::ABCD"))
    }

    @Test
    fun `ip address reads a double colon at the start middle and end`() {
        assertEquals(Ok(address(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1)), ipAddress("::1"))
        assertEquals(Ok(address(0x20, 0x01, 0x0d, 0xb8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1)), ipAddress("2001:db8::1"))
        assertEquals(Ok(address(0xfe, 0x80, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)), ipAddress("fe80::"))
    }

    @Test
    fun `ip address reads a double colon alone as all zeros`() {
        assertEquals(Ok(address(*IntArray(16))), ipAddress("::"))
    }

    @Test
    fun `ip address reads a double colon standing for one group`() {
        assertEquals(
            Ok(address(0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 0, 6, 0, 0, 0, 8)),
            ipAddress("1:2:3:4:5:6::8")
        )
    }

    @Test
    fun `ip address refuses a double colon with no group to stand for`() {
        refuses("1:2:3:4::5:6:7:8")
    }

    @Test
    fun `ip address refuses two double colons`() {
        refuses("1::2::3")
    }

    @Test
    fun `ip address refuses three colons`() {
        refuses(":::")
        refuses("1:::2")
    }

    @Test
    fun `ip address refuses a single colon at either end`() {
        refuses(":1:2:3:4:5:6:7")
        refuses("1:2:3:4:5:6:7:")
    }

    @Test
    fun `ip address refuses too few or too many ipv6 groups`() {
        refuses("1:2:3:4:5:6:7")
        refuses("1:2:3:4:5:6:7:8:9")
    }

    @Test
    fun `ip address refuses an ipv6 group of five digits or a letter past f`() {
        refuses("2001:db8::12345")
        refuses("2001:db8::g")
    }

    @Test
    fun `ip address reads an ipv4 address in place of the last two groups`() {
        assertEquals(
            Ok(address(0x00, 0x64, 0xff, 0x9b, 0, 0, 0, 0, 0, 0, 0, 0, 192, 0, 2, 1)),
            ipAddress("64:ff9b::192.0.2.1")
        )
        assertEquals(
            Ok(address(0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 0, 6, 192, 0, 2, 1)),
            ipAddress("1:2:3:4:5:6:192.0.2.1")
        )
    }

    @Test
    fun `ip address refuses an ipv4 address anywhere but the end`() {
        refuses("192.0.2.1::1")
        refuses("1::192.0.2.1:2")
    }

    @Test
    fun `ip address gives an ipv4 address written in ipv6 form as ipv4`() {
        assertIs<Inet4Address>(ipAddress("::ffff:192.0.2.1").unwrap())
        assertIs<Inet6Address>(ipAddress("2001:db8::1").unwrap())
    }

    @Test
    fun `ip address refuses brackets a zone and a prefix length`() {
        refuses("[2001:db8::1]")
        refuses("fe80::1%eth0")
        refuses("2001:db8::/32")
    }

    @Test
    fun `ip address refuses an empty string`() {
        refuses("")
    }

    @Test
    fun `ip address doesn't trim`() {
        refuses(" 192.0.2.1")
    }
}
