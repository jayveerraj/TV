package com.jayveerraj.tv.presentation.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.rememberAsyncImagePainter
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.ic_tv
import org.jetbrains.compose.resources.painterResource

/** Channel logo, or a TV icon when there is no logo or it can't be loaded. */
@Composable
fun ChannelLogo(
    logoUrl: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (logoUrl.isNullOrBlank()) {
            TvIcon()
        } else {
            RemoteLogo(logoUrl)
        }
    }
}

@Composable
private fun RemoteLogo(logoUrl: String) {
    var failed by remember(logoUrl) { mutableStateOf(false) }
    val painter = rememberAsyncImagePainter(
        model = logoUrl,
        onSuccess = {
            failed = it.painter.intrinsicSize.width <= 1 || it.painter.intrinsicSize.height <= 1
        },
        onError = { failed = true },
    )
    if (failed) {
        TvIcon()
    } else {
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun TvIcon() {
    Icon(
        painter = painterResource(Res.drawable.ic_tv),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxHeight(0.7f),
    )
}
