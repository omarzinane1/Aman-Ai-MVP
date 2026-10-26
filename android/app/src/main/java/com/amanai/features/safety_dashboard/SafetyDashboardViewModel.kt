package com.amanai.features.safety_dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amanai.data.GlobalMonitoringState
import com.amanai.features.detection_status.AnalysisLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class DashboardState(
    val riskLevel: String = "Low",
    val integrityStatus: String = "SECURE",
    val isMonitoringActive: Boolean = false,
    val recentLog: AnalysisLog? = null,
    val isPanicTriggerEnabled: Boolean = false
)

class SafetyDashboardViewModel(private val preferenceManager: com.amanai.data.local.PreferenceManager) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardState())
    val uiState: StateFlow<DashboardState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                GlobalMonitoringState.riskLevel,
                GlobalMonitoringState.status,
                GlobalMonitoringState.isServiceRunning,
                GlobalMonitoringState.logs
            ) { risk, status, running, logs ->
                DashboardState(
                    riskLevel = risk,
                    integrityStatus = status,
                    isMonitoringActive = running,
                    recentLog = logs.firstOrNull(),
                    isPanicTriggerEnabled = preferenceManager.isPanicTriggerEnabled
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun togglePanicTrigger() {
        preferenceManager.isPanicTriggerEnabled = !preferenceManager.isPanicTriggerEnabled
        _uiState.value = _uiState.value.copy(isPanicTriggerEnabled = preferenceManager.isPanicTriggerEnabled)
    }
}
