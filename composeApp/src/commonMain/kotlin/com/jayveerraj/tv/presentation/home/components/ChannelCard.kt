package com.jayveerraj.tv.presentation.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val FavouriteRed = Color(0xFFE53935)

// Most channel logos are made for a light background, so they get one in both themes.
private val LogoBackground = Color(0xFFF1F3F4)
private val LogoIconTint = Color(0xFF5F6368)
private const val FOCUSED_SCALE = 1.06f
private const val PRESSED_SCALE = 0.96f
private const val ACTION_POP_SCALE = 0.6f
private val RecentCardWidth = 168.dp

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
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    FocusCard(focused = focused, pressed = pressed, modifier = modifier.fillMaxWidth()) {
        Box {
            FocusableArea(
                interactionSource = interactionSource,
                onClick = onClick,
                onLongClick = { menuOpen = true },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LogoFrame(logoPath = channel.logoPath, dimmed = isOffline) {
                        if (isOffline) {
                            StatusBadge(
                                text = stringResource(Res.string.not_working),
                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = channel.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            ActionButton(
                action = action,
                isActive = isActive,
                onClick = onActionClick,
                modifier = Modifier.align(Alignment.TopEnd),
            )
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

/** Card for the "Recently watched" row. */
@Composable
fun RecentChannelCard(
    channel: Channel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    FocusCard(focused = focused, pressed = pressed, modifier = modifier.width(RecentCardWidth)) {
        FocusableArea(interactionSource = interactionSource, onClick = onClick, onLongClick = null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LogoFrame(logoPath = channel.logoPath) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(24.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .padding(3.dp),
                    )
                }
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** Card that grows and gets an outline when selected with a TV remote or keyboard, and shrinks a little when pressed. */
@Composable
private fun FocusCard(
    focused: Boolean,
    pressed: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> PRESSED_SCALE
            focused -> FOCUSED_SCALE
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardScale",
    )
    val borderWidth by animateDpAsState(if (focused) 3.dp else 0.dp, label = "focusBorderWidth")
    val borderColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary.copy(alpha = if (focused) 1f else 0f),
        label = "focusBorderColor",
    )
    val shape = CardDefaults.shape
    Card(
        modifier = modifier
            .zIndex(if (focused) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(borderWidth, borderColor, shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (focused) 8.dp else 0.dp),
    ) {
        content()
    }
}

@Composable
private fun LogoFrame(
    logoPath: String?,
    dimmed: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(LogoBackground)) {
        ChannelLogo(
            logoPath = logoPath,
            iconTint = LogoIconTint,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .alpha(if (dimmed) 0.45f else 1f),
        )
        overlay()
    }
}

@Composable
private fun StatusBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onErrorContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun ActionButton(
    action: CardAction,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val iconScale = remember { Animatable(1f) }
    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
            scope.launch {
                iconScale.snapTo(ACTION_POP_SCALE)
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                )
            }
        },
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                }
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when (action) {
                CardAction.Favorite -> Icon(
                    imageVector = if (isActive) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isActive) Res.string.remove_favourite else Res.string.add_favourite
                    ),
                    tint = if (isActive) FavouriteRed else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )

                CardAction.Community -> Icon(
                    imageVector = if (isActive) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = stringResource(
                        if (isActive) Res.string.remove_from_community else Res.string.add_to_community
                    ),
                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusableArea(
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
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
