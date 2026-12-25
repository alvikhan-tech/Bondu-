package com.example.data.repository

import android.content.Context
import com.example.data.local.ContinueWatchingEntity
import com.example.data.local.ErrorLogEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.FollowedTeamEntity
import com.example.data.local.HiddenChannelEntity
import com.example.data.local.MakerItemEntity
import com.example.data.local.PrefsManager
import com.example.data.local.StreamXDatabase
import com.example.data.local.UserPlaylistEntity
import com.example.data.local.UserPreferences
import com.example.data.model.LoadStatus
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistState
import com.example.data.model.SeriesState
import com.example.data.model.StreamXConfig
import com.example.data.model.TapmadEvent
import com.example.data.model.XtreamEntry
import com.example.data.network.LogoResolver
import com.example.data.network.PlaylistFileCache
import com.example.data.network.ScoreApiClient
import com.example.data.network.StreamXHttp
import com.example.data.parser.StreamXParsers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class XtreamSourceState(
    val status: LoadStatus = LoadStatus.IDLE,
    val date: String = "",
    val entries: List<XtreamEntry> = emptyList(),
    val error: String? = null,
    val updatedAt: Long = 0L,
)

data class EventsState(
    val lastUpdate: String = "",
    val events: List<TapmadEvent> = emptyList(),
    val isLoading: Boolean = false,
)

