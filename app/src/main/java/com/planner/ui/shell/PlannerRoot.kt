package com.planner.ui.shell

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.systemBars
import com.planner.ui.theme.CompactLayout
import com.planner.ui.theme.LocalCompactHeight
import com.planner.ui.theme.components.AeroSideTaskbar
import androidx.compose.runtime.movableContentOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.ThemeMode
import com.planner.feature.calculator.CalculatorScreen
import com.planner.feature.calendar.CalendarRoutes
import com.planner.feature.calendar.CalendarScreen
import com.planner.feature.calendar.DayScreen
import com.planner.feature.calendar.EventEditorScreen
import com.planner.reminders.ReminderAlert
import android.app.ActivityManager
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.planner.ui.theme.glass.LocalLowRamDevice
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.navigation.navDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import com.planner.feature.settings.ComponentGalleryScreen
import com.planner.feature.settings.SettingsScreen
import com.planner.feature.tasks.MatrixScreen
import com.planner.feature.tasks.QuadrantListScreen
import com.planner.feature.tasks.TasksViewModel
import com.planner.feature.tasks.TaskNavigation
import com.planner.domain.tasks.Task
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.anim.AeroTransitions
import com.planner.ui.theme.components.AeroTaskbar
import com.planner.ui.theme.components.TaskbarButton
import com.planner.ui.theme.glass.DesktopBackground

@Composable
fun PlannerRoot(
    settings: AppSettings,
    alerts: Flow<ReminderAlert> = emptyFlow(),
    pendingIntent: Intent? = null,
    onIntentHandled: () -> Unit = {},
) {
    val dark = when (settings.themeMode) {
        ThemeMode.AERO -> false
        ThemeMode.BASIC_DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val lowRam = remember { context.getSystemService(ActivityManager::class.java).isLowRamDevice }
    AeroTheme(darkTheme = dark, tintHue = Color(settings.glassTint.argb)) {
        CompositionLocalProvider(LocalLowRamDevice provides lowRam) {
            DesktopBackground(Modifier.fillMaxSize()) {
                val nav = rememberNavController()
                LaunchedEffect(pendingIntent) {
                    if (pendingIntent != null) {
                        nav.handleDeepLink(pendingIntent)
                        onIntentHandled()
                    }
                }
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val compact = CompactLayout.isCompact(maxWidth.value, maxHeight.value)
                    // Movable so screens keep their state when the taskbar switches sides (e.g. on rotation).
                    val main = remember(nav) {
                        movableContentOf { modifier: Modifier ->
                            Box(modifier) {
                                PlannerNavHost(nav, Modifier.fillMaxSize())
                                ReminderBalloonHost(
                                    alerts = alerts,
                                    onOpen = { nav.navigate(CalendarRoutes.day(it.start.toLocalDate(), it.event.id)) },
                                    modifier = Modifier.align(Alignment.BottomStart),
                                )
                            }
                        }
                    }
                    CompositionLocalProvider(LocalCompactHeight provides compact) {
                        if (compact) {
                            // Square or landscape: dock the taskbar on the left so content keeps the height.
                            Row(Modifier.fillMaxSize()) {
                                PlannerTaskbar(nav, side = true)
                                main(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .windowInsetsPadding(
                                            WindowInsets.systemBars.union(WindowInsets.displayCutout)
                                                .only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
                                        ),
                                )
                            }
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                main(
                                    Modifier
                                        .weight(1f)
                                        .windowInsetsPadding(
                                            WindowInsets.statusBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                                        ),
                                )
                                PlannerTaskbar(nav, side = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerNavHost(nav: NavHostController, modifier: Modifier) {
    // Link badges: an event's task opens in its quadrant's list with the editor; a task's event opens in the event editor.
    val openTask: (Task) -> Unit = { nav.navigate(Routes.quadrant(it.quadrant.name, it.id)) }
    val taskNav = TaskNavigation(
        openQuadrant = { q -> nav.navigate(Routes.quadrant(q.name)) },
        newEventFromTask = { nav.navigate(CalendarRoutes.newEventForTask(it.id)) },
        openEvent = { nav.navigate(CalendarRoutes.event(it)) },
    )
    NavHost(
        navController = nav,
        startDestination = TopLevel.CALENDAR.route,
        modifier = modifier,
        enterTransition = { AeroTransitions.windowEnter },
        exitTransition = { AeroTransitions.windowExit },
        popEnterTransition = { AeroTransitions.windowEnter },
        popExitTransition = { AeroTransitions.windowExit },
    ) {
        composable(TopLevel.CALENDAR.route) {
            CalendarScreen(
                onOpenDay = { nav.navigate(CalendarRoutes.day(it)) },
                onNewEvent = { nav.navigate(CalendarRoutes.newEvent(it)) },
                onOpenEvent = { nav.navigate(CalendarRoutes.event(it)) },
                onOpenTask = openTask,
            )
        }
        composable(
            CalendarRoutes.DAY,
            arguments = listOf(
                navArgument(CalendarRoutes.DATE_ARG) { type = NavType.StringType },
                navArgument(CalendarRoutes.HIGHLIGHT_ARG) { type = NavType.LongType; defaultValue = -1L },
            ),
            deepLinks = listOf(navDeepLink { uriPattern = CalendarRoutes.DAY_DEEP_LINK }),
        ) {
            DayScreen(
                onClose = { if (!nav.popBackStack()) nav.navigate(TopLevel.CALENDAR.route) },
                onNewEvent = { date, hour -> nav.navigate(CalendarRoutes.newEvent(date, hour)) },
                onOpenEvent = { nav.navigate(CalendarRoutes.event(it)) },
            )
        }
        composable(
            CalendarRoutes.EVENT,
            arguments = listOf(
                navArgument(CalendarRoutes.EVENT_ARG) { type = NavType.LongType },
                navArgument(CalendarRoutes.DATE_ARG) { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument(CalendarRoutes.HOUR_ARG) { type = NavType.IntType; defaultValue = -1 },
                navArgument(CalendarRoutes.TASK_ARG) { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { EventEditorScreen(onClose = { nav.popBackStack() }, onOpenTask = openTask) }
        composable(TopLevel.TASKS.route) { MatrixScreen(taskNav) }
        composable(
            Routes.QUADRANT,
            arguments = listOf(
                navArgument(TasksViewModel.QUADRANT_ARG) { type = NavType.StringType },
                navArgument(TasksViewModel.EDIT_ARG) { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { QuadrantListScreen(onClose = { nav.popBackStack() }, nav = taskNav) }
        composable(TopLevel.CALCULATOR.route) { CalculatorScreen() }
        composable(TopLevel.SETTINGS.route) { SettingsScreen(onOpenGallery = { nav.navigate(Routes.GALLERY) }) }
        composable(Routes.GALLERY) { ComponentGalleryScreen(onClose = { nav.popBackStack() }) }
    }
}

@Composable
private fun PlannerTaskbar(nav: NavHostController, side: Boolean) {
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val tabs = TopLevel.entries.map { tab ->
        val selected = destination?.hierarchy?.any { it.route == tab.route } == true ||
            destination?.route?.startsWith(tab.route + "/") == true
        Triple(tab, selected) {
            nav.navigate(tab.route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    if (side) {
        AeroSideTaskbar { tabs.forEach { (tab, selected, go) -> TaskbarButton(tab.icon(), stringResource(tab.label), selected, go) } }
    } else {
        AeroTaskbar { tabs.forEach { (tab, selected, go) -> TaskbarButton(tab.icon(), stringResource(tab.label), selected, go) } }
    }
}

