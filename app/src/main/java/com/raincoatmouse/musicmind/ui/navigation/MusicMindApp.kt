package com.raincoatmouse.musicmind.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.raincoatmouse.musicmind.di.AppContainer
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.feature.album.AlbumDetailScreen
import com.raincoatmouse.musicmind.feature.artist.ArtistDetailScreen
import com.raincoatmouse.musicmind.feature.explore.ExploreScreen
import com.raincoatmouse.musicmind.feature.lists.ListsScreen
import com.raincoatmouse.musicmind.feature.player.FloatingMiniPlayer
import com.raincoatmouse.musicmind.feature.player.VinylPlayerOverlay
import com.raincoatmouse.musicmind.feature.settings.SettingsScreen
import com.raincoatmouse.musicmind.feature.spotlight.SpotlightScreen
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class TopLevelTab(
    val label: String,
    val icon: ImageVector,
    val route: MusicMindRoute,
)

private val topLevelTabs =
    listOf(
        TopLevelTab("Spotlight", Icons.Rounded.Album, MusicMindRoute.Spotlight),
        TopLevelTab("Explore", Icons.Rounded.Search, MusicMindRoute.Explore),
        TopLevelTab("Lists", Icons.Rounded.Bookmarks, MusicMindRoute.Lists),
        TopLevelTab("Settings", Icons.Rounded.Settings, MusicMindRoute.Settings),
    )

