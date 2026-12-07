package com.planner.domain.settings

import java.time.DayOfWeek

enum class ThemeMode { AERO, BASIC_DARK, SYSTEM }

/** Preset glass tints, stored by name so the order can change safely. */
enum class GlassTintPreset(val argb: Long) {
    SKY(0xFF6FA8DC),
    TEAL(0xFF4FB3B0),
    VIOLET(0xFF9A86D0),
    ROSE(0xFFD98AA6),
    LEAF(0xFF7DBE6A),
    GRAPHITE(0xFF8A9199),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val glassTint: GlassTintPreset = GlassTintPreset.SKY,
    val defaultReminderMinutes: Int = 15,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val showCompletedTasks: Boolean = true,
    val showDeviceCalendars: Boolean = false,
    /** The notification explanation dialog was shown once (it is not repeated). */
    val notificationPromptShown: Boolean = false,
)
