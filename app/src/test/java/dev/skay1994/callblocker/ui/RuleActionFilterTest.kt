package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleActionFilterTest {

    private val blockOne = FilterRule(id = "block-1", pattern = "553198333*", action = FilterAction.BLOCK)
    private val allowOne = FilterRule(id = "allow-1", pattern = "5531983334444", action = FilterAction.ALLOW)
    private val blockTwo = FilterRule(id = "block-2", pattern = "5511*", action = FilterAction.BLOCK)
    private val rules = listOf(blockOne, allowOne, blockTwo)

    @Test
    fun `all keeps the same rule instances`() {
        val filtered = rulesForFilter(rules, RuleActionFilter.ALL)

        assertEquals(rules.size, filtered.size)
        assertSame(blockOne, filtered[0])
        assertSame(allowOne, filtered[1])
        assertSame(blockTwo, filtered[2])
    }

    @Test
    fun `block keeps only the block rules with their content`() {
        val filtered = rulesForFilter(rules, RuleActionFilter.BLOCK)

        assertEquals(listOf("553198333*", "5511*"), filtered.map { rule -> rule.pattern })
        assertTrue(filtered.all { rule -> rule.action == FilterAction.BLOCK })
        assertSame(blockOne, filtered.first())
    }

    @Test
    fun `next advances in order and stops at the last filter`() {
        assertEquals(RuleActionFilter.BLOCK, RuleActionFilter.ALL.next())
        assertEquals(RuleActionFilter.ALLOW, RuleActionFilter.BLOCK.next())
        assertEquals(RuleActionFilter.ALLOW, RuleActionFilter.ALLOW.next())
    }

    @Test
    fun `previous goes back in order and stops at the first filter`() {
        assertEquals(RuleActionFilter.ALL, RuleActionFilter.ALL.previous())
        assertEquals(RuleActionFilter.ALL, RuleActionFilter.BLOCK.previous())
        assertEquals(RuleActionFilter.BLOCK, RuleActionFilter.ALLOW.previous())
    }

    @Test
    fun `a long left swipe advances only one step`() {
        assertEquals(RuleActionFilter.BLOCK, swipeTarget(totalPx = -300f, thresholdPx = 64f, current = RuleActionFilter.ALL))
        assertEquals(RuleActionFilter.ALLOW, swipeTarget(-300f, 64f, RuleActionFilter.BLOCK))
    }

    @Test
    fun `a long right swipe goes back only one step`() {
        assertEquals(RuleActionFilter.BLOCK, swipeTarget(totalPx = 300f, thresholdPx = 64f, current = RuleActionFilter.ALLOW))
        assertEquals(RuleActionFilter.ALL, swipeTarget(300f, 64f, RuleActionFilter.BLOCK))
    }

    @Test
    fun `swipe below the threshold keeps the current filter`() {
        assertEquals(RuleActionFilter.BLOCK, swipeTarget(-63f, 64f, RuleActionFilter.BLOCK))
        assertEquals(RuleActionFilter.BLOCK, swipeTarget(63f, 64f, RuleActionFilter.BLOCK))
    }

    @Test
    fun `swipe at the extremes stays put`() {
        assertEquals(RuleActionFilter.ALLOW, swipeTarget(-300f, 64f, RuleActionFilter.ALLOW))
        assertEquals(RuleActionFilter.ALL, swipeTarget(300f, 64f, RuleActionFilter.ALL))
    }

    @Test
    fun `allow returns the exact allow rule`() {
        val filtered = rulesForFilter(rules, RuleActionFilter.ALLOW)

        assertEquals(1, filtered.size)
        assertSame(allowOne, filtered.single())
    }
}
