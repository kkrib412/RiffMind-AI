package com.example

import kotlinx.coroutines.flow.Flow

class JamSettingsRepository(private val jamSettingsDao: JamSettingsDao) {
    val settingsFlow: Flow<JamSettings?> = jamSettingsDao.getSettingsFlow()

    suspend fun getSettings(): JamSettings? {
        return jamSettingsDao.getSettings()
    }

    suspend fun saveSettings(detectedKey: String, selectedGenre: String) {
        val settings = JamSettings(id = 1, detectedKey = detectedKey, selectedGenre = selectedGenre)
        jamSettingsDao.insertSettings(settings)
    }
}
