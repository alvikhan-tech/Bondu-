package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.SiteCheckerState
import com.example.ui.components.GlassSurface
import com.example.ui.theme.StreamXTheme

@Composable
fun ToolsScreen(
    siteCheckerState: SiteCheckerState,
    contentPadding: PaddingValues,
    onCheckSites: (String) -> Unit,
    onPlayDirectUrl: (url: String, title: String) -> Unit,
) {
    val ext = StreamXTheme.colors
    val context = LocalContext.current
    var domainsInput by remember { mutableStateOf("google.com, github.com, iptv-org.github.io") }
    var mapsQuery by remember { mutableStateOf("") }
    var directUrl by remember { mutableStateOf("") }
    var directTitle by remember { mutableStateOf("") }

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
            .testTag("tools_screen"),
    ) {
        // Direct Stream / Video URL Player
        item(key = "direct_play") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SmartDisplay, contentDescription = null, tint = ext.crimsonHi)
                        Text("Direct Stream Player", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Play any direct HLS (.m3u8), MP4, MKV, or TS link right inside StreamX.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    OutlinedTextField(
                        value = directTitle,
                        onValueChange = { directTitle = it },
                        label = { Text("Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = directUrl,
                        onValueChange = { directUrl = it },
                        label = { Text("Stream URL (https://…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onPlayDirectUrl(directUrl, directTitle) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Stream")
                    }
                }
            }
        }

        // Website Status Checker
        item(key = "site_checker") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = ext.infoBlue)
                        Text("Website Status Checker", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Measure live reachability, HTTP code, and latency for one or more domains.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    OutlinedTextField(
                        value = domainsInput,
                        onValueChange = { domainsInput = it },
                        label = { Text("Domains (comma or newline separated)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onCheckSites(domainsInput) },
                        enabled = !siteCheckerState.isChecking,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (siteCheckerState.isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking…")
                        } else {
                            Text("Check Status")
                        }
                    }
                    if (siteCheckerState.results.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            siteCheckerState.results.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.glassFill)
                                        .border(0.7.dp, ext.glassBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (res.reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (res.reachable) ext.liveGreen else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.host, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (res.reachable) "HTTP ${res.statusCode} · ${res.latencyMs}ms" else (res.error.ifBlank { "Unreachable" }),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Maps Launcher
        item(key = "maps") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = ext.liveGreen)
                        Text("Quick Maps Search", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = mapsQuery,
                        onValueChange = { mapsQuery = it },
                        label = { Text("Search place, city, or stadium") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            val q = mapsQuery.trim().ifBlank { "Stadium" }
                            val uri = Uri.parse("geo:0,0?q=${Uri.encode(q)}")
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            runCatching { context.startActivity(intent) }.onFailure {
                                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${Uri.encode(q)}"))
                                runCatching { context.startActivity(web) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open in Maps")
                    }
                }
            }
        }
    }
}
