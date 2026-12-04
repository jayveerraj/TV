package com.jayveerraj.tv.presentation.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.next_channel
import com.jayveerraj.tv.resources.player_not_working
import com.jayveerraj.tv.resources.previous_channel
import com.jayveerraj.tv.resources.retry
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val CONTROLS_TIMEOUT_MS = 3_000L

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

    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(controlsVisible, viewModel.state, channel.id) {
        if (controlsVisible && viewModel.state == VideoState.Playing) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        VideoSurface(
            channel = channel,
            attempt = viewModel.attempt,
            onStateChange = viewModel::onStateChange,
            modifier = Modifier.fillMaxSize(),
        )
        // Catches taps above the video view so they toggle the controls.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { controlsVisible = !controlsVisible },
        )

        when (viewModel.state) {
            VideoState.Loading -> CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )

            VideoState.Failed -> Column(
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.player_not_working),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(onClick = viewModel::retry) { Text(stringResource(Res.string.retry)) }
            }

            VideoState.Playing -> Unit
        }

        if (controlsVisible || viewModel.state != VideoState.Playing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { rootNavController.navigateUp() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.go_back),
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.padding(start = 4.dp)) {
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
            }
            if (viewModel.canSwitch) {
                SwitchButton(
                    onClick = viewModel::previous,
                    isNext = false,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                SwitchButton(
                    onClick = viewModel::next,
                    isNext = true,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
private fun SwitchButton(
    onClick: () -> Unit,
    isNext: Boolean,
    modifier: Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.padding(8.dp).size(56.dp).background(Color.Black.copy(alpha = 0.4f), MaterialTheme.shapes.extraLarge),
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
