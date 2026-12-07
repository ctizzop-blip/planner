package com.planner.reminders

import javax.inject.Qualifier

/** A process-wide scope for work that must outlive a screen (alarm handling, rescheduling). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
