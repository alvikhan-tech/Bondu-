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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.LoadStatus
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.XtreamEntry
import com.example.data.model.XtreamExtractResult
import com.example.data.network.XtreamApiClient
import com.example.data.parser.StreamXParsers
import com.example.data.repository.XtreamSourceState
import com.example.ui.XtreamToolsState
import com.example.ui.components.GlassSurface
import com.example.ui.components.StateNoticeBox
import com.example.ui.components.StreamXBadge
import com.example.ui.theme.StreamXTheme

@Composable
fun XtreamScreen(
    sourceState: XtreamSourceState,
    toolsState: XtreamToolsState,
    contentPadding: PaddingValues,
    onRefreshSource: () -> Unit,
    onExtract: (server: String, user: String, pass: String, type: String) -> Unit,
    onClearExtract: () -> Unit,
    onBulkCheck: (rawText: String) -> Unit,
    onPlayStream: (MediaItem, List<MediaItem>, Boolean) -> Unit,
    onPlayUrl: (String, String) -> Unit,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit,
) {
    val ext = StreamXTheme.colors
    var tab by remember { mutableStateOf("collector") }
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var extractType by remember { mutableStateOf("live") }
    var bulkInput by remember { mutableStateOf("") }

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
            .testTag("xtream_screen"),
    ) {
        item(key = "tabs") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = tab == "collector",
                    onClick = { tab = "collector" },
                    label = { Text("Collector (${sourceState.entries.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ext.crimson,
                        selectedLabelColor = Color.White,
                    ),
                )
                FilterChip(
                    selected = tab == "extractor",
                    onClick = { tab = "extractor" },
                    label = { Text("Extractor & Check") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ext.crimson,
                        selectedLabelColor = Color.White,
                    ),
                )
                Spacer(modifier = Modifier.weight(1f))
                if (tab == "collector") {
                    IconButton(onClick = onRefreshSource) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Xtream list")
                    }
                }
            }
        }

        // Active extracted result card (shown above current tab if populated)
        toolsState.extractResult?.let { result ->
            item(key = "extract_result") {
                ExtractedResultCard(
                    result = result,
                    onPlayStream = onPlayStream,
                    onExportM3u = {
                        val m3uItems = result.streams.mapNotNull { st ->
                            val url = XtreamApiClient.buildStreamUrl(result.server, result.username, result.password, result.type, st)
                            if (url.isBlank()) null
                            else MediaItem(
                                id = st.streamId,
                                kind = if (result.type == "live") MediaKind.TV else MediaKind.MOVIE,
                                title = st.name,
                                url = url,
                                logo = st.iconUrl,
                                group = st.categoryName,
                            )
                        }
                        if (m3uItems.isNotEmpty()) {
                            onShare("StreamX-${result.type}.m3u", StreamXParsers.buildM3uText(m3uItems))
                        }
                    },
                    onDismiss = onClearExtract,
                )
            }
        }

        if (toolsState.isExtracting) {
            item(key = "extracting") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("Extracting streams from panel…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        toolsState.extractError?.let { err ->
            item(key = "extract_err") {
                StateNoticeBox(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Extraction Failed",
                    message = err,
                    isError = true,
                )
            }
        }

        if (tab == "collector") {
            if (sourceState.date.isNotBlank()) {
                item(key = "src_date") {
                    Text(
                        text = "List updated: ${sourceState.date}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }
            if (sourceState.status == LoadStatus.LOADING && sourceState.entries.isEmpty()) {
                item(key = "loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ext.crimson)
                    }
                }
            } else if (sourceState.entries.isEmpty()) {
                item(key = "empty") {
                    StateNoticeBox(
                        icon = Icons.Rounded.Key,
                        title = "No Xtream entries",
                        message = sourceState.error ?: "Tap Retry to load the latest Xtream source list.",
                        isError = sourceState.status == LoadStatus.ERROR,
                        onRetry = onRefreshSource,
                    )
                }
            } else {
                items(sourceState.entries, key = { it.id }) { entry ->
                    XtreamEntryCard(
                        entry = entry,
                        onExtract = { type ->
                            onExtract(entry.server, entry.username, entry.password, type)
                        },
                        onPlayRaw = { onPlayUrl(entry.rawUrl, entry.label) },
                        onCopy = onCopy,
                    )
                }
            }
        } else {
            // Manual extractor
            item(key = "manual_extractor") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Manual Panel Extractor", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = server,
                            onValueChange = { server = it },
                            label = { Text("Server URL (e.g. http://host:port)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = user,
                            onValueChange = { user = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            label = { Text("Password") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("live" to "Live", "vod" to "Movies", "series" to "Series").forEach { (id, lbl) ->
                                FilterChip(
                                    selected = extractType == id,
                                    onClick = { extractType = id },
                                    label = { Text(lbl) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ext.crimson,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }
                        Button(
                            onClick = { onExtract(server, user, pass, extractType) },
                            enabled = !toolsState.isExtracting,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Extract Playlist")
                        }
                    }
                }
            }

            // Bulk account checker
            item(key = "bulk_checker") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Bulk Account Checker", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Paste get.php M3U links or host username password lines (one per line).",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                        OutlinedTextField(
                            value = bulkInput,
                            onValueChange = { bulkInput = it },
                            minLines = 4,
                            maxLines = 8,
                            placeholder = { Text("http://server:8080/get.php?username=…") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (toolsState.isBulkChecking && toolsState.bulkTotal > 0) {
                            LinearProgressIndicator(
                                progress = { toolsState.bulkDone.toFloat() / toolsState.bulkTotal.toFloat() },
                                color = ext.crimson,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Checked ${toolsState.bulkDone} / ${toolsState.bulkTotal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onBulkCheck(bulkInput) },
                                enabled = !toolsState.isBulkChecking,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (toolsState.isBulkChecking) "Checking…" else "Check Accounts")
                            }
                            if (sourceState.entries.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        bulkInput = sourceState.entries.filter { it.isXtreamPanel }.joinToString("\n") { it.rawUrl }
                                    },
                                ) {
                                    Text("Load List")
                                }
                            }
                        }
                    }
                }
            }

            if (toolsState.bulkResults.isNotEmpty()) {
                items(toolsState.bulkResults, key = { "chk_${it.entry.id}_${it.reason}" }) { res ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.glassFill)
                            .border(0.7.dp, if (res.ok) ext.liveGreen.copy(alpha = 0.45f) else ext.glassBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (res.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (res.ok) ext.liveGreen else MaterialTheme.colorScheme.error,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.entry.host.ifBlank { res.entry.label }, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${res.reason}${res.account?.expDate?.takeIf { it.isNotBlank() }?.let { " · Exp: $it" }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        if (res.ok) {
                            IconButton(onClick = { onExtract(res.entry.server, res.entry.username, res.entry.password, "live") }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Extract", tint = ext.liveGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XtreamEntryCard(
    entry: XtreamEntry,
    onExtract: (String) -> Unit,
    onPlayRaw: () -> Unit,
    onCopy: (String, String) -> Unit,
) {
    val ext = StreamXTheme.colors
    var revealPass by remember { mutableStateOf(false) }

    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StreamXBadge(
                    text = if (entry.isXtreamPanel) "XTREAM" else "M3U",
                    backgroundColor = if (entry.isXtreamPanel) ext.infoBlue.copy(alpha = 0.2f) else ext.gold.copy(alpha = 0.2f),
                    contentColor = if (entry.isXtreamPanel) ext.infoBlue else ext.gold,
                    borderColor = Color.Transparent,
                )
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (entry.isXtreamPanel) {
                Text("Server: ${entry.server}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "User: ${entry.username} · Pass: ${if (revealPass) entry.password else "••••••••"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { revealPass = !revealPass }) {
                        Icon(
                            imageVector = if (revealPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (revealPass) "Hide password" else "Reveal password",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = { onCopy("Xtream URL", entry.rawUrl) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL", modifier = Modifier.size(18.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onExtract("live") }, modifier = Modifier.weight(1f)) {
                        Text("Live")
                    }
                    OutlinedButton(onClick = { onExtract("vod") }, modifier = Modifier.weight(1f)) {
                        Text("Movies")
                    }
                    OutlinedButton(onClick = { onExtract("series") }, modifier = Modifier.weight(1f)) {
                        Text("Series")
                    }
                }
            } else {
                Text(entry.rawUrl, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPlayRaw,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open Stream")
                    }
                    OutlinedButton(onClick = { onCopy("M3U URL", entry.rawUrl) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtractedResultCard(
    result: XtreamExtractResult,
    onPlayStream: (MediaItem, List<MediaItem>, Boolean) -> Unit,
    onExportM3u: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = StreamXTheme.colors
    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Extracted ${result.streams.size} ${result.type.uppercase()} streams", style = MaterialTheme.typography.titleSmall)
                    result.account?.let { acc ->
                        Text(
                            text = "${acc.status.ifBlank { "Active" }} · Exp: ${acc.expDate.ifBlank { "N/A" }} · ${acc.activeConnections}/${acc.maxConnections} conn",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (acc.isActive) ext.liveGreen else MaterialTheme.colorScheme.error,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close extracted list")
                }
            }
            if (result.type != "series" && result.streams.isNotEmpty()) {
                OutlinedButton(onClick = onExportM3u, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export / Share .m3u")
                }
            }
            HorizontalDivider(color = ext.glassBorder)
            result.streams.take(25).forEach { st ->
                val url = XtreamApiClient.buildStreamUrl(result.server, result.username, result.password, result.type, st)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = url.isNotBlank()) {
                            val list = result.streams.mapNotNull { item ->
                                val u = XtreamApiClient.buildStreamUrl(result.server, result.username, result.password, result.type, item)
                                if (u.isBlank()) null
                                else MediaItem(
                                    id = "xt_${item.streamId}",
                                    kind = if (result.type == "live") MediaKind.TV else MediaKind.MOVIE,
                                    title = item.name,
                                    url = u,
                                    logo = item.iconUrl,
                                    group = item.categoryName,
                                )
                            }
                            val target = list.firstOrNull { it.url == url } ?: return@clickable
                            onPlayStream(target, list, result.type == "live")
                        }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(st.categoryName, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (url.isNotBlank()) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = ext.crimsonHi)
                    }
                }
            }
            if (result.streams.size > 25) {
                Text(
                    text = "Showing first 25 of ${result.streams.size}. Export .m3u for the full list.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.dimText,
                )
            }
        }
    }
}
