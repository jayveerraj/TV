package com.jayveerraj.tv.app.di

import com.jayveerraj.tv.app.player.PlaybackQueue
import com.jayveerraj.tv.app.utils.AppPreferences
import com.jayveerraj.tv.app.utils.HttpClientFactory
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.presentation.favorites.FavoritesViewModel
import com.jayveerraj.tv.presentation.home.HomeViewModel
import com.jayveerraj.tv.presentation.player.PlayerViewModel
import com.jayveerraj.tv.presentation.settings.SettingViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

expect val platformModule: Module

val sharedModule = module {
    single { HttpClientFactory.create(get()) }
    singleOf(::ChannelRepository)
    singleOf(::AppPreferences)
    singleOf(::PlaybackQueue)
    viewModelOf(::HomeViewModel)
    viewModelOf(::PlayerViewModel)
    viewModelOf(::SettingViewModel)
    viewModelOf(::FavoritesViewModel)
}
