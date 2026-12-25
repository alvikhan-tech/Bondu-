package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.FitMode
import com.example.data.model.MediaItem
import com.example.data.model.PlayerSession
import com.example.data.network.StreamXHttp
import com.example.data.parser.StreamXParsers
import com.example.ui.components.LiveDot
import com.example.ui.components.StreamXBadge
import com.example.ui.components.StreamXLogoMark
import com.example.ui.theme.StreamXTheme
import kotlinx.coroutines.delay

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(
    session: PlayerSession,
    allTvChannels: List<MediaItem>,
    allMovies: List<MediaItem>,
    fitMode: FitMode,
    lockLandscape: Boolean,
    autoplay: Boolean,
    onFitModeChange: (FitMode) -> Unit,
    onSwitchQueueItem: (Int) -> Unit,
    onSwitchExternalItem: (MediaItem, List<MediaItem>, Boolean) -> Unit,
    onNext: () -> Boolean,
    onPrevious: () -> Boolean,
    onSaveProgress: (MediaItem, Long, Long) -> Unit,
    onRequestPip: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val ext = StreamXTheme.colors
    val currentItem = session.currentItem

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var showDrawer by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var tempBoost2x by remember { mutableStateOf(false) }
    var sleepTimerMin by remember { mutableIntStateOf(0) }
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }

    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIcon by remember { mutableStateOf<String?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragBrightness by remember { mutableFloatStateOf(0.5f) }
    var dragVolume by remember { mutableFloatStateOf(0.5f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }

    val exoPlayer = remember(context) {
        val dataSourceFactory = OkHttpDataSource.Factory(StreamXHttp.client)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                playWhenReady = true
            }
    }

    // Keep screen awake, immersive bars, optional landscape lock
    DisposableEffect(activity, lockLandscape) {
        val window = activity?.window
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        if (lockLandscape && activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        dragBrightness = window?.attributes?.screenBrightness?.takeIf { it in 0f..1f } ?: 0.5f
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        dragVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol

        onDispose {
            val item = session.currentItem
            if (item != null && !session.isLiveChannel) {
                onSaveProgress(item, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (activity != null) {
                activity.requestedOrientation = prevOrientation
            }
            exoPlayer.release()
        }
    }

    // Player listener
    DisposableEffect(exoPlayer, currentItem?.id, autoplay) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    retryCount = 0
                }
                if (playbackState == Player.STATE_ENDED && autoplay && !session.isLiveChannel) {
                    onNext()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                if (retryCount < 2) {
                    retryCount++
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    hudText = "Reconnecting ($retryCount/2)…"
                } else {
                    isBuffering = false
                    errorMessage = error.localizedMessage ?: "Stream could not be played."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Load new media when item changes
    LaunchedEffect(currentItem?.url, currentItem?.id) {
        val item = currentItem ?: return@LaunchedEffect
        errorMessage = null
        isBuffering = true
        retryCount = 0
        positionMs = 0L
        durationMs = 0L
        val media3Item = Media3Item.fromUri(item.url)
        exoPlayer.setMediaItem(media3Item)
        exoPlayer.prepare()
        if (session.resumePositionMs > 5_000L && !session.isLiveChannel) {
            exoPlayer.seekTo(session.resumePositionMs)
        }
        exoPlayer.playWhenReady = true
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Apply playback speed including temporary 2x hold
    LaunchedEffect(playbackSpeed, tempBoost2x) {
        exoPlayer.setPlaybackSpeed(if (tempBoost2x) 2f else playbackSpeed)
    }

    // Position ticker & periodic progress save + sleep timer check
    LaunchedEffect(exoPlayer, currentItem?.id) {
        var tick = 0
        while (true) {
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                durationMs = if (dur == C.TIME_UNSET || dur < 0L) 0L else dur
                bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            }
            tick++
            if (tick % 10 == 0 && currentItem != null && !session.isLiveChannel && isPlaying) {
                onSaveProgress(currentItem, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            if (sleepDeadlineMs > 0L && System.currentTimeMillis() >= sleepDeadlineMs) {
                sleepDeadlineMs = 0L
                sleepTimerMin = 0
                exoPlayer.pause()
                hudText = "Sleep timer paused playback"
            }
            delay(500L)
        }
    }

    // Auto-hide controls & HUD
    LaunchedEffect(controlsVisible, isPlaying, showDrawer, showOptionsSheet) {
        if (controlsVisible && isPlaying && !showDrawer && !showOptionsSheet) {
            delay(4500L)
            controlsVisible = false
        }
    }
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1100L)
            hudText = null
            hudIcon = null
        }
    }

    BackHandler {
        when {
            showDrawer -> showDrawer = false
            showOptionsSheet -> showOptionsSheet = false
            controlsLocked -> controlsLocked = false
            else -> onClose()
        }
    }

    val resizeMode = when (fitMode) {
        FitMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        FitMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        FitMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        FitMode.RATIO_16_9, FitMode.RATIO_4_3, FitMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it },
    ) {
        // Video surface
        val ratioModifier = when (fitMode) {
            FitMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f).align(Alignment.Center)
            FitMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f).align(Alignment.Center)
            else -> Modifier.fillMaxSize()
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setKeepContentOnPlayerReset(true)
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = resizeMode
            },
            modifier = ratioModifier,
        )

        // Gesture layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlsLocked, session.isLiveChannel) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (controlsLocked || session.isLiveChannel) return@detectTapGestures
                            val isRight = offset.x > containerSize.width / 2f
                            val delta = if (isRight) 10_000L else -10_000L
                            val target = (exoPlayer.currentPosition + delta).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            hudIcon = if (isRight) "ff" else "rw"
                            hudText = if (isRight) "+10s" else "-10s"
                        },
                        onLongPress = {
                            if (!controlsLocked && !session.isLiveChannel) {
                                tempBoost2x = true
                                hudText = "2× Speed"
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (tempBoost2x) tempBoost2x = false
                        },
                    )
                }
                .pointerInput(controlsLocked) {
                    detectVerticalDragGestures { change, dragAmount ->
                        if (controlsLocked || containerSize.height <= 0) return@detectVerticalDragGestures
                        change.consume()
                        val delta = -dragAmount / (containerSize.height * 0.7f)
                        val isLeft = change.position.x < containerSize.width / 2f
                        if (isLeft) {
                            dragBrightness = (dragBrightness + delta).coerceIn(0.05f, 1f)
                            activity?.window?.let { w ->
                                val lp = w.attributes
                                lp.screenBrightness = dragBrightness
                                w.attributes = lp
                            }
                            hudIcon = "brightness"
                            hudText = "Brightness ${(dragBrightness * 100).toInt()}%"
                        } else {
                            dragVolume = (dragVolume + delta).coerceIn(0f, 1f)
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (dragVolume * maxVol).toInt(), 0)
                            hudIcon = "volume"
                            hudText = "Volume ${(dragVolume * 100).toInt()}%"
                        }
                    }
                },
        )

        // Buffering spinner
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = ext.crimson,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp),
                strokeWidth = 3.5.dp,
            )
        }

        // Gesture / status HUD pill
        AnimatedVisibility(
            visible = hudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.border(0.8.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (hudIcon) {
                        "brightness" -> Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        "volume" -> Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        "ff" -> Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        "rw" -> Icon(Icons.Rounded.FastRewind, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(hudText.orEmpty(), style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Error card
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xE614141F))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ext.crimsonHi,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = "Unable to play stream",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                errorMessage = null
                                retryCount = 0
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.crimson),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                        if (session.items.size > 1) {
                            OutlinedButton(onClick = { onNext() }) {
                                Text("Next", color = Color.White)
                            }
                        }
                        OutlinedButton(onClick = onClose) {
                            Text("Close", color = Color.White)
                        }
                    }
                }
            }
        }

        // Skip Intro chip for series
        if (session.seriesShow != null && !session.isLiveChannel && positionMs in 2_000L..120_000L && errorMessage == null) {
            Surface(
                color = Color.White.copy(alpha = 0.92f),
                contentColor = Color.Black,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 24.dp, bottom = 92.dp)
                    .clickable {
                        exoPlayer.seekTo((exoPlayer.currentPosition + 85_000L).coerceAtMost(durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE))
                    },
            ) {
                Text(
                    text = "Skip Intro ›",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }

        // Controls overlay
        AnimatedVisibility(
            visible = controlsVisible && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            ) {
                // Top bar
                if (!controlsLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StreamXLogoMark(size = 28.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = currentItem?.title ?: "StreamX Player",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (session.isLiveChannel) {
                                    StreamXBadge(
                                        text = "LIVE",
                                        backgroundColor = ext.crimson,
                                        contentColor = Color.White,
                                        borderColor = Color.Transparent,
                                        leadingDotColor = Color.White,
                                    )
                                }
                            }
                            Text(
                                text = currentItem?.let {
                                    if (session.seriesShow != null) "S${it.seasonNumber} E${it.episodeNumber} · ${session.seriesShow.title}"
                                    else it.group
                                }.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { showDrawer = true },
                            modifier = Modifier.testTag("player_drawer_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = "Open playlist", tint = Color.White)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            IconButton(onClick = onRequestPip) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("player_close_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close player", tint = Color.White)
                        }
                    }
                }

                // Center transport controls
                if (!controlsLocked) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        if (!session.isLiveChannel) {
                            IconButton(
                                onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    hudIcon = "rw"
                                    hudText = "-10s"
                                },
                            ) {
                                Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                        Surface(
                            color = ext.crimson.copy(alpha = 0.92f),
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(64.dp)
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                                .testTag("player_play_pause"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                        if (!session.isLiveChannel) {
                            IconButton(
                                onClick = {
                                    exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                                    hudIcon = "ff"
                                    hudText = "+10s"
                                },
                            ) {
                                Icon(Icons.Rounded.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                }

                // Bottom bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    if (!controlsLocked && !session.isLiveChannel && durationMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val displayPos = if (isScrubbing) scrubPosition.toLong() else positionMs
                            Text(
                                text = StreamXParsers.formatClock(displayPos),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                            Slider(
                                value = if (isScrubbing) scrubPosition else positionMs.toFloat(),
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                onValueChange = {
                                    isScrubbing = true
                                    scrubPosition = it
                                },
                                onValueChangeFinished = {
                                    exoPlayer.seekTo(scrubPosition.toLong())
                                    isScrubbing = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = ext.crimson,
                                    activeTrackColor = ext.crimson,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = StreamXParsers.formatClock(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (!controlsLocked) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (session.items.size > 1) {
                                    IconButton(onClick = { onPrevious() }) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                                    }
                                    IconButton(onClick = { onNext() }) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                                    }
                                }
                                if (session.isLiveChannel) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    ) {
                                        LiveDot(color = ext.liveGreen, size = 8.dp)
                                        Text("Live Broadcast", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButtonChip(
                                    icon = Icons.Rounded.AspectRatio,
                                    label = fitMode.label,
                                    onClick = {
                                        val nextIdx = (FitMode.entries.indexOf(fitMode) + 1) % FitMode.entries.size
                                        val next = FitMode.entries[nextIdx]
                                        onFitModeChange(next)
                                        hudText = "Aspect: ${next.label}"
                                    },
                                )
                                IconButton(onClick = { showOptionsSheet = true }) {
                                    Icon(Icons.Rounded.Speed, contentDescription = "Playback options", tint = Color.White)
                                }
                                IconButton(onClick = { controlsLocked = true; controlsVisible = true }) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = Color.White)
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .border(0.8.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                    .clickable { controlsLocked = false },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", modifier = Modifier.size(18.dp))
                                    Text("Unlock Controls", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slide-out right playlist / episodes drawer
        AnimatedVisibility(
            visible = showDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showDrawer = false },
                    ),
            ) {
                PlayerDrawerPanel(
                    session = session,
                    allTvChannels = allTvChannels,
                    allMovies = allMovies,
                    onSelectQueueIndex = { idx ->
                        onSwitchQueueItem(idx)
                        showDrawer = false
                    },
                    onSelectExternal = { item, list, isLive ->
                        onSwitchExternalItem(item, list, isLive)
                        showDrawer = false
                    },
                    onClose = { showDrawer = false },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(320.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                )
            }
        }

        // Playback options sheet (Speed + Sleep Timer)
        if (showOptionsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showOptionsSheet = false },
                containerColor = ext.surfaceElev,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Playback Options", style = MaterialTheme.typography.titleLarge)
                    Text("Playback Speed", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)) { speed ->
                            FilterChip(
                                selected = playbackSpeed == speed,
                                onClick = { playbackSpeed = speed },
                                label = { Text("${speed}×") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.crimson,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.mutedText)
                        Text("Sleep Timer", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0, 15, 30, 45, 60, 90)) { mins ->
                            FilterChip(
                                selected = sleepTimerMin == mins,
                                onClick = {
                                    sleepTimerMin = mins
                                    sleepDeadlineMs = if (mins > 0) System.currentTimeMillis() + mins * 60_000L else 0L
                                    hudText = if (mins > 0) "Sleep timer: ${mins}m" else "Sleep timer off"
                                    showOptionsSheet = false
                                },
                                label = { Text(if (mins == 0) "Off" else "${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.crimson,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun PlayerDrawerPanel(
    session: PlayerSession,
    allTvChannels: List<MediaItem>,
    allMovies: List<MediaItem>,
    onSelectQueueIndex: (Int) -> Unit,
    onSelectExternal: (MediaItem, List<MediaItem>, Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(if (session.seriesShow != null) "episodes" else if (session.isLiveChannel) "tv" else "movies") }

    Column(
        modifier = modifier
            .background(Color(0xF00B0B14))
            .border(width = 0.8.dp, color = Color.White.copy(alpha = 0.14f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (session.seriesShow != null) "Episodes" else "Up Next",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close drawer", tint = Color.White)
            }
        }

        if (session.seriesShow == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == "tv",
                    onClick = { tab = "tv" },
                    label = { Text("Channels") },
                )
                FilterChip(
                    selected = tab == "movies",
                    onClick = { tab = "movies" },
                    label = { Text("Movies") },
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search…", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ext.crimson,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val currentId = session.currentItem?.id
        if (session.seriesShow != null) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(session.items) { idx, ep ->
                    val active = ep.id == currentId
                    DrawerRow(
                        title = "${if (ep.episodeNumber > 0) "E${ep.episodeNumber} · " else ""}${ep.episodeName.ifBlank { ep.title }}",
                        subtitle = "Season ${ep.seasonNumber}",
                        active = active,
                        onClick = { onSelectQueueIndex(idx) },
                    )
                }
            }
        } else {
            val source = if (tab == "tv") allTvChannels else allMovies
            val filtered = remember(source, query) {
                val q = query.trim().lowercase()
                val base = if (q.isEmpty()) source else source.filter {
                    it.title.lowercase().contains(q) || it.group.lowercase().contains(q)
                }
                base.take(80)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filtered, key = { it.id }) { item ->
                    DrawerRow(
                        title = item.title,
                        subtitle = item.group,
                        active = item.id == currentId,
                        onClick = { onSelectExternal(item, source, tab == "tv") },
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) ext.crimson.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
            .border(
                0.7.dp,
                if (active) ext.crimson else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) {
            LiveDot(color = ext.crimsonHi, size = 7.dp)
        }
    }
}
