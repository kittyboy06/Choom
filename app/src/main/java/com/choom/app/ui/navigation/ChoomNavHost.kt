package com.choom.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.choom.app.backup.BackupSelection
import com.choom.app.backup.RestoreMode
import com.choom.app.core.datastore.BackupFrequency
import com.choom.app.core.design.components.ChoomMiniPlayer
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.library.StatsPeriod
import com.choom.app.ui.model.MetadataDraft
import com.choom.app.ui.model.SearchCategory
import com.choom.app.ui.model.SongSortOption
import com.choom.app.ui.screens.AudioEffectsScreen
import com.choom.app.ui.screens.BackupRestoreScreen
import com.choom.app.ui.screens.HomeCategoryTab
import com.choom.app.ui.screens.HomeScreen
import com.choom.app.ui.screens.LibraryHubScreen
import com.choom.app.ui.screens.LibrarySection
import com.choom.app.ui.screens.ListeningStatsScreen
import com.choom.app.ui.screens.LyricsScreen
import com.choom.app.ui.screens.MetadataEditorScreen
import com.choom.app.ui.screens.NowPlayingScreen
import com.choom.app.ui.screens.OnboardingScreen
import com.choom.app.ui.screens.QueueScreen
import com.choom.app.ui.screens.SearchScreen
import com.choom.app.ui.screens.SettingsScreen
import com.choom.app.ui.screens.TrackActionDialog
import com.choom.app.ui.state.ChoomAppUiState

enum class ChoomRoute(val route: String, val label: String) {
    ONBOARDING("onboarding", "Welcome"),
    HOME("home", "Home"),
    LIBRARY("library", "Library"),
    SEARCH("search", "Search"),
    SETTINGS("settings", "Settings"),
    NOW_PLAYING("now_playing", "Now Playing"),
    QUEUE("queue", "Queue"),
    LYRICS("lyrics", "Lyrics"),
    METADATA_EDITOR("metadata_editor", "Metadata"),
    AUDIO_EFFECTS("audio_effects", "Audio Effects"),
    STATS("stats", "Listening Stats"),
    BACKUP_RESTORE("backup_restore", "Backup & Restore")
}

