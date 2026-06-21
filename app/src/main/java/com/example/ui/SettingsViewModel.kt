package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.GestureSettings
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SettingsRepository

    val settingsState: StateFlow<GestureSettings>

    init {
        val database = AppDatabase.getInstance(application)
        repository = SettingsRepository(database.gestureSettingsDao())

        settingsState = repository.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GestureSettings()
        )

        // Initialize default row if missing
        viewModelScope.launch {
            repository.getSettings()
        }
    }

    fun updateSettings(settings: GestureSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    fun setServiceActive(active: Boolean) {
        val current = settingsState.value
        updateSettings(current.copy(isActive = active))
    }

    fun setBarHeight(dp: Int) {
        val current = settingsState.value
        updateSettings(current.copy(barHeightDp = dp))
    }

    fun setSensitivity(px: Int) {
        val current = settingsState.value
        updateSettings(current.copy(sensitivityPx = px))
    }

    fun setLeftRatio(ratio: Float) {
        val current = settingsState.value
        updateSettings(current.copy(leftRatio = ratio))
    }

    fun setRightRatio(ratio: Float) {
        val current = settingsState.value
        updateSettings(current.copy(rightRatio = ratio))
    }

    fun setVibrationEnabled(enabled: Boolean) {
        val current = settingsState.value
        updateSettings(current.copy(vibrationEnabled = enabled))
    }

    fun setVibrationDuration(ms: Int) {
        val current = settingsState.value
        updateSettings(current.copy(vibrationDurationMs = ms))
    }

    fun setIndicatorColor(hex: String) {
        val current = settingsState.value
        updateSettings(current.copy(colorHex = hex))
    }

    fun setShowIndicators(show: Boolean) {
        val current = settingsState.value
        updateSettings(current.copy(showIndicators = show))
    }
}
