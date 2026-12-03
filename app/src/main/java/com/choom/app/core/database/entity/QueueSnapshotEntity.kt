package com.choom.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "queue_snapshot")
data class QueueSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = ACTIVE_SNAPSHOT_ID,
    @ColumnInfo(name = "track_ids_serialized")
    val trackIdsSerialized: String,
    @ColumnInfo(name = "current_index")
    val currentIndex: Int,
    @ColumnInfo(name = "position_ms")
    val positionMs: Long,
    @ColumnInfo(name = "shuffle_enabled")
    val shuffleEnabled: Boolean,
    @ColumnInfo(name = "repeat_mode")
    val repeatMode: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
) {
    companion object {
        const val ACTIVE_SNAPSHOT_ID = "active"
    }
}
