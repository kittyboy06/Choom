package com.choom.app.domain

import com.choom.app.core.model.TrackId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic contract fixtures for Phase 1 TrackReconciler implementations.
 */
class TrackIdentityContractTest {

    private class FakeContractReconciler : TrackReconciler {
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
            val relocatedMatch = candidates.firstOrNull { candidate ->
                candidate.fileSizeBytes == discovered.fileSizeBytes &&
                    candidate.durationMs == discovered.durationMs &&
                    candidate.title == (discovered.title ?: discovered.displayName)
            }
            return if (relocatedMatch != null) {
                ReconciliationDecision.MatchExisting(
                    trackId = relocatedMatch.trackId,
                    updatedUri = discovered.contentUri
                )
            } else {
                ReconciliationDecision.CreateNew(TrackId.generate())
            }
        }
    }

    private val reconciler: TrackReconciler = FakeContractReconciler()

    @Test
    fun `exact URI match preserves immutable TrackId`() {
        val stableId = TrackId("track-001")
        val existing = TrackIdentitySignals(
            trackId = stableId,
            sourceId = "mediastore",
            contentUri = "content://media/external/audio/media/42",
            relativePath = "Music/Artist/Song.flac",
            title = "Song",
            artist = "Artist",
            album = "Album",
            durationMs = 215_000L,
            fileSizeBytes = 24_000_000L,
            contentFingerprint = null
        )
        val discovered = DiscoveredAudioItem(
            sourceId = "mediastore",
            contentUri = "content://media/external/audio/media/42",
            relativePath = "Music/Artist/Song.flac",
            displayName = "Song.flac",
            title = "Song",
            artist = "Artist",
            album = "Album",
            albumArtist = null,
            trackNumber = 1,
            discNumber = 1,
            durationMs = 215_000L,
            mimeType = "audio/flac",
            fileSizeBytes = 24_000_000L,
            lastModifiedMs = 1_700_000_000L
        )

        val decision = reconciler.reconcile(discovered, existingByUri = existing, candidates = listOf(existing))
        assertEquals(ReconciliationDecision.MatchExisting(stableId, discovered.contentUri), decision)
    }

    @Test
    fun `relocated file with new URI preserves immutable TrackId`() {
        val stableId = TrackId("track-002")
        val existing = TrackIdentitySignals(
            trackId = stableId,
            sourceId = "saf-sd",
            contentUri = "content://com.android.externalstorage.documents/tree/1234/document/old",
            relativePath = "Music/Old/Track.mp3",
            title = "Track",
            artist = "Artist",
            album = "Album",
            durationMs = 180_000L,
            fileSizeBytes = 7_200_000L,
            contentFingerprint = null
        )
        val moved = DiscoveredAudioItem(
            sourceId = "saf-sd",
            contentUri = "content://com.android.externalstorage.documents/tree/1234/document/new",
            relativePath = "Music/New/Track.mp3",
            displayName = "Track.mp3",
            title = "Track",
            artist = "Artist",
            album = "Album",
            albumArtist = null,
            trackNumber = 2,
            discNumber = 1,
            durationMs = 180_000L,
            mimeType = "audio/mpeg",
            fileSizeBytes = 7_200_000L,
            lastModifiedMs = 1_700_001_000L
        )

        val decision = reconciler.reconcile(moved, existingByUri = null, candidates = listOf(existing))
        assertEquals(ReconciliationDecision.MatchExisting(stableId, moved.contentUri), decision)
    }

    @Test
    fun `unmatched discovery generates fresh immutable TrackId`() {
        val discovered = DiscoveredAudioItem(
            sourceId = "mediastore",
            contentUri = "content://media/external/audio/media/99",
            relativePath = "Music/NewSong.ogg",
            displayName = "NewSong.ogg",
            title = "NewSong",
            artist = "NewArtist",
            album = null,
            albumArtist = null,
            trackNumber = null,
            discNumber = null,
            durationMs = 123_000L,
            mimeType = "audio/ogg",
            fileSizeBytes = 3_100_000L,
            lastModifiedMs = 1_700_002_000L
        )

        val decision = reconciler.reconcile(discovered, existingByUri = null, candidates = emptyList())
        assertTrue(decision is ReconciliationDecision.CreateNew)
        val created = decision as ReconciliationDecision.CreateNew
        assertNotEquals("", created.newTrackId.value)
    }
}
