package com.choom.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.choom.app.core.database.entity.LyricsEntity
import com.choom.app.core.database.entity.PlayEventEntity
import com.choom.app.core.database.entity.PlaylistEntity
import com.choom.app.core.database.entity.PlaylistTrackEntity
import kotlinx.coroutines.flow.Flow

data class PlaylistTrackItem(
    val entryId: String,
    val playlistId: String,
    val trackId: String,
    val position: Int
)

data class TrackPlayStats(
    val trackId: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val lastPlayedAt: Long
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updated_at DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT id AS entryId, playlist_id AS playlistId, track_id AS trackId, position FROM playlist_tracks ORDER BY playlist_id, position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackItem>>

    @Query("SELECT * FROM playlist_tracks WHERE playlist_id = :playlistId ORDER BY position ASC")
    suspend fun getTracksForPlaylist(playlistId: String): List<PlaylistTrackEntity>

    @Query("SELECT * FROM playlists ORDER BY updated_at DESC")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlist_id, position ASC")
    suspend fun getAllPlaylistTracks(): List<PlaylistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylists(playlists: List<PlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(entry: PlaylistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(entries: List<PlaylistTrackEntity>)

    @Query("UPDATE playlists SET name = :name, description = :description, updated_at = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, name: String, description: String, updatedAt: Long)

    @Query("UPDATE playlists SET updated_at = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: String, updatedAt: Long)

    @Query("DELETE FROM playlist_tracks WHERE id = :entryId")
    suspend fun deletePlaylistEntry(entryId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: String, entries: List<PlaylistTrackEntity>, updatedAt: Long) {
        upsertPlaylistTracks(entries)
        touchPlaylist(playlistId, updatedAt)
    }
}

@Dao
interface PlayEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: PlayEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<PlayEventEntity>)

    @Query("SELECT * FROM play_events ORDER BY ended_at DESC")
    suspend fun getAllPlayEvents(): List<PlayEventEntity>

    @Query(
        """
        SELECT track_id
        FROM play_events
        WHERE listened_ms >= :minMeaningfulMs
        GROUP BY track_id
        ORDER BY MAX(ended_at) DESC
        LIMIT :limit
        """
    )
    fun observeRecentTrackIds(minMeaningfulMs: Long = 5_000L, limit: Int = 25): Flow<List<String>>

    @Query(
        """
        SELECT track_id AS trackId,
               COUNT(*) AS playCount,
               SUM(listened_ms) AS totalListenedMs,
               MAX(ended_at) AS lastPlayedAt
        FROM play_events
        WHERE completed = 1 OR listened_ms >= :minMeaningfulMs
        GROUP BY track_id
        ORDER BY playCount DESC, totalListenedMs DESC
        """
    )
    fun observeTopTrackStats(minMeaningfulMs: Long = 10_000L): Flow<List<TrackPlayStats>>

    @Query("SELECT COALESCE(SUM(listened_ms), 0) FROM play_events WHERE listened_ms >= :minMeaningfulMs")
    fun observeTotalListeningMs(minMeaningfulMs: Long = 5_000L): Flow<Long>

    @Query(
        """
        SELECT track_id AS trackId,
               COUNT(*) AS playCount,
               SUM(listened_ms) AS totalListenedMs,
               MAX(ended_at) AS lastPlayedAt
        FROM play_events
        WHERE ended_at >= :sinceMs
          AND (completed = 1 OR listened_ms >= :minMeaningfulMs)
        GROUP BY track_id
        ORDER BY playCount DESC, totalListenedMs DESC
        """
    )
    fun observeTopTrackStatsSince(sinceMs: Long, minMeaningfulMs: Long = 10_000L): Flow<List<TrackPlayStats>>

    @Query(
        """
        SELECT COALESCE(SUM(listened_ms), 0)
        FROM play_events
        WHERE ended_at >= :sinceMs
          AND listened_ms >= :minMeaningfulMs
        """
    )
    fun observeTotalListeningMsSince(sinceMs: Long, minMeaningfulMs: Long = 5_000L): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM play_events
        WHERE ended_at >= :sinceMs
          AND completed = 1
        """
    )
    fun observeCompletedPlaysCountSince(sinceMs: Long): Flow<Int>

    @Query("DELETE FROM play_events")
    suspend fun clearHistory()
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics WHERE track_id = :trackId LIMIT 1")
    fun observeLyricsForTrack(trackId: String): Flow<LyricsEntity?>

    @Query("SELECT * FROM lyrics WHERE track_id = :trackId LIMIT 1")
    suspend fun getLyricsForTrack(trackId: String): LyricsEntity?

    @Query("SELECT * FROM lyrics")
    suspend fun getAllLyrics(): List<LyricsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(lyrics: LyricsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllLyrics(items: List<LyricsEntity>)

    @Query("DELETE FROM lyrics WHERE track_id = :trackId")
    suspend fun deleteLyrics(trackId: String)

    @Query("DELETE FROM lyrics WHERE source = 'APP_MANAGED'")
    suspend fun clearAppManagedLyrics()
}
