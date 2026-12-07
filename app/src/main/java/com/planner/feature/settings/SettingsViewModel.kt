package com.planner.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planner.data.device.DeviceCalendarRepository
import com.planner.data.settings.SettingsRepository
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.GlassTintPreset
import com.planner.domain.settings.ThemeMode
import com.planner.reminders.ReminderNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val notifier: ReminderNotifier,
    private val device: DeviceCalendarRepository,
) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setGlassTint(tint: GlassTintPreset) = viewModelScope.launch { repository.setGlassTint(tint) }
    fun setFirstDayOfWeek(day: DayOfWeek) = viewModelScope.launch { repository.setFirstDayOfWeek(day) }
    /** -1 = no default reminder. */
    fun setDefaultReminder(minutes: Int) = viewModelScope.launch { repository.setDefaultReminderMinutes(minutes) }
    fun setShowCompleted(show: Boolean) = viewModelScope.launch { repository.setShowCompletedTasks(show) }
    fun setShowDeviceCalendars(show: Boolean) = viewModelScope.launch { repository.setShowDeviceCalendars(show) }

    fun notificationsAllowed(): Boolean = notifier.canPost()
    fun calendarAccessGranted(): Boolean = device.hasPermission()
}
