package com.planner.feature.settings

import androidx.compose.foundation.horizontalScroll
import com.planner.ui.theme.LocalCompactHeight

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.R
import com.planner.domain.calendar.ReminderTimes
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.GlassTintPreset
import com.planner.domain.settings.ThemeMode
import com.planner.feature.calendar.openExactAlarmSettings
import com.planner.feature.calendar.openNotificationSettings
import com.planner.feature.calendar.reminderLabel
import com.planner.reminders.ReminderPermissions
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroComboBox
import com.planner.ui.theme.components.AeroLink
import com.planner.ui.theme.components.AeroRadioButton
import com.planner.ui.theme.components.FieldLabel
import com.planner.ui.theme.components.GroupBox
import com.planner.ui.theme.glass.GlassBackground
import com.planner.ui.theme.icons.AeroIcons
import java.time.DayOfWeek
import java.time.format.TextStyle

/** Sections of the Control Panel, listed in the left task pane. */
enum class SettingsSection(val label: Int) {
    APPEARANCE(R.string.settings_appearance),
    CALENDAR(R.string.settings_calendar),
    TASKS(R.string.settings_tasks),
    NOTIFICATIONS(R.string.settings_notifications),
    ABOUT(R.string.settings_about),
}

/** Live permission state, refreshed whenever the screen resumes. */
data class PermissionStatus(
    val notifications: Boolean = true,
    val exactAlarms: Boolean = true,
    val calendarAccess: Boolean = false,
)

class SettingsCallbacks(
    val setThemeMode: (ThemeMode) -> Unit = {},
    val setGlassTint: (GlassTintPreset) -> Unit = {},
    val setFirstDayOfWeek: (DayOfWeek) -> Unit = {},
    val setDefaultReminder: (Int) -> Unit = {},
    val setShowCompleted: (Boolean) -> Unit = {},
    /** Turning it on first asks for calendar access. */
    val setShowDeviceCalendars: (Boolean) -> Unit = {},
    val fixNotifications: () -> Unit = {},
    val fixExactAlarms: () -> Unit = {},
    val openGallery: () -> Unit = {},
)

object SettingsTags {
    fun link(s: SettingsSection) = "cp_link_${s.name}"
    fun section(s: SettingsSection) = "cp_section_${s.name}"
    fun tint(t: GlassTintPreset) = "tint_${t.name}"
    const val DEVICE_CALENDARS = "cp_device_calendars"
}

@Composable
fun SettingsScreen(onOpenGallery: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var status by remember { mutableStateOf(PermissionStatus()) }
    fun refresh() {
        status = PermissionStatus(
            notifications = viewModel.notificationsAllowed(),
            exactAlarms = ReminderPermissions.canScheduleExact(context),
            calendarAccess = viewModel.calendarAccessGranted(),
        )
    }
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }
    var calendarDenied by rememberSaveable { mutableStateOf(false) }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refresh()
        calendarDenied = !granted
        if (granted) viewModel.setShowDeviceCalendars(true)
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refresh()
        // Android stops showing the prompt after repeated denials; send the user to settings instead.
        if (!granted) openNotificationSettings(context)
    }
    val callbacks = remember(viewModel) {
        SettingsCallbacks(
            setThemeMode = { viewModel.setThemeMode(it) },
            setGlassTint = { viewModel.setGlassTint(it) },
            setFirstDayOfWeek = { viewModel.setFirstDayOfWeek(it) },
            setDefaultReminder = { viewModel.setDefaultReminder(it) },
            setShowCompleted = { viewModel.setShowCompleted(it) },
            setShowDeviceCalendars = { on ->
                when {
                    !on -> viewModel.setShowDeviceCalendars(false)
                    viewModel.calendarAccessGranted() -> viewModel.setShowDeviceCalendars(true)
                    else -> calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                }
            },
            fixNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else openNotificationSettings(context)
            },
            fixExactAlarms = { openExactAlarmSettings(context) },
            openGallery = onOpenGallery,
        )
    }
    SettingsContent(settings, status, callbacks, calendarDenied = calendarDenied && !status.calendarAccess)
}

