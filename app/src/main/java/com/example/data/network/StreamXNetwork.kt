package com.example.data.network

import android.content.Context
import com.example.data.model.AccountCheckResult
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchEvent
import com.example.data.model.MatchInfo
import com.example.data.model.MediaItem
import com.example.data.model.SiteCheckResult
import com.example.data.model.StandingRow
import com.example.data.model.StreamXConfig
import com.example.data.model.TapmadEvent
import com.example.data.model.TeamSide
import com.example.data.model.TmdbMovieInfo
import com.example.data.model.XtreamAccountInfo
import com.example.data.model.XtreamEntry
import com.example.data.model.XtreamExtractResult
import com.example.data.model.XtreamStreamItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object StreamXHttp {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "StreamX-Android/${StreamXConfig.VERSION}")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    val probeClient: OkHttpClient by lazy {
        client.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getString(url: String, customClient: OkHttpClient = client): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).get().build()
        customClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }

    suspend fun probeChannelAlive(url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(url).get().build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.code >= 400) return@use false
                val preview = resp.body?.byteStream()?.bufferedReader()?.use { reader ->
                    val buf = CharArray(320)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) else ""
                }.orEmpty()
                if (preview.trimStart().startsWith("#EXTM3U", ignoreCase = true)) return@use true
                if (preview.contains("<html", ignoreCase = true) || preview.contains("<!doctype", ignoreCase = true)) return@use false
                true
            }
        }.getOrDefault(false)
    }

    suspend fun checkWebsite(rawInput: String): SiteCheckResult = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        val url = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) trimmed else "https://$trimmed"
        val host = runCatching { URI(url).host.orEmpty().ifBlank { trimmed } }.getOrDefault(trimmed)
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(url).head().build()
            probeClient.newCall(req).execute().use { resp ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                SiteCheckResult(host, url, resp.code < 400, resp.code, latency)
            }
        } catch (e: Exception) {
            try {
                val req = Request.Builder().url(url).get().build()
                probeClient.newCall(req).execute().use { resp ->
                    val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                    SiteCheckResult(host, url, resp.code < 400, resp.code, latency)
                }
            } catch (e2: Exception) {
                SiteCheckResult(host, url, false, 0, System.currentTimeMillis() - start, e2.message ?: "Unreachable")
            }
        }
    }
}

class PlaylistFileCache(private val context: Context) {
    private val cacheDir: File by lazy { File(context.cacheDir, "playlists").apply { mkdirs() } }

    fun save(key: String, content: String) {
        runCatching {
            File(cacheDir, "$key.cache").writeText(content)
        }
    }

    fun read(key: String): Pair<Long, String>? {
        return runCatching {
            val file = File(cacheDir, "$key.cache")
            if (!file.exists()) return null
            file.lastModified() to file.readText()
        }.getOrNull()
    }

    fun clearAll() {
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }
}

object LogoResolver {
    private val byName = ConcurrentHashMap<String, String>()
    private val byChannel = ConcurrentHashMap<String, String>()

    @Volatile
    var isLoaded: Boolean = false
        private set

    private val aliases = mapOf(
        "star jalsha" to "starjalsha.in",
        "jalsha" to "starjalsha.in",
        "star jalsha movies" to "starjalshamovies.in",
        "zee bangla" to "zeebangla.in",
        "zee bangla cinema" to "zeebanglacinema.in",
        "colors bangla" to "colorsbangla.in",
        "sony aath" to "sonyaath.in",
        "star plus" to "starplus.in",
        "star gold" to "stargold.in",
        "star sports 1" to "starsports1.in",
        "star sports 2" to "starsports2.in",
        "zee tv" to "zeetv.in",
        "zee cinema" to "zeecinema.in",
        "zee news" to "zeenews.in",
        "colors" to "colors.in",
        "sony sab" to "sonysab.in",
        "sony max" to "sonymax.in",
        "sony ten 1" to "sonyten1.in",
        "sony ten 2" to "sonyten2.in",
        "aaj tak" to "aajtak.in",
        "abp ananda" to "abpananda.in",
        "abp news" to "abpnews.in",
        "discovery" to "discoverychannel.in",
        "animal planet" to "animalplanet.in",
        "national geographic" to "nationalgeographic.in",
        "cartoon network" to "cartoonnetwork.in",
        "pogo" to "pogo.in",
        "sony yay" to "sonyyay.in",
    )

