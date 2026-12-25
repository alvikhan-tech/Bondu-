package com.example.data.parser

import com.example.data.model.GroupCount
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.SeriesShow
import com.example.data.model.XtreamEntry
import java.net.URI
import java.util.Locale

object StreamXParsers {

    private val junkTextRegex = Regex("^(?:\\s*(?:null|undefined|NaN)\\s*)+$", RegexOption.IGNORE_CASE)
    private val repeatedParenRegex = Regex("(\\([^()]*\\))(?:\\s+\\1)+")
    private val numberedParenRunRegex = Regex("(\\(\\d+\\))(?:\\s+\\(\\d+\\)){4,}")
    private val attrRegex = Regex("([\\w-]+)\\s*=\\s*(?:\"([^\"]*)\"|([^\\s]+))")
    private val dateLineRegex = Regex("^date\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val seasonGroupRegex = Regex("^(.*?)[\\s\\-–—]*season\\s*(\\d+)\\s*$", RegexOption.IGNORE_CASE)
    private val episodeCodeRegex = Regex("\\bS(\\d{1,2})\\s*E(\\d{1,3})\\b", RegexOption.IGNORE_CASE)
    private val southLangs = listOf("telugu", "tamil", "malayalam", "kannada")
    private val pinnedTvPatterns = listOf(
        Regex("star\\s*jalsha", RegexOption.IGNORE_CASE),
        Regex("zee\\s*bangla", RegexOption.IGNORE_CASE),
    )

    fun djb2(input: String): String {
        var hash = 5381L
        for (ch in input) {
            hash = (((hash shl 5) + hash) + ch.code.toLong()) and 0xFFFFFFFFL
        }
        return hash.toString(36)
    }

    fun cleanText(raw: String?): String {
        if (raw == null) return ""
        if (junkTextRegex.matches(raw)) return ""
        return raw.trim()
    }

    fun cleanTitle(raw: String?): String {
        var t = (raw ?: "")
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace(Regex("\\s+"), " ")
            .trim()
        t = repeatedParenRegex.replace(t, "$1")
        t = numberedParenRunRegex.replace(t, "$1")
        if (t.length > 130) t = t.take(127) + "…"
        return t
    }

    fun safeHttpUrl(raw: String?): String {
        val s = (raw ?: "").trim()
        return if (s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)) s else ""
    }

