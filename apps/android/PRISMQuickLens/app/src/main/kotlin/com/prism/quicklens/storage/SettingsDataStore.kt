package com.prism.quicklens.storage

import android.content.Context
import java.io.IOException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.prism.quicklens.model.AppSettings
import kotlinx.coroutines.flow.first

private val Context.prismSettingsDataStore by preferencesDataStore(name = "prism_settings")

/**
 * Persistent app settings backed by Jetpack Preferences DataStore.
 * All reads and writes are suspendable and safe to call from coroutines.
 */
class SettingsDataStore(private val context: Context) {

    private companion object {
        val OFFLINE_MODE_ENABLED = booleanPreferencesKey("offline_mode_enabled")
        val ONLINE_VERIFICATION_ENABLED = booleanPreferencesKey("online_verification_enabled")
        val FLOATING_LENS_ENABLED = booleanPreferencesKey("floating_lens_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val CAPTURE_PERMISSION_EXPLAINED = booleanPreferencesKey("capture_permission_explained")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.prismSettingsDataStore.edit { preferences ->
            preferences[OFFLINE_MODE_ENABLED] = settings.offlineModeEnabled
            preferences[ONLINE_VERIFICATION_ENABLED] = settings.onlineVerificationEnabled
            preferences[FLOATING_LENS_ENABLED] = settings.floatingLensEnabled
            preferences[LANGUAGE] = settings.language
            preferences[CAPTURE_PERMISSION_EXPLAINED] = settings.capturePermissionExplained
        }
    }

    suspend fun loadSettings(): AppSettings {
        val preferences = try {
            context.prismSettingsDataStore.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }
        return AppSettings(
            offlineModeEnabled = preferences[OFFLINE_MODE_ENABLED] ?: true,
            onlineVerificationEnabled = preferences[ONLINE_VERIFICATION_ENABLED] ?: false,
            floatingLensEnabled = preferences[FLOATING_LENS_ENABLED] ?: false,
            language = preferences[LANGUAGE] ?: "en",
            capturePermissionExplained = preferences[CAPTURE_PERMISSION_EXPLAINED] ?: false,
        )
    }


    suspend fun hasCompletedOnboarding(): Boolean {
        return try {
            context.prismSettingsDataStore.data.first()[ONBOARDING_COMPLETED] ?: false
        } catch (_: IOException) {
            false
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.prismSettingsDataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setFloatingLensEnabled(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[FLOATING_LENS_ENABLED] = enabled }
    }

    suspend fun setOfflineModeEnabled(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[OFFLINE_MODE_ENABLED] = enabled }
    }

    suspend fun setOnlineVerificationEnabled(enabled: Boolean) {
        context.prismSettingsDataStore.edit { it[ONLINE_VERIFICATION_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: String) {
        context.prismSettingsDataStore.edit { it[LANGUAGE] = language }
    }

    suspend fun setCapturePermissionExplained(explained: Boolean) {
        context.prismSettingsDataStore.edit { it[CAPTURE_PERMISSION_EXPLAINED] = explained }
    }
}
