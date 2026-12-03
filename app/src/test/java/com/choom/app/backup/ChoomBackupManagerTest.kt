package com.choom.app.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.entity.LyricsEntity
import com.choom.app.core.database.entity.PlayEventEntity
import com.choom.app.core.database.entity.PlaylistEntity
import com.choom.app.core.database.entity.PlaylistTrackEntity
import com.choom.app.core.database.entity.QueueSnapshotEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.model.TrackAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChoomBackupManagerTest {

    private lateinit var context: Context
    private lateinit var database: ChoomDatabase
    private lateinit var prefs: AppPreferences
    private lateinit var manager: ChoomBackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, ChoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dsFile = File(context.filesDir, "backup_test_${System.nanoTime()}.preferences_pb").apply {
            parentFile?.mkdirs()
            delete()
        }
        val ds: DataStore<Preferences> = PreferenceDataStoreFactory.create { dsFile }
        prefs = AppPreferences(ds)
        manager = ChoomBackupManager(
            context = context,
            database = database,
            appPreferences = prefs,
            ioDispatcher = UnconfinedTestDispatcher()
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `export, inspect, and restore work end-to-end with unresolved ref reporting`() = runTest {
        val track = sampleTrack("trk-1", "Midnight Signal", isFavorite = true)
        database.trackDao().upsertTrack(track)
        database.playlistDao().upsertPlaylist(PlaylistEntity("pl-1", "Desk Mix", "Focus", 1000L, 1000L))
        database.playlistDao().upsertPlaylistTracks(
            listOf(PlaylistTrackEntity("e-1", "pl-1", "trk-1", 0, 1000L))
        )
        database.lyricsDao().upsertLyrics(
            LyricsEntity("trk-1", "PLAIN", "APP_MANAGED", "Tape reels settle", "hash1", 1000L)
        )
        database.playEventDao().insertEvent(
            PlayEventEntity("ev-1", "trk-1", 1000L, 61_000L, 60_000L, true, "queue")
        )
        database.queueDao().upsertSnapshot(
            QueueSnapshotEntity(trackIdsSerialized = "trk-1", currentIndex = 0, positionMs = 15_000L, shuffleEnabled = true, repeatMode = "ONE", updatedAt = 1000L)
        )
        prefs.setThemeId(ThemeId.NEO_BRUTALISM)

        val backupFile = File(context.cacheDir, "choom_test_backup_${System.nanoTime()}.json")
        try {
            val exportOutcome = manager.exportToUri(
                uri = Uri.fromFile(backupFile),
                suggestedName = "choom-test.json",
                selection = BackupSelection()
            )
            assertTrue(exportOutcome is BackupExportOutcome.Success)

            // Simulate fresh DB with no tracks scanned yet (so trk-1 becomes unresolved!)
            database.clearAllTables()
            prefs.setThemeId(ThemeId.CYBERPUNK)

            val inspect = manager.inspectUri(Uri.fromFile(backupFile))
            assertTrue(inspect is BackupInspectOutcome.Ready)
            val preview = (inspect as BackupInspectOutcome.Ready).preview
            assertTrue(preview.checksumVerified)
            assertEquals(1, preview.playlistCount)
            assertEquals(1, preview.favoriteCount)
            assertEquals(1, preview.lyricsCount)
            assertEquals(1, preview.playEventCount)
            assertTrue(preview.hasQueueSnapshot)
            assertEquals(1, preview.unresolvedRefs.size)

            val restore = manager.applyRestore(
                rawArchive = inspect.rawArchive,
                mode = RestoreMode.REPLACE,
                selection = BackupSelection()
            )
            assertTrue(restore is BackupRestoreOutcome.Success)
            assertEquals(1, (restore as BackupRestoreOutcome.Success).unresolvedCount)
            assertEquals("Desk Mix", database.playlistDao().getAllPlaylists().first().name)
            assertEquals(1, database.lyricsDao().getAllLyrics().size)
            assertEquals(ThemeId.NEO_BRUTALISM, prefs.state.first().themeId)
        } finally {
            backupFile.delete()
        }
    }

    @Test
    fun `tampered checksum or unsupported schema is rejected before database mutation`() = runTest {
        database.playlistDao().upsertPlaylist(PlaylistEntity("pl-keep", "Original", "Keep me", 1000L, 1000L))

        val archive = manager.buildArchiveJson(BackupSelection())
        val tampered = JSONObject(archive).apply {
            getJSONObject("payload").put("favorites", org.json.JSONArray().put("tampered-id"))
        }.toString()

        val outcome = manager.applyRestore(tampered, RestoreMode.REPLACE, BackupSelection())
        assertTrue(outcome is BackupRestoreOutcome.Error)
        assertTrue((outcome as BackupRestoreOutcome.Error).message.contains("checksum", ignoreCase = true))

        // Original DB remains intact
        assertEquals(listOf("Original"), database.playlistDao().getAllPlaylists().map { it.name })

        val badVersion = JSONObject(archive).put("schemaVersion", 99).toString()
        val versionOutcome = manager.applyRestore(badVersion, RestoreMode.REPLACE, BackupSelection())
        assertTrue(versionOutcome is BackupRestoreOutcome.Error)
        assertFalse(database.playlistDao().getAllPlaylists().isEmpty())
    }

    private fun sampleTrack(id: String, title: String, isFavorite: Boolean) = TrackEntity(
        id = id,
        title = title,
        artist = "Analog Youth",
        album = "Echoes",
        albumArtist = "Analog Youth",
        trackNumber = 1,
        discNumber = 1,
        durationMs = 200_000L,
        mimeType = "audio/flac",
        fileSizeBytes = 1_000_000L,
        lastModifiedMs = 1000L,
        contentFingerprint = null,
        availability = TrackAvailability.AVAILABLE,
        createdAt = 1000L,
        updatedAt = 1000L,
        isFavorite = isFavorite
    )
}
