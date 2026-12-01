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
    fun `all shows allow rules first and keeps creation order inside each group`() {
        val allowTwo = FilterRule(id = "allow-2", pattern = "5511*", action = FilterAction.ALLOW)
        val filtered = rulesForFilter(rules + allowTwo, RuleActionFilter.ALL)

        assertEquals(4, filtered.size)
        assertSame(allowOne, filtered[0])
        assertSame(allowTwo, filtered[1])
        assertSame(blockOne, filtered[2])
        assertSame(blockTwo, filtered[3])
    }

    @Test
    fun `block and allow chips keep the creation order`() {
        val allowTwo = FilterRule(id = "allow-2", pattern = "5511*", action = FilterAction.ALLOW)

        val blocks = rulesForFilter(rules, RuleActionFilter.BLOCK)
        val allows = rulesForFilter(rules + allowTwo, RuleActionFilter.ALLOW)

        assertSame(blockOne, blocks[0])
        assertSame(blockTwo, blocks[1])
        assertSame(allowOne, allows[0])
        assertSame(allowTwo, allows[1])
    }

    @Test
    fun `block keeps only the block rules with their content`() {
        val filtered = rulesForFilter(rules, RuleActionFilter.BLOCK)

        assertEquals(listOf("553198333*", "5511*"), filtered.map { rule -> rule.pattern })
        assertTrue(filtered.all { rule -> rule.action == FilterAction.BLOCK })
        assertSame(blockOne, filtered.first())
    }

    @Test
    fun `allow returns the exact allow rule`() {
        val filtered = rulesForFilter(rules, RuleActionFilter.ALLOW)

        assertEquals(1, filtered.size)
        assertSame(allowOne, filtered.single())
    }
}
