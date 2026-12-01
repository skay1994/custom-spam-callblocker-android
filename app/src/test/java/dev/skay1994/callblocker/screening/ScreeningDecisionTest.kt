package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningDecisionTest {

    private val blockPrefix = FilterRule(
        id = "prefix",
        pattern = "550303*",
        action = FilterAction.BLOCK,
        kind = RuleKind.PREFIX,
    )
    private val blockInternational = FilterRule(
        id = "international",
        pattern = "",
        action = FilterAction.BLOCK,
        kind = RuleKind.INTERNATIONAL,
    )

    @Test
    fun `paused protection allows the call`() {
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningDecision.decide(false, listOf(blockPrefix), "0303 1234 567"),
        )
    }

    @Test
    fun `allow rule wins over block rule`() {
        val allow = FilterRule(id = "allow", pattern = "553198333*", action = FilterAction.ALLOW)
        val block = FilterRule(id = "block", pattern = "553198333*", action = FilterAction.BLOCK)

        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningDecision.decide(true, listOf(block, allow), "+55 31 98333-4444"),
        )
    }

    @Test
    fun `blocked number returns the rule that decided`() {
        val outcome = ScreeningDecision.decide(true, listOf(blockPrefix), "0303 1234 567")

        assertTrue(outcome is ScreeningOutcome.Block)
        assertEquals(blockPrefix, (outcome as ScreeningOutcome.Block).rule)
    }

    @Test
    fun `number without digits is allowed`() {
        assertEquals(ScreeningOutcome.Allow, ScreeningDecision.decide(true, listOf(blockPrefix), "sem número"))
        assertEquals(ScreeningOutcome.Allow, ScreeningDecision.decide(true, listOf(blockPrefix), null))
        assertEquals(ScreeningOutcome.Allow, ScreeningDecision.decide(true, listOf(blockPrefix), ""))
    }

    @Test
    fun `international rule blocks foreign numbers only`() {
        assertTrue(
            ScreeningDecision.decide(true, listOf(blockInternational), "+1 415 555 0100") is
                ScreeningOutcome.Block,
        )
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningDecision.decide(true, listOf(blockInternational), "+55 31 98333-4444"),
        )
    }
}
