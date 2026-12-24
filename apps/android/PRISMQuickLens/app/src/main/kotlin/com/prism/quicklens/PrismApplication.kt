package com.prism.quicklens

import android.app.Application
import com.prism.quicklens.di.AppModule
import com.prism.quicklens.storage.PrismCache

class PrismApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize any app-level singletons here
        AppModule.init(this)
        runCatching { PrismCache.prune(this) }
    }
}

