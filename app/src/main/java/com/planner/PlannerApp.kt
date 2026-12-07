package com.planner

import android.app.Application
import com.planner.reminders.ApplicationScope
import com.planner.reminders.ReminderNotifier
import com.planner.reminders.ReminderSync
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PlannerApp : Application() {
    @Inject lateinit var notifier: ReminderNotifier
    @Inject lateinit var reminders: ReminderSync
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        notifier.createChannel()
        // Force-stopping the app clears its alarms; re-arm them whenever the process starts.
        scope.launch { reminders.rescheduleAll() }
    }
}
