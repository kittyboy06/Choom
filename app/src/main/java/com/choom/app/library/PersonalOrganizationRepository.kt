package com.choom.app.library

import com.choom.app.core.database.dao.PlayEventDao
import com.choom.app.core.database.dao.PlaylistDao
import com.choom.app.core.database.dao.PlaylistTrackItem
import com.choom.app.core.database.dao.TrackPlayStats
import com.choom.app.core.database.entity.PlayEventEntity
import com.choom.app.core.database.entity.PlaylistEntity
import com.choom.app.core.database.entity.PlaylistTrackEntity
import com.choom.app.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

data class PlaylistWithTracks(
    val id: String,
    val name: String,
    val description: String,
    val entries: List<PlaylistTrackItem>,
    val updatedAt: Long
)

enum class StatsPeriod(val label: String, val windowMs: Long?) {
    ALL_TIME("All time", null),
    DAYS_30("30 days", 30L * 24L * 60L * 60L * 1000L),
    DAYS_7("7 days", 7L * 24L * 60L * 60L * 1000L)
}

object ListeningStatsPolicy {
    const val MIN_MEANINGFUL_LISTEN_MS = 5_000L
    const val MIN_COMPLETION_FLOOR_MS = 10_000L
    const val MAX_COMPLETION_CAP_MS = 30_000L

    fun isMeaningfulSession(listenedMs: Long): Boolean =
        listenedMs >= MIN_MEANINGFUL_LISTEN_MS

    fun isCompleted(listenedMs: Long, trackDurationMs: Long): Boolean {
        if (listenedMs < MIN_MEANINGFUL_LISTEN_MS) return false
        if (trackDurationMs <= 0L) return listenedMs >= MIN_COMPLETION_FLOOR_MS
        val threshold = minOf(trackDurationMs / 2L, MAX_COMPLETION_CAP_MS)
            .coerceAtLeast(minOf(MIN_COMPLETION_FLOOR_MS, trackDurationMs))
        return listenedMs >= threshold
    }
}

@Singleton
class PersonalOrganizationRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val playEventDao: PlayEventDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observePlaylists(): Flow<List<PlaylistWithTracks>> =
        combine(
            playlistDao.observePlaylists(),
            playlistDao.observeAllPlaylistTracks()
        ) { playlists, entries ->
            val byPlaylist = entries.groupBy { it.playlistId }
            playlists.map { pl ->
                PlaylistWithTracks(
                    id = pl.id,
                    name = pl.name,
                    description = pl.description,
                    entries = byPlaylist[pl.id].orEmpty().sortedBy { it.position },
                    updatedAt = pl.updatedAt
                )
            }
        }

    fun observeRecentTrackIds(): Flow<List<String>> =
        playEventDao.observeRecentTrackIds(ListeningStatsPolicy.MIN_MEANINGFUL_LISTEN_MS)

    fun observeTopTrackStats(): Flow<List<TrackPlayStats>> =
        playEventDao.observeTopTrackStats(ListeningStatsPolicy.MIN_COMPLETION_FLOOR_MS)

    fun observeTotalListeningMs(): Flow<Long> =
        playEventDao.observeTotalListeningMs(ListeningStatsPolicy.MIN_MEANINGFUL_LISTEN_MS)

    fun observeTopTrackStats(period: StatsPeriod, nowMs: Long = System.currentTimeMillis()): Flow<List<TrackPlayStats>> {
        val sinceMs = period.windowMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
        return playEventDao.observeTopTrackStatsSince(sinceMs, ListeningStatsPolicy.MIN_COMPLETION_FLOOR_MS)
    }

    fun observeTotalListeningMs(period: StatsPeriod, nowMs: Long = System.currentTimeMillis()): Flow<Long> {
        val sinceMs = period.windowMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
        return playEventDao.observeTotalListeningMsSince(sinceMs, ListeningStatsPolicy.MIN_MEANINGFUL_LISTEN_MS)
    }

    fun observeCompletedPlaysCount(period: StatsPeriod, nowMs: Long = System.currentTimeMillis()): Flow<Int> {
        val sinceMs = period.windowMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
        return playEventDao.observeCompletedPlaysCountSince(sinceMs)
    }

    suspend fun createPlaylist(
        name: String,
        description: String,
        initialTrackIds: List<String> = emptyList()
    ): String = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        val playlistId = "pl-${UUID.randomUUID()}"
        playlistDao.upsertPlaylist(
            PlaylistEntity(
                id = playlistId,
                name = name.trim(),
                description = description.trim().ifEmpty { "Local playlist" },
                createdAt = now,
                updatedAt = now
            )
        )
        if (initialTrackIds.isNotEmpty()) {
            val entries = initialTrackIds.mapIndexed { index, trackId ->
                PlaylistTrackEntity(
                    id = UUID.randomUUID().toString(),
                    playlistId = playlistId,
                    trackId = trackId,
                    position = index,
                    addedAt = now
                )
            }
            playlistDao.upsertPlaylistTracks(entries)
        }
        playlistId
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String) {
        withContext(ioDispatcher) {
            playlistDao.renamePlaylist(
                playlistId = playlistId,
                name = name.trim(),
                description = description.trim(),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) {
        withContext(ioDispatcher) {
            val existing = playlistDao.getTracksForPlaylist(playlistId)
            val nextPosition = (existing.maxOfOrNull { it.position } ?: -1) + 1
            val now = System.currentTimeMillis()
            playlistDao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    id = UUID.randomUUID().toString(),
                    playlistId = playlistId,
                    trackId = trackId,
                    position = nextPosition,
                    addedAt = now
                )
            )
            playlistDao.touchPlaylist(playlistId, now)
        }
    }

    suspend fun removePlaylistEntry(playlistId: String, entryId: String) {
        withContext(ioDispatcher) {
            playlistDao.deletePlaylistEntry(entryId)
            playlistDao.touchPlaylist(playlistId, System.currentTimeMillis())
        }
    }

    suspend fun movePlaylistEntry(playlistId: String, fromIndex: Int, toIndex: Int) {
        withContext(ioDispatcher) {
            val current = playlistDao.getTracksForPlaylist(playlistId).toMutableList()
            if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                return@withContext
            }
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            val reindexed = current.mapIndexed { idx, entry -> entry.copy(position = idx) }
            playlistDao.replacePlaylistOrder(playlistId, reindexed, System.currentTimeMillis())
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        withContext(ioDispatcher) {
            playlistDao.deletePlaylist(playlistId)
        }
    }

    suspend fun recordPlaySession(
        trackId: String,
        startedAt: Long,
        endedAt: Long,
        listenedMs: Long,
        trackDurationMs: Long,
        sourceContext: String
    ) {
        if (!ListeningStatsPolicy.isMeaningfulSession(listenedMs)) return
        withContext(ioDispatcher) {
            playEventDao.insertEvent(
                PlayEventEntity(
                    id = UUID.randomUUID().toString(),
                    trackId = trackId,
                    startedAt = startedAt,
                    endedAt = endedAt,
                    listenedMs = listenedMs,
                    completed = ListeningStatsPolicy.isCompleted(listenedMs, trackDurationMs),
                    sourceContext = sourceContext
                )
            )
        }
    }

    suspend fun clearPlayHistory() {
        withContext(ioDispatcher) {
            playEventDao.clearHistory()
        }
    }

    fun artworkSeedFor(name: String): Int = abs(name.hashCode()) % 100 + 1
}
