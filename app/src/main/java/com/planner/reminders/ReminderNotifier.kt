package com.planner.reminders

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
import androidx.core.net.toUri
import com.planner.MainActivity
import com.planner.R
import com.planner.feature.calendar.CalendarRoutes
import com.planner.feature.calendar.formatOccurrenceTime
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.channel_reminders_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canPost(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(alert: ReminderAlert) {
        if (!canPost()) return
        val id = notificationId(alert.reminderId)
        val open = PendingIntent.getActivity(
            context,
            id,
            openIntent(context, alert),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snooze = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ReminderReceiver.ACTION_SNOOZE)
                .setData("planner://reminder/${alert.reminderId}/snooze".toUri()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = buildString {
            append(formatOccurrenceTime(context, alert.start, alert.end, alert.event.time is com.planner.domain.calendar.EventTime.AllDay))
            if (alert.event.location.isNotBlank()) append(" · ").append(alert.event.location)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(alert.event.color)
            .setContentTitle(alert.event.title.ifBlank { context.getString(R.string.event_untitled) })
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setWhen(alert.start.toInstant().toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, context.getString(R.string.notification_snooze), snooze)
            .addAction(0, context.getString(R.string.notification_open), open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked in the meantime; the in-app balloon still shows.
        }
    }

    fun cancel(reminderId: Long) = NotificationManagerCompat.from(context).cancel(notificationId(reminderId))

    companion object {
        const val CHANNEL_ID = "event_reminders"
        fun notificationId(reminderId: Long): Int = (reminderId xor (reminderId ushr 32)).toInt()

        fun openIntent(context: Context, alert: ReminderAlert): Intent =
            Intent(Intent.ACTION_VIEW, CalendarRoutes.dayDeepLink(alert.start.toLocalDate(), alert.event.id).toUri(), context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}
