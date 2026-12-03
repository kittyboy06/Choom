package com.choom.app.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choom.app.core.database.dao.SourceWithCount
import com.choom.app.core.database.dao.TrackWithPrimaryLocation
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability
import com.choom.app.library.AudioFormatSupport
import com.choom.app.library.LibraryRepository
import com.choom.app.playback.PlaybackController
import com.choom.app.playback.PlaybackSnapshot
import com.choom.app.ui.model.MetadataDraft
import com.choom.app.ui.model.MetadataWriteStatus
import com.choom.app.ui.model.RepeatMode
import com.choom.app.ui.model.ScanStatus
import com.choom.app.ui.model.SearchCategory
import com.choom.app.ui.model.SongSortOption
import com.choom.app.ui.model.UiAlbum
import com.choom.app.ui.model.UiArtist
import com.choom.app.ui.model.UiLyricLine
import com.choom.app.ui.model.UiPlaylist
import com.choom.app.ui.model.UiStorageFolder
import com.choom.app.ui.model.UiTrack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

data class ChoomAppUiState(
    val themeId: ThemeId = ThemeId.CYBERPUNK,
    val onboardingSeen: Boolean = false,
    val restoreQueueOnLaunch: Boolean = true,
    val artworkAmbienceEnabled: Boolean = true,
    val tracks: List<UiTrack> = SampleCatalog.tracks,
    val albums: List<UiAlbum> = SampleCatalog.albums,
    val artists: List<UiArtist> = SampleCatalog.artists,
    val playlists: List<UiPlaylist> = SampleCatalog.playlists,
    val folders: List<UiStorageFolder> = SampleCatalog.folders,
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
    val recentSearches: List<String> = listOf("Midnight Signal", "FLAC", "Analog Youth", "Rainy Rooftops"),
    val lyrics: List<UiLyricLine> = SampleCatalog.lyrics,
    val lyricsAutoFollow: Boolean = true,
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
    val lastBackupLabel: String = "choom-backup-2026-12-01.json (412 KB)"
) {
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

@HiltViewModel
class ChoomUiViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController
) : ViewModel() {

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
            combine(
                appPreferences.state,
                libraryRepository.observeTracks(),
                libraryRepository.observeSources(),
                libraryRepository.scanState,
                playbackController.state
            ) { prefs, dbTracks, dbSources, scan, playback ->
                AppSnapshot(prefs, dbTracks, dbSources, scan, playback)
            }.collect { snapshot ->
                latestDbTracks = snapshot.tracks
                playbackController.updateCatalog(snapshot.tracks, snapshot.prefs.restoreQueueOnLaunch)

                val uiTracks = snapshot.tracks.mapIndexed { index, row ->
                    row.toUiTrack(index + 1)
                }
                val uiAlbums = deriveAlbums(uiTracks)
                val uiArtists = deriveArtists(uiTracks)
                val uiFolders = snapshot.sources.map { it.toUiFolder() }

                _uiState.update { prev ->
                    val playbackQueue = snapshot.playback.queueTrackIds
                    val resolvedQueue = playbackQueue
                        .filter { qId -> uiTracks.any { it.id == qId } }
                        .ifEmpty {
                            prev.queueTrackIds.filter { qId -> uiTracks.any { it.id == qId } }
                                .ifEmpty { uiTracks.take(25).map { it.id } }
                        }

                    val resolvedCurrentId = when {
                        snapshot.playback.currentTrackId.isNotEmpty() &&
                            uiTracks.any { it.id == snapshot.playback.currentTrackId } ->
                            snapshot.playback.currentTrackId
                        prev.currentTrackId.isNotEmpty() &&
                            uiTracks.any { it.id == prev.currentTrackId } ->
                            prev.currentTrackId
                        else -> uiTracks.firstOrNull()?.id.orEmpty()
                    }

                    prev.copy(
                        themeId = snapshot.prefs.themeId,
                        onboardingSeen = snapshot.prefs.onboardingSeen,
                        restoreQueueOnLaunch = snapshot.prefs.restoreQueueOnLaunch,
                        artworkAmbienceEnabled = snapshot.prefs.artworkAmbienceEnabled,
                        tracks = uiTracks,
                        albums = uiAlbums,
                        artists = uiArtists,
                        folders = uiFolders,
                        currentTrackId = resolvedCurrentId,
                        queueTrackIds = resolvedQueue,
                        isPlaying = snapshot.playback.isPlaying,
                        playbackPositionMs = snapshot.playback.positionMs,
                        shuffleEnabled = snapshot.playback.shuffleEnabled,
                        repeatMode = snapshot.playback.repeatMode,
                        outputRouteLabel = snapshot.playback.outputRouteLabel,
                        playbackError = snapshot.playback.playbackError,
                        scanStatus = ScanStatus(
                            sourceLabel = snapshot.scan.sourceLabel,
                            scannedCount = snapshot.scan.scannedCount,
                            totalCount = if (snapshot.scan.totalCount > 0) {
                                snapshot.scan.totalCount
                            } else {
                                uiTracks.size
                            },
                            skippedCount = snapshot.scan.skippedCount,
                            isScanning = snapshot.scan.isScanning
                        )
                    )
                }
            }
        }
    }

    fun selectTheme(themeId: ThemeId) {
        _uiState.update { it.copy(themeId = themeId) }
        viewModelScope.launch {
            appPreferences.setThemeId(themeId)
        }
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
            if (granted) {
                libraryRepository.startFullScan()
            }
        }
    }

    fun onSafTreeSelected(treeUri: Uri) {
        viewModelScope.launch {
            libraryRepository.addSafTreeSource(treeUri)
        }
    }

    fun setRestoreQueueOnLaunch(enabled: Boolean) {
        _uiState.update { it.copy(restoreQueueOnLaunch = enabled) }
        viewModelScope.launch {
            appPreferences.setRestoreQueueOnLaunch(enabled)
        }
    }

    fun setArtworkAmbienceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(artworkAmbienceEnabled = enabled) }
        viewModelScope.launch {
            appPreferences.setArtworkAmbienceEnabled(enabled)
        }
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
        val line = _uiState.value.lyrics.getOrNull(index) ?: return
        playbackController.seekTo(line.timestampMs)
        if (!_uiState.value.isPlaying) {
            playbackController.togglePlayPause()
        }
    }

    fun retryPlayback() = playbackController.retryCurrent()

    fun dismissPlaybackError() = playbackController.dismissError()

    fun toggleLyricsAutoFollow() {
        _uiState.update { it.copy(lyricsAutoFollow = !it.lyricsAutoFollow) }
    }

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
        viewModelScope.launch {
            libraryRepository.toggleFavorite(trackId, nextFav)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playbackController.moveQueueItem(fromIndex, toIndex)
    }

    fun removeFromQueue(trackId: String) {
        playbackController.removeFromQueue(trackId)
    }

    fun clearQueueExceptCurrent() {
        playbackController.clearUpcoming()
    }

    fun setSongSort(option: SongSortOption) {
        _uiState.update { it.copy(songSort = option) }
    }

    fun toggleFavoritesFilter() {
        _uiState.update { it.copy(showFavoritesOnly = !it.showFavoritesOnly) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchCategory(category: SearchCategory) {
        _uiState.update { it.copy(searchCategory = category) }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        _uiState.update { state ->
            val seedTrack = state.currentTrackId.takeIf { it.isNotEmpty() }?.let { listOf(it) }.orEmpty()
            val newPlaylist = UiPlaylist(
                id = "pl-${state.playlists.size + 1}",
                name = name.trim(),
                description = description.trim().ifEmpty { "Personal local playlist" },
                trackIds = seedTrack,
                artworkSeed = (name.hashCode() and 0xFF) + 1
            )
            state.copy(playlists = listOf(newPlaylist) + state.playlists)
        }
    }

    fun openMetadataEditor(trackId: String) {
        val track = _uiState.value.tracks.firstOrNull { it.id == trackId } ?: return
        _uiState.update {
            it.copy(
                metadataDraft = MetadataDraft(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    albumArtist = track.albumArtist,
                    trackNumber = track.trackNumber.toString(),
                    year = track.year.toString(),
                    filePath = track.filePath,
                    writeToEmbeddedFile = false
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
        viewModelScope.launch {
            libraryRepository.saveUserMetadataOverride(
                trackId = draft.trackId,
                title = draft.title.trim(),
                artist = draft.artist.trim().ifEmpty { null },
                album = draft.album.trim().ifEmpty { null },
                albumArtist = draft.albumArtist.trim().ifEmpty { null },
                trackNumber = draft.trackNumber.toIntOrNull(),
                year = draft.year.toIntOrNull()
            )
            _uiState.update { it.copy(metadataWriteStatus = MetadataWriteStatus.Verified) }
        }
    }

    fun toggleScan() {
        if (_uiState.value.scanStatus.isScanning) {
            libraryRepository.cancelScan()
        } else {
            libraryRepository.startFullScan()
        }
    }

    private data class AppSnapshot(
        val prefs: com.choom.app.core.datastore.AppPreferencesState,
        val tracks: List<TrackWithPrimaryLocation>,
        val sources: List<SourceWithCount>,
        val scan: com.choom.app.library.LibraryScanState,
        val playback: PlaybackSnapshot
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
            isUnavailable = availability != TrackAvailability.AVAILABLE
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
                    artworkSeed = first.artworkSeed
                )
            }
            .sortedBy { it.title }

    private fun deriveArtists(tracks: List<UiTrack>): List<UiArtist> =
        tracks.groupBy { it.artist }
            .entries
            .map { (artistName, artistTracks) ->
                val albumCount = artistTracks.map { it.album }.distinct().size
                UiArtist(
                    id = "art-${abs(artistName.hashCode())}",
                    name = artistName,
                    albumCount = albumCount,
                    trackCount = artistTracks.size,
                    artworkSeed = artistTracks.first().artworkSeed
                )
            }
            .sortedBy { it.name }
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

    val lyrics = listOf(
        UiLyricLine(0L, "00:00", "Tape reels settle into steady speed"),
        UiLyricLine(34_000L, "00:34", "Streetlamps hum across the wet concrete"),
        UiLyricLine(78_000L, "01:18", "Dial in the signal before the static clears"),
        UiLyricLine(116_000L, "01:56", "Every frequency holds its place in the room"),
        UiLyricLine(158_000L, "02:38", "No clouds overhead, just copper and clean air"),
        UiLyricLine(196_000L, "03:16", "Hold the last chord until the meter rests")
    )
}
