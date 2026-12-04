package com.choom.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
import com.choom.app.ui.screens.BrowseScreen
import com.choom.app.ui.screens.FoldersScreen
import com.choom.app.ui.screens.HelpInfoScreen
import com.choom.app.ui.screens.ListeningStatsScreen
import com.choom.app.ui.screens.LyricsScreen
import com.choom.app.ui.screens.MetadataEditorScreen
import com.choom.app.ui.screens.MoreMenuScreen
import com.choom.app.ui.screens.NowPlayingScreen
import com.choom.app.ui.screens.OnboardingScreen
import com.choom.app.ui.screens.PlaylistsScreen
import com.choom.app.ui.screens.QueueScreen
import com.choom.app.ui.screens.SearchScreen
import com.choom.app.ui.screens.SettingsScreen
import com.choom.app.ui.screens.TrackActionDialog
import com.choom.app.ui.state.ChoomAppUiState
import kotlinx.coroutines.launch

enum class ChoomRoute(val route: String, val label: String) {
    ONBOARDING("onboarding", "Welcome"),
    MAIN_TABS("main_tabs", "Main"),
    NOW_PLAYING("now_playing", "Playing"),
    QUEUE("queue", "Queue"),
    BROWSE("browse", "Browse"),
    PLAYLISTS("playlists", "Playlists"),
    SEARCH("search", "Search"),
    MORE("more", "Menu"),
    LYRICS("lyrics", "Lyrics"),
    METADATA_EDITOR("metadata_editor", "Metadata"),
    AUDIO_EFFECTS("audio_effects", "Audio Effects"),
    STATS("stats", "Listening Stats"),
    BACKUP_RESTORE("backup_restore", "Backup & Restore"),
    SETTINGS("settings", "Settings"),
    FOLDERS("folders", "Folders"),
    HELP_INFO("help_info", "Help & Info")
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
    onSelectQueue: (String) -> Unit = {},
    onActivateQueue: (String, String?) -> Unit = { _, _ -> },
    onCreateQueue: (String?) -> Unit = {},
    onRenameQueue: (String, String) -> Unit = { _, _ -> },
    onDeleteQueue: (String) -> Unit = {},
    onMoveQueueItemInQueue: (String, Int, Int) -> Unit = { _, from, to -> onMoveQueueItem(from, to) },
    onRemoveFromQueueInQueue: (String, String) -> Unit = { _, tid -> onRemoveFromQueue(tid) },
    onClearQueueInQueue: (String) -> Unit = { _ -> onClearQueue() },
    onPlayAllSongs: (Boolean) -> Unit = {},
    onPlayFavoriteSongs: (Boolean) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepTimerEndOfTrack: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onSetMediaVolume: (Float) -> Unit = {},
    onSubmitSearchQuery: (String) -> Unit = {},
    onRemoveSearchHistoryItem: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val tokens = ChoomTheme.tokens
    val reducedMotion = ChoomTheme.reducedMotion
    val startDestination = if (state.onboardingSeen) ChoomRoute.MAIN_TABS.route else ChoomRoute.ONBOARDING.route
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val coroutineScope = rememberCoroutineScope()

    var actionTrackId by rememberSaveable { mutableStateOf<String?>(null) }

