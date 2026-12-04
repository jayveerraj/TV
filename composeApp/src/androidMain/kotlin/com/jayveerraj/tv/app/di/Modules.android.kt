package com.jayveerraj.tv.app.di

import com.jayveerraj.tv.app.utils.AndroidNetworkMonitor
import com.jayveerraj.tv.app.utils.NetworkMonitor
import com.jayveerraj.tv.data.datastore.dataStorePreferences
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule: Module
    get() = module {
        single<HttpClientEngine> { OkHttp.create() }
        singleOf(::dataStorePreferences)
        single<NetworkMonitor> { AndroidNetworkMonitor(androidContext()) }
    }
