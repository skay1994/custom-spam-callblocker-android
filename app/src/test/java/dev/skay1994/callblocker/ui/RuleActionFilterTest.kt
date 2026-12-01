package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleActionFilterTest {

    private val rules = listOf(
        FilterRule(id = "block-1", pattern = "553198333*", action = FilterAction.BLOCK),
        FilterRule(id = "allow-1", pattern = "5531983334444", action = FilterAction.ALLOW),
        FilterRule(id = "block-2", pattern = "5511*", action = FilterAction.BLOCK),
    )

    @Test
    fun `all returns every rule`() {
        assertEquals(rules, rulesForFilter(rules, RuleActionFilter.ALL))
    }

    @Test
    fun `block and allow filter by action`() {
        assertEquals(
            listOf("block-1", "block-2"),
            rulesForFilter(rules, RuleActionFilter.BLOCK).map { rule -> rule.id },
        )
        assertEquals(
            listOf("allow-1"),
            rulesForFilter(rules, RuleActionFilter.ALLOW).map { rule -> rule.id },
        )
    }

    @Test
    fun `filtering does not change the source list`() {
        rulesForFilter(rules, RuleActionFilter.ALLOW)

        assertEquals(3, rules.size)
    }
}