@Composable
fun ChoomNavHost(
    state: ChoomAppUiState,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onAddFolderClick: () -> Unit,
    onSelectTheme: (ThemeId) -> Unit,
    onCompleteOnboarding: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onSeekToLyric: (Int) -> Unit,
    onToggleLyricsAutoFollow: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onClearQueue: () -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchCategoryChange: (SearchCategory) -> Unit,
    onOpenMetadataEditor: (String) -> Unit,
    onUpdateMetadataDraft: ((MetadataDraft) -> MetadataDraft) -> Unit,
    onSaveMetadataDraft: () -> Unit,
    onToggleRestoreQueue: (Boolean) -> Unit,
    onToggleArtworkAmbience: (Boolean) -> Unit,
    onToggleScan: () -> Unit,
    onRetryPlayback: () -> Unit = {},
    onPlayNext: (String) -> Unit = {},
    onAddToQueue: (String) -> Unit = {},
    onAddTrackToPlaylist: (String, String) -> Unit = { _, _ -> },
    onPlayPlaylist: (String, Boolean) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onSaveLyrics: (String, String) -> Unit = { _, _ -> },
    onDeleteLyrics: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onSelectStatsPeriod: (StatsPeriod) -> Unit = {},
    onSetAudioEffectsBypass: (Boolean) -> Unit = {},
    onSetAudioEffectsAutoRoute: (Boolean) -> Unit = {},
    onSelectAudioProfile: (String) -> Unit = {},
    onSelectAudioPreset: (Int) -> Unit = {},
    onUpdateAudioBandLevel: (Int, Int) -> Unit = { _, _ -> },
    onSetAudioBassBoost: (Int) -> Unit = {},
    onResetAudioProfile: () -> Unit = {},
    onUpdateBackupSelection: ((BackupSelection) -> BackupSelection) -> Unit = {},
    onSelectRestoreMode: (RestoreMode) -> Unit = {},
    onExportBackupClick: () -> Unit = {},
    onInspectBackupClick: () -> Unit = {},
    onApplyBackupRestore: () -> Unit = {},
    onDismissBackupPreview: () -> Unit = {},
    onPlayAlbum: (String) -> Unit = {},
    onPlayArtist: (String) -> Unit = {},
    onPlayAlbumWithShuffle: (String, Boolean) -> Unit = { title, _ -> onPlayAlbum(title) },
    onPlayArtistWithShuffle: (String, Boolean) -> Unit = { name, _ -> onPlayArtist(name) },
    onRenamePlaylist: (String, String, String) -> Unit = { _, _, _ -> },
    onRemovePlaylistEntry: (String, String) -> Unit = { _, _ -> },
    onRemoveFolderSource: (String) -> Unit = {},
    onMovePlaylistEntry: (String, Int, Int) -> Unit = { _, _, _ -> },
    onAppendPlaylist: (String) -> Unit = {},
    onSaveQueueAsPlaylist: (String, String) -> Unit = { _, _ -> },
    onCyclePlaybackSpeed: () -> Unit = {},
    onAddExcludedFolder: (String) -> Unit = {},
    onRemoveExcludedFolder: (String) -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    hasUnrestrictedBatteryAccess: Boolean = true,
    onRequestBatteryOptimization: () -> Unit = {},
    onSelectBackupFrequency: (BackupFrequency) -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val tokens = ChoomTheme.tokens
    val startDestination = if (state.onboardingSeen) ChoomRoute.HOME.route else ChoomRoute.ONBOARDING.route
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var librarySection by rememberSaveable { mutableStateOf(LibrarySection.SONGS) }
    var actionTrackId by rememberSaveable { mutableStateOf<String?>(null) }

    val bottomDestinations = listOf(
        ChoomRoute.HOME,
        ChoomRoute.LIBRARY,
        ChoomRoute.SEARCH,
        ChoomRoute.SETTINGS
    )

    val showBottomChrome = currentRoute in bottomDestinations.map { it.route }

    Scaffold(
        containerColor = tokens.colors.background,
        bottomBar = {
            if (showBottomChrome) {
                Column(modifier = Modifier.background(tokens.colors.background)) {
                    val activeTrack = state.currentTrack
                    if (activeTrack != null) {
                        ChoomMiniPlayer(
                            title = activeTrack.title,
                            artist = activeTrack.artist,
                            artworkSeed = activeTrack.artworkSeed,
                            artworkUri = activeTrack.artworkUri,
                            progress = state.playbackProgress,
                            isPlaying = state.isPlaying,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNextTrack,
                            onOpenNowPlaying = {
                                navController.navigate(ChoomRoute.NOW_PLAYING.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    HorizontalDivider(
                        thickness = tokens.elevation.cardBorderWidth,
                        color = tokens.colors.border
                    )
                    NavigationBar(
                        containerColor = tokens.colors.backgroundDeep
                    ) {
                        bottomDestinations.forEach { destination ->
                            val icon = when (destination) {
                                ChoomRoute.HOME -> Icons.Filled.Home
                                ChoomRoute.LIBRARY -> Icons.Filled.LibraryMusic
                                ChoomRoute.SEARCH -> Icons.Filled.Search
                                ChoomRoute.SETTINGS -> Icons.Filled.Settings
                                else -> Icons.Filled.Home
                            }
                            NavigationBarItem(
                                selected = currentRoute == destination.route,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(ChoomRoute.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(icon, contentDescription = destination.label) },
                                label = { Text(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tokens.colors.onSelected,
                                    selectedTextColor = if (tokens.isDark) {
                                        tokens.colors.actionPrimary
                                    } else {
                                        tokens.colors.textPrimary
                                    },
                                    indicatorColor = tokens.colors.selected,
                                    unselectedIconColor = tokens.colors.textSecondary,
                                    unselectedTextColor = tokens.colors.textSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(ChoomRoute.ONBOARDING.route) {
                OnboardingScreen(
                    selectedThemeId = state.themeId,
                    hasAudioPermission = hasAudioPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    hasUnrestrictedBatteryAccess = hasUnrestrictedBatteryAccess,
                    restoreQueueOnLaunch = state.restoreQueueOnLaunch,
                    backupFrequency = state.backupFrequency,
                    onSelectTheme = onSelectTheme,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onAddFolderClick = onAddFolderClick,
                    onToggleRestoreQueue = onToggleRestoreQueue,
                    onSelectBackupFrequency = onSelectBackupFrequency,
                    onContinueToLibrary = {
                        onCompleteOnboarding()
                        navController.navigate(ChoomRoute.HOME.route) {
                            popUpTo(ChoomRoute.ONBOARDING.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(ChoomRoute.HOME.route) {
                HomeScreen(
                    state = state,
                    onCategorySelected = { tab ->
                        if (tab != HomeCategoryTab.HOME) {
                            librarySection = when (tab) {
                                HomeCategoryTab.SONGS -> LibrarySection.SONGS
                                HomeCategoryTab.ALBUMS -> LibrarySection.ALBUMS
                                HomeCategoryTab.ARTISTS -> LibrarySection.ARTISTS
                                HomeCategoryTab.PLAYLISTS -> LibrarySection.PLAYLISTS
                                HomeCategoryTab.FOLDERS -> LibrarySection.FOLDERS
                                HomeCategoryTab.HOME -> LibrarySection.SONGS
                            }
                            navController.navigate(ChoomRoute.LIBRARY.route) {
                                popUpTo(ChoomRoute.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onPlayTrack = onPlayTrack,
                    onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                    onOpenSearch = {
                        navController.navigate(ChoomRoute.SEARCH.route) {
                            popUpTo(ChoomRoute.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenSettings = {
                        navController.navigate(ChoomRoute.SETTINGS.route) {
                            popUpTo(ChoomRoute.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onToggleScan = onToggleScan
                )
            }

            composable(ChoomRoute.LIBRARY.route) {
                LibraryHubScreen(
                    state = state,
                    selectedSection = librarySection,
                    onSelectSection = { librarySection = it },
                    onPlayTrack = onPlayTrack,
                    onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                    onSortChange = onSortChange,
                    onToggleFavorites = onToggleFavoritesFilter,
                    onCreatePlaylist = onCreatePlaylist,
                    onPlayPlaylist = onPlayPlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onAddFolderClick = onAddFolderClick,
                    onPlayAlbum = onPlayAlbumWithShuffle,
                    onPlayArtist = onPlayArtistWithShuffle,
                    onRenamePlaylist = onRenamePlaylist,
                    onRemovePlaylistEntry = onRemovePlaylistEntry,
                    onMovePlaylistEntry = onMovePlaylistEntry,
                    onAppendPlaylist = onAppendPlaylist,
                    onRemoveFolderSource = onRemoveFolderSource
                )
            }

            composable(ChoomRoute.SEARCH.route) {
                SearchScreen(
                    state = state,
                    onQueryChange = onSearchQueryChange,
                    onCategoryChange = onSearchCategoryChange,
                    onPlayTrack = onPlayTrack,
                    onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                    onPlayAlbum = onPlayAlbum,
                    onPlayArtist = onPlayArtist,
                    onPlayPlaylist = onPlayPlaylist
                )
            }

            composable(ChoomRoute.SETTINGS.route) {
                SettingsScreen(
                    state = state,
                    hasAudioPermission = hasAudioPermission,
                    hasUnrestrictedBatteryAccess = hasUnrestrictedBatteryAccess,
                    onSelectTheme = onSelectTheme,
                    onToggleRestoreQueue = onToggleRestoreQueue,
                    onToggleArtworkAmbience = onToggleArtworkAmbience,
                    onToggleScan = onToggleScan,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onAddFolderClick = onAddFolderClick,
                    onClearHistory = onClearHistory,
                    onOpenAudioEffects = { navController.navigate(ChoomRoute.AUDIO_EFFECTS.route) },
                    onOpenStats = { navController.navigate(ChoomRoute.STATS.route) },
                    onOpenBackupRestore = { navController.navigate(ChoomRoute.BACKUP_RESTORE.route) },
                    onAddExcludedFolder = onAddExcludedFolder,
                    onRemoveExcludedFolder = onRemoveExcludedFolder
                )
            }

            composable(ChoomRoute.NOW_PLAYING.route) {
                NowPlayingScreen(
                    state = state,
                    onDismiss = { navController.popBackStack() },
                    onOpenQueue = { navController.navigate(ChoomRoute.QUEUE.route) },
                    onOpenLyrics = { navController.navigate(ChoomRoute.LYRICS.route) },
                    onOpenMetadata = { trackId ->
                        onOpenMetadataEditor(trackId)
                        navController.navigate(ChoomRoute.METADATA_EDITOR.route)
                    },
                    onToggleFavorite = onToggleFavorite,
                    onSeek = onSeekToFraction,
                    onTogglePlayPause = onTogglePlayPause,
                    onPrevious = onPreviousTrack,
                    onNext = onNextTrack,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onRetryPlayback = onRetryPlayback,
                    onOpenAudioEffects = { navController.navigate(ChoomRoute.AUDIO_EFFECTS.route) },
                    onCyclePlaybackSpeed = onCyclePlaybackSpeed
                )
            }

            composable(ChoomRoute.QUEUE.route) {
                QueueScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onPlayTrack = onPlayTrack,
                    onMoveItem = onMoveQueueItem,
                    onRemoveItem = onRemoveFromQueue,
                    onClearUpcoming = onClearQueue,
                    onSaveQueueAsPlaylist = onSaveQueueAsPlaylist
                )
            }

            composable(ChoomRoute.LYRICS.route) {
                LyricsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSeekToLine = onSeekToLyric,
                    onToggleAutoFollow = onToggleLyricsAutoFollow,
                    onSaveLyrics = onSaveLyrics,
                    onDeleteLyrics = onDeleteLyrics
                )
            }

            composable(ChoomRoute.METADATA_EDITOR.route) {
                MetadataEditorScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onDraftChange = onUpdateMetadataDraft,
                    onConfirmSave = onSaveMetadataDraft
                )
            }

            composable(ChoomRoute.AUDIO_EFFECTS.route) {
                AudioEffectsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSetBypass = onSetAudioEffectsBypass,
                    onSetAutoRoute = onSetAudioEffectsAutoRoute,
                    onSelectProfile = onSelectAudioProfile,
                    onSelectPreset = onSelectAudioPreset,
                    onUpdateBandLevel = onUpdateAudioBandLevel,
                    onSetBassBoost = onSetAudioBassBoost,
                    onResetProfile = onResetAudioProfile
                )
            }

            composable(ChoomRoute.STATS.route) {
                ListeningStatsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSelectPeriod = onSelectStatsPeriod,
                    onPlayTrack = onPlayTrack,
                    onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                    onClearHistory = onClearHistory
                )
            }

            composable(ChoomRoute.BACKUP_RESTORE.route) {
                BackupRestoreScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onUpdateSelection = onUpdateBackupSelection,
                    onSelectRestoreMode = onSelectRestoreMode,
                    onExportClick = onExportBackupClick,
                    onInspectArchiveClick = onInspectBackupClick,
                    onConfirmRestore = onApplyBackupRestore,
                    onDismissPreview = onDismissBackupPreview,
                    onSelectBackupFrequency = onSelectBackupFrequency
                )
            }
        }
    }

    val targetActionTrack = actionTrackId?.let { id ->
        state.tracks.firstOrNull { it.id == id }
    }
    if (targetActionTrack != null) {
        TrackActionDialog(
            track = targetActionTrack,
            playlists = state.playlists,
            trackStat = state.trackStatsById[targetActionTrack.id],
            onDismiss = { actionTrackId = null },
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddTrackToPlaylist,
            onToggleFavorite = onToggleFavorite,
            onEditMetadata = { trackId ->
                onOpenMetadataEditor(trackId)
                navController.navigate(ChoomRoute.METADATA_EDITOR.route)
            }
        )
    }
}
