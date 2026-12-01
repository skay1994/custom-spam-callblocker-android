package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleDeliveryTest {

    private val blocked = ScreeningOutcome.Block(
        FilterRule(id = "prefix", pattern = "550303*", action = FilterAction.BLOCK),
    )

    @Test
    fun `first delivery wins and later ones are ignored`() {
        val delivered = mutableListOf<ScreeningOutcome>()
        val delivery = SingleDelivery { outcome -> delivered += outcome }

        assertTrue(delivery.tryDeliver(blocked))
        assertFalse(delivery.tryDeliver(ScreeningOutcome.Allow))
        assertFalse(delivery.tryDeliver(ScreeningOutcome.Allow))

        assertEquals(1, delivered.size)
        assertEquals(blocked, delivered.single())
    }

    @Test
    fun `allow can be the first delivery`() {
        val delivered = mutableListOf<ScreeningOutcome>()
        val delivery = SingleDelivery { outcome -> delivered += outcome }

        assertTrue(delivery.tryDeliver(ScreeningOutcome.Allow))
        assertFalse(delivery.tryDeliver(blocked))

        assertEquals(listOf(ScreeningOutcome.Allow), delivered)
    }
}
