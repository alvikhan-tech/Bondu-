package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ErrorLogEntity
import com.example.data.local.UserPlaylistEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppDestination
import com.example.data.model.StreamXConfig
import com.example.data.model.TapmadEvent
import com.example.data.parser.StreamXParsers
import com.example.data.repository.EventsState
import com.example.ui.HealthCheckState
import com.example.ui.components.GlassSurface
import com.example.ui.components.StreamXBadge
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.StreamXTheme

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    userPlaylists: List<UserPlaylistEntity>,
    hiddenCount: Int,
    healthState: HealthCheckState,
    eventsState: EventsState,
    errorLogs: List<ErrorLogEntity>,
    moviesCount: Int,
    seriesCount: Int,
    tvCount: Int,
    contentPadding: PaddingValues,
    onNavigate: (AppDestination) -> Unit,
    onRefreshAll: () -> Unit,
    onRefreshMovies: () -> Unit,
    onRefreshSeries: () -> Unit,
    onRefreshTv: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onAutoplayChange: (Boolean) -> Unit,
    onResumeChange: (Boolean) -> Unit,
    onAutoRefreshChange: (Boolean) -> Unit,
    onLockLandscapeChange: (Boolean) -> Unit,
    onShowXtreamNavChange: (Boolean) -> Unit,
    onSaveTmdbKey: (String) -> Unit,
    onAddPlaylist: (String, String, String) -> Unit,
    onTogglePlaylist: (UserPlaylistEntity) -> Unit,
    onRemovePlaylist: (String) -> Unit,
    onRunHealthCheck: () -> Unit,
    onRestoreHidden: () -> Unit,
    onPlayEvent: (TapmadEvent) -> Unit,
    onClearCache: () -> Unit,
    onClearErrorLogs: () -> Unit,
    onResetAll: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var tmdbDraft by remember(prefs.tmdbApiKey) { mutableStateOf(prefs.tmdbApiKey) }
    var plName by remember { mutableStateOf("") }
    var plUrl by remember { mutableStateOf("") }
    var plKind by remember { mutableStateOf("tv") }
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all StreamX data?") },
            text = { Text("This clears favorites, continue watching, hidden channels, maker items, logs, cache, and preferences.") },
            confirmButton = {
                TextButton(onClick = { onResetAll(); confirmReset = false }) {
                    Text("Reset All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
    ) {
        // Quick shortcuts
        item(key = "shortcuts") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ShortcutRow(Icons.Rounded.Bookmark, "My List", "Saved movies, channels & watch history", ext.gold) {
                        onNavigate(AppDestination.MY_LIST)
                    }
                    HorizontalDivider(color = ext.glassBorder)
                    ShortcutRow(Icons.Rounded.Key, "Xtream Collector", "Panel explorer, extractor & bulk checker", ext.infoBlue) {
                        onNavigate(AppDestination.XTREAM)
                    }
                    HorizontalDivider(color = ext.glassBorder)
                    ShortcutRow(Icons.Rounded.PlaylistAdd, "M3U Maker", "Create, edit, import & export playlists", ext.crimsonHi) {
                        onNavigate(AppDestination.MAKER)
                    }
                    HorizontalDivider(color = ext.glassBorder)
                    ShortcutRow(Icons.Rounded.Build, "More Tools", "Website status checker, maps & direct stream", ext.liveGreen) {
                        onNavigate(AppDestination.TOOLS)
                    }
                }
            }
        }

        // Appearance
        item(key = "appearance") {
            CollapsibleSection(title = "Appearance", icon = Icons.Rounded.Palette, defaultExpanded = true) {
                Text("Theme", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.crimson,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
                SwitchRow("Show Xtream in bottom bar", "Pin Xtream Collector tab in navigation", prefs.showXtreamInNav, onShowXtreamNavChange)
            }
        }

        // Playlists & Data
        item(key = "playlists") {
            CollapsibleSection(title = "Playlists & Data", icon = Icons.Rounded.Refresh, defaultExpanded = true) {
                Text(
                    text = "$moviesCount movies · $seriesCount series · $tvCount live channels",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRefreshAll,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Refresh All")
                    }
                    OutlinedButton(onClick = onRefreshTv, modifier = Modifier.weight(1f)) {
                        Text("Live TV")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onRefreshMovies, modifier = Modifier.weight(1f)) {
                        Text("Movies")
                    }
                    OutlinedButton(onClick = onRefreshSeries, modifier = Modifier.weight(1f)) {
                        Text("Series")
                    }
                }
                SwitchRow("Auto-refresh on launch", "Always bypass cache when opening the app", prefs.autoRefreshOnLaunch, onAutoRefreshChange)
            }
        }

        // Playback
        item(key = "playback") {
            CollapsibleSection(title = "Playback", icon = Icons.Rounded.PlayArrow) {
                SwitchRow("Autoplay next item", "Advance automatically when a video finishes", prefs.autoplay, onAutoplayChange)
                SwitchRow("Resume where left off", "Restore saved movie/episode timestamp", prefs.resumePlayback, onResumeChange)
                SwitchRow("Lock landscape in player", "Rotate to landscape when playing videos", prefs.lockLandscape, onLockLandscapeChange)
            }
        }

        // My Custom Playlists
        item(key = "custom_playlists") {
            CollapsibleSection(title = "My Custom Playlists", icon = Icons.Rounded.PlaylistAdd) {
                OutlinedTextField(
                    value = plName,
                    onValueChange = { plName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = plUrl,
                    onValueChange = { plUrl = it },
                    label = { Text("M3U URL (http/https)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = plKind == "tv", onClick = { plKind = "tv" }, label = { Text("Live TV") })
                    FilterChip(selected = plKind == "movies", onClick = { plKind = "movies" }, label = { Text("Movies") })
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            onAddPlaylist(plName, plUrl, plKind)
                            plName = ""
                            plUrl = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                if (userPlaylists.isNotEmpty()) {
                    HorizontalDivider(color = ext.glassBorder)
                    userPlaylists.forEach { pl ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (pl.lastError.isNotBlank()) pl.lastError else "${pl.itemCount} ${pl.kind} items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pl.lastError.isNotBlank()) MaterialTheme.colorScheme.error else ext.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(checked = pl.enabled, onCheckedChange = { onTogglePlaylist(pl) })
                            IconButton(onClick = { onRemovePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove playlist", tint = ext.mutedText)
                            }
                        }
                    }
                }
            }
        }

        // TMDB Movie Info
        item(key = "tmdb") {
            CollapsibleSection(title = "Movie Info (TMDB)", icon = Icons.Rounded.Movie) {
                Text(
                    text = "Optional: add your own TMDB v3 API key to load ratings, cast, directors, and reviews on movie detail sheets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                OutlinedTextField(
                    value = tmdbDraft,
                    onValueChange = { tmdbDraft = it },
                    label = { Text("TMDB API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveTmdbKey(tmdbDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                    ) {
                        Text("Save Key")
                    }
                    if (prefs.tmdbApiKey.isNotBlank()) {
                        OutlinedButton(onClick = { tmdbDraft = ""; onSaveTmdbKey("") }) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        // Channel Health
        item(key = "health") {
            CollapsibleSection(title = "Channel Health", icon = Icons.Rounded.HealthAndSafety) {
                Text(
                    text = healthState.statusText.ifBlank { "$hiddenCount hidden unreachable channel(s)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                if (healthState.isRunning && healthState.total > 0) {
                    LinearProgressIndicator(
                        progress = { healthState.done.toFloat() / healthState.total.toFloat() },
                        color = ext.crimson,
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRunHealthCheck,
                        enabled = !healthState.isRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                    ) {
                        Text(if (healthState.isRunning) "Checking…" else "Check Live TV")
                    }
                    OutlinedButton(onClick = onRestoreHidden, enabled = hiddenCount > 0) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore ($hiddenCount)")
                    }
                }
            }
        }

        // Upcoming Tapmad Events
        if (eventsState.events.isNotEmpty()) {
            item(key = "events") {
                CollapsibleSection(title = "Live & Upcoming Events", icon = Icons.Rounded.SportsSoccer) {
                    eventsState.events.take(8).forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.glassFill)
                                .clickable(enabled = ev.streamUrl.isNotBlank()) { onPlayEvent(ev) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = listOf(ev.stage, ev.sportGenre).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            StreamXBadge(
                                text = if (ev.isLive) "LIVE" else "SOON",
                                backgroundColor = if (ev.isLive) ext.liveGreen.copy(alpha = 0.2f) else ext.glassFill,
                                contentColor = if (ev.isLive) ext.liveGreen else ext.mutedText,
                                borderColor = if (ev.isLive) ext.liveGreen.copy(alpha = 0.45f) else ext.glassBorder,
                                leadingDotColor = if (ev.isLive) ext.liveGreen else null,
                            )
                        }
                    }
                }
            }
        }

        // Storage & Diagnostics
        item(key = "storage") {
            CollapsibleSection(title = "Storage & Reset", icon = Icons.Rounded.Storage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                        Text("Clear Cache")
                    }
                    Button(
                        onClick = { confirmReset = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Reset All")
                    }
                }
            }
        }

        item(key = "diagnostics") {
            CollapsibleSection(title = "Diagnostics (${errorLogs.size})", icon = Icons.Rounded.BugReport) {
                if (errorLogs.isEmpty()) {
                    Text("No errors logged.", style = MaterialTheme.typography.bodySmall, color = ext.liveGreen)
                } else {
                    errorLogs.take(10).forEach { log ->
                        Text(
                            text = "[${log.scope}] ${log.message} · ${StreamXParsers.formatAgo(log.timestamp)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                    TextButton(onClick = onClearErrorLogs) {
                        Text("Clear Log")
                    }
                }
            }
        }

        // About
        item(key = "about") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.crimsonHi, modifier = Modifier.size(18.dp))
                        Text("${StreamXConfig.APP_NAME} v${StreamXConfig.VERSION}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "StreamX is a media playlist player and live score browser. Stream availability depends on external third-party playlist sources.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ext.mutedText)
    }
}

@Composable
private fun CollapsibleSection(
    title: String,
    icon: ImageVector,
    defaultExpanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    val ext = StreamXTheme.colors
    var expanded by remember { mutableStateOf(defaultExpanded) }
    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(icon, contentDescription = null, tint = ext.crimsonHi, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = ext.mutedText,
                )
            }
            if (expanded) {
                HorizontalDivider(color = ext.glassBorder)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
