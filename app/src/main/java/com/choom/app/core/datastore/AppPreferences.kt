package com.choom.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.choom.app.core.design.theme.ThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class BackupFrequency(
    val storageId: String,
    val label: String,
    val description: String
) {
    MANUAL("manual", "Manual only", "Export archives manually whenever you choose."),
    DAILY("daily", "Daily automatic", "Automatically saves a backup to Documents/CHOOM every day."),
    WEEKLY("weekly", "Weekly automatic", "Automatically saves a backup to Documents/CHOOM every week."),
    MONTHLY("monthly", "Monthly automatic", "Automatically saves a backup to Documents/CHOOM every month.");

    companion object {
        fun fromStorageId(id: String?): BackupFrequency =
            entries.firstOrNull { it.storageId == id } ?: WEEKLY
    }
}

data class AppPreferencesState(
    val themeId: ThemeId = ThemeId.NEO_BRUTALISM,
    val onboardingSeen: Boolean = false,
    val restoreQueueOnLaunch: Boolean = true,
    val artworkAmbienceEnabled: Boolean = true,
    val audioEffectsBypass: Boolean = false,
    val audioEffectsAutoRoute: Boolean = true,
    val audioEffectsActiveProfileId: String = "speaker",
    val audioEffectsSerializedProfiles: String = "",
    val lastBackupLabel: String = "No backup exported yet",
    val excludedFolderPatterns: Set<String> = emptySet(),
    val backupFrequency: BackupFrequency = BackupFrequency.WEEKLY,
    val searchHistory: List<String> = emptyList()
)

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val state: Flow<AppPreferencesState> = dataStore.data.map { prefs ->
        AppPreferencesState(
            themeId = ThemeId.fromStorageId(prefs[KEY_THEME_ID]),
            onboardingSeen = prefs[KEY_ONBOARDING_SEEN] ?: false,
            restoreQueueOnLaunch = true,
            artworkAmbienceEnabled = prefs[KEY_ARTWORK_AMBIENCE] ?: true,
            audioEffectsBypass = prefs[KEY_EFFECTS_BYPASS] ?: false,
            audioEffectsAutoRoute = prefs[KEY_EFFECTS_AUTO_ROUTE] ?: true,
            audioEffectsActiveProfileId = prefs[KEY_EFFECTS_PROFILE_ID] ?: "speaker",
            audioEffectsSerializedProfiles = prefs[KEY_EFFECTS_PROFILES] ?: "",
            lastBackupLabel = prefs[KEY_LAST_BACKUP_LABEL] ?: "No backup exported yet",
            excludedFolderPatterns = prefs[KEY_EXCLUDED_FOLDERS] ?: emptySet(),
            backupFrequency = BackupFrequency.fromStorageId(prefs[KEY_BACKUP_FREQUENCY]),
            searchHistory = decodeSearchHistory(prefs[KEY_SEARCH_HISTORY])
        )
    }

    suspend fun setThemeId(themeId: ThemeId) {
        dataStore.edit { it[KEY_THEME_ID] = themeId.storageId }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_SEEN] = seen }
    }

    suspend fun setRestoreQueueOnLaunch(restore: Boolean) {
        dataStore.edit { it[KEY_RESTORE_QUEUE_ON_LAUNCH] = true }
    }

    suspend fun setArtworkAmbienceEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ARTWORK_AMBIENCE] = enabled }
    }

    suspend fun setAudioEffectsConfig(
        bypass: Boolean,
        autoRoute: Boolean,
        activeProfileId: String,
        serializedProfiles: String
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_EFFECTS_BYPASS] = bypass
            prefs[KEY_EFFECTS_AUTO_ROUTE] = autoRoute
            prefs[KEY_EFFECTS_PROFILE_ID] = activeProfileId
            prefs[KEY_EFFECTS_PROFILES] = serializedProfiles
        }
    }

    suspend fun setLastBackupLabel(label: String) {
        dataStore.edit { it[KEY_LAST_BACKUP_LABEL] = label }
    }

    suspend fun setExcludedFolderPatterns(patterns: Set<String>) {
        dataStore.edit { prefs ->
            prefs[KEY_EXCLUDED_FOLDERS] = patterns.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
    }

    suspend fun setBackupFrequency(frequency: BackupFrequency) {
        dataStore.edit { it[KEY_BACKUP_FREQUENCY] = frequency.storageId }
    }

    suspend fun addSearchHistory(query: String) {
        val clean = query.trim().replace("\n", " ")
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeSearchHistory(prefs[KEY_SEARCH_HISTORY])
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
                .take(MAX_SEARCH_HISTORY_ITEMS)
            prefs[KEY_SEARCH_HISTORY] = updated.joinToString("\n")
        }
    }

    suspend fun removeSearchHistory(query: String) {
        val clean = query.trim()
        dataStore.edit { prefs ->
            val current = decodeSearchHistory(prefs[KEY_SEARCH_HISTORY])
            val updated = current.filterNot { it.equals(clean, ignoreCase = true) }
            prefs[KEY_SEARCH_HISTORY] = updated.joinToString("\n")
        }
    }

    suspend fun clearSearchHistory() {
        dataStore.edit { it[KEY_SEARCH_HISTORY] = "" }
    }

    private fun decodeSearchHistory(raw: String?): List<String> =
        raw.orEmpty()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    companion object {
        private const val MAX_SEARCH_HISTORY_ITEMS = 15
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")
        private val KEY_ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        private val KEY_RESTORE_QUEUE_ON_LAUNCH = booleanPreferencesKey("restore_queue_on_launch")
        private val KEY_ARTWORK_AMBIENCE = booleanPreferencesKey("artwork_ambience")
        private val KEY_EFFECTS_BYPASS = booleanPreferencesKey("audio_effects_bypass")
        private val KEY_EFFECTS_AUTO_ROUTE = booleanPreferencesKey("audio_effects_auto_route")
        private val KEY_EFFECTS_PROFILE_ID = stringPreferencesKey("audio_effects_profile_id")
        private val KEY_EFFECTS_PROFILES = stringPreferencesKey("audio_effects_profiles")
        private val KEY_LAST_BACKUP_LABEL = stringPreferencesKey("last_backup_label")
        private val KEY_EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folder_patterns")
        private val KEY_BACKUP_FREQUENCY = stringPreferencesKey("backup_frequency")
        private val KEY_SEARCH_HISTORY = stringPreferencesKey("search_history")
    }
}
