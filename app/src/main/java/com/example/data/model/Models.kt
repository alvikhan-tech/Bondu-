package com.example.data.model

import androidx.compose.runtime.Immutable

enum class MediaKind(val value: String) {
    MOVIE("movies"),
    TV("tv"),
    SERIES("series"),
    ;

    companion object {
        fun fromValue(v: String): MediaKind = entries.firstOrNull { it.value == v } ?: MOVIE
    }
}

enum class LoadStatus { IDLE, LOADING, OK, ERROR }

enum class FitMode(val id: String, val label: String) {
    FIT("fit", "Fit"),
    FILL("fill", "Fill"),
    STRETCH("stretch", "Stretch"),
    ZOOM("zoom", "Zoom"),
    RATIO_16_9("169", "16:9"),
    RATIO_4_3("43", "4:3"),
    ;

    companion object {
        fun fromId(id: String?): FitMode = entries.firstOrNull { it.id == id } ?: FIT
    }
}

@Immutable
data class MediaItem(
    val id: String,
    val kind: MediaKind,
    val title: String,
    val url: String,
    val logo: String = "",
    val group: String = "StreamX",
    val tvgId: String = "",
    val tvgName: String = "",
    val lang: String = "",
    val isLivePriority: Boolean = false,
    val isPinned: Boolean = false,
    val isFresh: Boolean = false,
    val userListId: String? = null,
    val showTitle: String = "",
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 0,
    val episodeName: String = "",
    val stage: String = "",
)

@Immutable
data class GroupCount(
    val name: String,
    val count: Int,
)

@Immutable
data class SeriesShow(
    val id: String,
    val title: String,
    val logo: String,
    val seasons: Map<Int, List<MediaItem>>,
    val seasonNumbers: List<Int>,
    val episodeCount: Int,
)

@Immutable
data class PlaylistState(
    val status: LoadStatus = LoadStatus.IDLE,
    val items: List<MediaItem> = emptyList(),
    val groups: List<GroupCount> = emptyList(),
    val error: String? = null,
    val updatedAt: Long = 0L,
    val fromCache: Boolean = false,
)

@Immutable
data class SeriesState(
    val status: LoadStatus = LoadStatus.IDLE,
    val items: List<MediaItem> = emptyList(),
    val shows: List<SeriesShow> = emptyList(),
    val error: String? = null,
    val updatedAt: Long = 0L,
    val fromCache: Boolean = false,
)

@Immutable
data class XtreamEntry(
    val id: String,
    val isXtreamPanel: Boolean,
    val label: String,
    val server: String = "",
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val listType: String = "",
    val rawUrl: String = "",
)

@Immutable
data class XtreamAccountInfo(
    val username: String = "",
    val status: String = "",
    val expDate: String = "",
    val expEpochSec: Long = 0L,
    val isTrial: Boolean = false,
    val activeConnections: Int = 0,
    val maxConnections: Int = 0,
    val createdAt: String = "",
    val allowedFormats: String = "",
    val serverUrl: String = "",
    val serverPort: String = "",
    val serverProtocol: String = "",
    val timezone: String = "",
) {
    val isExpired: Boolean get() = expEpochSec > 0L && expEpochSec * 1000L < System.currentTimeMillis()
    val isActive: Boolean
        get() = !isExpired && (status.isBlank() || status.equals("active", ignoreCase = true) || status.equals("trial", ignoreCase = true))
}

@Immutable
data class XtreamStreamItem(
    val streamId: String,
    val name: String,
    val iconUrl: String,
    val categoryName: String,
    val year: String = "",
    val rating: String = "",
    val containerExtension: String = "",
)

@Immutable
data class XtreamExtractResult(
    val server: String,
    val username: String,
    val password: String,
    val type: String,
    val account: XtreamAccountInfo?,
    val categories: List<String>,
    val streams: List<XtreamStreamItem>,
    val warning: String? = null,
)

@Immutable
data class AccountCheckResult(
    val entry: XtreamEntry,
    val ok: Boolean,
    val reason: String,
    val account: XtreamAccountInfo? = null,
)

@Immutable
data class LeagueInfo(
    val slug: String,
    val name: String,
    val logoUrl: String,
)

@Immutable
data class TeamSide(
    val name: String,
    val fullName: String,
    val logo: String,
    val score: String,
    val winner: Boolean,
    val form: String,
)

