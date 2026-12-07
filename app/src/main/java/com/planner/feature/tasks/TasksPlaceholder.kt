package com.planner.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.planner.R
import com.planner.ui.shell.PlaceholderScreen
import com.planner.ui.theme.icons.AeroIcons

@Composable
fun TasksPlaceholder() = PlaceholderScreen(
    title = stringResource(R.string.tab_tasks),
    icon = AeroIcons.Tasks,
    heading = stringResource(R.string.placeholder_heading),
    body = stringResource(R.string.placeholder_tasks),
)
