package com.choom.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity

@Database(
    entities = [
        TrackEntity::class,
        SourceEntity::class,
        TrackLocationEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(ChoomTypeConverters::class)
abstract class ChoomDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun sourceDao(): SourceDao

    companion object {
        const val DATABASE_NAME = "choom.db"
    }
}