    val bottomDestinations = listOf(
        ChoomRoute.NOW_PLAYING,
        ChoomRoute.QUEUE,
        ChoomRoute.BROWSE,
        ChoomRoute.PLAYLISTS,
        ChoomRoute.SEARCH,
        ChoomRoute.MORE
    )
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { bottomDestinations.size })

    val slideToTab: (Int) -> Unit = { targetPage ->
        val safePage = targetPage.coerceIn(0, bottomDestinations.lastIndex)
        coroutineScope.launch {
            if (reducedMotion) {
                pagerState.scrollToPage(safePage)
            } else {
                pagerState.animateScrollToPage(
                    page = safePage,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val isMainTabsActive = currentRoute == ChoomRoute.MAIN_TABS.route
    val activeTabIndex = pagerState.currentPage
    val showMiniPlayer = isMainTabsActive && activeTabIndex != 0

    Scaffold(
        containerColor = tokens.colors.background,
        bottomBar = {
            if (isMainTabsActive) {
                Column(modifier = Modifier.background(tokens.colors.background)) {
                    val activeTrack = state.currentTrack
                    AnimatedVisibility(
                        visible = showMiniPlayer && activeTrack != null,
                        enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                    ) {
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
                                onOpenNowPlaying = { slideToTab(0) }
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = tokens.elevation.cardBorderWidth,
                        color = tokens.colors.border
                    )
                    NavigationBar(
                        containerColor = tokens.colors.backgroundDeep
                    ) {
                        bottomDestinations.forEachIndexed { idx, destination ->
                            val icon = when (destination) {
                                ChoomRoute.NOW_PLAYING -> Icons.Filled.PlayCircle
                                ChoomRoute.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
                                ChoomRoute.BROWSE -> Icons.Filled.Album
                                ChoomRoute.PLAYLISTS -> Icons.Filled.LibraryMusic
                                ChoomRoute.SEARCH -> Icons.Filled.Search
                                ChoomRoute.MORE -> Icons.Filled.GridView
                                else -> Icons.Filled.PlayCircle
                            }
                            NavigationBarItem(
                                selected = activeTabIndex == idx,
                                onClick = { slideToTab(idx) },
                                icon = { Icon(icon, contentDescription = destination.label) },
                                label = {
                                    Text(
                                        text = destination.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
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
            enterTransition = {
                fadeIn(tween(200)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 }
            },
            exitTransition = {
                fadeOut(tween(180))
            },
            popEnterTransition = {
                fadeIn(tween(200))
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 }
            },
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
                    backupFrequency = state.backupFrequency,
                    onSelectTheme = onSelectTheme,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onAddFolderClick = onAddFolderClick,
                    onSelectBackupFrequency = onSelectBackupFrequency,
                    onContinueToLibrary = {
                        onCompleteOnboarding()
                        navController.navigate(ChoomRoute.MAIN_TABS.route) {
                            popUpTo(ChoomRoute.ONBOARDING.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(ChoomRoute.MAIN_TABS.route) {
                BackHandler(enabled = pagerState.currentPage != 0) {
                    slideToTab(0)
                }
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { bottomDestinations[it].route },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_tab_pager")
                ) { page ->
                    when (bottomDestinations[page]) {
                        ChoomRoute.NOW_PLAYING -> NowPlayingScreen(
                            state = state,
                            showDismissButton = false,
                            onOpenQueue = { slideToTab(1) },
                            onOpenLyrics = { navController.navigate(ChoomRoute.LYRICS.route) },
                            onOpenMetadata = { trackId ->
                                onOpenMetadataEditor(trackId)
                                navController.navigate(ChoomRoute.METADATA_EDITOR.route)
                            },
                            onAddToPlaylistClick = { trackId -> actionTrackId = trackId },
                            onToggleFavorite = onToggleFavorite,
                            onSeek = onSeekToFraction,
                            onSetVolume = onSetMediaVolume,
                            onTogglePlayPause = onTogglePlayPause,
                            onPrevious = onPreviousTrack,
                            onNext = onNextTrack,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onRetryPlayback = onRetryPlayback,
                            onOpenAudioEffects = { navController.navigate(ChoomRoute.AUDIO_EFFECTS.route) },
                            onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                            onOpenPlaylistsTab = { slideToTab(3) },
                            onPlayAllSongs = { onPlayAllSongs(false) }
                        )

                        ChoomRoute.QUEUE -> QueueScreen(
                            state = state,
                            showBackButton = false,
                            onPlayTrack = onPlayTrack,
                            onSelectQueue = onSelectQueue,
                            onActivateQueue = onActivateQueue,
                            onCreateQueue = onCreateQueue,
                            onRenameQueue = onRenameQueue,
                            onDeleteQueue = onDeleteQueue,
                            onMoveItem = onMoveQueueItemInQueue,
                            onRemoveItem = onRemoveFromQueueInQueue,
                            onClearQueue = onClearQueueInQueue,
                            onSaveQueueAsPlaylist = onSaveQueueAsPlaylist
                        )

                        ChoomRoute.BROWSE -> BrowseScreen(
                            state = state,
                            onPlayTrack = onPlayTrack,
                            onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                            onPlayAlbum = onPlayAlbumWithShuffle,
                            onPlayArtist = onPlayArtistWithShuffle
                        )

                        ChoomRoute.PLAYLISTS -> PlaylistsScreen(
                            state = state,
                            onPlayTrack = onPlayTrack,
                            onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                            onSortChange = onSortChange,
                            onToggleFavoritesFilter = onToggleFavoritesFilter,
                            onPlayAllSongs = onPlayAllSongs,
                            onPlayFavoriteSongs = onPlayFavoriteSongs,
                            onCreatePlaylist = onCreatePlaylist,
                            onPlayPlaylist = onPlayPlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onRenamePlaylist = onRenamePlaylist,
                            onRemovePlaylistEntry = onRemovePlaylistEntry,
                            onMovePlaylistEntry = onMovePlaylistEntry,
                            onAppendPlaylist = onAppendPlaylist
                        )

                        ChoomRoute.SEARCH -> SearchScreen(
                            state = state,
                            onQueryChange = onSearchQueryChange,
                            onCategoryChange = onSearchCategoryChange,
                            onPlayTrack = onPlayTrack,
                            onOpenTrackDetails = { trackId -> actionTrackId = trackId },
                            onPlayAlbum = onPlayAlbum,
                            onPlayArtist = onPlayArtist,
                            onPlayPlaylist = onPlayPlaylist,
                            onSubmitQuery = onSubmitSearchQuery,
                            onRemoveHistoryItem = onRemoveSearchHistoryItem,
                            onClearHistory = onClearSearchHistory
                        )

                        ChoomRoute.MORE -> MoreMenuScreen(
                            state = state,
                            hasAudioPermission = hasAudioPermission,
                            hasUnrestrictedBatteryAccess = hasUnrestrictedBatteryAccess,
                            onOpenEqualizer = { navController.navigate(ChoomRoute.AUDIO_EFFECTS.route) },
                            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
                            onSetSleepTimerEndOfTrack = onSetSleepTimerEndOfTrack,
                            onCancelSleepTimer = onCancelSleepTimer,
                            onToggleScan = onToggleScan,
                            onOpenSettings = { navController.navigate(ChoomRoute.SETTINGS.route) },
                            onOpenBackupRestore = { navController.navigate(ChoomRoute.BACKUP_RESTORE.route) },
                            onOpenFolders = { navController.navigate(ChoomRoute.FOLDERS.route) },
                            onOpenHelpInfo = { navController.navigate(ChoomRoute.HELP_INFO.route) }
                        )

                        else -> Unit
                    }
                }
            }

            composable(ChoomRoute.SETTINGS.route) {
                SettingsScreen(
                    state = state,
                    hasAudioPermission = hasAudioPermission,
                    hasUnrestrictedBatteryAccess = hasUnrestrictedBatteryAccess,
                    onSelectTheme = onSelectTheme,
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
                    onRemoveExcludedFolder = onRemoveExcludedFolder,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ChoomRoute.FOLDERS.route) {
                FoldersScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onAddFolderClick = onAddFolderClick,
                    onRemoveFolderSource = onRemoveFolderSource
                )
            }

            composable(ChoomRoute.HELP_INFO.route) {
                HelpInfoScreen(
                    state = state,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ChoomRoute.LYRICS.route) {
                LyricsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSeekToLine = onSeekToLyric,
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
