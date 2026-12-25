package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LoadStatus
import com.example.data.model.MediaItem
import com.example.data.model.PlaylistState
import com.example.data.model.StreamXConfig
import com.example.ui.components.PagerBar
import com.example.ui.components.PosterCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme
import kotlin.math.ceil

@Composable
fun MoviesScreen(
    state: PlaylistState,
    favoriteIds: Set<String>,
    initialCategory: String?,
    onConsumeInitialCategory: () -> Unit,
    contentPadding: PaddingValues,
    onMovieClick: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf("recent") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }

    LaunchedEffect(initialCategory) {
        if (initialCategory != null) {
            selectedCategory = initialCategory
            page = 1
            onConsumeInitialCategory()
        }
    }

    val filtered = remember(state.items, query, selectedCategory, sortMode) {
        val q = query.trim().lowercase()
        val base = state.items.filter { item ->
            val catOk = selectedCategory == "All" || item.group.equals(selectedCategory, ignoreCase = true)
            val qOk = q.isEmpty() || item.title.lowercase().contains(q) || item.group.lowercase().contains(q)
            catOk && qOk
        }
        when (sortMode) {
            "az" -> base.sortedBy { it.title.lowercase() }
            "za" -> base.sortedByDescending { it.title.lowercase() }
            else -> base
        }
    }

    val totalPages = ceil(filtered.size.toDouble() / StreamXConfig.PAGE_SIZE_MOVIES).toInt().coerceAtLeast(1)
    val safePage = page.coerceIn(1, totalPages)
    val pageItems = remember(filtered, safePage) {
        val from = (safePage - 1) * StreamXConfig.PAGE_SIZE_MOVIES
        val to = (from + StreamXConfig.PAGE_SIZE_MOVIES).coerceAtMost(filtered.size)
        if (from < to) filtered.subList(from, to) else emptyList()
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("movies_screen"),
    ) {
        item(key = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            page = 1
                        },
                        placeholder = { Text("Search movies…") },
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("movies_search_input"),
                    )
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = "Sort movies")
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Recently listed") },
                                onClick = { sortMode = "recent"; page = 1; sortMenuExpanded = false },
                            )
                            DropdownMenuItem(
                                text = { Text("Title A–Z") },
                                onClick = { sortMode = "az"; page = 1; sortMenuExpanded = false },
                            )
                            DropdownMenuItem(
                                text = { Text("Title Z–A") },
                                onClick = { sortMode = "za"; page = 1; sortMenuExpanded = false },
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh movies")
                    }
                }

                // Category chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { selectedCategory = "All"; page = 1 },
                            label = { Text("All (${state.items.size})") },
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

                Text(
                    text = "${filtered.size} movie(s) · ${if (sortMode == "az") "A–Z" else if (sortMode == "za") "Z–A" else "Recently listed"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        if (state.status == LoadStatus.LOADING && state.items.isEmpty()) {
            items(3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(3) {
                        ShimmerBox(modifier = Modifier.weight(1f).aspectRatio(2f / 3f))
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.padding(16.dp)) {
                    StateNoticeBox(
                        icon = Icons.Rounded.MovieFilter,
                        title = if (state.status == LoadStatus.ERROR) "Could not load movies" else "No matching movies",
                        message = state.error ?: "Try clearing your search or switching categories.",
                        isError = state.status == LoadStatus.ERROR,
                        onRetry = onRefresh,
                    )
                }
            }
        } else {
            val rows = pageItems.chunked(3)
            items(rows.size, key = { "row_$safePage" + "_$it" }) { idx ->
                val rowItems = rows[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { item ->
                        PosterCard(
                            item = item,
                            isFavorite = favoriteIds.contains(item.id),
                            onClick = { onMovieClick(item) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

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
