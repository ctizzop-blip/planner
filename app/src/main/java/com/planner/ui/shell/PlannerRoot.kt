package com.planner.ui.shell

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
import com.planner.feature.calendar.CalendarPlaceholder
import com.planner.feature.settings.ComponentGalleryScreen
import com.planner.feature.settings.SettingsScreen
import com.planner.feature.tasks.MatrixScreen
import com.planner.feature.tasks.QuadrantListScreen
import com.planner.feature.tasks.TasksViewModel
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.anim.AeroTransitions
import com.planner.ui.theme.components.AeroTaskbar
import com.planner.ui.theme.components.TaskbarButton
import com.planner.ui.theme.glass.DesktopBackground

@Composable
fun PlannerRoot(settings: AppSettings) {
    val dark = when (settings.themeMode) {
        ThemeMode.AERO -> false
        ThemeMode.BASIC_DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    AeroTheme(darkTheme = dark, tintHue = Color(settings.glassTint.argb)) {
        DesktopBackground(Modifier.fillMaxSize()) {
            val nav = rememberNavController()
            Column(Modifier.fillMaxSize()) {
                PlannerNavHost(
                    nav,
                    Modifier
                        .weight(1f)
                        .windowInsetsPadding(
                            WindowInsets.statusBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                        ),
                )
                PlannerTaskbar(nav)
            }
        }
    }
}

@Composable
private fun PlannerNavHost(nav: NavHostController, modifier: Modifier) {
    NavHost(
        navController = nav,
        startDestination = TopLevel.CALENDAR.route,
        modifier = modifier,
        enterTransition = { AeroTransitions.windowEnter },
        exitTransition = { AeroTransitions.windowExit },
        popEnterTransition = { AeroTransitions.windowEnter },
        popExitTransition = { AeroTransitions.windowExit },
    ) {
        composable(TopLevel.CALENDAR.route) { CalendarPlaceholder() }
        composable(TopLevel.TASKS.route) {
            MatrixScreen(onOpenQuadrant = { q -> nav.navigate(Routes.quadrant(q.name)) })
        }
        composable(
            Routes.QUADRANT,
            arguments = listOf(navArgument(TasksViewModel.QUADRANT_ARG) { type = NavType.StringType }),
        ) { QuadrantListScreen(onClose = { nav.popBackStack() }) }
        composable(TopLevel.CALCULATOR.route) { CalculatorScreen() }
        composable(TopLevel.SETTINGS.route) { SettingsScreen(onOpenGallery = { nav.navigate(Routes.GALLERY) }) }
        composable(Routes.GALLERY) { ComponentGalleryScreen(onClose = { nav.popBackStack() }) }
    }
}

@Composable
private fun PlannerTaskbar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    AeroTaskbar {
        TopLevel.entries.forEach { tab ->
            val selected = destination?.hierarchy?.any { it.route == tab.route } == true ||
                destination?.route?.startsWith(tab.route + "/") == true
            TaskbarButton(
                icon = tab.icon(),
                label = stringResource(tab.label),
                selected = selected,
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}

