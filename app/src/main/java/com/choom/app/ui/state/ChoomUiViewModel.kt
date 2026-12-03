package com.choom.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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
    val currentTrack: UiTrack
        get() = tracks.firstOrNull { it.id == currentTrackId } ?: tracks.first()

    val playbackProgress: Float
        get() = if (currentTrack.durationMs > 0) {
            (playbackPositionMs.toFloat() / currentTrack.durationMs).coerceIn(0f, 1f)
        } else 0f
}

@HiltViewModel
class ChoomUiViewModel @Inject constructor(
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChoomAppUiState())
    val uiState: StateFlow<ChoomAppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferences.state.collect { prefs ->
                _uiState.update {
                    it.copy(
                        themeId = prefs.themeId,
                        onboardingSeen = prefs.onboardingSeen,
                        restoreQueueOnLaunch = prefs.restoreQueueOnLaunch,
                        artworkAmbienceEnabled = prefs.artworkAmbienceEnabled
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
        _uiState.update { state ->
            val updatedQueue = if (trackId in state.queueTrackIds) {
                state.queueTrackIds
            } else {
                listOf(trackId) + state.queueTrackIds
            }
            state.copy(
                currentTrackId = trackId,
                queueTrackIds = updatedQueue,
                isPlaying = true,
                playbackPositionMs = 0L
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun skipNext() {
        _uiState.update { state ->
            val queue = state.queueTrackIds
            if (queue.isEmpty()) return@update state
            val idx = queue.indexOf(state.currentTrackId)
            val nextId = queue[(idx + 1) % queue.size]
            state.copy(currentTrackId = nextId, playbackPositionMs = 0L, isPlaying = true)
        }
    }

    fun skipPrevious() {
        _uiState.update { state ->
            val queue = state.queueTrackIds
            if (queue.isEmpty()) return@update state
            val idx = queue.indexOf(state.currentTrackId)
            val prevIdx = if (idx <= 0) queue.lastIndex else idx - 1
            state.copy(currentTrackId = queue[prevIdx], playbackPositionMs = 0L, isPlaying = true)
        }
    }

    fun seekToFraction(fraction: Float) {
        _uiState.update { state ->
            val targetMs = (state.currentTrack.durationMs * fraction.coerceIn(0f, 1f)).toLong()
            val lyricIdx = state.lyrics.indexOfLast { it.timestampMs <= targetMs }.coerceAtLeast(0)
            state.copy(playbackPositionMs = targetMs, activeLyricIndex = lyricIdx)
        }
    }

    fun seekToLyric(index: Int) {
        _uiState.update { state ->
            val line = state.lyrics.getOrNull(index) ?: return@update state
            state.copy(
                playbackPositionMs = line.timestampMs,
                activeLyricIndex = index,
                isPlaying = true
            )
        }
    }

    fun toggleLyricsAutoFollow() {
        _uiState.update { it.copy(lyricsAutoFollow = !it.lyricsAutoFollow) }
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun toggleFavorite(trackId: String) {
        _uiState.update { state ->
            state.copy(
                tracks = state.tracks.map {
                    if (it.id == trackId) it.copy(isFavorite = !it.isFavorite) else it
                }
            )
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val mutable = state.queueTrackIds.toMutableList()
            if (fromIndex !in mutable.indices || toIndex !in mutable.indices) return@update state
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            state.copy(queueTrackIds = mutable)
        }
    }

    fun removeFromQueue(trackId: String) {
        _uiState.update { state ->
            if (state.queueTrackIds.size <= 1) return@update state
            val remaining = state.queueTrackIds.filterNot { it == trackId }
            val nextCurrent = if (state.currentTrackId == trackId) remaining.first() else state.currentTrackId
            state.copy(queueTrackIds = remaining, currentTrackId = nextCurrent)
        }
    }

    fun clearQueueExceptCurrent() {
        _uiState.update { state ->
            state.copy(queueTrackIds = listOf(state.currentTrackId))
        }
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
            val newPlaylist = UiPlaylist(
                id = "pl-${state.playlists.size + 1}",
                name = name.trim(),
                description = description.trim().ifEmpty { "Personal local playlist" },
                trackIds = listOf(state.currentTrackId),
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
                    filePath = track.filePath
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
        _uiState.update { state ->
            state.copy(
                tracks = state.tracks.map { track ->
                    if (track.id == draft.trackId) {
                        track.copy(
                            title = draft.title.trim(),
                            artist = draft.artist.trim().ifEmpty { track.artist },
                            album = draft.album.trim().ifEmpty { track.album },
                            albumArtist = draft.albumArtist.trim().ifEmpty { track.albumArtist },
                            trackNumber = draft.trackNumber.toIntOrNull() ?: track.trackNumber,
                            year = draft.year.toIntOrNull() ?: track.year
                        )
                    } else track
                },
                metadataWriteStatus = MetadataWriteStatus.Verified
            )
        }
    }

    fun toggleScanSimulation() {
        _uiState.update { state ->
            val nextScanning = !state.scanStatus.isScanning
            state.copy(
                scanStatus = state.scanStatus.copy(
                    isScanning = nextScanning,
                    scannedCount = if (nextScanning) 940 else state.scanStatus.totalCount
                )
            )
        }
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
        ),
        UiTrack(
            id = "trk-7",
            trackNumber = 7,
            title = "Ferrite Hum (Archive)",
            artist = "Kestrel & Tape",
            album = "After Hours Transit",
            albumArtist = "Kestrel & Tape",
            year = 2024,
            durationMs = 186_000L,
            durationLabel = "03:06",
            codecLabel = "FLAC",
            technicalDetail = "FLAC · 24-bit / 96 kHz",
            filePath = "/mnt/media_rw/usb_dac_drive/Ferrite Hum.flac",
            sourceLabel = "USB Drive",
            artworkSeed = 77,
            isUnavailable = true
        )
    )

    val albums = listOf(
        UiAlbum("alb-1", "Analog Echoes", "Analog Youth", 2025, 11, "41:18", 11),
        UiAlbum("alb-2", "After Hours Transit", "Kestrel & Tape", 2024, 9, "36:42", 22),
        UiAlbum("alb-3", "Modular Studies", "Mira Solis", 2025, 8, "29:54", 33),
        UiAlbum("alb-4", "Station Eleven", "Northbound Unit", 2023, 12, "48:10", 44),
        UiAlbum("alb-5", "Night Shift Logs", "Hana Kuroda", 2026, 10, "38:05", 66)
    )

    val artists = listOf(
        UiArtist("art-1", "Analog Youth", 3, 28, 11),
        UiArtist("art-2", "Kestrel & Tape", 2, 19, 22),
        UiArtist("art-3", "Mira Solis", 2, 16, 33),
        UiArtist("art-4", "Northbound Unit", 4, 41, 44),
        UiArtist("art-5", "Hana Kuroda", 1, 10, 66)
    )

    val playlists = listOf(
        UiPlaylist(
            id = "pl-1",
            name = "Late Night Desk",
            description = "Warm analog electronics and quiet breaks",
            trackIds = listOf("trk-1", "trk-3", "trk-6"),
            artworkSeed = 11
        ),
        UiPlaylist(
            id = "pl-2",
            name = "Lossless Reference",
            description = "24-bit FLAC and uncompressed WAV checks",
            trackIds = listOf("trk-1", "trk-3", "trk-5"),
            artworkSeed = 55
        ),
        UiPlaylist(
            id = "pl-3",
            name = "Transit Mix",
            description = "Offline commute rotation",
            trackIds = listOf("trk-2", "trk-4"),
            artworkSeed = 22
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
        ),
        UiStorageFolder(
            id = "src-sd",
            name = "SanDisk SD Archive (SAF)",
            path = "tree/3F1A-9C20:Music",
            sourceType = SourceType.SAF_TREE,
            availability = SourceAvailability.AVAILABLE,
            trackCount = 514
        ),
        UiStorageFolder(
            id = "src-usb",
            name = "USB Flash Library (SAF)",
            path = "tree/USB-DRIVE:Audio",
            sourceType = SourceType.SAF_TREE,
            availability = SourceAvailability.DETACHED,
            trackCount = 48,
            note = "Drive detached. Existing playlists and history remain preserved."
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
