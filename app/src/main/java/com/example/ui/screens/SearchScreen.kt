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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaItem
import com.example.data.model.PlaylistState
import com.example.data.model.SeriesShow
import com.example.data.model.SeriesState
import com.example.data.model.XtreamEntry
import com.example.data.repository.XtreamSourceState
import com.example.ui.components.ChannelRow
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeriesCard
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme

@Composable
fun SearchScreen(
    moviesState: PlaylistState,
    seriesState: SeriesState,
    tvState: PlaylistState,
    xtreamState: XtreamSourceState,
    favoriteIds: Set<String>,
    logosReady: Boolean,
    contentPadding: PaddingValues,
    onMovieClick: (MediaItem) -> Unit,
    onSeriesClick: (SeriesShow) -> Unit,
    onPlayChannel: (MediaItem, List<MediaItem>) -> Unit,
    onOpenXtreamEntry: (XtreamEntry) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
) {
    val ext = StreamXTheme.colors
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val movieHits = remember(moviesState.items, q) {
        if (q.length < 2) emptyList()
        else moviesState.items.filter { it.title.lowercase().contains(q) || it.group.lowercase().contains(q) }.take(18)
    }
    val seriesHits = remember(seriesState.shows, q) {
        if (q.length < 2) emptyList()
        else seriesState.shows.filter { it.title.lowercase().contains(q) }.take(14)
    }
    val tvHits = remember(tvState.items, q) {
        if (q.length < 2) emptyList()
        else tvState.items.filter { it.title.lowercase().contains(q) || it.group.lowercase().contains(q) }.take(18)
    }
    val xtreamHits = remember(xtreamState.entries, q) {
        if (q.length < 2) emptyList()
        else xtreamState.entries.filter {
            it.label.lowercase().contains(q) || it.host.lowercase().contains(q) || it.server.lowercase().contains(q)
        }.take(10)
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_screen"),
    ) {
        item(key = "input") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search movies, series, Live TV, Xtream…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("global_search_input"),
            )
        }

        if (q.length < 2) {
            item(key = "hint") {
                Box(modifier = Modifier.padding(16.dp)) {
                    StateNoticeBox(
                        icon = Icons.Rounded.Search,
                        title = "Search Everything",
                        message = "Type at least 2 characters to search across ${moviesState.items.size} movies, ${seriesState.shows.size} series, ${tvState.items.size} live channels, and Xtream entries.",
                    )
                }
            }
        } else if (movieHits.isEmpty() && seriesHits.isEmpty() && tvHits.isEmpty() && xtreamHits.isEmpty()) {
            item(key = "none") {
                Box(modifier = Modifier.padding(16.dp)) {
                    StateNoticeBox(
                        icon = Icons.Rounded.Search,
                        title = "No results for “$query”",
                        message = "Try a shorter keyword or check spelling.",
                    )
                }
            }
        } else {
            if (movieHits.isNotEmpty()) {
                item(key = "m_hdr") { SectionHeader("Movies (${movieHits.size})") }
                item(key = "m_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(movieHits, key = { it.id }) { item ->
                            PosterCard(
                                item = item,
                                isFavorite = favoriteIds.contains(item.id),
                                onClick = { onMovieClick(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                modifier = Modifier.width(126.dp),
                            )
                        }
                    }
                }
            }

            if (seriesHits.isNotEmpty()) {
                item(key = "s_hdr") { SectionHeader("Series (${seriesHits.size})") }
                item(key = "s_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(seriesHits, key = { it.id }) { show ->
                            SeriesCard(
                                show = show,
                                onClick = { onSeriesClick(show) },
                                modifier = Modifier.width(126.dp),
                            )
                        }
                    }
                }
            }

            if (tvHits.isNotEmpty()) {
                item(key = "tv_hdr") { SectionHeader("Live TV (${tvHits.size})") }
                items(tvHits, key = { it.id }) { ch ->
                    ChannelRow(
                        item = ch,
                        isFavorite = favoriteIds.contains(ch.id),
                        logosReady = logosReady,
                        onClick = { onPlayChannel(ch, tvHits) },
                        onToggleFavorite = { onToggleFavorite(ch) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (xtreamHits.isNotEmpty()) {
                item(key = "xt_hdr") { SectionHeader("Xtream & M3U (${xtreamHits.size})") }
                items(xtreamHits, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.glassFill)
                            .border(0.75.dp, ext.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { onOpenXtreamEntry(entry) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = ext.infoBlue,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.host.ifBlank { entry.server },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = ext.crimsonHi)
                    }
                }
            }
        }
    }
}
