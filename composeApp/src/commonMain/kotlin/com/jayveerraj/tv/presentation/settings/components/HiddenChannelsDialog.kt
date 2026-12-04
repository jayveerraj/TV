package com.jayveerraj.tv.presentation.settings.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.close
import com.jayveerraj.tv.resources.hidden_channels
import com.jayveerraj.tv.resources.hidden_channels_none
import com.jayveerraj.tv.resources.unhide
import org.jetbrains.compose.resources.stringResource

@Composable
fun HiddenChannelsDialog(
    hidden: List<Channel>,
    onUnhide: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(Res.string.hidden_channels)) },
        text = {
            if (hidden.isEmpty()) {
                Text(stringResource(Res.string.hidden_channels_none))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(hidden, key = { it.id }) { channel ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = channel.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onUnhide(channel.id) }) {
                                Text(stringResource(Res.string.unhide))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.close)) }
        },
    )
}
