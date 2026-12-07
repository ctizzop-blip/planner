package com.planner.feature.settings

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.planner.R
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.GlassTintPreset
import com.planner.ui.theme.AeroTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun taskPaneSwitchesSectionsAndRoutesChanges() {
        val calls = ArrayList<String>()
        val callbacks = SettingsCallbacks(
            setGlassTint = { calls += "tint $it" },
            setShowDeviceCalendars = { calls += "device $it" },
            fixNotifications = { calls += "notifications" },
        )
        compose.setContent {
            AeroTheme(darkTheme = false) {
                SettingsContent(AppSettings(), PermissionStatus(notifications = false, exactAlarms = true, calendarAccess = false), callbacks)
            }
        }
        compose.onNodeWithTag(SettingsTags.section(SettingsSection.APPEARANCE)).assertExists()
        compose.onNodeWithTag(SettingsTags.tint(GlassTintPreset.TEAL)).performScrollTo().performClick()

        compose.onNodeWithTag(SettingsTags.link(SettingsSection.CALENDAR)).performClick()
        compose.onNodeWithTag(SettingsTags.link(SettingsSection.CALENDAR)).assertIsSelected()
        compose.onNodeWithTag(SettingsTags.DEVICE_CALENDARS).performScrollTo().performClick()

        compose.onNodeWithTag(SettingsTags.link(SettingsSection.NOTIFICATIONS)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.settings_status_off)).assertExists()
        compose.onNodeWithText(ctx.getString(R.string.permission_turn_on)).performClick()

        assertEquals(listOf("tint TEAL", "device true", "notifications"), calls)
    }

    @Test fun aboutOpensComponentGallery() {
        var opened = false
        compose.setContent {
            AeroTheme(darkTheme = true) { SettingsContent(AppSettings(), PermissionStatus(), SettingsCallbacks(openGallery = { opened = true })) }
        }
        compose.onNodeWithTag(SettingsTags.link(SettingsSection.ABOUT)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.settings_open_gallery)).performScrollTo().performClick()
        assertEquals(true, opened)
    }
}
