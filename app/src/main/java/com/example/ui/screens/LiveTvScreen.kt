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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.LoadStatus
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistState
import com.example.data.model.StreamXConfig
import com.example.ui.components.ChannelRow
import com.example.ui.components.ChannelTile
import com.example.ui.components.LiveDot
import com.example.ui.components.PagerBar
import com.example.ui.components.ShimmerBox
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme
import kotlin.math.ceil

@Composable
fun LiveTvScreen(
    state: PlaylistState,
    favoriteIds: Set<String>,
    hiddenChannelIds: Set<String>,
    prefs: UserPreferences,
    logosReady: Boolean,
    contentPadding: PaddingValues,
    onPlayChannel: (MediaItem, List<MediaItem>) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onToggleListView: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }

    val visibleChannels = remember(state.items, hiddenChannelIds) {
        state.items.filter { !hiddenChannelIds.contains(it.id) || it.isPinned }
    }

    val filtered = remember(visibleChannels, query, selectedCategory, favoritesOnly, favoriteIds) {
        val q = query.trim().lowercase()
        visibleChannels.filter { ch ->
            val favOk = !favoritesOnly || favoriteIds.contains(ch.id)
            val catOk = selectedCategory == "All" || ch.group.equals(selectedCategory, ignoreCase = true)
            val qOk = q.isEmpty() || ch.title.lowercase().contains(q) || ch.group.lowercase().contains(q)
            favOk && catOk && qOk
        }
    }

    val totalPages = ceil(filtered.size.toDouble() / StreamXConfig.PAGE_SIZE_CHANNELS).toInt().coerceAtLeast(1)
    val safePage = page.coerceIn(1, totalPages)
    val pageItems = remember(filtered, safePage) {
        val from = (safePage - 1) * StreamXConfig.PAGE_SIZE_CHANNELS
        val to = (from + StreamXConfig.PAGE_SIZE_CHANNELS).coerceAtMost(filtered.size)
        if (from < to) filtered.subList(from, to) else emptyList()
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_tv_screen"),
    ) {
        // On Now resume banner
        if (prefs.lastPlayingKind == MediaKind.TV.value && prefs.lastPlayingUrl.isNotBlank()) {
            item(key = "on_now") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.liveGreen.copy(alpha = 0.14f))
                        .border(0.8.dp, ext.liveGreen.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable {
                            val match = state.items.firstOrNull { it.url == prefs.lastPlayingUrl }
                                ?: MediaItem(
                                    id = prefs.lastPlayingId.ifBlank { "last_tv" },
                                    kind = MediaKind.TV,
                                    title = prefs.lastPlayingTitle,
                                    url = prefs.lastPlayingUrl,
                                    logo = prefs.lastPlayingLogo,
                                    group = "Live TV",
                                )
                            onPlayChannel(match, visibleChannels.ifEmpty { listOf(match) })
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiveDot(color = ext.liveGreen, size = 9.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ON NOW · TAP TO RESUME",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.liveGreen,
                        )
                        Text(
                            text = prefs.lastPlayingTitle.ifBlank { "Last Watched Channel" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume channel", tint = ext.liveGreen)
                }
            }
        }

        // Search + view toggle + refresh
        item(key = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; page = 1 },
                        placeholder = { Text("Search channels…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = ""; page = 1 }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ext.crimson,
                            unfocusedBorderColor = ext.glassBorder,
                            focusedContainerColor = ext.glassFill,
                            unfocusedContainerColor = ext.glassFill,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onToggleListView(!prefs.tvListView) }) {
                        Icon(
                            imageVector = if (prefs.tvListView) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                            contentDescription = "Toggle grid or list view",
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Live TV")
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly; page = 1 },
                            label = { Text("Favorites") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold.copy(alpha = 0.25f),
                                selectedLabelColor = ext.gold,
                                selectedLeadingIconColor = ext.gold,
                            ),
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { selectedCategory = "All"; page = 1 },
                            label = { Text("All (${visibleChannels.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.crimson,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                    items(state.groups.take(24), key = { it.name }) { gc ->
                        FilterChip(
                            selected = selectedCategory.equals(gc.name, ignoreCase = true),
                            onClick = { selectedCategory = gc.name; page = 1 },
                            label = { Text("${gc.name} (${gc.count})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.crimson,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                if (hiddenChannelIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.glassFill)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.mutedText)
                        Text(
                            text = "${hiddenChannelIds.size} unreachable channel(s) hidden · Restore in Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }

        if (state.status == LoadStatus.LOADING && visibleChannels.isEmpty()) {
            items(4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(2) {
                        ShimmerBox(modifier = Modifier.weight(1f).aspectRatio(1.3f))
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.padding(16.dp)) {
                    StateNoticeBox(
                        icon = Icons.Rounded.LiveTv,
                        title = if (state.status == LoadStatus.ERROR) "Could not load Live TV" else "No matching channels",
                        message = state.error ?: "Try clearing filters or refreshing the channel guide.",
                        isError = state.status == LoadStatus.ERROR,
                        onRetry = onRefresh,
                    )
                }
            }
        } else if (prefs.tvListView) {
            items(pageItems, key = { it.id }) { ch ->
                ChannelRow(
                    item = ch,
                    isFavorite = favoriteIds.contains(ch.id),
                    logosReady = logosReady,
                    onClick = { onPlayChannel(ch, filtered) },
                    onToggleFavorite = { onToggleFavorite(ch) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            val rows = pageItems.chunked(2)
            items(rows.size, key = { "tvrow_$safePage" + "_$it" }) { idx ->
                val rowItems = rows[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { ch ->
                        ChannelTile(
                            item = ch,
                            isFavorite = favoriteIds.contains(ch.id),
                            logosReady = logosReady,
                            onClick = { onPlayChannel(ch, filtered) },
                            onToggleFavorite = { onToggleFavorite(ch) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (filtered.isNotEmpty()) {
            item(key = "pager") {
                PagerBar(
                    currentPage = safePage,
                    totalPages = totalPages,
                    onPrev = { page = (safePage - 1).coerceAtLeast(1) },
                    onNext = { page = (safePage + 1).coerceAtMost(totalPages) },
                )
            }
        }
    }
}
