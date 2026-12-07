package com.planner

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AppShellTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun str(id: Int) = compose.activity.getString(id)

    @Before fun setUp() = hilt.inject()

    @Test
    fun taskbarSwitchesBetweenWindows() {
        compose.onNodeWithContentDescription(str(R.string.tab_calendar)).assertIsSelected()
        compose.onNodeWithTag("new_event").assertExists()
        compose.onNodeWithContentDescription(str(R.string.tab_tasks)).performClick()
        compose.onNodeWithContentDescription(str(R.string.tab_tasks)).assertIsSelected()
        compose.onNodeWithTag("new_task").assertExists()
        compose.onNodeWithContentDescription(str(R.string.tab_settings)).performClick()
        compose.onNodeWithTag("cp_link_ABOUT").performClick()
        compose.onNodeWithText(str(R.string.settings_open_gallery)).performScrollTo().performClick()
        compose.onNodeWithText(str(R.string.gallery_title)).assertExists()
    }
}