class StreamXRepository(
    context: Context,
    private val db: StreamXDatabase,
    val prefs: PrefsManager,
) {
    private val dao = db.dao()
    val cache = PlaylistFileCache(context)

    private var baseMovies: List<MediaItem> = emptyList()
    private var freshMovies: List<MediaItem> = emptyList()
    private var southMovies: List<MediaItem> = emptyList()
    private var userMovies: List<MediaItem> = emptyList()
    private var moviesUpdatedAt: Long = 0L
    private var moviesFromCache: Boolean = false

    private var baseTv: List<MediaItem> = emptyList()
    private var priorityTv: List<MediaItem> = emptyList()
    private var userTv: List<MediaItem> = emptyList()
    private var tvUpdatedAt: Long = 0L

    private var baseSeries: List<MediaItem> = emptyList()
    private var freshSeries: List<MediaItem> = emptyList()
    private var seriesUpdatedAt: Long = 0L
    private var seriesFromCache: Boolean = false

    private val _moviesState = MutableStateFlow(PlaylistState())
    val moviesState: StateFlow<PlaylistState> = _moviesState.asStateFlow()

    private val _tvState = MutableStateFlow(PlaylistState())
    val tvState: StateFlow<PlaylistState> = _tvState.asStateFlow()

    private val _seriesState = MutableStateFlow(SeriesState())
    val seriesState: StateFlow<SeriesState> = _seriesState.asStateFlow()

    private val _xtreamState = MutableStateFlow(XtreamSourceState())
    val xtreamState: StateFlow<XtreamSourceState> = _xtreamState.asStateFlow()

    private val _eventsState = MutableStateFlow(EventsState())
    val eventsState: StateFlow<EventsState> = _eventsState.asStateFlow()

    private val _logosReady = MutableStateFlow(false)
    val logosReady: StateFlow<Boolean> = _logosReady.asStateFlow()

    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val continueWatching: Flow<List<ContinueWatchingEntity>> = dao.observeContinueWatching()
    val userPlaylists: Flow<List<UserPlaylistEntity>> = dao.observeUserPlaylists()
    val hiddenChannelIds: Flow<List<String>> = dao.observeHiddenChannelIds()
    val makerItems: Flow<List<MakerItemEntity>> = dao.observeMakerItems()
    val followedTeams: Flow<List<String>> = dao.observeFollowedTeams()
    val errorLogs: Flow<List<ErrorLogEntity>> = dao.observeErrorLogs()
    val userPrefs: Flow<UserPreferences> = prefs.prefsFlow

    suspend fun loadAllInitial(force: Boolean = false, scope: CoroutineScope) {
        scope.launch { loadMovies(force) }
        scope.launch { loadSouthMovies(force) }
        scope.launch { loadFreshMovies(force) }
        scope.launch { loadTv(force = true) }
        scope.launch { loadPriorityTv() }
        scope.launch { loadSeries(force) }
        scope.launch { loadFreshSeries(force) }
        scope.launch { loadEvents(force) }
        scope.launch { loadLogos() }
        scope.launch { loadUserPlaylists(force) }
    }

    suspend fun loadLogos() {
        LogoResolver.loadIfNeeded(cache)
        _logosReady.value = LogoResolver.isLoaded
    }

    suspend fun loadMovies(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("movies")
        if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
            baseMovies = StreamXParsers.parseM3u(cached.second, MediaKind.MOVIE)
            moviesUpdatedAt = cached.first
            moviesFromCache = true
            publishMovies(LoadStatus.OK, null)
            return@withContext
        }
        if (baseMovies.isEmpty()) _moviesState.update { it.copy(status = LoadStatus.LOADING, error = null) }
        try {
            val text = StreamXHttp.getString(StreamXConfig.MOVIES_M3U)
            baseMovies = StreamXParsers.parseM3u(text, MediaKind.MOVIE)
            moviesUpdatedAt = System.currentTimeMillis()
            moviesFromCache = false
            cache.save("movies", text)
            publishMovies(LoadStatus.OK, null)
        } catch (e: Exception) {
            logError("movies", e.message ?: "Failed to load movies")
            if (cached != null) {
                baseMovies = StreamXParsers.parseM3u(cached.second, MediaKind.MOVIE)
                moviesUpdatedAt = cached.first
                moviesFromCache = true
                publishMovies(LoadStatus.OK, "Showing cached copy (${e.message})")
            } else {
                publishMovies(if (freshMovies.isNotEmpty() || southMovies.isNotEmpty()) LoadStatus.OK else LoadStatus.ERROR, e.message ?: "Could not download movies playlist.")
            }
        }
    }

    suspend fun loadFreshMovies(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("fresh_movies")
        val text = if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
            cached.second
        } else {
            runCatching {
                StreamXHttp.getString(StreamXConfig.UPDATE_MOVIES_M3U).also { cache.save("fresh_movies", it) }
            }.getOrElse { cached?.second ?: return@withContext }
        }
        freshMovies = StreamXParsers.parseM3u(text, MediaKind.MOVIE, idPrefix = "nm", isFresh = true)
        if (moviesUpdatedAt == 0L) moviesUpdatedAt = System.currentTimeMillis()
        publishMovies(LoadStatus.OK, _moviesState.value.error)
    }

    suspend fun loadSouthMovies(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("south_movies")
        val text = if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
            cached.second
        } else {
            runCatching {
                StreamXHttp.getString(StreamXConfig.SOUTH_M3U).also { cache.save("south_movies", it) }
            }.getOrElse { cached?.second ?: return@withContext }
        }
        southMovies = StreamXParsers.parseM3u(text, MediaKind.MOVIE, idPrefix = "sm", foldSouthLanguages = true)
        if (moviesUpdatedAt == 0L) moviesUpdatedAt = System.currentTimeMillis()
        publishMovies(LoadStatus.OK, _moviesState.value.error)
    }

    private fun publishMovies(status: LoadStatus, error: String?) {
        val composed = StreamXParsers.composeMovies(freshMovies, baseMovies, southMovies, userMovies)
        _moviesState.value = PlaylistState(
            status = if (composed.isNotEmpty()) LoadStatus.OK else status,
            items = composed,
            groups = StreamXParsers.buildGroups(composed),
            error = error,
            updatedAt = moviesUpdatedAt,
            fromCache = moviesFromCache,
        )
    }

    suspend fun loadTv(force: Boolean = true) = withContext(Dispatchers.IO) {
        if (baseTv.isEmpty() && priorityTv.isEmpty()) {
            _tvState.update { it.copy(status = LoadStatus.LOADING, error = null) }
        }
        try {
            val text = StreamXHttp.getString(StreamXConfig.TV_M3U)
            baseTv = StreamXParsers.parseM3u(text, MediaKind.TV)
            tvUpdatedAt = System.currentTimeMillis()
            cache.save("tv", text)
            publishTv(LoadStatus.OK, null)
        } catch (e: Exception) {
            logError("tv", e.message ?: "Failed to load Live TV")
            val cached = cache.read("tv")
            if (cached != null) {
                baseTv = StreamXParsers.parseM3u(cached.second, MediaKind.TV)
                tvUpdatedAt = cached.first
                publishTv(LoadStatus.OK, "Showing cached channels")
            } else {
                publishTv(if (priorityTv.isNotEmpty()) LoadStatus.OK else LoadStatus.ERROR, e.message ?: "Could not load Live TV playlist.")
            }
        }
    }

    suspend fun loadPriorityTv() = withContext(Dispatchers.IO) {
        runCatching {
            val text = StreamXHttp.getString(StreamXConfig.TV_PRIORITY_M3U)
            priorityTv = StreamXParsers.parseM3u(text, MediaKind.TV, idPrefix = "pt", isLivePriority = true)
            tvUpdatedAt = System.currentTimeMillis()
            publishTv(LoadStatus.OK, _tvState.value.error)
        }.onFailure {
            logError("tv_priority", it.message ?: "Priority TV unavailable")
        }
    }

    private fun publishTv(status: LoadStatus, error: String?) {
        val composed = StreamXParsers.composeTv(priorityTv, baseTv, userTv, StreamXConfig.PAGE_SIZE_CHANNELS)
        _tvState.value = PlaylistState(
            status = if (composed.isNotEmpty()) LoadStatus.OK else status,
            items = composed,
            groups = StreamXParsers.buildGroups(composed),
            error = error,
            updatedAt = tvUpdatedAt,
            fromCache = false,
        )
    }

    suspend fun loadSeries(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("series")
        if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
            baseSeries = StreamXParsers.parseM3u(cached.second, MediaKind.SERIES)
            seriesUpdatedAt = cached.first
            seriesFromCache = true
            publishSeries(LoadStatus.OK, null)
            return@withContext
        }
        if (baseSeries.isEmpty()) _seriesState.update { it.copy(status = LoadStatus.LOADING, error = null) }
        try {
            val text = StreamXHttp.getString(StreamXConfig.SERIES_M3U)
            baseSeries = StreamXParsers.parseM3u(text, MediaKind.SERIES)
            seriesUpdatedAt = System.currentTimeMillis()
            seriesFromCache = false
            cache.save("series", text)
            publishSeries(LoadStatus.OK, null)
        } catch (e: Exception) {
            logError("series", e.message ?: "Failed to load series")
            if (cached != null) {
                baseSeries = StreamXParsers.parseM3u(cached.second, MediaKind.SERIES)
                seriesUpdatedAt = cached.first
                seriesFromCache = true
                publishSeries(LoadStatus.OK, "Showing cached series")
            } else {
                publishSeries(if (freshSeries.isNotEmpty()) LoadStatus.OK else LoadStatus.ERROR, e.message ?: "Could not load series playlist.")
            }
        }
    }

    suspend fun loadFreshSeries(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("fresh_series")
        val text = if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
            cached.second
        } else {
            runCatching {
                StreamXHttp.getString(StreamXConfig.UPDATE_SERIES_M3U).also { cache.save("fresh_series", it) }
            }.getOrElse { cached?.second ?: return@withContext }
        }
        freshSeries = StreamXParsers.parseM3u(text, MediaKind.SERIES, idPrefix = "ns", isFresh = true)
        if (seriesUpdatedAt == 0L) seriesUpdatedAt = System.currentTimeMillis()
        publishSeries(LoadStatus.OK, _seriesState.value.error)
    }

    private fun publishSeries(status: LoadStatus, error: String?) {
        val seen = HashSet<String>()
        val merged = mutableListOf<MediaItem>()
        for (item in freshSeries + baseSeries) {
            if (seen.add(item.url)) merged.add(item)
        }
        val (enriched, shows) = StreamXParsers.buildSeriesShows(merged)
        _seriesState.value = SeriesState(
            status = if (enriched.isNotEmpty()) LoadStatus.OK else status,
            items = enriched,
            shows = shows,
            error = error,
            updatedAt = seriesUpdatedAt,
            fromCache = seriesFromCache,
        )
    }

    suspend fun loadXtreamSource(force: Boolean = false) = withContext(Dispatchers.IO) {
        val cached = cache.read("xtream_txt")
        if (!force && _xtreamState.value.status == LoadStatus.OK &&
            (System.currentTimeMillis() - _xtreamState.value.updatedAt) < StreamXConfig.XTREAM_CACHE_TTL_MS
        ) {
            return@withContext
        }
        if (!force && cached != null && _xtreamState.value.entries.isEmpty()) {
            val (d, e) = StreamXParsers.parseXtreamTxt(cached.second)
            _xtreamState.value = XtreamSourceState(LoadStatus.OK, d, e, null, cached.first)
        } else {
            _xtreamState.update { it.copy(status = LoadStatus.LOADING, error = null) }
        }
        try {
            val text = StreamXHttp.getString(StreamXConfig.XTREAM_INFO)
            val (date, entries) = StreamXParsers.parseXtreamTxt(text)
            cache.save("xtream_txt", text)
            _xtreamState.value = XtreamSourceState(
                status = if (entries.isNotEmpty()) LoadStatus.OK else LoadStatus.ERROR,
                date = date,
                entries = entries,
                error = if (entries.isEmpty()) "No entries found in Xtream source list." else null,
                updatedAt = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            logError("xtream_source", e.message ?: "Failed to load Xtream source")
            if (cached != null) {
                val (d, entries) = StreamXParsers.parseXtreamTxt(cached.second)
                _xtreamState.value = XtreamSourceState(LoadStatus.OK, d, entries, "Showing cached copy", cached.first)
            } else {
                _xtreamState.value = XtreamSourceState(LoadStatus.ERROR, "", emptyList(), e.message ?: "Could not load Xtream list.")
            }
        }
    }

    suspend fun loadEvents(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!force && _eventsState.value.events.isNotEmpty()) return@withContext
        _eventsState.update { it.copy(isLoading = true) }
        runCatching {
            val (updated, events) = ScoreApiClient.fetchTapmadEvents()
            _eventsState.value = EventsState(updated, events, false)
        }.onFailure {
            _eventsState.update { it.copy(isLoading = false) }
        }
    }

    suspend fun loadUserPlaylists(force: Boolean = false) = withContext(Dispatchers.IO) {
        val lists = dao.observeUserPlaylists().first()
        val loadedTv = mutableListOf<MediaItem>()
        val loadedMovies = mutableListOf<MediaItem>()
        for (entity in lists) {
            if (!entity.enabled) continue
            val cKey = "ul_${entity.id}"
            val cached = cache.read(cKey)
            val text = if (!force && cached != null && (System.currentTimeMillis() - cached.first) < StreamXConfig.PLAYLIST_CACHE_TTL_MS) {
                cached.second
            } else {
                runCatching {
                    StreamXHttp.getString(entity.url).also { cache.save(cKey, it) }
                }.getOrElse {
                    cached?.second ?: run {
                        dao.upsertUserPlaylist(entity.copy(itemCount = 0, lastError = it.message ?: "Failed to download"))
                        continue
                    }
                }
            }
            val kind = if (entity.kind == "movies") MediaKind.MOVIE else MediaKind.TV
            val items = StreamXParsers.parseM3u(text, kind, idPrefix = "${entity.id}_", userListId = entity.id)
                .map { if (it.group == "StreamX") it.copy(group = entity.name) else it }
            dao.upsertUserPlaylist(entity.copy(itemCount = items.size, lastError = ""))
            if (kind == MediaKind.MOVIE) loadedMovies.addAll(items) else loadedTv.addAll(items)
        }
        userMovies = loadedMovies
        userTv = loadedTv
        if (baseMovies.isNotEmpty() || loadedMovies.isNotEmpty()) publishMovies(LoadStatus.OK, _moviesState.value.error)
        if (baseTv.isNotEmpty() || loadedTv.isNotEmpty()) publishTv(LoadStatus.OK, _tvState.value.error)
    }

    suspend fun addUserPlaylist(name: String, url: String, kind: String): Int = withContext(Dispatchers.IO) {
        val id = "u" + StreamXParsers.djb2("$url${System.currentTimeMillis()}")
        val finalName = name.trim().ifBlank { "My Playlist" }
        val entity = UserPlaylistEntity(id = id, name = finalName, url = url.trim(), kind = kind, enabled = true)
        dao.upsertUserPlaylist(entity)
        return@withContext runCatching {
            val text = StreamXHttp.getString(url.trim())
            cache.save("ul_$id", text)
            val mKind = if (kind == "movies") MediaKind.MOVIE else MediaKind.TV
            val parsed = StreamXParsers.parseM3u(text, mKind, idPrefix = "${id}_", userListId = id)
            dao.upsertUserPlaylist(entity.copy(itemCount = parsed.size, lastError = ""))
            loadUserPlaylists(force = false)
            parsed.size
        }.getOrElse { e ->
            dao.upsertUserPlaylist(entity.copy(itemCount = 0, lastError = e.message ?: "Failed to load"))
            0
        }
    }

    suspend fun toggleUserPlaylist(entity: UserPlaylistEntity) {
        dao.upsertUserPlaylist(entity.copy(enabled = !entity.enabled))
        loadUserPlaylists(force = false)
    }

    suspend fun removeUserPlaylist(id: String) {
        dao.deleteUserPlaylist(id)
        loadUserPlaylists(force = false)
    }

    suspend fun toggleFavorite(item: MediaItem): Boolean {
        val existing = dao.observeFavorites().first().any { it.id == item.id }
        return if (existing) {
            dao.deleteFavorite(item.id)
            false
        } else {
            dao.upsertFavorite(
                FavoriteEntity(
                    id = item.id,
                    kind = item.kind.value,
                    title = item.title,
                    url = item.url,
                    logo = item.logo,
                    groupTitle = item.group,
                ),
            )
            true
        }
    }

    suspend fun removeFavorite(id: String) = dao.deleteFavorite(id)
    suspend fun clearFavorites() = dao.clearFavorites()

    suspend fun saveContinueWatching(item: MediaItem, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        if (positionMs.toFloat() / durationMs.toFloat() >= 0.95f) {
            dao.deleteContinueWatching(item.id)
            return
        }
        if (positionMs < 15_000L) return
        dao.upsertContinueWatching(
            ContinueWatchingEntity(
                id = item.id,
                title = item.title,
                url = item.url,
                logo = item.logo,
                groupTitle = item.group,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun removeContinueWatching(id: String) = dao.deleteContinueWatching(id)
    suspend fun clearContinueWatching() = dao.clearContinueWatching()

    suspend fun toggleFollowTeam(name: String): Boolean {
        val current = dao.observeFollowedTeams().first()
        return if (current.any { it.equals(name, ignoreCase = true) }) {
            dao.deleteFollowedTeam(name)
            false
        } else {
            dao.insertFollowedTeam(FollowedTeamEntity(name))
            true
        }
    }

    suspend fun runChannelHealthCheck(
        onProgress: (done: Int, total: Int, hidden: Int) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        val hiddenSet = dao.observeHiddenChannelIds().first().toHashSet()
        val targets = _tvState.value.items.filter { !hiddenSet.contains(it.id) && !it.isPinned }
        if (targets.isEmpty()) return@withContext 0
        val sem = Semaphore(6)
        var done = 0
        var removed = 0
        val lock = Any()
        targets.map { ch ->
            async {
                sem.withPermit {
                    val alive = StreamXHttp.probeChannelAlive(ch.url)
                    if (!alive) {
                        dao.insertHiddenChannel(HiddenChannelEntity(ch.id))
                        synchronized(lock) { removed++ }
                    }
                    val snapDone: Int
                    val snapRemoved: Int
                    synchronized(lock) {
                        done++
                        snapDone = done
                        snapRemoved = removed
                    }
                    onProgress(snapDone, targets.size, snapRemoved)
                }
            }
        }.awaitAll()
        removed
    }

    suspend fun restoreHiddenChannels() = dao.clearHiddenChannels()

    suspend fun saveMakerItem(item: MakerItemEntity) = dao.insertMakerItem(item)
    suspend fun saveMakerItems(items: List<MakerItemEntity>) = dao.insertMakerItems(items)
    suspend fun deleteMakerItem(rowId: Long) = dao.deleteMakerItem(rowId)
    suspend fun clearMakerItems() = dao.clearMakerItems()

    suspend fun logError(scope: String, message: String) {
        runCatching { dao.insertErrorLog(ErrorLogEntity(scope = scope.take(50), message = message.take(280))) }
    }

    suspend fun clearErrorLogs() = dao.clearErrorLogs()

    fun clearPlaylistCache() = cache.clearAll()

    suspend fun resetAllData() {
        dao.clearFavorites()
        dao.clearContinueWatching()
        dao.clearHiddenChannels()
        dao.clearErrorLogs()
        dao.clearMakerItems()
        cache.clearAll()
        prefs.clearAll()
    }
}
