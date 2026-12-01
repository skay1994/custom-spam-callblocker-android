package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingResponsesTest {

    private val blocked = ScreeningOutcome.Block(
        FilterRule(id = "prefix", pattern = "550303*", action = FilterAction.BLOCK),
    )

    @Test
    fun `answering all pending delivers allow to every open call`() {
        val pending = PendingResponses()
        val delivered = mutableListOf<ScreeningOutcome>()
        val first = SingleDelivery { outcome -> delivered += outcome }
        val second = SingleDelivery { outcome -> delivered += outcome }
        pending.add(first)
        pending.add(second)

        pending.answerAll(ScreeningOutcome.Allow)

        assertEquals(listOf(ScreeningOutcome.Allow, ScreeningOutcome.Allow), delivered)
    }

    @Test
    fun `answered deliveries are not repeated`() {
        val pending = PendingResponses()
        val delivered = mutableListOf<ScreeningOutcome>()
        val delivery = SingleDelivery { outcome -> delivered += outcome }
        pending.add(delivery)

        assertTrue(delivery.tryDeliver(ScreeningOutcome.Allow))
        pending.remove(delivery)
        pending.answerAll(ScreeningOutcome.Allow)

        assertEquals(1, delivered.size)
    }

    @Test
    fun `open call keeps allow even when a block decision arrives later`() {
        val pending = PendingResponses()
        val delivered = mutableListOf<ScreeningOutcome>()
        val delivery = SingleDelivery { outcome -> delivered += outcome }
        pending.add(delivery)

        pending.answerAll(ScreeningOutcome.Allow)
        delivery.tryDeliver(blocked)

        assertEquals(listOf(ScreeningOutcome.Allow), delivered)
    }
}
