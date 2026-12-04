package com.jayveerraj.tv.presentation.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.DEFAULT_USER_AGENT

@OptIn(UnstableApi::class)
@Composable
actual fun VideoSurface(
    channel: Channel,
    attempt: Int,
    onStateChange: (VideoState) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    DisposableEffect(player, channel.id, attempt) {
        val urls = channel.streamUrls
        var urlIndex = 0
        fun start() {
            player.setMediaSource(mediaSource(channel, urls[urlIndex]))
            player.prepare()
            player.playWhenReady = true
            currentOnStateChange(VideoState.Loading)
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> currentOnStateChange(VideoState.Playing)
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

                    else -> currentOnStateChange(VideoState.Failed)
                }
            }
        }
        player.addListener(listener)
        start()
        onDispose {
            player.removeListener(listener)
            player.stop()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> if (player.playbackState != Player.STATE_IDLE) {
                    // Resume at the live broadcast, not where it was paused.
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
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                this.player = player
            }
        },
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
private fun mediaSource(channel: Channel, url: String): MediaSource {
    val dataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent(channel.userAgent ?: DEFAULT_USER_AGENT)
        .setAllowCrossProtocolRedirects(true)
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
