package com.jayveerraj.tv.presentation.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.presentation.home.components.ChannelLogo
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.ic_drag_handle
import com.jayveerraj.tv.resources.move_down
import com.jayveerraj.tv.resources.move_up
import com.jayveerraj.tv.resources.reorder_favourites
import com.jayveerraj.tv.resources.reorder_hint
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    rootNavController: NavController,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val saved by viewModel.favorites.collectAsStateWithLifecycle()
    var order by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    LaunchedEffect(saved) {
        val latest = saved
        if (latest != null && draggedId == null) order = latest
    }

    fun move(from: Int, to: Int) {
        if (from == to || from !in order.indices || to !in order.indices) return
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.reorder_favourites)) },
                navigationIcon = {
                    IconButton(onClick = { rootNavController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.go_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                text = stringResource(Res.string.reorder_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(order, key = { _, channel -> channel.id }) { index, channel ->
                    val dragging = channel.id == draggedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                            .background(
                                if (dragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_drag_handle),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(24.dp)
                                .pointerInput(channel.id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggedId = channel.id
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            val visible = listState.layoutInfo.visibleItemsInfo
                                            val current = visible.firstOrNull { it.key == draggedId } ?: return@detectDragGestures
                                            val center = current.offset + dragOffset + current.size / 2f
                                            val target = visible.firstOrNull {
                                                it.key != draggedId && center.toInt() in it.offset until it.offset + it.size
                                            }
                                            if (target != null) {
                                                // Keep the row under the finger after it changes place.
                                                dragOffset += current.offset - target.offset
                                                move(current.index, target.index)
                                            }
                                        },
                                        onDragEnd = {
                                            draggedId = null
                                            dragOffset = 0f
                                            viewModel.save(order)
                                        },
                                        onDragCancel = {
                                            draggedId = null
                                            dragOffset = 0f
                                            viewModel.save(order)
                                        },
                                    )
                                },
                        )
                        ChannelLogo(
                            logoPath = channel.logoPath,
                            modifier = Modifier.size(width = 56.dp, height = 36.dp),
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        )
                        IconButton(
                            onClick = {
                                move(index, index - 1)
                                viewModel.save(order)
                            },
                            enabled = index > 0,
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.move_up))
                        }
                        IconButton(
                            onClick = {
                                move(index, index + 1)
                                viewModel.save(order)
                            },
                            enabled = index < order.lastIndex,
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.move_down))
                        }
                    }
                }
            }
        }
    }
}
