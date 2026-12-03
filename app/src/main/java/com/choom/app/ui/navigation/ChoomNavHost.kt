package com.choom.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.choom.app.ui.screens.LibraryPlaceholderScreen
import com.choom.app.ui.screens.NowPlayingPlaceholderScreen
import com.choom.app.ui.screens.OnboardingGateScreen
import com.choom.app.ui.screens.SourcesSettingsPlaceholderScreen

enum class ChoomRoute(val route: String, val label: String) {
    ONBOARDING("onboarding", "Welcome"),
    LIBRARY("library", "Library"),
    NOW_PLAYING("now_playing", "Now Playing"),
    SOURCES("sources", "Sources")
}

@Composable
fun ChoomNavHost(
    startOnOnboarding: Boolean = true,
    hasAudioPermission: Boolean = false,
    onRequestAudioPermission: () -> Unit = {},
    onAddFolderClick: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val startDestination = if (startOnOnboarding) {
        ChoomRoute.ONBOARDING.route
    } else {
        ChoomRoute.LIBRARY.route
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomBarRoutes = listOf(
        ChoomRoute.LIBRARY,
        ChoomRoute.NOW_PLAYING,
        ChoomRoute.SOURCES
    )

    Scaffold(
        bottomBar = {
            if (currentRoute != ChoomRoute.ONBOARDING.route) {
                NavigationBar {
                    bottomBarRoutes.forEach { destination ->
                        val icon = when (destination) {
                            ChoomRoute.LIBRARY -> Icons.Filled.LibraryMusic
                            ChoomRoute.NOW_PLAYING -> Icons.Filled.PlayCircle
                            ChoomRoute.SOURCES -> Icons.Filled.Settings
                            ChoomRoute.ONBOARDING -> Icons.Filled.LibraryMusic
                        }
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(ChoomRoute.LIBRARY.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ChoomRoute.ONBOARDING.route) {
                OnboardingGateScreen(
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onAddFolderClick = onAddFolderClick,
                    onContinueToLibrary = {
                        navController.navigate(ChoomRoute.LIBRARY.route) {
                            popUpTo(ChoomRoute.ONBOARDING.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(ChoomRoute.LIBRARY.route) {
                LibraryPlaceholderScreen()
            }
            composable(ChoomRoute.NOW_PLAYING.route) {
                NowPlayingPlaceholderScreen()
            }
            composable(ChoomRoute.SOURCES.route) {
                SourcesSettingsPlaceholderScreen(onAddFolderClick = onAddFolderClick)
            }
        }
    }
}
