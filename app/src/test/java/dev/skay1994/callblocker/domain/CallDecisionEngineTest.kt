package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallDecisionEngineTest {

    private val number = PhoneNumberNormalizer.normalize("+55 31 98333-0000")

    private fun blockRule(pattern: String, enabled: Boolean = true, id: String = "block"): FilterRule =
        FilterRule(id = id, pattern = pattern, action = FilterAction.BLOCK, enabled = enabled)

    private fun allowRule(pattern: String, enabled: Boolean = true, id: String = "allow"): FilterRule =
        FilterRule(id = id, pattern = pattern, action = FilterAction.ALLOW, enabled = enabled)

    @Test
    fun `paused protection allows everything`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = false,
            rules = listOf(blockRule("3198333*")),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `allow rule wins over block rule regardless of order`() {
        val allow = allowRule("3198333*")
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("3198333*"), allow),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(allow, decision.matchedRule)
    }

    @Test
    fun `disabled rule is ignored`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("3198333*", enabled = false)),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `number without match is allowed`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("1199*")),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `block rule that decided is reported`() {
        val block = blockRule("0303*", id = "telemarketing")
        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("0303 1234 5678"),
            protectionEnabled = true,
            rules = listOf(block),
        )

        assertEquals(FilterAction.BLOCK, decision.action)
        assertEquals(block, decision.matchedRule)
    }

    @Test
    fun `invalid pattern in stored rules does not break the decision`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("31a"), blockRule("3198333*", id = "valid")),
        )

        assertEquals(FilterAction.BLOCK, decision.action)
        assertEquals("valid", decision.matchedRule?.id)
    }

    @Test
    fun `empty rule list allows`() {
        val decision = CallDecisionEngine.decide(number, protectionEnabled = true, rules = emptyList())

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }
}
