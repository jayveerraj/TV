package com.jayveerraj.tv.presentation.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jayveerraj.tv.domain.Channel

enum class VideoState { Loading, Playing, Failed }

/**
 * Plays [channel] full size, trying its backup stream when the main one fails.
 * Changing [attempt] starts the channel again.
 */
@Composable
expect fun VideoSurface(
    channel: Channel,
    attempt: Int,
    onStateChange: (VideoState) -> Unit,
    modifier: Modifier,
)

/** Landscape with system bars hidden while on screen. */
@Composable
expect fun FullscreenEffect()
