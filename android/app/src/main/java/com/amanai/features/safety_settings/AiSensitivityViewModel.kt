package com.amanai.features.safety_settings

import androidx.lifecycle.ViewModel
import com.amanai.data.local.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class AiSensitivityUiState(
    val audioSensitivity: Float = 1.0f,
    val motionSensitivity: Float = 1.0f,
    val riskThreshold: Float = 0.7f,
    val persistenceCount: Int = 3,
    val autoEscalate: Boolean = true,
    val monitoringPauseDuration: Int = 30,
    val sensorBias: Float = 0.5f,
    val activeProfile: String = "Standard",
    val isPanicTriggerEnabled: Boolean = false,
    val panicTapCount: Int = 3,
    val panicTapInterval: Int = 1000,
    val liveRiskLevel: String = "Low",
    val liveStatus: String = "SECURE",
    val isWatchConnected: Boolean = false,
    val watchHeartRate: Int? = null
)


class AiSensitivityViewModel(
    private val preferenceManager: PreferenceManager,
    private val context: android.content.Context
) : ViewModel() {
    private val wearableManager = com.amanai.data.wearable.WearableManager.getInstance(context)
    private val _uiState = MutableStateFlow(AiSensitivityUiState())
    val uiState: StateFlow<AiSensitivityUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
        observeLiveMonitoring()
    }

    private fun observeLiveMonitoring() {
        viewModelScope.launch {
            com.amanai.data.GlobalMonitoringState.riskLevel.collect { risk ->
                _uiState.update { it.copy(liveRiskLevel = risk) }
            }
        }
        viewModelScope.launch {
            com.amanai.data.GlobalMonitoringState.status.collect { status ->
                _uiState.update { it.copy(liveStatus = status) }
            }
        }
        viewModelScope.launch {
            wearableManager.isConnected.collect { isConnected ->
                _uiState.update { it.copy(isWatchConnected = isConnected) }
            }
        }
        viewModelScope.launch {
            wearableManager.heartRate.collect { bpm ->
                _uiState.update { it.copy(watchHeartRate = bpm) }
            }
        }
    }

    private fun loadSettings() {
        _uiState.update { it.copy(
            audioSensitivity = preferenceManager.audioSensitivity,
            motionSensitivity = preferenceManager.motionSensitivity,
            riskThreshold = preferenceManager.riskThreshold,
            persistenceCount = preferenceManager.persistenceCount,
            autoEscalate = preferenceManager.autoEscalate,
            monitoringPauseDuration = preferenceManager.monitoringPauseDuration,
            sensorBias = preferenceManager.sensorBias,
            activeProfile = preferenceManager.activeProfile,
            isPanicTriggerEnabled = preferenceManager.isPanicTriggerEnabled,
            panicTapCount = preferenceManager.panicTapCount,
            panicTapInterval = preferenceManager.panicTapInterval
        ) }

    }

    fun updateAudioSensitivity(value: Float) {
        _uiState.update { it.copy(audioSensitivity = value) }
    }

    fun updateMotionSensitivity(value: Float) {
        _uiState.update { it.copy(motionSensitivity = value) }
    }

    fun updateRiskThreshold(value: Float) {
        _uiState.update { it.copy(riskThreshold = value) }
    }

    fun updatePersistenceCount(value: Int) {
        _uiState.update { it.copy(persistenceCount = value) }
    }

    fun updateAutoEscalate(value: Boolean) {
        _uiState.update { it.copy(autoEscalate = value) }
        preferenceManager.autoEscalate = value // Immediate save
    }

    fun updatePauseDuration(value: Int) {
        _uiState.update { it.copy(monitoringPauseDuration = value) }
    }

    fun updateSensorBias(value: Float) {
        _uiState.update { it.copy(sensorBias = value) }
    }

    fun updatePanicTriggerEnabled(value: Boolean) {
        _uiState.update { it.copy(isPanicTriggerEnabled = value) }
        preferenceManager.isPanicTriggerEnabled = value // Immediate save
    }

    fun updatePanicTapCount(value: Int) {
        _uiState.update { it.copy(panicTapCount = value) }
    }

    fun updatePanicTapInterval(value: Int) {
        _uiState.update { it.copy(panicTapInterval = value) }
    }

    fun applyProfile(profileName: String) {
        _uiState.update { state ->
            val newState = when (profileName) {
                "Quiet Home" -> state.copy(
                    audioSensitivity = 1.2f,
                    motionSensitivity = 0.8f,
                    riskThreshold = 0.8f,
                    sensorBias = 0.3f,
                    activeProfile = profileName
                )
                "Urban Noise" -> state.copy(
                    audioSensitivity = 0.7f,
                    motionSensitivity = 1.1f,
                    riskThreshold = 0.65f,
                    sensorBias = 0.7f,
                    activeProfile = profileName
                )
                "High Activity" -> state.copy(
                    audioSensitivity = 0.9f,
                    motionSensitivity = 0.6f,
                    riskThreshold = 0.75f,
                    sensorBias = 0.4f,
                    activeProfile = profileName
                )
                else -> state.copy(
                    audioSensitivity = 1.0f,
                    motionSensitivity = 1.0f,
                    riskThreshold = 0.7f,
                    sensorBias = 0.5f,
                    activeProfile = "Standard"
                )
            }
            newState
        }
        // Applying profile should also save to preferences immediately to be useful
        saveSettings()
    }


    fun saveSettings() {
        preferenceManager.audioSensitivity = _uiState.value.audioSensitivity
        preferenceManager.motionSensitivity = _uiState.value.motionSensitivity
        preferenceManager.riskThreshold = _uiState.value.riskThreshold
        preferenceManager.persistenceCount = _uiState.value.persistenceCount
        preferenceManager.autoEscalate = _uiState.value.autoEscalate
        preferenceManager.monitoringPauseDuration = _uiState.value.monitoringPauseDuration
        preferenceManager.sensorBias = _uiState.value.sensorBias
        preferenceManager.activeProfile = _uiState.value.activeProfile
        preferenceManager.isPanicTriggerEnabled = _uiState.value.isPanicTriggerEnabled
        preferenceManager.panicTapCount = _uiState.value.panicTapCount
        preferenceManager.panicTapInterval = _uiState.value.panicTapInterval
    }


    fun resetToDefaults() {
        _uiState.update { AiSensitivityUiState() }
        saveSettings()
    }
}
