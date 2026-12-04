package com.jayveerraj.tv.presentation.player

import android.app.Activity
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.ic_brightness
import com.jayveerraj.tv.resources.ic_volume
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

private data class GestureLevel(val isBrightness: Boolean, val fraction: Float)

/** A full swipe over this share of the screen height goes from 0 to 100%. */
private const val SWIPE_RANGE = 0.8f

@Composable
actual fun PlayerGestures(
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    val currentOnTap by rememberUpdatedState(onTap)
    var level by remember { mutableStateOf<GestureLevel?>(null) }

    // The brightness only applies while watching.
    DisposableEffect(activity) {
        onDispose { activity?.setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) { detectTapGestures(onTap = { currentOnTap() }) }
            .pointerInput(activity, audioManager) {
                var isBrightness = false
                var fraction = 0f
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        isBrightness = offset.x < size.width / 2
                        fraction = if (isBrightness) activity.brightness() else audioManager.volumeFraction()
                    },
                    onDragEnd = { level = null },
                    onDragCancel = { level = null },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        fraction = (fraction - dragAmount / (size.height * SWIPE_RANGE)).coerceIn(0f, 1f)
                        if (isBrightness) {
                            activity?.setBrightness(fraction.coerceAtLeast(0.01f))
                        } else {
                            audioManager.setVolumeFraction(fraction)
                        }
                        level = GestureLevel(isBrightness, fraction)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        level?.let { current ->
            Row(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(if (current.isBrightness) Res.drawable.ic_brightness else Res.drawable.ic_volume),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = "${(current.fraction * 100).roundToInt()}%",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

private fun Activity?.brightness(): Float {
    val window = this?.window ?: return 0.5f
    val current = window.attributes.screenBrightness
    if (current >= 0f) return current
    return runCatching {
        Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
    }.getOrDefault(0.5f)
}

private fun Activity.setBrightness(value: Float) {
    val window = window ?: return
    window.attributes = window.attributes.apply { screenBrightness = value }
}

private fun AudioManager.volumeFraction(): Float {
    val max = getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
}

private fun AudioManager.setVolumeFraction(fraction: Float) {
    val max = getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    runCatching { setStreamVolume(AudioManager.STREAM_MUSIC, (fraction * max).roundToInt(), 0) }
}
