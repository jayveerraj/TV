package com.jayveerraj.tv.presentation.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.jayveerraj.tv.app.navigation.Route
import com.jayveerraj.tv.app.utils.Theme
import com.jayveerraj.tv.presentation.settings.components.ClearDataDialog
import com.jayveerraj.tv.presentation.settings.components.HiddenChannelsDialog
import com.jayveerraj.tv.presentation.settings.components.ScanDialog
import com.jayveerraj.tv.presentation.settings.components.SettingItem
import com.jayveerraj.tv.presentation.settings.components.SettingSwitchItem
import com.jayveerraj.tv.presentation.settings.components.ThemeSelectionDialog
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.about_privacy
import com.jayveerraj.tv.resources.about_privacy_summary
import com.jayveerraj.tv.resources.auto_update
import com.jayveerraj.tv.resources.auto_update_summary
import com.jayveerraj.tv.resources.clear_data
import com.jayveerraj.tv.resources.data_saver
import com.jayveerraj.tv.resources.data_saver_summary
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.hidden_channels
import com.jayveerraj.tv.resources.hidden_channels_summary
import com.jayveerraj.tv.resources.ic_data_saver
import com.jayveerraj.tv.resources.ic_visibility_off
import com.jayveerraj.tv.resources.open_last
import com.jayveerraj.tv.resources.open_last_summary
import com.jayveerraj.tv.resources.scan_channels
import com.jayveerraj.tv.resources.scan_channels_summary
import com.jayveerraj.tv.resources.setting
import com.jayveerraj.tv.resources.show_more
import com.jayveerraj.tv.resources.show_more_summary
import com.jayveerraj.tv.resources.theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    rootNavController: NavController,
    viewModel: SettingViewModel
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val dataSaver by viewModel.dataSaver.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val platformContext = LocalPlatformContext.current

    when {
        viewModel.isThemeDialog -> {
            ThemeSelectionDialog(
                currentTheme = theme ?: Theme.SYSTEM_DEFAULT.name,
                onThemeChange = viewModel::onChangeTheme,
                onDismissRequest = viewModel::themeDialogToggle,
            )
        }

        viewModel.isClearDataDialog -> {
            ClearDataDialog(
                onDeleteHistory = { viewModel.onClearDataClick(SingletonImageLoader.get(platformContext)) },
                onDismissRequest = viewModel::clearDataDialogToggle,
            )
        }

        viewModel.isHiddenDialog -> {
            HiddenChannelsDialog(
                hidden = library.hidden,
                onUnhide = viewModel::unhide,
                onDismissRequest = viewModel::hiddenDialogToggle,
            )
        }

        viewModel.scanState != ScanState.Idle -> {
            ScanDialog(
                state = viewModel.scanState,
                onDismissRequest = viewModel::dismissScanResult,
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.setting)) },
                navigationIcon = {
                    IconButton(onClick = { rootNavController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.go_back))
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
            item {
                SettingSwitchItem(
                    checked = library.showMore,
                    onCheckedChange = viewModel::onShowMoreChange,
                    icon = rememberVectorPainter(Icons.Filled.AddCircle),
                    title = stringResource(Res.string.show_more),
                    summary = stringResource(Res.string.show_more_summary),
                )
            }
            item {
                SettingSwitchItem(
                    checked = library.autoUpdate,
                    onCheckedChange = viewModel::onAutoUpdateChange,
                    icon = rememberVectorPainter(Icons.Filled.Refresh),
                    title = stringResource(Res.string.auto_update),
                    summary = stringResource(Res.string.auto_update_summary),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::onScanClick,
                    icon = rememberVectorPainter(Icons.Filled.CheckCircle),
                    title = stringResource(Res.string.scan_channels),
                    summary = stringResource(Res.string.scan_channels_summary),
                )
            }
            item {
                SettingSwitchItem(
                    checked = dataSaver,
                    onCheckedChange = viewModel::onDataSaverChange,
                    icon = painterResource(Res.drawable.ic_data_saver),
                    title = stringResource(Res.string.data_saver),
                    summary = stringResource(Res.string.data_saver_summary),
                )
            }
            item {
                SettingSwitchItem(
                    checked = library.openLastAtLaunch,
                    onCheckedChange = viewModel::onOpenLastChange,
                    icon = rememberVectorPainter(Icons.Filled.PlayArrow),
                    title = stringResource(Res.string.open_last),
                    summary = stringResource(Res.string.open_last_summary),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::hiddenDialogToggle,
                    icon = painterResource(Res.drawable.ic_visibility_off),
                    title = stringResource(Res.string.hidden_channels),
                    summary = stringResource(Res.string.hidden_channels_summary, library.hidden.size),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::themeDialogToggle,
                    icon = rememberVectorPainter(Icons.Filled.Settings),
                    title = stringResource(Res.string.theme),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::clearDataDialogToggle,
                    icon = rememberVectorPainter(Icons.Filled.Delete),
                    title = stringResource(Res.string.clear_data),
                )
            }
            item {
                SettingItem(
                    onClick = { rootNavController.navigate(Route.About) },
                    icon = rememberVectorPainter(Icons.Filled.Info),
                    title = stringResource(Res.string.about_privacy),
                    summary = stringResource(Res.string.about_privacy_summary),
                )
            }
        }
    }
}
