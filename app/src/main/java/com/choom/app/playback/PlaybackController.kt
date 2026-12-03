package com.choom.app.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.choom.app.core.database.dao.QueueDao
import com.choom.app.core.database.dao.TrackWithPrimaryLocation
import com.choom.app.core.database.entity.QueueSnapshotEntity
import com.choom.app.core.di.IoDispatcher
import com.choom.app.core.di.MainDispatcher
import com.choom.app.ui.model.RepeatMode
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackSnapshot(
    val currentTrackId: String = "",
    val queueTrackIds: List<String> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val outputRouteLabel: String = "Phone Speaker",
    val playbackError: String? = null,
    val isConnected: Boolean = false
)

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val queueDao: QueueDao,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val mainScope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val ioScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val _state = MutableStateFlow(
        PlaybackSnapshot(outputRouteLabel = PlaybackPolicy.resolveAudioOutputLabel(audioManager))
    )
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var lastSnapshotPersistMs: Long = 0L
    private var pendingRestoreAttempted = false
    private var latestCatalogById: Map<String, TrackWithPrimaryLocation> = emptyMap()

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputRoute()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputRoute()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromPlayer()
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
                persistQueueSnapshot(force = true)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    playbackError = error.localizedMessage
                        ?: "Unable to play the selected audio file."
                )
            }
            stopPositionTicker()
        }
    }

    init {
        runCatching {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, null)
        }
        connect()
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, ChoomPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    _state.update { it.copy(isConnected = true) }
                    syncFromPlayer()
                    tryRestoreQueueIfNeeded()
                }.onFailure {
                    controllerFuture = null
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun updateCatalog(tracks: List<TrackWithPrimaryLocation>, restoreQueueEnabled: Boolean) {
        latestCatalogById = tracks.associateBy { it.id }
        if (restoreQueueEnabled && !pendingRestoreAttempted && mediaController != null) {
            tryRestoreQueueIfNeeded()
        }
    }

    private fun tryRestoreQueueIfNeeded() {
        val controller = mediaController ?: return
        if (pendingRestoreAttempted || controller.mediaItemCount > 0 || latestCatalogById.isEmpty()) {
            return
        }
        pendingRestoreAttempted = true
        ioScope.launch {
            val snapshot = queueDao.getSnapshot() ?: return@launch
            val ids = PlaybackPolicy.deserializeTrackIds(snapshot.trackIdsSerialized)
            val items = ids.mapNotNull { id -> latestCatalogById[id]?.toMediaItem() }
            if (items.isEmpty()) return@launch

            val safeIndex = snapshot.currentIndex.coerceIn(0, items.lastIndex)
            val safePos = snapshot.positionMs.coerceAtLeast(0L)
            val targetRepeat = runCatching { RepeatMode.valueOf(snapshot.repeatMode) }
                .getOrDefault(RepeatMode.ALL)

            mainScope.launch {
                val activeController = mediaController ?: return@launch
                if (activeController.mediaItemCount > 0) return@launch
                activeController.shuffleModeEnabled = snapshot.shuffleEnabled
                activeController.repeatMode = targetRepeat.toPlayerRepeatMode()
                activeController.setMediaItems(items, safeIndex, safePos)
                activeController.prepare()
                syncFromPlayer()
            }
        }
    }

    fun playQueue(tracks: List<TrackWithPrimaryLocation>, startTrackId: String) {
        val playable = tracks.filter { !it.primaryUri.isNullOrBlank() }
        if (playable.isEmpty()) {
            _state.update { it.copy(playbackError = "Selected track has no accessible audio URI.") }
            return
        }
        val items = playable.mapNotNull { it.toMediaItem() }
        val startIndex = playable.indexOfFirst { it.id == startTrackId }.coerceAtLeast(0)

        withController { controller ->
            _state.update { it.copy(playbackError = null) }
            controller.setMediaItems(items, startIndex, 0L)
            controller.prepare()
            controller.play()
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }
    }

    fun playNext(track: TrackWithPrimaryLocation) {
        val item = track.toMediaItem() ?: return
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                controller.setMediaItem(item)
                controller.prepare()
                controller.play()
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
                controller.addMediaItem(insertIndex, item)
            }
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }
    }

    fun addToQueue(track: TrackWithPrimaryLocation) {
        val item = track.toMediaItem() ?: return
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                controller.setMediaItem(item)
                controller.prepare()
                controller.play()
            } else {
                controller.addMediaItem(item)
            }
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            _state.update { it.copy(playbackError = null) }
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                controller.play()
            }
            syncFromPlayer()
        }
    }

    fun skipNext() {
        withController { controller ->
            _state.update { it.copy(playbackError = null) }
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.prepare()
                controller.play()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
                controller.play()
            }
            syncFromPlayer()
        }
    }

    fun skipPrevious() {
        withController { controller ->
            _state.update { it.copy(playbackError = null) }
            if (PlaybackPolicy.shouldRestartCurrentTrack(controller.currentPosition)) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.prepare()
                controller.play()
            } else {
                controller.seekTo(0L)
            }
            syncFromPlayer()
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            controller.seekTo(positionMs.coerceAtLeast(0L))
            syncFromPlayer()
        }
    }

    fun seekToQueueTrack(trackId: String) {
        withController { controller ->
            for (i in 0 until controller.mediaItemCount) {
                if (controller.getMediaItemAt(i).mediaId == trackId) {
                    controller.seekTo(i, 0L)
                    controller.prepare()
                    controller.play()
                    syncFromPlayer()
                    return@withController
                }
            }
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncFromPlayer()
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            val current = controller.repeatMode.toChoomRepeatMode()
            val next = when (current) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            controller.repeatMode = next.toPlayerRepeatMode()
            syncFromPlayer()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { controller ->
            val count = controller.mediaItemCount
            if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) {
                return@withController
            }
            controller.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }
    }

    fun removeFromQueue(trackId: String) {
        withController { controller ->
            for (i in 0 until controller.mediaItemCount) {
                if (controller.getMediaItemAt(i).mediaId == trackId) {
                    if (controller.mediaItemCount > 1) {
                        controller.removeMediaItem(i)
                        syncFromPlayer()
                        persistQueueSnapshot(force = true)
                    }
                    return@withController
                }
            }
        }
    }

    fun clearUpcoming() {
        withController { controller ->
            val currentIdx = controller.currentMediaItemIndex
            val count = controller.mediaItemCount
            if (count <= 1 || currentIdx !in 0 until count) return@withController
            if (currentIdx < count - 1) {
                controller.removeMediaItems(currentIdx + 1, count)
            }
            if (currentIdx > 0) {
                controller.removeMediaItems(0, currentIdx)
            }
            syncFromPlayer()
            persistQueueSnapshot(force = true)
        }
    }

    fun retryCurrent() {
        withController { controller ->
            _state.update { it.copy(playbackError = null) }
            controller.prepare()
            controller.play()
            syncFromPlayer()
        }
    }

    fun dismissError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun refreshOutputRoute() {
        _state.update {
            it.copy(outputRouteLabel = PlaybackPolicy.resolveAudioOutputLabel(audioManager))
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            mainScope.launch { block(controller) }
        } else {
            connect()
            val future = controllerFuture ?: return
            future.addListener(
                {
                    mediaController?.let(block)
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private fun syncFromPlayer() {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        val queueIds = (0 until count).map { controller.getMediaItemAt(it).mediaId }
        val currentId = controller.currentMediaItem?.mediaId ?: queueIds.firstOrNull().orEmpty()
        val duration = controller.duration.takeIf { it > 0L } ?: 0L
        val position = controller.currentPosition.coerceAtLeast(0L)

        _state.update {
            it.copy(
                currentTrackId = currentId,
                queueTrackIds = queueIds,
                isPlaying = controller.isPlaying,
                positionMs = position,
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toChoomRepeatMode()
            )
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = mainScope.launch {
            while (isActive) {
                syncFromPlayer()
                val now = System.currentTimeMillis()
                if (now - lastSnapshotPersistMs >= PERIODIC_PERSIST_INTERVAL_MS) {
                    persistQueueSnapshot(force = false)
                }
                delay(POSITION_POLL_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun persistQueueSnapshot(force: Boolean) {
        val controller = mediaController ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastSnapshotPersistMs < PERIODIC_PERSIST_INTERVAL_MS) return
        lastSnapshotPersistMs = now

        val count = controller.mediaItemCount
        if (count == 0) return
        val ids = (0 until count).map { controller.getMediaItemAt(it).mediaId }
        val currentIdx = controller.currentMediaItemIndex.coerceIn(0, ids.lastIndex)
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val shuffle = controller.shuffleModeEnabled
        val repeat = controller.repeatMode.toChoomRepeatMode().name

        ioScope.launch {
            queueDao.upsertSnapshot(
                QueueSnapshotEntity(
                    trackIdsSerialized = PlaybackPolicy.serializeTrackIds(ids),
                    currentIndex = currentIdx,
                    positionMs = pos,
                    shuffleEnabled = shuffle,
                    repeatMode = repeat,
                    updatedAt = now
                )
            )
        }
    }

    private fun TrackWithPrimaryLocation.toMediaItem(): MediaItem? {
        val uriString = primaryUri ?: return null
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist ?: "Unknown artist")
            .setAlbumTitle(album ?: "Unknown album")
            .setAlbumArtist(albumArtist ?: artist)
            .apply {
                trackNumber?.let { setTrackNumber(it) }
                year?.let { setReleaseYear(it) }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun RepeatMode.toPlayerRepeatMode(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toChoomRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }

    companion object {
        private const val POSITION_POLL_MS = 500L
        private const val PERIODIC_PERSIST_INTERVAL_MS = 10_000L
    }
}