    private fun cleanName(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
            .replace(Regex("^\\s*[a-z]{2,3}\\s*[:|]\\s*"), " ")
            .replace(Regex("\\b(fhd|uhd|hd|sd|4k|1080p?|720p?|576p?|480p?|hevc|h265|h264)\\b"), " ")
            .replace(Regex("\\b(server|srv|backup|alt|feed|stream|link|opt(?:ion)?)\\s*\\d*\\b"), " ")
            .replace(Regex("\\b(channel|live|24\\s*7)\\b"), " ")
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    suspend fun loadIfNeeded(cache: PlaylistFileCache) = withContext(Dispatchers.IO) {
        if (isLoaded) return@withContext
        val cachedChannels = cache.read("iptv_channels")
        val cachedLogos = cache.read("iptv_logos")
        val fresh = cachedChannels != null && cachedLogos != null &&
            (System.currentTimeMillis() - cachedChannels.first) < StreamXConfig.LOGO_CACHE_TTL_MS

        val channelsJson = if (fresh) cachedChannels!!.second else runCatching {
            StreamXHttp.getString(StreamXConfig.IPTV_ORG_CHANNELS).also { cache.save("iptv_channels", it) }
        }.getOrElse { cachedChannels?.second ?: "" }

        val logosJson = if (fresh) cachedLogos!!.second else runCatching {
            StreamXHttp.getString(StreamXConfig.IPTV_ORG_LOGOS).also { cache.save("iptv_logos", it) }
        }.getOrElse { cachedLogos?.second ?: "" }

        if (channelsJson.isBlank() || logosJson.isBlank()) return@withContext

        runCatching {
            val chArr = JSONArray(channelsJson)
            for (i in 0 until chArr.length()) {
                val obj = chArr.optJSONObject(i) ?: continue
                val id = obj.optString("id").lowercase(Locale.ROOT)
                if (id.isBlank()) continue
                val nm = cleanName(obj.optString("name"))
                if (nm.isNotBlank()) byName.putIfAbsent(nm, id)
                val alts = obj.optJSONArray("alt_names")
                if (alts != null) {
                    for (j in 0 until alts.length()) {
                        val an = cleanName(alts.optString(j))
                        if (an.isNotBlank()) byName.putIfAbsent(an, id)
                    }
                }
            }
            val scoreMap = HashMap<String, Int>()
            val lgArr = JSONArray(logosJson)
            for (i in 0 until lgArr.length()) {
                val obj = lgArr.optJSONObject(i) ?: continue
                val cid = obj.optString("channel").lowercase(Locale.ROOT)
                var url = obj.optString("url")
                if (cid.isBlank() || url.isBlank()) continue
                if (url.startsWith("//")) url = "https:$url"
                val fmt = obj.optString("format").uppercase(Locale.ROOT)
                // Prefer PNG over SVG for reliable Coil rendering without extra SVG decoder
                val score = when (fmt) {
                    "PNG" -> 3
                    "WEBP" -> 2
                    "JPG", "JPEG" -> 1
                    else -> 0
                }
                if (score == 0) continue
                val prev = scoreMap[cid] ?: -1
                if (score >= prev) {
                    scoreMap[cid] = score
                    byChannel[cid] = url
                }
            }
            isLoaded = true
        }
    }

    fun findLogo(item: MediaItem): String = findLogo(item.tvgId, item.tvgName, item.title)

    fun findLogo(tvgId: String, tvgName: String, title: String): String {
        if (tvgId.contains('.')) {
            val k = tvgId.lowercase(Locale.ROOT)
            byChannel[k]?.let { return it }
            byChannel[k.substringBefore('@')]?.let { return it }
        }
        val candidates = listOf(tvgId, tvgName, title)
            .map { cleanName(it) }
            .filter { it.isNotBlank() }
            .distinct()
        for (name in candidates) {
            aliases[name]?.let { byChannel[it]?.let { url -> return url } }
            byName[name]?.let { id ->
                byChannel[id]?.let { return it }
                byChannel[id.substringBefore('@')]?.let { return it }
            }
            val squashed = name.replace(" ", "")
            for (cc in listOf("in", "bd", "pk", "uk", "us")) {
                byChannel["$squashed.$cc"]?.let { return it }
            }
        }
        return ""
    }
}

object ScoreApiClient {
    private val leagueOrder = listOf(
        "esp.1", "eng.1", "ita.1", "ger.1", "fra.1", "uefa.champions", "uefa.europa", "esp.2", "eng.2",
    )
    private val logoIds = mapOf(
        "esp.1" to 15, "eng.1" to 23, "ita.1" to 12, "ger.1" to 10, "fra.1" to 9,
        "uefa.champions" to 2, "uefa.europa" to 2310, "esp.2" to 16, "eng.2" to 24,
        "por.1" to 14, "ned.1" to 11, "bra.1" to 85, "usa.1" to 19,
    )

