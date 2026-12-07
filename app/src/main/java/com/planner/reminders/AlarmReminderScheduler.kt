package com.planner.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import com.planner.domain.calendar.ReminderTrigger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AlarmManager-backed scheduler. Uses exact alarms when allowed; if the user denied "Alarms &
 * reminders" (Android 12+), falls back to inexact while-idle alarms, which may be a few minutes late.
 */
@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override fun schedule(trigger: ReminderTrigger, eventId: Long) {
        val intent = fireIntent(context, trigger.reminderId)
            .putExtra(ReminderReceiver.EXTRA_OCCURRENCE, trigger.occurrenceKey)
            .putExtra(ReminderReceiver.EXTRA_EVENT_ID, eventId)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val at = trigger.at.toEpochMilli()
        if (ReminderPermissions.canScheduleExact(context)) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                return
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call: fall through to inexact.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    override fun cancel(reminderId: Long) {
        val pending = PendingIntent.getBroadcast(
            context, 0, fireIntent(context, reminderId), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarms.cancel(pending)
        pending.cancel()
    }

    companion object {
        /** The data URI makes each reminder's PendingIntent distinct without juggling request codes. */
        fun fireIntent(context: Context, reminderId: Long): Intent =
            Intent(context, ReminderReceiver::class.java)
                .setAction(ReminderReceiver.ACTION_FIRE)
                .setData("planner://reminder/$reminderId".toUri())
    }
}

object ReminderPermissions {
    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}
