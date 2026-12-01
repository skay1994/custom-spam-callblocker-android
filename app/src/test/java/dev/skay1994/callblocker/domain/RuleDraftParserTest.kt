package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleDraftParserTest {

    @Test
    fun `two ddds become two prefix patterns`() {
        assertEquals(listOf("11*", "21*"), RuleDraftParser.parse(RuleKind.DDD, "11, 21"))
        assertEquals(listOf("11*", "21*"), RuleDraftParser.parse(RuleKind.DDD, "11 21"))
    }

    @Test
    fun `repeated ddds are deduplicated`() {
        assertEquals(listOf("11*"), RuleDraftParser.parse(RuleKind.DDD, "11, 11"))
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
    fun `prefix needs at least two digits`() {
        assertNull(RuleDraftParser.parse(RuleKind.PREFIX, "0"))
        assertNull(RuleDraftParser.parse(RuleKind.PREFIX, "03a"))
        assertEquals(listOf("0303*"), RuleDraftParser.parse(RuleKind.PREFIX, "0303"))
    }

    @Test
    fun `custom pattern without wildcard is valid`() {
        assertEquals(listOf("319833"), RuleDraftParser.parse(RuleKind.PATTERN, "319833"))
        assertEquals(listOf("3198333*"), RuleDraftParser.parse(RuleKind.PATTERN, "3198333*"))
        assertEquals(listOf("*"), RuleDraftParser.parse(RuleKind.PATTERN, "*"))
        assertNull(RuleDraftParser.parse(RuleKind.PATTERN, "3"))
        assertNull(RuleDraftParser.parse(RuleKind.PATTERN, "31a"))
    }

    @Test
    fun `international needs no input`() {
        assertEquals(listOf(""), RuleDraftParser.parse(RuleKind.INTERNATIONAL, ""))
        assertTrue(RuleDraftParser.isValid(RuleKind.INTERNATIONAL, "qualquer coisa"))
    }
}
