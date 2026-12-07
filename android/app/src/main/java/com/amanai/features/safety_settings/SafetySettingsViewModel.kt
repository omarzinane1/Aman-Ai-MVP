package com.amanai.features.safety_settings

import android.content.Context
import androidx.lifecycle.ViewModel
import com.amanai.data.local.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class SafetySettingsUiState(
    val isBiometricEnabled: Boolean = false,
    val userPin: String? = null,
    val isWatchConnected: Boolean = false,
    val isAutoEscalate: Boolean = true,
    val riskScore: Float = 0f,
    val apiBaseUrl: String = ""
)

class SafetySettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SafetySettingsUiState())
    val uiState: StateFlow<SafetySettingsUiState> = _uiState.asStateFlow()

    fun loadSettings(context: Context) {
        val preferenceManager = PreferenceManager(context)
        _uiState.update { it.copy(
            isBiometricEnabled = preferenceManager.isBiometricEnabled,
            userPin = preferenceManager.userPin,
            isAutoEscalate = preferenceManager.autoEscalate,
            apiBaseUrl = preferenceManager.apiBaseUrl
        ) }
        
        observeWatchStatus(context)
        observeMonitoringStatus()
    }

    private fun observeWatchStatus(context: Context) {
        val wearableManager = com.amanai.data.wearable.WearableManager.getInstance(context)
        viewModelScope.launch {
            wearableManager.isConnected.collect { connected ->
                _uiState.update { it.copy(isWatchConnected = connected) }
            }
        }
    }

    private fun observeMonitoringStatus() {
        viewModelScope.launch {
            com.amanai.data.GlobalMonitoringState.audioScore.collect { audio ->
                val motion = com.amanai.data.GlobalMonitoringState.motionScore.value
                _uiState.update { it.copy(riskScore = (audio + motion) / 2f) }
            }
        }
    }

    fun toggleAutoEscalate(context: Context, enabled: Boolean) {
        val preferenceManager = PreferenceManager(context)
        preferenceManager.autoEscalate = enabled
        _uiState.update { it.copy(isAutoEscalate = enabled) }
    }

    fun toggleBiometric(context: Context, enabled: Boolean, onNeedsEnrollment: () -> Unit = {}) {
        if (enabled) {
            val biometricManager = androidx.biometric.BiometricManager.from(context)
            val canAuth = biometricManager.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            if (canAuth != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                onNeedsEnrollment()
                return
            }
        }
        
        val preferenceManager = PreferenceManager(context)
        preferenceManager.isBiometricEnabled = enabled
        _uiState.update { it.copy(isBiometricEnabled = enabled) }
    }

    fun updateApiBaseUrl(context: Context, url: String) {
        val preferenceManager = PreferenceManager(context)
        preferenceManager.apiBaseUrl = url
        _uiState.update { it.copy(apiBaseUrl = preferenceManager.apiBaseUrl) }
    }
}
