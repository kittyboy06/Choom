package com.choom.app.ui.model

import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class SongSortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DURATION("Duration"),
    RECENT("Recently added")
}

enum class SearchCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

data class UiTrack(
    val id: String,
    val trackNumber: Int,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val year: Int,
    val durationMs: Long,
    val durationLabel: String,
    val codecLabel: String,
    val technicalDetail: String,
    val filePath: String,
    val sourceLabel: String,
    val artworkSeed: Int,
    val isFavorite: Boolean = false,
    val isUnavailable: Boolean = false
)

data class UiAlbum(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationLabel: String,
    val artworkSeed: Int
)

data class UiArtist(
    val id: String,
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val artworkSeed: Int
)

data class UiPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val trackIds: List<String>,
    val artworkSeed: Int
)

data class UiStorageFolder(
    val id: String,
    val name: String,
    val path: String,
    val sourceType: SourceType,
    val availability: SourceAvailability,
    val trackCount: Int,
    val note: String? = null
)

data class UiLyricLine(
    val timestampMs: Long,
    val timestampLabel: String,
    val text: String
)

data class MetadataDraft(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val trackNumber: String,
    val year: String,
    val filePath: String,
    val writeToEmbeddedFile: Boolean = true
)

sealed interface MetadataWriteStatus {
    data object Idle : MetadataWriteStatus
    data object Saving : MetadataWriteStatus
    data object Verified : MetadataWriteStatus
    data class Failed(val message: String, val originalFileIntact: Boolean) : MetadataWriteStatus
}

data class ScanStatus(
    val sourceLabel: String,
    val scannedCount: Int,
    val totalCount: Int,
    val skippedCount: Int,
    val isScanning: Boolean
)
