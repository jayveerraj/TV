package com.jayveerraj.tv.app.navigation

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.jayveerraj.tv.presentation.settings.SettingViewModel

@Composable
fun NavigationScreenRoot(
    settingViewModel: SettingViewModel
) {
    val rootNavController = rememberNavController()
    Scaffold {
        NavHost(
            navController = rootNavController,
            startDestination = Route.Home,
            enterTransition = { screenEnter(forward = true) },
            exitTransition = { screenExit(forward = true) },
            popEnterTransition = { screenEnter(forward = false) },
            popExitTransition = { screenExit(forward = false) },
        ) {
            navGraphBuilder(
                rootNavController = rootNavController,
                settingViewModel = settingViewModel
            )
        }
    }
}
