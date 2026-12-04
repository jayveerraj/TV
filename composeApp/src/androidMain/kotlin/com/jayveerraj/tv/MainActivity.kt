package com.jayveerraj.tv

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.jayveerraj.tv.app.App
import com.jayveerraj.tv.app.utils.AppPreferences
import com.jayveerraj.tv.presentation.player.PictureInPictureSupport
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val appPreferences: AppPreferences by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Waits for the saved theme instead of blocking the main thread to read it.
        installSplashScreen().setKeepOnScreenCondition { appPreferences.theme.value == null }
        super.onCreate(savedInstanceState)
        setContent {
            enableEdgeToEdge(
                SystemBarStyle.dark(MaterialTheme.colorScheme.onSurface.toArgb()),
                SystemBarStyle.dark(MaterialTheme.colorScheme.onSurface.toArgb()),
            )
            App()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Android 12+ enters picture-in-picture by itself (auto-enter).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            PictureInPictureSupport.autoEnter
        ) {
            runCatching { enterPictureInPictureMode(PictureInPictureSupport.params(autoEnter = true)) }
        }
    }
}
