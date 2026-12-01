package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleDraftParserTest {

    @Test
    fun `two ddds become two canonical patterns`() {
        assertEquals(listOf("5511*", "5521*"), RuleDraftParser.parse(RuleKind.DDD, "11, 21"))
        assertEquals(listOf("5511*", "5521*"), RuleDraftParser.parse(RuleKind.DDD, "11 21"))
    }

    @Test
    fun `repeated ddds are deduplicated`() {
        assertEquals(listOf("5511*"), RuleDraftParser.parse(RuleKind.DDD, "11, 11"))
    }

    @Test
    fun `invalid ddds are rejected`() {
        assertNull(RuleDraftParser.parse(RuleKind.DDD, "1"))
        assertNull(RuleDraftParser.parse(RuleKind.DDD, "abc"))
        assertNull(RuleDraftParser.parse(RuleKind.DDD, "10"))
        assertNull(RuleDraftParser.parse(RuleKind.DDD, "100"))
        assertNull(RuleDraftParser.parse(RuleKind.DDD, ""))
        assertFalse(RuleDraftParser.isValid(RuleKind.DDD, "11a"))
    }

    @Test
    fun `prefix needs at least two digits and becomes canonical`() {
        assertNull(RuleDraftParser.parse(RuleKind.PREFIX, "0"))
        assertNull(RuleDraftParser.parse(RuleKind.PREFIX, "03a"))
        assertEquals(listOf("550303*"), RuleDraftParser.parse(RuleKind.PREFIX, "0303"))
    }

    @Test
    fun `custom pattern is canonicalized and keeps wildcards`() {
        assertEquals(listOf("55319833"), RuleDraftParser.parse(RuleKind.PATTERN, "319833"))
        assertEquals(listOf("553198333*"), RuleDraftParser.parse(RuleKind.PATTERN, "3198333*"))
        assertEquals(listOf("55*"), RuleDraftParser.parse(RuleKind.PATTERN, "*"))
        assertNull(RuleDraftParser.parse(RuleKind.PATTERN, "3"))
        assertNull(RuleDraftParser.parse(RuleKind.PATTERN, "31a"))
    }

    @Test
    fun `single contract refuses multiple patterns`() {
        assertNull(RuleDraftParser.parseSingle(RuleKind.DDD, "11, 21"))
        assertEquals("5511*", RuleDraftParser.parseSingle(RuleKind.DDD, "11"))
        assertFalse(RuleDraftParser.isValidSingle(RuleKind.DDD, "11, 21"))
        assertTrue(RuleDraftParser.isValidSingle(RuleKind.DDD, "11"))
    }

    @Test
    fun `international needs no input`() {
        assertEquals(listOf(""), RuleDraftParser.parse(RuleKind.INTERNATIONAL, ""))
        assertTrue(RuleDraftParser.isValid(RuleKind.INTERNATIONAL, "qualquer coisa"))
    }

    @Test
    fun `not in contacts needs no input and always has an empty pattern`() {
        assertEquals(listOf(""), RuleDraftParser.parse(RuleKind.NOT_IN_CONTACTS, ""))
        assertEquals("", RuleDraftParser.parseSingle(RuleKind.NOT_IN_CONTACTS, "qualquer coisa"))
        assertTrue(RuleDraftParser.isValidSingle(RuleKind.NOT_IN_CONTACTS, ""))
    }
}