    fun splitExtinf(line: String): Pair<String, String> {
        var inQuotes = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') inQuotes = !inQuotes
            else if (c == ',' && !inQuotes) return line.substring(0, i) to line.substring(i + 1)
        }
        return line to ""
    }

    fun parseAttrs(attrPart: String): Map<String, String> {
        val out = mutableMapOf<String, String>()
        for (match in attrRegex.findAll(attrPart)) {
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val value = if (match.groups[2] != null) match.groupValues[2] else match.groupValues[3]
            out[key] = value
        }
        return out
    }

    fun parseM3u(
        text: String,
        kind: MediaKind,
        idPrefix: String = "",
        isLivePriority: Boolean = false,
        isFresh: Boolean = false,
        userListId: String? = null,
        foldSouthLanguages: Boolean = false,
    ): List<MediaItem> {
        if (text.isBlank()) return emptyList()
        val items = mutableListOf<MediaItem>()
        val lines = text.replace("\r\n", "\n").replace("\r", "\n").split('\n')

        var pendingTitle = ""
        var pendingLogo = ""
        var pendingGroup = "StreamX"
        var pendingTvgId = ""
        var pendingTvgName = ""
        var hasPending = false

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val colon = line.indexOf(':')
                val body = if (colon >= 0) line.substring(colon + 1) else line
                val (attrPart, titlePart) = splitExtinf(body)
                val attrs = parseAttrs(attrPart)
                pendingTitle = cleanTitle(titlePart).ifBlank { cleanTitle(attrs["tvg-name"]) }.ifBlank { "Untitled" }
                pendingLogo = safeHttpUrl(attrs["tvg-logo"])
                pendingGroup = cleanText(attrs["group-title"]).ifBlank { "StreamX" }
                pendingTvgId = attrs["tvg-id"].orEmpty()
                pendingTvgName = attrs["tvg-name"].orEmpty()
                hasPending = true
            } else if (line.startsWith("#")) {
                continue
            } else if (hasPending) {
                val url = safeHttpUrl(line)
                if (url.isNotEmpty()) {
                    var group = pendingGroup
                    var lang = ""
                    if (foldSouthLanguages) {
                        val lower = group.lowercase(Locale.ROOT)
                        val foundLang = southLangs.firstOrNull { lower.contains(it) }
                        if (foundLang != null) {
                            lang = foundLang.replaceFirstChar { it.uppercaseChar() }
                            group = "South Indian"
                        } else if (lower.contains("hindi")) {
                            group = "Hindi"
                        }
                    }
                    val prefix = idPrefix.ifEmpty {
                        when (kind) {
                            MediaKind.MOVIE -> "m"
                            MediaKind.TV -> "t"
                            MediaKind.SERIES -> "s"
                        }
                    }
                    items.add(
                        MediaItem(
                            id = prefix + djb2("$pendingTitle|$url"),
                            kind = kind,
                            title = pendingTitle,
                            url = url,
                            logo = pendingLogo,
                            group = group,
                            tvgId = pendingTvgId,
                            tvgName = pendingTvgName,
                            lang = lang,
                            isLivePriority = isLivePriority,
                            isFresh = isFresh,
                            userListId = userListId,
                        ),
                    )
                }
                hasPending = false
            }
        }
        return items
    }

    fun buildGroups(items: List<MediaItem>): List<GroupCount> {
        val counts = LinkedHashMap<String, Int>()
        for (item in items) {
            val g = item.group.ifBlank { "StreamX" }
            counts[g] = (counts[g] ?: 0) + 1
        }
        return counts.entries
            .map { GroupCount(it.key, it.value) }
            .sortedWith(compareByDescending<GroupCount> { it.count }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    fun composeMovies(
        fresh: List<MediaItem>,
        base: List<MediaItem>,
        south: List<MediaItem>,
        userMovies: List<MediaItem>,
    ): List<MediaItem> {
        val seen = HashSet<String>(fresh.size + base.size + south.size + userMovies.size)
        val out = ArrayList<MediaItem>(fresh.size + base.size + south.size + userMovies.size)
        for (src in listOf(fresh, base, south, userMovies)) {
            for (item in src) {
                if (seen.add(item.url)) out.add(item)
            }
        }
        return out
    }

    fun composeTv(
        priority: List<MediaItem>,
        base: List<MediaItem>,
        userTv: List<MediaItem>,
        pageSize: Int = 36,
    ): List<MediaItem> {
        val seen = HashSet<String>(priority.size + base.size + userTv.size)
        val merged = ArrayList<MediaItem>(priority.size + base.size + userTv.size)
        for (src in listOf(priority, base, userTv)) {
            for (item in src) {
                if (seen.add(item.url)) merged.add(item)
            }
        }
        val pinned = mutableListOf<MediaItem>()
        val rest = mutableListOf<MediaItem>()
        for (item in merged) {
            val rank = pinnedTvPatterns.indexOfFirst { it.containsMatchIn(item.title) }
            if (rank >= 0) pinned.add(item.copy(isPinned = true))
            else rest.add(item)
        }
        if (pinned.isEmpty()) return merged
        pinned.sortBy { ch -> pinnedTvPatterns.indexOfFirst { it.containsMatchIn(ch.title) } }
        val insertAt = (pageSize - pinned.size).coerceIn(0, rest.size)
        return buildList(merged.size) {
            addAll(rest.subList(0, insertAt))
            addAll(pinned)
            addAll(rest.subList(insertAt, rest.size))
        }
    }

    fun buildSeriesShows(items: List<MediaItem>): Pair<List<MediaItem>, List<SeriesShow>> {
        val enriched = ArrayList<MediaItem>(items.size)
        val showMap = LinkedHashMap<String, MutableList<MediaItem>>()
        val showTitles = HashMap<String, String>()
        val showLogos = HashMap<String, String>()

        for (item in items) {
            var showName = item.group
            var season = 1
            val gm = seasonGroupRegex.find(item.group)
            if (gm != null) {
                showName = gm.groupValues[1].trim().trimEnd('-', '–', '—', ' ')
                season = gm.groupValues[2].toIntOrNull() ?: 1
            }
            var episode = 0
            var epName = ""
            val cm = episodeCodeRegex.find(item.title)
            if (cm != null) {
                season = cm.groupValues[1].toIntOrNull() ?: season
                episode = cm.groupValues[2].toIntOrNull() ?: 0
                epName = item.title.substring(cm.range.last + 1).trimStart(' ', '-', '–', '—', ':', '·', '|')
            }
            if (epName.isBlank()) {
                epName = item.title.replace(showName, "").trimStart(' ', '-', '–', '—', ':', '·', '|').ifBlank { item.title }
            }
            if (showName.isBlank()) showName = item.title

            val updated = item.copy(
                showTitle = showName,
                seasonNumber = season,
                episodeNumber = episode,
                episodeName = epName,
            )
            enriched.add(updated)

            val key = showName.lowercase(Locale.ROOT)
            showMap.getOrPut(key) { mutableListOf() }.add(updated)
            showTitles.putIfAbsent(key, showName)
            if (showLogos[key].isNullOrEmpty() && updated.logo.isNotEmpty()) {
                showLogos[key] = updated.logo
            }
        }

        val shows = showMap.entries.map { (key, eps) ->
            val bySeason = eps.groupBy { it.seasonNumber }
                .mapValues { (_, list) -> list.sortedBy { it.episodeNumber } }
            val seasonNums = bySeason.keys.sorted()
            SeriesShow(
                id = "s" + djb2(key),
                title = showTitles[key] ?: key,
                logo = showLogos[key].orEmpty(),
                seasons = bySeason,
                seasonNumbers = seasonNums,
                episodeCount = eps.size,
            )
        }
        return enriched to shows
    }

    fun parseXtreamTxt(text: String): Pair<String, List<XtreamEntry>> {
        if (text.isBlank()) return "" to emptyList()
        var date = ""
        val entries = mutableListOf<XtreamEntry>()
        var lastLabel = ""

        for (rawLine in text.replace("\r\n", "\n").replace("\r", "\n").split('\n')) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val dm = dateLineRegex.find(line)
            if (dm != null) {
                date = dm.groupValues[1].trim()
                continue
            }
            if (line.startsWith("http://", ignoreCase = true) || line.startsWith("https://", ignoreCase = true)) {
                val parsed = parseCredentialUrl(line, lastLabel)
                if (parsed != null) {
                    entries.add(parsed)
                } else {
                    val host = runCatching { URI(line).host.orEmpty() }.getOrDefault("")
                    entries.add(
                        XtreamEntry(
                            id = "m3u_" + djb2(line),
                            isXtreamPanel = false,
                            label = lastLabel.ifBlank { host.ifBlank { "M3U Playlist" } },
                            host = host,
                            rawUrl = line,
                        ),
                    )
                }
                lastLabel = ""
            } else if (!line.startsWith("#")) {
                lastLabel = line
            }
        }
        return date to entries
    }

    private fun parseCredentialUrl(urlStr: String, label: String): XtreamEntry? {
        return runCatching {
            val uri = URI(urlStr)
            val query = uri.rawQuery ?: return null
            val params = query.split('&').mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).lowercase(Locale.ROOT) to java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8")
            }.toMap()
            val user = params["username"] ?: return null
            val pass = params["password"] ?: return null
            if (!uri.path.endsWith("get.php", ignoreCase = true) && !params.containsKey("type")) return null
            val portPart = if (uri.port > 0) ":${uri.port}" else ""
            val server = "${uri.scheme}://${uri.host}$portPart"
            val host = "${uri.host}$portPart"
            XtreamEntry(
                id = "xt_" + djb2("$server|$user"),
                isXtreamPanel = true,
                label = label.ifBlank { host },
                server = server,
                host = host,
                username = user,
                password = pass,
                listType = params["type"].orEmpty(),
                rawUrl = urlStr,
            )
        }.getOrNull()
    }

    fun parseCredLine(raw: String): XtreamEntry? {
        val s = raw.trim().trimStart('-', '•', '*', ' ')
        if (s.isEmpty()) return null
        if (s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)) {
            return parseCredentialUrl(s, "")
        }
        val parts = s.split(Regex("[\\s,|]+")).filter { it.isNotBlank() }
        if (parts.size >= 3) {
            val serverRaw = if (parts[0].startsWith("http", ignoreCase = true)) parts[0] else "http://${parts[0]}"
            return runCatching {
                val uri = URI(serverRaw)
                val portPart = if (uri.port > 0) ":${uri.port}" else ""
                val server = "${uri.scheme}://${uri.host}$portPart"
                val host = "${uri.host}$portPart"
                XtreamEntry(
                    id = "xt_" + djb2("$server|${parts[1]}"),
                    isXtreamPanel = true,
                    label = host,
                    server = server,
                    host = host,
                    username = parts[1],
                    password = parts[2],
                    rawUrl = "$server/get.php?username=${parts[1]}&password=${parts[2]}&type=m3u_plus&output=ts",
                )
            }.getOrNull()
        }
        return null
    }

    fun attrEsc(v: String): String = v.replace("\"", "'").replace(Regex("[\\r\\n]+"), " ").trim()

    fun buildM3uText(items: List<MediaItem>): String {
        val sb = StringBuilder("#EXTM3U\n")
        for (item in items) {
            sb.append("#EXTINF:-1 tvg-id=\"").append(attrEsc(item.tvgId))
                .append("\" tvg-name=\"").append(attrEsc(item.title))
                .append("\" tvg-logo=\"").append(attrEsc(item.logo))
                .append("\" group-title=\"").append(attrEsc(item.group.ifBlank { "General" }))
                .append("\",").append(item.title.trim()).append('\n')
                .append(item.url.trim()).append('\n')
        }
        return sb.toString()
    }

    fun formatFormatTag(url: String): String {
        val path = runCatching { URI(url).path.orEmpty().lowercase(Locale.ROOT) }.getOrDefault(url.lowercase(Locale.ROOT))
        return when {
            path.endsWith(".m3u8") || path.endsWith(".m3u") || path.contains(".m3u8") -> "HLS"
            path.endsWith(".mp4") -> "MP4"
            path.endsWith(".mkv") -> "MKV"
            path.endsWith(".webm") -> "WEBM"
            path.endsWith(".ts") -> "TS"
            else -> "STREAM"
        }
    }

    fun initials(title: String): String {
        val words = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "SX"
        val first = words[0].firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        val second = words.getOrNull(1)?.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        return (first + second).ifBlank { "SX" }
    }

    fun formatClock(ms: Long): String {
        if (ms < 0L) return "LIVE"
        val totalSec = ms / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun formatAgo(timestampMs: Long): String {
        if (timestampMs <= 0L) return "never"
        val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        return when {
            diff < 60_000L -> "just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            else -> "${diff / 86_400_000L}d ago"
        }
    }
}
