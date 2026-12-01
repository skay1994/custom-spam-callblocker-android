package dev.skay1994.callblocker.screening

import android.telecom.Call
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningRequestTest {

    private val blockPrefix = FilterRule(
        id = "prefix",
        pattern = "550303*",
        action = FilterAction.BLOCK,
        kind = RuleKind.PREFIX,
    )
    private val snapshot = RuleStoreState(
        rules = listOf(blockPrefix),
        protectionEnabled = true,
    )

    @Test
    fun `incoming call is planned with the rules`() {
        val outcome = ScreeningRequest.plan(
            direction = Call.Details.DIRECTION_INCOMING,
            rawNumber = "0303 1234 567",
            snapshot = snapshot,
        )

        assertTrue(outcome is ScreeningOutcome.Block)
        assertEquals(blockPrefix, (outcome as ScreeningOutcome.Block).rule)
    }

    @Test
    fun `outgoing call is always allowed`() {
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningRequest.plan(Call.Details.DIRECTION_OUTGOING, "0303 1234 567", snapshot),
        )
    }

    @Test
    fun `unknown direction is always allowed`() {
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningRequest.plan(Call.Details.DIRECTION_UNKNOWN, "0303 1234 567", snapshot),
        )
    }

    @Test
    fun `number without digits is allowed`() {
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningRequest.plan(Call.Details.DIRECTION_INCOMING, "sem número", snapshot),
        )
        assertEquals(
            ScreeningOutcome.Allow,
            ScreeningRequest.plan(Call.Details.DIRECTION_INCOMING, null, snapshot),
        )
    }
}
