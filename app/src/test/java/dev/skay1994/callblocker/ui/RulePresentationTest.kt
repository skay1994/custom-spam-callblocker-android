package dev.skay1994.callblocker.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RulePresentationTest {

    private val template = "%1\$s • %2\$s"

    @Test
    fun `action stays visible when a description exists`() {
        assertEquals("Bloqueia • Trabalho", RulePresentation.supporting("Bloqueia", "Trabalho", template))
    }

    @Test
    fun `action is the only line when the description is missing`() {
        assertEquals("Bloqueia", RulePresentation.supporting("Bloqueia", null, template))
        assertEquals("Bloqueia", RulePresentation.supporting("Bloqueia", "   ", template))
    }

    @Test
    fun `origin is shown only when present`() {
        assertEquals("lista-anatel", RulePresentation.origin(" lista-anatel "))
        assertNull(RulePresentation.origin(null))
        assertNull(RulePresentation.origin("   "))
    }
}
