package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.MediaItem
import com.example.data.model.SeriesShow
import com.example.data.network.LogoResolver
import com.example.data.parser.StreamXParsers
import com.example.ui.TmdbState
import com.example.ui.theme.StreamXTheme

@Composable
fun PosterCard(
    item: MediaItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    val ext = StreamXTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(ext.glassFill)
                .border(0.75.dp, ext.glassBorder, shape),
        ) {
            if (item.logo.isNotBlank()) {
                AsyncImage(
                    model = item.logo,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ext.crimsonDeep.copy(alpha = 0.45f), ext.surfaceElev),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = StreamXParsers.initials(item.title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    ),
            )

            val label = badgeText ?: when {
                item.isFresh -> "NEW"
                item.lang.isNotBlank() -> item.lang.uppercase()
                else -> null
            }
            if (label != null) {
                Surface(
                    color = if (label == "NEW") ext.crimson else Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("fav_${item.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) "Remove from My List" else "Save to My List",
                        tint = if (isFavorite) ext.gold else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.group,
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SeriesCard(
    show: SeriesShow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(ext.glassFill)
                .border(0.75.dp, ext.glassBorder, shape),
        ) {
            if (show.logo.isNotBlank()) {
                AsyncImage(
                    model = show.logo,
                    contentDescription = show.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ext.infoBlue.copy(alpha = 0.32f), ext.surfaceElev),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = StreamXParsers.initials(show.title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                contentColor = Color.White,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
            ) {
                Text(
                    text = "${show.episodeCount} EP",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (show.seasonNumbers.size > 1) {
                Surface(
                    color = ext.crimson,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "${show.seasonNumbers.size} S",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = show.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (show.seasonNumbers.size == 1) "Season ${show.seasonNumbers.first()}" else "${show.seasonNumbers.size} Seasons",
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText,
            maxLines = 1,
        )
    }
}

@Composable
fun ChannelLogoImage(
    item: MediaItem,
    logosReady: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val resolvedUrl = remember(item.id, item.logo, logosReady) {
        item.logo.ifBlank { if (logosReady) LogoResolver.findLogo(item) else "" }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (ext.isLight) Color.White else Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        if (resolvedUrl.isNotBlank()) {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        } else {
            Text(
                text = StreamXParsers.initials(item.title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ChannelTile(
    item: MediaItem,
    isFavorite: Boolean,
    logosReady: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(ext.glassFill)
            .border(0.75.dp, ext.glassBorder, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f),
            ) {
                ChannelLogoImage(
                    item = item,
                    logosReady = logosReady,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.isLivePriority) {
                    StreamXBadge(
                        text = "LIVE",
                        backgroundColor = ext.liveGreen.copy(alpha = 0.2f),
                        contentColor = ext.liveGreen,
                        borderColor = ext.liveGreen.copy(alpha = 0.55f),
                        leadingDotColor = ext.liveGreen,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = item.group,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Save channel",
                tint = if (isFavorite) ext.gold else ext.mutedText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun ChannelRow(
    item: MediaItem,
    isFavorite: Boolean,
    logosReady: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ext.glassFill)
            .border(0.75.dp, ext.glassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChannelLogoImage(
            item = item,
            logosReady = logosReady,
            modifier = Modifier.size(56.dp, 40.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.isLivePriority) {
                    LiveDot(color = ext.liveGreen, size = 7.dp)
                }
            }
            Text(
                text = item.group,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Save channel",
                tint = if (isFavorite) ext.gold else ext.mutedText,
            )
        }
    }
}

@Composable
fun CategoryTile(
    name: String,
    count: Int,
    imageUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .aspectRatio(16f / 11f)
            .clip(shape)
            .background(ext.glassFill)
            .border(0.75.dp, ext.glassBorder, shape)
            .clickable(onClick = onClick),
    ) {
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.8f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$count titles",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
fun PagerBar(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (totalPages <= 1) return
    val ext = StreamXTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onPrev,
            enabled = currentPage > 1,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page")
            Text("Prev")
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = "Page $currentPage of $totalPages",
            style = MaterialTheme.typography.labelLarge,
            color = ext.mutedText,
        )
        Spacer(modifier = Modifier.width(16.dp))
        OutlinedButton(
            onClick = onNext,
            enabled = currentPage < totalPages,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Text("Next")
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovieDetailSheet(
    item: MediaItem,
    isFavorite: Boolean,
    hasTmdbKey: Boolean,
    tmdbState: TmdbState,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = StreamXTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.surfaceElev,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ext.glassFill),
            ) {
                if (item.logo.isNotBlank()) {
                    AsyncImage(
                        model = item.logo,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StreamXBadge(
                        text = StreamXParsers.formatFormatTag(item.url),
                        backgroundColor = ext.crimson,
                        contentColor = Color.White,
                        borderColor = Color.Transparent,
                    )
                    StreamXBadge(
                        text = item.group,
                        backgroundColor = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Now", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) "Saved" else "Save",
                        tint = if (isFavorite) ext.gold else MaterialTheme.colorScheme.onBackground,
                    )
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share")
                }
            }

            // TMDB Enrichment Panel
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Movie Info & Ratings",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    when {
                        !hasTmdbKey -> {
                            Text(
                                text = "Add a free TMDB API key in Settings to show ratings, synopsis, cast, and reviews.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                            TextButton(onClick = onOpenSettings) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Settings")
                            }
                        }
                        tmdbState.isLoading && tmdbState.itemId == item.id -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Looking up TMDB details…", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                        tmdbState.info != null && tmdbState.itemId == item.id -> {
                            val info = tmdbState.info
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                info.rating?.let { r ->
                                    StreamXBadge(
                                        text = "$r (${info.votes})",
                                        backgroundColor = ext.gold.copy(alpha = 0.16f),
                                        contentColor = ext.gold,
                                        borderColor = ext.gold.copy(alpha = 0.4f),
                                        leadingIcon = Icons.Rounded.Star,
                                    )
                                }
                                if (info.year.isNotBlank()) StreamXBadge(text = info.year)
                                if (info.runtime > 0) StreamXBadge(text = "${info.runtime} min")
                                if (info.language.isNotBlank()) StreamXBadge(text = info.language)
                                info.genres.forEach { StreamXBadge(text = it) }
                            }
                            if (info.tagline.isNotBlank()) {
                                Text(
                                    text = "“${info.tagline}”",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.crimsonHi,
                                )
                            }
                            if (info.overview.isNotBlank()) {
                                Text(
                                    text = info.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (info.director.isNotBlank()) {
                                Text(
                                    text = "Director: ${info.director}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            if (info.cast.isNotEmpty()) {
                                Text(
                                    text = "Cast: ${info.cast.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            if (info.topReviewText.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.glassFill)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Review · ${info.topReviewAuthor}${if (info.topReviewRating.isNotBlank()) " (${info.topReviewRating}/10)" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = info.topReviewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = tmdbState.error ?: "No extra TMDB metadata available for this title.",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailSheet(
    show: SeriesShow,
    onPlayEpisode: (MediaItem, List<MediaItem>, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = StreamXTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSeason by remember(show.id) { mutableIntStateOf(show.seasonNumbers.firstOrNull() ?: 1) }
    val episodes = show.seasons[selectedSeason].orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.surfaceElev,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 108.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.glassFill),
                    contentAlignment = Alignment.Center,
                ) {
                    if (show.logo.isNotBlank()) {
                        AsyncImage(
                            model = show.logo,
                            contentDescription = show.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = ext.mutedText)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = show.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${show.seasonNumbers.size} Season(s) · ${show.episodeCount} Episodes",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (episodes.isNotEmpty()) {
                        Button(
                            onClick = { onPlayEpisode(episodes.first(), episodes, selectedSeason) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("series_play_first"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play S$selectedSeason E1")
                        }
                    }
                }
            }

            if (show.seasonNumbers.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(show.seasonNumbers) { s ->
                        FilterChip(
                            selected = s == selectedSeason,
                            onClick = { selectedSeason = s },
                            label = { Text("Season $s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.crimson,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }

            Text(
                text = "Episodes",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            episodes.forEachIndexed { idx, ep ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.glassFill)
                        .border(0.7.dp, ext.glassBorder, RoundedCornerShape(12.dp))
                        .clickable { onPlayEpisode(ep, episodes, selectedSeason) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ext.crimson.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${if (ep.episodeNumber > 0) ep.episodeNumber else idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.crimsonHi,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ep.episodeName.ifBlank { ep.title },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "S${ep.seasonNumber} · ${StreamXParsers.formatFormatTag(ep.url)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = ext.crimsonHi,
                    )
                }
            }
        }
    }
}
