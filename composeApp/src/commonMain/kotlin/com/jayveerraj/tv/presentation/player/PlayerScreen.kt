package com.jayveerraj.tv.presentation.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.audio_track
import com.jayveerraj.tv.resources.audio_track_n
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.ic_aspect_ratio
import com.jayveerraj.tv.resources.ic_audio_track
import com.jayveerraj.tv.resources.ic_pause
import com.jayveerraj.tv.resources.ic_pip
import com.jayveerraj.tv.resources.ic_play
import com.jayveerraj.tv.resources.next_channel
import com.jayveerraj.tv.resources.pause
import com.jayveerraj.tv.resources.picture_in_picture
import com.jayveerraj.tv.resources.play
import com.jayveerraj.tv.resources.player_no_internet
import com.jayveerraj.tv.resources.player_not_working
import com.jayveerraj.tv.resources.previous_channel
import com.jayveerraj.tv.resources.resize_fill
import com.jayveerraj.tv.resources.resize_fit
import com.jayveerraj.tv.resources.resize_zoom
import com.jayveerraj.tv.resources.retry
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val CONTROLS_TIMEOUT_MS = 4_000L

@Composable
fun PlayerScreen(
    rootNavController: NavController,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val channel = viewModel.channel
    if (channel == null) {
        // Nothing to play, e.g. the app was restored straight onto this screen.
        LaunchedEffect(Unit) { rootNavController.navigateUp() }
        return
    }

    FullscreenEffect()
    val pictureInPicture = rememberPictureInPicture(
        autoEnter = viewModel.state == VideoState.Playing && viewModel.playing,
    )

    var controlsVisible by remember { mutableStateOf(true) }
    var interactions by remember { mutableIntStateOf(0) }
    var usingRemote by remember { mutableStateOf(false) }
    var audioMenuOpen by remember { mutableStateOf(false) }
    val rootFocus = remember { FocusRequester() }

    fun showControls() {
        controlsVisible = true
        interactions++
    }

    LaunchedEffect(controlsVisible, viewModel.state, viewModel.playing, audioMenuOpen, channel.id, interactions) {
        if (controlsVisible && viewModel.state == VideoState.Playing && viewModel.playing && !audioMenuOpen) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }
    // Keeps remote control keys arriving here, from the start and once the focused button disappears.
    LaunchedEffect(Unit) {
        rootFocus.requestFocus()
    }
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) rootFocus.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                usingRemote = true
                when (event.key) {
                    Key.ChannelUp, Key.MediaNext -> {
                        if (viewModel.canSwitch) viewModel.next()
                        true
                    }

                    Key.ChannelDown, Key.MediaPrevious -> {
                        if (viewModel.canSwitch) viewModel.previous()
                        true
                    }

                    Key.MediaPlayPause -> {
                        viewModel.togglePlaying()
                        true
                    }

                    Key.MediaPlay, Key.MediaPause -> {
                        if (viewModel.playing != (event.key == Key.MediaPlay)) viewModel.togglePlaying()
                        true
                    }

                    Key.DirectionLeft, Key.DirectionRight -> if (!controlsVisible && viewModel.canSwitch) {
                        if (event.key == Key.DirectionLeft) viewModel.previous() else viewModel.next()
                        true
                    } else {
                        interactions++
                        false
                    }

                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.DirectionUp, Key.DirectionDown ->
                        if (!controlsVisible) {
                            showControls()
                            true
                        } else {
                            interactions++
                            false
                        }

                    else -> false
                }
            }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        VideoSurface(
            channel = channel,
            attempt = viewModel.attempt,
            options = viewModel.options,
            onStateChange = viewModel::onStateChange,
            onPlayingChange = viewModel::onPlayingChange,
            onAudioTracksChange = viewModel::onAudioTracksChange,
            modifier = Modifier.fillMaxSize(),
        )

        // The small picture-in-picture window shows only the video.
        if (!pictureInPicture.active) {
            PlayerGestures(
                onTap = {
                    usingRemote = false
                    if (controlsVisible) controlsVisible = false else showControls()
                },
                modifier = Modifier.fillMaxSize(),
            )

            val showControls = controlsVisible || viewModel.state != VideoState.Playing || !viewModel.playing
            val showPlayPause = showControls && (viewModel.state == VideoState.Playing || !viewModel.playing)
            if (viewModel.state == VideoState.Failed) {
                FailedMessage(
                    noInternet = viewModel.noInternet,
                    focusRetry = usingRemote,
                    onRetry = viewModel::retry,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                AnimatedVisibility(
                    visible = showPlayPause,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    PlayPauseButton(
                        playing = viewModel.playing,
                        focus = usingRemote,
                        onClick = {
                            viewModel.togglePlaying()
                            interactions++
                        },
                    )
                }
                if (!showPlayPause && viewModel.state == VideoState.Loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                TopBar(
                    viewModel = viewModel,
                    pictureInPicture = pictureInPicture,
                    audioMenuOpen = audioMenuOpen,
                    onAudioMenuChange = {
                        audioMenuOpen = it
                        interactions++
                    },
                    onBack = { rootNavController.navigateUp() },
                    onInteraction = { interactions++ },
                )
            }
            if (viewModel.canSwitch) {
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    SwitchButton(
                        onClick = {
                            viewModel.previous()
                            interactions++
                        },
                        isNext = false,
                    )
                }
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    SwitchButton(
                        onClick = {
                            viewModel.next()
                            interactions++
                        },
                        isNext = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    viewModel: PlayerViewModel,
    pictureInPicture: PictureInPicture,
    audioMenuOpen: Boolean,
    onAudioMenuChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onInteraction: () -> Unit,
) {
    val channel = viewModel.channel ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.8f),
                    0.6f to Color.Black.copy(alpha = 0.4f),
                    1f to Color.Transparent,
                )
            )
            .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.go_back),
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = channel.name,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = channel.subtitle,
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
            )
        }
        if (viewModel.audioTracks.size > 1) {
            Box {
                IconButton(onClick = { onAudioMenuChange(true) }) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_audio_track),
                        contentDescription = stringResource(Res.string.audio_track),
                        tint = Color.White,
                    )
                }
                DropdownMenu(expanded = audioMenuOpen, onDismissRequest = { onAudioMenuChange(false) }) {
                    viewModel.audioTracks.forEachIndexed { index, track ->
                        DropdownMenuItem(
                            text = { Text(track.label.ifEmpty { stringResource(Res.string.audio_track_n, index + 1) }) },
                            leadingIcon = {
                                if (track.selected) Icon(Icons.Filled.Check, contentDescription = null)
                            },
                            onClick = {
                                viewModel.selectAudioTrack(track.id)
                                onAudioMenuChange(false)
                            },
                        )
                    }
                }
            }
        }
        TextButton(
            onClick = {
                viewModel.cycleResize()
                onInteraction()
            },
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_aspect_ratio),
                contentDescription = null,
                tint = Color.White,
            )
            Text(
                text = stringResource(viewModel.resize.title),
                color = Color.White,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        if (pictureInPicture.supported) {
            IconButton(onClick = pictureInPicture.enter) {
                Icon(
                    painter = painterResource(Res.drawable.ic_pip),
                    contentDescription = stringResource(Res.string.picture_in_picture),
                    tint = Color.White,
                )
            }
        }
    }
}

