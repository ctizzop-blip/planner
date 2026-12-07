package com.planner.ui.shell

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.planner.R
import com.planner.ui.theme.icons.AeroIcons

enum class TopLevel(val route: String, @StringRes val label: Int, val icon: () -> ImageVector) {
    CALENDAR("calendar", R.string.tab_calendar, { AeroIcons.Calendar }),
    TASKS("tasks", R.string.tab_tasks, { AeroIcons.Tasks }),
    CALCULATOR("calculator", R.string.tab_calculator, { AeroIcons.Calculator }),
    SETTINGS("settings", R.string.tab_settings, { AeroIcons.Settings }),
}

object Routes {
    const val GALLERY = "settings/gallery"
    const val QUADRANT = "tasks/quadrant/{quadrant}?edit={edit}"
    fun quadrant(name: String, editTaskId: Long = -1L) = "tasks/quadrant/$name?edit=$editTaskId"
}
