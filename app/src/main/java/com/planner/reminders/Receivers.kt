package com.planner.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun sync(): ReminderSync
    fun notifier(): ReminderNotifier
    fun bus(): InAppReminderBus
    @ApplicationScope fun scope(): CoroutineScope
}

private fun Context.entryPoint() = EntryPointAccessors.fromApplication(applicationContext, ReminderEntryPoint::class.java)

/** Runs [block] off the main thread while keeping the broadcast alive until it finishes. */
private fun BroadcastReceiver.async(context: Context, block: suspend (ReminderEntryPoint) -> Unit) {
    val pending = goAsync()
    val ep = context.entryPoint()
    ep.scope().launch {
        try { block(ep) } finally { pending.finish() }
    }
}

private fun Uri.reminderId(): Long? = pathSegments.firstOrNull()?.toLongOrNull()

/** Alarm fired, or the "Snooze 10 min" notification action. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.data?.reminderId() ?: return
        when (intent.action) {
            ACTION_FIRE -> async(context) { ep ->
                val occurrence = intent.getLongExtra(EXTRA_OCCURRENCE, Long.MIN_VALUE)
                val alert = ep.sync().onAlarm(reminderId, occurrence) ?: return@async
                ep.notifier().show(alert)
                ep.bus().post(alert)
            }
            ACTION_SNOOZE -> async(context) { ep ->
                ep.notifier().cancel(reminderId)
                ep.sync().snooze(reminderId)
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.planner.action.REMINDER_FIRE"
        const val ACTION_SNOOZE = "com.planner.action.REMINDER_SNOOZE"
        const val EXTRA_OCCURRENCE = "occurrence"
        const val EXTRA_EVENT_ID = "eventId"
    }
}

/** Alarms do not survive a reboot, and wall-clock alarms go stale when the time or zone changes. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> async(context) { it.sync().rescheduleAll() }
        }
    }
}
