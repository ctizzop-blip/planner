package com.planner.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Verifies the exported schemas open and every registered migration runs. Extend as versions are added. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test.db"

    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PlannerDatabase::class.java,
    )

    @Test fun version1OpensAndMigratesToLatest() {
        helper.createDatabase(dbName, 1).close()
        Room.databaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, PlannerDatabase::class.java, dbName)
            .addMigrations(*Migrations.ALL)
            .build()
            .apply { openHelper.writableDatabase.close() }
    }
}
