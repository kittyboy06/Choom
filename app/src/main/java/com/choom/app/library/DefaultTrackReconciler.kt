package com.choom.app.library

import com.choom.app.core.model.TrackId
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.ReconciliationDecision
import com.choom.app.domain.TrackIdentitySignals
import com.choom.app.domain.TrackReconciler
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Reconciles discovered audio files against existing tracks without relying on URI alone,
 * and never merges solely by title (docs/features/library-and-scanning.md).
 */
@Singleton
class DefaultTrackReconciler @Inject constructor() : TrackReconciler {

    override fun reconcile(
        discovered: DiscoveredAudioItem,
        existingByUri: TrackIdentitySignals?,
        candidates: List<TrackIdentitySignals>
    ): ReconciliationDecision {
        if (existingByUri != null) {
            return ReconciliationDecision.MatchExisting(
                trackId = existingByUri.trackId,
                updatedUri = discovered.contentUri
            )
        }

        val discoveredFingerprint = discovered.contentFingerprint?.takeIf { it.isNotBlank() }
        if (discoveredFingerprint != null) {
            candidates.firstOrNull { it.contentFingerprint == discoveredFingerprint }?.let { match ->
                return ReconciliationDecision.MatchExisting(
                    trackId = match.trackId,
                    updatedUri = discovered.contentUri
                )
            }
        }

        val discoveredTitle = AudioFormatSupport.resolveDisplayTitle(discovered.title, discovered.displayName)
            .normalizeSignal()
        val discoveredArtist = discovered.artist?.normalizeSignal()
        val discoveredFileName = discovered.displayName.normalizeSignal()

        val strongMatch = candidates.firstOrNull { candidate ->
            val sizeMatches = discovered.fileSizeBytes > 0L &&
                candidate.fileSizeBytes == discovered.fileSizeBytes
            val durationMatches = discovered.durationMs > 0L &&
                candidate.durationMs > 0L &&
                abs(candidate.durationMs - discovered.durationMs) <= DURATION_TOLERANCE_MS
            if (!sizeMatches || !durationMatches) return@firstOrNull false

            val candidateTitle = candidate.title.normalizeSignal()
            val titleMatches = discoveredTitle.isNotEmpty() && candidateTitle == discoveredTitle
            if (!titleMatches) return@firstOrNull false

            val candidateArtist = candidate.artist?.normalizeSignal()
            val artistAgrees = when {
                !discoveredArtist.isNullOrEmpty() && !candidateArtist.isNullOrEmpty() ->
                    discoveredArtist == candidateArtist
                else -> {
                    val candidateFileName = candidate.relativePath
                        ?.substringAfterLast('/')
                        ?.normalizeSignal()
                    !candidateFileName.isNullOrEmpty() && candidateFileName == discoveredFileName
                }
            }

            artistAgrees
        }

        return if (strongMatch != null) {
            ReconciliationDecision.MatchExisting(
                trackId = strongMatch.trackId,
                updatedUri = discovered.contentUri
            )
        } else {
            ReconciliationDecision.CreateNew(TrackId.generate())
        }
    }

    private fun String.normalizeSignal(): String =
        trim().lowercase(Locale.ROOT)

    companion object {
        private const val DURATION_TOLERANCE_MS = 1_500L
    }
}
