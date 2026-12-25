package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ContinueWatchingEntity
import com.example.data.local.FavoriteEntity
import com.example.data.model.AppDestination
import com.example.data.model.LoadStatus
import com.example.data.model.MediaItem
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistState
import com.example.data.model.SeriesShow
import com.example.data.model.SeriesState
import com.example.data.model.TapmadEvent
import com.example.data.parser.StreamXParsers
import com.example.data.repository.EventsState
import com.example.ui.components.CategoryTile
import com.example.ui.components.ChannelTile
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeriesCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.StateNoticeBox
import com.example.ui.components.StreamXBadge
import com.example.ui.theme.StreamXTheme
import kotlinx.coroutines.delay
import java.util.Calendar

private sealed interface HeroSlide {
    val id: String
    val title: String
    val subtitle: String
    val imageUrl: String
    val badge: String
    val isLive: Boolean

    data class EventSlide(val event: TapmadEvent) : HeroSlide {
        override val id: String = "ev_${event.id}"
        override val title: String = event.title
        override val subtitle: String = listOf(event.stage, event.category).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Live Sports" }
        override val imageUrl: String = event.thumbnail
        override val badge: String = if (event.isLive) "LIVE MATCH" else "UPCOMING"
        override val isLive: Boolean = event.isLive
    }

    data class MovieSlide(val item: MediaItem) : HeroSlide {
        override val id: String = "mv_${item.id}"
        override val title: String = item.title
        override val subtitle: String = item.group
        override val imageUrl: String = item.logo
        override val badge: String = if (item.isFresh) "NEW RELEASE" else "FEATURED"
        override val isLive: Boolean = false
    }
}

private val majorFootballTeams = listOf(
    "barcelona", "real madrid", "manchester", "arsenal", "liverpool", "chelsea",
    "psg", "paris", "bayern", "juventus", "milan", "inter", "atletico", "dortmund", "tottenham",
)

