package com.jayveerraj.tv.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.jayveerraj.tv.presentation.home.HomeScreen
import com.jayveerraj.tv.presentation.player.PlayerScreen
import com.jayveerraj.tv.presentation.settings.SettingScreen
import com.jayveerraj.tv.presentation.settings.SettingViewModel

fun NavGraphBuilder.navGraphBuilder(
    rootNavController: NavController,
    settingViewModel: SettingViewModel
) {
    composable<Route.Home> {
        HomeScreen(
            rootNavController = rootNavController
        )
    }
    composable<Route.Player> {
        PlayerScreen(
            rootNavController = rootNavController
        )
    }
    composable<Route.Settings> {
        SettingScreen(
            viewModel = settingViewModel,
            rootNavController = rootNavController
        )
    }
}
