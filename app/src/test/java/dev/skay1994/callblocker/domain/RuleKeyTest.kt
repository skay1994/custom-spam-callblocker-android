package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleKeyTest {

    private fun rule(
        pattern: String,
        action: FilterAction = FilterAction.BLOCK,
        kind: RuleKind = RuleKind.PATTERN,
    ) = FilterRule(
        id = "id-$pattern-$action-$kind",
        pattern = pattern,
        action = action,
        kind = kind,
    )

    @Test
    fun `same pattern and action share the key regardless of kind`() {
        assertEquals(
            RuleKey.of(rule("5511*", kind = RuleKind.DDD)),
            RuleKey.of(rule("5511*", kind = RuleKind.PREFIX)),
        )
    }

    @Test
    fun `action separates the keys`() {
        assertNotEquals(
            RuleKey.of(rule("5511*")),
            RuleKey.of(rule("5511*", action = FilterAction.ALLOW)),
        )
    }

    @Test
    fun `legacy and canonical patterns share the key`() {
        assertEquals(
            RuleKey.of(rule("0303*", kind = RuleKind.PREFIX)),
            RuleKey.of(rule("550303*", kind = RuleKind.PREFIX)),
        )
        assertEquals(
            RuleKey.of(rule("3198333*")),
            RuleKey.of(rule("553198333*")),
        )
    }

    @Test
    fun `international ignores the pattern and separates by action`() {
        assertEquals(
            RuleKey.of(rule("", kind = RuleKind.INTERNATIONAL)),
            RuleKey.of(rule("qualquer coisa", kind = RuleKind.INTERNATIONAL)),
        )
        assertNotEquals(
            RuleKey.of(rule("", kind = RuleKind.INTERNATIONAL)),
            RuleKey.of(rule("", FilterAction.ALLOW, RuleKind.INTERNATIONAL)),
        )
    }

    @Test
    fun `hasSameKeyAs follows the key comparison`() {
        assertTrue(rule("0303*", kind = RuleKind.PREFIX).hasSameKeyAs(rule("550303*", kind = RuleKind.PREFIX)))
    }
}