@Immutable
data class MatchEvent(
    val isGoal: Boolean,
    val clock: String,
    val text: String,
)

@Immutable
data class MatchInfo(
    val id: String,
    val date: String,
    val state: String,
    val detail: String,
    val clock: String,
    val venue: String,
    val home: TeamSide,
    val away: TeamSide,
    val events: List<MatchEvent>,
) {
    val isLive: Boolean get() = state == "in"
    val isFinished: Boolean get() = state == "post"
}

@Immutable
data class StandingRow(
    val rank: Int,
    val teamName: String,
    val teamLogo: String,
    val played: String,
    val goalDiff: String,
    val points: String,
)

@Immutable
data class TapmadEvent(
    val id: String,
    val title: String,
    val category: String,
    val stage: String,
    val sportGenre: String,
    val status: String,
    val startTime: String,
    val thumbnail: String,
    val streamUrl: String,
) {
    val isLive: Boolean get() = status.contains("live", ignoreCase = true)
}

@Immutable
data class TmdbMovieInfo(
    val id: Int,
    val title: String,
    val tagline: String,
    val overview: String,
    val rating: Double?,
    val votes: Int,
    val year: String,
    val runtime: Int,
    val genres: List<String>,
    val director: String,
    val cast: List<String>,
    val language: String,
    val topReviewAuthor: String = "",
    val topReviewText: String = "",
    val topReviewRating: String = "",
)

@Immutable
data class SiteCheckResult(
    val host: String,
    val url: String,
    val reachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val error: String = "",
)

@Immutable
data class PlayerSession(
    val items: List<MediaItem>,
    val currentIndex: Int,
    val isLiveChannel: Boolean,
    val resumePositionMs: Long = 0L,
    val seriesShow: SeriesShow? = null,
    val currentSeason: Int? = null,
) {
    val currentItem: MediaItem? get() = items.getOrNull(currentIndex)
}

enum class AppDestination(val title: String) {
    HOME("StreamX"),
    MOVIES("Movies"),
    SERIES("Series"),
    LIVE_TV("Live TV"),
    XTREAM("Xtream Collector"),
    SCORES("Live Scores"),
    SEARCH("Search"),
    MY_LIST("My List"),
    SETTINGS("Settings"),
    MAKER("M3U Maker"),
    TOOLS("More Tools"),
}

object StreamXConfig {
    const val APP_NAME = "StreamX"
    const val VERSION = "5.2.0"

    const val MOVIES_M3U = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/Metflix_Playlist_1792332597030.m3u"
    const val UPDATE_MOVIES_M3U = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/Update%20Movies.m3u"
    const val SOUTH_M3U = "https://raw.githubusercontent.com/Babuperumana/movies_m3u/refs/heads/main/playlist.m3u"

    const val TV_M3U = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/Newtv.m3u"
    const val TV_PRIORITY_M3U = "https://gist.githubusercontent.com/albatr0ssss/3cff7a26be49b1d352c15f615067e7cd/raw/tapmad_bd.m3u"

    const val SERIES_M3U = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/Seires%20llll.m3u"
    const val UPDATE_SERIES_M3U = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/Update%20Series.m3u"

    const val EVENTS_JSON = "https://gist.githubusercontent.com/albatr0ssss/3cff7a26be49b1d352c15f615067e7cd/raw/tapmad_bd.json"
    const val XTREAM_INFO = "https://raw.githubusercontent.com/MRM3UK/New-try/refs/heads/main/xtreame.txt"

    const val SCORE_API = "https://worldcup26.ir/get/soccer"
    const val SCORE_DEFAULT_LEAGUE = "esp.1"

    const val IPTV_ORG_CHANNELS = "https://iptv-org.github.io/api/channels.json"
    const val IPTV_ORG_LOGOS = "https://iptv-org.github.io/api/logos.json"
    const val TMDB_API = "https://api.themoviedb.org/3"

    const val PLAYLIST_CACHE_TTL_MS = 30L * 60L * 1000L
    const val XTREAM_CACHE_TTL_MS = 15L * 60L * 1000L
    const val LOGO_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    const val PAGE_SIZE_MOVIES = 30
    const val PAGE_SIZE_CHANNELS = 36
}
