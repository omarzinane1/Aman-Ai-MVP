package com.amanai.features.iot_sync

import androidx.lifecycle.ViewModel
import com.amanai.data.iot.IotManager
import kotlinx.coroutines.flow.StateFlow

class IotViewModel : ViewModel() {
    private val iotManager = IotManager.getInstance()

    val breathingRate: StateFlow<Int?> = iotManager.breathingRate
    val posture: StateFlow<String> = iotManager.posture
    val isBeltConnected: StateFlow<Boolean> = iotManager.isBeltConnected

    val gasLevel: StateFlow<Int> = iotManager.gasLevel
    val isPanicButtonPressed: StateFlow<Boolean> = iotManager.isPanicButtonPressed
    val isEsp32Connected: StateFlow<Boolean> = iotManager.isEsp32Connected

    val isSirenActive: StateFlow<Boolean> = iotManager.isSirenActive
    val isRelayLightsActive: StateFlow<Boolean> = iotManager.isRelayLightsActive

    val isSimulationActive: StateFlow<Boolean> = iotManager.isSimulationActive

    fun setSimulationActive(active: Boolean) {
        iotManager.setSimulationActive(active)
    }

    fun setBeltPosture(posture: String) {
        iotManager.setBeltPosture(posture)
    }

    fun setGasLevel(ppm: Int) {
        iotManager.setGasLevel(ppm)
    }

    fun setPanicButtonPressed(pressed: Boolean) {
        iotManager.setPanicButtonPressed(pressed)
    }

    fun setSirenActive(active: Boolean) {
        iotManager.setSirenActive(active)
    }

    fun setRelayLightsActive(active: Boolean) {
        iotManager.setRelayLightsActive(active)
    }
}
