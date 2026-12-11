package io.dfox.validation

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UrisTest {

    private val web = setOf("http", "https")

    @Test
    fun `uri passes an absolute uri with a scheme allowed`() {
        assertEquals(Ok(URI("https://example.com/about?page=2#team")), uri("https://example.com/about?page=2#team", web))
    }

    @Test
    fun `uri refuses a scheme not allowed`() {
        assertEquals(Err(SchemeNotAllowed(expected = web, actual = "javascript")), uri("javascript:alert(1)", web))
    }

    @Test
    fun `uri compares schemes ignoring case`() {
        assertEquals(Ok(URI("HTTPS://example.com")), uri("HTTPS://example.com", setOf("https")))
        assertEquals(Ok(URI("https://example.com")), uri("https://example.com", setOf("HTTPS")))
    }

    @Test
    fun `uri passes a uri without a host where its scheme is allowed`() {
        assertEquals(Ok(URI("mailto:ada@example.com")), uri("mailto:ada@example.com", setOf("mailto")))
    }

    @Test
    fun `uri refuses a relative reference`() {
        assertEquals(Err(InvalidUri("/about")), uri("/about", web))
    }

    @Test
    fun `uri refuses a host with no scheme`() {
        assertEquals(Err(InvalidUri("example.com")), uri("example.com", web))
    }

    @Test
    fun `uri refuses a space that should have been escaped`() {
        assertEquals(Err(InvalidUri("https://example.com/our team")), uri("https://example.com/our team", web))
    }

    @Test
    fun `uri refuses a scheme with nothing after it`() {
        assertEquals(Err(InvalidUri("https://")), uri("https://", web))
    }

    @Test
    fun `uri refuses an empty string`() {
        assertEquals(Err(InvalidUri("")), uri("", web))
    }

    @Test
    fun `uri doesn't trim`() {
        assertEquals(Err(InvalidUri(" https://example.com")), uri(" https://example.com", web))
    }

    @Test
    fun `uri throws for an empty set of schemes`() {
        assertFailsWith<IllegalArgumentException> { uri("https://example.com", emptySet()) }
    }
}
