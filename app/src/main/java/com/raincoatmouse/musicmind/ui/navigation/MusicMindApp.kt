package com.raincoatmouse.musicmind.ui.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.raincoatmouse.musicmind.di.AppContainer
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.StreamingLink
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.feature.album.AlbumDetailScreen
import com.raincoatmouse.musicmind.feature.artist.ArtistDetailScreen
import com.raincoatmouse.musicmind.feature.explore.ExploreScreen
import com.raincoatmouse.musicmind.feature.lists.ListDetailScreen
import com.raincoatmouse.musicmind.feature.lists.ListsScreen
import com.raincoatmouse.musicmind.feature.player.FloatingMiniPlayer
import com.raincoatmouse.musicmind.feature.player.VinylPlayerOverlay
import com.raincoatmouse.musicmind.feature.settings.SettingsScreen
import com.raincoatmouse.musicmind.feature.spotlight.SpotlightScreen
import com.raincoatmouse.musicmind.ui.components.MusicMindSplashOverlay
import com.raincoatmouse.musicmind.ui.components.SaveToListDialog
import com.raincoatmouse.musicmind.ui.components.StreamingLinksDialog
import kotlinx.coroutines.delay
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
fun MusicMindApp(
    appContainer: AppContainer,
    openPlayerEvent: Int = 0,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val todayKey = remember { LocalDate.now().toString() }

    val seedAlbums by appContainer.seedCatalogRepository
        .observeSeedAlbums()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val todaySpotlight by appContainer.spotlightRepository
        .observeTodaySpotlight(todayKey)
        .collectAsStateWithLifecycle(initialValue = null)
    val userLists by appContainer.userListRepository
        .observeLists()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val listAlbumIdsMap by appContainer.userListRepository
        .observeListAlbumIdsMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val preferences by appContainer.preferencesDataStore.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val recentSearches by appContainer.preferencesDataStore.recentSearches
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val playerState by appContainer.localAudioPlayer.state
        .collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var isSpotlightLoading by remember { mutableStateOf(true) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var streamingDialogAlbum by remember { mutableStateOf<Album?>(null) }
    var streamingLinks by remember { mutableStateOf<List<StreamingLink>>(emptyList()) }
    var streamingLoading by remember { mutableStateOf(false) }
    var saveToListAlbumId by remember { mutableStateOf<String?>(null) }
    var viewerAlbum by remember { mutableStateOf<Album?>(null) }

    // In-session Spotlight history stack for smooth Previous / Next browsing
    val spotlightHistory = remember { mutableStateListOf<Album>() }
    var overrideSpotlight by remember { mutableStateOf<Album?>(null) }
    var spotlightDirection by remember { mutableStateOf(1) }
    val displayedSpotlight = overrideSpotlight ?: todaySpotlight

    val audioFilePicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }
                appContainer.localAudioPlayer.loadLocalUris(uris, append = false)
                isPlayerExpanded = true
            }
        }

    val addToQueuePicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }
                appContainer.localAudioPlayer.loadLocalUris(uris, append = true)
                Toast.makeText(
                    context,
                    "Added ${uris.size} ${if (uris.size == 1) "track" else "tracks"} to queue",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

    LaunchedEffect(openPlayerEvent) {
        if (openPlayerEvent > 0) {
            isPlayerExpanded = true
        }
    }

    LaunchedEffect(preferences.vinylCrackleEnabled) {
        appContainer.localAudioPlayer.setCrackleEnabled(preferences.vinylCrackleEnabled)
    }

    LaunchedEffect(Unit) {
        launch {
            delay(1_150L)
            showSplash = false
        }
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

    val openListenFor: (Album) -> Unit = { album ->
        scope.launch {
            val resolved = appContainer.albumRepository.resolveStreamingLinks(album)
            val preferred = preferences.preferredStreamingPlatform
            val direct =
                if (preferred != StreamingPlatform.ASK) {
                    resolved.firstOrNull { it.platform == preferred }
                } else {
                    null
                }
            if (direct != null) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(direct.url))
                runCatching { context.startActivity(intent) }
            } else {
                streamingDialogAlbum = album
                streamingLinks = resolved
                streamingLoading = false
            }
        }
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
                        album = displayedSpotlight,
                        canGoPrevious = spotlightHistory.isNotEmpty(),
                        isLoading = isSpotlightLoading,
                        transitionDirection = spotlightDirection,
                        dynamicTintEnabled = preferences.dynamicArtworkTintEnabled,
                        onListenClick = openListenFor,
                        onPreviousClick = {
                            if (spotlightHistory.isNotEmpty()) {
                                overrideSpotlight = spotlightHistory.removeAt(spotlightHistory.lastIndex)
                            }
                        },
                        onSkipClick = {
                            val current = displayedSpotlight ?: return@SpotlightScreen
                            spotlightHistory.add(current)
                            overrideSpotlight = null
                            scope.launch {
                                appContainer.spotlightRepository.skipCurrentSpotlight(todayKey, current.id)
                            }
                        },
                        onSaveClick = {
                            val current = displayedSpotlight ?: return@SpotlightScreen
                            saveToListAlbumId = current.id
                        },
                        onCoverClick = { album ->
                            viewerAlbum = album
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
                    val savedIds = remember(listAlbumIdsMap) { listAlbumIdsMap.values.flatten().toSet() }
                    ExploreScreen(
                        albums = seedAlbums,
                        recentSearches = recentSearches,
                        savedAlbumIds = savedIds,
                        onSearchSubmitted = { term ->
                            scope.launch {
                                appContainer.preferencesDataStore.addRecentSearch(term)
                            }
                        },
                        onClearRecentSearches = {
                            scope.launch {
                                appContainer.preferencesDataStore.clearRecentSearches()
                            }
                        },
                        onAlbumClick = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                        onArtistClick = { artistName ->
                            navController.navigate(MusicMindRoute.ArtistDetail(artistName))
                        },
                    )
                }

                composable<MusicMindRoute.Lists> {
                    ListsScreen(
                        lists = userLists,
                        listAlbumIdsMap = listAlbumIdsMap,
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
                    val authState by appContainer.firebaseManager.authState.collectAsStateWithLifecycle()
                    val syncState by appContainer.firestoreSyncManager.syncState.collectAsStateWithLifecycle()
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
                        authState = authState,
                        syncState = syncState,
                        onSignInAnonymously = appContainer.firebaseManager::signInAnonymously,
                        onSignInWithEmail = appContainer.firebaseManager::signInWithEmail,
                        onCreateAccountWithEmail = appContainer.firebaseManager::createAccountWithEmail,
                        onSignOut = appContainer.firebaseManager::signOut,
                        onClearAuthError = appContainer.firebaseManager::clearError,
                        onSyncLists = {
                            val uid = authState.userId ?: return@SettingsScreen
                            scope.launch { appContainer.firestoreSyncManager.syncLists(uid) }
                        },
                    )
                }

                composable<MusicMindRoute.AlbumDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<MusicMindRoute.AlbumDetail>()
                    val initialAlbum =
                        remember(route.albumId, displayedSpotlight, seedAlbums) {
                            when {
                                displayedSpotlight?.id == route.albumId -> displayedSpotlight
                                else -> seedAlbums.firstOrNull { it.id == route.albumId }?.toQuickAlbum()
                            }
                        }

                    AlbumDetailScreen(
                        albumId = route.albumId,
                        albumRepository = appContainer.albumRepository,
                        initialAlbum = initialAlbum,
                        onSaveAlbum = { albumId ->
                            saveToListAlbumId = albumId
                        },
                        onListenClick = openListenFor,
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
                        lastFmApi = appContainer.lastFmApi,
                        onAlbumClick = { albumId ->
                            navController.navigate(MusicMindRoute.AlbumDetail(albumId))
                        },
                        onArtistClick = { nextArtist ->
                            navController.navigate(MusicMindRoute.ArtistDetail(nextArtist))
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

                    ListDetailScreen(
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
                        onPlaySomething = { seedAlbum ->
                            openListenFor(seedAlbum.toQuickAlbum())
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }

        // System Back collapses the expanded player instead of exiting the app
        BackHandler(enabled = isPlayerExpanded) {
            isPlayerExpanded = false
        }

        // Expandable full-bleed Solo Vinyl Player overlay
        AnimatedVisibility(
            visible = isPlayerExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            val authState by appContainer.firebaseManager.authState.collectAsStateWithLifecycle()
            val displayName =
                authState.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: if (authState.isAnonymous) {
                        "Guest · ${authState.userId?.take(4)?.uppercase().orEmpty()}"
                    } else {
                        "Listener"
                    }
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
                albumRepository = appContainer.albumRepository,
                catalogAlbums = seedAlbums,
                vinylCafeManager = appContainer.vinylCafeManager,
                currentUserId = authState.userId,
                currentDisplayName = displayName,
                onSkipPreviousTrack = { appContainer.localAudioPlayer.skipPrevious() },
                onSkipNextTrack = { appContainer.localAudioPlayer.skipNext() },
                onPlayQueueIndex = { appContainer.localAudioPlayer.playQueueIndex(it) },
                onToggleShuffle = { appContainer.localAudioPlayer.toggleShuffle() },
                onMoveQueueItem = { from, to -> appContainer.localAudioPlayer.moveQueueItem(from, to) },
                onRemoveQueueItem = { appContainer.localAudioPlayer.removeQueueItem(it) },
                onAddToQueue = { addToQueuePicker.launch(arrayOf("audio/*")) },
            )
        }

        viewerAlbum?.let { target ->
            com.raincoatmouse.musicmind.ui.components.CoverArtViewerDialog(
                albumId = target.id,
                albumTitle = target.title,
                artistName = target.artistName,
                tags = target.genres,
                coverUrl = target.coverUrl,
                onDismiss = { viewerAlbum = null },
            )
        }

        streamingDialogAlbum?.let { dialogAlbum ->
            StreamingLinksDialog(
                albumTitle = dialogAlbum.title,
                links = streamingLinks,
                isLoading = streamingLoading,
                onDismiss = { streamingDialogAlbum = null },
                onRememberPlatform = { platform ->
                    scope.launch {
                        appContainer.preferencesDataStore.setPreferredStreaming(platform)
                    }
                },
            )
        }

        saveToListAlbumId?.let { targetAlbumId ->
            val currentListIds by appContainer.userListRepository
                .observeListIdsContainingAlbum(targetAlbumId)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val initialSet = remember(currentListIds) { currentListIds.toSet() }

            SaveToListDialog(
                lists = userLists,
                initialSelectedIds = initialSet,
                onConfirmSave = { selectedIds, newListName ->
                    scope.launch {
                        val toAdd = selectedIds - initialSet
                        val toRemove = initialSet - selectedIds
                        toAdd.forEach { id ->
                            appContainer.userListRepository.addAlbumToList(id, targetAlbumId)
                        }
                        toRemove.forEach { id ->
                            appContainer.userListRepository.removeAlbumFromList(id, targetAlbumId)
                        }
                        val createdCount =
                            if (!newListName.isNullOrBlank()) {
                                val newId = appContainer.userListRepository.createList(newListName)
                                appContainer.userListRepository.addAlbumToList(newId, targetAlbumId)
                                1
                            } else {
                                0
                            }
                        val totalSaved = selectedIds.size + createdCount
                        val msg =
                            if (totalSaved == 0) {
                                "Removed from lists"
                            } else {
                                "Saved to $totalSaved ${if (totalSaved == 1) "list" else "lists"}"
                            }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { saveToListAlbumId = null },
            )
        }

        // Branded rotating vinyl+M splash overlay
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
            ) {
                MusicMindSplashOverlay()
            }
        }
    }
}

private fun SeedAlbum.toQuickAlbum(): Album =
    Album(
        id = id,
        title = title,
        artistName = artist,
        releaseYear = year,
        coverUrl = coverUrl,
        genres = tags,
        curatorNote = curatorNote,
        story = story,
        listenFor = listenFor,
        bestMoment = bestMoment,
        recordedAt = recordedAt,
        scene = scene,
    )
