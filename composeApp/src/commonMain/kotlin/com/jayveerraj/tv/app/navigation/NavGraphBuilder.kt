package com.jayveerraj.tv.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.jayveerraj.tv.presentation.about.AboutScreen
import com.jayveerraj.tv.presentation.favorites.FavoritesScreen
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
    composable<Route.Player>(
        enterTransition = { playerEnter() },
        exitTransition = { playerExit() },
        popEnterTransition = { playerReturn() },
        popExitTransition = { playerExit() },
    ) {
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
    composable<Route.Favorites> {
        FavoritesScreen(rootNavController = rootNavController)
    }
    composable<Route.About> {
        AboutScreen(rootNavController = rootNavController)
    }
}
