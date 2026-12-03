package com.choom.app.library

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.SourceScanResult
import com.choom.app.domain.StorageSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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
class LibraryRepositoryTest {

    private lateinit var database: ChoomDatabase
    private lateinit var repository: LibraryRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ChoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dispatcher = UnconfinedTestDispatcher()
        val permissionHelper = StoragePermissionHelper()
        val dsFile = java.io.File(context.filesDir, "lib_test_${System.nanoTime()}.preferences_pb").apply {
            parentFile?.mkdirs()
            delete()
        }
        val prefs = com.choom.app.core.datastore.AppPreferences(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.create { dsFile }
        )
        val mediaStoreSource = MediaStoreAudioSource(context, permissionHelper, prefs, dispatcher)
        val extractor = SafAudioMetadataExtractor(context)
        repository = LibraryRepository(
            context = context,
            trackDao = database.trackDao(),
            sourceDao = database.sourceDao(),
            mediaStoreSource = mediaStoreSource,
            permissionHelper = permissionHelper,
            safMetadataExtractor = extractor,
            reconciler = DefaultTrackReconciler(),
            ioDispatcher = dispatcher
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    private class FakeStorageSource(
        override val sourceId: String,
        override val sourceType: SourceType,
        private val result: SourceScanResult
    ) : StorageSource {
        override suspend fun checkAvailability(): SourceAvailability = SourceAvailability.AVAILABLE
        override fun scan(): Flow<SourceScanResult> = flowOf(result)
    }

    @Test
    fun `partial failure indexes valid tracks and preserves user edits across rescan`() = runTest {
        val source = SourceEntity(
            id = "saf-1",
            type = SourceType.SAF_TREE,
            label = "SD Card",
            treeUri = "content://saf/1",
            volumeId = "sd",
            isEnabled = true,
            availability = SourceAvailability.AVAILABLE,
            lastScanMs = null
        )
        database.sourceDao().upsertSource(source)

        val item = DiscoveredAudioItem(
            sourceId = "saf-1",
            contentUri = "content://saf/1/doc/1",
            relativePath = "Music/Track.flac",
            displayName = "Track.flac",
            title = "Original Title",
            artist = "Original Artist",
            album = "Album",
            albumArtist = null,
            trackNumber = 1,
            discNumber = 1,
            durationMs = 200_000L,
            mimeType = "audio/flac",
            fileSizeBytes = 12_000_000L,
            lastModifiedMs = 1_700_000_000L
        )

        repository.runScan(
            listOf(
                source to FakeStorageSource(
                    "saf-1",
                    SourceType.SAF_TREE,
                    SourceScanResult.PartialFailure(listOf(item), errorCount = 2, message = "2 unreadable")
                )
            )
        )

        val firstTracks = database.trackDao().getAllTracks()
        assertEquals(1, firstTracks.size)
        assertEquals(2, repository.scanState.value.skippedCount)

        val trackId = firstTracks.first().id
        repository.toggleFavorite(trackId, true)
        repository.saveUserMetadataOverride(
            trackId = trackId,
            title = "User Corrected Title",
            artist = "User Artist",
            album = "User Album",
            albumArtist = null,
            trackNumber = 1,
            year = 2025
        )

        // Rescan with old tag values; user-edited fields and favorite must stay preserved
        repository.runScan(
            listOf(source to FakeStorageSource("saf-1", SourceType.SAF_TREE, SourceScanResult.Success(listOf(item))))
        )

        val updated = database.trackDao().getTrackById(trackId)!!
        assertEquals("User Corrected Title", updated.title)
        assertTrue(updated.isFavorite)
        assertTrue(updated.isUserEdited)
    }

    @Test
    fun `detaching source marks tracks missing without erasing records and reattaching restores them`() = runTest {
        val source = SourceEntity(
            id = "saf-usb",
            type = SourceType.SAF_TREE,
            label = "USB Drive",
            treeUri = "content://saf/usb",
            volumeId = "usb",
            isEnabled = true,
            availability = SourceAvailability.AVAILABLE,
            lastScanMs = null
        )
        database.sourceDao().upsertSource(source)

        val item = DiscoveredAudioItem(
            sourceId = "saf-usb",
            contentUri = "content://saf/usb/doc/42",
            relativePath = "Audio/Track.mp3",
            displayName = "Track.mp3",
            title = "Ferrite Hum",
            artist = "Kestrel",
            album = "Transit",
            albumArtist = null,
            trackNumber = 1,
            discNumber = 1,
            durationMs = 186_000L,
            mimeType = "audio/mpeg",
            fileSizeBytes = 6_400_000L,
            lastModifiedMs = 1_700_000_000L
        )

        repository.runScan(
            listOf(source to FakeStorageSource("saf-usb", SourceType.SAF_TREE, SourceScanResult.Success(listOf(item))))
        )
        val trackId = database.trackDao().getAllTracks().single().id
        repository.toggleFavorite(trackId, true)

        // Detach USB drive
        repository.runScan(
            listOf(
                source to FakeStorageSource(
                    "saf-usb",
                    SourceType.SAF_TREE,
                    SourceScanResult.Unavailable(SourceAvailability.DETACHED, "Detached")
                )
            )
        )

        val missingTrack = database.trackDao().getTrackById(trackId)!!
        assertEquals(TrackAvailability.MISSING, missingTrack.availability)
        assertTrue(missingTrack.isFavorite)

        // Re-attach USB drive
        repository.runScan(
            listOf(source to FakeStorageSource("saf-usb", SourceType.SAF_TREE, SourceScanResult.Success(listOf(item))))
        )

        val restoredTrack = database.trackDao().getTrackById(trackId)!!
        assertEquals(TrackAvailability.AVAILABLE, restoredTrack.availability)
        assertEquals(trackId, restoredTrack.id)
        assertTrue(restoredTrack.isFavorite)
    }

    @Test
    fun `folder exclusion rules match relative paths case-insensitively`() {
        val exclusions = setOf("WhatsApp Audio", "Recordings/")
        assertTrue(MediaStoreAudioSource.isPathExcluded("Music/WhatsApp Audio/msg.mp3", exclusions))
        assertTrue(MediaStoreAudioSource.isPathExcluded("Recordings/note.m4a", exclusions))
        assertFalse(MediaStoreAudioSource.isPathExcluded("Music/Analog Youth/track.flac", exclusions))
        assertFalse(MediaStoreAudioSource.isPathExcluded(null, exclusions))
    }
}
