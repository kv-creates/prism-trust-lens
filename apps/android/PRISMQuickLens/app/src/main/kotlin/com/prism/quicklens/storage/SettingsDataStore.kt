package com.prism.quicklens.storage

import android.content.Context
import android.content.SharedPreferences
import com.prism.quicklens.model.AppSettings

class SettingsDataStore(private val context: Context) {

    private val PREFS_NAME = "prism_settings"

    private fun getPrefs(): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun saveSettings(settings: AppSettings) {
        val editor = getPrefs().edit()
        editor.putBoolean("offline_mode_enabled", settings.offlineModeEnabled)
        editor.putBoolean("online_verification_enabled", settings.onlineVerificationEnabled)
        editor.putBoolean("floating_lens_enabled", settings.floatingLensEnabled)
        editor.putString("language", settings.language)
        editor.putBoolean("capture_permission_explained", settings.capturePermissionExplained)
        editor.apply()
    }

    suspend fun loadSettings(): AppSettings {
        val prefs = getPrefs()
        return AppSettings(
            offlineModeEnabled = prefs.getBoolean("offline_mode_enabled", true),
            onlineVerificationEnabled = prefs.getBoolean("online_verification_enabled", false),
            floatingLensEnabled = prefs.getBoolean("floating_lens_enabled", false),
            language = prefs.getString("language", "en") ?: "en",
            capturePermissionExplained = prefs.getBoolean("capture_permission_explained", false),
        )
    }

    suspend fun setFloatingLensEnabled(enabled: Boolean) {
        val editor = getPrefs().edit()
        editor.putBoolean("floating_lens_enabled", enabled)
        editor.apply()
    }

    suspend fun setOfflineModeEnabled(enabled: Boolean) {
        val editor = getPrefs().edit()
        editor.putBoolean("offline_mode_enabled", enabled)
        editor.apply()
    }

    suspend fun setOnlineVerificationEnabled(enabled: Boolean) {
        val editor = getPrefs().edit()
        editor.putBoolean("online_verification_enabled", enabled)
        editor.apply()
    }

    suspend fun setLanguage(language: String) {
        val editor = getPrefs().edit()
        editor.putString("language", language)
        editor.apply()
    }

    suspend fun setCapturePermissionExplained(explained: Boolean) {
        val editor = getPrefs().edit()
        editor.putBoolean("capture_permission_explained", explained)
        editor.apply()
    }
}
