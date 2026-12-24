package com.prism.quicklens.di

import android.content.Context
import com.prism.quicklens.ml.ScanEngine
import com.prism.quicklens.storage.SettingsDataStore

/** App-scoped providers for the offline-only Android runtime. */
object AppModule {
    private lateinit var appContext: Context
    private lateinit var scanEngine: ScanEngine
    private lateinit var settingsDataStore: SettingsDataStore

    fun init(context: Context) {
        appContext = context.applicationContext
        settingsDataStore = SettingsDataStore(appContext)
        scanEngine = ScanEngine(appContext)
    }

    fun context(): Context = appContext
    fun engine(): ScanEngine = scanEngine
    fun settings(): SettingsDataStore = settingsDataStore
}
