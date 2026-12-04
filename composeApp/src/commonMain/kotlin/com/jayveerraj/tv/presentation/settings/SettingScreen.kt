package com.jayveerraj.tv.presentation.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.jayveerraj.tv.app.utils.Theme
import com.jayveerraj.tv.presentation.settings.components.ClearDataDialog
import com.jayveerraj.tv.presentation.settings.components.ScanDialog
import com.jayveerraj.tv.presentation.settings.components.SettingItem
import com.jayveerraj.tv.presentation.settings.components.SettingSwitchItem
import com.jayveerraj.tv.presentation.settings.components.ThemeSelectionDialog
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.clear_data
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.scan_channels
import com.jayveerraj.tv.resources.scan_channels_summary
import com.jayveerraj.tv.resources.setting
import com.jayveerraj.tv.resources.show_more
import com.jayveerraj.tv.resources.show_more_summary
import com.jayveerraj.tv.resources.theme
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    rootNavController: NavController,
    viewModel: SettingViewModel
) {
    val showMore by viewModel.showMore.collectAsStateWithLifecycle()

    when {
        viewModel.isThemeDialog -> {
            ThemeSelectionDialog(
                currentTheme = viewModel.theme ?: Theme.SYSTEM_DEFAULT.name,
                onThemeChange = viewModel::onChangeTheme,
                onDismissRequest = viewModel::themeDialogToggle,
            )
        }

        viewModel.isClearDataDialog -> {
            ClearDataDialog(
                onDeleteHistory = viewModel::onClearDataClick,
                onDismissRequest = viewModel::clearDataDialogToggle,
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
                    checked = showMore,
                    onCheckedChange = viewModel::onShowMoreChange,
                    icon = Icons.Filled.AddCircle,
                    title = stringResource(Res.string.show_more),
                    summary = stringResource(Res.string.show_more_summary),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::onScanClick,
                    icon = Icons.Filled.Refresh,
                    title = stringResource(Res.string.scan_channels),
                    summary = stringResource(Res.string.scan_channels_summary),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::themeDialogToggle,
                    icon = Icons.Filled.Settings,
                    title = stringResource(Res.string.theme),
                )
            }
            item {
                SettingItem(
                    onClick = viewModel::clearDataDialogToggle,
                    icon = Icons.Filled.Delete,
                    title = stringResource(Res.string.clear_data),
                )
            }
        }
    }
}
