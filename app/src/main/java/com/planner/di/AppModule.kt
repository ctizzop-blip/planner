package com.planner.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.planner.data.db.Migrations
import com.planner.data.db.PlannerDatabase
import com.planner.data.repo.RoomTaskRepository
import com.planner.data.repo.TaskRepository
import com.planner.data.settings.DataStoreSettingsRepository
import com.planner.data.settings.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.planner.data.device.ContentResolverDeviceCalendars
import com.planner.data.device.DeviceCalendarRepository
import com.planner.data.repo.EventRepository
import com.planner.data.repo.LinkRepository
import com.planner.data.repo.RoomLinkRepository
import com.planner.data.repo.RoomEventRepository
import com.planner.reminders.AlarmReminderScheduler
import com.planner.reminders.ApplicationScope
import com.planner.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    /** System clock whose zone follows the device setting, even after a time-zone change. */
    @Provides
    fun provideClock(): Clock = SystemDefaultZoneClock

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PlannerDatabase =
        Room.databaseBuilder(context, PlannerDatabase::class.java, PlannerDatabase.NAME)
            .addMigrations(*Migrations.ALL)
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindTaskRepository(impl: RoomTaskRepository): TaskRepository

    @Binds
    abstract fun bindEventRepository(impl: RoomEventRepository): EventRepository

    @Binds
    abstract fun bindDeviceCalendars(impl: ContentResolverDeviceCalendars): DeviceCalendarRepository

    @Binds
    abstract fun bindLinkRepository(impl: RoomLinkRepository): LinkRepository

    @Binds
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler
}

private object SystemDefaultZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}
