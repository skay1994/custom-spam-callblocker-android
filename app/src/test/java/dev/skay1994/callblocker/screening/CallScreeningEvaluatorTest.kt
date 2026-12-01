package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallScreeningEvaluatorTest {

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
    fun `outgoing call is never blocked`() {
        assertEquals(
            ScreeningOutcome.Allow,
            CallScreeningEvaluator.evaluate(
                isIncoming = false,
                protectionEnabled = true,
                rules = listOf(blockPrefix),
                rawNumber = "0303 1234 567",
            ),
        )
        assertEquals(
            ScreeningOutcome.Allow,
            CallScreeningEvaluator.evaluate(
                isIncoming = false,
                protectionEnabled = true,
                rules = listOf(blockInternational),
                rawNumber = "+1 415 555 0100",
            ),
        )
    }

    @Test
    fun `incoming call is evaluated`() {
        assertTrue(
            CallScreeningEvaluator.evaluate(
                isIncoming = true,
                protectionEnabled = true,
                rules = listOf(blockPrefix),
                rawNumber = "0303 1234 567",
            ) is ScreeningOutcome.Block,
        )
    }
}
