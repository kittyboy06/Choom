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
    val isUnavailable: Boolean = false,
    val artworkUri: String? = null,
    val discNumber: Int? = null
)

data class UiAlbum(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationLabel: String,
    val artworkSeed: Int,
    val artworkUri: String? = null
)

data class UiArtist(
    val id: String,
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val artworkSeed: Int,
    val artworkUri: String? = null
)

data class UiPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val trackIds: List<String>,
    val artworkSeed: Int,
    val entryIds: List<Pair<String, String>> = emptyList(),
    val artworkUri: String? = null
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
    val writeToEmbeddedFile: Boolean = true,
    val embeddedWriteSupported: Boolean = true,
    val formatCapabilityNote: String = "",
    val discNumber: String = ""
)

sealed interface MetadataWriteStatus {
    data object Idle : MetadataWriteStatus
    data object Saving : MetadataWriteStatus
    data class Verified(
        val embeddedFileWritten: Boolean = false,
        val details: List<String> = emptyList()
    ) : MetadataWriteStatus
    data class Failed(
        val message: String,
        val originalFileIntact: Boolean,
        val recoveryInstruction: String? = null
    ) : MetadataWriteStatus
}

data class UiTrackStat(
    val track: UiTrack,
    val playCount: Int,
    val totalListenedMs: Long
)

data class UiAggregateStat(
    val name: String,
    val playCount: Int,
    val totalListenedMs: Long
)

data class ScanStatus(
    val sourceLabel: String,
    val scannedCount: Int,
    val totalCount: Int,
    val skippedCount: Int,
    val isScanning: Boolean
)

data class UiNamedQueue(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val currentIndex: Int = 0,
    val isActive: Boolean = false
)

sealed interface SleepTimerMode {
    data object Off : SleepTimerMode
    data class Countdown(val remainingSeconds: Int) : SleepTimerMode
    data object EndOfTrack : SleepTimerMode
}

object ArtistParser {
    fun splitArtists(rawArtist: String?): List<String> {
        val parts = rawArtist.orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.isEmpty()) return listOf("Unknown artist")
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (part in parts) {
            if (seen.add(part.lowercase())) {
                result += part
            }
        }
        return result
    }
}
