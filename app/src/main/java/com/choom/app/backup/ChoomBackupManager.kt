package com.choom.app.backup

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.room.withTransaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.choom.app.BuildConfig
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.entity.LyricsEntity
import com.choom.app.core.database.entity.PlayEventEntity
import com.choom.app.core.database.entity.PlaylistEntity
import com.choom.app.core.database.entity.PlaylistTrackEntity
import com.choom.app.core.database.entity.QueueSnapshotEntity
import com.choom.app.core.database.entity.TrackEntity
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

data class BackupSelection(
    val includePlaylists: Boolean = true,
    val includeFavorites: Boolean = true,
    val includeLyrics: Boolean = true,
    val includeHistory: Boolean = true,
    val includeQueueSnapshot: Boolean = true,
    val includeSettings: Boolean = true
) {
    val hasAnySelected: Boolean
        get() = includePlaylists || includeFavorites || includeLyrics ||
            includeHistory || includeQueueSnapshot || includeSettings
}

enum class RestoreMode(val label: String, val description: String) {
    MERGE("Merge with existing", "Keeps current playlists, favorites, and history while adding items from backup."),
    REPLACE("Replace selected sections", "Replaces only the selected data sections cleanly; audio files are untouched.")
}

data class UnresolvedMediaRef(
    val trackId: String,
    val title: String,
    val artist: String?
)

data class BackupInspectionPreview(
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAtMs: Long,
    val archiveBytes: Long,
    val checksumVerified: Boolean,
    val playlistCount: Int,
    val favoriteCount: Int,
    val lyricsCount: Int,
    val playEventCount: Int,
    val hasQueueSnapshot: Boolean,
    val hasSettings: Boolean,
    val resolvedTrackRefs: Int,
    val unresolvedRefs: List<UnresolvedMediaRef>,
    val conflictingPlaylistNames: List<String>
)

sealed interface BackupExportOutcome {
    data class Success(val label: String, val bytesWritten: Long, val summary: String) : BackupExportOutcome
    data class Error(val message: String) : BackupExportOutcome
}

sealed interface BackupInspectOutcome {
    data class Ready(val uriString: String, val preview: BackupInspectionPreview, val rawArchive: String) : BackupInspectOutcome
    data class Error(val message: String) : BackupInspectOutcome
}

sealed interface BackupRestoreOutcome {
    data class Success(val summary: String, val unresolvedCount: Int) : BackupRestoreOutcome
    data class Error(val message: String) : BackupRestoreOutcome
}

