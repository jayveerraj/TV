package com.jayveerraj.tv.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.jayveerraj.tv.app.navigation.NavigationScreenRoot
import com.jayveerraj.tv.app.theme.AppTheme
import com.jayveerraj.tv.presentation.settings.SettingViewModel
import io.ktor.client.HttpClient
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    KoinContext {
        // Logos use the app's own HTTP client (https only, same timeouts).
        val httpClient = koinInject<HttpClient>()
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context)
                .components { add(KtorNetworkFetcherFactory(httpClient = { httpClient })) }
                .build()
        }
        val settingViewModel = koinViewModel<SettingViewModel>()
        val theme by settingViewModel.theme.collectAsStateWithLifecycle()
        AppTheme(theme) {
            NavigationScreenRoot(
                settingViewModel = settingViewModel
            )
        }
    }
}