@Composable
fun MusicMindApp(appContainer: AppContainer) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val todayKey = remember { LocalDate.now().toString() }

    val seedAlbums by appContainer.seedCatalogRepository.observeSeedAlbums()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val todaySpotlight by appContainer.spotlightRepository.observeTodaySpotlight(todayKey)
        .collectAsStateWithLifecycle(initialValue = null)
    val userLists by appContainer.userListRepository.observeLists()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val preferences by appContainer.preferencesDataStore.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val playerState by appContainer.localAudioPlayer.state
        .collectAsStateWithLifecycle()

    var isSpotlightLoading by remember { mutableStateOf(true) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var streamingDialogAlbum by remember { mutableStateOf<com.raincoatmouse.musicmind.domain.model.Album?>(null) }
    var streamingLinks by remember { mutableStateOf<List<com.raincoatmouse.musicmind.domain.model.StreamingLink>>(emptyList()) }
    var streamingLoading by remember { mutableStateOf(false) }
    var saveToListAlbumId by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val audioFilePicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                appContainer.localAudioPlayer.loadLocalUri(uri)
                isPlayerExpanded = true
            }
        }

    LaunchedEffect(Unit) {
        appContainer.userListRepository.ensureDefaultSavedList()
        appContainer.seedCatalogRepository.refreshCatalog()
        appContainer.spotlightRepository.ensureDailySpotlight(todayKey)
        isSpotlightLoading = false
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar =
        topLevelTabs.any { tab ->
            currentDestination?.hasRoute(tab.route::class) == true
        }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomBar) {
                    Column {
                        FloatingMiniPlayer(
                            state = playerState,
                            onExpand = { isPlayerExpanded = true },
                            onTogglePlayPause = { appContainer.localAudioPlayer.togglePlayPause() },
                            onPickFile = { audioFilePicker.launch(arrayOf("audio/*")) },
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo<MusicMindRoute.Spotlight> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors =
                                        NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = MusicMindRoute.Spotlight,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable<MusicMindRoute.Spotlight> {
                    SpotlightScreen(
                        album = todaySpotlight,
                        rotationAlbums = seedAlbums,
                        isLoading = isSpotlightLoading,
                        onListenClick = { album ->
                            scope.launch {
                                val resolved = appContainer.albumRepository.resolveStreamingLinks(album)
                                val preferred = preferences.preferredStreamingPlatform
                                val direct =
                                    if (preferred != com.raincoatmouse.musicmind.domain.model.StreamingPlatform.ASK) {
                                        resolved.firstOrNull { it.platform == preferred }
                                    } else {
                                        null
                                    }
                                if (direct != null) {
                                    val intent =
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse(direct.url),
                                        )
                                    runCatching { context.startActivity(intent) }
                                } else {
                                    streamingDialogAlbum = album
                                    streamingLinks = resolved
                                    streamingLoading = false
                                }
                            }
                        },
                        onSkipClick = {
                            val current = todaySpotlight ?: return@SpotlightScreen
                            scope.launch {
                                appContainer.spotlightRepository.skipCurrentSpotlight(todayKey, current.id)
                            }
                        },
                        onSaveClick = {
                            val current = todaySpotlight ?: return@SpotlightScreen
                            saveToListAlbumId = current.id
                        },
                        onOpenAlbum = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                        onOpenArtist = { artistName ->
                            navController.navigate(MusicMindRoute.ArtistDetail(artistName))
                        },
                    )
                }

                composable<MusicMindRoute.Explore> {
                    ExploreScreen(
                        albums = seedAlbums,
                        onAlbumClick = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                    )
                }

                composable<MusicMindRoute.Lists> {
                    ListsScreen(
                        lists = userLists,
                        catalogAlbums = seedAlbums,
                        onListClick = { listId ->
                            navController.navigate(MusicMindRoute.ListDetail(listId))
                        },
                        onCreateList = { name ->
                            scope.launch {
                                appContainer.userListRepository.createList(name)
                            }
                        },
                        onBuildCrate = { name, albums ->
                            scope.launch {
                                val listId =
                                    appContainer.userListRepository.createList(
                                        name = name,
                                        description = "Built from your picks",
                                    )
                                albums.forEach { album ->
                                    appContainer.userListRepository.addAlbumToList(listId, album.id)
                                }
                                navController.navigate(MusicMindRoute.ListDetail(listId))
                            }
                        },
                    )
                }

                composable<MusicMindRoute.Settings> {
                    SettingsScreen(
                        preferences = preferences,
                        onThemeModeChange = { mode ->
                            scope.launch { appContainer.preferencesDataStore.setThemeMode(mode) }
                        },
                        onPreferredStreamingChange = { platform ->
                            scope.launch { appContainer.preferencesDataStore.setPreferredStreaming(platform) }
                        },
                        onDynamicTintChange = { enabled ->
                            scope.launch { appContainer.preferencesDataStore.setDynamicArtworkTint(enabled) }
                        },
                        onVinylCrackleChange = { enabled ->
                            scope.launch { appContainer.preferencesDataStore.setVinylCrackle(enabled) }
                        },
                    )
                }

                composable<MusicMindRoute.AlbumDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<MusicMindRoute.AlbumDetail>()
                    AlbumDetailScreen(
                        albumId = route.albumId,
                        albumRepository = appContainer.albumRepository,
                        onSaveAlbum = { albumId ->
                            saveToListAlbumId = albumId
                        },
                        onOpenArtist = { artistName ->
                            navController.navigate(MusicMindRoute.ArtistDetail(artistName))
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<MusicMindRoute.ArtistDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<MusicMindRoute.ArtistDetail>()
                    ArtistDetailScreen(
                        artistName = route.artistName,
                        catalogAlbums = seedAlbums,
                        onAlbumClick = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<MusicMindRoute.ListDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<MusicMindRoute.ListDetail>()
                    val list = userLists.firstOrNull { it.id == route.listId }
                    val albumIds by appContainer.userListRepository
                        .observeAlbumIdsInList(route.listId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())

                    com.raincoatmouse.musicmind.feature.lists.ListDetailScreen(
                        userList = list,
                        albumIds = albumIds,
                        catalogAlbums = seedAlbums,
                        onAlbumClick = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                        onRemoveAlbum = { albumId ->
                            scope.launch {
                                appContainer.userListRepository.removeAlbumFromList(route.listId, albumId)
                            }
                        },
                        onRenameList = { newName ->
                            scope.launch {
                                appContainer.userListRepository.renameList(route.listId, newName)
                            }
                        },
                        onDeleteList = {
                            scope.launch {
                                appContainer.userListRepository.deleteList(route.listId)
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }

        // Expandable full-bleed Solo Vinyl Player overlay
        AnimatedVisibility(
            visible = isPlayerExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            VinylPlayerOverlay(
                state = playerState,
                crackleEnabled = preferences.vinylCrackleEnabled,
                atmosphericBlurEnabled = preferences.dynamicArtworkTintEnabled,
                onTogglePlayPause = { appContainer.localAudioPlayer.togglePlayPause() },
                onSeekTo = { appContainer.localAudioPlayer.seekTo(it) },
                onSkipRelative = { appContainer.localAudioPlayer.skipRelative(it) },
                onPickFile = { audioFilePicker.launch(arrayOf("audio/*")) },
                onToggleCrackle = { enabled ->
                    scope.launch { appContainer.preferencesDataStore.setVinylCrackle(enabled) }
                },
                onClose = { isPlayerExpanded = false },
            )
        }

        streamingDialogAlbum?.let { dialogAlbum ->
            com.raincoatmouse.musicmind.ui.components.StreamingLinksDialog(
                albumTitle = dialogAlbum.title,
                links = streamingLinks,
                isLoading = streamingLoading,
                onDismiss = { streamingDialogAlbum = null },
            )
        }

        saveToListAlbumId?.let { targetAlbumId ->
            com.raincoatmouse.musicmind.ui.components.SaveToListDialog(
                lists = userLists,
                onSelectList = { listId ->
                    scope.launch {
                        appContainer.userListRepository.addAlbumToList(listId, targetAlbumId)
                    }
                },
                onCreateListAndSave = { newName ->
                    scope.launch {
                        val listId = appContainer.userListRepository.createList(newName)
                        appContainer.userListRepository.addAlbumToList(listId, targetAlbumId)
                    }
                },
                onDismiss = { saveToListAlbumId = null },
            )
        }
    }
}
