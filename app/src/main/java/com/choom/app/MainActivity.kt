package com.choom.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.datastore.AppPreferencesState
import com.choom.app.core.datastore.ThemeMode
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.ui.navigation.ChoomNavHost
import com.choom.app.ui.theme.ChoomTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var storagePermissionHelper: StoragePermissionHelper

    @Inject
    lateinit var appPreferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs by appPreferences.state.collectAsStateWithLifecycle(
                initialValue = AppPreferencesState()
            )
            var hasPermission by remember {
                mutableStateOf(storagePermissionHelper.hasMediaStoreAudioPermission(this))
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasPermission = storagePermissionHelper.hasMediaStoreAudioPermission(this)
            }

            val safTreeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { uri ->
                if (uri != null) {
                    storagePermissionHelper.takePersistableTreePermission(contentResolver, uri)
                }
            }

            val useDarkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            ChoomTheme(darkTheme = useDarkTheme) {
                ChoomNavHost(
                    startOnOnboarding = !prefs.onboardingSeen,
                    hasAudioPermission = hasPermission,
                    onRequestAudioPermission = {
                        permissionLauncher.launch(
                            storagePermissionHelper.requiredAudioPermissions().toTypedArray()
                        )
                    },
                    onAddFolderClick = {
                        safTreeLauncher.launch(null)
                    }
                )
            }
        }
    }
}