/** Win7 Control Panel: light-blue task pane of links on the left, white page with blue headings on the right. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    settings: AppSettings,
    status: PermissionStatus,
    callbacks: SettingsCallbacks,
    calendarDenied: Boolean = false,
) {
    var section by rememberSaveable { mutableStateOf(SettingsSection.APPEARANCE) }
    ScreenWindow(title = stringResource(R.string.tab_settings), icon = AeroIcons.Settings) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val pane = @Composable { modifier: Modifier -> TaskPane(section, { section = it }, wide, callbacks, modifier) }
            val page = @Composable { modifier: Modifier ->
                Column(
                    modifier
                        .background(AeroTheme.colors.contentPane)
                        .verticalScroll(rememberScrollState())
                        .padding(if (LocalCompactHeight.current) 12.dp else 16.dp)
                        .testTag(SettingsTags.section(section)),
                ) {
                    when (section) {
                        SettingsSection.APPEARANCE -> AppearancePage(settings, callbacks)
                        SettingsSection.CALENDAR -> CalendarPage(settings, status, callbacks, calendarDenied)
                        SettingsSection.TASKS -> TasksPage(settings, callbacks)
                        SettingsSection.NOTIFICATIONS -> NotificationsPage(status, callbacks)
                        SettingsSection.ABOUT -> AboutPage(callbacks)
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    pane(Modifier.width(240.dp).fillMaxHeight())
                    page(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    pane(Modifier.fillMaxWidth())
                    page(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskPane(
    selected: SettingsSection,
    onSelect: (SettingsSection) -> Unit,
    vertical: Boolean,
    callbacks: SettingsCallbacks,
    modifier: Modifier,
) {
    val colors = AeroTheme.colors
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(colors.panelPaneTop, colors.panelPaneBottom)))
            .drawBehind {
                val px = density
                if (vertical) drawLine(colors.panelPaneBorder, Offset(size.width - px / 2, 0f), Offset(size.width - px / 2, size.height), px)
                else drawLine(colors.panelPaneBorder, Offset(0f, size.height - px / 2), Offset(size.width, size.height - px / 2), px)
            }
            .padding(horizontal = 12.dp, vertical = if (LocalCompactHeight.current && !vertical) 4.dp else 10.dp),
    ) {
        val links = @Composable {
            SettingsSection.entries.forEach { s -> PaneLink(stringResource(s.label), s == selected, Modifier.testTag(SettingsTags.link(s))) { onSelect(s) } }
        }
        if (vertical) {
            Text(stringResource(R.string.settings_pane_title), style = AeroTheme.typography.bodyStrong, color = colors.heading, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            links()
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.settings_see_also), style = AeroTheme.typography.small, color = colors.textSecondary, modifier = Modifier.semantics { heading() })
            PaneLink(stringResource(R.string.settings_system_notifications), false) { callbacks.fixNotifications() }
        } else if (LocalCompactHeight.current) {
            // Short window: one scrolling line of links keeps the options page tall.
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { links() }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) { links() }
        }
    }
}

@Composable
private fun PaneLink(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = AeroTheme.colors
    Text(
        text,
        color = colors.link,
        style = AeroTheme.typography.body.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
        modifier = modifier
            .clip(AeroShapes.Control)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 40.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp),
    )
}

@Composable
private fun PageTitle(text: String) {
    Text(text, style = AeroTheme.typography.heading, modifier = Modifier.padding(bottom = 12.dp).semantics { heading() })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearancePage(settings: AppSettings, callbacks: SettingsCallbacks) {
    PageTitle(stringResource(R.string.settings_appearance_title))
    GroupBox(stringResource(R.string.settings_theme)) {
        ThemeMode.entries.forEach { mode ->
            AeroRadioButton(settings.themeMode == mode, { callbacks.setThemeMode(mode) }, stringResource(mode.labelRes()))
        }
    }
    Spacer(Modifier.height(20.dp))
    GroupBox(stringResource(R.string.settings_glass_tint)) {
        Text(stringResource(R.string.settings_glass_tint_hint), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassTintPreset.entries.forEach { t ->
                TintTile(t, settings.glassTint == t) { callbacks.setGlassTint(t) }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Live preview of a glass title bar in the chosen color.
        Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(6.dp))) {
            GlassBackground(tint = AeroTheme.colors.glassTint, modifier = Modifier.matchParentSize())
            Text(
                stringResource(R.string.settings_preview),
                style = AeroTheme.typography.windowTitle,
                color = AeroTheme.colors.titleText,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun TintTile(tint: GlassTintPreset, selected: Boolean, onClick: () -> Unit) {
    val colors = AeroTheme.colors
    val name = stringResource(tint.labelRes())
    Column(
        Modifier
            .clip(AeroShapes.Control)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = name
                this.selected = selected
            }
            .testTag(SettingsTags.tint(tint))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .drawBehind {
                    val r = CornerRadius(6.dp.toPx())
                    val c = Color(tint.argb)
                    if (selected) {
                        drawRoundRect(colors.focusGlow.copy(alpha = 0.6f), cornerRadius = r, style = Stroke(6.dp.toPx()))
                    }
                    drawRoundRect(c, cornerRadius = r)
                    // Gloss on the top half, like Win7's color tiles.
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.15f)), endY = size.height / 2),
                        size = size.copy(height = size.height / 2),
                        cornerRadius = r,
                    )
                    drawRoundRect(Color.Black.copy(alpha = 0.35f), cornerRadius = r, style = Stroke(density))
                    if (selected) drawRoundRect(colors.accent, cornerRadius = r, style = Stroke(2.dp.toPx()))
                },
        )
        Spacer(Modifier.height(4.dp))
        Text(name, style = AeroTheme.typography.small)
    }
}

@Composable
private fun CalendarPage(settings: AppSettings, status: PermissionStatus, callbacks: SettingsCallbacks, calendarDenied: Boolean) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    PageTitle(stringResource(R.string.settings_calendar_title))
    GroupBox(stringResource(R.string.settings_week)) {
        FieldLabel(stringResource(R.string.settings_first_day))
        AeroComboBox(
            items = DayOfWeek.entries,
            selected = settings.firstDayOfWeek,
            onSelect = callbacks.setFirstDayOfWeek,
            itemLabel = { it.getDisplayName(TextStyle.FULL_STANDALONE, locale) },
            contentDescription = stringResource(R.string.settings_first_day),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(20.dp))
    GroupBox(stringResource(R.string.settings_reminders)) {
        FieldLabel(stringResource(R.string.settings_default_reminder))
        val choices = listOf(-1) + ReminderTimes.PRESETS
        val none = stringResource(R.string.reminder_none)
        AeroComboBox(
            items = (choices + settings.defaultReminderMinutes).distinct(),
            selected = settings.defaultReminderMinutes,
            onSelect = callbacks.setDefaultReminder,
            itemLabel = { if (it < 0) none else reminderLabel(context, it) },
            contentDescription = stringResource(R.string.settings_default_reminder),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.settings_default_reminder_hint), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
    }
    Spacer(Modifier.height(20.dp))
    GroupBox(stringResource(R.string.settings_device_calendars)) {
        AeroCheckbox(
            checked = settings.showDeviceCalendars && status.calendarAccess,
            onCheckedChange = callbacks.setShowDeviceCalendars,
            label = stringResource(R.string.settings_show_device_calendars),
            modifier = Modifier.testTag(SettingsTags.DEVICE_CALENDARS),
        )
        Text(stringResource(R.string.settings_device_calendars_hint), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary)
        if (calendarDenied) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.settings_calendar_denied), style = AeroTheme.typography.small)
            AeroLink(stringResource(R.string.settings_open_app_settings), { openAppSettings(context) })
        }
    }
}

@Composable
private fun TasksPage(settings: AppSettings, callbacks: SettingsCallbacks) {
    PageTitle(stringResource(R.string.settings_tasks_title))
    GroupBox(stringResource(R.string.settings_task_lists)) {
        AeroCheckbox(settings.showCompletedTasks, callbacks.setShowCompleted, label = stringResource(R.string.task_show_completed))
        Text(stringResource(R.string.settings_show_completed_hint), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary)
    }
}

@Composable
private fun NotificationsPage(status: PermissionStatus, callbacks: SettingsCallbacks) {
    PageTitle(stringResource(R.string.settings_notifications_title))
    GroupBox(stringResource(R.string.settings_permission_status)) {
        StatusRow(
            label = stringResource(R.string.settings_status_notifications),
            ok = status.notifications,
            okText = stringResource(R.string.settings_status_on),
            badText = stringResource(R.string.settings_status_off),
            action = stringResource(if (status.notifications) R.string.settings_change else R.string.permission_turn_on),
            onAction = callbacks.fixNotifications,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            StatusRow(
                label = stringResource(R.string.settings_status_exact),
                ok = status.exactAlarms,
                okText = stringResource(R.string.settings_status_allowed),
                badText = stringResource(R.string.settings_status_not_allowed),
                action = stringResource(if (status.exactAlarms) R.string.settings_change else R.string.permission_allow),
                onAction = callbacks.fixExactAlarms,
            )
        }
        Text(stringResource(R.string.settings_notifications_hint), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, okText: String, badText: String, action: String, onAction: () -> Unit) {
    val colors = AeroTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(50))
                .background(if (ok) Color(0xFF3FA34D) else Color(0xFFD9342B)),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(label)
            Text(if (ok) okText else badText, style = AeroTheme.typography.small, color = colors.textSecondary)
        }
        AeroLink(action, onAction)
    }
}

@Composable
private fun AboutPage(callbacks: SettingsCallbacks) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    PageTitle(stringResource(R.string.settings_about_title))
    GroupBox(stringResource(R.string.app_name)) {
        Text(stringResource(R.string.settings_version, version))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.settings_about_body), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.settings_font_license), style = AeroTheme.typography.small, color = AeroTheme.colors.textSecondary)
    }
    Spacer(Modifier.height(20.dp))
    GroupBox(stringResource(R.string.settings_developer)) {
        AeroLink(stringResource(R.string.settings_open_gallery), callbacks.openGallery)
    }
}

private fun openAppSettings(context: android.content.Context) {
    context.startActivity(
        android.content.Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null),
        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

fun ThemeMode.labelRes() = when (this) {
    ThemeMode.AERO -> R.string.theme_aero
    ThemeMode.BASIC_DARK -> R.string.theme_basic_dark
    ThemeMode.SYSTEM -> R.string.theme_system
}

fun GlassTintPreset.labelRes() = when (this) {
    GlassTintPreset.SKY -> R.string.tint_sky
    GlassTintPreset.TEAL -> R.string.tint_teal
    GlassTintPreset.VIOLET -> R.string.tint_violet
    GlassTintPreset.ROSE -> R.string.tint_rose
    GlassTintPreset.LEAF -> R.string.tint_leaf
    GlassTintPreset.GRAPHITE -> R.string.tint_graphite
}
