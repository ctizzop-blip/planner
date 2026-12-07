package com.planner.feature.tasks

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.planner.R
import com.planner.domain.tasks.Due
import com.planner.domain.tasks.Quadrant
import com.planner.ui.theme.QuadrantHues
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@get:StringRes
val Quadrant.titleRes: Int
    get() = when (this) {
        Quadrant.DO -> R.string.quadrant_do
        Quadrant.SCHEDULE -> R.string.quadrant_schedule
        Quadrant.DELEGATE -> R.string.quadrant_delegate
        Quadrant.ELIMINATE -> R.string.quadrant_eliminate
    }

@get:StringRes
val Quadrant.subtitleRes: Int
    get() = when (this) {
        Quadrant.DO -> R.string.quadrant_do_sub
        Quadrant.SCHEDULE -> R.string.quadrant_schedule_sub
        Quadrant.DELEGATE -> R.string.quadrant_delegate_sub
        Quadrant.ELIMINATE -> R.string.quadrant_eliminate_sub
    }

val Quadrant.hue: Color
    get() = when (this) {
        Quadrant.DO -> QuadrantHues.Do
        Quadrant.SCHEDULE -> QuadrantHues.Schedule
        Quadrant.DELEGATE -> QuadrantHues.Delegate
        Quadrant.ELIMINATE -> QuadrantHues.Eliminate
    }

/** "Dec 9, 2026" or "Dec 9, 2026, 2:30 PM", shown in the device's current zone. */
fun formatDue(due: Due, locale: Locale, zone: ZoneId = ZoneId.systemDefault()): String {
    return if (due.hasTime) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
            .format(due.at.atZone(zone))
    } else {
        // Date-only: the calendar day it was entered for, regardless of the current zone.
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(due.localDate())
    }
}

fun Due.localDate(): LocalDate = at.atZone(zone).toLocalDate()

/** Overdue: timed tasks past their moment; date-only tasks once that day has ended. */
fun Due.isOverdue(now: Instant, zone: ZoneId = ZoneId.systemDefault()): Boolean =
    if (hasTime) at.isBefore(now) else localDate().isBefore(now.atZone(zone).toLocalDate())
