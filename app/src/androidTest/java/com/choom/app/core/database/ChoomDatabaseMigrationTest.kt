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
    fun createV1AndMigrateToV4PreservesTracksAndCreatesPersonalOrgTables() {
        helper.createDatabase("choom-migration-test.db", 1).use { db ->
            db.execSQL(
                """
                INSERT INTO tracks (
                    id, title, artist, album, album_artist, track_number, disc_number,
                    duration_ms, mime_type, file_size_bytes, last_modified_ms,
                    content_fingerprint, availability, created_at, updated_at
                ) VALUES (
                    'trk-v1', 'Legacy Signal', 'Analog Youth', 'Echoes', NULL, 1, 1,
                    220000, 'audio/flac', 12000000, 1700000000,
                    NULL, 'AVAILABLE', 1700000000, 1700000000
                )
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(
            "choom-migration-test.db",
            5,
            true,
            ChoomDatabase.MIGRATION_1_2,
            ChoomDatabase.MIGRATION_2_3,
            ChoomDatabase.MIGRATION_3_4,
            ChoomDatabase.MIGRATION_4_5
        ).use { migratedDb ->
            migratedDb.query("SELECT id, title, is_user_edited, is_favorite FROM tracks WHERE id = 'trk-v1'").use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getString(1) == "Legacy Signal")
                assert(cursor.getInt(2) == 0)
                assert(cursor.getInt(3) == 0)
            }
            migratedDb.query("SELECT COUNT(*) FROM queue_snapshot").close()
            migratedDb.query("SELECT COUNT(*) FROM named_queues").close()
            migratedDb.query("SELECT COUNT(*) FROM playlists").close()
            migratedDb.query("SELECT COUNT(*) FROM playlist_tracks").close()
            migratedDb.query("SELECT COUNT(*) FROM play_events").close()
            migratedDb.query("SELECT COUNT(*) FROM lyrics").close()
        }
    }
}
