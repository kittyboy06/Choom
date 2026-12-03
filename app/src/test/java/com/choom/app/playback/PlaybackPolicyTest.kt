package com.choom.app.playback

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.entity.QueueSnapshotEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaybackPolicyTest {

    private lateinit var database: ChoomDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ChoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `previous track threshold restarts only after 3 seconds`() {
        assertFalse(PlaybackPolicy.shouldRestartCurrentTrack(0L))
        assertFalse(PlaybackPolicy.shouldRestartCurrentTrack(2_999L))
        assertFalse(PlaybackPolicy.shouldRestartCurrentTrack(3_000L))
        assertTrue(PlaybackPolicy.shouldRestartCurrentTrack(3_001L))
        assertTrue(PlaybackPolicy.shouldRestartCurrentTrack(45_000L))
    }

    @Test
    fun `track id list serialization round-trips cleanly`() {
        val ids = listOf("trk-1", "trk-2", "trk-99")
        val serialized = PlaybackPolicy.serializeTrackIds(ids)
        assertEquals(ids, PlaybackPolicy.deserializeTrackIds(serialized))
        assertEquals(emptyList<String>(), PlaybackPolicy.deserializeTrackIds(""))
    }

    @Test
    fun `queue snapshot persists and clears cleanly in Room`() = runTest {
        val dao = database.queueDao()
        val snapshot = QueueSnapshotEntity(
            trackIdsSerialized = PlaybackPolicy.serializeTrackIds(listOf("trk-a", "trk-b")),
            currentIndex = 1,
            positionMs = 42_500L,
            shuffleEnabled = true,
            repeatMode = "ALL",
            updatedAt = 1_700_000_000L
        )
        dao.upsertSnapshot(snapshot)

        val loaded = dao.getSnapshot()!!
        assertEquals(listOf("trk-a", "trk-b"), PlaybackPolicy.deserializeTrackIds(loaded.trackIdsSerialized))
        assertEquals(1, loaded.currentIndex)
        assertEquals(42_500L, loaded.positionMs)
        assertTrue(loaded.shuffleEnabled)

        dao.clearSnapshot()
        assertNull(dao.getSnapshot())
    }
}
