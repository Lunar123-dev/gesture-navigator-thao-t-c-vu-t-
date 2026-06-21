package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val dao: GestureSettingsDao) {

    // Ensure we always have non-null settings
    val settingsFlow: Flow<GestureSettings> = dao.getSettingsFlow().map {
        it ?: GestureSettings()
    }

    suspend fun getSettings(): GestureSettings {
        val current = dao.getSettings()
        if (current == null) {
            val defaultSettings = GestureSettings()
            dao.saveSettings(defaultSettings)
            return defaultSettings
        }
        return current
    }

    suspend fun saveSettings(settings: GestureSettings) {
        dao.saveSettings(settings)
    }
}
