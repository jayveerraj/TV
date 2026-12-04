package com.jayveerraj.tv.app.utils

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jayveerraj.tv.presentation.player.VideoResize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class AppPreferences(
    private val dataStore: DataStore<Preferences>
) {
    private val themeKey = stringPreferencesKey("theme")
    private val resizeKey = stringPreferencesKey("video_resize")
    private val dataSaverKey = booleanPreferencesKey("data_saver")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val preferences: Flow<Preferences> = dataStore.data.catch { emit(emptyPreferences()) }

    /** Null until loaded from disk, so the splash screen can wait for it instead of blocking. */
    val theme: StateFlow<String?> = preferences
        .map { it[themeKey] ?: Theme.SYSTEM_DEFAULT.name }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val resize: Flow<VideoResize> = preferences.map { preferences ->
        VideoResize.entries.firstOrNull { it.name == preferences[resizeKey] } ?: VideoResize.Fit
    }

    /** Limits video to 480p on mobile data. On by default. */
    val dataSaver: Flow<Boolean> = preferences.map { it[dataSaverKey] ?: true }

    suspend fun changeThemeMode(value: String) {
        dataStore.edit { it[themeKey] = value }
    }

    suspend fun setResize(resize: VideoResize) {
        dataStore.edit { it[resizeKey] = resize.name }
    }

    suspend fun setDataSaver(enabled: Boolean) {
        dataStore.edit { it[dataSaverKey] = enabled }
    }
}
