package dev.skay1994.callblocker.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WildcardPatternTest {

    private fun matches(pattern: String, rawNumber: String): Boolean =
        WildcardPattern.of(pattern)?.matches(PhoneNumberNormalizer.normalize(rawNumber)) ?: false

    @Test
    fun `prefix wildcard covers the whole digit range`() {
        assertTrue(matches("3198333*", "31983330000"))
        assertTrue(matches("3198333*", "31983339999"))
        assertFalse(matches("3198333*", "31983340000"))
    }

    @Test
    fun `single wildcard matches any number`() {
        assertTrue(matches("*", "31983330000"))
        assertTrue(matches("*", "+55 31 98333-4444"))
    }

    @Test
    fun `0303 prefix matches the service number`() {
        assertTrue(matches("0303*", "0303 1234 5678"))
    }

    @Test
    fun `pattern matches the national form of an international number`() {
        assertTrue(matches("3198333*", "+5531983334444"))
    }

    @Test
    fun `pattern is anchored to the whole number`() {
        assertFalse(matches("3198333", "31983330000"))
        assertTrue(matches("31983330000", "31983330000"))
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
        assertTrue(WildcardPattern.isValid("0303*"))
        assertTrue(WildcardPattern.isValid("**"))
        assertNotNull(WildcardPattern.of("0303*"))
        assertNotNull(WildcardPattern.of("*"))
    }

    @Test
    fun `number without candidates never matches`() {
        assertFalse(WildcardPattern.of("*")?.matches(NormalizedNumber(emptyList())) ?: true)
    }

    @Test
    fun `pattern cache reuses compiled regexes`() {
        val first = PatternCache.of("3198333*")
        val second = PatternCache.of("3198333*")

        assertNotNull(first)
        assertSame(first, second)
        assertNull(PatternCache.of("31a"))
    }
}