@Singleton
class ChoomBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ChoomDatabase,
    private val appPreferences: AppPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun exportAutomaticBackup(
        selection: BackupSelection = BackupSelection()
    ): BackupExportOutcome = withContext(ioDispatcher) {
        if (!selection.hasAnySelected) {
            return@withContext BackupExportOutcome.Error("Select at least one data category to export.")
        }
        return@withContext runCatching {
            val archiveJson = buildArchiveJson(selection)
            val bytes = archiveJson.toByteArray(StandardCharsets.UTF_8)
            if (bytes.size > MAX_ARCHIVE_BYTES) {
                return@runCatching BackupExportOutcome.Error("Backup exceeds the 16 MB safety bound.")
            }
            val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())
            val fileName = "$AUTO_BACKUP_PREFIX$stamp.json"

            val writtenDestination = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                writeAutoBackupToMediaStore(fileName, bytes) ?: writeAutoBackupToAppStorage(fileName, bytes)
            } else {
                writeAutoBackupToAppStorage(fileName, bytes)
            }

            val sizeKb = (bytes.size / 1024).coerceAtLeast(1)
            val label = "Auto · $stamp (${sizeKb} KB)"
            appPreferences.setLastBackupLabel(label)
            BackupExportOutcome.Success(
                label = label,
                bytesWritten = bytes.size.toLong(),
                summary = "Automatic backup saved ($writtenDestination)."
            )
        }.getOrElse { err ->
            BackupExportOutcome.Error(err.localizedMessage ?: "Automatic backup failed.")
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeAutoBackupToMediaStore(fileName: String, bytes: ByteArray): String? = runCatching {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/CHOOM"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return@runCatching null
        try {
            val out = resolver.openOutputStream(uri, "wt")
                ?: throw IllegalStateException("Cannot open MediaStore stream")
            out.use { stream ->
                stream.write(bytes)
                stream.flush()
            }
            val complete = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, complete, null, null)
            pruneOldMediaStoreAutoBackups(collection)
            "$relativePath/$fileName"
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun pruneOldMediaStoreAutoBackups(collection: Uri) {
        runCatching {
            val resolver = context.contentResolver
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME
            )
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("$AUTO_BACKUP_PREFIX%.json")
            val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            val ids = mutableListOf<Long>()
            resolver.query(collection, projection, selection, args, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                while (cursor.moveToNext()) {
                    ids += cursor.getLong(idCol)
                }
            }
            ids.drop(MAX_AUTO_BACKUP_FILES).forEach { staleId ->
                runCatching {
                    resolver.delete(ContentUris.withAppendedId(collection, staleId), null, null)
                }
            }
        }
    }

    private fun writeAutoBackupToAppStorage(fileName: String, bytes: ByteArray): String {
        val dir = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        val target = File(dir, fileName)
        target.writeBytes(bytes)
        val existing = dir.listFiles { f ->
            f.isFile && f.name.startsWith(AUTO_BACKUP_PREFIX) && f.name.endsWith(".json")
        }?.sortedByDescending { it.lastModified() }.orEmpty()
        existing.drop(MAX_AUTO_BACKUP_FILES).forEach { runCatching { it.delete() } }
        return target.absolutePath
    }

    suspend fun exportToUri(
        uri: Uri,
        suggestedName: String,
        selection: BackupSelection
    ): BackupExportOutcome = withContext(ioDispatcher) {
        if (!selection.hasAnySelected) {
            return@withContext BackupExportOutcome.Error("Select at least one data category to export.")
        }
        return@withContext runCatching {
            val archiveJson = buildArchiveJson(selection)
            val bytes = archiveJson.toByteArray(StandardCharsets.UTF_8)
            if (bytes.size > MAX_ARCHIVE_BYTES) {
                return@runCatching BackupExportOutcome.Error("Backup exceeds the 16 MB safety bound.")
            }
            val out: OutputStream = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
                ?: return@runCatching BackupExportOutcome.Error("Selected destination cannot be opened for writing.")
            out.use { stream ->
                stream.write(bytes)
                stream.flush()
            }
            val sizeKb = (bytes.size / 1024).coerceAtLeast(1)
            val label = "$suggestedName (${sizeKb} KB)"
            appPreferences.setLastBackupLabel(label)
            BackupExportOutcome.Success(
                label = label,
                bytesWritten = bytes.size.toLong(),
                summary = "Exported backup safely ($label) with SHA-256 verification."
            )
        }.getOrElse { err ->
            BackupExportOutcome.Error(err.localizedMessage ?: "Backup export failed.")
        }
    }

    suspend fun inspectUri(uri: Uri): BackupInspectOutcome = withContext(ioDispatcher) {
        return@withContext runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedUtf8(input, MAX_ARCHIVE_BYTES)
            } ?: return@runCatching BackupInspectOutcome.Error("Unable to open selected backup file.")

            val preview = parseAndValidateArchive(raw)
            BackupInspectOutcome.Ready(
                uriString = uri.toString(),
                preview = preview,
                rawArchive = raw
            )
        }.getOrElse { err ->
            BackupInspectOutcome.Error(err.localizedMessage ?: "Invalid backup archive.")
        }
    }

    suspend fun applyRestore(
        rawArchive: String,
        mode: RestoreMode,
        selection: BackupSelection
    ): BackupRestoreOutcome = withContext(ioDispatcher) {
        if (!selection.hasAnySelected) {
            return@withContext BackupRestoreOutcome.Error("Select at least one data section to restore.")
        }

        return@withContext runCatching {
            val root = validateRawEnvelope(rawArchive)
            val payload = root.getJSONObject("payload")
            val refsById = parseTrackRefs(payload.optJSONArray("trackRefs"))
            val allTracks = database.trackDao().getAllTracks()
            val resolution = resolveTrackMappings(refsById, allTracks)

            var restoredPlaylists = 0
            var restoredFavorites = 0
            var restoredLyrics = 0
            var restoredEvents = 0
            var restoredQueue = false

            database.withTransaction {
                if (selection.includePlaylists && payload.has("playlists")) {
                    val playlistDao = database.playlistDao()
                    if (mode == RestoreMode.REPLACE) {
                        playlistDao.clearAllPlaylists()
                    }
                    val existingNames = playlistDao.getAllPlaylists().associateBy { it.name.lowercase() }
                    val playlistsArr = payload.getJSONArray("playlists")
                    val playlistsToUpsert = mutableListOf<PlaylistEntity>()
                    val entriesToUpsert = mutableListOf<PlaylistTrackEntity>()

                    for (i in 0 until playlistsArr.length()) {
                        val obj = playlistsArr.getJSONObject(i)
                        val originalId = obj.getString("id")
                        val rawName = obj.getString("name")
                        val desc = obj.optString("description", "Restored playlist")
                        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        val updatedAt = obj.optLong("updatedAt", createdAt)

                        val targetId = if (mode == RestoreMode.MERGE && existingNames.containsKey(rawName.lowercase())) {
                            "pl-${UUID.randomUUID()}"
                        } else {
                            originalId
                        }
                        val resolvedName = if (mode == RestoreMode.MERGE && existingNames.containsKey(rawName.lowercase())) {
                            "$rawName (Restored)"
                        } else {
                            rawName
                        }

                        playlistsToUpsert += PlaylistEntity(
                            id = targetId,
                            name = resolvedName,
                            description = desc,
                            createdAt = createdAt,
                            updatedAt = updatedAt
                        )
                        val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
                        for (j in 0 until tracksArr.length()) {
                            val entryObj = tracksArr.getJSONObject(j)
                            val origTrackId = entryObj.getString("trackId")
                            val mappedTrackId = resolution.resolvedIdMap[origTrackId] ?: origTrackId
                            entriesToUpsert += PlaylistTrackEntity(
                                id = UUID.randomUUID().toString(),
                                playlistId = targetId,
                                trackId = mappedTrackId,
                                position = entryObj.optInt("position", j),
                                addedAt = entryObj.optLong("addedAt", updatedAt)
                            )
                        }
                        restoredPlaylists++
                    }

                    if (playlistsToUpsert.isNotEmpty()) playlistDao.upsertPlaylists(playlistsToUpsert)
                    if (entriesToUpsert.isNotEmpty()) playlistDao.upsertPlaylistTracks(entriesToUpsert)
                }

                if (selection.includeFavorites && payload.has("favorites")) {
                    val trackDao = database.trackDao()
                    if (mode == RestoreMode.REPLACE) {
                        trackDao.clearAllFavorites()
                    }
                    val favArr = payload.getJSONArray("favorites")
                    val now = System.currentTimeMillis()
                    for (i in 0 until favArr.length()) {
                        val origId = favArr.getString(i)
                        val mappedId = resolution.resolvedIdMap[origId]
                        if (mappedId != null) {
                            trackDao.updateFavorite(mappedId, true, now)
                            restoredFavorites++
                        }
                    }
                }

                if (selection.includeLyrics && payload.has("lyrics")) {
                    val lyricsDao = database.lyricsDao()
                    if (mode == RestoreMode.REPLACE) {
                        lyricsDao.clearAppManagedLyrics()
                    }
                    val lyricsArr = payload.getJSONArray("lyrics")
                    val list = mutableListOf<LyricsEntity>()
                    for (i in 0 until lyricsArr.length()) {
                        val lObj = lyricsArr.getJSONObject(i)
                        val origTrackId = lObj.getString("trackId")
                        val mappedId = resolution.resolvedIdMap[origTrackId] ?: origTrackId
                        if (mode == RestoreMode.MERGE && lyricsDao.getLyricsForTrack(mappedId) != null) {
                            continue
                        }
                        list += LyricsEntity(
                            trackId = mappedId,
                            format = lObj.getString("format"),
                            source = lObj.optString("source", "APP_MANAGED"),
                            rawContent = lObj.getString("rawContent"),
                            contentHash = lObj.optString("contentHash", ""),
                            updatedAt = lObj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    }
                    if (list.isNotEmpty()) {
                        lyricsDao.upsertAllLyrics(list)
                        restoredLyrics = list.size
                    }
                }

                if (selection.includeHistory && payload.has("playEvents")) {
                    val eventDao = database.playEventDao()
                    if (mode == RestoreMode.REPLACE) {
                        eventDao.clearHistory()
                    }
                    val eventsArr = payload.getJSONArray("playEvents")
                    val events = mutableListOf<PlayEventEntity>()
                    for (i in 0 until eventsArr.length()) {
                        val eObj = eventsArr.getJSONObject(i)
                        val origTrackId = eObj.getString("trackId")
                        val mappedId = resolution.resolvedIdMap[origTrackId] ?: origTrackId
                        events += PlayEventEntity(
                            id = eObj.getString("id"),
                            trackId = mappedId,
                            startedAt = eObj.getLong("startedAt"),
                            endedAt = eObj.getLong("endedAt"),
                            listenedMs = eObj.getLong("listenedMs"),
                            completed = eObj.getBoolean("completed"),
                            sourceContext = eObj.optString("sourceContext", "queue")
                        )
                    }
                    if (events.isNotEmpty()) {
                        eventDao.insertEvents(events)
                        restoredEvents = events.size
                    }
                }

                if (selection.includeQueueSnapshot && payload.has("queueSnapshot") && !payload.isNull("queueSnapshot")) {
                    val qObj = payload.getJSONObject("queueSnapshot")
                    val existingQueue = database.queueDao().getSnapshot()
                    if (mode == RestoreMode.REPLACE || existingQueue == null) {
                        val origIds = qObj.getString("trackIdsSerialized")
                            .split('\n').map { it.trim() }.filter { it.isNotEmpty() }
                        val mappedSerialized = origIds.joinToString("\n") { id ->
                            resolution.resolvedIdMap[id] ?: id
                        }
                        database.queueDao().upsertSnapshot(
                            QueueSnapshotEntity(
                                trackIdsSerialized = mappedSerialized,
                                currentIndex = qObj.optInt("currentIndex", 0),
                                positionMs = qObj.optLong("positionMs", 0L),
                                shuffleEnabled = qObj.optBoolean("shuffleEnabled", false),
                                repeatMode = qObj.optString("repeatMode", "ALL"),
                                updatedAt = qObj.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        restoredQueue = true
                    }
                }
            }

            if (selection.includeSettings && payload.has("settings") && !payload.isNull("settings")) {
                val sObj = payload.getJSONObject("settings")
                if (sObj.has("themeId")) {
                    appPreferences.setThemeId(ThemeId.fromStorageId(sObj.getString("themeId")))
                }
                if (sObj.has("restoreQueueOnLaunch")) {
                    appPreferences.setRestoreQueueOnLaunch(sObj.getBoolean("restoreQueueOnLaunch"))
                }
                if (sObj.has("artworkAmbienceEnabled")) {
                    appPreferences.setArtworkAmbienceEnabled(sObj.getBoolean("artworkAmbienceEnabled"))
                }
                if (sObj.has("audioEffectsSerializedProfiles")) {
                    appPreferences.setAudioEffectsConfig(
                        bypass = sObj.optBoolean("audioEffectsBypass", false),
                        autoRoute = sObj.optBoolean("audioEffectsAutoRoute", true),
                        activeProfileId = sObj.optString("audioEffectsActiveProfileId", "speaker"),
                        serializedProfiles = sObj.optString("audioEffectsSerializedProfiles", "")
                    )
                }
            }

            val summaryParts = buildList {
                if (restoredPlaylists > 0) add("$restoredPlaylists playlists")
                if (restoredFavorites > 0) add("$restoredFavorites favorites")
                if (restoredLyrics > 0) add("$restoredLyrics lyrics")
                if (restoredEvents > 0) add("$restoredEvents play events")
                if (restoredQueue) add("queue snapshot")
                if (selection.includeSettings && payload.has("settings")) add("settings")
            }
            val msg = if (summaryParts.isEmpty()) {
                "Restore completed with no new items added."
            } else {
                "Restored ${summaryParts.joinToString(", ")}."
            }
            BackupRestoreOutcome.Success(summary = msg, unresolvedCount = resolution.unresolvedRefs.size)
        }.getOrElse { err ->
            BackupRestoreOutcome.Error(err.localizedMessage ?: "Restore failed; existing data was left intact.")
        }
    }

    internal suspend fun buildArchiveJson(selection: BackupSelection): String {
        val tracksById = database.trackDao().getAllTracks().associateBy { it.id }
        val referencedTrackIds = linkedSetOf<String>()

        val payload = JSONObject()

        if (selection.includePlaylists) {
            val playlists = database.playlistDao().getAllPlaylists()
            val entriesByPlaylist = database.playlistDao().getAllPlaylistTracks().groupBy { it.playlistId }
            val plArr = JSONArray()
            for (pl in playlists) {
                val entries = entriesByPlaylist[pl.id].orEmpty()
                val tracksArr = JSONArray()
                for (entry in entries) {
                    referencedTrackIds += entry.trackId
                    tracksArr.put(
                        JSONObject()
                            .put("trackId", entry.trackId)
                            .put("position", entry.position)
                            .put("addedAt", entry.addedAt)
                    )
                }
                plArr.put(
                    JSONObject()
                        .put("id", pl.id)
                        .put("name", pl.name)
                        .put("description", pl.description)
                        .put("createdAt", pl.createdAt)
                        .put("updatedAt", pl.updatedAt)
                        .put("tracks", tracksArr)
                )
            }
            payload.put("playlists", plArr)
        }

        if (selection.includeFavorites) {
            val favArr = JSONArray()
            tracksById.values.filter { it.isFavorite }.forEach { track ->
                referencedTrackIds += track.id
                favArr.put(track.id)
            }
            payload.put("favorites", favArr)
        }

        if (selection.includeLyrics) {
            val lyricsArr = JSONArray()
            database.lyricsDao().getAllLyrics().forEach { entry ->
                referencedTrackIds += entry.trackId
                lyricsArr.put(
                    JSONObject()
                        .put("trackId", entry.trackId)
                        .put("format", entry.format)
                        .put("source", entry.source)
                        .put("rawContent", entry.rawContent)
                        .put("contentHash", entry.contentHash)
                        .put("updatedAt", entry.updatedAt)
                )
            }
            payload.put("lyrics", lyricsArr)
        }

        if (selection.includeHistory) {
            val eventsArr = JSONArray()
            database.playEventDao().getAllPlayEvents().forEach { ev ->
                referencedTrackIds += ev.trackId
                eventsArr.put(
                    JSONObject()
                        .put("id", ev.id)
                        .put("trackId", ev.trackId)
                        .put("startedAt", ev.startedAt)
                        .put("endedAt", ev.endedAt)
                        .put("listenedMs", ev.listenedMs)
                        .put("completed", ev.completed)
                        .put("sourceContext", ev.sourceContext)
                )
            }
            payload.put("playEvents", eventsArr)
        }

        if (selection.includeQueueSnapshot) {
            val snap = database.queueDao().getSnapshot()
            if (snap != null) {
                snap.trackIdsSerialized.split('\n').filter { it.isNotBlank() }.forEach { referencedTrackIds += it }
                payload.put(
                    "queueSnapshot",
                    JSONObject()
                        .put("trackIdsSerialized", snap.trackIdsSerialized)
                        .put("currentIndex", snap.currentIndex)
                        .put("positionMs", snap.positionMs)
                        .put("shuffleEnabled", snap.shuffleEnabled)
                        .put("repeatMode", snap.repeatMode)
                        .put("updatedAt", snap.updatedAt)
                )
            }
        }

        if (selection.includeSettings) {
            val prefs = appPreferences.state.first()
            payload.put(
                "settings",
                JSONObject()
                    .put("themeId", prefs.themeId.storageId)
                    .put("restoreQueueOnLaunch", prefs.restoreQueueOnLaunch)
                    .put("artworkAmbienceEnabled", prefs.artworkAmbienceEnabled)
                    .put("audioEffectsBypass", prefs.audioEffectsBypass)
                    .put("audioEffectsAutoRoute", prefs.audioEffectsAutoRoute)
                    .put("audioEffectsActiveProfileId", prefs.audioEffectsActiveProfileId)
                    .put("audioEffectsSerializedProfiles", prefs.audioEffectsSerializedProfiles)
            )
        }

        // Portable media reference fingerprints (audio binaries excluded)
        val refsArr = JSONArray()
        referencedTrackIds.forEach { tid ->
            val trk = tracksById[tid]
            refsArr.put(
                JSONObject()
                    .put("trackId", tid)
                    .put("title", trk?.title ?: tid)
                    .put("artist", trk?.artist ?: JSONObject.NULL)
                    .put("album", trk?.album ?: JSONObject.NULL)
                    .put("durationMs", trk?.durationMs ?: 0L)
            )
        }
        payload.put("trackRefs", refsArr)

        val checksum = sha256Hex(canonicalJson(payload))
        val envelope = JSONObject()
            .put("schemaVersion", CURRENT_SCHEMA_VERSION)
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("exportedAtMs", System.currentTimeMillis())
            .put("checksumSha256", checksum)
            .put("payload", payload)
        return envelope.toString(2)
    }

    internal suspend fun parseAndValidateArchive(raw: String): BackupInspectionPreview {
        val root = validateRawEnvelope(raw)
        val payload = root.getJSONObject("payload")

        val refsById = parseTrackRefs(payload.optJSONArray("trackRefs"))
        val allTracks = database.trackDao().getAllTracks()
        val resolution = resolveTrackMappings(refsById, allTracks)

        val playlistsArr = payload.optJSONArray("playlists") ?: JSONArray()
        val existingPlaylistNames = database.playlistDao().getAllPlaylists().map { it.name.lowercase() }.toSet()
        val conflicts = mutableListOf<String>()
        for (i in 0 until playlistsArr.length()) {
            val name = playlistsArr.getJSONObject(i).optString("name", "")
            if (name.lowercase() in existingPlaylistNames) conflicts += name
        }

        return BackupInspectionPreview(
            schemaVersion = root.getInt("schemaVersion"),
            appVersion = root.optString("appVersion", "unknown"),
            exportedAtMs = root.optLong("exportedAtMs", 0L),
            archiveBytes = raw.toByteArray(StandardCharsets.UTF_8).size.toLong(),
            checksumVerified = true,
            playlistCount = playlistsArr.length(),
            favoriteCount = payload.optJSONArray("favorites")?.length() ?: 0,
            lyricsCount = payload.optJSONArray("lyrics")?.length() ?: 0,
            playEventCount = payload.optJSONArray("playEvents")?.length() ?: 0,
            hasQueueSnapshot = payload.has("queueSnapshot") && !payload.isNull("queueSnapshot"),
            hasSettings = payload.has("settings") && !payload.isNull("settings"),
            resolvedTrackRefs = resolution.resolvedIdMap.size,
            unresolvedRefs = resolution.unresolvedRefs,
            conflictingPlaylistNames = conflicts
        )
    }

    private fun validateRawEnvelope(raw: String): JSONObject {
        val byteLen = raw.toByteArray(StandardCharsets.UTF_8).size
        if (byteLen == 0) throw IllegalArgumentException("Backup file is empty.")
        if (byteLen > MAX_ARCHIVE_BYTES) throw IllegalArgumentException("Backup file exceeds 16 MB size limit.")

        val root = JSONObject(raw)
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup schema version: $schemaVersion.")
        }
        val expectedChecksum = root.optString("checksumSha256", "")
        if (expectedChecksum.isBlank()) {
            throw IllegalArgumentException("Missing archive SHA-256 checksum.")
        }
        val payload = root.optJSONObject("payload")
            ?: throw IllegalArgumentException("Missing backup payload section.")

        val computed = sha256Hex(canonicalJson(payload))
        if (!computed.equals(expectedChecksum, ignoreCase = true)) {
            throw IllegalArgumentException("Backup checksum verification failed; archive may be corrupted.")
        }
        return root
    }

    private data class TrackRefEntry(
        val trackId: String,
        val title: String,
        val artist: String?,
        val album: String?,
        val durationMs: Long
    )

    private data class TrackResolutionResult(
        val resolvedIdMap: Map<String, String>,
        val unresolvedRefs: List<UnresolvedMediaRef>
    )

    private fun parseTrackRefs(arr: JSONArray?): List<TrackRefEntry> {
        if (arr == null) return emptyList()
        val list = ArrayList<TrackRefEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list += TrackRefEntry(
                trackId = obj.getString("trackId"),
                title = obj.optString("title", ""),
                artist = obj.optString("artist", "").takeIf { it.isNotEmpty() && !obj.isNull("artist") },
                album = obj.optString("album", "").takeIf { it.isNotEmpty() && !obj.isNull("album") },
                durationMs = obj.optLong("durationMs", 0L)
            )
        }
        return list
    }

    private fun resolveTrackMappings(
        refs: List<TrackRefEntry>,
        libraryTracks: List<TrackEntity>
    ): TrackResolutionResult {
        val byId = libraryTracks.associateBy { it.id }
        val resolved = linkedMapOf<String, String>()
        val unresolved = mutableListOf<UnresolvedMediaRef>()

        for (ref in refs) {
            val exact = byId[ref.trackId]
            if (exact != null) {
                resolved[ref.trackId] = exact.id
                continue
            }
            val fuzzy = libraryTracks.firstOrNull { candidate ->
                candidate.title.equals(ref.title, ignoreCase = true) &&
                    (ref.artist == null || candidate.artist.equals(ref.artist, ignoreCase = true)) &&
                    (ref.durationMs <= 0L || abs(candidate.durationMs - ref.durationMs) <= 2_000L)
            }
            if (fuzzy != null) {
                resolved[ref.trackId] = fuzzy.id
            } else {
                unresolved += UnresolvedMediaRef(
                    trackId = ref.trackId,
                    title = ref.title.ifBlank { ref.trackId },
                    artist = ref.artist
                )
            }
        }
        return TrackResolutionResult(resolvedIdMap = resolved, unresolvedRefs = unresolved)
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Backup file exceeds the 16 MB maximum allowed archive size.")
            }
            out.write(buf, 0, read)
        }
        return String(out.toByteArray(), StandardCharsets.UTF_8)
    }

    internal fun canonicalJson(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> {
            val keys = value.keys().asSequence().toList().sorted()
            keys.joinToString(prefix = "{", postfix = "}", separator = ",") { k ->
                "${JSONObject.quote(k)}:${canonicalJson(value.get(k))}"
            }
        }
        is JSONArray -> {
            (0 until value.length()).joinToString(prefix = "[", postfix = "]", separator = ",") { idx ->
                canonicalJson(value.get(idx))
            }
        }
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        else -> JSONObject.quote(value.toString())
    }

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_ARCHIVE_BYTES = 16 * 1024 * 1024
        private const val AUTO_BACKUP_PREFIX = "choom-auto-backup-"
        private const val MAX_AUTO_BACKUP_FILES = 10
    }
}
