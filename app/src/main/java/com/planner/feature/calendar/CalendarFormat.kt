package com.planner.feature.calendar

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.StringRes
import com.planner.R
import com.planner.domain.calendar.Occurrence
import com.planner.domain.calendar.Repeat
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object CalendarRoutes {
    const val DATE_ARG = "date"
    const val HIGHLIGHT_ARG = "highlight"
    const val EVENT_ARG = "eventId"
    const val HOUR_ARG = "hour"
    const val TASK_ARG = "taskId"

    const val DAY = "calendar/day/{$DATE_ARG}?$HIGHLIGHT_ARG={$HIGHLIGHT_ARG}"
    const val EVENT = "calendar/event/{$EVENT_ARG}?$DATE_ARG={$DATE_ARG}&$HOUR_ARG={$HOUR_ARG}&$TASK_ARG={$TASK_ARG}"
    const val DAY_DEEP_LINK = "planner://calendar/day/{$DATE_ARG}?$HIGHLIGHT_ARG={$HIGHLIGHT_ARG}"

    fun day(date: LocalDate, highlight: Long = -1L) = "calendar/day/$date?$HIGHLIGHT_ARG=$highlight"
    fun event(id: Long) = "calendar/event/$id"
    fun newEvent(date: LocalDate, hour: Int = -1) = "calendar/event/0?$DATE_ARG=$date&$HOUR_ARG=$hour"
    /** New event prefilled from (and linked to) a task. */
    fun newEventForTask(taskId: Long) = "calendar/event/0?$TASK_ARG=$taskId"
    fun dayDeepLink(date: LocalDate, highlight: Long) = "planner://calendar/day/$date?$HIGHLIGHT_ARG=$highlight"
}

private fun locale(context: Context): Locale = context.resources.configuration.locales[0]

/** Short time in the user's 12/24-hour preference, e.g. "9:30 AM" or "09:30". */
fun timeFormatter(context: Context): DateTimeFormatter {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else DateFormat.getBestDateTimePattern(locale(context), "hmma")
    return DateTimeFormatter.ofPattern(pattern, locale(context))
}

/** Hour label for the day timeline, e.g. "9 AM" or "09". */
fun hourFormatter(context: Context): DateTimeFormatter {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else DateFormat.getBestDateTimePattern(locale(context), "ha")
    return DateTimeFormatter.ofPattern(pattern, locale(context))
}

fun mediumDate(context: Context): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale(context))

fun fullDate(context: Context): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale(context))

/** Notification text: "All day", "9:00 AM – 10:00 AM", or with dates when it spans days. */
fun formatOccurrenceTime(context: Context, start: ZonedDateTime, end: ZonedDateTime, allDay: Boolean): String {
    val date = mediumDate(context)
    if (allDay) {
        val last = end.toLocalDate().minusDays(1)
        return if (last == start.toLocalDate()) context.getString(R.string.event_all_day)
        else context.getString(R.string.event_range, date.format(start.toLocalDate()), date.format(last))
    }
    val time = timeFormatter(context)
    return if (start.toLocalDate() == end.toLocalDate() || end == start.toLocalDate().plusDays(1).atStartOfDay(end.zone)) {
        context.getString(R.string.event_range, time.format(start), time.format(end))
    } else {
        context.getString(R.string.event_range, "${date.format(start)} ${time.format(start)}", "${date.format(end)} ${time.format(end)}")
    }
}

/** Agenda text for an occurrence seen from one day; multi-day events show where they continue. */
fun formatOnDay(context: Context, o: Occurrence, day: LocalDate): String {
    if (o.allDay) return context.getString(R.string.event_all_day)
    val time = timeFormatter(context)
    val startsToday = o.start.toLocalDate() == day
    val endsToday = !o.end.isAfter(day.plusDays(1).atStartOfDay(o.end.zone))
    return when {
        startsToday && endsToday -> if (o.start == o.end) time.format(o.start) else context.getString(R.string.event_range, time.format(o.start), time.format(o.end))
        startsToday -> context.getString(R.string.event_from, time.format(o.start))
        endsToday -> context.getString(R.string.event_until, time.format(o.end))
        else -> context.getString(R.string.event_all_day)
    }
}

/** "At time of event", "15 minutes before", "1 hour before", "2 days before"… */
fun reminderLabel(context: Context, minutes: Int): String {
    val r = context.resources
    return when {
        minutes == 0 -> context.getString(R.string.reminder_at_time)
        minutes % (60 * 24 * 7) == 0 -> (minutes / (60 * 24 * 7)).let { r.getQuantityString(R.plurals.reminder_weeks_before, it, it) }
        minutes % (60 * 24) == 0 -> (minutes / (60 * 24)).let { r.getQuantityString(R.plurals.reminder_days_before, it, it) }
        minutes % 60 == 0 -> (minutes / 60).let { r.getQuantityString(R.plurals.reminder_hours_before, it, it) }
        else -> r.getQuantityString(R.plurals.reminder_minutes_before, minutes, minutes)
    }
}

@get:StringRes
val Repeat.labelRes: Int
    get() = when (this) {
        Repeat.NONE -> R.string.repeat_none
        Repeat.DAILY -> R.string.repeat_daily
        Repeat.WEEKLY -> R.string.repeat_weekly
        Repeat.MONTHLY -> R.string.repeat_monthly
        Repeat.YEARLY -> R.string.repeat_yearly
    }

/** Accessible names of [com.planner.domain.calendar.EventColors.ALL], same order. */
val EventColorNames = listOf(
    R.string.color_blue, R.string.color_green, R.string.color_orange, R.string.color_red,
    R.string.color_purple, R.string.color_teal, R.string.color_pink, R.string.color_graphite,
)
