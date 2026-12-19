package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CameraSettings
import com.example.data.model.CompositionGuideType
import com.example.data.model.ExportQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "framecraft_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val EXPORT_QUALITY = stringPreferencesKey("export_quality")
        val SAVE_TO_DEVICE_GALLERY = booleanPreferencesKey("save_to_device_gallery")
        val DEFAULT_GUIDE = stringPreferencesKey("default_guide")
        val SHOW_HORIZON = booleanPreferencesKey("show_horizon")
        val SHOW_LIVE_HINTS = booleanPreferencesKey("show_live_hints")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val PREFER_NATURAL_TONES = booleanPreferencesKey("prefer_natural_tones")
    }

    val settingsFlow: Flow<CameraSettings> = context.settingsDataStore.data.map { prefs ->
        CameraSettings(
            exportQuality = prefs[Keys.EXPORT_QUALITY]
                ?.let { name -> ExportQuality.entries.firstOrNull { it.name == name } }
                ?: ExportQuality.HIGH,
            saveCopyToDeviceGallery = prefs[Keys.SAVE_TO_DEVICE_GALLERY] ?: true,
            defaultGuide = prefs[Keys.DEFAULT_GUIDE]
                ?.let { name -> CompositionGuideType.entries.firstOrNull { it.name == name } }
                ?: CompositionGuideType.RULE_OF_THIRDS,
            showHorizonLevel = prefs[Keys.SHOW_HORIZON] ?: true,
            showLiveCompositionHints = prefs[Keys.SHOW_LIVE_HINTS] ?: true,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            preferNaturalToneMode = prefs[Keys.PREFER_NATURAL_TONES] ?: true
        )
    }

    suspend fun updateExportQuality(quality: ExportQuality) {
        context.settingsDataStore.edit { it[Keys.EXPORT_QUALITY] = quality.name }
    }

    suspend fun updateSaveCopyToDeviceGallery(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SAVE_TO_DEVICE_GALLERY] = enabled }
    }

    suspend fun updateDefaultGuide(guide: CompositionGuideType) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_GUIDE] = guide.name }
    }

    suspend fun updateShowHorizonLevel(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_HORIZON] = enabled }
    }

    suspend fun updateShowLiveCompositionHints(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_LIVE_HINTS] = enabled }
    }

    suspend fun updateEnableHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ENABLE_HAPTICS] = enabled }
    }

    suspend fun updatePreferNaturalToneMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PREFER_NATURAL_TONES] = enabled }
    }
}
