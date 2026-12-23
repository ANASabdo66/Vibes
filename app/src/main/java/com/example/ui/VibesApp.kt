package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.VibesCatalog
import com.example.model.VibesDestination
import com.example.ui.screens.PromptBuilderScreen
import com.example.ui.screens.SavedHubScreen
import com.example.ui.screens.VibePresetsScreen
import com.example.ui.screens.WebExploreScreen

private data class NavTab(
    val destination: VibesDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val vibesTabs = listOf(
    NavTab(
        destination = VibesDestination.EXPLORE,
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public,
    ),
    NavTab(
        destination = VibesDestination.BUILDER,
        labelRes = R.string.nav_builder,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
    ),
    NavTab(
        destination = VibesDestination.PRESETS,
        labelRes = R.string.nav_presets,
        selectedIcon = Icons.Filled.MovieFilter,
        unselectedIcon = Icons.Outlined.MovieFilter,
    ),
    NavTab(
        destination = VibesDestination.SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
    ),
)

@Composable
fun VibesApp(
    viewModel: VibesViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: VibesDestination.EXPLORE.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateToTab: (VibesDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openUrlInExplore: (String) -> Unit = { url ->
        viewModel.openUrl(url)
        navigateToTab(VibesDestination.EXPLORE)
    }

    val copyPromptAndOpenExplore: (String) -> Unit = { url ->
        viewModel.emitSnackbar(context.getString(R.string.msg_prompt_copied))
        viewModel.openUrl(url)
        navigateToTab(VibesDestination.EXPLORE)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        vibesTabs.forEach { tab ->
                            val selected = currentRoute == tab.destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.destination.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        vibesTabs.forEach { tab ->
                            val selected = currentRoute == tab.destination.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${tab.destination.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = VibesDestination.EXPLORE.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(VibesDestination.EXPLORE.route) {
                        WebExploreScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onNavigateToBuilder = { navigateToTab(VibesDestination.BUILDER) },
                        )
                    }
                    composable(VibesDestination.BUILDER.route) {
                        PromptBuilderScreen(
                            uiState = uiState,
                            onUpdateDraft = viewModel::updatePromptDraft,
                            onSavePrompt = viewModel::saveCurrentDraftPrompt,
                            onCopyAndOpenVibes = copyPromptAndOpenExplore,
                            onOpenVibesSite = { openUrlInExplore(VibesCatalog.HOME_URL) },
                        )
                    }
                    composable(VibesDestination.PRESETS.route) {
                        VibePresetsScreen(
                            uiState = uiState,
                            onSearchChange = viewModel::updatePresetSearch,
                            onSelectCategory = viewModel::selectPresetCategory,
                            onLoadIntoBuilder = { preset ->
                                viewModel.loadPresetIntoDraft(preset)
                                navigateToTab(VibesDestination.BUILDER)
                            },
                            onSavePreset = viewModel::savePresetPrompt,
                            onCopyAndOpenVibes = copyPromptAndOpenExplore,
                        )
                    }
                    composable(VibesDestination.SAVED.route) {
                        SavedHubScreen(
                            uiState = uiState,
                            onOpenUrl = openUrlInExplore,
                            onCopyPromptAndOpen = copyPromptAndOpenExplore,
                            onRemovePrompt = viewModel::removeSavedPrompt,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onClearHistory = viewModel::clearHistory,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDesktopMode = viewModel::setDesktopMode,
                        )
                    }
                }
            }
        }
    }
}
