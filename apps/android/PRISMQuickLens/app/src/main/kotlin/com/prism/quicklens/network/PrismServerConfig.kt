package com.prism.quicklens.network

import android.content.Context
import com.prism.quicklens.BuildConfig

/** User-configurable URL for a PRISM API running on the user's own computer. */
object PrismServerConfig {
    private const val PREFS_NAME = "prism_local_server"
    private const val KEY_BASE_URL = "base_url"

    fun get(context: Context): String {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BASE_URL, null)
        return (saved ?: BuildConfig.PRISM_API_BASE_URL).trim().trimEnd('/')
    }

    fun save(context: Context, baseUrl: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, baseUrl.trim().trimEnd('/'))
            .apply()
    }
}
