package com.choom.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val onboardingSeen: Boolean = false,
    val restoreQueueOnLaunch: Boolean = true
)

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val state: Flow<AppPreferencesState> = dataStore.data.map { prefs ->
        val themeName = prefs[KEY_THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        AppPreferencesState(
            themeMode = themeMode,
            onboardingSeen = prefs[KEY_ONBOARDING_SEEN] ?: false,
            restoreQueueOnLaunch = prefs[KEY_RESTORE_QUEUE_ON_LAUNCH] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_SEEN] = seen }
    }

    suspend fun setRestoreQueueOnLaunch(restore: Boolean) {
        dataStore.edit { it[KEY_RESTORE_QUEUE_ON_LAUNCH] = restore }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        private val KEY_RESTORE_QUEUE_ON_LAUNCH = booleanPreferencesKey("restore_queue_on_launch")
    }
}
