package com.choom.app.lyrics

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.choom.app.core.database.dao.LyricsDao
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.database.entity.LyricsEntity
import com.choom.app.core.database.entity.LyricsSource
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.database.entity.TrackLocationEntity
import com.choom.app.core.di.IoDispatcher
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val lyricsDao: LyricsDao,
    private val trackDao: TrackDao,
    private val sourceDao: SourceDao,
    private val embeddedExtractor: EmbeddedLyricsExtractor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observeParsedLyrics(trackId: String): Flow<ParsedLyrics> = flow {
        val existing = lyricsDao.getLyricsForTrack(trackId)
        if (existing == null) {
            extractAndCacheLyrics(trackId)
        }
        emitAll(
            lyricsDao.observeLyricsForTrack(trackId).map { entity ->
                if (entity == null) {
                    ParsedLyrics.Empty
                } else {
                    val source = runCatching { LyricsSource.valueOf(entity.source) }
                        .getOrDefault(LyricsSource.APP_MANAGED)
                    LrcParser.parse(entity.rawContent, source)
                }
            }
        )
    }.flowOn(ioDispatcher)

    private suspend fun extractAndCacheLyrics(trackId: String) {
        val track = trackDao.getTrackById(trackId) ?: return
        val locations = trackDao.getLocationsForTrack(trackId)
        val primaryLoc = locations.firstOrNull { it.isPrimary } ?: locations.firstOrNull() ?: return

        val sidecarRaw = findSidecarLrc(track, primaryLoc)
        if (!sidecarRaw.isNullOrBlank()) {
            val format = LrcParser.detectFormat(sidecarRaw)
            lyricsDao.upsertLyrics(
                LyricsEntity(
                    trackId = trackId,
                    format = format.name,
                    source = LyricsSource.SIDECAR_LRC.name,
                    rawContent = sidecarRaw.trim(),
                    contentHash = sha256(sidecarRaw.trim()),
                    updatedAt = System.currentTimeMillis()
                )
            )
            return
        }

        val uri = runCatching { Uri.parse(primaryLoc.contentUri) }.getOrNull() ?: return
        val extracted = embeddedExtractor.extract(
            uri = uri,
            mimeType = track.mimeType,
            displayName = primaryLoc.relativePath ?: track.title
        ) ?: return

        val format = LrcParser.detectFormat(extracted.rawText)
        lyricsDao.upsertLyrics(
            LyricsEntity(
                trackId = trackId,
                format = format.name,
                source = LyricsSource.EMBEDDED.name,
                rawContent = extracted.rawText,
                contentHash = sha256(extracted.rawText),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    internal suspend fun findSidecarLrc(
        track: TrackEntity,
        primaryLoc: TrackLocationEntity
    ): String? {
        val audioFileName = (primaryLoc.relativePath ?: track.title).substringAfterLast('/')
        val baseName = audioFileName.substringBeforeLast('.', audioFileName).trim()
        if (baseName.isEmpty()) return null
        val targetLrcName = "$baseName.lrc"

        val parsedUri = runCatching { Uri.parse(primaryLoc.contentUri) }.getOrNull()
        if (parsedUri?.scheme == "file") {
            val sibling = parsedUri.path?.let { File(it).parentFile }
                ?.listFiles()
                ?.firstOrNull { it.isFile && it.name.equals(targetLrcName, ignoreCase = true) }
            if (sibling != null && sibling.canRead()) {
                return runCatching { sibling.readText(Charsets.UTF_8) }
                    .getOrNull()?.takeIf { it.isNotBlank() }
            }
        }

        val safSources = sourceDao.getAllSources().filter {
            it.type == SourceType.SAF_TREE && it.availability == SourceAvailability.AVAILABLE && !it.treeUri.isNullOrBlank()
        }
        for (source in safSources) {
            val treeUri = runCatching { Uri.parse(source.treeUri) }.getOrNull() ?: continue
            val text = findLrcInSafTree(treeUri, primaryLoc.relativePath, targetLrcName)
            if (!text.isNullOrBlank()) return text
        }
        return null
    }

    private fun findLrcInSafTree(
        treeUri: Uri,
        relativePath: String?,
        targetLrcName: String
    ): String? = runCatching {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri) ?: return null
        var currentDocId = rootDocId
        val subDirs = relativePath
            ?.substringBeforeLast('/', "")
            ?.split('/')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        for (dirName in subDirs) {
            currentDocId = findChildDocumentId(treeUri, currentDocId, dirName, wantDirectory = true) ?: break
        }
        val lrcDocId = findChildDocumentId(treeUri, currentDocId, targetLrcName, wantDirectory = false)
            ?: if (currentDocId != rootDocId) {
                findChildDocumentId(treeUri, rootDocId, targetLrcName, wantDirectory = false)
            } else null

        if (lrcDocId != null) {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, lrcDocId)
            context.contentResolver.openInputStream(docUri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }?.takeIf { it.isNotBlank() }
        } else null
    }.getOrNull()

    private fun findChildDocumentId(
        treeUri: Uri,
        parentDocId: String,
        targetName: String,
        wantDirectory: Boolean
    ): String? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        return context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (idIdx < 0 || nameIdx < 0) continue
                val name = cursor.getString(nameIdx) ?: continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                if (isDir == wantDirectory && name.equals(targetName, ignoreCase = true)) {
                    return@use cursor.getString(idIdx)
                }
            }
            null
        }
    }

    suspend fun getRawLyrics(trackId: String): String = withContext(ioDispatcher) {
        lyricsDao.getLyricsForTrack(trackId)?.rawContent.orEmpty()
    }

    suspend fun saveAppManagedLyrics(trackId: String, rawContent: String) {
        withContext(ioDispatcher) {
            val trimmed = rawContent.trim()
            if (trimmed.isEmpty()) {
                lyricsDao.deleteLyrics(trackId)
                return@withContext
            }
            val format = LrcParser.detectFormat(trimmed)
            lyricsDao.upsertLyrics(
                LyricsEntity(
                    trackId = trackId,
                    format = format.name,
                    source = LyricsSource.APP_MANAGED.name,
                    rawContent = trimmed,
                    contentHash = sha256(trimmed),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteLyrics(trackId: String) {
        withContext(ioDispatcher) {
            lyricsDao.deleteLyrics(trackId)
        }
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
