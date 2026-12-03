package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity
import com.choom.app.core.model.TrackAvailability
import kotlinx.coroutines.flow.Flow

data class TrackWithPrimaryLocation(
    val id: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val durationMs: Long,
    val mimeType: String?,
    val fileSizeBytes: Long,
    val lastModifiedMs: Long,
    val availability: TrackAvailability,
    val isFavorite: Boolean,
    val isUserEdited: Boolean,
    val year: Int?,
    val primaryUri: String?,
    val relativePath: String?,
    val sourceLabel: String?
)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE availability = :availability ORDER BY title COLLATE NOCASE ASC")
    fun observeTracksByAvailability(availability: TrackAvailability = TrackAvailability.AVAILABLE): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT t.id AS id, t.title AS title, t.artist AS artist, t.album AS album,
               t.album_artist AS albumArtist, t.track_number AS trackNumber, t.disc_number AS discNumber,
               t.duration_ms AS durationMs, t.mime_type AS mimeType, t.file_size_bytes AS fileSizeBytes,
               t.last_modified_ms AS lastModifiedMs, t.availability AS availability,
               t.is_favorite AS isFavorite, t.is_user_edited AS isUserEdited, t.year AS year,
               tl.content_uri AS primaryUri, tl.relative_path AS relativePath, s.label AS sourceLabel
        FROM tracks t
        LEFT JOIN track_locations tl ON tl.id = (
            SELECT id FROM track_locations
            WHERE track_id = t.id
            ORDER BY is_primary DESC, last_seen_ms DESC
            LIMIT 1
        )
        LEFT JOIN sources s ON s.id = tl.source_id
        ORDER BY t.title COLLATE NOCASE ASC
        """
    )
    fun observeTracksWithLocation(): Flow<List<TrackWithPrimaryLocation>>

    @Query("SELECT COUNT(*) FROM tracks WHERE availability = :availability")
    fun observeTrackCount(availability: TrackAvailability = TrackAvailability.AVAILABLE): Flow<Int>

    @Query("SELECT * FROM tracks")
    suspend fun getAllTracks(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :trackId")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: TrackLocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocations(locations: List<TrackLocationEntity>)

    @Query("SELECT * FROM track_locations")
    suspend fun getAllLocations(): List<TrackLocationEntity>

    @Query("SELECT * FROM track_locations WHERE track_id = :trackId")
    suspend fun getLocationsForTrack(trackId: String): List<TrackLocationEntity>

    @Query("SELECT * FROM track_locations WHERE source_id = :sourceId")
    suspend fun getLocationsForSource(sourceId: String): List<TrackLocationEntity>

    @Query("SELECT * FROM track_locations WHERE source_id = :sourceId AND content_uri = :contentUri LIMIT 1")
    suspend fun findLocationByUri(sourceId: String, contentUri: String): TrackLocationEntity?

    @Query("SELECT COUNT(*) FROM track_locations WHERE source_id = :sourceId")
    suspend fun countLocationsForSource(sourceId: String): Int

    @Query("DELETE FROM track_locations WHERE source_id = :sourceId AND last_seen_ms < :scanTimestamp")
    suspend fun deleteStaleLocationsForSource(sourceId: String, scanTimestamp: Long)

    @Query("UPDATE tracks SET availability = :availability, updated_at = :updatedAt WHERE id = :trackId")
    suspend fun updateAvailability(trackId: String, availability: TrackAvailability, updatedAt: Long)

    @Query("UPDATE tracks SET is_favorite = :isFavorite, updated_at = :updatedAt WHERE id = :trackId")
    suspend fun updateFavorite(trackId: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE tracks SET is_favorite = 0")
    suspend fun clearAllFavorites()

    @Query(
        """
        UPDATE tracks
        SET title = :title, artist = :artist, album = :album, album_artist = :albumArtist,
            track_number = :trackNumber, disc_number = :discNumber, year = :year,
            is_user_edited = 1, updated_at = :updatedAt
        WHERE id = :trackId
        """
    )
    suspend fun updateUserEditedMetadata(
        trackId: String,
        title: String,
        artist: String?,
        album: String?,
        albumArtist: String?,
        trackNumber: Int?,
        discNumber: Int?,
        year: Int?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tracks
        SET availability = 'MISSING', updated_at = :updatedAt
        WHERE id IN (
            SELECT DISTINCT tl.track_id
            FROM track_locations tl
            WHERE tl.source_id = :sourceId
        )
        AND NOT EXISTS (
            SELECT 1
            FROM track_locations tl2
            INNER JOIN sources s2 ON s2.id = tl2.source_id
            WHERE tl2.track_id = tracks.id
              AND tl2.source_id != :sourceId
              AND s2.availability = 'AVAILABLE'
        )
        """
    )
    suspend fun markTracksMissingForUnavailableSource(sourceId: String, updatedAt: Long)

    @Query(
        """
        UPDATE tracks
        SET availability = 'MISSING', updated_at = :updatedAt
        WHERE availability = 'AVAILABLE'
          AND NOT EXISTS (
              SELECT 1 FROM track_locations tl WHERE tl.track_id = tracks.id
          )
        """
    )
    suspend fun markOrphanedTracksMissing(updatedAt: Long)

    @Transaction
    suspend fun applyScanBatch(
        tracks: List<TrackEntity>,
        locations: List<TrackLocationEntity>,
        sourceId: String,
        scanTimestamp: Long
    ) {
        if (tracks.isNotEmpty()) upsertTracks(tracks)
        if (locations.isNotEmpty()) upsertLocations(locations)
        deleteStaleLocationsForSource(sourceId, scanTimestamp)
        markOrphanedTracksMissing(scanTimestamp)
    }
}
