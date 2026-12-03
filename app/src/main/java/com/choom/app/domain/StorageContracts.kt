package com.choom.app.domain

import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackId
import kotlinx.coroutines.flow.Flow

/**
 * Pure domain representation of an audio item discovered from MediaStore or SAF.
 */
data class DiscoveredAudioItem(
    val sourceId: String,
    val contentUri: String,
    val relativePath: String?,
    val displayName: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val durationMs: Long,
    val mimeType: String?,
    val fileSizeBytes: Long,
    val lastModifiedMs: Long,
    val contentFingerprint: String? = null,
    val year: Int? = null
)

sealed interface SourceScanResult {
    data class Success(val items: List<DiscoveredAudioItem>) : SourceScanResult
    data class PartialFailure(
        val items: List<DiscoveredAudioItem>,
        val errorCount: Int,
        val message: String
    ) : SourceScanResult
    data class Unavailable(val availability: SourceAvailability, val reason: String) : SourceScanResult
}

/**
 * Phase 1 contract for MediaStore and SAF audio sources.
 */
interface StorageSource {
    val sourceId: String
    val sourceType: SourceType
    suspend fun checkAvailability(): SourceAvailability
    fun scan(): Flow<SourceScanResult>
}

/**
 * Signals used to reconcile a discovered item against existing tracks without relying on URI alone.
 */
data class TrackIdentitySignals(
    val trackId: TrackId,
    val sourceId: String,
    val contentUri: String,
    val relativePath: String?,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val contentFingerprint: String?
)

sealed interface ReconciliationDecision {
    data class MatchExisting(val trackId: TrackId, val updatedUri: String) : ReconciliationDecision
    data class CreateNew(val newTrackId: TrackId) : ReconciliationDecision
}

/**
 * Phase 1 contract for reconciling discovered audio items with immutable TrackIds.
 */
interface TrackReconciler {
    fun reconcile(
        discovered: DiscoveredAudioItem,
        existingByUri: TrackIdentitySignals?,
        candidates: List<TrackIdentitySignals>
    ): ReconciliationDecision
}
