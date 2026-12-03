package com.choom.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.choom.app.core.database.dao.QueueDao
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.database.entity.QueueSnapshotEntity
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity

@Database(
    entities = [
        TrackEntity::class,
        SourceEntity::class,
        TrackLocationEntity::class,
        QueueSnapshotEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(ChoomTypeConverters::class)
abstract class ChoomDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun sourceDao(): SourceDao
    abstract fun queueDao(): QueueDao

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
    }
}
