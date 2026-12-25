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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ContinueWatchingEntity
import com.example.data.local.FavoriteEntity
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.parser.StreamXParsers
import com.example.ui.components.ChannelRow
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme

@Composable
fun MyListScreen(
    favorites: List<FavoriteEntity>,
    continueWatching: List<ContinueWatchingEntity>,
    logosReady: Boolean,
    contentPadding: PaddingValues,
    onPlayMovie: (MediaItem) -> Unit,
    onPlayChannel: (MediaItem) -> Unit,
    onResumeItem: (ContinueWatchingEntity) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onClearFavorites: () -> Unit,
    onRemoveContinueWatching: (String) -> Unit,
    onClearContinueWatching: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var tab by remember { mutableStateOf("favorites") }
    var confirmClearFav by remember { mutableStateOf(false) }
    var confirmClearCw by remember { mutableStateOf(false) }

    if (confirmClearFav) {
        AlertDialog(
            onDismissRequest = { confirmClearFav = false },
            title = { Text("Clear all favorites?") },
            text = { Text("This removes all saved movies and live TV channels from My List.") },
            confirmButton = {
                TextButton(onClick = { onClearFavorites(); confirmClearFav = false }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearFav = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmClearCw) {
        AlertDialog(
            onDismissRequest = { confirmClearCw = false },
            title = { Text("Clear watch history?") },
            text = { Text("This removes all Continue Watching progress entries.") },
            confirmButton = {
                TextButton(onClick = { onClearContinueWatching(); confirmClearCw = false }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCw = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_list_screen"),
    ) {
        item(key = "tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = tab == "favorites",
                    onClick = { tab = "favorites" },
                    label = { Text("Favorites (${favorites.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ext.crimson,
                        selectedLabelColor = Color.White,
                    ),
                )
                FilterChip(
                    selected = tab == "history",
                    onClick = { tab = "history" },
                    label = { Text("Continue (${continueWatching.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ext.crimson,
                        selectedLabelColor = Color.White,
                    ),
                )
                Spacer(modifier = Modifier.weight(1f))
                if (tab == "favorites" && favorites.isNotEmpty()) {
                    TextButton(onClick = { confirmClearFav = true }) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                } else if (tab == "history" && continueWatching.isNotEmpty()) {
                    TextButton(onClick = { confirmClearCw = true }) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (tab == "favorites") {
            if (favorites.isEmpty()) {
                item(key = "empty_fav") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        StateNoticeBox(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = "Your list is empty",
                            message = "Tap the bookmark icon on any movie or live channel to save it here.",
                        )
                    }
                }
            } else {
                items(favorites, key = { it.id }) { fav ->
                    val item = MediaItem(
                        id = fav.id,
                        kind = MediaKind.fromValue(fav.kind),
                        title = fav.title,
                        url = fav.url,
                        logo = fav.logo,
                        group = fav.groupTitle,
                    )
                    ChannelRow(
                        item = item,
                        isFavorite = true,
                        logosReady = logosReady,
                        onClick = {
                            if (item.kind == MediaKind.TV) onPlayChannel(item) else onPlayMovie(item)
                        },
                        onToggleFavorite = { onRemoveFavorite(fav.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        } else {
            if (continueWatching.isEmpty()) {
                item(key = "empty_cw") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        StateNoticeBox(
                            icon = Icons.Rounded.History,
                            title = "Nothing in progress",
                            message = "Start watching a movie or episode and your resume point will appear here automatically.",
                        )
                    }
                }
            } else {
                items(continueWatching, key = { it.id }) { entity ->
                    val progress = if (entity.durationMs > 0L) {
                        (entity.positionMs.toFloat() / entity.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.glassFill)
                            .border(0.75.dp, ext.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { onResumeItem(entity) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 88.dp, height = 56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.surfaceElev),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (entity.logo.isNotBlank()) {
                                AsyncImage(
                                    model = entity.logo,
                                    contentDescription = entity.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = entity.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${StreamXParsers.formatClock(entity.positionMs)} / ${StreamXParsers.formatClock(entity.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = ext.crimson,
                                trackColor = ext.glassBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                        IconButton(onClick = { onRemoveContinueWatching(entity.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove entry", tint = ext.mutedText)
                        }
                    }
                }
            }
        }
    }
}
