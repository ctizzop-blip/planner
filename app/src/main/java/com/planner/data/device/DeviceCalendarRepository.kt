package com.planner.data.device

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.planner.data.settings.SettingsRepository
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventColors
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.ExternalRef
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/** One row of CalendarContract.Instances (a single, already-expanded occurrence). */
data class DeviceInstanceRow(
    val instanceId: Long,
    val eventId: Long,
    val title: String?,
    val location: String?,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int?,
    val calendarName: String?,
)

/**
 * Maps a device instance to a read-only [Event]. Ids are negative so they never collide with
 * Planner's own events. All-day instances are stored by the provider as UTC midnights, so their
 * dates are read in UTC (floating dates, like Planner's own all-day events).
 */
fun DeviceInstanceRow.toEvent(zone: ZoneId): Event {
    val time = if (allDay) {
        val start = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
        val endExclusive = Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate()
        EventTime.AllDay(start, endExclusive.minusDays(1).coerceAtLeast(start))
    } else {
        val s = Instant.ofEpochMilli(begin)
        EventTime.Timed(s, Instant.ofEpochMilli(maxOf(end, begin)), zone)
    }
    return Event(
        id = -instanceId,
        title = title.orEmpty(),
        location = location.orEmpty(),
        color = color ?: EventColors.DEFAULT,
        time = time,
        external = ExternalRef(eventId, calendarName.orEmpty(), begin, end),
    )
}

private fun LocalDate.coerceAtLeast(other: LocalDate) = if (isBefore(other)) other else this

interface DeviceCalendarRepository {
    fun hasPermission(): Boolean
    /** Occurrences touching [from, toExclusive), or nothing when the setting is off or access is not granted. */
    fun observe(from: LocalDate, toExclusive: LocalDate, zone: ZoneId): Flow<List<Event>>
}

@Singleton
class ContentResolverDeviceCalendars @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
) : DeviceCalendarRepository {

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(from: LocalDate, toExclusive: LocalDate, zone: ZoneId): Flow<List<Event>> =
        settings.settings.map { it.showDeviceCalendars }.distinctUntilChanged().flatMapLatest { enabled ->
            if (!enabled || !hasPermission()) flowOf(emptyList())
            else changes().map { query(from, toExclusive, zone) }.flowOn(Dispatchers.IO)
        }

    /** Emits once now and again whenever the calendar provider changes. */
    private fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        trySend(Unit)
        context.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.conflate()

    private fun query(from: LocalDate, toExclusive: LocalDate, zone: ZoneId): List<Event> {
        // Pad a day each side: all-day instances are UTC-based and may sit outside the local range.
        val begin = from.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = toExclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, begin)
            ContentUris.appendId(it, end)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances._ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
        )
        val rows = ArrayList<Event>()
        try {
            context.contentResolver.query(uri, projection, "${CalendarContract.Instances.VISIBLE} = 1", null, null)?.use { c ->
                while (c.moveToNext()) {
                    rows += DeviceInstanceRow(
                        instanceId = c.getLong(0),
                        eventId = c.getLong(1),
                        title = c.getString(2),
                        location = c.getString(3),
                        begin = c.getLong(4),
                        end = if (c.isNull(5)) c.getLong(4) else c.getLong(5),
                        allDay = c.getInt(6) != 0,
                        color = if (c.isNull(7)) null else c.getInt(7),
                        calendarName = c.getString(8),
                    ).toEvent(zone)
                }
            }
        } catch (_: SecurityException) {
            // Access was revoked while the flow was active.
        }
        return rows
    }
}
