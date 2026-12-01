package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePatternCodecTest {

    @Test
    fun `ddd becomes the country code plus area code`() {
        assertEquals("5511*", RulePatternCodec.fromNational("11", RuleKind.DDD))
        assertEquals("5555*", RulePatternCodec.fromNational("55", RuleKind.DDD))
        assertNull(RulePatternCodec.fromNational("10", RuleKind.DDD))
        assertNull(RulePatternCodec.fromNational("1", RuleKind.DDD))
        assertNull(RulePatternCodec.fromNational("abc", RuleKind.DDD))
    }

    @Test
    fun `prefix always receives the country code`() {
        assertEquals("550303*", RulePatternCodec.fromNational("0303", RuleKind.PREFIX))
        assertEquals("555531983334444*", RulePatternCodec.fromNational("5531983334444", RuleKind.PREFIX))
        assertNull(RulePatternCodec.fromNational("0", RuleKind.PREFIX))
        assertNull(RulePatternCodec.fromNational("03a", RuleKind.PREFIX))
    }

    @Test
    fun `ui input is always national and receives the country code`() {
        assertEquals("553198333*", RulePatternCodec.fromNational("3198333*", RuleKind.PATTERN))
        assertEquals("555591234*", RulePatternCodec.fromNational("5591234*", RuleKind.PATTERN))
        assertEquals("550303*", RulePatternCodec.fromNational("0303*", RuleKind.PATTERN))
        assertEquals("55*", RulePatternCodec.fromNational("*", RuleKind.PATTERN))
        assertNull(RulePatternCodec.fromNational("3", RuleKind.PATTERN))
        assertNull(RulePatternCodec.fromNational("31a", RuleKind.PATTERN))
    }

    @Test
    fun `edit field strips exactly one country code`() {
        assertEquals("11", RulePatternCodec.toNational("5511*", RuleKind.DDD))
        assertEquals("0303", RulePatternCodec.toNational("550303*", RuleKind.PREFIX))
        assertEquals("3198333*", RulePatternCodec.toNational("553198333*", RuleKind.PATTERN))
        assertEquals("5591234*", RulePatternCodec.toNational("555591234*", RuleKind.PATTERN))
        assertEquals("", RulePatternCodec.toNational("", RuleKind.INTERNATIONAL))
    }

    @Test
    fun `editing a canonical pattern is idempotent`() {
        listOf(
            "553198333*" to RuleKind.PATTERN,
            "555591234*" to RuleKind.PATTERN,
            "550303*" to RuleKind.PREFIX,
            "5511*" to RuleKind.DDD,
        ).forEach { (pattern, kind) ->
            assertEquals(
                pattern,
                RulePatternCodec.fromNational(RulePatternCodec.toNational(pattern, kind), kind),
            )
        }
    }

    @Test
    fun `stored canonical patterns are not prefixed again`() {
        assertEquals("5555123*", RulePatternCodec.fromStored("5555123*", RuleKind.PATTERN))
        assertEquals("553198333*", RulePatternCodec.fromStored("553198333*", RuleKind.PATTERN))
        assertEquals("555591234*", RulePatternCodec.fromStored("555591234*", RuleKind.PATTERN))
        assertEquals("550303*", RulePatternCodec.fromStored("550303*", RuleKind.PREFIX))
        assertEquals("5511*", RulePatternCodec.fromStored("5511*", RuleKind.DDD))
    }

    @Test
    fun `stored legacy patterns receive the country code`() {
        assertEquals("553198333*", RulePatternCodec.fromStored("3198333*", RuleKind.PATTERN))
        assertEquals("550303*", RulePatternCodec.fromStored("0303*", RuleKind.PREFIX))
        assertEquals("5511*", RulePatternCodec.fromStored("11*", RuleKind.DDD))
    }

    @Test
    fun `international has no pattern`() {
        assertEquals("", RulePatternCodec.fromNational("", RuleKind.INTERNATIONAL))
        assertEquals("", RulePatternCodec.fromNational("qualquer coisa", RuleKind.INTERNATIONAL))
        assertEquals("", RulePatternCodec.fromStored("", RuleKind.INTERNATIONAL))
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
