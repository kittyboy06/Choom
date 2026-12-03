package com.choom.app.library

import com.choom.app.core.model.TrackId
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.ReconciliationDecision
import com.choom.app.domain.TrackIdentitySignals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultTrackReconcilerTest {

    private val reconciler = DefaultTrackReconciler()

    @Test
    fun `exact uri match preserves immutable TrackId`() {
        val existingId = TrackId("id-exact")
        val existing = sampleSignals(existingId, "mediastore", "content://media/1", "Signal", "Analog Youth")
        val discovered = sampleDiscovered("mediastore", "content://media/1", "Signal", "Analog Youth")

        val result = reconciler.reconcile(discovered, existingByUri = existing, candidates = listOf(existing))
        assertEquals(ReconciliationDecision.MatchExisting(existingId, "content://media/1"), result)
    }

    @Test
    fun `relocated or cross-source duplicate matches by strong metadata and size signals`() {
        val existingId = TrackId("id-relocated")
        val existing = sampleSignals(existingId, "mediastore", "content://media/10", "Signal", "Analog Youth")
        val movedSaf = sampleDiscovered("saf-sd", "content://saf/tree/doc/99", "Signal", "Analog Youth")

        val result = reconciler.reconcile(movedSaf, existingByUri = null, candidates = listOf(existing))
        assertEquals(ReconciliationDecision.MatchExisting(existingId, "content://saf/tree/doc/99"), result)
    }

    @Test
    fun `tracks sharing only title are never merged`() {
        val existing = sampleSignals(
            trackId = TrackId("id-a"),
            sourceId = "mediastore",
            uri = "content://media/1",
            title = "Intro",
            artist = "Artist A",
            durationMs = 95_000L,
            sizeBytes = 3_000_000L
        )
        val otherTrack = sampleDiscovered(
            sourceId = "mediastore",
            uri = "content://media/2",
            title = "Intro",
            artist = "Artist B",
            durationMs = 140_000L,
            sizeBytes = 5_200_000L
        )

        val result = reconciler.reconcile(otherTrack, existingByUri = null, candidates = listOf(existing))
        assertTrue(result is ReconciliationDecision.CreateNew)
    }

    private fun sampleSignals(
        trackId: TrackId,
        sourceId: String,
        uri: String,
        title: String,
        artist: String,
        durationMs: Long = 222_000L,
        sizeBytes: Long = 24_000_000L
    ) = TrackIdentitySignals(
        trackId = trackId,
        sourceId = sourceId,
        contentUri = uri,
        relativePath = "Music/$title.flac",
        title = title,
        artist = artist,
        album = "Album",
        durationMs = durationMs,
        fileSizeBytes = sizeBytes,
        contentFingerprint = null
    )

    private fun sampleDiscovered(
        sourceId: String,
        uri: String,
        title: String,
        artist: String,
        durationMs: Long = 222_000L,
        sizeBytes: Long = 24_000_000L
    ) = DiscoveredAudioItem(
        sourceId = sourceId,
        contentUri = uri,
        relativePath = "Music/Moved/$title.flac",
        displayName = "$title.flac",
        title = title,
        artist = artist,
        album = "Album",
        albumArtist = artist,
        trackNumber = 1,
        discNumber = 1,
        durationMs = durationMs,
        mimeType = "audio/flac",
        fileSizeBytes = sizeBytes,
        lastModifiedMs = 1_700_000_000L
    )
}
