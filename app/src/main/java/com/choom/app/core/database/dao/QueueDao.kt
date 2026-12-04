package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.choom.app.core.database.entity.NamedQueueEntity
import com.choom.app.core.database.entity.QueueSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_snapshot WHERE id = :id LIMIT 1")
    suspend fun getSnapshot(id: String = QueueSnapshotEntity.ACTIVE_SNAPSHOT_ID): QueueSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: QueueSnapshotEntity)

    @Query("DELETE FROM queue_snapshot")
    suspend fun clearSnapshot()

    @Query("SELECT * FROM named_queues ORDER BY created_at ASC, name ASC")
    fun observeAllQueues(): Flow<List<NamedQueueEntity>>

    @Query("SELECT * FROM named_queues ORDER BY created_at ASC, name ASC")
    suspend fun getAllQueues(): List<NamedQueueEntity>

    @Query("SELECT * FROM named_queues WHERE id = :id LIMIT 1")
    suspend fun getQueue(id: String): NamedQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQueue(queue: NamedQueueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQueues(queues: List<NamedQueueEntity>)

    @Query("DELETE FROM named_queues WHERE id = :id")
    suspend fun deleteQueue(id: String)
}
