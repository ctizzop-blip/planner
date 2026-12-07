package com.planner.feature.calendar

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.planner.R
import com.planner.data.settings.SettingsRepository
import com.planner.reminders.ReminderNotifier
import com.planner.reminders.ReminderPermissions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderPermissionViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val notifier: ReminderNotifier,
) : ViewModel() {
    /** Null until settings load, so the dialog never flashes on start. */
    val promptShown: StateFlow<Boolean?> = settings.settings.map { it.notificationPromptShown }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun markPromptShown() = viewModelScope.launch { settings.setNotificationPromptShown(true) }
    fun notificationsAllowed(): Boolean = notifier.canPost()
}

/** Opens Planner's notification settings page. */
fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { openAppDetails(context) }
}

/** Opens the "Alarms & reminders" page (Android 12+). */
fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { openAppDetails(context) }
}

private fun openAppDetails(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/**
 * Asks for what reminders need, once the user actually has a reminder:
 * - Notifications (Android 13+ runtime permission): an Aero explanation dialog first, shown once.
 * - Then, while notifications are off, an info bar linking to the settings page.
 * - If exact alarms are not allowed (Android 12+), an info bar explains reminders may be late and
 *   links to "Alarms & reminders". Reminders still work, just inexactly.
 */
@Composable
fun ReminderPermissionBars(
    hasReminders: Boolean,
    promptShown: Boolean?,
    notificationsAllowed: () -> Boolean,
    onPromptShown: () -> Unit,
) {
    val context = LocalContext.current
    var notificationsOk by remember { mutableStateOf(true) }
    var exactOk by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        notificationsOk = notificationsAllowed()
        exactOk = ReminderPermissions.canScheduleExact(context)
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOk = granted && notificationsAllowed()
    }
    var hideNotifBar by rememberSaveable { mutableStateOf(false) }
    var hideExactBar by rememberSaveable { mutableStateOf(false) }

    if (!hasReminders) return

    if (!notificationsOk && promptShown == false) {
        com.planner.ui.theme.components.AeroDialog(
            title = stringResource(R.string.permission_notifications_title),
            onDismissRequest = onPromptShown,
            buttons = listOf(
                com.planner.ui.theme.components.DialogButton(
                    stringResource(R.string.permission_continue),
                    {
                        onPromptShown()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else openNotificationSettings(context)
                    },
                    isDefault = true,
                ),
                com.planner.ui.theme.components.DialogButton(stringResource(R.string.permission_not_now), onPromptShown),
            ),
        ) {
            Text(stringResource(R.string.permission_notifications_body))
        }
    }

    Column(Modifier.padding(horizontal = 8.dp)) {
        if (!notificationsOk && promptShown == true && !hideNotifBar) {
            com.planner.ui.theme.components.AeroInfoBar(
                message = stringResource(R.string.permission_notifications_off),
                actionLabel = stringResource(R.string.permission_turn_on),
                onAction = { openNotificationSettings(context) },
                onDismiss = { hideNotifBar = true },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (!exactOk && !hideExactBar) {
            com.planner.ui.theme.components.AeroInfoBar(
                message = stringResource(R.string.permission_exact_off),
                actionLabel = stringResource(R.string.permission_allow),
                onAction = { openExactAlarmSettings(context) },
                onDismiss = { hideExactBar = true },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
