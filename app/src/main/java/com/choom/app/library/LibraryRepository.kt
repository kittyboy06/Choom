package com.choom.app.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.SourceWithCount
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.database.dao.TrackWithPrimaryLocation
import com.choom.app.core.database.entity.SourceEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity
import com.choom.app.core.di.IoDispatcher
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability
import com.choom.app.core.model.TrackId
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.ReconciliationDecision
import com.choom.app.domain.SourceScanResult
import com.choom.app.domain.StorageSource
import com.choom.app.domain.TrackIdentitySignals
import com.choom.app.domain.TrackReconciler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class LibraryScanState(
    val sourceLabel: String = "Local library",
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val skippedCount: Int = 0,
    val isScanning: Boolean = false,
    val lastError: String? = null
)

@Singleton
class LibraryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val trackDao: TrackDao,
    private val sourceDao: SourceDao,
    private val mediaStoreSource: MediaStoreAudioSource,
    private val permissionHelper: StoragePermissionHelper,
    private val safMetadataExtractor: SafAudioMetadataExtractor,
    private val reconciler: TrackReconciler,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val repoScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val _scanState = MutableStateFlow(LibraryScanState())
    val scanState: StateFlow<LibraryScanState> = _scanState.asStateFlow()

    private var activeScanJob: Job? = null

    fun observeTracks(): Flow<List<TrackWithPrimaryLocation>> =
        trackDao.observeTracksWithLocation()

    fun observeSources(): Flow<List<SourceWithCount>> =
        sourceDao.observeSourcesWithCounts()

    suspend fun ensureDefaultMediaStoreSource() {
        withContext(ioDispatcher) {
            val availability = mediaStoreSource.checkAvailability()
            val existing = sourceDao.getSourceById(MediaStoreAudioSource.MEDIA_STORE_SOURCE_ID)
            if (existing == null) {
                sourceDao.upsertSource(
                    SourceEntity(
                        id = MediaStoreAudioSource.MEDIA_STORE_SOURCE_ID,
                        type = SourceType.MEDIA_STORE,
                        label = "Internal Music (MediaStore)",
                        treeUri = null,
                        volumeId = "primary",
                        isEnabled = true,
                        availability = availability,
                        lastScanMs = null
                    )
                )
            } else if (existing.availability != availability) {
                sourceDao.updateAvailability(existing.id, availability)
            }
        }
    }

    fun startFullScan() {
        activeScanJob?.cancel()
        activeScanJob = repoScope.launch {
            ensureDefaultMediaStoreSource()
            val sources = buildConfiguredSources()
            runScan(sources)
        }
    }

    fun cancelScan() {
        activeScanJob?.cancel()
        activeScanJob = null
        _scanState.update { it.copy(isScanning = false) }
    }

    suspend fun addSafTreeSource(treeUri: Uri): Result<String> = withContext(ioDispatcher) {
        val grantResult = permissionHelper.takePersistableTreePermission(
            context.contentResolver,
            treeUri
        )
        if (grantResult.isFailure) {
            return@withContext Result.failure(
                grantResult.exceptionOrNull() ?: IllegalStateException("Could not persist folder grant")
            )
        }

        val uriString = treeUri.toString()
        val existing = sourceDao.getSourceByTreeUri(uriString)
        val sourceId = existing?.id ?: "saf-${UUID.randomUUID()}"
        val label = deriveSafLabel(treeUri)

        sourceDao.upsertSource(
            SourceEntity(
                id = sourceId,
                type = SourceType.SAF_TREE,
                label = label,
                treeUri = uriString,
                volumeId = treeUri.authority,
                isEnabled = true,
                availability = SourceAvailability.AVAILABLE,
                lastScanMs = existing?.lastScanMs
            )
        )
        startFullScan()
        Result.success(sourceId)
    }

    suspend fun removeSource(sourceId: String) {
        withContext(ioDispatcher) {
            if (sourceId == MediaStoreAudioSource.MEDIA_STORE_SOURCE_ID) return@withContext
            val now = System.currentTimeMillis()
            sourceDao.deleteSource(sourceId)
            trackDao.markOrphanedTracksMissing(now)
        }
    }

    suspend fun toggleFavorite(trackId: String, isFavorite: Boolean) {
        withContext(ioDispatcher) {
            trackDao.updateFavorite(trackId, isFavorite, System.currentTimeMillis())
        }
    }

    suspend fun saveUserMetadataOverride(
        trackId: String,
        title: String,
        artist: String?,
        album: String?,
        albumArtist: String?,
        trackNumber: Int?,
        year: Int?,
        discNumber: Int? = null
    ) {
        withContext(ioDispatcher) {
            trackDao.updateUserEditedMetadata(
                trackId = trackId,
                title = title,
                artist = artist,
                album = album,
                albumArtist = albumArtist,
                trackNumber = trackNumber,
                discNumber = discNumber,
                year = year,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    internal suspend fun runScan(sources: List<Pair<SourceEntity, StorageSource>>) {
        var totalDiscovered = 0
        var totalSkipped = 0
        var lastErrorMessage: String? = null

        _scanState.value = LibraryScanState(
            sourceLabel = if (sources.size == 1) sources.first().first.label else "All enabled sources",
            scannedCount = 0,
            totalCount = 0,
            skippedCount = 0,
            isScanning = true,
            lastError = null
        )

        try {
            for ((entity, storageSource) in sources) {
                if (!entity.isEnabled) continue
                _scanState.update { it.copy(sourceLabel = entity.label) }

                val scanOutcome = storageSource.scan().first()
                val now = System.currentTimeMillis()

                when (scanOutcome) {
                    is SourceScanResult.Success -> {
                        reconcileAndPersistSource(entity.id, scanOutcome.items, now)
                        sourceDao.updateScanOutcome(entity.id, SourceAvailability.AVAILABLE, now)
                        totalDiscovered += scanOutcome.items.size
                    }
                    is SourceScanResult.PartialFailure -> {
                        reconcileAndPersistSource(entity.id, scanOutcome.items, now)
                        sourceDao.updateScanOutcome(entity.id, SourceAvailability.AVAILABLE, now)
                        totalDiscovered += scanOutcome.items.size
                        totalSkipped += scanOutcome.errorCount
                        lastErrorMessage = scanOutcome.message
                    }
                    is SourceScanResult.Unavailable -> {
                        sourceDao.updateAvailability(entity.id, scanOutcome.availability)
                        trackDao.markTracksMissingForUnavailableSource(entity.id, now)
                        lastErrorMessage = scanOutcome.reason
                    }
                }

                _scanState.update {
                    it.copy(
                        scannedCount = totalDiscovered,
                        totalCount = totalDiscovered,
                        skippedCount = totalSkipped,
                        lastError = lastErrorMessage
                    )
                }
            }
        } finally {
            _scanState.update {
                it.copy(
                    isScanning = false,
                    scannedCount = totalDiscovered,
                    totalCount = totalDiscovered,
                    skippedCount = totalSkipped,
                    lastError = lastErrorMessage
                )
            }
        }
    }

    internal suspend fun reconcileAndPersistSource(
        sourceId: String,
        discoveredItems: List<DiscoveredAudioItem>,
        scanTimestamp: Long
    ) {
        val existingTracks = trackDao.getAllTracks()
        val existingLocations = trackDao.getAllLocations()

        val trackMap = existingTracks.associateBy { it.id }.toMutableMap()
        val locationBySourceAndUri = existingLocations.associateBy { it.sourceId to it.contentUri }.toMutableMap()
        val primaryLocationByTrackId = existingLocations
            .groupBy { it.trackId }
            .mapValues { (_, locs) -> locs.firstOrNull { it.isPrimary } ?: locs.firstOrNull() }

        val candidateSignals = existingTracks.map { track ->
            val primaryLoc = primaryLocationByTrackId[track.id]
            TrackIdentitySignals(
                trackId = TrackId(track.id),
                sourceId = primaryLoc?.sourceId ?: sourceId,
                contentUri = primaryLoc?.contentUri ?: "",
                relativePath = primaryLoc?.relativePath,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                fileSizeBytes = track.fileSizeBytes,
                contentFingerprint = track.contentFingerprint
            )
        }.toMutableList()

        val tracksToUpsert = ArrayList<TrackEntity>(discoveredItems.size)
        val locationsToUpsert = ArrayList<TrackLocationEntity>(discoveredItems.size)

        for (item in discoveredItems) {
            val existingLoc = locationBySourceAndUri[sourceId to item.contentUri]
            val existingByUri = existingLoc?.let { loc ->
                trackMap[loc.trackId]?.let { track ->
                    TrackIdentitySignals(
                        trackId = TrackId(track.id),
                        sourceId = loc.sourceId,
                        contentUri = loc.contentUri,
                        relativePath = loc.relativePath,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        durationMs = track.durationMs,
                        fileSizeBytes = track.fileSizeBytes,
                        contentFingerprint = track.contentFingerprint
                    )
                }
            }

            val decision = reconciler.reconcile(
                discovered = item,
                existingByUri = existingByUri,
                candidates = candidateSignals
            )

            val resolvedId = when (decision) {
                is ReconciliationDecision.MatchExisting -> decision.trackId.value
                is ReconciliationDecision.CreateNew -> decision.newTrackId.value
            }

            val priorTrack = trackMap[resolvedId]
            val resolvedTitle = if (priorTrack?.isUserEdited == true) {
                priorTrack.title
            } else {
                AudioFormatSupport.resolveDisplayTitle(item.title, item.displayName)
            }
            val resolvedArtist = if (priorTrack?.isUserEdited == true) priorTrack.artist else item.artist
            val resolvedAlbum = if (priorTrack?.isUserEdited == true) priorTrack.album else item.album
            val resolvedAlbumArtist = if (priorTrack?.isUserEdited == true) priorTrack.albumArtist else item.albumArtist
            val resolvedTrackNum = if (priorTrack?.isUserEdited == true) priorTrack.trackNumber else item.trackNumber
            val resolvedYear = if (priorTrack?.isUserEdited == true) priorTrack.year else item.year

            val updatedTrack = TrackEntity(
                id = resolvedId,
                title = resolvedTitle,
                artist = resolvedArtist,
                album = resolvedAlbum,
                albumArtist = resolvedAlbumArtist,
                trackNumber = resolvedTrackNum,
                discNumber = item.discNumber ?: priorTrack?.discNumber,
                durationMs = if (item.durationMs > 0L) item.durationMs else (priorTrack?.durationMs ?: 0L),
                mimeType = item.mimeType ?: priorTrack?.mimeType,
                fileSizeBytes = if (item.fileSizeBytes > 0L) item.fileSizeBytes else (priorTrack?.fileSizeBytes ?: 0L),
                lastModifiedMs = item.lastModifiedMs,
                contentFingerprint = item.contentFingerprint ?: priorTrack?.contentFingerprint,
                availability = TrackAvailability.AVAILABLE,
                createdAt = priorTrack?.createdAt ?: scanTimestamp,
                updatedAt = scanTimestamp,
                isUserEdited = priorTrack?.isUserEdited ?: false,
                isFavorite = priorTrack?.isFavorite ?: false,
                year = resolvedYear
            )
            tracksToUpsert.add(updatedTrack)
            trackMap[resolvedId] = updatedTrack

            val existingLocationForUri = locationBySourceAndUri[sourceId to item.contentUri]
            val locationEntity = TrackLocationEntity(
                id = existingLocationForUri?.id ?: UUID.randomUUID().toString(),
                trackId = resolvedId,
                sourceId = sourceId,
                contentUri = item.contentUri,
                relativePath = item.relativePath,
                isPrimary = existingLocationForUri?.isPrimary ?: (primaryLocationByTrackId[resolvedId] == null),
                lastSeenMs = scanTimestamp
            )
            locationsToUpsert.add(locationEntity)
            locationBySourceAndUri[sourceId to item.contentUri] = locationEntity

            if (priorTrack == null) {
                candidateSignals.add(
                    TrackIdentitySignals(
                        trackId = TrackId(resolvedId),
                        sourceId = sourceId,
                        contentUri = item.contentUri,
                        relativePath = item.relativePath,
                        title = updatedTrack.title,
                        artist = updatedTrack.artist,
                        album = updatedTrack.album,
                        durationMs = updatedTrack.durationMs,
                        fileSizeBytes = updatedTrack.fileSizeBytes,
                        contentFingerprint = updatedTrack.contentFingerprint
                    )
                )
            }
        }

        trackDao.applyScanBatch(
            tracks = tracksToUpsert,
            locations = locationsToUpsert,
            sourceId = sourceId,
            scanTimestamp = scanTimestamp
        )
    }

    private suspend fun buildConfiguredSources(): List<Pair<SourceEntity, StorageSource>> {
        val entities = sourceDao.getAllSources()
        return entities.mapNotNull { entity ->
            when (entity.type) {
                SourceType.MEDIA_STORE -> entity to mediaStoreSource
                SourceType.SAF_TREE -> {
                    val uriStr = entity.treeUri ?: return@mapNotNull null
                    val safSource = SafTreeAudioSource(
                        sourceId = entity.id,
                        treeUri = Uri.parse(uriStr),
                        context = context,
                        permissionHelper = permissionHelper,
                        metadataExtractor = safMetadataExtractor,
                        ioDispatcher = ioDispatcher,
                        onProgress = { done, total, skipped ->
                            _scanState.update {
                                it.copy(
                                    sourceLabel = entity.label,
                                    scannedCount = done,
                                    totalCount = total.coerceAtLeast(done),
                                    skippedCount = skipped
                                )
                            }
                        }
                    )
                    entity to safSource
                }
            }
        }
    }

    private fun deriveSafLabel(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (docId.isNullOrBlank()) return "Selected folder (SAF)"
        val cleaned = docId.substringAfter(':', docId).substringAfterLast('/').trim()
        return if (cleaned.isNotEmpty()) "$cleaned (SAF)" else "$docId (SAF)"
    }
}