private val VideoResize.title: StringResource
    get() = when (this) {
        VideoResize.Fit -> Res.string.resize_fit
        VideoResize.Fill -> Res.string.resize_fill
        VideoResize.Zoom -> Res.string.resize_zoom
    }

@Composable
private fun FailedMessage(
    noInternet: Boolean,
    focusRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    val retryFocus = remember { FocusRequester() }
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(if (noInternet) Res.string.player_no_internet else Res.string.player_not_working),
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(onClick = onRetry, modifier = Modifier.focusRequester(retryFocus)) {
            Text(stringResource(Res.string.retry))
        }
    }
    LaunchedEffect(focusRetry) {
        if (focusRetry) retryFocus.requestFocus()
    }
}

@Composable
private fun PlayPauseButton(
    playing: Boolean,
    focus: Boolean,
    onClick: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .focusRequester(focusRequester)
            .size(72.dp)
            .background(Color.Black.copy(alpha = 0.4f), MaterialTheme.shapes.extraLarge),
    ) {
        Icon(
            painter = painterResource(if (playing) Res.drawable.ic_pause else Res.drawable.ic_play),
            contentDescription = stringResource(if (playing) Res.string.pause else Res.string.play),
            tint = Color.White,
            modifier = Modifier.size(44.dp),
        )
    }
    LaunchedEffect(focus) {
        if (focus) focusRequester.requestFocus()
    }
}

@Composable
private fun SwitchButton(
    onClick: () -> Unit,
    isNext: Boolean,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.padding(8.dp).size(56.dp).background(Color.Black.copy(alpha = 0.4f), MaterialTheme.shapes.extraLarge),
    ) {
        Icon(
            imageVector = if (isNext) {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            },
            contentDescription = stringResource(if (isNext) Res.string.next_channel else Res.string.previous_channel),
            tint = Color.White,
            modifier = Modifier.size(36.dp),
        )
    }
}
