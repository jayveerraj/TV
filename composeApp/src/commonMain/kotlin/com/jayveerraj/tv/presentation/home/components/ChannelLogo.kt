package com.jayveerraj.tv.presentation.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.rememberAsyncImagePainter
import com.jayveerraj.tv.data.channels.REMOTE_FILES_URL
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.ic_tv
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.painterResource

/** Channel logo, or a TV icon when there is no logo or it can't be loaded. */
@Composable
fun ChannelLogo(
    logoPath: String?,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (logoPath.isNullOrBlank()) {
            TvIcon(iconTint)
        } else {
            Logo(logoPath, iconTint)
        }
    }
}

/**
 * Logos are built into the app. Only a channel added to the list after this version was released
 * gets its logo from the app's own GitHub repository; no other server is ever contacted for logos.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun Logo(logoPath: String, iconTint: Color) {
    var source by remember(logoPath) { mutableIntStateOf(0) }
    val model = when (source) {
        0 -> Res.getUri("files/$logoPath")
        1 -> REMOTE_FILES_URL + logoPath
        else -> null
    }
    if (model == null) {
        TvIcon(iconTint)
        return
    }
    val painter = rememberAsyncImagePainter(
        model = model,
        onError = { source++ },
    )
    Image(
        painter = painter,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun TvIcon(tint: Color) {
    Icon(
        painter = painterResource(Res.drawable.ic_tv),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.fillMaxHeight(0.7f),
    )
}
