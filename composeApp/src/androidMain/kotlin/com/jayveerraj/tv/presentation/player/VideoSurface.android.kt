package com.jayveerraj.tv.presentation.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.DEFAULT_USER_AGENT
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val MAX_RETRIES = 3
private const val RETRY_DELAY_MS = 2_000L
private const val DATA_SAVER_WIDTH = 854
private const val DATA_SAVER_HEIGHT = 480

@OptIn(UnstableApi::class)
@Composable
actual fun VideoSurface(
    channel: Channel,
    attempt: Int,
    options: VideoOptions,
    onStateChange: (VideoState) -> Unit,
    onPlayingChange: (Boolean) -> Unit,
    onAudioTracksChange: (List<AudioTrack>) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val currentOnPlayingChange by rememberUpdatedState(onPlayingChange)
    val currentOnAudioTracksChange by rememberUpdatedState(onAudioTracksChange)
    val playing by rememberUpdatedState(options.playing)
    val scope = rememberCoroutineScope()
    val player = remember {
        ExoPlayer.Builder(context)
            // Pauses for calls and other apps playing sound.
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY
                ) {
                    currentOnPlayingChange(playWhenReady)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentOnAudioTracksChange(tracks.audioTracks())
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    DisposableEffect(player, channel.id, attempt) {
        val urls = channel.streamUrls
        var urlIndex = 0
        var retries = 0
        var retryJob: Job? = null
        fun start() {
            player.setMediaSource(mediaSource(channel, urls[urlIndex]))
            player.prepare()
            player.playWhenReady = true
            currentOnStateChange(VideoState.Loading)
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        retries = 0
                        currentOnStateChange(VideoState.Playing)
                    }

                    Player.STATE_BUFFERING -> currentOnStateChange(VideoState.Loading)
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                when {
                    // Fell too far behind the live broadcast: jump back to live.
                    error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> {
                        player.seekToDefaultPosition()
                        player.prepare()
                    }

                    urlIndex < urls.lastIndex -> {
                        urlIndex++
                        start()
                    }

                    // Short network drops: wait a little longer each time, then start over.
                    retries < MAX_RETRIES -> {
                        retries++
                        urlIndex = 0
                        currentOnStateChange(VideoState.Loading)
                        retryJob = scope.launch {
                            delay(RETRY_DELAY_MS * retries)
                            start()
                        }
                    }

                    else -> currentOnStateChange(VideoState.Failed)
                }
            }
        }
        player.addListener(listener)
        start()
        onDispose {
            retryJob?.cancel()
            player.removeListener(listener)
            player.stop()
        }
    }

    LaunchedEffect(player, options.playing) {
        if (options.playing && !player.playWhenReady) {
            // Resume at the live broadcast, not where it was paused.
            if (player.playbackState != Player.STATE_IDLE) player.seekToDefaultPosition()
            player.play()
        } else if (!options.playing && player.playWhenReady) {
            player.pause()
        }
    }

    LaunchedEffect(player, options.limitQuality, options.audioTrackId) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (options.limitQuality) {
            builder.setMaxVideoSize(DATA_SAVER_WIDTH, DATA_SAVER_HEIGHT)
        } else {
            builder.clearVideoSizeConstraints()
        }
        builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        options.audioTrackId?.let { id -> player.currentTracks.audioOverride(id)?.let(builder::addOverride) }
        player.trackSelectionParameters = builder.build()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> if (playing && player.playbackState != Player.STATE_IDLE) {
                    player.seekToDefaultPosition()
                    player.play()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                useController = false
                keepScreenOn = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                this.player = player
            }
        },
        update = { view -> view.resizeMode = options.resize.toResizeMode() },
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
private fun VideoResize.toResizeMode() = when (this) {
    VideoResize.Fit -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    VideoResize.Fill -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    VideoResize.Zoom -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
}

private fun Tracks.audioTracks(): List<AudioTrack> = buildList {
    groups.forEachIndexed { groupIndex, group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            if (!group.isTrackSupported(trackIndex)) continue
            val format = group.getTrackFormat(trackIndex)
            val language = format.language
                ?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
                ?.let { Locale.forLanguageTag(it).displayLanguage }
            add(
                AudioTrack(
                    id = "$groupIndex:$trackIndex",
                    label = format.label?.takeIf { it.isNotBlank() } ?: language.orEmpty(),
                    selected = group.isTrackSelected(trackIndex),
                )
            )
        }
    }
}

private fun Tracks.audioOverride(id: String): TrackSelectionOverride? {
    val groupIndex = id.substringBefore(":").toIntOrNull() ?: return null
    val trackIndex = id.substringAfter(":").toIntOrNull() ?: return null
    val group = groups.getOrNull(groupIndex)?.takeIf { it.type == C.TRACK_TYPE_AUDIO } ?: return null
    if (trackIndex !in 0 until group.length) return null
    return TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
}

@OptIn(UnstableApi::class)
private fun mediaSource(channel: Channel, url: String): MediaSource {
    val dataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent(channel.userAgent ?: DEFAULT_USER_AGENT)
        // Never follow a redirect from https to plain http.
        .setAllowCrossProtocolRedirects(false)
    channel.referrer?.let { dataSourceFactory.setDefaultRequestProperties(mapOf("Referer" to it)) }
    val item = MediaItem.Builder()
        .setUri(url)
        .apply { if (url.contains("m3u8", ignoreCase = true)) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .build()
    return DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(item)
}

@Composable
actual fun FullscreenEffect() {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val window = activity?.window
        if (activity == null || window == null) {
            onDispose { }
        } else {
            val previousOrientation = activity.requestedOrientation
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            onDispose {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = previousOrientation
            }
        }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
