package dev.skay1994.callblocker.screening

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.skay1994.callblocker.data.BlockLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BlockNotifierTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager: NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private val entry = BlockLogEntry(
        number = "5531983334444",
        pattern = "553198333*",
        blockedAt = 10L,
        description = "Trabalho",
        id = "entry-1",
    )

    private fun grantNotificationPermission() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun `enabled publishes one private notification on the blocked calls channel`() {
        grantNotificationPermission()

        BlockNotifier.publish(context, entry, filterLabel = "Telemarketing", enabled = true)

        val notifications = shadowOf(notificationManager).allNotifications
        assertEquals(1, notifications.size)

        val notification = notifications.single()
        assertEquals(
            "Chamada bloqueada",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        )

        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertTrue(text.contains("+55 31 98333-4444"))
        assertTrue(text.contains("Telemarketing"))

        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
        assertNotNull(notification.contentIntent)
        assertNotNull(notificationManager.getNotificationChannel(BlockNotifier.CHANNEL_ID))
    }

    @Test
    fun `disabled preference publishes nothing`() {
        grantNotificationPermission()

        BlockNotifier.publish(context, entry, filterLabel = "Telemarketing", enabled = false)

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `denied permission publishes nothing without throwing`() {
        BlockNotifier.publish(context, entry, filterLabel = "Telemarketing", enabled = true)

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `test notification publishes on the blocked calls channel with the test text`() {
        grantNotificationPermission()

        val sent = BlockNotifier.publishTest(
            context,
            filterLabel = "Notificação de teste",
            enabled = true,
        )

        assertTrue(sent)
        val notification = shadowOf(notificationManager).allNotifications.single()
        assertEquals(BlockNotifier.CHANNEL_ID, notification.channelId)
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertTrue(text.contains("+55 11 99999-0000"))
        assertTrue(text.contains("Notificação de teste"))
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun `test notification respects the disabled switch`() {
        grantNotificationPermission()

        val sent = BlockNotifier.publishTest(
            context,
            filterLabel = "Notificação de teste",
            enabled = false,
        )

        assertFalse(sent)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `test notification without permission publishes nothing and does not throw`() {
        val sent = BlockNotifier.publishTest(
            context,
            filterLabel = "Notificação de teste",
            enabled = true,
        )

        assertFalse(sent)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `two blocks publish two notifications with different ids`() {
        grantNotificationPermission()

        BlockNotifier.publish(context, entry, filterLabel = "Telemarketing", enabled = true)
        BlockNotifier.publish(
            context,
            entry.copy(number = "5511983334444", id = "entry-2"),
            filterLabel = "Outro",
            enabled = true,
        )

        assertEquals(2, shadowOf(notificationManager).allNotifications.size)
    }
}
