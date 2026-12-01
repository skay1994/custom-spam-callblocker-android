package dev.skay1994.callblocker.screening

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.skay1994.callblocker.MainActivity
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.domain.PhoneNumberFormatter
import java.util.concurrent.atomic.AtomicInteger

object BlockNotifier {

    internal const val CHANNEL_ID = "blocked_calls"
    private val notificationIds = AtomicInteger(0)

    fun publish(context: Context, entry: BlockLogEntry, filterLabel: String, enabled: Boolean) {
        val notification = BlockNotificationPlanner.plan(
            enabled = enabled,
            number = PhoneNumberFormatter.forDisplay(entry.number),
            filterLabel = filterLabel,
            title = context.getString(R.string.notification_blocked_title),
            template = context.getString(R.string.notification_blocked_text),
        ) ?: return

        createChannel(context)

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val built = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notification.title)
            .setContentText(notification.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            manager.notify(notificationIds.incrementAndGet(), built)
        } catch (exception: SecurityException) {
            // Notificação bloqueada pelo sistema; a chamada já foi tratada.
        }
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }
}
