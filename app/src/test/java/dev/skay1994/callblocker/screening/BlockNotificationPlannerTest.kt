package dev.skay1994.callblocker.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockNotificationPlannerTest {

    private val title = "Chamada bloqueada"
private val template = "%1\$s • %2\$s"

    @Test
    fun `disabled setting produces no notification`() {
        assertNull(
            BlockNotificationPlanner.plan(
                enabled = false,
                number = "+55 31 98333-4444",
                filterLabel = "Telemarketing",
                title = title,
                template = template,
            ),
        )
    }

    @Test
    fun `enabled setting builds the notification`() {
        val notification = BlockNotificationPlanner.plan(
            enabled = true,
            number = "+55 31 98333-4444",
            filterLabel = "Telemarketing",
            title = title,
            template = template,
        )

        assertEquals(title, notification?.title)
        assertEquals("+55 31 98333-4444 • Telemarketing", notification?.text)
    }
}
