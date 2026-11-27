package com.example.tikiscanner.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tikiscanner.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tikiscanner_prefs")

data class UserPreferences(
    val operatorAlias: String = "Explorer",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val scanIntervalMs: Long = 1000L,
    val reducedMotion: Boolean = false,
    val cameraReticleGrid: Boolean = true,
    val preferBackCamera: Boolean = true,
    val autoTriggerWifiScan: Boolean = true,
    val defaultFloorLayout: String = "Studio Loft"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val OPERATOR_ALIAS = stringPreferencesKey("operator_alias")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SCAN_INTERVAL_MS = longPreferencesKey("scan_interval_ms")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val CAMERA_RETICLE_GRID = booleanPreferencesKey("camera_reticle_grid")
        val PREFER_BACK_CAMERA = booleanPreferencesKey("prefer_back_camera")
        val AUTO_TRIGGER_WIFI_SCAN = booleanPreferencesKey("auto_trigger_wifi_scan")
        val DEFAULT_FLOOR_LAYOUT = stringPreferencesKey("default_floor_layout")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.LIGHT
        UserPreferences(
            operatorAlias = prefs[Keys.OPERATOR_ALIAS] ?: "Explorer",
            themeMode = theme,
            scanIntervalMs = prefs[Keys.SCAN_INTERVAL_MS] ?: 1000L,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            cameraReticleGrid = prefs[Keys.CAMERA_RETICLE_GRID] ?: true,
            preferBackCamera = prefs[Keys.PREFER_BACK_CAMERA] ?: true,
            autoTriggerWifiScan = prefs[Keys.AUTO_TRIGGER_WIFI_SCAN] ?: true,
            defaultFloorLayout = prefs[Keys.DEFAULT_FLOOR_LAYOUT] ?: "Studio Loft"
        )
    }

    suspend fun setOperatorAlias(alias: String) {
        context.dataStore.edit { it[Keys.OPERATOR_ALIAS] = alias.ifBlank { "Explorer" } }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setScanIntervalMs(intervalMs: Long) {
        context.dataStore.edit { it[Keys.SCAN_INTERVAL_MS] = intervalMs }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setCameraReticleGrid(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAMERA_RETICLE_GRID] = enabled }
    }

    suspend fun setPreferBackCamera(preferBack: Boolean) {
        context.dataStore.edit { it[Keys.PREFER_BACK_CAMERA] = preferBack }
    }

    suspend fun setAutoTriggerWifiScan(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_TRIGGER_WIFI_SCAN] = enabled }
    }

    suspend fun setDefaultFloorLayout(layout: String) {
        context.dataStore.edit { it[Keys.DEFAULT_FLOOR_LAYOUT] = layout }
    }
}
