package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallDecisionEngineTest {

    private val number = PhoneNumberNormalizer.normalize("+55 31 98333-0000")

    private fun blockRule(
        pattern: String,
        enabled: Boolean = true,
        id: String = "block",
        kind: RuleKind = RuleKind.PATTERN,
    ): FilterRule = FilterRule(id = id, pattern = pattern, action = FilterAction.BLOCK, enabled = enabled, kind = kind)

    private fun allowRule(
        pattern: String,
        enabled: Boolean = true,
        id: String = "allow",
        kind: RuleKind = RuleKind.PATTERN,
    ): FilterRule = FilterRule(id = id, pattern = pattern, action = FilterAction.ALLOW, enabled = enabled, kind = kind)

    @Test
    fun `paused protection allows everything`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = false,
            rules = listOf(blockRule("553198333*")),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `allow rule wins over block rule regardless of order`() {
        val allow = allowRule("553198333*")
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("553198333*"), allow),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(allow, decision.matchedRule)
    }

    @Test
    fun `disabled rule is ignored`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("553198333*", enabled = false)),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `number without match is allowed`() {
        val decision = CallDecisionEngine.decide(
            number = number,
            protectionEnabled = true,
            rules = listOf(blockRule("5511999*")),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `block rule that decided is reported`() {
        val block = blockRule("550303*", id = "telemarketing", kind = RuleKind.PREFIX)
        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("0303 1234 567"),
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
            rules = listOf(blockRule("31a"), blockRule("553198333*", id = "valid")),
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

    @Test
    fun `non numeric identifier is always allowed`() {
        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("sem número"),
            protectionEnabled = true,
            rules = listOf(blockRule("*")),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `international rule blocks foreign calls`() {
        val international = FilterRule(
            id = "international",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.INTERNATIONAL,
        )

        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("+1 415 555 0100"),
            protectionEnabled = true,
            rules = listOf(international),
        )

        assertEquals(FilterAction.BLOCK, decision.action)
        assertEquals(international, decision.matchedRule)
    }

    @Test
    fun `international rule never blocks brazilian calls`() {
        val international = FilterRule(
            id = "international",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.INTERNATIONAL,
        )

        listOf("31983334444", "+55 31 98333-4444", "0303 1234 567", "40031234").forEach { rawNumber ->
            val decision = CallDecisionEngine.decide(
                number = PhoneNumberNormalizer.normalize(rawNumber),
                protectionEnabled = true,
                rules = listOf(international),
            )

            assertEquals(rawNumber, FilterAction.ALLOW, decision.action)
            assertNull(rawNumber, decision.matchedRule)
        }
    }

    @Test
    fun `exact allow beats block prefix and ddd for the same number`() {
        val exactAllow = allowRule("5531983334444", id = "allow-exact", kind = RuleKind.PATTERN)
        val blockPrefix = blockRule("553198333*", id = "block-prefix", kind = RuleKind.PREFIX)
        val blockDdd = blockRule("5531*", id = "block-ddd", kind = RuleKind.DDD)

        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("+55 31 98333-4444"),
            protectionEnabled = true,
            rules = listOf(blockPrefix, blockDdd, exactAllow),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(exactAllow, decision.matchedRule)
    }

    @Test
    fun `ddd allow wins over ddd block when only one matches`() {
        val blockEleven = blockRule("5511*", id = "ddd-11", kind = RuleKind.DDD)
        val allowThirtyOne = allowRule("5531*", id = "ddd-31", kind = RuleKind.DDD)

        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("31983334444"),
            protectionEnabled = true,
            rules = listOf(blockEleven, allowThirtyOne),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(allowThirtyOne, decision.matchedRule)
    }

    @Test
    fun `ddd rule matches brazilian numbers only`() {
        val dddEleven = blockRule("5511*", id = "ddd-11", kind = RuleKind.DDD)

        assertEquals(
            FilterAction.BLOCK,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("11983334444"),
                protectionEnabled = true,
                rules = listOf(dddEleven),
            ).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("+14155550100"),
                protectionEnabled = true,
                rules = listOf(dddEleven),
            ).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("31983334444"),
                protectionEnabled = true,
                rules = listOf(dddEleven),
            ).action,
        )
    }

    @Test
    fun `ddd fifty five only matches its own area code`() {
        val dddFiftyFive = blockRule("5555*", id = "ddd-55", kind = RuleKind.DDD)

        assertEquals(
            FilterAction.BLOCK,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("+55 55 99999-8888"),
                protectionEnabled = true,
                rules = listOf(dddFiftyFive),
            ).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("+55 11 98333-4444"),
                protectionEnabled = true,
                rules = listOf(dddFiftyFive),
            ).action,
        )
    }

    @Test
    fun `not in contacts blocks brazilian foreign and numbers without ddd`() {
        val notInContacts = FilterRule(
            id = "not-in-contacts",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.NOT_IN_CONTACTS,
        )
        val numbers = listOf(
            "31983334444",
            "+55 31 98333-4444",
            "+1 415 555 0100",
            "40031234",
        )

        numbers.forEach { rawNumber ->
            val decision = CallDecisionEngine.decide(
                number = PhoneNumberNormalizer.normalize(rawNumber),
                protectionEnabled = true,
                rules = listOf(notInContacts),
            )

            assertEquals(rawNumber, FilterAction.BLOCK, decision.action)
            assertEquals(rawNumber, notInContacts, decision.matchedRule)
        }
    }

    @Test
    fun `not in contacts never blocks a number without digits`() {
        val notInContacts = FilterRule(
            id = "not-in-contacts",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.NOT_IN_CONTACTS,
        )

        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("sem número"),
            protectionEnabled = true,
            rules = listOf(notInContacts),
        )

        assertEquals(FilterAction.ALLOW, decision.action)
        assertNull(decision.matchedRule)
    }

    @Test
    fun `allow wins over not in contacts regardless of order`() {
        val notInContacts = FilterRule(
            id = "not-in-contacts",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.NOT_IN_CONTACTS,
        )
        val allow = allowRule("5531983334444", id = "allow-exact")
        val callNumber = PhoneNumberNormalizer.normalize("+55 31 98333-4444")

        listOf(
            listOf(notInContacts, allow),
            listOf(allow, notInContacts),
        ).forEach { rules ->
            val decision = CallDecisionEngine.decide(callNumber, protectionEnabled = true, rules = rules)

            assertEquals(FilterAction.ALLOW, decision.action)
            assertEquals(allow, decision.matchedRule)
        }
    }

    @Test
    fun `allow of ddd fifty five does not allow another area code`() {
        val allowFiftyFive = allowRule("5555*", id = "ddd-55", kind = RuleKind.DDD)
        val blockThirtyOne = blockRule("5531*", id = "ddd-31", kind = RuleKind.DDD)

        val decision = CallDecisionEngine.decide(
            number = PhoneNumberNormalizer.normalize("+55 31 98333-4444"),
            protectionEnabled = true,
            rules = listOf(allowFiftyFive, blockThirtyOne),
        )

        assertEquals(FilterAction.BLOCK, decision.action)
        assertEquals(blockThirtyOne, decision.matchedRule)
    }
}
