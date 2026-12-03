package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.model.SourceAvailability
import kotlinx.coroutines.flow.Flow

data class SourceWithCount(
    val id: String,
    val type: com.choom.app.core.model.SourceType,
    val label: String,
    val treeUri: String?,
    val volumeId: String?,
    val isEnabled: Boolean,
    val availability: SourceAvailability,
    val lastScanMs: Long?,
    val trackCount: Int
)

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY label COLLATE NOCASE ASC")
    fun observeAllSources(): Flow<List<SourceEntity>>

    @Query(
        """
        SELECT s.id, s.type, s.label, s.tree_uri AS treeUri, s.volume_id AS volumeId,
               s.is_enabled AS isEnabled, s.availability, s.last_scan_ms AS lastScanMs,
               COUNT(DISTINCT tl.track_id) AS trackCount
        FROM sources s
        LEFT JOIN track_locations tl ON tl.source_id = s.id
        GROUP BY s.id
        ORDER BY s.type ASC, s.label COLLATE NOCASE ASC
        """
    )
    fun observeSourcesWithCounts(): Flow<List<SourceWithCount>>

    @Query("SELECT * FROM sources")
    suspend fun getAllSources(): List<SourceEntity>

    @Query("SELECT * FROM sources WHERE id = :sourceId")
    suspend fun getSourceById(sourceId: String): SourceEntity?

    @Query("SELECT * FROM sources WHERE tree_uri = :treeUri LIMIT 1")
    suspend fun getSourceByTreeUri(treeUri: String): SourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSource(source: SourceEntity)

    @Query("UPDATE sources SET availability = :availability WHERE id = :sourceId")
    suspend fun updateAvailability(sourceId: String, availability: SourceAvailability)

    @Query("UPDATE sources SET availability = :availability, last_scan_ms = :lastScanMs WHERE id = :sourceId")
    suspend fun updateScanOutcome(sourceId: String, availability: SourceAvailability, lastScanMs: Long)

    @Query("DELETE FROM sources WHERE id = :sourceId")
    suspend fun deleteSource(sourceId: String)
}