    fun leagueLogo(slug: String): String {
        val id = logoIds[slug] ?: return ""
        return "https://a.espncdn.com/i/leaguelogos/soccer/500/$id.png"
    }

    val defaultLeagues: List<LeagueInfo> = listOf(
        LeagueInfo("esp.1", "LaLiga", leagueLogo("esp.1")),
        LeagueInfo("eng.1", "Premier League", leagueLogo("eng.1")),
        LeagueInfo("ita.1", "Serie A", leagueLogo("ita.1")),
        LeagueInfo("ger.1", "Bundesliga", leagueLogo("ger.1")),
        LeagueInfo("fra.1", "Ligue 1", leagueLogo("fra.1")),
        LeagueInfo("uefa.champions", "Champions League", leagueLogo("uefa.champions")),
        LeagueInfo("uefa.europa", "Europa League", leagueLogo("uefa.europa")),
    )

    suspend fun fetchLeagues(): List<LeagueInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = StreamXHttp.getString("${StreamXConfig.SCORE_API}/leagues?kind=club&available=true")
            val arr = JSONObject(raw).optJSONArray("leagues") ?: return@withContext defaultLeagues
            val list = mutableListOf<LeagueInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val slug = obj.optString("slug")
                val name = obj.optString("name")
                if (slug.isBlank() || name.isBlank()) continue
                list.add(LeagueInfo(slug, name, leagueLogo(slug)))
            }
            if (list.isEmpty()) defaultLeagues
            else list.sortedWith(
                compareBy<LeagueInfo> { l -> leagueOrder.indexOf(l.slug).let { if (it < 0) 99 else it } }
                    .thenBy { it.name },
            )
        }.getOrDefault(defaultLeagues)
    }

    suspend fun fetchMatches(league: String, tab: String): List<MatchInfo> = withContext(Dispatchers.IO) {
        val path = when (tab) {
            "fixtures" -> "/$league/fixtures?status=scheduled"
            "results" -> "/$league/fixtures?status=finished"
            else -> "/$league/scoreboard"
        }
        val raw = StreamXHttp.getString("${StreamXConfig.SCORE_API}$path")
        val json = JSONObject(raw)
        val events = json.optJSONArray("events") ?: json.optJSONArray("fixtures") ?: JSONArray()
        val parsed = mutableListOf<MatchInfo>()
        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            parsed.add(parseEvent(ev))
        }
        if (tab == "results") parsed.reversed() else parsed
    }

    suspend fun fetchStandings(league: String): List<StandingRow> = withContext(Dispatchers.IO) {
        val raw = StreamXHttp.getString("${StreamXConfig.SCORE_API}/$league/standings?season=2026")
        val entries = findEntriesArray(JSONObject(raw)) ?: return@withContext emptyList()
        val out = mutableListOf<StandingRow>()
        for (i in 0 until entries.length()) {
            val e = entries.optJSONObject(i) ?: continue
            val team = e.optJSONObject("team") ?: JSONObject()
            val stats = e.optJSONArray("stats") ?: JSONArray()
            fun statVal(vararg keys: String): String {
                for (j in 0 until stats.length()) {
                    val s = stats.optJSONObject(j) ?: continue
                    val nm = s.optString("name")
                    val ab = s.optString("abbreviation")
                    val tp = s.optString("type")
                    if (keys.any { it.equals(nm, true) || it.equals(ab, true) || it.equals(tp, true) }) {
                        val disp = s.optString("displayValue")
                        if (disp.isNotBlank()) return disp
                        return s.optString("value")
                    }
                }
                return ""
            }
            out.add(
                StandingRow(
                    rank = statVal("rank").toIntOrNull() ?: (i + 1),
                    teamName = team.optString("displayName").ifBlank { team.optString("shortDisplayName").ifBlank { team.optString("name", "Team") } },
                    teamLogo = team.optString("logo"),
                    played = statVal("gamesPlayed", "GP"),
                    goalDiff = statVal("pointDifferential", "GD", "goalDifference"),
                    points = statVal("points", "PTS"),
                ),
            )
        }
        out
    }

    private fun findEntriesArray(obj: JSONObject): JSONArray? {
        obj.optJSONArray("entries")?.let { if (it.length() > 0) return it }
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            if (v is JSONObject) findEntriesArray(v)?.let { return it }
            else if (v is JSONArray) {
                for (i in 0 until v.length()) {
                    val item = v.optJSONObject(i) ?: continue
                    findEntriesArray(item)?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseEvent(ev: JSONObject): MatchInfo {
        val comps = ev.optJSONArray("competitions")
        val comp = comps?.optJSONObject(0) ?: JSONObject()
        val cs = comp.optJSONArray("competitors") ?: JSONArray()
        var home = JSONObject()
        var away = JSONObject()
        for (i in 0 until cs.length()) {
            val c = cs.optJSONObject(i) ?: continue
            if (c.optString("homeAway") == "home") home = c
            else if (c.optString("homeAway") == "away") away = c
        }
        if (home.length() == 0 && cs.length() > 0) home = cs.optJSONObject(0) ?: JSONObject()
        if (away.length() == 0 && cs.length() > 1) away = cs.optJSONObject(1) ?: JSONObject()

        val status = comp.optJSONObject("status") ?: JSONObject()
        val stType = status.optJSONObject("type") ?: JSONObject()

        fun side(c: JSONObject): TeamSide {
            val t = c.optJSONObject("team") ?: JSONObject()
            val full = t.optString("displayName")
            val short = t.optString("shortDisplayName").ifBlank { full }
            return TeamSide(
                name = short.ifBlank { "Team" },
                fullName = full.ifBlank { short.ifBlank { "Team" } },
                logo = t.optString("logo"),
                score = c.optString("score"),
                winner = c.optBoolean("winner", false),
                form = c.optString("form"),
            )
        }

        val details = comp.optJSONArray("details") ?: JSONArray()
        val matchEvents = mutableListOf<MatchEvent>()
        for (i in 0 until details.length()) {
            val d = details.optJSONObject(i) ?: continue
            val tObj = d.optJSONObject("type")
            val typeText = tObj?.optString("text").orEmpty()
            val isGoal = d.optBoolean("scoringPlay", false) || typeText.contains("goal", true)
            val isCard = typeText.contains("card", true)
            if (!isGoal && !isCard) continue
            val involved = d.optJSONArray("athletesInvolved")?.optJSONObject(0)?.optString("displayName").orEmpty()
            matchEvents.add(
                MatchEvent(
                    isGoal = isGoal,
                    clock = d.optJSONObject("clock")?.optString("displayValue").orEmpty(),
                    text = listOf(involved, typeText).filter { it.isNotBlank() }.joinToString(" — "),
                ),
            )
        }

        return MatchInfo(
            id = ev.optString("id"),
            date = ev.optString("date").ifBlank { comp.optString("date") },
            state = stType.optString("state"),
            detail = stType.optString("shortDetail").ifBlank { stType.optString("detail") },
            clock = status.optString("displayClock"),
            venue = comp.optJSONObject("venue")?.optString("fullName").orEmpty(),
            home = side(home),
            away = side(away),
            events = matchEvents.take(8),
        )
    }

    suspend fun fetchTapmadEvents(): Pair<String, List<TapmadEvent>> = withContext(Dispatchers.IO) {
        val raw = StreamXHttp.getString(StreamXConfig.EVENTS_JSON)
        val obj = JSONObject(raw)
        val updated = obj.optJSONObject("HeaderInfo")?.optString("LastUpdate").orEmpty()
        val arr = obj.optJSONArray("Matches") ?: return@withContext updated to emptyList()
        val out = mutableListOf<TapmadEvent>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val urls = m.optJSONArray("stream_url")
            val streamUrl = if (urls != null && urls.length() > 0) urls.optString(0) else ""
            out.add(
                TapmadEvent(
                    id = m.optString("EntityId"),
                    title = m.optString("VideoName").ifBlank { "Match" },
                    category = m.optString("CategoryName"),
                    stage = m.optString("StageName"),
                    sportGenre = m.optString("NewSportsGenre"),
                    status = m.optString("Status"),
                    startTime = m.optString("EventStartDate"),
                    thumbnail = m.optString("ThumbnailTV").ifBlank { m.optString("ThumbnailStandard") },
                    streamUrl = streamUrl,
                ),
            )
        }
        updated to out
    }
}

object XtreamApiClient {
    private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun parseEpochDate(raw: String): Pair<Long, String> {
        val sec = raw.toLongOrNull() ?: return 0L to raw
        if (sec <= 0L) return 0L to "Unlimited"
        return sec to dateFormat.format(Date(sec * 1000L))
    }

    suspend fun checkAccount(entry: XtreamEntry): AccountCheckResult = withContext(Dispatchers.IO) {
        try {
            val base = "${entry.server.trimEnd('/')}/player_api.php?username=${enc(entry.username)}&password=${enc(entry.password)}"
            val raw = StreamXHttp.getString(base, StreamXHttp.probeClient)
            val json = JSONObject(raw)
            val u = json.optJSONObject("user_info") ?: return@withContext AccountCheckResult(entry, false, "No account info")
            if (u.optInt("auth", 1) == 0) return@withContext AccountCheckResult(entry, false, "Invalid credentials")
            val account = parseAccount(u, json.optJSONObject("server_info"))
            val reason = when {
                account.isExpired -> "Expired"
                account.status.isNotBlank() -> account.status
                else -> "Active"
            }
            AccountCheckResult(entry, account.isActive, reason, account)
        } catch (e: Exception) {
            AccountCheckResult(entry, false, "No response")
        }
    }

    suspend fun extract(server: String, username: String, password: String, type: String): XtreamExtractResult =
        withContext(Dispatchers.IO) {
            val cleanServer = server.trim().trimEnd('/')
            val base = "$cleanServer/player_api.php?username=${enc(username)}&password=${enc(password)}"

            val (catAction, streamAction) = when (type) {
                "vod" -> "get_vod_categories" to "get_vod_streams"
                "series" -> "get_series_categories" to "get_series"
                else -> "get_live_categories" to "get_live_streams"
            }

            var account: XtreamAccountInfo? = null
            runCatching {
                val infoRaw = StreamXHttp.getString(base)
                val infoJson = JSONObject(infoRaw)
                val u = infoJson.optJSONObject("user_info")
                if (u != null) {
                    if (u.optInt("auth", 1) == 0) {
                        throw IllegalArgumentException("Invalid username or password.")
                    }
                    account = parseAccount(u, infoJson.optJSONObject("server_info"))
                }
            }.onFailure { if (it is IllegalArgumentException) throw it }

            val catMap = HashMap<String, String>()
            val catNames = mutableListOf<String>()
            runCatching {
                val catArr = JSONArray(StreamXHttp.getString("$base&action=$catAction"))
                for (i in 0 until catArr.length()) {
                    val c = catArr.optJSONObject(i) ?: continue
                    val id = c.optString("category_id")
                    val name = c.optString("category_name")
                    if (name.isNotBlank()) {
                        catNames.add(name)
                        if (id.isNotBlank()) catMap[id] = name
                    }
                }
            }

            val streams = mutableListOf<XtreamStreamItem>()
            var warning: String? = null
            runCatching {
                val rawStreams = StreamXHttp.getString("$base&action=$streamAction")
                val arr = JSONArray(rawStreams)
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val sid = s.optString("stream_id").ifBlank { s.optString("series_id").ifBlank { s.optString("num") } }
                    val cid = s.optString("category_id")
                    streams.add(
                        XtreamStreamItem(
                            streamId = sid,
                            name = s.optString("name").ifBlank { s.optString("title", "Unnamed") },
                            iconUrl = s.optString("stream_icon").ifBlank { s.optString("cover") },
                            categoryName = catMap[cid] ?: s.optString("category_name", "StreamX"),
                            year = s.optString("year").ifBlank { s.optString("releaseDate") },
                            rating = s.optString("rating"),
                            containerExtension = s.optString("container_extension"),
                        ),
                    )
                }
            }.onFailure {
                warning = "Account retrieved, but full stream list could not be loaded."
            }

            XtreamExtractResult(
                server = cleanServer,
                username = username,
                password = password,
                type = type,
                account = account,
                categories = catNames,
                streams = streams,
                warning = warning,
            )
        }

    fun buildStreamUrl(server: String, username: String, password: String, type: String, item: XtreamStreamItem): String {
        val base = server.trimEnd('/')
        val u = enc(username)
        val p = enc(password)
        return when (type) {
            "vod" -> "$base/movie/$u/$p/${item.streamId}.${item.containerExtension.ifBlank { "mp4" }}"
            "live" -> "$base/live/$u/$p/${item.streamId}.m3u8"
            else -> ""
        }
    }

    private fun parseAccount(u: JSONObject, s: JSONObject?): XtreamAccountInfo {
        val (expSec, expFormatted) = parseEpochDate(u.optString("exp_date"))
        val (_, createdFormatted) = parseEpochDate(u.optString("created_at"))
        val formatsArr = u.optJSONArray("allowed_output_formats")
        val formats = if (formatsArr != null) {
            buildList { for (i in 0 until formatsArr.length()) add(formatsArr.optString(i)) }.joinToString(", ")
        } else {
            u.optString("allowed_output_formats")
        }
        return XtreamAccountInfo(
            username = u.optString("username"),
            status = u.optString("status"),
            expDate = expFormatted,
            expEpochSec = expSec,
            isTrial = u.optString("is_trial") == "1",
            activeConnections = u.optString("active_cons").toIntOrNull() ?: 0,
            maxConnections = u.optString("max_connections").toIntOrNull() ?: 0,
            createdAt = createdFormatted,
            allowedFormats = formats,
            serverUrl = s?.optString("url").orEmpty(),
            serverPort = s?.optString("port").orEmpty(),
            serverProtocol = s?.optString("server_protocol").orEmpty(),
            timezone = s?.optString("timezone").orEmpty(),
        )
    }
}

