package com.jayveerraj.tv.presentation.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jayveerraj.tv.domain.Channel

enum class VideoState { Loading, Playing, Failed }

enum class VideoResize { Fit, Fill, Zoom }

data class AudioTrack(
    val id: String,
    val label: String,
    val selected: Boolean,
)

data class VideoOptions(
    val playing: Boolean = true,
    val resize: VideoResize = VideoResize.Fit,
    /** Null lets the player pick the audio track. */
    val audioTrackId: String? = null,
    /** Caps video at 480p (data saver on mobile data). */
    val limitQuality: Boolean = false,
)

/**
 * Plays [channel] full size, trying its backup stream when the main one fails and retrying a few
 * times before giving up. Changing [attempt] starts the channel again.
 * [onPlayingChange] reports pauses the player makes itself, e.g. when a call starts or
 * headphones are unplugged.
 */
@Composable
expect fun VideoSurface(
    channel: Channel,
    attempt: Int,
    options: VideoOptions,
    onStateChange: (VideoState) -> Unit,
    onPlayingChange: (Boolean) -> Unit,
    onAudioTracksChange: (List<AudioTrack>) -> Unit,
    modifier: Modifier,
)

/** Landscape with system bars hidden while on screen. */
@Composable
expect fun FullscreenEffect()

/**
 * Taps call [onTap]. Swiping up or down on the left half changes the screen brightness,
 * on the right half the volume.
 */
@Composable
expect fun PlayerGestures(
    onTap: () -> Unit,
    modifier: Modifier,
)

class PictureInPicture(
    val supported: Boolean,
    val active: Boolean,
    val enter: () -> Unit,
)

/** When [autoEnter] is true, leaving the app (Home button) shrinks the video into a small window. */
@Composable
expect fun rememberPictureInPicture(autoEnter: Boolean): PictureInPicture
