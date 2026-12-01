package dev.skay1994.callblocker.screening

import android.telecom.Call
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import java.util.concurrent.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningCoordinatorTest {

    private val blockPrefix = FilterRule(
        id = "prefix",
        pattern = "550303*",
        action = FilterAction.BLOCK,
        kind = RuleKind.PREFIX,
    )

    @Test
    fun `outgoing call is allowed without reading the snapshot`() = runBlocking {
        var snapshotRead = false
        val coordinator = ScreeningCoordinator(
            snapshot = {
                snapshotRead = true
                RuleStoreState(rules = listOf(blockPrefix), protectionEnabled = true)
            },
        )

        val outcome = coordinator.decide(Call.Details.DIRECTION_OUTGOING, "0303 1234 567")

        assertEquals(ScreeningOutcome.Allow, outcome)
        assertFalse(snapshotRead)
    }

    @Test
    fun `unknown direction is allowed without reading the snapshot`() = runBlocking {
        var snapshotRead = false
        val coordinator = ScreeningCoordinator(
            snapshot = {
                snapshotRead = true
                RuleStoreState(rules = listOf(blockPrefix), protectionEnabled = true)
            },
        )

        assertEquals(
            ScreeningOutcome.Allow,
            coordinator.decide(Call.Details.DIRECTION_UNKNOWN, "0303 1234 567"),
        )
        assertFalse(snapshotRead)
    }

    @Test
    fun `incoming call reads the snapshot and blocks`() = runBlocking {
        val coordinator = ScreeningCoordinator(
            snapshot = { RuleStoreState(rules = listOf(blockPrefix), protectionEnabled = true) },
        )

        val outcome = coordinator.decide(Call.Details.DIRECTION_INCOMING, "0303 1234 567")

        assertTrue(outcome is ScreeningOutcome.Block)
    }

    @Test
    fun `cancellation is propagated`() = runBlocking {
        val coordinator = ScreeningCoordinator(
            snapshot = { throw CancellationException("triagem cancelada") },
        )

        val result = runCatching {
            coordinator.decide(Call.Details.DIRECTION_INCOMING, "0303 1234 567")
        }

        assertTrue(result.exceptionOrNull() is CancellationException)
    }

    @Test
    fun `snapshot failure fails open`() = runBlocking {
        val coordinator = ScreeningCoordinator(
            snapshot = { throw IllegalStateException("estado indisponível") },
        )

        assertEquals(
            ScreeningOutcome.Allow,
            coordinator.decide(Call.Details.DIRECTION_INCOMING, "0303 1234 567"),
        )
    }

    @Test
    fun `slow snapshot fails open`() = runBlocking {
        val coordinator = ScreeningCoordinator(
            snapshot = {
                delay(500)
                RuleStoreState(rules = listOf(blockPrefix), protectionEnabled = true)
            },
            timeoutMillis = 50,
        )

        assertEquals(
            ScreeningOutcome.Allow,
            coordinator.decide(Call.Details.DIRECTION_INCOMING, "0303 1234 567"),
        )
    }
}
