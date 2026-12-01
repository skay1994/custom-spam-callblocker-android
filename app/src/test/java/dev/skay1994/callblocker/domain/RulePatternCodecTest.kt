package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePatternCodecTest {

    @Test
    fun `ddd becomes the country code plus area code`() {
        assertEquals("5511*", RulePatternCodec.toCanonical("11", RuleKind.DDD))
        assertEquals("5555*", RulePatternCodec.toCanonical("55", RuleKind.DDD))
        assertNull(RulePatternCodec.toCanonical("10", RuleKind.DDD))
        assertNull(RulePatternCodec.toCanonical("1", RuleKind.DDD))
        assertNull(RulePatternCodec.toCanonical("abc", RuleKind.DDD))
    }

    @Test
    fun `prefix is prefixed with the country code once`() {
        assertEquals("550303*", RulePatternCodec.toCanonical("0303", RuleKind.PREFIX))
        assertEquals("5531983334444*", RulePatternCodec.toCanonical("5531983334444", RuleKind.PREFIX))
        assertEquals("555511*", RulePatternCodec.toCanonical("5511", RuleKind.PREFIX))
        assertNull(RulePatternCodec.toCanonical("0", RuleKind.PREFIX))
        assertNull(RulePatternCodec.toCanonical("03a", RuleKind.PREFIX))
    }

    @Test
    fun `custom pattern receives the country code when needed`() {
        assertEquals("553198333*", RulePatternCodec.toCanonical("3198333*", RuleKind.PATTERN))
        assertEquals("553198333*", RulePatternCodec.toCanonical("553198333*", RuleKind.PATTERN))
        assertEquals("550303*", RulePatternCodec.toCanonical("0303*", RuleKind.PATTERN))
        assertEquals("55*", RulePatternCodec.toCanonical("*", RuleKind.PATTERN))
        assertNull(RulePatternCodec.toCanonical("3", RuleKind.PATTERN))
        assertNull(RulePatternCodec.toCanonical("31a", RuleKind.PATTERN))
    }

    @Test
    fun `ddd fifty five never swallows canonical patterns`() {
        assertEquals("555591234*", RulePatternCodec.toCanonical("5591234*", RuleKind.PATTERN))
        assertEquals("5555912345678*", RulePatternCodec.toCanonical("5555912345678*", RuleKind.PATTERN))
        assertEquals("553198333*", RulePatternCodec.toCanonical("553198333*", RuleKind.PATTERN))
        assertEquals("550303*", RulePatternCodec.toCanonical("550303*", RuleKind.PATTERN))
        assertEquals("5511*", RulePatternCodec.toCanonical("5511*", RuleKind.PATTERN))
    }

    @Test
    fun `international has no pattern`() {
        assertEquals("", RulePatternCodec.toCanonical("", RuleKind.INTERNATIONAL))
        assertEquals("", RulePatternCodec.toCanonical("qualquer coisa", RuleKind.INTERNATIONAL))
    }

    @Test
    fun `edit input strips the country code and the wildcard`() {
        assertEquals("11", RulePatternCodec.toInput("5511*", RuleKind.DDD))
        assertEquals("0303", RulePatternCodec.toInput("550303*", RuleKind.PREFIX))
        assertEquals("553198333*", RulePatternCodec.toInput("553198333*", RuleKind.PATTERN))
        assertEquals("", RulePatternCodec.toInput("", RuleKind.INTERNATIONAL))
    }

    @Test
    fun `stored legacy patterns are canonicalized`() {
        assertEquals("5511*", RulePatternCodec.fromStoredPattern("11*", RuleKind.DDD))
        assertEquals("550303*", RulePatternCodec.fromStoredPattern("0303*", RuleKind.PREFIX))
        assertEquals("553198333*", RulePatternCodec.fromStoredPattern("3198333*", RuleKind.PATTERN))
        assertEquals("", RulePatternCodec.fromStoredPattern("", RuleKind.INTERNATIONAL))
        assertNull(RulePatternCodec.fromStoredPattern("abc", RuleKind.PATTERN))
    }

    @Test
    fun `brazilian ddd table knows the valid and invalid codes`() {
        assertTrue(BrazilianDdds.isValid("11"))
        assertTrue(BrazilianDdds.isValid("55"))
        assertTrue(BrazilianDdds.isValid("99"))
        assertFalse(BrazilianDdds.isValid("10"))
        assertFalse(BrazilianDdds.isValid("20"))
        assertFalse(BrazilianDdds.isValid("30"))
        assertFalse(BrazilianDdds.isValid("36"))
        assertFalse(BrazilianDdds.isValid("39"))
        assertFalse(BrazilianDdds.isValid("40"))
        assertFalse(BrazilianDdds.isValid("50"))
        assertFalse(BrazilianDdds.isValid("52"))
        assertFalse(BrazilianDdds.isValid("60"))
        assertFalse(BrazilianDdds.isValid("70"))
        assertFalse(BrazilianDdds.isValid("72"))
        assertFalse(BrazilianDdds.isValid("76"))
        assertFalse(BrazilianDdds.isValid("78"))
        assertFalse(BrazilianDdds.isValid("80"))
        assertFalse(BrazilianDdds.isValid("90"))
    }
}
