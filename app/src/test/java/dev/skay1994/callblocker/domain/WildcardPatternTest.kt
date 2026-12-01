package dev.skay1994.callblocker.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WildcardPatternTest {

    private fun matches(pattern: String, value: String): Boolean =
        WildcardPattern.of(pattern)?.matches(value) ?: false

    @Test
    fun `prefix wildcard covers the whole digit range`() {
        assertTrue(matches("553198333*", "5531983330000"))
        assertTrue(matches("553198333*", "5531983339999"))
        assertFalse(matches("553198333*", "5531983340000"))
    }

    @Test
    fun `single wildcard matches any value`() {
        assertTrue(matches("*", "5531983334444"))
        assertTrue(matches("*", "14155550100"))
    }

    @Test
    fun `0303 canonical pattern matches the service number`() {
        assertTrue(matches("550303*", "5503031234567"))
    }

    @Test
    fun `pattern is anchored to the whole number`() {
        assertFalse(matches("553198333", "5531983330000"))
        assertTrue(matches("5531983330000", "5531983330000"))
    }

    @Test
    fun `invalid patterns are rejected`() {
        assertFalse(WildcardPattern.isValid("31a"))
        assertFalse(WildcardPattern.isValid(""))
        assertFalse(WildcardPattern.isValid("3"))
        assertNull(WildcardPattern.of("31a"))
        assertNull(WildcardPattern.of(""))
    }

    @Test
    fun `valid patterns are accepted`() {
        assertTrue(WildcardPattern.isValid("30"))
        assertTrue(WildcardPattern.isValid("*"))
        assertTrue(WildcardPattern.isValid("550303*"))
        assertTrue(WildcardPattern.isValid("**"))
        assertNotNull(WildcardPattern.of("550303*"))
        assertNotNull(WildcardPattern.of("*"))
    }

    @Test
    fun `pattern cache reuses compiled regexes`() {
        val first = PatternCache.of("553198333*")
        val second = PatternCache.of("553198333*")

        assertNotNull(first)
        assertSame(first, second)
        assertNull(PatternCache.of("31a"))
    }

    @Test
    fun `pattern cache holds more than one thousand patterns`() {
        val patterns = (1..2000).map { index -> "55" + index.toString().padStart(8, '0') + "*" }

        patterns.forEach { pattern -> assertNotNull(PatternCache.of(pattern)) }

        val first = PatternCache.of(patterns.first())
        assertNotNull(first)
        assertSame(first, PatternCache.of(patterns.first()))
    }
}
