package com.planner.feature.calculator

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.planner.R
import com.planner.ui.shell.PlaceholderScreen
import com.planner.ui.theme.icons.AeroIcons

@Composable
fun CalculatorPlaceholder() = PlaceholderScreen(
    title = stringResource(R.string.tab_calculator),
    icon = AeroIcons.Calculator,
    heading = stringResource(R.string.placeholder_heading),
    body = stringResource(R.string.placeholder_calculator),
)