@Composable
fun HomeScreen(
    moviesState: PlaylistState,
    tvState: PlaylistState,
    seriesState: SeriesState,
    eventsState: EventsState,
    continueWatching: List<ContinueWatchingEntity>,
    favorites: List<FavoriteEntity>,
    favoriteIds: Set<String>,
    logosReady: Boolean,
    contentPadding: PaddingValues,
    onNavigate: (AppDestination) -> Unit,
    onOpenMovieCategory: (String) -> Unit,
    onMovieClick: (MediaItem) -> Unit,
    onPlayMovie: (MediaItem, List<MediaItem>) -> Unit,
    onPlayChannel: (MediaItem, List<MediaItem>) -> Unit,
    onPlayEvent: (TapmadEvent) -> Unit,
    onResumeItem: (ContinueWatchingEntity) -> Unit,
    onSeriesClick: (SeriesShow) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onRefreshAll: () -> Unit,
) {
    val ext = StreamXTheme.colors

    val heroSlides = remember(eventsState.events, moviesState.items) {
        val out = mutableListOf<HeroSlide>()
        val liveFootball = eventsState.events.filter { ev ->
            val genre = "${ev.sportGenre} ${ev.category} ${ev.title}".lowercase()
            val isCricket = genre.contains("cricket")
            val isFootball = genre.contains("football") || genre.contains("soccer") || genre.contains("laliga") || genre.contains("uefa") || genre.contains("premier")
            val isMajor = majorFootballTeams.any { genre.contains(it) }
            ev.isLive && !isCricket && (isFootball || isMajor)
        }.take(3)
        liveFootball.forEach { out.add(HeroSlide.EventSlide(it)) }

        val withArt = moviesState.items.filter { it.logo.isNotBlank() }
        if (withArt.isNotEmpty()) {
            val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val start = (daySeed * 7) % withArt.size
            val picked = (0 until minOf(5, withArt.size)).map { idx ->
                withArt[(start + idx * 3) % withArt.size]
            }.distinctBy { it.id }
            picked.forEach { out.add(HeroSlide.MovieSlide(it)) }
        }
        out
    }

    var heroIndex by remember(heroSlides.size) { mutableIntStateOf(0) }
    LaunchedEffect(heroSlides.size) {
        if (heroSlides.size > 1) {
            while (true) {
                delay(6000L)
                heroIndex = (heroIndex + 1) % heroSlides.size
            }
        }
    }

    val featuredMovies = remember(moviesState.items) { moviesState.items.take(16) }
    val recentMovies = remember(moviesState.items) {
        val fresh = moviesState.items.filter { it.isFresh }
        if (fresh.size >= 6) fresh.take(14) else moviesState.items.drop(16).take(14)
    }
    val categoryTiles = remember(moviesState.groups, moviesState.items) {
        moviesState.groups.take(6).map { gc ->
            val sampleArt = moviesState.items.firstOrNull { it.group == gc.name && it.logo.isNotBlank() }?.logo.orEmpty()
            Triple(gc.name, gc.count, sampleArt)
        }
    }
    val liveTvPreview = remember(tvState.items) { tvState.items.take(14) }
    val seriesPreview = remember(seriesState.shows) { seriesState.shows.take(14) }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
    ) {
        // Hero Banner
        item(key = "hero") {
            if (heroSlides.isEmpty()) {
                if (moviesState.status == LoadStatus.LOADING || moviesState.status == LoadStatus.IDLE) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .aspectRatio(16f / 10f),
                        shape = RoundedCornerShape(24.dp),
                    )
                } else {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        StateNoticeBox(
                            icon = Icons.Rounded.WifiOff,
                            title = "Welcome to StreamX",
                            message = moviesState.error ?: "Tap Retry to download the latest movies, series, and live TV playlists.",
                            isError = moviesState.status == LoadStatus.ERROR,
                            onRetry = onRefreshAll,
                        )
                    }
                }
            } else {
                val slide = heroSlides[heroIndex.coerceIn(0, heroSlides.lastIndex)]
                HeroBannerCard(
                    slide = slide,
                    totalSlides = heroSlides.size,
                    activeIndex = heroIndex.coerceIn(0, heroSlides.lastIndex),
                    isFavorite = slide is HeroSlide.MovieSlide && favoriteIds.contains(slide.item.id),
                    onSelectIndex = { heroIndex = it },
                    onPlay = {
                        when (slide) {
                            is HeroSlide.EventSlide -> onPlayEvent(slide.event)
                            is HeroSlide.MovieSlide -> onPlayMovie(slide.item, moviesState.items)
                        }
                    },
                    onDetails = {
                        when (slide) {
                            is HeroSlide.EventSlide -> onNavigate(AppDestination.SCORES)
                            is HeroSlide.MovieSlide -> onMovieClick(slide.item)
                        }
                    },
                    onToggleFavorite = {
                        if (slide is HeroSlide.MovieSlide) onToggleFavorite(slide.item)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        // Quick action pills
        item(key = "quick_pills") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    QuickActionPill(
                        label = "Live Scores",
                        icon = Icons.Rounded.SportsSoccer,
                        accent = ext.liveGreen,
                        onClick = { onNavigate(AppDestination.SCORES) },
                    )
                }
                item {
                    QuickActionPill(
                        label = "My List (${favorites.size})",
                        icon = Icons.Rounded.Bookmark,
                        accent = ext.gold,
                        onClick = { onNavigate(AppDestination.MY_LIST) },
                    )
                }
                item {
                    QuickActionPill(
                        label = "Xtream",
                        icon = Icons.Rounded.PlayArrow,
                        accent = ext.infoBlue,
                        onClick = { onNavigate(AppDestination.XTREAM) },
                    )
                }
                item {
                    QuickActionPill(
                        label = "M3U Maker",
                        icon = Icons.Rounded.Info,
                        accent = ext.crimsonHi,
                        onClick = { onNavigate(AppDestination.MAKER) },
                    )
                }
            }
        }

        // Continue Watching
        if (continueWatching.isNotEmpty()) {
            item(key = "cw_header") {
                SectionHeader(
                    title = "Continue Watching",
                    actionLabel = "See All",
                    onAction = { onNavigate(AppDestination.MY_LIST) },
                )
            }
            item(key = "cw_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(continueWatching.take(10), key = { it.id }) { entity ->
                        ContinueWatchingCard(
                            entity = entity,
                            onClick = { onResumeItem(entity) },
                        )
                    }
                }
            }
        }

        // Featured Movies
        item(key = "feat_header") {
            SectionHeader(
                title = "Featured Movies",
                actionLabel = "Browse All",
                onAction = { onNavigate(AppDestination.MOVIES) },
            )
        }
        item(key = "feat_row") {
            if (featuredMovies.isEmpty() && moviesState.status == LoadStatus.LOADING) {
                ShimmerRow(cardWidth = 126.dp, aspect = 2f / 3f)
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(featuredMovies, key = { it.id }) { item ->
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

        // Browse by Category
        if (categoryTiles.isNotEmpty()) {
            item(key = "cat_header") {
                SectionHeader(
                    title = "Browse by Category",
                    actionLabel = "All Movies",
                    onAction = { onNavigate(AppDestination.MOVIES) },
                )
            }
            item(key = "cat_grid") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    categoryTiles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { (name, count, img) ->
                                CategoryTile(
                                    name = name,
                                    count = count,
                                    imageUrl = img,
                                    onClick = { onOpenMovieCategory(name) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Series Row
        item(key = "series_header") {
            SectionHeader(
                title = "Popular Series",
                actionLabel = "See All",
                onAction = { onNavigate(AppDestination.SERIES) },
            )
        }
        item(key = "series_row") {
            if (seriesPreview.isEmpty() && seriesState.status == LoadStatus.LOADING) {
                ShimmerRow(cardWidth = 126.dp, aspect = 2f / 3f)
            } else if (seriesPreview.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(seriesPreview, key = { it.id }) { show ->
                        SeriesCard(
                            show = show,
                            onClick = { onSeriesClick(show) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        // Live TV Preview
        item(key = "tv_header") {
            SectionHeader(
                title = "Live TV Channels",
                actionLabel = "Open Guide",
                onAction = { onNavigate(AppDestination.LIVE_TV) },
            )
        }
        item(key = "tv_row") {
            if (liveTvPreview.isEmpty() && tvState.status == LoadStatus.LOADING) {
                ShimmerRow(cardWidth = 148.dp, aspect = 1.2f)
            } else if (liveTvPreview.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(liveTvPreview, key = { it.id }) { ch ->
                        ChannelTile(
                            item = ch,
                            isFavorite = favoriteIds.contains(ch.id),
                            logosReady = logosReady,
                            onClick = { onPlayChannel(ch, tvState.items) },
                            onToggleFavorite = { onToggleFavorite(ch) },
                            modifier = Modifier.width(152.dp),
                        )
                    }
                }
            }
        }

        // Recently Listed
        if (recentMovies.isNotEmpty()) {
            item(key = "recent_header") {
                SectionHeader(title = "Recently Listed")
            }
            item(key = "recent_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recentMovies, key = { it.id }) { item ->
                        PosterCard(
                            item = item,
                            isFavorite = favoriteIds.contains(item.id),
                            onClick = { onMovieClick(item) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            modifier = Modifier.width(122.dp),
                        )
                    }
                }
            }
        }

        // My List Preview
        if (favorites.isNotEmpty()) {
            item(key = "mylist_header") {
                SectionHeader(
                    title = "My List",
                    actionLabel = "Manage",
                    onAction = { onNavigate(AppDestination.MY_LIST) },
                )
            }
            item(key = "mylist_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(favorites.take(12), key = { it.id }) { fav ->
                        val item = MediaItem(
                            id = fav.id,
                            kind = MediaKind.fromValue(fav.kind),
                            title = fav.title,
                            url = fav.url,
                            logo = fav.logo,
                            group = fav.groupTitle,
                        )
                        PosterCard(
                            item = item,
                            isFavorite = true,
                            onClick = {
                                if (item.kind == MediaKind.TV) onPlayChannel(item, tvState.items.ifEmpty { listOf(item) })
                                else onMovieClick(item)
                            },
                            onToggleFavorite = { onToggleFavorite(item) },
                            modifier = Modifier.width(118.dp),
                        )
                    }
                }
            }
        }

        // Status footer
        item(key = "footer") {
            val stats = buildList {
                if (moviesState.items.isNotEmpty()) add("${moviesState.items.size} movies")
                if (seriesState.shows.isNotEmpty()) add("${seriesState.shows.size} series")
                if (tvState.items.isNotEmpty()) add("${tvState.items.size} channels")
                if (moviesState.updatedAt > 0L) add("updated ${StreamXParsers.formatAgo(moviesState.updatedAt)}")
            }.joinToString(" · ")
            if (stats.isNotBlank()) {
                Text(
                    text = stats,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.dimText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    slide: HeroSlide,
    totalSlides: Int,
    activeIndex: Int,
    isFavorite: Boolean,
    onSelectIndex: (Int) -> Unit,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 11f)
            .clip(shape)
            .background(ext.surfaceElev)
            .border(0.9.dp, ext.glassBorder, shape),
    ) {
        Crossfade(targetState = slide, animationSpec = tween(450), label = "hero_crossfade") { s ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (s.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = s.imageUrl,
                        contentDescription = s.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ext.crimsonDeep.copy(alpha = 0.65f), ext.surfaceElev),
                                ),
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Black.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StreamXBadge(
                        text = s.badge,
                        backgroundColor = if (s.isLive) ext.liveGreen.copy(alpha = 0.9f) else ext.crimson,
                        contentColor = Color.White,
                        borderColor = Color.Transparent,
                        leadingDotColor = if (s.isLive) Color.White else null,
                    )
                    Text(
                        text = s.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = s.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onPlay,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_play_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (s.isLive) "Watch Live" else "Play", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onDetails,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                if (s is HeroSlide.EventSlide) Icons.Rounded.SportsSoccer else Icons.Rounded.Info,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (s is HeroSlide.EventSlide) "Scores" else "Details")
                        }
                        if (s is HeroSlide.MovieSlide) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                contentColor = if (isFavorite) ext.gold else Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(onClick = onToggleFavorite),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Save to My List",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pagination dots
        if (totalSlides > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(totalSlides) { idx ->
                    val selected = idx == activeIndex
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) ext.crimson else Color.White.copy(alpha = 0.45f))
                            .clickable { onSelectIndex(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(ext.glassFill)
            .border(0.8.dp, ext.glassBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun ContinueWatchingCard(
    entity: ContinueWatchingEntity,
    onClick: () -> Unit,
) {
    val ext = StreamXTheme.colors
    val progress = if (entity.durationMs > 0L) (entity.positionMs.toFloat() / entity.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ext.glassFill)
            .border(0.75.dp, ext.glassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(ext.surfaceElev),
        ) {
            if (entity.logo.isNotBlank()) {
                AsyncImage(
                    model = entity.logo,
                    contentDescription = entity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White)
            }
            LinearProgressIndicator(
                progress = { progress },
                color = ext.crimson,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter),
            )
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = entity.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${StreamXParsers.formatClock(entity.positionMs)} left off",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
            )
        }
    }
}

@Composable
private fun ShimmerRow(cardWidth: androidx.compose.ui.unit.Dp, aspect: Float) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(5) {
            ShimmerBox(
                modifier = Modifier
                    .width(cardWidth)
                    .aspectRatio(aspect),
            )
        }
    }
}
