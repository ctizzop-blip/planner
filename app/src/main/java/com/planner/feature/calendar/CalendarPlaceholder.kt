package com.planner.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.planner.R
import com.planner.ui.shell.PlaceholderScreen
import com.planner.ui.theme.icons.AeroIcons

@Composable
fun CalendarPlaceholder() = PlaceholderScreen(
    title = stringResource(R.string.tab_calendar),
    icon = AeroIcons.Calendar,
    heading = stringResource(R.string.placeholder_heading),
    body = stringResource(R.string.placeholder_calendar),
)
