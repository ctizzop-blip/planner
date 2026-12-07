package com.planner.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [TaskEntity::class, EventEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun eventLinkDao(): EventLinkDao
    abstract fun eventDao(): EventDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        const val NAME = "planner.db"
    }
}

/**
 * Every schema change bumps the version and adds a Migration here (never destructive fallback).
 * Exported schemas in app/schemas/ let MigrationTest validate each step.
 */
object Migrations {
    val ALL: Array<Migration> = emptyArray()
}
