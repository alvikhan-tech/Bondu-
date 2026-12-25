package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LoadStatus
import com.example.data.model.SeriesShow
import com.example.data.model.SeriesState
import com.example.ui.components.PagerBar
import com.example.ui.components.SeriesCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme
import kotlin.math.ceil

@Composable
fun SeriesScreen(
    state: SeriesState,
    contentPadding: PaddingValues,
    onSeriesClick: (SeriesShow) -> Unit,
    onRefresh: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var query by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    val pageSize = 24

    val filtered = remember(state.shows, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.shows
        else state.shows.filter { it.title.lowercase().contains(q) }
    }

    val totalPages = ceil(filtered.size.toDouble() / pageSize).toInt().coerceAtLeast(1)
    val safePage = page.coerceIn(1, totalPages)
    val pageShows = remember(filtered, safePage) {
        val from = (safePage - 1) * pageSize
        val to = (from + pageSize).coerceAtMost(filtered.size)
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
            .testTag("series_screen"),
    ) {
        item(key = "search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; page = 1 },
                    placeholder = { Text("Search series…") },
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
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh series")
                }
            }
        }

        item(key = "count") {
            Text(
                text = "${filtered.size} show(s) · ${state.items.size} total episodes",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (state.status == LoadStatus.LOADING && state.shows.isEmpty()) {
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
                        icon = Icons.Rounded.VideoLibrary,
                        title = if (state.status == LoadStatus.ERROR) "Could not load series" else "No matching series",
                        message = state.error ?: "Try a different search term or refresh the playlist.",
                        isError = state.status == LoadStatus.ERROR,
                        onRetry = onRefresh,
                    )
                }
            }
        } else {
            val rows = pageShows.chunked(3)
            items(rows.size, key = { "srow_$safePage" + "_$it" }) { idx ->
                val rowItems = rows[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { show ->
                        SeriesCard(
                            show = show,
                            onClick = { onSeriesClick(show) },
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
