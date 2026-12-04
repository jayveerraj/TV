package com.jayveerraj.tv.presentation.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayveerraj.tv.app.utils.AppPreferences
import com.jayveerraj.tv.app.utils.Theme
import com.jayveerraj.tv.data.channels.ChannelRepository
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

    var theme by mutableStateOf<String?>(appPreferences.getThemeSync())
        private set

    var isThemeDialog by mutableStateOf(false)
        private set

    var isClearDataDialog by mutableStateOf(false)
        private set

    var scanState by mutableStateOf<ScanState>(ScanState.Idle)
        private set

    val showMore: StateFlow<Boolean> = channelRepository.showMore
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch {
            theme = appPreferences.getTheme()
        }
    }

    fun onShowMoreChange(enabled: Boolean) {
        viewModelScope.launch { channelRepository.setShowMore(enabled) }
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

    fun onClearDataClick() {
        viewModelScope.launch {
            channelRepository.clearUserData()
            clearDataDialogToggle()
        }
    }

    fun onChangeTheme(theme: Theme) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appPreferences.changeThemeMode(theme.name)
            }
            this@SettingViewModel.theme = theme.name
            themeDialogToggle()
        }
    }
}
