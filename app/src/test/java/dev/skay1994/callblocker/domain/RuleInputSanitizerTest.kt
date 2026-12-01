package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleInputSanitizerTest {

    @Test
    fun `ddd keeps only digits comma and space`() {
        assertEquals("31", RuleInputSanitizer.sanitize(RuleKind.DDD, "31a"))
        assertEquals("11, 21", RuleInputSanitizer.sanitize(RuleKind.DDD, "11, 21x"))
        assertEquals("11 21", RuleInputSanitizer.sanitize(RuleKind.DDD, "11 21"))
        assertEquals("", RuleInputSanitizer.sanitize(RuleKind.DDD, "abc"))
    }

    @Test
    fun `prefix keeps only digits`() {
        assertEquals("31", RuleInputSanitizer.sanitize(RuleKind.PREFIX, "3a1"))
        assertEquals("0303", RuleInputSanitizer.sanitize(RuleKind.PREFIX, "0303"))
        assertEquals("", RuleInputSanitizer.sanitize(RuleKind.PREFIX, "letras"))
    }

    @Test
    fun `custom keeps digits and the wildcard`() {
        assertEquals("3198*33", RuleInputSanitizer.sanitize(RuleKind.PATTERN, "3198*33"))
        assertEquals("319833", RuleInputSanitizer.sanitize(RuleKind.PATTERN, "3198a-33"))
        assertEquals("*12", RuleInputSanitizer.sanitize(RuleKind.PATTERN, "a*12b"))
        assertEquals("", RuleInputSanitizer.sanitize(RuleKind.PATTERN, "abc"))
    }

    @Test
    fun `kinds without an input field sanitize to empty`() {
        assertEquals("", RuleInputSanitizer.sanitize(RuleKind.INTERNATIONAL, "31a"))
        assertEquals("", RuleInputSanitizer.sanitize(RuleKind.NOT_IN_CONTACTS, "31a"))
    }
}
