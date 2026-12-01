package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilterRuleTest {

    @Test
    fun `description is trimmed and blank becomes null`() {
        assertEquals("Trabalho", FilterRule.normalizeDescription("  Trabalho  "))
        assertNull(FilterRule.normalizeDescription("   "))
        assertNull(FilterRule.normalizeDescription(null))
    }

    @Test
    fun `description is truncated to eighty characters`() {
        val long = "a".repeat(FilterRule.MAX_DESCRIPTION_LENGTH + 10)

        val normalized = FilterRule.normalizeDescription(long)

        assertEquals(FilterRule.MAX_DESCRIPTION_LENGTH, normalized?.length)
    }
}
