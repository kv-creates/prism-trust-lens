package com.prism.quicklens.di

import android.content.Context
import com.prism.quicklens.ml.ScanEngine
import com.prism.quicklens.network.ApiClient
import com.prism.quicklens.network.PrismApi
import com.prism.quicklens.storage.SettingsDataStore

object AppModule {

    private lateinit var appContext: Context
    private lateinit var scanEngine: ScanEngine
    private lateinit var settingsDataStore: SettingsDataStore
    private lateinit var prismApi: PrismApi

    fun init(context: Context) {
        appContext = context.applicationContext
        settingsDataStore = SettingsDataStore(context)
        scanEngine = ScanEngine(context)
        prismApi = ApiClient.create()
    }

    fun context(): Context = appContext

    fun engine(): ScanEngine = scanEngine

    fun settings(): SettingsDataStore = settingsDataStore

    fun api(): PrismApi = prismApi
}

