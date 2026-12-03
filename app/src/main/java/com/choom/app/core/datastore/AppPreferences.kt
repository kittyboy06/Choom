package com.choom.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.choom.app.core.design.theme.ThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class AppPreferencesState(
    val themeId: ThemeId = ThemeId.CYBERPUNK,
    val onboardingSeen: Boolean = false,
    val restoreQueueOnLaunch: Boolean = true,
    val artworkAmbienceEnabled: Boolean = true
)

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val state: Flow<AppPreferencesState> = dataStore.data.map { prefs ->
        AppPreferencesState(
            themeId = ThemeId.fromStorageId(prefs[KEY_THEME_ID]),
            onboardingSeen = prefs[KEY_ONBOARDING_SEEN] ?: false,
            restoreQueueOnLaunch = prefs[KEY_RESTORE_QUEUE_ON_LAUNCH] ?: true,
            artworkAmbienceEnabled = prefs[KEY_ARTWORK_AMBIENCE] ?: true
        )
    }

    suspend fun setThemeId(themeId: ThemeId) {
        dataStore.edit { it[KEY_THEME_ID] = themeId.storageId }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_SEEN] = seen }
    }

    suspend fun setRestoreQueueOnLaunch(restore: Boolean) {
        dataStore.edit { it[KEY_RESTORE_QUEUE_ON_LAUNCH] = restore }
    }

    suspend fun setArtworkAmbienceEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ARTWORK_AMBIENCE] = enabled }
    }

    companion object {
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")
        private val KEY_ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        private val KEY_RESTORE_QUEUE_ON_LAUNCH = booleanPreferencesKey("restore_queue_on_launch")
        private val KEY_ARTWORK_AMBIENCE = booleanPreferencesKey("artwork_ambience")
    }
}
