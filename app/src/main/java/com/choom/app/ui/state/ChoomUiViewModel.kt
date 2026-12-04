package com.choom.app.ui.state

import android.content.Context
import android.content.IntentSender
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choom.app.audio.AudioEffectsManager
import com.choom.app.audio.AudioEffectsState
import com.choom.app.backup.BackupExportOutcome
import com.choom.app.backup.BackupInspectOutcome
import com.choom.app.backup.BackupInspectionPreview
import com.choom.app.backup.BackupRestoreOutcome
import com.choom.app.backup.BackupSelection
import com.choom.app.backup.ChoomBackupManager
import com.choom.app.backup.ChoomBackupScheduler
import com.choom.app.backup.RestoreMode
import com.choom.app.core.database.dao.QueueDao
import com.choom.app.core.database.dao.SourceWithCount
import com.choom.app.core.database.dao.TrackPlayStats
import com.choom.app.core.database.dao.TrackWithPrimaryLocation
import com.choom.app.core.database.entity.NamedQueueEntity
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.datastore.BackupFrequency
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability
import com.choom.app.library.AudioFormatSupport
import com.choom.app.library.LibraryRepository
import com.choom.app.library.PersonalOrganizationRepository
import com.choom.app.library.PlaylistWithTracks
import com.choom.app.library.StatsPeriod
import com.choom.app.lyrics.LrcParser
import com.choom.app.lyrics.LyricsRepository
import com.choom.app.lyrics.ParsedLyrics
import com.choom.app.metadata.EditableMetadataFields
import com.choom.app.metadata.EmbeddedMetadataWriter
import com.choom.app.metadata.MetadataWriteOutcome
import com.choom.app.playback.PlaybackController
import com.choom.app.playback.PlaybackPolicy
import com.choom.app.playback.PlaybackSnapshot
import com.choom.app.ui.model.ArtistParser
import com.choom.app.ui.model.MetadataDraft
import com.choom.app.ui.model.MetadataWriteStatus
import com.choom.app.ui.model.RepeatMode
import com.choom.app.ui.model.ScanStatus
import com.choom.app.ui.model.SearchCategory
import com.choom.app.ui.model.SleepTimerMode
import com.choom.app.ui.model.SongSortOption
import com.choom.app.ui.model.UiAggregateStat
import com.choom.app.ui.model.UiAlbum
import com.choom.app.ui.model.UiArtist
import com.choom.app.ui.model.UiLyricLine
import com.choom.app.ui.model.UiNamedQueue
import com.choom.app.ui.model.UiPlaylist
import com.choom.app.ui.model.UiStorageFolder
import com.choom.app.ui.model.UiTrack
import com.choom.app.ui.model.UiTrackStat
import com.choom.app.widget.ChoomWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

