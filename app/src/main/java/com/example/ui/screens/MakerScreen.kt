package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MakerItemEntity
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.parser.StreamXParsers
import com.example.ui.components.GlassSurface
import com.example.ui.components.StateNoticeBox
import com.example.ui.theme.StreamXTheme

@Composable
fun MakerScreen(
    items: List<MakerItemEntity>,
    contentPadding: PaddingValues,
    onAddItem: (title: String, url: String, group: String, logo: String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onImportText: (String) -> Unit,
    onImportUrl: (String) -> Unit,
    onDeduplicate: (byTitle: Boolean) -> Unit,
    onBulkGroup: (String) -> Unit,
    onAutoFillLogos: () -> Unit,
    onPlayItem: (MediaItem) -> Unit,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit,
) {
    val ext = StreamXTheme.colors
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("General") }
    var logo by remember { mutableStateOf("") }
    var importUrl by remember { mutableStateOf("") }
    var pasteText by remember { mutableStateOf("") }
    var bulkGroup by remember { mutableStateOf("") }
    var showBulkGroupDialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { onImportText(it) }
        }
    }

    val m3uPreview = remember(items) {
        StreamXParsers.buildM3uText(
            items.map {
                MediaItem(
                    id = it.rowId.toString(),
                    kind = MediaKind.TV,
                    title = it.title,
                    url = it.url,
                    logo = it.logo,
                    group = it.groupTitle,
                    tvgId = it.tvgId,
                )
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Maker workspace?") },
            text = { Text("Deletes all ${items.size} channels currently in the M3U Maker.") },
            confirmButton = {
                TextButton(onClick = { onClearAll(); confirmClear = false }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }

    if (showBulkGroupDialog) {
        AlertDialog(
            onDismissRequest = { showBulkGroupDialog = false },
            title = { Text("Set Group for All") },
            text = {
                OutlinedTextField(
                    value = bulkGroup,
                    onValueChange = { bulkGroup = it },
                    label = { Text("Group Title") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { onBulkGroup(bulkGroup); showBulkGroupDialog = false }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkGroupDialog = false }) { Text("Cancel") }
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
            .testTag("maker_screen"),
    ) {
        // Add Channel card
        item(key = "add_form") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Add Channel", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Stream URL (http/https)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = logo, onValueChange = { logo = it }, label = { Text("Logo URL") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onAddItem(title, url, group, logo)
                            title = ""
                            url = ""
                            logo = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Playlist")
                    }
                }
            }
        }

        // Import card
        item(key = "import") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Import Existing M3U", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = importUrl,
                            onValueChange = { importUrl = it },
                            label = { Text("M3U URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { onImportUrl(importUrl); importUrl = "" }) {
                            Text("Fetch")
                        }
                    }
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("Or paste #EXTINF text") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onImportText(pasteText); pasteText = "" }, modifier = Modifier.weight(1f)) {
                            Text("Import Paste")
                        }
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("text/*", "application/x-mpegURL", "application/vnd.apple.mpegurl", "*/*")) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick File")
                        }
                    }
                }
            }
        }

        // Workbench tools
        item(key = "tools") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedButton(onClick = onAutoFillLogos, enabled = items.isNotEmpty()) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-Logos")
                    }
                }
                item {
                    OutlinedButton(onClick = { onDeduplicate(false) }, enabled = items.isNotEmpty()) {
                        Text("Dedupe URL")
                    }
                }
                item {
                    OutlinedButton(onClick = { onDeduplicate(true) }, enabled = items.isNotEmpty()) {
                        Text("Dedupe Title")
                    }
                }
                item {
                    OutlinedButton(onClick = { showBulkGroupDialog = true }, enabled = items.isNotEmpty()) {
                        Text("Bulk Group")
                    }
                }
                item {
                    OutlinedButton(onClick = { onCopy("M3U Playlist", m3uPreview) }, enabled = items.isNotEmpty()) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                }
                item {
                    Button(
                        onClick = { onShare("streamx_custom.m3u", m3uPreview) },
                        enabled = items.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export")
                    }
                }
            }
        }

        // Items header
        item(key = "list_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Workspace (${items.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (items.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Clear All", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item(key = "empty") {
                StateNoticeBox(
                    icon = Icons.Rounded.PlaylistAdd,
                    title = "Playlist is empty",
                    message = "Add channels manually or import an M3U file, URL, or pasted text above.",
                )
            }
        } else {
            items(items, key = { it.rowId }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.glassFill)
                        .border(0.7.dp, ext.glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${item.groupTitle} · ${if (item.logo.isNotBlank()) "Logo OK" else "No logo"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                            maxLines = 1,
                        )
                    }
                    IconButton(onClick = {
                        onPlayItem(
                            MediaItem(
                                id = "mk_${item.rowId}",
                                kind = MediaKind.TV,
                                title = item.title,
                                url = item.url,
                                logo = item.logo,
                                group = item.groupTitle,
                            ),
                        )
                    }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview stream", tint = ext.crimsonHi)
                    }
                    IconButton(onClick = { onDeleteItem(item.rowId) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete channel", tint = ext.mutedText)
                    }
                }
            }
        }
    }
}
