package com.amanai.features.detection_status

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.amanai.data.GlobalMonitoringState
import com.amanai.service.MonitoringService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import com.amanai.data.wearable.WearableManager

data class DetectionState(
    val riskLevel: String = "Low",
    val integrityStatus: String = "SECURE",
    val isMonitoringActive: Boolean = false,
    val audioScore: Float = 0f,
    val motionScore: Float = 0f,
    val audioHistory: List<Float> = emptyList(),
    val motionHistory: List<Float> = emptyList(),
    val logs: List<AnalysisLog> = emptyList(),
    val audioLevel: Float = 0f,
    val motionMagnitude: Float = 0f,
    val isWatchConnected: Boolean = false,
    val watchHeartRate: Int? = null
)

data class AnalysisLog(
    val title: String,
    val subtitle: String,
    val time: String
)

class DetectionViewModel(application: Application) : AndroidViewModel(application) {

    private val wearableManager = WearableManager.getInstance(application)

    private val _uiState = MutableStateFlow(DetectionState())
    val uiState: StateFlow<DetectionState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                listOf(
                    GlobalMonitoringState.riskLevel,
                    GlobalMonitoringState.status,
                    GlobalMonitoringState.logs,
                    GlobalMonitoringState.isServiceRunning,
                    GlobalMonitoringState.audioScore,
                    GlobalMonitoringState.motionScore,
                    GlobalMonitoringState.audioHistory,
                    GlobalMonitoringState.motionHistory,
                    GlobalMonitoringState.audioLevel,
                    GlobalMonitoringState.motionMagnitude,
                    wearableManager.isConnected,
                    wearableManager.heartRate
                )
            ) { args ->
                DetectionState(
                    riskLevel = args[0] as String,
                    integrityStatus = args[1] as String,
                    logs = args[2] as List<AnalysisLog>,
                    isMonitoringActive = args[3] as Boolean,
                    audioScore = args[4] as Float,
                    motionScore = args[5] as Float,
                    audioHistory = args[6] as List<Float>,
                    motionHistory = args[7] as List<Float>,
                    audioLevel = args[8] as Float,
                    motionMagnitude = args[9] as Float,
                    isWatchConnected = args[10] as Boolean,
                    watchHeartRate = args[11] as Int?
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun toggleMonitoring(context: Context) {
        val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        val hasActivityPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACTIVITY_RECOGNITION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        if (!_uiState.value.isMonitoringActive && (!hasMicPermission || !hasActivityPermission)) {
            android.util.Log.w("AMAN-AI", "Cannot start monitoring: Permissions missing")
            android.widget.Toast.makeText(context, "Please grant all permissions in Settings to enable monitoring", android.widget.Toast.LENGTH_LONG).show()
            return
        }

        val intent = Intent(context, MonitoringService::class.java)
        if (_uiState.value.isMonitoringActive) {
            context.stopService(intent)
        } else {
            context.startForegroundService(intent)
        }
    }
}
