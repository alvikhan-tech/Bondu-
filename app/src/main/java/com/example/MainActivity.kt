package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppDestination
import com.example.data.model.MediaKind
import com.example.ui.StreamXViewModel
import com.example.ui.components.AuroraBackground
import com.example.ui.components.DynamicIslandOverlay
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingGlassNavItem
import com.example.ui.components.MovieDetailSheet
import com.example.ui.components.SeriesDetailSheet
import com.example.ui.components.StreamXLogoMark
import com.example.ui.components.StreamXWordmark
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveScoresScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MakerScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SeriesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.XtreamScreen
import com.example.ui.theme.StreamXTheme

private data class NavTabSpec(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {

    private val viewModel: StreamXViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
            StreamXTheme(themeMode = prefs.themeMode) {
                StreamXApp(
                    viewModel = viewModel,
                    onRequestPip = { enterPipIfActive() },
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.playerSession.value != null) {
            enterPipIfActive()
        }
    }

    private fun enterPipIfActive() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}

@Composable
private fun StreamXApp(
    viewModel: StreamXViewModel,
    onRequestPip: () -> Unit,
) {
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val playerSession by viewModel.playerSession.collectAsStateWithLifecycle()
    val selectedMovie by viewModel.selectedMovie.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeries.collectAsStateWithLifecycle()
    val tmdbState by viewModel.tmdbState.collectAsStateWithLifecycle()
    val toast by viewModel.islandToast.collectAsStateWithLifecycle()

    val moviesState by viewModel.moviesState.collectAsStateWithLifecycle()
    val tvState by viewModel.tvState.collectAsStateWithLifecycle()
    val seriesState by viewModel.seriesState.collectAsStateWithLifecycle()
    val xtreamState by viewModel.xtreamSourceState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val logosReady by viewModel.logosReady.collectAsStateWithLifecycle()

    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val hiddenChannelIds by viewModel.hiddenChannelIds.collectAsStateWithLifecycle()
    val makerItems by viewModel.makerItems.collectAsStateWithLifecycle()
    val followedTeams by viewModel.followedTeams.collectAsStateWithLifecycle()
    val errorLogs by viewModel.errorLogs.collectAsStateWithLifecycle()
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val scoresState by viewModel.scoresState.collectAsStateWithLifecycle()
    val healthState by viewModel.healthState.collectAsStateWithLifecycle()
    val xtreamToolsState by viewModel.xtreamToolsState.collectAsStateWithLifecycle()
    val siteCheckerState by viewModel.siteCheckerState.collectAsStateWithLifecycle()
    val initialMovieCat by viewModel.initialMovieCategory.collectAsStateWithLifecycle()

    val navTabs = remember(prefs.showXtreamInNav) {
        buildList {
            add(NavTabSpec(AppDestination.HOME, "Home", Icons.Outlined.Home, Icons.Rounded.Home, "nav_home"))
            add(NavTabSpec(AppDestination.MOVIES, "Movies", Icons.Outlined.Movie, Icons.Rounded.Movie, "nav_movies"))
            add(NavTabSpec(AppDestination.SERIES, "Series", Icons.Outlined.VideoLibrary, Icons.Rounded.VideoLibrary, "nav_series"))
            add(NavTabSpec(AppDestination.LIVE_TV, "Live TV", Icons.Outlined.LiveTv, Icons.Rounded.LiveTv, "nav_tv"))
            if (prefs.showXtreamInNav) {
                add(NavTabSpec(AppDestination.XTREAM, "Xtream", Icons.Outlined.Key, Icons.Rounded.Key, "nav_xtream"))
            }
        }
    }

    val isTopLevel = navTabs.any { it.destination == destination } || destination == AppDestination.HOME

    // Back handler when not inside VideoPlayerScreen (VideoPlayerScreen handles its own back)
    BackHandler(enabled = playerSession == null && (selectedMovie != null || selectedSeries != null || destination != AppDestination.HOME)) {
        when {
            selectedMovie != null -> viewModel.closeMovieDetail()
            selectedSeries != null -> viewModel.closeSeriesDetail()
            else -> viewModel.navigateBack()
        }
    }

    AuroraBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = com.example.ui.theme.StreamXTheme.colors.navBarBg,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StreamXLogoMark(size = 34.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        navTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = destination == tab.destination,
                                onClick = { viewModel.navigate(tab.destination, resetStack = tab.destination == AppDestination.HOME) },
                                icon = {
                                    Icon(
                                        imageVector = if (destination == tab.destination) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val contentPadding = PaddingValues(top = 68.dp, bottom = if (isExpanded) 16.dp else 12.dp)

                    when (destination) {
                        AppDestination.HOME -> HomeScreen(
                            moviesState = moviesState,
                            tvState = tvState,
                            seriesState = seriesState,
                            eventsState = eventsState,
                            continueWatching = continueWatching,
                            favorites = favorites,
                            favoriteIds = favoriteIds,
                            logosReady = logosReady,
                            contentPadding = contentPadding,
                            onNavigate = { viewModel.navigate(it) },
                            onOpenMovieCategory = { viewModel.navigateToMovieCategory(it) },
                            onMovieClick = { viewModel.openMovieDetail(it) },
                            onPlayMovie = { item, queue -> viewModel.openPlayer(item, queue, isLive = false) },
                            onPlayChannel = { item, queue -> viewModel.openPlayer(item, queue, isLive = true) },
                            onPlayEvent = { viewModel.playEvent(it) },
                            onResumeItem = { viewModel.playResumeItem(it) },
                            onSeriesClick = { viewModel.openSeriesDetail(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onRefreshAll = { viewModel.refreshAll() },
                        )
                        AppDestination.MOVIES -> MoviesScreen(
                            state = moviesState,
                            favoriteIds = favoriteIds,
                            initialCategory = initialMovieCat,
                            onConsumeInitialCategory = { viewModel.consumeInitialMovieCategory() },
                            contentPadding = contentPadding,
                            onMovieClick = { viewModel.openMovieDetail(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onRefresh = { viewModel.refreshMovies() },
                        )
                        AppDestination.SERIES -> SeriesScreen(
                            state = seriesState,
                            contentPadding = contentPadding,
                            onSeriesClick = { viewModel.openSeriesDetail(it) },
                            onRefresh = { viewModel.refreshSeries() },
                        )
                        AppDestination.LIVE_TV -> LiveTvScreen(
                            state = tvState,
                            favoriteIds = favoriteIds,
                            hiddenChannelIds = hiddenChannelIds,
                            prefs = prefs,
                            logosReady = logosReady,
                            contentPadding = contentPadding,
                            onPlayChannel = { item, queue -> viewModel.openPlayer(item, queue, isLive = true) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onToggleListView = { viewModel.setTvListView(it) },
                            onOpenSettings = { viewModel.navigate(AppDestination.SETTINGS) },
                            onRefresh = { viewModel.refreshTv() },
                        )
                        AppDestination.XTREAM -> XtreamScreen(
                            sourceState = xtreamState,
                            toolsState = xtreamToolsState,
                            contentPadding = contentPadding,
                            onRefreshSource = { viewModel.refreshXtream() },
                            onExtract = { s, u, p, t -> viewModel.extractXtream(s, u, p, t) },
                            onClearExtract = { viewModel.clearExtractResult() },
                            onBulkCheck = { viewModel.checkBulkAccounts(it) },
                            onPlayStream = { item, list, isLive -> viewModel.openPlayer(item, list, isLive) },
                            onPlayUrl = { url, title -> viewModel.playDirectUrl(url, title) },
                            onCopy = { l, t -> viewModel.copyToClipboard(l, t) },
                            onShare = { t, b -> viewModel.shareText(t, b) },
                        )
                        AppDestination.SCORES -> LiveScoresScreen(
                            state = scoresState,
                            followedTeams = followedTeams,
                            contentPadding = contentPadding,
                            onSelectLeague = { viewModel.selectLeague(it) },
                            onSelectTab = { viewModel.selectScoreTab(it) },
                            onToggleFollowTeam = { viewModel.toggleFollowTeam(it) },
                            onRefresh = { viewModel.loadScores() },
                        )
                        AppDestination.SEARCH -> SearchScreen(
                            moviesState = moviesState,
                            seriesState = seriesState,
                            tvState = tvState,
                            xtreamState = xtreamState,
                            favoriteIds = favoriteIds,
                            logosReady = logosReady,
                            contentPadding = contentPadding,
                            onMovieClick = { viewModel.openMovieDetail(it) },
                            onSeriesClick = { viewModel.openSeriesDetail(it) },
                            onPlayChannel = { item, queue -> viewModel.openPlayer(item, queue, isLive = true) },
                            onOpenXtreamEntry = { viewModel.resolveXtreamPlayable(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                        )
                        AppDestination.MY_LIST -> MyListScreen(
                            favorites = favorites,
                            continueWatching = continueWatching,
                            logosReady = logosReady,
                            contentPadding = contentPadding,
                            onPlayMovie = { viewModel.openMovieDetail(it) },
                            onPlayChannel = { viewModel.openPlayer(it, tvState.items.ifEmpty { listOf(it) }, isLive = true) },
                            onResumeItem = { viewModel.playResumeItem(it) },
                            onRemoveFavorite = { viewModel.removeFavorite(it) },
                            onClearFavorites = { viewModel.clearFavorites() },
                            onRemoveContinueWatching = { viewModel.removeContinueWatching(it) },
                            onClearContinueWatching = { viewModel.clearContinueWatching() },
                        )
                        AppDestination.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            userPlaylists = userPlaylists,
                            hiddenCount = hiddenChannelIds.size,
                            healthState = healthState,
                            eventsState = eventsState,
                            errorLogs = errorLogs,
                            moviesCount = moviesState.items.size,
                            seriesCount = seriesState.shows.size,
                            tvCount = tvState.items.size,
                            contentPadding = contentPadding,
                            onNavigate = { viewModel.navigate(it) },
                            onRefreshAll = { viewModel.refreshAll() },
                            onRefreshMovies = { viewModel.refreshMovies() },
                            onRefreshSeries = { viewModel.refreshSeries() },
                            onRefreshTv = { viewModel.refreshTv() },
                            onThemeChange = { viewModel.setThemeMode(it) },
                            onAutoplayChange = { viewModel.setAutoplay(it) },
                            onResumeChange = { viewModel.setResumePlayback(it) },
                            onAutoRefreshChange = { viewModel.setAutoRefresh(it) },
                            onLockLandscapeChange = { viewModel.setLockLandscape(it) },
                            onShowXtreamNavChange = { viewModel.setShowXtreamInNav(it) },
                            onSaveTmdbKey = { viewModel.saveTmdbApiKey(it) },
                            onAddPlaylist = { n, u, k -> viewModel.addUserPlaylist(n, u, k) },
                            onTogglePlaylist = { viewModel.toggleUserPlaylist(it) },
                            onRemovePlaylist = { viewModel.removeUserPlaylist(it) },
                            onRunHealthCheck = { viewModel.runHealthCheck() },
                            onRestoreHidden = { viewModel.restoreHiddenChannels() },
                            onPlayEvent = { viewModel.playEvent(it) },
                            onClearCache = { viewModel.clearCache() },
                            onClearErrorLogs = { viewModel.clearErrorLogs() },
                            onResetAll = { viewModel.resetAllData() },
                        )
                        AppDestination.MAKER -> MakerScreen(
                            items = makerItems,
                            contentPadding = contentPadding,
                            onAddItem = { t, u, g, l -> viewModel.addMakerItem(t, u, g, l) },
                            onDeleteItem = { viewModel.deleteMakerItem(it) },
                            onClearAll = { viewModel.clearMakerItems() },
                            onImportText = { viewModel.importMakerText(it) },
                            onImportUrl = { viewModel.importMakerFromUrl(it) },
                            onDeduplicate = { viewModel.deduplicateMakerItems(it) },
                            onBulkGroup = { viewModel.bulkSetMakerGroup(it) },
                            onAutoFillLogos = { viewModel.autoFillMakerLogos() },
                            onPlayItem = { viewModel.openPlayer(it, listOf(it), isLive = true) },
                            onCopy = { l, t -> viewModel.copyToClipboard(l, t) },
                            onShare = { t, b -> viewModel.shareText(t, b) },
                        )
                        AppDestination.TOOLS -> ToolsScreen(
                            siteCheckerState = siteCheckerState,
                            contentPadding = contentPadding,
                            onCheckSites = { viewModel.checkWebsites(it) },
                            onPlayDirectUrl = { u, t -> viewModel.playDirectUrl(u, t) },
                        )
                    }

                    // Top bar overlay
                    StreamXTopBar(
                        destination = destination,
                        showBack = !isTopLevel,
                        onBack = { viewModel.navigateBack() },
                        onScores = { viewModel.navigate(AppDestination.SCORES) },
                        onSearch = { viewModel.navigate(AppDestination.SEARCH) },
                        onSettings = { viewModel.navigate(AppDestination.SETTINGS) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Bottom floating glass bar on compact/medium screens
                    if (!isExpanded && isTopLevel) {
                        FloatingGlassBottomBar(modifier = Modifier.align(Alignment.BottomCenter)) {
                            navTabs.forEach { tab ->
                                FloatingGlassNavItem(
                                    selected = destination == tab.destination,
                                    label = tab.label,
                                    icon = tab.icon,
                                    selectedIcon = tab.selectedIcon,
                                    testTag = tab.testTag,
                                    onClick = { viewModel.navigate(tab.destination, resetStack = tab.destination == AppDestination.HOME) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Movie Detail Modal Sheet
            selectedMovie?.let { movie ->
                MovieDetailSheet(
                    item = movie,
                    isFavorite = favoriteIds.contains(movie.id),
                    hasTmdbKey = prefs.tmdbApiKey.isNotBlank(),
                    tmdbState = tmdbState,
                    onPlay = {
                        viewModel.openPlayer(movie, moviesState.items.ifEmpty { listOf(movie) }, isLive = false)
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(movie) },
                    onShare = { viewModel.shareText(movie.title, "${movie.title}\n${movie.url}") },
                    onOpenSettings = {
                        viewModel.closeMovieDetail()
                        viewModel.navigate(AppDestination.SETTINGS)
                    },
                    onDismiss = { viewModel.closeMovieDetail() },
                )
            }

            // Series Detail Modal Sheet
            selectedSeries?.let { show ->
                SeriesDetailSheet(
                    show = show,
                    onPlayEpisode = { ep, list, season ->
                        viewModel.openPlayer(ep, list, isLive = false, seriesShow = show, season = season)
                    },
                    onDismiss = { viewModel.closeSeriesDetail() },
                )
            }

            // Fullscreen Video Player Overlay
            playerSession?.let { session ->
                VideoPlayerScreen(
                    session = session,
                    allTvChannels = tvState.items,
                    allMovies = moviesState.items,
                    fitMode = prefs.fitMode,
                    lockLandscape = prefs.lockLandscape,
                    autoplay = prefs.autoplay,
                    onFitModeChange = { viewModel.setFitMode(it) },
                    onSwitchQueueItem = { viewModel.switchPlayerItem(it) },
                    onSwitchExternalItem = { item, list, isLive -> viewModel.switchToExternalItem(item, list, isLive) },
                    onNext = { viewModel.playNext() },
                    onPrevious = { viewModel.playPrevious() },
                    onSaveProgress = { item, pos, dur -> viewModel.saveProgress(item, pos, dur) },
                    onRequestPip = onRequestPip,
                    onClose = { viewModel.closePlayer() },
                )
            }

            // Dynamic Island notification pill
            DynamicIslandOverlay(
                toast = toast,
                onDismiss = { viewModel.dismissToast() },
                modifier = Modifier.align(Alignment.TopCenter),
            )

            // Animated Splash Overlay
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut(tween(420)),
                modifier = Modifier.fillMaxSize(),
            ) {
                SplashOverlay()
            }
        }
    }
}

@Composable
private fun StreamXTopBar(
    destination: AppDestination,
    showBack: Boolean,
    onBack: () -> Unit,
    onScores: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("top_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = destination.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else if (destination == AppDestination.HOME) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp),
            ) {
                StreamXLogoMark(size = 30.dp)
                StreamXWordmark()
            }
        } else {
            Text(
                text = destination.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp),
            )
        }

        if (destination != AppDestination.SCORES) {
            IconButton(onClick = onScores, modifier = Modifier.testTag("top_scores_button")) {
                Icon(Icons.Rounded.SportsSoccer, contentDescription = "Live Scores", tint = ext.liveGreen)
            }
        }
        if (destination != AppDestination.SEARCH) {
            IconButton(onClick = onSearch, modifier = Modifier.testTag("top_search_button")) {
                Icon(Icons.Rounded.Search, contentDescription = "Search")
            }
        }
        if (destination != AppDestination.SETTINGS) {
            IconButton(onClick = onSettings, modifier = Modifier.testTag("top_settings_button")) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }
    }
}

@Composable
private fun SplashOverlay() {
    val ext = StreamXTheme.colors
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
        label = "splash_progress",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StreamXLogoMark(size = 76.dp)
            StreamXWordmark()
            Text(
                text = "Movies · Series · Live TV · Scores",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = ext.crimson,
                trackColor = ext.glassBorder,
                modifier = Modifier
                    .width(160.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}
