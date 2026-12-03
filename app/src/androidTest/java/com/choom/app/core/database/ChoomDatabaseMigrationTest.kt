package com.choom.app.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChoomDatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ChoomDatabase::class.java
    )

    @Test
    fun createV1DatabaseSchema() {
        helper.createDatabase("choom-migration-test.db", 1).use { db ->
            db.query("SELECT COUNT(*) FROM tracks").close()
            db.query("SELECT COUNT(*) FROM sources").close()
            db.query("SELECT COUNT(*) FROM track_locations").close()
        }
    }
}
