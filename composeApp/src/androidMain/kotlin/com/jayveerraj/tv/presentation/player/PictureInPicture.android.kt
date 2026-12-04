package com.jayveerraj.tv.presentation.player

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer

/** Lets MainActivity enter picture-in-picture on Android 8–11, which has no automatic mode. */
object PictureInPictureSupport {
    var autoEnter: Boolean = false

    @RequiresApi(Build.VERSION_CODES.O)
    fun params(autoEnter: Boolean): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(autoEnter)
                    setSeamlessResizeEnabled(true)
                }
            }
            .build()
}

@Composable
actual fun rememberPictureInPicture(autoEnter: Boolean): PictureInPicture {
    val activity = LocalContext.current.findActivity() as? ComponentActivity
    val supported = remember(activity) {
        activity != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    var active by remember(activity) {
        mutableStateOf(supported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity?.isInPictureInPictureMode == true)
    }

    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { active = it.isInPictureInPictureMode }
        activity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity?.removeOnPictureInPictureModeChangedListener(listener) }
    }

    DisposableEffect(activity, supported, autoEnter) {
        if (supported && activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PictureInPictureSupport.autoEnter = autoEnter
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activity.setPictureInPictureParams(PictureInPictureSupport.params(autoEnter))
            }
        }
        onDispose {
            PictureInPictureSupport.autoEnter = false
            if (supported && activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activity.setPictureInPictureParams(PictureInPictureSupport.params(false))
            }
        }
    }

    return PictureInPicture(
        supported = supported,
        active = active,
        enter = {
            if (supported && activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { activity.enterPictureInPictureMode(PictureInPictureSupport.params(autoEnter)) }
            }
        },
    )
}
