package com.choom.app.library

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.di.IoDispatcher
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.domain.DiscoveredAudioItem
import com.choom.app.domain.SourceScanResult
import com.choom.app.domain.StorageSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Singleton
class MediaStoreAudioSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionHelper: StoragePermissionHelper,
    private val appPreferences: AppPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : StorageSource {

    override val sourceId: String = MEDIA_STORE_SOURCE_ID
    override val sourceType: SourceType = SourceType.MEDIA_STORE

    override suspend fun checkAvailability(): SourceAvailability =
        permissionHelper.resolveMediaStoreAvailability(
            permissionHelper.hasMediaStoreAudioPermission(context)
        )

    override fun scan(): Flow<SourceScanResult> = scanWithProgress(onProgress = null)

    fun scanWithProgress(
        onProgress: ((scanned: Int, skipped: Int) -> Unit)?
    ): Flow<SourceScanResult> = flow {
        val availability = checkAvailability()
        if (availability != SourceAvailability.AVAILABLE) {
            emit(
                SourceScanResult.Unavailable(
                    availability = availability,
                    reason = "MediaStore audio permission is required to index shared music."
                )
            )
            return@flow
        }

        val excludedPatterns = runCatching {
            appPreferences.state.first().excludedFolderPatterns
        }.getOrDefault(emptySet())

        val items = mutableListOf<DiscoveredAudioItem>()
        var errorCount = 0

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.ALBUM_ARTIST)
            }
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.YEAR)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        val queryResult = runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                } else -1
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val modifiedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    val rowResult = runCatching {
                        val id = cursor.getLong(idCol)
                        val displayName = cursor.stringOrNull(displayNameCol) ?: "track_$id"
                        val mimeType = cursor.stringOrNull(mimeCol)
                        if (!AudioFormatSupport.isSupportedAudio(mimeType, displayName)) {
                            return@runCatching null
                        }

                        val rawTrack = cursor.intOrNull(trackCol) ?: 0
                        val discNumber = if (rawTrack >= 1000) rawTrack / 1000 else null
                        val trackNumber = if (rawTrack > 0) rawTrack % 1000 else null
                        val relPath = cursor.stringOrNull(relPathCol)?.let { "$it$displayName" }
                        if (isPathExcluded(relPath, excludedPatterns)) {
                            return@runCatching null
                        }
                        val uri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        ).toString()

                        DiscoveredAudioItem(
                            sourceId = sourceId,
                            contentUri = uri,
                            relativePath = relPath,
                            displayName = displayName,
                            title = AudioFormatSupport.resolveDisplayTitle(
                                cursor.stringOrNull(titleCol),
                                displayName
                            ),
                            artist = cursor.stringOrNull(artistCol)?.takeIf { it != "<unknown>" },
                            album = cursor.stringOrNull(albumCol)?.takeIf { it != "<unknown>" },
                            albumArtist = cursor.stringOrNull(albumArtistCol),
                            trackNumber = trackNumber,
                            discNumber = discNumber,
                            durationMs = cursor.longOrNull(durationCol)?.coerceAtLeast(0L) ?: 0L,
                            mimeType = mimeType,
                            fileSizeBytes = cursor.longOrNull(sizeCol)?.coerceAtLeast(0L) ?: 0L,
                            lastModifiedMs = (cursor.longOrNull(modifiedCol) ?: 0L) * 1000L,
                            year = cursor.intOrNull(yearCol)?.takeIf { it > 0 }
                        )
                    }

                    rowResult.fold(
                        onSuccess = { item ->
                            if (item != null) items.add(item)
                        },
                        onFailure = {
                            errorCount++
                        }
                    )
                    if ((items.size + errorCount) % 50 == 0) {
                        onProgress?.invoke(items.size, errorCount)
                    }
                }
            }
        }

        queryResult.fold(
            onSuccess = {
                onProgress?.invoke(items.size, errorCount)
                if (errorCount > 0) {
                    emit(
                        SourceScanResult.PartialFailure(
                            items = items,
                            errorCount = errorCount,
                            message = "$errorCount MediaStore entries could not be read."
                        )
                    )
                } else {
                    emit(SourceScanResult.Success(items))
                }
            },
            onFailure = { err ->
                val reason = err.message ?: "Unable to query MediaStore audio."
                emit(
                    SourceScanResult.Unavailable(
                        availability = if (err is SecurityException) {
                            SourceAvailability.PERMISSION_REQUIRED
                        } else {
                            SourceAvailability.DETACHED
                        },
                        reason = reason
                    )
                )
            }
        )
    }.flowOn(ioDispatcher)

    private fun Cursor.stringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index)?.takeIf { it.isNotBlank() } else null

    private fun Cursor.intOrNull(index: Int): Int? =
        if (index >= 0 && !isNull(index)) getInt(index) else null

    private fun Cursor.longOrNull(index: Int): Long? =
        if (index >= 0 && !isNull(index)) getLong(index) else null

    companion object {
        const val MEDIA_STORE_SOURCE_ID = "mediastore"

        fun isPathExcluded(relativePath: String?, excludedPatterns: Set<String>): Boolean {
            if (relativePath.isNullOrBlank() || excludedPatterns.isEmpty()) return false
            val normPath = relativePath.replace('\\', '/').lowercase()
            return excludedPatterns.any { rawPattern ->
                val p = rawPattern.trim().replace('\\', '/').lowercase()
                p.isNotEmpty() && normPath.contains(p)
            }
        }
    }
}
