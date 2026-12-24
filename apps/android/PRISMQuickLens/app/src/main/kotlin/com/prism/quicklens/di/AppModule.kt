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
    private var prismApi: PrismApi? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        settingsDataStore = SettingsDataStore(context)
        scanEngine = ScanEngine(context)
        // The offline app must initialize even when no backend URL is configured.
        prismApi = ApiClient.createOrNull()
    }

    fun context(): Context = appContext

    fun engine(): ScanEngine = scanEngine

    fun settings(): SettingsDataStore = settingsDataStore

    fun api(): PrismApi? = prismApi
}

