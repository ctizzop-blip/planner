package com.planner.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.planner.R
import com.planner.domain.calendar.EventTime
import com.planner.feature.calendar.formatOccurrenceTime
import com.planner.reminders.ReminderAlert
import com.planner.ui.theme.components.NotificationBalloon
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/** Win7-style balloon above the taskbar's Calendar button for reminders firing while the app is open. */
@Composable
fun ReminderBalloonHost(alerts: Flow<ReminderAlert>, onOpen: (ReminderAlert) -> Unit, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var current by remember { mutableStateOf<ReminderAlert?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(alerts, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            alerts.collect { current = it; visible = true }
        }
    }
    LaunchedEffect(current, visible) {
        if (visible) { delay(BALLOON_MILLIS); visible = false }
    }
    val context = LocalContext.current
    val untitled = stringResource(R.string.event_untitled)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
        modifier = modifier.padding(start = 8.dp, end = 8.dp, bottom = 2.dp),
    ) {
        current?.let { alert ->
            NotificationBalloon(
                title = alert.event.title.ifBlank { untitled },
                message = formatOccurrenceTime(context, alert.start, alert.end, alert.event.time is EventTime.AllDay) +
                    if (alert.event.location.isBlank()) "" else " · " + alert.event.location,
                onClick = { visible = false; onOpen(alert) },
                onClose = { visible = false },
                // Calendar is the first of four taskbar buttons.
                tailFraction = 0.12f,
                modifier = Modifier.testTag("reminder_balloon"),
            )
        }
    }
}

private const val BALLOON_MILLIS = 10_000L