data class ChoomAppUiState(
    val themeId: ThemeId = ThemeId.NEO_BRUTALISM,
    val onboardingSeen: Boolean = false,
    val restoreQueueOnLaunch: Boolean = true,
    val artworkAmbienceEnabled: Boolean = true,
    val tracks: List<UiTrack> = SampleCatalog.tracks,
    val albums: List<UiAlbum> = SampleCatalog.albums,
    val artists: List<UiArtist> = SampleCatalog.artists,
    val playlists: List<UiPlaylist> = SampleCatalog.playlists,
    val folders: List<UiStorageFolder> = SampleCatalog.folders,
    val recentTrackIds: List<String> = emptyList(),
    val totalListeningMs: Long = 0L,
    val topPlayedCount: Int = 0,
    val statsPeriod: StatsPeriod = StatsPeriod.ALL_TIME,
    val completedPlaysCount: Int = 0,
    val topTrackStats: List<UiTrackStat> = emptyList(),
    val topArtistStats: List<UiAggregateStat> = emptyList(),
    val topAlbumStats: List<UiAggregateStat> = emptyList(),
    val audioEffects: AudioEffectsState = AudioEffectsState(),
    val queueTrackIds: List<String> = SampleCatalog.tracks.take(6).map { it.id },
    val currentTrackId: String = SampleCatalog.tracks.first().id,
    val isPlaying: Boolean = true,
    val playbackPositionMs: Long = 102_000L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val outputRouteLabel: String = "USB-C DAC · 24-bit / 48 kHz",
    val playbackError: String? = null,
    val songSort: SongSortOption = SongSortOption.TITLE,
    val showFavoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val searchCategory: SearchCategory = SearchCategory.ALL,
    val recentSearches: List<String> = emptyList(),
    val parsedLyrics: ParsedLyrics = LrcParser.parse(SampleCatalog.rawLrc),
    val rawLyricsText: String = SampleCatalog.rawLrc,
    val activeLyricIndex: Int = 2,
    val metadataDraft: MetadataDraft? = null,
    val metadataWriteStatus: MetadataWriteStatus = MetadataWriteStatus.Idle,
    val scanStatus: ScanStatus = ScanStatus(
        sourceLabel = "Internal Music + SD Card",
        scannedCount = 1428,
        totalCount = 1428,
        skippedCount = 2,
        isScanning = false
    ),
    val lastBackupLabel: String = "No backup exported yet",
    val backupSelection: BackupSelection = BackupSelection(),
    val restoreMode: RestoreMode = RestoreMode.MERGE,
    val backupPreview: BackupInspectionPreview? = null,
    val backupStatusMessage: String? = null,
    val backupStatusIsError: Boolean = false,
    val backupBusy: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val excludedFolderPatterns: Set<String> = emptySet(),
    val trackStatsById: Map<String, UiTrackStat> = emptyMap(),
    val backupFrequency: BackupFrequency = BackupFrequency.WEEKLY,
    val queues: List<UiNamedQueue> = listOf(
        UiNamedQueue(
            id = NamedQueueEntity.DEFAULT_QUEUE_ID,
            name = NamedQueueEntity.DEFAULT_QUEUE_NAME,
            trackIds = SampleCatalog.tracks.take(6).map { it.id },
            currentIndex = 0,
            isActive = true
        )
    ),
    val selectedQueueId: String = NamedQueueEntity.DEFAULT_QUEUE_ID,
    val sleepTimer: SleepTimerMode = SleepTimerMode.Off,
    val mediaVolumeFraction: Float = 0.75f
) {
    val activeQueue: UiNamedQueue?
        get() = queues.firstOrNull { it.isActive } ?: queues.firstOrNull()

    val viewedQueue: UiNamedQueue?
        get() = queues.firstOrNull { it.id == selectedQueueId } ?: activeQueue
    val currentTrack: UiTrack?
        get() = tracks.firstOrNull { it.id == currentTrackId } ?: tracks.firstOrNull()

    val playbackProgress: Float
        get() {
            val active = currentTrack ?: return 0f
            return if (active.durationMs > 0) {
                (playbackPositionMs.toFloat() / active.durationMs).coerceIn(0f, 1f)
            } else 0f
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChoomUiViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val appPreferences: AppPreferences,
    private val libraryRepository: LibraryRepository,
    private val personalOrgRepository: PersonalOrganizationRepository,
    private val lyricsRepository: LyricsRepository,
    private val playbackController: PlaybackController,
    private val audioEffectsManager: AudioEffectsManager,
    private val embeddedMetadataWriter: EmbeddedMetadataWriter,
    private val backupManager: ChoomBackupManager,
    private val backupScheduler: ChoomBackupScheduler,
    private val queueDao: QueueDao
) : ViewModel() {

    private var inspectedBackupRaw: String? = null
    private val audioManager: AudioManager? = appContext.getSystemService(AudioManager::class.java)
    private var sleepTimerJob: Job? = null
    private var sleepTimerTargetTrackId: String? = null

    private val _pendingWritePermission = MutableStateFlow<IntentSender?>(null)
    val pendingWritePermission: StateFlow<IntentSender?> = _pendingWritePermission.asStateFlow()

    private val selectedStatsPeriod = MutableStateFlow(StatsPeriod.ALL_TIME)
    private val sleepTimerFlow = MutableStateFlow<SleepTimerMode>(SleepTimerMode.Off)
    private val selectedQueueIdFlow = MutableStateFlow(NamedQueueEntity.DEFAULT_QUEUE_ID)
    private val mediaVolumeFlow = MutableStateFlow(readSystemVolumeFraction())

    private val _uiState = MutableStateFlow(
        ChoomAppUiState(
            tracks = emptyList(),
            albums = emptyList(),
            artists = emptyList(),
            playlists = emptyList(),
            folders = emptyList(),
            queueTrackIds = emptyList(),
            currentTrackId = "",
            isPlaying = false,
            playbackPositionMs = 0L,
            outputRouteLabel = "Phone Speaker",
            parsedLyrics = ParsedLyrics.Empty,
            rawLyricsText = "",
            activeLyricIndex = 0,
            scanStatus = ScanStatus(
                sourceLabel = "Local library",
                scannedCount = 0,
                totalCount = 0,
                skippedCount = 0,
                isScanning = false
            )
        )
    )
    val uiState: StateFlow<ChoomAppUiState> = _uiState.asStateFlow()

    private var latestDbTracks: List<TrackWithPrimaryLocation> = emptyList()

    init {
        viewModelScope.launch {
            libraryRepository.ensureDefaultMediaStoreSource()
        }

        viewModelScope.launch {
            appPreferences.state
                .map { it.backupFrequency }
                .distinctUntilChanged()
                .collect { frequency ->
                    backupScheduler.schedule(frequency)
                }
        }

        val currentTrackIdFlow = _uiState.map { it.currentTrackId }.distinctUntilChanged()

        viewModelScope.launch {
            currentTrackIdFlow.collect { newTrackId ->
                if (sleepTimerFlow.value is SleepTimerMode.EndOfTrack &&
                    sleepTimerTargetTrackId != null &&
                    newTrackId.isNotEmpty() &&
                    newTrackId != sleepTimerTargetTrackId
                ) {
                    sleepTimerTargetTrackId = null
                    sleepTimerFlow.value = SleepTimerMode.Off
                    playbackController.pausePlayback()
                }
            }
        }

        viewModelScope.launch {
            _uiState
                .map { Triple(it.themeId, it.currentTrack?.title ?: "CHOOM", (it.currentTrack?.artist ?: "Tap to open library") to it.isPlaying) }
                .distinctUntilChanged()
                .collect { (themeId, title, artistAndPlaying) ->
                    ChoomWidgetUpdater.updateAllWidgets(
                        context = appContext,
                        themeId = themeId,
                        title = title,
                        artist = artistAndPlaying.first,
                        isPlaying = artistAndPlaying.second
                    )
                }
        }

        viewModelScope.launch {
            currentTrackIdFlow.flatMapLatest { trackId ->
                if (trackId.isBlank()) flowOf(ParsedLyrics.Empty to "")
                else lyricsRepository.observeParsedLyrics(trackId).map { parsed ->
                    val raw = lyricsRepository.getRawLyrics(trackId)
                    parsed to raw
                }
            }.collect { (parsed, raw) ->
                _uiState.update { state ->
                    val activeIdx = if (parsed is ParsedLyrics.Timed) {
                        parsed.lines.indexOfLast { it.timestampMs <= state.playbackPositionMs }.coerceAtLeast(0)
                    } else 0
                    state.copy(
                        parsedLyrics = parsed,
                        rawLyricsText = raw,
                        activeLyricIndex = activeIdx
                    )
                }
            }
        }

        viewModelScope.launch {
            val libraryFlow = combine(
                appPreferences.state,
                libraryRepository.observeTracks(),
                libraryRepository.observeSources(),
                libraryRepository.scanState,
                playbackController.state
            ) { prefs, dbTracks, dbSources, scan, playback ->
                CoreSnapshot(prefs, dbTracks, dbSources, scan, playback)
            }

            val orgFlow = selectedStatsPeriod.flatMapLatest { period ->
                combine(
                    personalOrgRepository.observePlaylists(),
                    personalOrgRepository.observeRecentTrackIds(),
                    personalOrgRepository.observeTotalListeningMs(period),
                    personalOrgRepository.observeTopTrackStats(period),
                    personalOrgRepository.observeCompletedPlaysCount(period)
                ) { playlists, recentIds, totalMs, topStats, completedCount ->
                    OrgSnapshot(
                        playlists = playlists,
                        recentIds = recentIds,
                        period = period,
                        totalListeningMs = totalMs,
                        topTrackStats = topStats,
                        completedPlaysCount = completedCount
                    )
                }
            }

            val extrasFlow = combine(
                audioEffectsManager.state,
                queueDao.observeAllQueues(),
                selectedQueueIdFlow,
                sleepTimerFlow,
                mediaVolumeFlow
            ) { effects, namedQueues, selectedQueueId, sleepTimer, mediaVolume ->
                ExtrasSnapshot(effects, namedQueues, selectedQueueId, sleepTimer, mediaVolume)
            }

            combine(libraryFlow, orgFlow, extrasFlow) { core, org, extras ->
                Triple(core, org, extras)
            }
                .collect { (core, org, extras) ->
                    val effects = extras.effects
                    latestDbTracks = core.tracks
                    playbackController.updateCatalog(core.tracks, true)

                    val uiTracks = core.tracks.mapIndexed { index, row -> row.toUiTrack(index + 1) }
                    val uiTracksById = uiTracks.associateBy { it.id }
                    val uiAlbums = deriveAlbums(uiTracks)
                    val uiArtists = deriveArtists(uiTracks)
                    val uiFolders = core.sources.map { it.toUiFolder() }
                    val uiPlaylists = org.playlists.map { pl ->
                        val firstTrackArt = pl.entries.firstNotNullOfOrNull { uiTracksById[it.trackId]?.artworkUri }
                        UiPlaylist(
                            id = pl.id,
                            name = pl.name,
                            description = pl.description,
                            trackIds = pl.entries.map { it.trackId },
                            artworkSeed = personalOrgRepository.artworkSeedFor(pl.name),
                            entryIds = pl.entries.map { it.entryId to it.trackId },
                            artworkUri = firstTrackArt
                        )
                    }

                    val topTracks = org.topTrackStats.mapNotNull { stat ->
                        val ui = uiTracksById[stat.trackId] ?: return@mapNotNull null
                        UiTrackStat(
                            track = ui,
                            playCount = stat.playCount,
                            totalListenedMs = stat.totalListenedMs
                        )
                    }
                    val topArtists = topTracks
                        .flatMap { stat ->
                            ArtistParser.splitArtists(stat.track.artist).map { artistName -> artistName to stat }
                        }
                        .groupBy { it.first }
                        .map { (artist, entries) ->
                            UiAggregateStat(
                                name = artist,
                                playCount = entries.sumOf { it.second.playCount },
                                totalListenedMs = entries.sumOf { it.second.totalListenedMs }
                            )
                        }
                        .sortedWith(compareByDescending<UiAggregateStat> { it.playCount }.thenByDescending { it.totalListenedMs })
                        .take(10)
                    val topAlbums = topTracks
                        .groupBy { it.track.album }
                        .map { (album, entries) ->
                            UiAggregateStat(
                                name = album,
                                playCount = entries.sumOf { it.playCount },
                                totalListenedMs = entries.sumOf { it.totalListenedMs }
                            )
                        }
                        .sortedWith(compareByDescending<UiAggregateStat> { it.playCount }.thenByDescending { it.totalListenedMs })
                        .take(10)

                    val playbackQueue = core.playback.queueTrackIds.filter { qId -> uiTracksById.containsKey(qId) }
                    val resolvedPlaybackQueue = playbackQueue.ifEmpty {
                        uiTracks.take(25).map { it.id }
                    }
                    syncActiveNamedQueueIfNeeded(extras.namedQueues, resolvedPlaybackQueue, core.playback.currentTrackId)

                    val uiQueues = if (extras.namedQueues.isEmpty()) {
                        listOf(
                            UiNamedQueue(
                                id = NamedQueueEntity.DEFAULT_QUEUE_ID,
                                name = NamedQueueEntity.DEFAULT_QUEUE_NAME,
                                trackIds = resolvedPlaybackQueue,
                                currentIndex = resolvedPlaybackQueue.indexOf(core.playback.currentTrackId).coerceAtLeast(0),
                                isActive = true
                            )
                        )
                    } else {
                        extras.namedQueues.map { entity ->
                            val parsedIds = PlaybackPolicy.deserializeTrackIds(entity.trackIdsSerialized)
                                .filter { uiTracksById.containsKey(it) }
                            val trackList = if (entity.isActive && playbackQueue.isNotEmpty()) playbackQueue else parsedIds
                            UiNamedQueue(
                                id = entity.id,
                                name = entity.name,
                                trackIds = trackList,
                                currentIndex = entity.currentIndex.coerceIn(0, (trackList.size - 1).coerceAtLeast(0)),
                                isActive = entity.isActive
                            )
                        }
                    }
                    val resolvedSelectedQueueId = if (uiQueues.any { it.id == extras.selectedQueueId }) {
                        extras.selectedQueueId
                    } else {
                        uiQueues.firstOrNull { it.isActive }?.id ?: uiQueues.first().id
                    }

                    _uiState.update { prev ->
                        val resolvedQueue = resolvedPlaybackQueue.ifEmpty {
                            prev.queueTrackIds.filter { qId -> uiTracks.any { it.id == qId } }
                        }

                        val resolvedCurrentId = when {
                            core.playback.currentTrackId.isNotEmpty() &&
                                uiTracks.any { it.id == core.playback.currentTrackId } ->
                                core.playback.currentTrackId
                            prev.currentTrackId.isNotEmpty() &&
                                uiTracks.any { it.id == prev.currentTrackId } ->
                                prev.currentTrackId
                            else -> uiTracks.firstOrNull()?.id.orEmpty()
                        }

                        val activeLyricIdx = if (prev.parsedLyrics is ParsedLyrics.Timed) {
                            prev.parsedLyrics.lines
                                .indexOfLast { it.timestampMs <= core.playback.positionMs }
                                .coerceAtLeast(0)
                        } else {
                            prev.activeLyricIndex
                        }

                        prev.copy(
                            themeId = core.prefs.themeId,
                            onboardingSeen = core.prefs.onboardingSeen,
                            restoreQueueOnLaunch = true,
                            artworkAmbienceEnabled = core.prefs.artworkAmbienceEnabled,
                            lastBackupLabel = core.prefs.lastBackupLabel,
                            backupFrequency = core.prefs.backupFrequency,
                            excludedFolderPatterns = core.prefs.excludedFolderPatterns,
                            recentSearches = core.prefs.searchHistory,
                            tracks = uiTracks,
                            albums = uiAlbums,
                            artists = uiArtists,
                            playlists = uiPlaylists,
                            folders = uiFolders,
                            recentTrackIds = org.recentIds,
                            totalListeningMs = org.totalListeningMs,
                            topPlayedCount = org.topTrackStats.size,
                            statsPeriod = org.period,
                            completedPlaysCount = org.completedPlaysCount,
                            topTrackStats = topTracks,
                            topArtistStats = topArtists,
                            topAlbumStats = topAlbums,
                            trackStatsById = topTracks.associateBy { it.track.id },
                            audioEffects = effects,
                            queues = uiQueues,
                            selectedQueueId = resolvedSelectedQueueId,
                            sleepTimer = extras.sleepTimer,
                            mediaVolumeFraction = extras.mediaVolume,
                            currentTrackId = resolvedCurrentId,
                            queueTrackIds = resolvedQueue,
                            isPlaying = core.playback.isPlaying,
                            playbackPositionMs = core.playback.positionMs,
                            shuffleEnabled = core.playback.shuffleEnabled,
                            repeatMode = core.playback.repeatMode,
                            playbackSpeed = core.playback.playbackSpeed,
                            outputRouteLabel = core.playback.outputRouteLabel,
                            playbackError = core.playback.playbackError,
                            activeLyricIndex = activeLyricIdx,
                            scanStatus = ScanStatus(
                                sourceLabel = core.scan.sourceLabel,
                                scannedCount = core.scan.scannedCount,
                                totalCount = if (core.scan.totalCount > 0) {
                                    core.scan.totalCount
                                } else {
                                    uiTracks.size
                                },
                                skippedCount = core.scan.skippedCount,
                                isScanning = core.scan.isScanning
                            )
                        )
                    }
                }
        }
    }

    fun selectTheme(themeId: ThemeId) {
        _uiState.update { it.copy(themeId = themeId) }
        viewModelScope.launch { appPreferences.setThemeId(themeId) }
    }

    fun completeOnboarding() {
        _uiState.update { it.copy(onboardingSeen = true) }
        viewModelScope.launch {
            appPreferences.setOnboardingSeen(true)
            libraryRepository.startFullScan()
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            libraryRepository.ensureDefaultMediaStoreSource()
            if (granted) libraryRepository.startFullScan()
        }
    }

    fun onSafTreeSelected(treeUri: Uri) {
        viewModelScope.launch { libraryRepository.addSafTreeSource(treeUri) }
    }

    fun setRestoreQueueOnLaunch(enabled: Boolean) {
        _uiState.update { it.copy(restoreQueueOnLaunch = enabled) }
        viewModelScope.launch { appPreferences.setRestoreQueueOnLaunch(enabled) }
    }

    fun setArtworkAmbienceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(artworkAmbienceEnabled = enabled) }
        viewModelScope.launch { appPreferences.setArtworkAmbienceEnabled(enabled) }
    }

    fun setBackupFrequency(frequency: BackupFrequency) {
        _uiState.update { it.copy(backupFrequency = frequency) }
        viewModelScope.launch {
            appPreferences.setBackupFrequency(frequency)
            backupScheduler.schedule(frequency)
        }
    }

    fun selectViewedQueue(queueId: String) {
        selectedQueueIdFlow.value = queueId
        _uiState.update { it.copy(selectedQueueId = queueId) }
    }

    fun activateQueue(queueId: String, startTrackId: String? = null) {
        val target = _uiState.value.queues.firstOrNull { it.id == queueId } ?: return
        selectedQueueIdFlow.value = queueId
        val byId = latestDbTracks.associateBy { it.id }
        val playable = target.trackIds.mapNotNull { byId[it] }
        viewModelScope.launch {
            val all = queueDao.getAllQueues()
            val now = System.currentTimeMillis()
            val updated = all.map { entity ->
                entity.copy(
                    isActive = entity.id == queueId,
                    updatedAt = if (entity.id == queueId) now else entity.updatedAt
                )
            }
            if (updated.isNotEmpty()) queueDao.upsertQueues(updated)
        }
        if (playable.isNotEmpty()) {
            val startId = startTrackId?.takeIf { id -> playable.any { it.id == id } } ?: playable.first().id
            playbackController.playQueue(playable, startId)
        }
    }

    fun createQueue(customName: String? = null) {
        viewModelScope.launch {
            val existing = queueDao.getAllQueues()
            val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() } ?: nextQueueLetter(existing)
            val now = System.currentTimeMillis()
            val seedIds = _uiState.value.tracks.take(25).map { it.id }
            val newId = "queue-${UUID.randomUUID()}"
            val entity = NamedQueueEntity(
                id = newId,
                name = resolvedName,
                trackIdsSerialized = PlaybackPolicy.serializeTrackIds(seedIds),
                currentIndex = 0,
                isActive = existing.isEmpty(),
                createdAt = now,
                updatedAt = now
            )
            queueDao.upsertQueue(entity)
            selectedQueueIdFlow.value = newId
        }
    }

    fun renameQueue(queueId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val current = queueDao.getQueue(queueId) ?: return@launch
            queueDao.upsertQueue(current.copy(name = trimmed, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteQueue(queueId: String) {
        viewModelScope.launch {
            val all = queueDao.getAllQueues()
            if (all.size <= 1) return@launch
            val target = all.firstOrNull { it.id == queueId } ?: return@launch
            queueDao.deleteQueue(queueId)
            val remaining = all.filterNot { it.id == queueId }
            val fallback = remaining.first()
            if (target.isActive && remaining.isNotEmpty()) {
                queueDao.upsertQueue(fallback.copy(isActive = true, updatedAt = System.currentTimeMillis()))
                val byId = latestDbTracks.associateBy { it.id }
                val playable = PlaybackPolicy.deserializeTrackIds(fallback.trackIdsSerialized).mapNotNull { byId[it] }
                if (playable.isNotEmpty()) {
                    playbackController.playQueue(playable, playable.first().id)
                }
            }
            if (selectedQueueIdFlow.value == queueId) {
                selectedQueueIdFlow.value = fallback.id
            }
        }
    }

    fun moveQueueItemInQueue(queueId: String, fromIndex: Int, toIndex: Int) {
        val queue = _uiState.value.queues.firstOrNull { it.id == queueId } ?: return
        if (fromIndex !in queue.trackIds.indices || toIndex !in queue.trackIds.indices || fromIndex == toIndex) {
            return
        }
        if (queue.isActive) {
            playbackController.moveQueueItem(fromIndex, toIndex)
            return
        }
        val mutable = queue.trackIds.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            val entity = queueDao.getQueue(queueId) ?: return@launch
            queueDao.upsertQueue(
                entity.copy(
                    trackIdsSerialized = PlaybackPolicy.serializeTrackIds(mutable),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun removeFromQueueInQueue(queueId: String, trackId: String) {
        val queue = _uiState.value.queues.firstOrNull { it.id == queueId } ?: return
        if (queue.isActive) {
            playbackController.removeFromQueue(trackId)
            return
        }
        val updated = queue.trackIds.filterNot { it == trackId }
        viewModelScope.launch {
            val entity = queueDao.getQueue(queueId) ?: return@launch
            queueDao.upsertQueue(
                entity.copy(
                    trackIdsSerialized = PlaybackPolicy.serializeTrackIds(updated),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearQueueInQueue(queueId: String) {
        val queue = _uiState.value.queues.firstOrNull { it.id == queueId } ?: return
        if (queue.isActive) {
            playbackController.clearUpcoming()
            return
        }
        viewModelScope.launch {
            val entity = queueDao.getQueue(queueId) ?: return@launch
            queueDao.upsertQueue(
                entity.copy(
                    trackIdsSerialized = "",
                    currentIndex = 0,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun playAllSongs(shuffle: Boolean = false) {
        if (latestDbTracks.isEmpty()) return
        val ordered = if (shuffle) latestDbTracks.shuffled() else latestDbTracks
        playbackController.playQueue(ordered, ordered.first().id)
    }

    fun playFavoriteSongs(shuffle: Boolean = false) {
        val favs = latestDbTracks.filter { it.isFavorite }
        if (favs.isEmpty()) return
        val ordered = if (shuffle) favs.shuffled() else favs
        playbackController.playQueue(ordered, ordered.first().id)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerTargetTrackId = null
        if (minutes <= 0) {
            sleepTimerFlow.value = SleepTimerMode.Off
            return
        }
        val totalSeconds = minutes * 60
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                sleepTimerFlow.value = SleepTimerMode.Countdown(remaining)
                delay(1_000L)
                remaining--
            }
            sleepTimerFlow.value = SleepTimerMode.Off
            playbackController.pausePlayback()
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        val currentId = _uiState.value.currentTrackId.ifEmpty { null }
        sleepTimerTargetTrackId = currentId
        sleepTimerFlow.value = if (currentId != null) SleepTimerMode.EndOfTrack else SleepTimerMode.Off
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerTargetTrackId = null
        sleepTimerFlow.value = SleepTimerMode.Off
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val mgr = audioManager ?: return
        val max = mgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetStep = (clamped * max).roundToInt().coerceIn(0, max)
        runCatching { mgr.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0) }
        mediaVolumeFlow.value = readSystemVolumeFraction()
    }

    fun refreshMediaVolume() {
        mediaVolumeFlow.value = readSystemVolumeFraction()
    }

    private fun readSystemVolumeFraction(): Float {
        val mgr = audioManager ?: return 0.75f
        val max = mgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = mgr.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return current.toFloat() / max.toFloat()
    }

    fun playTrack(trackId: String) {
        if (latestDbTracks.isEmpty()) return
        val currentQueue = playbackController.state.value.queueTrackIds
        if (trackId in currentQueue) {
            playbackController.seekToQueueTrack(trackId)
        } else {
            playbackController.playQueue(latestDbTracks, trackId)
        }
    }

    fun playPlaylist(playlistId: String, shuffle: Boolean = false) {
        val playlist = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val byId = latestDbTracks.associateBy { it.id }
        val playable = playlist.trackIds.mapNotNull { byId[it] }
        if (playable.isEmpty()) return
        val ordered = if (shuffle) playable.shuffled() else playable
        playbackController.playQueue(ordered, ordered.first().id)
    }

    fun playNext(trackId: String) {
        val track = latestDbTracks.firstOrNull { it.id == trackId } ?: return
        playbackController.playNext(track)
    }

    fun addToQueue(trackId: String) {
        val track = latestDbTracks.firstOrNull { it.id == trackId } ?: return
        playbackController.addToQueue(track)
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (playbackController.state.value.queueTrackIds.isEmpty() && latestDbTracks.isNotEmpty()) {
            val targetId = state.currentTrackId.ifEmpty { latestDbTracks.first().id }
            playbackController.playQueue(latestDbTracks, targetId)
        } else {
            playbackController.togglePlayPause()
        }
    }

    fun skipNext() = playbackController.skipNext()

    fun skipPrevious() = playbackController.skipPrevious()

    fun seekToFraction(fraction: Float) {
        val track = _uiState.value.currentTrack ?: return
        val targetMs = (track.durationMs * fraction.coerceIn(0f, 1f)).toLong()
        playbackController.seekTo(targetMs)
    }

    fun seekToLyric(index: Int) {
        val timed = _uiState.value.parsedLyrics as? ParsedLyrics.Timed ?: return
        val line = timed.lines.getOrNull(index) ?: return
        playbackController.seekTo(line.timestampMs)
        if (!_uiState.value.isPlaying) playbackController.togglePlayPause()
    }

    fun saveLyrics(trackId: String, rawText: String) {
        viewModelScope.launch {
            lyricsRepository.saveAppManagedLyrics(trackId, rawText)
        }
    }

    fun deleteLyrics(trackId: String) {
        viewModelScope.launch {
            lyricsRepository.deleteLyrics(trackId)
        }
    }

    fun retryPlayback() = playbackController.retryCurrent()

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun toggleFavorite(trackId: String) {
        val current = _uiState.value.tracks.firstOrNull { it.id == trackId } ?: return
        val nextFav = !current.isFavorite
        _uiState.update { state ->
            state.copy(
                tracks = state.tracks.map {
                    if (it.id == trackId) it.copy(isFavorite = nextFav) else it
                }
            )
        }
        viewModelScope.launch { libraryRepository.toggleFavorite(trackId, nextFav) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playbackController.moveQueueItem(fromIndex, toIndex)

    fun removeFromQueue(trackId: String) = playbackController.removeFromQueue(trackId)

    fun clearQueueExceptCurrent() = playbackController.clearUpcoming()

    fun setSongSort(option: SongSortOption) = _uiState.update { it.copy(songSort = option) }

    fun toggleFavoritesFilter() = _uiState.update { it.copy(showFavoritesOnly = !it.showFavoritesOnly) }

    fun updateSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }

    fun submitSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { appPreferences.addSearchHistory(clean) }
    }

    fun removeSearchHistoryItem(query: String) {
        viewModelScope.launch { appPreferences.removeSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { appPreferences.clearSearchHistory() }
    }

    fun setSearchCategory(category: SearchCategory) = _uiState.update { it.copy(searchCategory = category) }

    fun playAlbum(albumTitle: String, shuffle: Boolean = false) {
        val queueTracks = latestDbTracks.filter {
            (it.album ?: "Unknown album").equals(albumTitle, ignoreCase = true)
        }
        if (queueTracks.isNotEmpty()) {
            val ordered = if (shuffle) queueTracks.shuffled() else queueTracks
            playbackController.playQueue(ordered, ordered.first().id)
        }
    }

    fun playArtist(artistName: String, shuffle: Boolean = false) {
        val queueTracks = latestDbTracks.filter { track ->
            ArtistParser.splitArtists(track.artist).any { it.equals(artistName, ignoreCase = true) }
        }
        if (queueTracks.isNotEmpty()) {
            val ordered = if (shuffle) queueTracks.shuffled() else queueTracks
            playbackController.playQueue(ordered, ordered.first().id)
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            personalOrgRepository.renamePlaylist(playlistId, name, description)
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, entryId: String) {
        viewModelScope.launch {
            personalOrgRepository.removePlaylistEntry(playlistId, entryId)
        }
    }

    fun removeFolderSource(sourceId: String) {
        viewModelScope.launch {
            libraryRepository.removeSource(sourceId)
        }
    }

    fun updateBackupSelection(transform: (BackupSelection) -> BackupSelection) {
        _uiState.update { it.copy(backupSelection = transform(it.backupSelection)) }
    }

    fun selectRestoreMode(mode: RestoreMode) {
        _uiState.update { it.copy(restoreMode = mode) }
    }

    fun exportBackupToUri(uri: Uri, suggestedName: String) {
        val selection = _uiState.value.backupSelection
        _uiState.update { it.copy(backupBusy = true, backupStatusMessage = null, backupStatusIsError = false) }
        viewModelScope.launch {
            when (val outcome = backupManager.exportToUri(uri, suggestedName, selection)) {
                is BackupExportOutcome.Success -> _uiState.update {
                    it.copy(
                        backupBusy = false,
                        lastBackupLabel = outcome.label,
                        backupStatusMessage = outcome.summary,
                        backupStatusIsError = false
                    )
                }
                is BackupExportOutcome.Error -> _uiState.update {
                    it.copy(
                        backupBusy = false,
                        backupStatusMessage = outcome.message,
                        backupStatusIsError = true
                    )
                }
            }
        }
    }

    fun inspectBackupUri(uri: Uri) {
        _uiState.update {
            it.copy(
                backupBusy = true,
                backupPreview = null,
                backupStatusMessage = null,
                backupStatusIsError = false
            )
        }
        viewModelScope.launch {
            when (val outcome = backupManager.inspectUri(uri)) {
                is BackupInspectOutcome.Ready -> {
                    inspectedBackupRaw = outcome.rawArchive
                    _uiState.update {
                        it.copy(
                            backupBusy = false,
                            backupPreview = outcome.preview,
                            backupStatusMessage = "Archive verified (Schema v${outcome.preview.schemaVersion}). Review contents below.",
                            backupStatusIsError = false
                        )
                    }
                }
                is BackupInspectOutcome.Error -> {
                    inspectedBackupRaw = null
                    _uiState.update {
                        it.copy(
                            backupBusy = false,
                            backupPreview = null,
                            backupStatusMessage = outcome.message,
                            backupStatusIsError = true
                        )
                    }
                }
            }
        }
    }

    fun applyBackupRestore() {
        val raw = inspectedBackupRaw ?: return
        val mode = _uiState.value.restoreMode
        val selection = _uiState.value.backupSelection
        _uiState.update { it.copy(backupBusy = true, backupStatusMessage = null, backupStatusIsError = false) }
        viewModelScope.launch {
            when (val outcome = backupManager.applyRestore(raw, mode, selection)) {
                is BackupRestoreOutcome.Success -> {
                    val unresolvedSuffix = if (outcome.unresolvedCount > 0) {
                        " (${outcome.unresolvedCount} media references currently unavailable — relinked automatically when rescanned.)"
                    } else ""
                    inspectedBackupRaw = null
                    _uiState.update {
                        it.copy(
                            backupBusy = false,
                            backupPreview = null,
                            backupStatusMessage = outcome.summary + unresolvedSuffix,
                            backupStatusIsError = false
                        )
                    }
                }
                is BackupRestoreOutcome.Error -> _uiState.update {
                    it.copy(
                        backupBusy = false,
                        backupStatusMessage = outcome.message,
                        backupStatusIsError = true
                    )
                }
            }
        }
    }

    fun clearBackupPreview() {
        inspectedBackupRaw = null
        _uiState.update { it.copy(backupPreview = null, backupStatusMessage = null, backupStatusIsError = false) }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        val seed = _uiState.value.currentTrackId.takeIf { it.isNotEmpty() }?.let { listOf(it) }.orEmpty()
        viewModelScope.launch {
            personalOrgRepository.createPlaylist(name, description, seed)
        }
    }

    fun saveQueueAsPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        val queueIds = _uiState.value.queueTrackIds
        if (queueIds.isEmpty()) return
        viewModelScope.launch {
            personalOrgRepository.createPlaylist(name, description, queueIds)
        }
    }

    fun movePlaylistEntry(playlistId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            personalOrgRepository.movePlaylistEntry(playlistId, fromIndex, toIndex)
        }
    }

    fun appendPlaylistToQueue(playlistId: String) {
        val playlist = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val byId = latestDbTracks.associateBy { it.id }
        val playable = playlist.trackIds.mapNotNull { byId[it] }
        if (playable.isNotEmpty()) {
            playbackController.appendQueue(playable)
        }
    }

    fun cyclePlaybackSpeed() {
        val steps = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val current = _uiState.value.playbackSpeed
        val idx = steps.indexOfFirst { abs(it - current) < 0.05f }
        val next = steps[(idx + 1) % steps.size]
        playbackController.setPlaybackSpeed(next)
    }

    fun addExcludedFolderPattern(pattern: String) {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val updated = _uiState.value.excludedFolderPatterns + trimmed
            appPreferences.setExcludedFolderPatterns(updated)
            libraryRepository.startFullScan()
        }
    }

    fun removeExcludedFolderPattern(pattern: String) {
        viewModelScope.launch {
            val updated = _uiState.value.excludedFolderPatterns - pattern
            appPreferences.setExcludedFolderPatterns(updated)
            libraryRepository.startFullScan()
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            personalOrgRepository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            personalOrgRepository.deletePlaylist(playlistId)
        }
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            personalOrgRepository.clearPlayHistory()
        }
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        selectedStatsPeriod.value = period
    }

    fun setAudioEffectsBypass(enabled: Boolean) = audioEffectsManager.setBypass(enabled)

    fun setAudioEffectsAutoRoute(enabled: Boolean) = audioEffectsManager.setAutoApplyOnRouteChange(enabled)

    fun selectAudioProfile(profileId: String) = audioEffectsManager.selectProfile(profileId)

    fun selectAudioPreset(presetIndex: Int) = audioEffectsManager.selectPreset(presetIndex)

    fun updateAudioBandLevel(bandIndex: Int, levelMb: Int) =
        audioEffectsManager.updateBandLevel(bandIndex, levelMb)

    fun setAudioBassBoost(strength: Int) = audioEffectsManager.setBassBoostStrength(strength)

    fun resetActiveAudioProfile() = audioEffectsManager.resetActiveProfile()

    fun openMetadataEditor(trackId: String) {
        val track = _uiState.value.tracks.firstOrNull { it.id == trackId } ?: return
        val dbTrack = latestDbTracks.firstOrNull { it.id == trackId }
        val capability = embeddedMetadataWriter.capabilityFor(
            mimeType = dbTrack?.mimeType,
            filePathOrName = dbTrack?.relativePath ?: dbTrack?.primaryUri ?: track.filePath
        )
        _uiState.update {
            it.copy(
                metadataDraft = MetadataDraft(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    albumArtist = track.albumArtist,
                    trackNumber = track.trackNumber.toString(),
                    discNumber = track.discNumber?.toString().orEmpty(),
                    year = track.year.toString(),
                    filePath = track.filePath,
                    writeToEmbeddedFile = capability.embeddedWriteSupported,
                    embeddedWriteSupported = capability.embeddedWriteSupported,
                    formatCapabilityNote = capability.note
                ),
                metadataWriteStatus = MetadataWriteStatus.Idle
            )
        }
    }

    fun updateMetadataDraft(transform: (MetadataDraft) -> MetadataDraft) {
        _uiState.update { state ->
            val draft = state.metadataDraft ?: return@update state
            state.copy(
                metadataDraft = transform(draft),
                metadataWriteStatus = MetadataWriteStatus.Idle
            )
        }
    }

    fun saveMetadataDraft() {
        val draft = _uiState.value.metadataDraft ?: return
        if (draft.title.isBlank()) {
            _uiState.update {
                it.copy(
                    metadataWriteStatus = MetadataWriteStatus.Failed(
                        message = "Track title cannot be empty.",
                        originalFileIntact = true
                    )
                )
            }
            return
        }

        val cleanTitle = draft.title.trim()
        val cleanArtist = draft.artist.trim().ifEmpty { null }
        val cleanAlbum = draft.album.trim().ifEmpty { null }
        val cleanAlbumArtist = draft.albumArtist.trim().ifEmpty { null }
        val cleanTrackNum = draft.trackNumber.trim().toIntOrNull()?.takeIf { it > 0 }
        val cleanDiscNum = draft.discNumber.trim().toIntOrNull()?.takeIf { it > 0 }
        val cleanYear = draft.year.trim().toIntOrNull()?.takeIf { it > 0 }

        _uiState.update { it.copy(metadataWriteStatus = MetadataWriteStatus.Saving) }

        viewModelScope.launch {
            if (!draft.writeToEmbeddedFile) {
                libraryRepository.saveUserMetadataOverride(
                    trackId = draft.trackId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    albumArtist = cleanAlbumArtist,
                    trackNumber = cleanTrackNum,
                    year = cleanYear,
                    discNumber = cleanDiscNum
                )
                _uiState.update {
                    it.copy(
                        metadataWriteStatus = MetadataWriteStatus.Verified(
                            embeddedFileWritten = false,
                            details = listOf("Library index updated; source audio file left untouched.")
                        )
                    )
                }
                return@launch
            }

            val dbTrack = latestDbTracks.firstOrNull { it.id == draft.trackId }
            val outcome = embeddedMetadataWriter.writeEmbeddedTags(
                trackId = draft.trackId,
                uriString = dbTrack?.primaryUri,
                mimeType = dbTrack?.mimeType,
                filePathHint = dbTrack?.relativePath ?: draft.filePath,
                fields = EditableMetadataFields(
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    albumArtist = cleanAlbumArtist,
                    trackNumber = cleanTrackNum,
                    year = cleanYear,
                    discNumber = cleanDiscNum
                )
            )

            when (outcome) {
                is MetadataWriteOutcome.Verified -> {
                    libraryRepository.saveUserMetadataOverride(
                        trackId = draft.trackId,
                        title = cleanTitle,
                        artist = cleanArtist,
                        album = cleanAlbum,
                        albumArtist = cleanAlbumArtist,
                        trackNumber = cleanTrackNum,
                        year = cleanYear,
                        discNumber = cleanDiscNum
                    )
                    val summaryLines = outcome.fieldResults
                        .filter { it.expected != null }
                        .map { "${it.field}: ${it.actual ?: "cleared"}" }
                    _uiState.update {
                        it.copy(
                            metadataWriteStatus = MetadataWriteStatus.Verified(
                                embeddedFileWritten = true,
                                details = summaryLines
                            )
                        )
                    }
                }
                is MetadataWriteOutcome.NeedsWritePermission -> {
                    _pendingWritePermission.value = outcome.intentSender
                }
                is MetadataWriteOutcome.Unsupported -> {
                    _uiState.update {
                        it.copy(
                            metadataWriteStatus = MetadataWriteStatus.Failed(
                                message = outcome.message,
                                originalFileIntact = true
                            )
                        )
                    }
                }
                is MetadataWriteOutcome.Failed -> {
                    _uiState.update {
                        it.copy(
                            metadataWriteStatus = MetadataWriteStatus.Failed(
                                message = outcome.message,
                                originalFileIntact = outcome.originalFileIntact,
                                recoveryInstruction = outcome.recoveryInstruction
                            )
                        )
                    }
                }
            }
        }
    }

    fun onWritePermissionResult(granted: Boolean) {
        _pendingWritePermission.value = null
        if (granted) {
            saveMetadataDraft()
        } else {
            _uiState.update {
                it.copy(
                    metadataWriteStatus = MetadataWriteStatus.Failed(
                        message = "Write permission was declined by the user.",
                        originalFileIntact = true,
                        recoveryInstruction = "Turn off \"Write embedded tags to file\" to save library-only edits."
                    )
                )
            }
        }
    }

    fun toggleScan() {
        if (_uiState.value.scanStatus.isScanning) {
            libraryRepository.cancelScan()
        } else {
            libraryRepository.startFullScan()
        }
    }

    private data class ExtrasSnapshot(
        val effects: AudioEffectsState,
        val namedQueues: List<NamedQueueEntity>,
        val selectedQueueId: String,
        val sleepTimer: SleepTimerMode,
        val mediaVolume: Float
    )

    private fun nextQueueLetter(existing: List<NamedQueueEntity>): String {
        val usedNames = existing.map { it.name.trim().uppercase() }.toSet()
        for (ch in 'A'..'Z') {
            val candidate = ch.toString()
            if (candidate !in usedNames) return candidate
        }
        return "Queue ${existing.size + 1}"
    }

    private fun syncActiveNamedQueueIfNeeded(
        existing: List<NamedQueueEntity>,
        playbackQueueIds: List<String>,
        currentTrackId: String
    ) {
        if (playbackQueueIds.isEmpty()) return
        val serialized = PlaybackPolicy.serializeTrackIds(playbackQueueIds)
        val currentIdx = playbackQueueIds.indexOf(currentTrackId).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        if (existing.isEmpty()) {
            viewModelScope.launch {
                queueDao.upsertQueue(
                    NamedQueueEntity(
                        id = NamedQueueEntity.DEFAULT_QUEUE_ID,
                        name = NamedQueueEntity.DEFAULT_QUEUE_NAME,
                        trackIdsSerialized = serialized,
                        currentIndex = currentIdx,
                        isActive = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            return
        }
        val active = existing.firstOrNull { it.isActive } ?: existing.first()
        if (active.trackIdsSerialized != serialized || active.currentIndex != currentIdx || !active.isActive) {
            viewModelScope.launch {
                queueDao.upsertQueue(
                    active.copy(
                        trackIdsSerialized = serialized,
                        currentIndex = currentIdx,
                        isActive = true,
                        updatedAt = now
                    )
                )
            }
        }
    }

    private data class CoreSnapshot(
        val prefs: com.choom.app.core.datastore.AppPreferencesState,
        val tracks: List<TrackWithPrimaryLocation>,
        val sources: List<SourceWithCount>,
        val scan: com.choom.app.library.LibraryScanState,
        val playback: PlaybackSnapshot
    )

    private data class OrgSnapshot(
        val playlists: List<PlaylistWithTracks>,
        val recentIds: List<String>,
        val period: StatsPeriod,
        val totalListeningMs: Long,
        val topTrackStats: List<TrackPlayStats>,
        val completedPlaysCount: Int
    )

    private fun TrackWithPrimaryLocation.toUiTrack(fallbackIndex: Int): UiTrack {
        val codec = AudioFormatSupport.deriveCodecLabel(mimeType, relativePath ?: primaryUri)
        val sizeMb = if (fileSizeBytes > 0L) {
            String.format(java.util.Locale.US, "%.1f MB", fileSizeBytes / (1024.0 * 1024.0))
        } else {
            "Unknown size"
        }
        return UiTrack(
            id = id,
            trackNumber = trackNumber ?: fallbackIndex,
            title = title,
            artist = artist ?: "Unknown artist",
            album = album ?: "Unknown album",
            albumArtist = albumArtist ?: artist ?: "Unknown artist",
            year = year ?: 0,
            durationMs = durationMs,
            durationLabel = AudioFormatSupport.formatDuration(durationMs),
            codecLabel = codec,
            technicalDetail = "$codec · $sizeMb",
            filePath = relativePath ?: primaryUri ?: "Unavailable path",
            sourceLabel = sourceLabel ?: "Local source",
            artworkSeed = abs((album ?: title).hashCode()) % 100 + 1,
            isFavorite = isFavorite,
            isUnavailable = availability != TrackAvailability.AVAILABLE,
            artworkUri = primaryUri,
            discNumber = discNumber
        )
    }

    private fun SourceWithCount.toUiFolder(): UiStorageFolder = UiStorageFolder(
        id = id,
        name = label,
        path = treeUri ?: "MediaStore shared audio",
        sourceType = type,
        availability = availability,
        trackCount = trackCount,
        note = when (availability) {
            SourceAvailability.PERMISSION_REQUIRED -> "Grant audio storage permission to scan MediaStore."
            SourceAvailability.REVOKED -> "Folder permission revoked. Tap Authorize folder to reconnect."
            SourceAvailability.DETACHED -> "Storage detached. Playlists and history remain preserved."
            SourceAvailability.AVAILABLE -> null
        }
    )

    private fun deriveAlbums(tracks: List<UiTrack>): List<UiAlbum> =
        tracks.groupBy { it.album }
            .entries
            .map { (albumName, albumTracks) ->
                val totalMs = albumTracks.sumOf { it.durationMs }
                val first = albumTracks.first()
                UiAlbum(
                    id = "alb-${abs(albumName.hashCode())}",
                    title = albumName,
                    artist = first.albumArtist,
                    year = first.year,
                    trackCount = albumTracks.size,
                    totalDurationLabel = AudioFormatSupport.formatDuration(totalMs),
                    artworkSeed = first.artworkSeed,
                    artworkUri = first.artworkUri
                )
            }
            .sortedBy { it.title }

    private fun deriveArtists(tracks: List<UiTrack>): List<UiArtist> {
        val grouped = linkedMapOf<String, Pair<String, MutableList<UiTrack>>>()
        tracks.forEach { track ->
            ArtistParser.splitArtists(track.artist).forEach { artistName ->
                val key = artistName.lowercase()
                val entry = grouped.getOrPut(key) { artistName to mutableListOf() }
                entry.second.add(track)
            }
        }
        return grouped.values
            .map { (artistName, artistTracks) ->
                val albumCount = artistTracks.map { it.album }.distinct().size
                val first = artistTracks.first()
                UiArtist(
                    id = "art-${abs(artistName.lowercase().hashCode())}",
                    name = artistName,
                    albumCount = albumCount,
                    trackCount = artistTracks.size,
                    artworkSeed = first.artworkSeed,
                    artworkUri = first.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }
}

private object SampleCatalog {
    val tracks = listOf(
        UiTrack(
            id = "trk-1",
            trackNumber = 1,
            title = "Midnight Signal",
            artist = "Analog Youth",
            album = "Analog Echoes",
            albumArtist = "Analog Youth",
            year = 2025,
            durationMs = 222_000L,
            durationLabel = "03:42",
            codecLabel = "FLAC",
            technicalDetail = "FLAC · 24-bit / 48 kHz · 1,842 kbps",
            filePath = "/storage/emulated/0/Music/Analog Youth/01 Midnight Signal.flac",
            sourceLabel = "Internal Music",
            artworkSeed = 11,
            isFavorite = true
        ),
        UiTrack(
            id = "trk-2",
            trackNumber = 2,
            title = "Sodium Vapor",
            artist = "Kestrel & Tape",
            album = "After Hours Transit",
            albumArtist = "Kestrel & Tape",
            year = 2024,
            durationMs = 255_000L,
            durationLabel = "04:15",
            codecLabel = "OPUS",
            technicalDetail = "Opus · 48 kHz · 192 kbps",
            filePath = "/storage/3F1A-9C20/Music/Sodium Vapor.opus",
            sourceLabel = "SD Card",
            artworkSeed = 22
        ),
        UiTrack(
            id = "trk-3",
            trackNumber = 3,
            title = "Copper Patch",
            artist = "Mira Solis",
            album = "Modular Studies",
            albumArtist = "Mira Solis",
            year = 2025,
            durationMs = 198_000L,
            durationLabel = "03:18",
            codecLabel = "FLAC",
            technicalDetail = "FLAC · 16-bit / 44.1 kHz · 964 kbps",
            filePath = "/storage/emulated/0/Music/Modular Studies/03 Copper Patch.flac",
            sourceLabel = "Internal Music",
            artworkSeed = 33,
            isFavorite = true
        ),
        UiTrack(
            id = "trk-4",
            trackNumber = 4,
            title = "Rainy Rooftops",
            artist = "Northbound Unit",
            album = "Station Eleven",
            albumArtist = "Northbound Unit",
            year = 2023,
            durationMs = 274_000L,
            durationLabel = "04:34",
            codecLabel = "MP3",
            technicalDetail = "MP3 · 44.1 kHz · 320 kbps CBR",
            filePath = "/storage/emulated/0/Music/Station Eleven/04 Rainy Rooftops.mp3",
            sourceLabel = "Internal Music",
            artworkSeed = 44
        ),
        UiTrack(
            id = "trk-5",
            trackNumber = 5,
            title = "Concrete Reverb",
            artist = "Analog Youth",
            album = "Analog Echoes",
            albumArtist = "Analog Youth",
            year = 2025,
            durationMs = 209_000L,
            durationLabel = "03:29",
            codecLabel = "WAV",
            technicalDetail = "WAV · 16-bit / 44.1 kHz · 1,411 kbps",
            filePath = "/storage/3F1A-9C20/Music/Concrete Reverb.wav",
            sourceLabel = "SD Card",
            artworkSeed = 55
        ),
        UiTrack(
            id = "trk-6",
            trackNumber = 6,
            title = "Substation Nine",
            artist = "Hana Kuroda",
            album = "Night Shift Logs",
            albumArtist = "Hana Kuroda",
            year = 2026,
            durationMs = 241_000L,
            durationLabel = "04:01",
            codecLabel = "M4A",
            technicalDetail = "AAC-LC · 44.1 kHz · 256 kbps",
            filePath = "/storage/emulated/0/Music/Night Shift Logs/06 Substation Nine.m4a",
            sourceLabel = "Internal Music",
            artworkSeed = 66
        )
    )

    val albums = listOf(
        UiAlbum("alb-1", "Analog Echoes", "Analog Youth", 2025, 11, "41:18", 11),
        UiAlbum("alb-2", "After Hours Transit", "Kestrel & Tape", 2024, 9, "36:42", 22)
    )

    val artists = listOf(
        UiArtist("art-1", "Analog Youth", 3, 28, 11),
        UiArtist("art-2", "Kestrel & Tape", 2, 19, 22)
    )

    val playlists = listOf(
        UiPlaylist(
            id = "pl-1",
            name = "Late Night Desk",
            description = "Warm analog electronics and quiet breaks",
            trackIds = listOf("trk-1", "trk-3", "trk-6"),
            artworkSeed = 11
        )
    )

    val folders = listOf(
        UiStorageFolder(
            id = "src-mediastore",
            name = "Internal Music (MediaStore)",
            path = "/storage/emulated/0/Music",
            sourceType = SourceType.MEDIA_STORE,
            availability = SourceAvailability.AVAILABLE,
            trackCount = 914
        )
    )

    val rawLrc = """
        [00:00.00]Tape reels settle into steady speed
        [00:34.00]Streetlamps hum across the wet concrete
        [01:18.00]Dial in the signal before the static clears
        [01:56.00]Every frequency holds its place in the room
        [02:38.00]No clouds overhead, just copper and clean air
        [03:16.00]Hold the last chord until the meter rests
    """.trimIndent()
}
