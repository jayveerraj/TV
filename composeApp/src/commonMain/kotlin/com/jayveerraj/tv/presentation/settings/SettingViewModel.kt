package com.jayveerraj.tv.presentation.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import com.jayveerraj.tv.app.utils.AppPreferences
import com.jayveerraj.tv.app.utils.Theme
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.data.channels.Library
import com.jayveerraj.tv.data.channels.ScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ScanState {
    data object Idle : ScanState
    data object Scanning : ScanState
    data object NoInternet : ScanState
    data class Done(val result: ScanResult) : ScanState
}

class SettingViewModel(
    private val appPreferences: AppPreferences,
    private val channelRepository: ChannelRepository,
) : ViewModel() {

    /** Null until loaded; the splash screen stays up until then. */
    val theme: StateFlow<String?> = appPreferences.theme

    val library: StateFlow<Library> = channelRepository.library
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Library())

    val dataSaver: StateFlow<Boolean> = appPreferences.dataSaver
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    var isThemeDialog by mutableStateOf(false)
        private set

    var isClearDataDialog by mutableStateOf(false)
        private set

    var isHiddenDialog by mutableStateOf(false)
        private set

    var scanState by mutableStateOf<ScanState>(ScanState.Idle)
        private set

    fun onShowMoreChange(enabled: Boolean) {
        viewModelScope.launch { channelRepository.setShowMore(enabled) }
    }

    fun onAutoUpdateChange(enabled: Boolean) {
        viewModelScope.launch {
            channelRepository.setAutoUpdate(enabled)
            if (enabled) channelRepository.refresh()
        }
    }

    fun onDataSaverChange(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setDataSaver(enabled) }
    }

    fun onOpenLastChange(enabled: Boolean) {
        viewModelScope.launch { channelRepository.setOpenLastAtLaunch(enabled) }
    }

    fun onScanClick() {
        if (scanState == ScanState.Scanning) return
        scanState = ScanState.Scanning
        viewModelScope.launch {
            val result = channelRepository.scan()
            scanState = if (result == null) ScanState.NoInternet else ScanState.Done(result)
        }
    }

    fun dismissScanResult() {
        if (scanState != ScanState.Scanning) scanState = ScanState.Idle
    }

    fun themeDialogToggle() {
        isThemeDialog = !isThemeDialog
    }

    fun clearDataDialogToggle() {
        isClearDataDialog = !isClearDataDialog
    }

    fun hiddenDialogToggle() {
        isHiddenDialog = !isHiddenDialog
    }

    fun unhide(channelId: String) {
        viewModelScope.launch { channelRepository.unhide(channelId) }
    }

    /** Also removes saved logo images, so nothing about past use is left behind. */
    fun onClearDataClick(imageLoader: ImageLoader) {
        viewModelScope.launch {
            channelRepository.clearUserData()
            withContext(Dispatchers.IO) {
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
            }
            clearDataDialogToggle()
        }
    }

    fun onChangeTheme(theme: Theme) {
        viewModelScope.launch {
            appPreferences.changeThemeMode(theme.name)
            themeDialogToggle()
        }
    }
}
