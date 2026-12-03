package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity
import com.choom.app.core.model.TrackAvailability
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE availability = :availability ORDER BY title COLLATE NOCASE ASC")
    fun observeTracksByAvailability(availability: TrackAvailability = TrackAvailability.AVAILABLE): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks WHERE availability = :availability")
    fun observeTrackCount(availability: TrackAvailability = TrackAvailability.AVAILABLE): Flow<Int>

    @Query("SELECT * FROM tracks WHERE id = :trackId")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: TrackLocationEntity)

    @Query("SELECT * FROM track_locations WHERE track_id = :trackId")
    suspend fun getLocationsForTrack(trackId: String): List<TrackLocationEntity>

    @Query("SELECT * FROM track_locations WHERE source_id = :sourceId AND content_uri = :contentUri LIMIT 1")
    suspend fun findLocationByUri(sourceId: String, contentUri: String): TrackLocationEntity?

    @Query("UPDATE tracks SET availability = :availability, updated_at = :updatedAt WHERE id = :trackId")
    suspend fun updateAvailability(trackId: String, availability: TrackAvailability, updatedAt: Long)
}
