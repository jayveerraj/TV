package com.jayveerraj.tv.presentation.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.add_favourite
import com.jayveerraj.tv.resources.add_to_community
import com.jayveerraj.tv.resources.not_working
import com.jayveerraj.tv.resources.remove_favourite
import com.jayveerraj.tv.resources.remove_from_community
import org.jetbrains.compose.resources.stringResource

private val FavouriteRed = Color(0xFFE53935)

enum class CardAction { Favorite, Community }

@Composable
fun ChannelCard(
    channel: Channel,
    action: CardAction,
    isActive: Boolean,
    isOffline: Boolean,
    onClick: () -> Unit,
    onActionClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().alpha(if (isOffline) 0.5f else 1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChannelLogo(
                    logoUrl = channel.logoUrl,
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
        }
    }
}
