package com.planner.ui.shell

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planner.data.settings.SettingsRepository
import com.planner.domain.settings.AppSettings
import com.planner.reminders.InAppReminderBus
import com.planner.reminders.ReminderAlert
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    repository: SettingsRepository,
    bus: InAppReminderBus,
) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** Reminders that fire while the app is open, shown as a balloon above the taskbar. */
    val reminderAlerts: SharedFlow<ReminderAlert> = bus.alerts

    private val _pendingIntent = MutableStateFlow<Intent?>(null)
    /** Deep-link intents delivered to the running activity (notification "Open"). */
    val pendingIntent: StateFlow<Intent?> = _pendingIntent.asStateFlow()

    fun onNewIntent(intent: Intent) { _pendingIntent.value = intent }
    fun consumeIntent() { _pendingIntent.value = null }
}
