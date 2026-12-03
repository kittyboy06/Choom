package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.choom.app.core.database.entity.QueueSnapshotEntity

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_snapshot WHERE id = :id LIMIT 1")
    suspend fun getSnapshot(id: String = QueueSnapshotEntity.ACTIVE_SNAPSHOT_ID): QueueSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: QueueSnapshotEntity)

    @Query("DELETE FROM queue_snapshot")
    suspend fun clearSnapshot()
}
