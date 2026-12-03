package com.choom.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.datastore.AppPreferencesState
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.permissions.StoragePermissionHelper
import com.choom.app.ui.navigation.ChoomNavHost
import com.choom.app.ui.state.ChoomUiViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var storagePermissionHelper: StoragePermissionHelper

    @Inject
    lateinit var appPreferences: AppPreferences

    private val viewModel: ChoomUiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Read persisted theme synchronously before first frame to avoid wrong-theme flash (Section 3.2)
        val initialPrefs = runBlocking {
            runCatching { appPreferences.state.first() }.getOrDefault(AppPreferencesState())
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var hasPermission by remember {
                mutableStateOf(storagePermissionHelper.hasMediaStoreAudioPermission(this))
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                val granted = storagePermissionHelper.hasMediaStoreAudioPermission(this)
                hasPermission = granted
                viewModel.onAudioPermissionResult(granted)
            }

            val safTreeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { uri ->
                if (uri != null) {
                    viewModel.onSafTreeSelected(uri)
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(state.isPlaying) {
                if (state.isPlaying &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !storagePermissionHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            ChoomTheme(themeId = state.themeId) {
                val tokens = ChoomTheme.tokens
                SideEffect {
                    val statusScrim = tokens.colors.background.toArgb()
                    val navScrim = tokens.colors.backgroundDeep.toArgb()
                    enableEdgeToEdge(
                        statusBarStyle = if (tokens.isDark) {
                            SystemBarStyle.dark(statusScrim)
                        } else {
                            SystemBarStyle.light(statusScrim, statusScrim)
                        },
                        navigationBarStyle = if (tokens.isDark) {
                            SystemBarStyle.dark(navScrim)
                        } else {
                            SystemBarStyle.light(navScrim, navScrim)
                        }
                    )
                }

                ChoomNavHost(
                    state = state.copy(
                        themeId = state.themeId,
                        onboardingSeen = state.onboardingSeen || initialPrefs.onboardingSeen
                    ),
                    hasAudioPermission = hasPermission,
                    onRequestAudioPermission = {
                        permissionLauncher.launch(
                            storagePermissionHelper.requiredAudioPermissions().toTypedArray()
                        )
                    },
                    onAddFolderClick = { safTreeLauncher.launch(null) },
                    onSelectTheme = viewModel::selectTheme,
                    onCompleteOnboarding = viewModel::completeOnboarding,
                    onPlayTrack = viewModel::playTrack,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNextTrack = viewModel::skipNext,
                    onPreviousTrack = viewModel::skipPrevious,
                    onSeekToFraction = viewModel::seekToFraction,
                    onSeekToLyric = viewModel::seekToLyric,
                    onToggleLyricsAutoFollow = viewModel::toggleLyricsAutoFollow,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onClearQueue = viewModel::clearQueueExceptCurrent,
                    onSortChange = viewModel::setSongSort,
                    onToggleFavoritesFilter = viewModel::toggleFavoritesFilter,
                    onCreatePlaylist = viewModel::createPlaylist,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onSearchCategoryChange = viewModel::setSearchCategory,
                    onOpenMetadataEditor = viewModel::openMetadataEditor,
                    onUpdateMetadataDraft = viewModel::updateMetadataDraft,
                    onSaveMetadataDraft = viewModel::saveMetadataDraft,
                    onToggleRestoreQueue = viewModel::setRestoreQueueOnLaunch,
                    onToggleArtworkAmbience = viewModel::setArtworkAmbienceEnabled,
                    onToggleScan = viewModel::toggleScan,
                    onRetryPlayback = viewModel::retryPlayback
                )
            }
        }
    }
}
