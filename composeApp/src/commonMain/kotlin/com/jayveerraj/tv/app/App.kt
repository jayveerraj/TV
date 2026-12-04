package com.jayveerraj.tv.app

import androidx.compose.runtime.Composable
import com.jayveerraj.tv.app.navigation.NavigationScreenRoot
import com.jayveerraj.tv.app.theme.AppTheme
import com.jayveerraj.tv.presentation.settings.SettingViewModel
import org.koin.compose.KoinContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    KoinContext {
        val settingViewModel = koinViewModel<SettingViewModel>()
        AppTheme(settingViewModel.theme) {
            NavigationScreenRoot(
                settingViewModel = settingViewModel
            )
        }
    }
}
