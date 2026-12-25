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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchInfo
import com.example.data.model.StandingRow
import com.example.data.parser.StreamXParsers
import com.example.ui.ScoresUiState
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiveDot
import com.example.ui.components.ShimmerBox
import com.example.ui.components.StateNoticeBox
import com.example.ui.components.StreamXBadge
import com.example.ui.theme.StreamXTheme

@Composable
fun LiveScoresScreen(
    state: ScoresUiState,
    followedTeams: Set<String>,
    contentPadding: PaddingValues,
    onSelectLeague: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onToggleFollowTeam: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val ext = StreamXTheme.colors
    var leagueDropdownOpen by remember { mutableStateOf(false) }
    val selectedLeagueObj = state.leagues.firstOrNull { it.slug == state.selectedLeague }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_scores_screen"),
    ) {
        // League quick-pick row
        item(key = "league_strip") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.leagues.take(10), key = { it.slug }) { league ->
                    LeagueLogoChip(
                        league = league,
                        selected = league.slug == state.selectedLeague,
                        onClick = { onSelectLeague(league.slug) },
                    )
                }
            }
        }

        // League dropdown + refresh
        item(key = "controls") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ext.glassFill)
                                .border(0.8.dp, ext.glassBorder, RoundedCornerShape(14.dp))
                                .clickable { leagueDropdownOpen = true }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = selectedLeagueObj?.name ?: "Select League",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Pick league")
                        }
                        DropdownMenu(
                            expanded = leagueDropdownOpen,
                            onDismissRequest = { leagueDropdownOpen = false },
                        ) {
                            state.leagues.forEach { lg ->
                                DropdownMenuItem(
                                    text = { Text(lg.name) },
                                    onClick = {
                                        onSelectLeague(lg.slug)
                                        leagueDropdownOpen = false
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh scores")
                    }
                }

                // Segmented tabs
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf("live" to "Live", "fixtures" to "Fixtures", "results" to "Results", "table" to "Table")
                    items(tabs) { (id, label) ->
                        FilterChip(
                            selected = state.selectedTab == id,
                            onClick = { onSelectTab(id) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.crimson,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                if (state.updatedAt > 0L) {
                    Text(
                        text = "Updated ${StreamXParsers.formatAgo(state.updatedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.dimText,
                    )
                }
            }
        }

        when {
            state.isLoading -> {
                items(4) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(110.dp),
                        shape = RoundedCornerShape(18.dp),
                    )
                }
            }
            state.error != null -> {
                item(key = "error") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        StateNoticeBox(
                            icon = Icons.Rounded.SportsSoccer,
                            title = "Scores unavailable",
                            message = state.error,
                            isError = true,
                            onRetry = onRefresh,
                        )
                    }
                }
            }
            state.selectedTab == "table" -> {
                if (state.standings.isEmpty()) {
                    item(key = "no_table") {
                        Box(modifier = Modifier.padding(16.dp)) {
                            StateNoticeBox(
                                icon = Icons.Rounded.SportsSoccer,
                                title = "No standings available",
                                message = "Standings are not published for this competition right now.",
                                onRetry = onRefresh,
                            )
                        }
                    }
                } else {
                    item(key = "standings_card") {
                        StandingsTableCard(
                            rows = state.standings,
                            followedTeams = followedTeams,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
            state.matches.isEmpty() -> {
                item(key = "empty_matches") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        StateNoticeBox(
                            icon = Icons.Rounded.SportsSoccer,
                            title = "No matches found",
                            message = "Try switching tabs (Fixtures, Results, or Table) or picking another league.",
                            onRetry = onRefresh,
                        )
                    }
                }
            }
            else -> {
                items(state.matches, key = { it.id }) { match ->
                    MatchCard(
                        match = match,
                        homeFollowed = followedTeams.any { it.equals(match.home.name, true) },
                        awayFollowed = followedTeams.any { it.equals(match.away.name, true) },
                        onToggleFollow = onToggleFollowTeam,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LeagueLogoChip(
    league: LeagueInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ext = StreamXTheme.colors
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ext.crimson.copy(alpha = 0.22f) else ext.glassFill)
            .border(
                width = if (selected) 1.4.dp else 0.7.dp,
                color = if (selected) ext.crimson else ext.glassBorder,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center,
        ) {
            if (league.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = league.logoUrl,
                    contentDescription = league.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                )
            } else {
                Icon(Icons.Rounded.SportsSoccer, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = league.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onBackground else ext.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MatchCard(
    match: MatchInfo,
    homeFollowed: Boolean,
    awayFollowed: Boolean,
    onToggleFollow: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    GlassSurface(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header row: status + venue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (match.isLive) {
                    StreamXBadge(
                        text = match.clock.ifBlank { match.detail.ifBlank { "LIVE" } },
                        backgroundColor = ext.liveGreen.copy(alpha = 0.2f),
                        contentColor = ext.liveGreen,
                        borderColor = ext.liveGreen.copy(alpha = 0.5f),
                        leadingDotColor = ext.liveGreen,
                    )
                } else {
                    StreamXBadge(
                        text = match.detail.ifBlank { if (match.isFinished) "FT" else "Scheduled" },
                    )
                }
                if (match.venue.isNotBlank()) {
                    Text(
                        text = match.venue,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.dimText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            // Score row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Home team
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeamBadge(match.home.logo, match.home.name)
                    Text(
                        text = match.home.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (match.home.winner) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    FormDots(match.home.form)
                }

                // Score center
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    val hasScore = match.home.score.isNotBlank() || match.away.score.isNotBlank()
                    Text(
                        text = if (hasScore) "${match.home.score.ifBlank { "0" }} – ${match.away.score.ifBlank { "0" }}" else "VS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (match.isLive) ext.liveGreen else MaterialTheme.colorScheme.onBackground,
                    )
                    if (match.isLive) {
                        Spacer(modifier = Modifier.height(2.dp))
                        LiveDot(color = ext.liveGreen, size = 6.dp)
                    }
                }

                // Away team
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeamBadge(match.away.logo, match.away.name)
                    Text(
                        text = match.away.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (match.away.winner) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    FormDots(match.away.form)
                }
            }

            // Events
            if (match.events.isNotEmpty()) {
                HorizontalDivider(color = ext.glassBorder)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    match.events.take(4).forEach { ev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = ev.clock,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ev.isGoal) ext.liveGreen else ext.gold,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(
                                text = ev.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Follow buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FollowTeamChip(match.home.name, homeFollowed) { onToggleFollow(match.home.name) }
                FollowTeamChip(match.away.name, awayFollowed) { onToggleFollow(match.away.name) }
            }
        }
    }
}

@Composable
private fun TeamBadge(logoUrl: String, name: String) {
    val ext = StreamXTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (ext.isLight) Color.White else Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
            )
        } else {
            Text(
                text = StreamXParsers.initials(name),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FormDots(form: String) {
    val ext = StreamXTheme.colors
    if (form.isBlank()) return
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        form.takeLast(5).forEach { ch ->
            val col = when (ch.uppercaseChar()) {
                'W' -> ext.liveGreen
                'D' -> ext.gold
                'L' -> MaterialTheme.colorScheme.error
                else -> ext.dimText
            }
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(col),
            )
        }
    }
}

@Composable
private fun FollowTeamChip(name: String, followed: Boolean, onClick: () -> Unit) {
    val ext = StreamXTheme.colors
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (followed) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
            contentDescription = if (followed) "Unfollow $name" else "Follow $name",
            tint = if (followed) ext.gold else ext.dimText,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = if (followed) "Following" else "Follow",
            style = MaterialTheme.typography.labelSmall,
            color = if (followed) ext.gold else ext.dimText,
        )
    }
}

@Composable
private fun StandingsTableCard(
    rows: List<StandingRow>,
    followedTeams: Set<String>,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    GlassSurface(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = ext.dimText, modifier = Modifier.width(26.dp))
                Text("Club", style = MaterialTheme.typography.labelSmall, color = ext.dimText, modifier = Modifier.weight(1f))
                Text("P", style = MaterialTheme.typography.labelSmall, color = ext.dimText, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                Text("GD", style = MaterialTheme.typography.labelSmall, color = ext.dimText, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                Text("PTS", style = MaterialTheme.typography.labelSmall, color = ext.dimText, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
            }
            HorizontalDivider(color = ext.glassBorder)
            rows.forEach { row ->
                val isFollowed = followedTeams.any { row.teamName.contains(it, ignoreCase = true) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isFollowed) ext.gold.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${row.rank}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (row.rank <= 4) ext.liveGreen else ext.mutedText,
                        modifier = Modifier.width(26.dp),
                    )
                    if (row.teamLogo.isNotBlank()) {
                        AsyncImage(
                            model = row.teamLogo,
                            contentDescription = row.teamName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = row.teamName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isFollowed) FontWeight.Bold else FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(row.played, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                    Text(row.goalDiff, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                    Text(row.points, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                }
                HorizontalDivider(color = ext.glassBorder.copy(alpha = 0.45f))
            }
        }
    }
}
