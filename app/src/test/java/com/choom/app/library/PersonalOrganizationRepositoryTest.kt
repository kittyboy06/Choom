package com.choom.app.library

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.entity.LyricsSource
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability
import com.choom.app.lyrics.EmbeddedLyricsExtractor
import com.choom.app.lyrics.LyricsRepository
import com.choom.app.lyrics.ParsedLyrics
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersonalOrganizationRepositoryTest {

    private lateinit var database: ChoomDatabase
    private lateinit var orgRepo: PersonalOrganizationRepository
    private lateinit var lyricsRepo: LyricsRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ChoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dispatcher = UnconfinedTestDispatcher()
        orgRepo = PersonalOrganizationRepository(
            playlistDao = database.playlistDao(),
            playEventDao = database.playEventDao(),
            ioDispatcher = dispatcher
        )
        lyricsRepo = LyricsRepository(
            context = context,
            lyricsDao = database.lyricsDao(),
            trackDao = database.trackDao(),
            sourceDao = database.sourceDao(),
            embeddedExtractor = EmbeddedLyricsExtractor(context),
            ioDispatcher = dispatcher
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `playlist membership survives missing track status and supports rename and delete`() = runTest {
        val track = TrackEntity(
            id = "trk-1",
            title = "Midnight Signal",
            artist = "Analog Youth",
            album = "Echoes",
            albumArtist = null,
            trackNumber = 1,
            discNumber = 1,
            durationMs = 200_000L,
            mimeType = "audio/flac",
            fileSizeBytes = 10_000_000L,
            lastModifiedMs = 1_700_000_000L,
            contentFingerprint = null,
            availability = TrackAvailability.AVAILABLE,
            createdAt = 1_700_000_000L,
            updatedAt = 1_700_000_000L
        )
        database.trackDao().upsertTrack(track)

        val plId = orgRepo.createPlaylist("Desk Mix", "Initial", listOf("trk-1"))
        database.trackDao().updateAvailability("trk-1", TrackAvailability.MISSING, 1_700_000_500L)

        val playlists = orgRepo.observePlaylists().first()
        assertEquals(1, playlists.size)
        assertEquals(listOf("trk-1"), playlists.first().entries.map { it.trackId })

        orgRepo.renamePlaylist(plId, "Late Night Mix", "Updated")
        assertEquals("Late Night Mix", orgRepo.observePlaylists().first().first().name)

        orgRepo.deletePlaylist(plId)
        assertTrue(orgRepo.observePlaylists().first().isEmpty())
    }

    @Test
    fun `play history excludes brief skips and clears cleanly`() = runTest {
        assertFalse(ListeningStatsPolicy.isMeaningfulSession(2_500L))
        assertFalse(ListeningStatsPolicy.isCompleted(3_000L, 180_000L))
        assertTrue(ListeningStatsPolicy.isCompleted(35_000L, 180_000L))

        orgRepo.recordPlaySession("trk-skip", 1000L, 3000L, 2_000L, 180_000L, "queue")
        orgRepo.recordPlaySession("trk-real", 5000L, 45_000L, 40_000L, 180_000L, "queue")

        val recent = orgRepo.observeRecentTrackIds().first()
        assertEquals(listOf("trk-real"), recent)
        assertEquals(40_000L, orgRepo.observeTotalListeningMs().first())

        orgRepo.clearPlayHistory()
        assertTrue(orgRepo.observeRecentTrackIds().first().isEmpty())
        assertEquals(0L, orgRepo.observeTotalListeningMs().first())
    }

    @Test
    fun `windowed listening stats filter by period accurately`() = runTest {
        val now = 1_760_000_000_000L
        val tenDaysAgo = now - 10L * 24L * 60L * 60L * 1000L
        val recentEnd = now - 60_000L

        orgRepo.recordPlaySession("trk-old", tenDaysAgo - 40_000L, tenDaysAgo, 40_000L, 180_000L, "queue")
        orgRepo.recordPlaySession("trk-new", recentEnd - 50_000L, recentEnd, 50_000L, 180_000L, "queue")

        assertEquals(90_000L, orgRepo.observeTotalListeningMs(StatsPeriod.ALL_TIME, now).first())
        assertEquals(2, orgRepo.observeCompletedPlaysCount(StatsPeriod.ALL_TIME, now).first())
        assertEquals(50_000L, orgRepo.observeTotalListeningMs(StatsPeriod.DAYS_7, now).first())
        assertEquals(1, orgRepo.observeCompletedPlaysCount(StatsPeriod.DAYS_7, now).first())
        assertEquals(listOf("trk-new"), orgRepo.observeTopTrackStats(StatsPeriod.DAYS_7, now).first().map { it.trackId })
    }

    @Test
    fun `app-managed lyrics persist timed and plain formats and delete cleanly`() = runTest {
        lyricsRepo.saveAppManagedLyrics("trk-1", "[00:05.00]Line one\n[00:10.00]Line two")
        val timed = lyricsRepo.observeParsedLyrics("trk-1").first()
        assertTrue(timed is ParsedLyrics.Timed)

        lyricsRepo.saveAppManagedLyrics("trk-1", "Just plain lyrics")
        val plain = lyricsRepo.observeParsedLyrics("trk-1").first()
        assertTrue(plain is ParsedLyrics.Plain)

        lyricsRepo.deleteLyrics("trk-1")
        assertEquals(ParsedLyrics.Empty, lyricsRepo.observeParsedLyrics("trk-1").first())
    }

    @Test
    fun `playlist entry reordering preserves items cleanly and sidecar lrc loads automatically`() = runTest {
        val plId = orgRepo.createPlaylist("Ordered Mix", "Test", listOf("trk-a", "trk-b", "trk-c"))
        orgRepo.movePlaylistEntry(plId, fromIndex = 2, toIndex = 0)
        val reordered = orgRepo.observePlaylists().first().first { it.id == plId }.entries.map { it.trackId }
        assertEquals(listOf("trk-c", "trk-a", "trk-b"), reordered)

        val dir = java.io.File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "lrc_test_${System.nanoTime()}").apply { mkdirs() }
        val audioFile = java.io.File(dir, "Midnight Signal.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val lrcFile = java.io.File(dir, "Midnight Signal.lrc").apply {
            writeText("[00:01.00]Sidecar lyric line")
        }
        try {
            database.sourceDao().upsertSource(
                SourceEntity(
                    id = "src-test",
                    type = SourceType.MEDIA_STORE,
                    label = "Test Source",
                    treeUri = null,
                    volumeId = "primary",
                    isEnabled = true,
                    availability = SourceAvailability.AVAILABLE,
                    lastScanMs = 1_700_000_000L
                )
            )
            database.trackDao().upsertTrack(
                TrackEntity(
                    id = "trk-lrc",
                    title = "Midnight Signal",
                    artist = "Analog Youth",
                    album = "Echoes",
                    albumArtist = null,
                    trackNumber = 1,
                    discNumber = 1,
                    durationMs = 200_000L,
                    mimeType = "audio/mpeg",
                    fileSizeBytes = 3L,
                    lastModifiedMs = 1_700_000_000L,
                    contentFingerprint = null,
                    availability = TrackAvailability.AVAILABLE,
                    createdAt = 1_700_000_000L,
                    updatedAt = 1_700_000_000L
                )
            )
            database.trackDao().upsertLocation(
                TrackLocationEntity(
                    id = "loc-lrc",
                    trackId = "trk-lrc",
                    sourceId = "src-test",
                    contentUri = Uri.fromFile(audioFile).toString(),
                    relativePath = "Midnight Signal.mp3",
                    isPrimary = true,
                    lastSeenMs = 1_700_000_000L
                )
            )

            val parsed = lyricsRepo.observeParsedLyrics("trk-lrc").first()
            assertTrue(parsed is ParsedLyrics.Timed)
            assertEquals(LyricsSource.SIDECAR_LRC, (parsed as ParsedLyrics.Timed).source)
            assertEquals("Sidecar lyric line", parsed.lines.single().text)
        } finally {
            lrcFile.delete()
            audioFile.delete()
            dir.delete()
        }
    }
}
