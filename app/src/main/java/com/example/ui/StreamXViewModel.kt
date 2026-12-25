package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContinueWatchingEntity
import com.example.data.local.ErrorLogEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.MakerItemEntity
import com.example.data.local.PrefsManager
import com.example.data.local.StreamXDatabase
import com.example.data.local.UserPlaylistEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AccountCheckResult
import com.example.data.model.AppDestination
import com.example.data.model.FitMode
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchInfo
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.PlayerSession
import com.example.data.model.PlaylistState
import com.example.data.model.SeriesShow
import com.example.data.model.SeriesState
import com.example.data.model.SiteCheckResult
import com.example.data.model.StandingRow
import com.example.data.model.StreamXConfig
import com.example.data.model.TapmadEvent
import com.example.data.model.TmdbMovieInfo
import com.example.data.model.XtreamEntry
import com.example.data.model.XtreamExtractResult
import com.example.data.network.LogoResolver
import com.example.data.network.ScoreApiClient
import com.example.data.network.StreamXHttp
import com.example.data.network.TmdbClient
import com.example.data.network.XtreamApiClient
import com.example.data.parser.StreamXParsers
import com.example.data.repository.EventsState
import com.example.data.repository.StreamXRepository
import com.example.data.repository.XtreamSourceState
import com.example.ui.components.IslandKind
import com.example.ui.components.IslandToast
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class ScoresUiState(
    val leagues: List<LeagueInfo> = ScoreApiClient.defaultLeagues,
    val selectedLeague: String = StreamXConfig.SCORE_DEFAULT_LEAGUE,
    val selectedTab: String = "live",
    val isLoading: Boolean = false,
    val error: String? = null,
    val matches: List<MatchInfo> = emptyList(),
    val standings: List<StandingRow> = emptyList(),
    val updatedAt: Long = 0L,
)

data class HealthCheckState(
    val isRunning: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val removedCount: Int = 0,
    val statusText: String = "",
)

data class XtreamToolsState(
    val isExtracting: Boolean = false,
    val extractError: String? = null,
    val extractResult: XtreamExtractResult? = null,
    val isBulkChecking: Boolean = false,
    val bulkDone: Int = 0,
    val bulkTotal: Int = 0,
    val bulkResults: List<AccountCheckResult> = emptyList(),
)

data class SiteCheckerState(
    val isChecking: Boolean = false,
    val results: List<SiteCheckResult> = emptyList(),
)

data class TmdbState(
    val isLoading: Boolean = false,
    val itemId: String = "",
    val info: TmdbMovieInfo? = null,
    val error: String? = null,
)

class StreamXViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StreamXDatabase.getInstance(application)
    val prefsManager = PrefsManager(application)
    val repo = StreamXRepository(application, db, prefsManager)

    val moviesState: StateFlow<PlaylistState> = repo.moviesState
    val tvState: StateFlow<PlaylistState> = repo.tvState
    val seriesState: StateFlow<SeriesState> = repo.seriesState
    val xtreamSourceState: StateFlow<XtreamSourceState> = repo.xtreamState
    val eventsState: StateFlow<EventsState> = repo.eventsState
    val logosReady: StateFlow<Boolean> = repo.logosReady

    val favorites: StateFlow<List<FavoriteEntity>> = repo.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = favorites
        .map { list -> list.mapTo(HashSet()) { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val continueWatching: StateFlow<List<ContinueWatchingEntity>> = repo.continueWatching
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val userPlaylists: StateFlow<List<UserPlaylistEntity>> = repo.userPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenChannelIds: StateFlow<Set<String>> = repo.hiddenChannelIds
        .map { it.toHashSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val makerItems: StateFlow<List<MakerItemEntity>> = repo.makerItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val followedTeams: StateFlow<Set<String>> = repo.followedTeams
        .map { it.toHashSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val errorLogs: StateFlow<List<ErrorLogEntity>> = repo.errorLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val userPrefs: StateFlow<UserPreferences> = repo.userPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val backStack = ArrayDeque<AppDestination>()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _playerSession = MutableStateFlow<PlayerSession?>(null)
    val playerSession: StateFlow<PlayerSession?> = _playerSession.asStateFlow()

    private val _selectedMovie = MutableStateFlow<MediaItem?>(null)
    val selectedMovie: StateFlow<MediaItem?> = _selectedMovie.asStateFlow()

    private val _selectedSeries = MutableStateFlow<SeriesShow?>(null)
    val selectedSeries: StateFlow<SeriesShow?> = _selectedSeries.asStateFlow()

    private val _tmdbState = MutableStateFlow(TmdbState())
    val tmdbState: StateFlow<TmdbState> = _tmdbState.asStateFlow()

    private val _islandToast = MutableStateFlow<IslandToast?>(null)
    val islandToast: StateFlow<IslandToast?> = _islandToast.asStateFlow()
    private var toastJob: Job? = null

    private val _scoresState = MutableStateFlow(ScoresUiState())
    val scoresState: StateFlow<ScoresUiState> = _scoresState.asStateFlow()

    private val _healthState = MutableStateFlow(HealthCheckState())
    val healthState: StateFlow<HealthCheckState> = _healthState.asStateFlow()

    private val _xtreamToolsState = MutableStateFlow(XtreamToolsState())
    val xtreamToolsState: StateFlow<XtreamToolsState> = _xtreamToolsState.asStateFlow()

    private val _siteCheckerState = MutableStateFlow(SiteCheckerState())
    val siteCheckerState: StateFlow<SiteCheckerState> = _siteCheckerState.asStateFlow()

    private val _initialMovieCategory = MutableStateFlow<String?>(null)
    val initialMovieCategory: StateFlow<String?> = _initialMovieCategory.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsManager.prefsFlow.first()
            repo.loadAllInitial(force = prefs.autoRefreshOnLaunch, scope = viewModelScope)
        }
        viewModelScope.launch {
            delay(1500L)
            _showSplash.value = false
        }
    }

    fun showToast(message: String, kind: IslandKind = IslandKind.INFO) {
        toastJob?.cancel()
        val toast = IslandToast(message = message, kind = kind)
        _islandToast.value = toast
        toastJob = viewModelScope.launch {
            delay(2800L)
            if (_islandToast.value?.id == toast.id) {
                _islandToast.value = null
            }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _islandToast.value = null
    }

    fun navigate(destination: AppDestination, resetStack: Boolean = false) {
        if (destination == _currentDestination.value) return
        if (resetStack || destination == AppDestination.HOME) {
            backStack.clear()
        } else {
            if (backStack.size >= 16) backStack.removeFirst()
            backStack.addLast(_currentDestination.value)
        }
        _currentDestination.value = destination
        when (destination) {
            AppDestination.SCORES -> {
                if (_scoresState.value.matches.isEmpty() && !_scoresState.value.isLoading) {
                    loadLeagues()
                    loadScores(_scoresState.value.selectedLeague, _scoresState.value.selectedTab)
                }
            }
            AppDestination.XTREAM, AppDestination.SEARCH -> {
                if (xtreamSourceState.value.entries.isEmpty()) {
                    viewModelScope.launch { repo.loadXtreamSource(force = false) }
                }
            }
            else -> Unit
        }
    }

    fun navigateToMovieCategory(category: String) {
        _initialMovieCategory.value = category
        navigate(AppDestination.MOVIES)
    }

    fun consumeInitialMovieCategory(): String? {
        val cat = _initialMovieCategory.value
        _initialMovieCategory.value = null
        return cat
    }

    fun navigateBack(): Boolean {
        return if (backStack.isNotEmpty()) {
            _currentDestination.value = backStack.removeLast()
            true
        } else if (_currentDestination.value != AppDestination.HOME) {
            _currentDestination.value = AppDestination.HOME
            true
        } else {
            false
        }
    }

    // Detail modals
    fun openMovieDetail(item: MediaItem) {
        _selectedMovie.value = item
        loadTmdbDetails(item)
    }

    fun closeMovieDetail() {
        _selectedMovie.value = null
    }

    fun openSeriesDetail(show: SeriesShow) {
        _selectedSeries.value = show
    }

    fun closeSeriesDetail() {
        _selectedSeries.value = null
    }

    private fun loadTmdbDetails(item: MediaItem) {
        val apiKey = userPrefs.value.tmdbApiKey
        if (apiKey.isBlank()) {
            _tmdbState.value = TmdbState(itemId = item.id)
            return
        }
        _tmdbState.value = TmdbState(isLoading = true, itemId = item.id)
        viewModelScope.launch {
            val info = TmdbClient.lookupMovie(item.title, apiKey)
            if (_tmdbState.value.itemId == item.id) {
                _tmdbState.value = TmdbState(
                    isLoading = false,
                    itemId = item.id,
                    info = info,
                    error = if (info == null) "No matching TMDB title found." else null,
                )
            }
        }
    }

    // Player actions
    fun openPlayer(
        item: MediaItem,
        queue: List<MediaItem> = listOf(item),
        isLive: Boolean = item.kind == MediaKind.TV,
        resumeMs: Long = 0L,
        seriesShow: SeriesShow? = null,
        season: Int? = null,
    ) {
        val safeQueue = if (queue.isEmpty()) listOf(item) else queue
        val idx = safeQueue.indexOfFirst { it.id == item.id && it.url == item.url }.let {
            if (it >= 0) it else safeQueue.indexOfFirst { q -> q.url == item.url }.coerceAtLeast(0)
        }
        val actualResume = if (resumeMs > 0L) {
            resumeMs
        } else if (!isLive && userPrefs.value.resumePlayback) {
            continueWatching.value.firstOrNull { it.id == item.id }?.positionMs ?: 0L
        } else {
            0L
        }
        _selectedMovie.value = null
        _selectedSeries.value = null
        _playerSession.value = PlayerSession(
            items = safeQueue,
            currentIndex = idx,
            isLiveChannel = isLive,
            resumePositionMs = actualResume,
            seriesShow = seriesShow,
            currentSeason = season,
        )
        viewModelScope.launch {
            prefsManager.setNowPlaying(item.id, item.title, item.logo, item.url, item.kind.value)
        }
    }

    fun playEvent(event: TapmadEvent) {
        if (event.streamUrl.isBlank()) {
            showToast("Stream link unavailable for this event", IslandKind.ERROR)
            return
        }
        val item = MediaItem(
            id = "ev_${event.id}",
            kind = MediaKind.TV,
            title = event.title,
            url = event.streamUrl,
            logo = event.thumbnail,
            group = event.sportGenre.ifBlank { "Live Event" },
            isLivePriority = event.isLive,
            stage = event.stage,
        )
        openPlayer(item, listOf(item), isLive = true)
    }

    fun playDirectUrl(url: String, title: String = "Direct Stream") {
        val safe = StreamXParsers.safeHttpUrl(url)
        if (safe.isBlank()) {
            showToast("Enter a valid http:// or https:// stream URL", IslandKind.ERROR)
            return
        }
        val isLive = safe.contains(".m3u8", ignoreCase = true) || safe.contains(".ts", ignoreCase = true)
        val item = MediaItem(
            id = "direct_" + StreamXParsers.djb2(safe),
            kind = if (isLive) MediaKind.TV else MediaKind.MOVIE,
            title = title.ifBlank { "Direct Stream" },
            url = safe,
            group = "Direct Play",
            isLivePriority = isLive,
        )
        openPlayer(item, listOf(item), isLive = isLive)
    }

    fun playResumeItem(entity: ContinueWatchingEntity) {
        val matching = moviesState.value.items.firstOrNull { it.id == entity.id }
            ?: seriesState.value.items.firstOrNull { it.id == entity.id }
            ?: MediaItem(
                id = entity.id,
                kind = MediaKind.MOVIE,
                title = entity.title,
                url = entity.url,
                logo = entity.logo,
                group = entity.groupTitle,
            )
        val queue = if (matching.kind == MediaKind.MOVIE && moviesState.value.items.isNotEmpty()) {
            moviesState.value.items
        } else {
            listOf(matching)
        }
        openPlayer(matching, queue = queue, isLive = false, resumeMs = entity.positionMs)
    }

    fun closePlayer() {
        _playerSession.value = null
    }

    fun switchPlayerItem(index: Int) {
        val current = _playerSession.value ?: return
        if (index !in current.items.indices) return
        val nextItem = current.items[index]
        _playerSession.value = current.copy(
            currentIndex = index,
            resumePositionMs = 0L,
            currentSeason = if (current.seriesShow != null) nextItem.seasonNumber else current.currentSeason,
        )
        viewModelScope.launch {
            prefsManager.setNowPlaying(nextItem.id, nextItem.title, nextItem.logo, nextItem.url, nextItem.kind.value)
        }
    }

    fun switchToExternalItem(item: MediaItem, queue: List<MediaItem>, isLive: Boolean) {
        val idx = queue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _playerSession.value = PlayerSession(
            items = queue,
            currentIndex = idx,
            isLiveChannel = isLive,
            resumePositionMs = 0L,
        )
        viewModelScope.launch {
            prefsManager.setNowPlaying(item.id, item.title, item.logo, item.url, item.kind.value)
        }
    }

    fun playNext(): Boolean {
        val current = _playerSession.value ?: return false
        if (current.items.size <= 1) return false
        val next = (current.currentIndex + 1) % current.items.size
        switchPlayerItem(next)
        return true
    }

    fun playPrevious(): Boolean {
        val current = _playerSession.value ?: return false
        if (current.items.size <= 1) return false
        val prev = if (current.currentIndex - 1 < 0) current.items.lastIndex else current.currentIndex - 1
        switchPlayerItem(prev)
        return true
    }

    fun saveProgress(item: MediaItem, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repo.saveContinueWatching(item, positionMs, durationMs)
        }
    }

    // Favorites & Continue Watching
    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            val added = repo.toggleFavorite(item)
            showToast(
                if (added) "Saved to My List" else "Removed from My List",
                if (added) IslandKind.OK else IslandKind.INFO,
            )
        }
    }

    fun removeFavorite(id: String) {
        viewModelScope.launch { repo.removeFavorite(id) }
    }

    fun clearFavorites() {
        viewModelScope.launch {
            repo.clearFavorites()
            showToast("Favorites cleared", IslandKind.INFO)
        }
    }

    fun removeContinueWatching(id: String) {
        viewModelScope.launch { repo.removeContinueWatching(id) }
    }

    fun clearContinueWatching() {
        viewModelScope.launch {
            repo.clearContinueWatching()
            showToast("Continue watching cleared", IslandKind.INFO)
        }
    }

    // Refresh
    fun refreshAll() {
        showToast("Refreshing all playlists…", IslandKind.INFO)
        viewModelScope.launch {
            repo.loadAllInitial(force = true, scope = viewModelScope)
            repo.loadXtreamSource(force = true)
        }
    }

    fun refreshMovies() {
        showToast("Refreshing movies…", IslandKind.INFO)
        viewModelScope.launch {
            repo.loadMovies(force = true)
            repo.loadFreshMovies(force = true)
            repo.loadSouthMovies(force = true)
        }
    }

    fun refreshTv() {
        showToast("Refreshing live channels…", IslandKind.INFO)
        viewModelScope.launch {
            repo.loadTv(force = true)
            repo.loadPriorityTv()
        }
    }

    fun refreshSeries() {
        showToast("Refreshing series…", IslandKind.INFO)
        viewModelScope.launch {
            repo.loadSeries(force = true)
            repo.loadFreshSeries(force = true)
        }
    }

    fun refreshXtream() {
        viewModelScope.launch {
            repo.loadXtreamSource(force = true)
            showToast("Xtream list refreshed", IslandKind.OK)
        }
    }

    // Live Scores
    fun loadLeagues() {
        viewModelScope.launch {
            val leagues = ScoreApiClient.fetchLeagues()
            _scoresState.update { it.copy(leagues = leagues) }
        }
    }

    fun selectLeague(slug: String) {
        _scoresState.update { it.copy(selectedLeague = slug) }
        loadScores(slug, _scoresState.value.selectedTab)
    }

    fun selectScoreTab(tab: String) {
        _scoresState.update { it.copy(selectedTab = tab) }
        loadScores(_scoresState.value.selectedLeague, tab)
    }

    fun loadScores(league: String = _scoresState.value.selectedLeague, tab: String = _scoresState.value.selectedTab) {
        _scoresState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                if (tab == "table") {
                    val table = ScoreApiClient.fetchStandings(league)
                    _scoresState.update {
                        it.copy(isLoading = false, standings = table, error = null, updatedAt = System.currentTimeMillis())
                    }
                } else {
                    val matches = ScoreApiClient.fetchMatches(league, tab)
                    _scoresState.update {
                        it.copy(isLoading = false, matches = matches, error = null, updatedAt = System.currentTimeMillis())
                    }
                }
            }.onFailure { e ->
                _scoresState.update {
                    it.copy(isLoading = false, error = e.message ?: "Scores unavailable right now.")
                }
            }
        }
    }

    fun toggleFollowTeam(name: String) {
        viewModelScope.launch {
            val followed = repo.toggleFollowTeam(name)
            showToast(
                if (followed) "Following $name" else "Unfollowed $name",
                if (followed) IslandKind.OK else IslandKind.INFO,
            )
        }
    }

    // User Playlists
    fun addUserPlaylist(name: String, url: String, kind: String) {
        val safeUrl = StreamXParsers.safeHttpUrl(url)
        if (safeUrl.isBlank()) {
            showToast("Enter a valid http:// or https:// playlist URL", IslandKind.ERROR)
            return
        }
        viewModelScope.launch {
            showToast("Loading playlist…", IslandKind.INFO)
            val count = repo.addUserPlaylist(name, safeUrl, kind)
            if (count > 0) {
                showToast("Added $count items", IslandKind.OK)
            } else {
                showToast("Could not load items from URL", IslandKind.ERROR)
            }
        }
    }

    fun toggleUserPlaylist(entity: UserPlaylistEntity) {
        viewModelScope.launch { repo.toggleUserPlaylist(entity) }
    }

    fun removeUserPlaylist(id: String) {
        viewModelScope.launch {
            repo.removeUserPlaylist(id)
            showToast("Playlist removed", IslandKind.INFO)
        }
    }

    // Channel Health
    fun runHealthCheck() {
        if (_healthState.value.isRunning) return
        val total = tvState.value.items.count { !hiddenChannelIds.value.contains(it.id) && !it.isPinned }
        if (total == 0) {
            showToast("Load Live TV channels first", IslandKind.INFO)
            return
        }
        _healthState.value = HealthCheckState(isRunning = true, done = 0, total = total, removedCount = 0, statusText = "Checking $total channels…")
        viewModelScope.launch {
            val removed = repo.runChannelHealthCheck { done, all, hidden ->
                _healthState.update {
                    it.copy(
                        isRunning = done < all,
                        done = done,
                        total = all,
                        removedCount = hidden,
                        statusText = "Checked $done/$all · $hidden unreachable",
                    )
                }
            }
            _healthState.update {
                it.copy(
                    isRunning = false,
                    removedCount = removed,
                    statusText = "Done · $removed unreachable channel(s) hidden",
                )
            }
            showToast("Health check done: $removed hidden", IslandKind.OK)
        }
    }

    fun restoreHiddenChannels() {
        viewModelScope.launch {
            repo.restoreHiddenChannels()
            _healthState.update { it.copy(statusText = "All hidden channels restored", removedCount = 0) }
            showToast("Restored hidden channels", IslandKind.OK)
        }
    }

    // Xtream Extractor & Bulk Check
    fun extractXtream(server: String, username: String, password: String, type: String) {
        val cleanServer = StreamXParsers.safeHttpUrl(
            if (server.trim().startsWith("http", ignoreCase = true)) server.trim() else "http://${server.trim()}",
        )
        if (cleanServer.isBlank() || username.isBlank() || password.isBlank()) {
            showToast("Enter server, username, and password", IslandKind.ERROR)
            return
        }
        _xtreamToolsState.update { it.copy(isExtracting = true, extractError = null) }
        viewModelScope.launch {
            runCatching {
                XtreamApiClient.extract(cleanServer, username.trim(), password.trim(), type)
            }.onSuccess { result ->
                _xtreamToolsState.update { it.copy(isExtracting = false, extractResult = result, extractError = null) }
                showToast("Extracted ${result.streams.size} streams", IslandKind.OK)
            }.onFailure { e ->
                _xtreamToolsState.update { it.copy(isExtracting = false, extractError = e.message ?: "Extraction failed") }
                showToast(e.message ?: "Extraction failed", IslandKind.ERROR)
            }
        }
    }

    fun clearExtractResult() {
        _xtreamToolsState.update { it.copy(extractResult = null, extractError = null) }
    }

    fun checkBulkAccounts(rawText: String) {
        val entries = rawText.lines().mapNotNull { StreamXParsers.parseCredLine(it) }
        if (entries.isEmpty()) {
            showToast("No valid Xtream accounts found", IslandKind.ERROR)
            return
        }
        _xtreamToolsState.update {
            it.copy(isBulkChecking = true, bulkDone = 0, bulkTotal = entries.size, bulkResults = emptyList())
        }
        viewModelScope.launch(Dispatchers.IO) {
            val sem = Semaphore(4)
            val results = mutableListOf<AccountCheckResult>()
            val lock = Any()
            var done = 0
            entries.map { entry ->
                async {
                    sem.withPermit {
                        val res = XtreamApiClient.checkAccount(entry)
                        val snap: List<AccountCheckResult>
                        val snapDone: Int
                        synchronized(lock) {
                            results.add(res)
                            done++
                            snap = results.sortedByDescending { it.ok }
                            snapDone = done
                        }
                        _xtreamToolsState.update {
                            it.copy(bulkDone = snapDone, bulkResults = snap)
                        }
                    }
                }
            }.awaitAll()
            _xtreamToolsState.update { it.copy(isBulkChecking = false) }
            showToast("Checked ${entries.size} account(s)", IslandKind.OK)
        }
    }

    fun resolveXtreamPlayable(entry: XtreamEntry) {
        if (!entry.isXtreamPanel) {
            playDirectUrl(entry.rawUrl, entry.label)
            return
        }
        extractXtream(entry.server, entry.username, entry.password, "live")
    }

    // M3U Maker actions
    fun addMakerItem(title: String, url: String, group: String, logo: String, tvgId: String = "") {
        val safeUrl = StreamXParsers.safeHttpUrl(url)
        if (title.isBlank() || safeUrl.isBlank()) {
            showToast("Provide a title and valid stream URL", IslandKind.ERROR)
            return
        }
        viewModelScope.launch {
            repo.saveMakerItem(
                MakerItemEntity(
                    title = title.trim(),
                    url = safeUrl,
                    logo = StreamXParsers.safeHttpUrl(logo),
                    groupTitle = group.trim().ifBlank { "General" },
                    tvgId = tvgId.trim(),
                ),
            )
            showToast("Channel added to M3U Maker", IslandKind.OK)
        }
    }

    fun updateMakerItem(item: MakerItemEntity) {
        viewModelScope.launch {
            repo.saveMakerItem(item)
            showToast("Channel updated", IslandKind.OK)
        }
    }

    fun deleteMakerItem(rowId: Long) {
        viewModelScope.launch { repo.deleteMakerItem(rowId) }
    }

    fun clearMakerItems() {
        viewModelScope.launch {
            repo.clearMakerItems()
            showToast("Maker list cleared", IslandKind.INFO)
        }
    }

    fun importMakerText(text: String) {
        val parsed = StreamXParsers.parseM3u(text, MediaKind.TV)
        if (parsed.isEmpty()) {
            showToast("No valid #EXTINF channels found", IslandKind.ERROR)
            return
        }
        viewModelScope.launch {
            repo.saveMakerItems(
                parsed.map {
                    MakerItemEntity(
                        title = it.title,
                        url = it.url,
                        logo = it.logo,
                        groupTitle = it.group,
                        tvgId = it.tvgId,
                    )
                },
            )
            showToast("Imported ${parsed.size} channels", IslandKind.OK)
        }
    }

    fun importMakerFromUrl(url: String) {
        val safe = StreamXParsers.safeHttpUrl(url)
        if (safe.isBlank()) {
            showToast("Enter a valid M3U URL", IslandKind.ERROR)
            return
        }
        viewModelScope.launch {
            showToast("Downloading M3U…", IslandKind.INFO)
            runCatching {
                StreamXHttp.getString(safe)
            }.onSuccess { text ->
                importMakerText(text)
            }.onFailure { e ->
                showToast(e.message ?: "Download failed", IslandKind.ERROR)
            }
        }
    }

    fun deduplicateMakerItems(byTitle: Boolean) {
        val current = makerItems.value
        if (current.isEmpty()) return
        val seen = HashSet<String>()
        val kept = current.filter { item ->
            val key = if (byTitle) item.title.lowercase().trim() else item.url.lowercase().trim()
            seen.add(key)
        }
        val removed = current.size - kept.size
        if (removed == 0) {
            showToast("No duplicates found", IslandKind.INFO)
            return
        }
        viewModelScope.launch {
            repo.clearMakerItems()
            repo.saveMakerItems(kept.map { it.copy(rowId = 0L) })
            showToast("Removed $removed duplicate(s)", IslandKind.OK)
        }
    }

    fun bulkSetMakerGroup(newGroup: String) {
        val g = newGroup.trim()
        if (g.isBlank()) return
        val current = makerItems.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            repo.clearMakerItems()
            repo.saveMakerItems(current.map { it.copy(rowId = 0L, groupTitle = g) })
            showToast("Updated group for ${current.size} channels", IslandKind.OK)
        }
    }

    fun autoFillMakerLogos() {
        val current = makerItems.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            repo.loadLogos()
            var filled = 0
            val updated = withContext(Dispatchers.Default) {
                current.map { item ->
                    if (item.logo.isNotBlank()) item
                    else {
                        val found = LogoResolver.findLogo(item.tvgId, item.title, item.title)
                        if (found.isNotBlank()) {
                            filled++
                            item.copy(logo = found)
                        } else item
                    }
                }
            }
            if (filled > 0) {
                repo.clearMakerItems()
                repo.saveMakerItems(updated.map { it.copy(rowId = 0L) })
                showToast("Filled $filled logo(s)", IslandKind.OK)
            } else {
                showToast("No additional logos matched", IslandKind.INFO)
            }
        }
    }

    // Website Status Checker
    fun checkWebsites(rawHosts: String) {
        val hosts = rawHosts.split(',', '\n', ' ')
            .map { it.trim() }
            .filter { it.contains('.') }
            .distinct()
            .take(15)
        if (hosts.isEmpty()) {
            showToast("Enter one or more website domains", IslandKind.ERROR)
            return
        }
        _siteCheckerState.value = SiteCheckerState(isChecking = true, results = emptyList())
        viewModelScope.launch {
            val results = hosts.map { host ->
                async(Dispatchers.IO) { StreamXHttp.checkWebsite(host) }
            }.awaitAll()
            _siteCheckerState.value = SiteCheckerState(isChecking = false, results = results)
        }
    }

    // Preferences
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setAutoplay(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setAutoplay(enabled) }
    }

    fun setResumePlayback(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setResumePlayback(enabled) }
    }

    fun setAutoRefresh(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setAutoRefresh(enabled) }
    }

    fun setLockLandscape(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setLockLandscape(enabled) }
    }

    fun setTvListView(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setTvListView(enabled) }
    }

    fun setFitMode(mode: FitMode) {
        viewModelScope.launch { prefsManager.setFitMode(mode) }
    }

    fun setShowXtreamInNav(show: Boolean) {
        viewModelScope.launch { prefsManager.setShowXtreamInNav(show) }
    }

    fun saveTmdbApiKey(key: String) {
        viewModelScope.launch {
            prefsManager.setTmdbApiKey(key)
            showToast(if (key.isBlank()) "TMDB key cleared" else "TMDB key saved", IslandKind.OK)
        }
    }

    fun clearCache() {
        repo.clearPlaylistCache()
        showToast("Playlist cache cleared", IslandKind.OK)
    }

    fun clearErrorLogs() {
        viewModelScope.launch {
            repo.clearErrorLogs()
            showToast("Diagnostics log cleared", IslandKind.INFO)
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repo.resetAllData()
            showToast("All app data reset", IslandKind.INFO)
            repo.loadAllInitial(force = true, scope = viewModelScope)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        showToast("Copied $label", IslandKind.OK)
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(
            Intent.createChooser(intent, "Share via").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
