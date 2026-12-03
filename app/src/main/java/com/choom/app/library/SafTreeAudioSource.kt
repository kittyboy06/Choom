package com.choom.app.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.SourceScanResult
import com.choom.app.domain.StorageSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext

/**
 * Traverses a persisted SAF document tree using batched DocumentsContract queries
 * and bounded metadata extraction concurrency.
 */
class SafTreeAudioSource(
    override val sourceId: String,
    private val treeUri: Uri,
    private val context: Context,
    private val permissionHelper: StoragePermissionHelper,
    private val metadataExtractor: SafAudioMetadataExtractor,
    private val ioDispatcher: CoroutineDispatcher,
    private val onProgress: ((scanned: Int, total: Int, skipped: Int) -> Unit)? = null
) : StorageSource {

    override val sourceType: SourceType = SourceType.SAF_TREE

    override suspend fun checkAvailability(): SourceAvailability {
        val hasGrant = permissionHelper.hasPersistedTreeGrant(context.contentResolver, treeUri)
        if (!hasGrant) return SourceAvailability.REVOKED

        val reachable = runCatching {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            context.contentResolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null
            )?.use { cursor -> cursor.moveToFirst() } ?: false
        }.getOrElse { err ->
            if (err is SecurityException) {
                return SourceAvailability.REVOKED
            }
            false
        }

        return permissionHelper.resolveSafTreeAvailability(
            hasPersistedGrant = true,
            isTreeReachable = reachable
        )
    }

    override fun scan(): Flow<SourceScanResult> = flow {
        val availability = checkAvailability()
        if (availability != SourceAvailability.AVAILABLE) {
            val reason = when (availability) {
                SourceAvailability.REVOKED -> "Persisted folder permission was revoked."
                SourceAvailability.DETACHED -> "Folder or removable volume is detached or unreachable."
                else -> "Folder is unavailable."
            }
            emit(SourceScanResult.Unavailable(availability, reason))
            return@flow
        }

        val discoveredFiles = mutableListOf<SafPendingFile>()
        val errorCounter = AtomicInteger(0)

        val traverseResult = runCatching {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val queue = ArrayDeque<Pair<String, String>>()
            val visited = HashSet<String>()
            queue.add(rootDocId to "")

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )

            while (queue.isNotEmpty()) {
                coroutineContext.ensureActive()
                val (dirDocId, relPrefix) = queue.removeFirst()
                if (!visited.add(dirDocId)) continue

                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
                runCatching {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                        val docIdCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                        val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                        while (cursor.moveToNext()) {
                            coroutineContext.ensureActive()
                            val docId = if (docIdCol >= 0) cursor.getString(docIdCol) else null
                            val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                            val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                            if (docId == null || name == null) continue

                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                val nextPrefix = if (relPrefix.isEmpty()) name else "$relPrefix/$name"
                                queue.add(docId to nextPrefix)
                            } else if (AudioFormatSupport.isSupportedAudio(mime, name)) {
                                val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                                val mod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L
                                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val relPath = if (relPrefix.isEmpty()) name else "$relPrefix/$name"
                                discoveredFiles.add(
                                    SafPendingFile(
                                        uri = fileUri,
                                        displayName = name,
                                        relativePath = relPath,
                                        mimeType = mime,
                                        sizeBytes = size,
                                        lastModifiedMs = mod
                                    )
                                )
                            }
                        }
                    }
                }.onFailure {
                    errorCounter.incrementAndGet()
                }
            }
        }

        if (traverseResult.isFailure) {
            val err = traverseResult.exceptionOrNull()
            val status = if (err is SecurityException) {
                SourceAvailability.REVOKED
            } else {
                SourceAvailability.DETACHED
            }
            emit(SourceScanResult.Unavailable(status, err?.message ?: "Failed to traverse SAF folder."))
            return@flow
        }

        val total = discoveredFiles.size
        val scannedCounter = AtomicInteger(0)
        val semaphore = Semaphore(MAX_CONCURRENT_EXTRACTORS)

        val items = coroutineScope {
            discoveredFiles.map { file ->
                async(ioDispatcher) {
                    semaphore.withPermit {
                        coroutineContext.ensureActive()
                        val metaResult = metadataExtractor.extract(file.uri)
                        val done = scannedCounter.incrementAndGet()
                        val meta = metaResult.getOrNull()
                        if (metaResult.isFailure) {
                            errorCounter.incrementAndGet()
                        }
                        if (done % 15 == 0 || done == total) {
                            onProgress?.invoke(done, total, errorCounter.get())
                        }
                        DiscoveredAudioItem(
                            sourceId = sourceId,
                            contentUri = file.uri.toString(),
                            relativePath = file.relativePath,
                            displayName = file.displayName,
                            title = AudioFormatSupport.resolveDisplayTitle(meta?.title, file.displayName),
                            artist = meta?.artist,
                            album = meta?.album,
                            albumArtist = meta?.albumArtist,
                            trackNumber = meta?.trackNumber,
                            discNumber = meta?.discNumber,
                            durationMs = meta?.durationMs ?: 0L,
                            mimeType = file.mimeType,
                            fileSizeBytes = file.sizeBytes,
                            lastModifiedMs = file.lastModifiedMs,
                            year = meta?.year
                        )
                    }
                }
            }.awaitAll()
        }

        val errors = errorCounter.get()
        if (errors > 0) {
            emit(
                SourceScanResult.PartialFailure(
                    items = items,
                    errorCount = errors,
                    message = "$errors items had unreadable metadata or folder access errors."
                )
            )
        } else {
            emit(SourceScanResult.Success(items))
        }
    }.flowOn(ioDispatcher)

    private data class SafPendingFile(
        val uri: Uri,
        val displayName: String,
        val relativePath: String,
        val mimeType: String?,
        val sizeBytes: Long,
        val lastModifiedMs: Long
    )

    companion object {
        private const val MAX_CONCURRENT_EXTRACTORS = 4
    }
}
