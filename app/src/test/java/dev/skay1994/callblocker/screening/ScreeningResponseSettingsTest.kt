package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningResponseSettingsTest {

    private val blocked = ScreeningOutcome.Block(
        FilterRule(id = "prefix", pattern = "550303*", action = FilterAction.BLOCK),
    )

    @Test
    fun `allow response keeps everything false`() {
        val settings = ScreeningResponseSettings.forOutcome(ScreeningOutcome.Allow)

        assertFalse(settings.disallowCall)
        assertFalse(settings.rejectCall)
        assertFalse(settings.skipCallLog)
        assertFalse(settings.skipNotification)
    }

    @Test
    fun `block response disallows and rejects but keeps log and notification`() {
        val settings = ScreeningResponseSettings.forOutcome(blocked)

        assertTrue(settings.disallowCall)
        assertTrue(settings.rejectCall)
        assertFalse(settings.skipCallLog)
        assertFalse(settings.skipNotification)
    }
}