object TmdbClient {
    private val cache = ConcurrentHashMap<String, TmdbMovieInfo>()
    private val yearRegex = Regex("\\b(19\\d{2}|20\\d{2})\\b")
    private val noiseRegex = Regex(
        "\\b(1080p|720p|480p|2160p|4k|hdts|webrip|web-dl|bluray|hdrip|dvdrip|x264|x265|hevc|esub|hindi|english|tamil|telugu|malayalam|dual audio|multi)\\b",
        RegexOption.IGNORE_CASE,
    )

    private fun splitQuery(title: String): Pair<String, String> {
        val year = yearRegex.find(title)?.value.orEmpty()
        val name = title
            .replace(Regex("\\((19\\d{2}|20\\d{2})\\)"), " ")
            .replace(yearRegex, " ")
            .replace(Regex("\\[[^]]*]|\\{[^}]*}"), " ")
            .replace(noiseRegex, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return name to year
    }

    suspend fun lookupMovie(title: String, apiKey: String): TmdbMovieInfo? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        val (name, year) = splitQuery(title)
        if (name.isBlank()) return@withContext null
        val key = "$name|$year".lowercase(Locale.ROOT)
        cache[key]?.let { return@withContext it }

        runCatching {
            val encodedName = URLEncoder.encode(name, "UTF-8")
            val encKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
            val yearParam = if (year.isNotBlank()) "&year=$year" else ""
            val sJson = JSONObject(
                StreamXHttp.getString("${StreamXConfig.TMDB_API}/search/movie?api_key=$encKey&query=$encodedName&include_adult=false$yearParam"),
            )
            val first = sJson.optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
            val movieId = first.optInt("id", 0)
            if (movieId == 0) return@withContext null

            val d = JSONObject(
                StreamXHttp.getString("${StreamXConfig.TMDB_API}/movie/$movieId?api_key=$encKey&append_to_response=reviews,credits"),
            )
            val genres = mutableListOf<String>()
            val gArr = d.optJSONArray("genres") ?: JSONArray()
            for (i in 0 until gArr.length()) {
                val gn = gArr.optJSONObject(i)?.optString("name").orEmpty()
                if (gn.isNotBlank()) genres.add(gn)
            }
            val credits = d.optJSONObject("credits") ?: JSONObject()
            val crew = credits.optJSONArray("crew") ?: JSONArray()
            var director = ""
            for (i in 0 until crew.length()) {
                val c = crew.optJSONObject(i) ?: continue
                if (c.optString("job") == "Director") {
                    director = c.optString("name")
                    break
                }
            }
            val castArr = credits.optJSONArray("cast") ?: JSONArray()
            val cast = mutableListOf<String>()
            for (i in 0 until minOf(castArr.length(), 6)) {
                castArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { cast.add(it) }
            }
            val reviews = d.optJSONObject("reviews")?.optJSONArray("results") ?: JSONArray()
            val topRev = reviews.optJSONObject(0)
            val vote = d.optDouble("vote_average", 0.0)

            TmdbMovieInfo(
                id = movieId,
                title = d.optString("title").ifBlank { first.optString("title") },
                tagline = d.optString("tagline"),
                overview = d.optString("overview").ifBlank { first.optString("overview") },
                rating = if (vote > 0.0) Math.round(vote * 10.0) / 10.0 else null,
                votes = d.optInt("vote_count", 0),
                year = d.optString("release_date").ifBlank { first.optString("release_date") }.take(4),
                runtime = d.optInt("runtime", 0),
                genres = genres.take(4),
                director = director,
                cast = cast,
                language = d.optString("original_language").uppercase(Locale.ROOT),
                topReviewAuthor = topRev?.optString("author").orEmpty(),
                topReviewText = topRev?.optString("content").orEmpty().take(500),
                topReviewRating = topRev?.optJSONObject("author_details")?.optString("rating").orEmpty(),
            ).also { cache[key] = it }
        }.getOrNull()
    }
}
