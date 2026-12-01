package dev.skay1994.callblocker.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowedNumbersTest {

    @Test
    fun `enabled allow with wildcard covers the number`() {
        val rules = listOf(
            FilterRule(id = "allow", pattern = "553198333*", action = FilterAction.ALLOW),
        )

        assertTrue(isNumberAllowed("5531983334444", rules))
        assertFalse(isNumberAllowed("5511983334444", rules))
    }

    @Test
    fun `disabled allow does not cover the number`() {
        val rules = listOf(
            FilterRule(
                id = "allow",
                pattern = "553198333*",
                action = FilterAction.ALLOW,
                enabled = false,
            ),
        )

        assertFalse(isNumberAllowed("5531983334444", rules))
    }

    @Test
    fun `block rules and foreign numbers never mark as allowed`() {
        val block = FilterRule(id = "block", pattern = "553198333*", action = FilterAction.BLOCK)
        val allowInternational = FilterRule(
            id = "international",
            pattern = "",
            action = FilterAction.ALLOW,
            kind = RuleKind.INTERNATIONAL,
        )

        assertFalse(isNumberAllowed("5531983334444", listOf(block)))
        assertFalse(isNumberAllowed("14155550100", listOf(allowInternational)))
    }

    @Test
    fun `exact allow also covers`() {
        val rules = listOf(
            FilterRule(id = "allow", pattern = "5531983334444", action = FilterAction.ALLOW),
        )

        assertTrue(isNumberAllowed("5531983334444", rules))
    }
}
