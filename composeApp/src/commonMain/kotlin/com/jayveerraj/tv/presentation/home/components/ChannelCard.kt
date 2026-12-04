package com.jayveerraj.tv.presentation.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.add_favourite
import com.jayveerraj.tv.resources.add_to_community
import com.jayveerraj.tv.resources.hide_channel
import com.jayveerraj.tv.resources.mark_not_working
import com.jayveerraj.tv.resources.mark_working
import com.jayveerraj.tv.resources.not_working
import com.jayveerraj.tv.resources.remove_favourite
import com.jayveerraj.tv.resources.remove_from_community
import com.jayveerraj.tv.resources.report_channel
import org.jetbrains.compose.resources.stringResource

private val FavouriteRed = Color(0xFFE53935)

enum class CardAction { Favorite, Community }

/** What a long press (or the remote's Menu key) on a channel offers. */
class ChannelMenu(
    val onHide: () -> Unit,
    val onToggleWorking: () -> Unit,
    val onReport: () -> Unit,
)

@Composable
fun ChannelCard(
    channel: Channel,
    action: CardAction,
    isActive: Boolean,
    isOffline: Boolean,
    onClick: () -> Unit,
    onActionClick: () -> Unit,
    menu: ChannelMenu,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().alpha(if (isOffline) 0.5f else 1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box {
            FocusableArea(onClick = onClick, onLongClick = { menuOpen = true }) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ChannelLogo(
                        logoPath = channel.logoPath,
                        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isOffline) stringResource(Res.string.not_working) else channel.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onActionClick,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                when (action) {
                    CardAction.Favorite -> Icon(
                        imageVector = if (isActive) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isActive) Res.string.remove_favourite else Res.string.add_favourite
                        ),
                        tint = if (isActive) FavouriteRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    CardAction.Community -> Icon(
                        imageVector = if (isActive) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = stringResource(
                            if (isActive) Res.string.remove_from_community else Res.string.add_to_community
                        ),
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                val actionLabel = when (action) {
                    CardAction.Favorite -> if (isActive) Res.string.remove_favourite else Res.string.add_favourite
                    CardAction.Community -> if (isActive) Res.string.remove_from_community else Res.string.add_to_community
                }
                MenuItem(stringResource(actionLabel)) {
                    menuOpen = false
                    onActionClick()
                }
                MenuItem(stringResource(Res.string.hide_channel)) {
                    menuOpen = false
                    menu.onHide()
                }
                MenuItem(stringResource(if (isOffline) Res.string.mark_working else Res.string.mark_not_working)) {
                    menuOpen = false
                    menu.onToggleWorking()
                }
                MenuItem(stringResource(Res.string.report_channel)) {
                    menuOpen = false
                    menu.onReport()
                }
            }
        }
    }
}

/** Small card for the "Recently watched" row. */
@Composable
fun RecentChannelCard(
    channel: Channel,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.width(120.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        FocusableArea(onClick = onClick, onLongClick = null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChannelLogo(
                    logoPath = channel.logoPath,
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Clickable area with a clear outline when selected with a TV remote or keyboard. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusableArea(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = CardDefaults.shape
    Box(
        modifier = Modifier
            .then(if (focused) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .onKeyEvent { event ->
                if (onLongClick != null && event.key == Key.Menu && event.type == KeyEventType.KeyUp) {
                    onLongClick()
                    true
                } else {
                    false
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, onClick = onClick)
}
