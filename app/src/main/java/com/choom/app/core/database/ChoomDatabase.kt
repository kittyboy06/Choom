package com.choom.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.choom.app.core.database.dao.LyricsDao
import com.choom.app.core.database.dao.PlayEventDao
import com.choom.app.core.database.dao.PlaylistDao
import com.choom.app.core.database.dao.QueueDao
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.database.entity.LyricsEntity
import com.choom.app.core.database.entity.NamedQueueEntity
import com.choom.app.core.database.entity.PlayEventEntity
import com.choom.app.core.database.entity.PlaylistEntity
import com.choom.app.core.database.entity.PlaylistTrackEntity
import com.choom.app.core.database.entity.QueueSnapshotEntity
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity

@Database(
    entities = [
        TrackEntity::class,
        SourceEntity::class,
        TrackLocationEntity::class,
        QueueSnapshotEntity::class,
        NamedQueueEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlayEventEntity::class,
        LyricsEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(ChoomTypeConverters::class)
abstract class ChoomDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun sourceDao(): SourceDao
    abstract fun queueDao(): QueueDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playEventDao(): PlayEventDao
    abstract fun lyricsDao(): LyricsDao

    companion object {
        const val DATABASE_NAME = "choom.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN is_user_edited INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN year INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `queue_snapshot` (
                        `id` TEXT NOT NULL,
                        `track_ids_serialized` TEXT NOT NULL,
                        `current_index` INTEGER NOT NULL,
                        `position_ms` INTEGER NOT NULL,
                        `shuffle_enabled` INTEGER NOT NULL,
                        `repeat_mode` TEXT NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlists` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlist_tracks` (
                        `id` TEXT NOT NULL,
                        `playlist_id` TEXT NOT NULL,
                        `track_id` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `added_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`playlist_id`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_playlist_id_position` ON `playlist_tracks` (`playlist_id`, `position`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_track_id` ON `playlist_tracks` (`track_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `play_events` (
                        `id` TEXT NOT NULL,
                        `track_id` TEXT NOT NULL,
                        `started_at` INTEGER NOT NULL,
                        `ended_at` INTEGER NOT NULL,
                        `listened_ms` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `source_context` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_events_track_id` ON `play_events` (`track_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_events_ended_at` ON `play_events` (`ended_at`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lyrics` (
                        `track_id` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `raw_content` TEXT NOT NULL,
                        `content_hash` TEXT NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`track_id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `named_queues` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `track_ids_serialized` TEXT NOT NULL,
                        `current_index` INTEGER NOT NULL,
                        `is_active` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `named_queues` (
                        `id`, `name`, `track_ids_serialized`, `current_index`, `is_active`, `created_at`, `updated_at`
                    )
                    SELECT 'queue-a', 'A', track_ids_serialized, current_index, 1, updated_at, updated_at
                    FROM `queue_snapshot` WHERE id = 'active' LIMIT 1
                    """.trimIndent()
                )
            }
        }
    }
}
