package com.planner.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.GlassTintPreset
import com.planner.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setGlassTint(tint: GlassTintPreset)
    suspend fun setDefaultReminderMinutes(minutes: Int)
    suspend fun setFirstDayOfWeek(day: DayOfWeek)
    suspend fun setShowCompletedTasks(show: Boolean)
    suspend fun setShowDeviceCalendars(show: Boolean)
    suspend fun setNotificationPromptShown(shown: Boolean)
}

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val Theme = stringPreferencesKey("theme_mode")
        val Tint = stringPreferencesKey("glass_tint")
        val ReminderMinutes = intPreferencesKey("default_reminder_minutes")
        val FirstDay = stringPreferencesKey("first_day_of_week")
        val ShowCompleted = booleanPreferencesKey("show_completed_tasks")
        val DeviceCalendars = booleanPreferencesKey("show_device_calendars")
        val NotificationPrompt = booleanPreferencesKey("notification_prompt_shown")
    }

    override val settings: Flow<AppSettings> = dataStore.data.map { p ->
        val defaults = AppSettings()
        AppSettings(
            themeMode = p[Keys.Theme].toEnumOr(defaults.themeMode),
            glassTint = p[Keys.Tint].toEnumOr(defaults.glassTint),
            defaultReminderMinutes = p[Keys.ReminderMinutes] ?: defaults.defaultReminderMinutes,
            firstDayOfWeek = p[Keys.FirstDay].toEnumOr(defaults.firstDayOfWeek),
            showCompletedTasks = p[Keys.ShowCompleted] ?: defaults.showCompletedTasks,
            showDeviceCalendars = p[Keys.DeviceCalendars] ?: defaults.showDeviceCalendars,
            notificationPromptShown = p[Keys.NotificationPrompt] ?: defaults.notificationPromptShown,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) { dataStore.edit { it[Keys.Theme] = mode.name } }
    override suspend fun setGlassTint(tint: GlassTintPreset) { dataStore.edit { it[Keys.Tint] = tint.name } }
    override suspend fun setDefaultReminderMinutes(minutes: Int) { dataStore.edit { it[Keys.ReminderMinutes] = minutes } }
    override suspend fun setFirstDayOfWeek(day: DayOfWeek) { dataStore.edit { it[Keys.FirstDay] = day.name } }
    override suspend fun setShowCompletedTasks(show: Boolean) { dataStore.edit { it[Keys.ShowCompleted] = show } }
    override suspend fun setShowDeviceCalendars(show: Boolean) { dataStore.edit { it[Keys.DeviceCalendars] = show } }
    override suspend fun setNotificationPromptShown(shown: Boolean) { dataStore.edit { it[Keys.NotificationPrompt] = shown } }
}

private inline fun <reified E : Enum<E>> String?.toEnumOr(default: E): E =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
