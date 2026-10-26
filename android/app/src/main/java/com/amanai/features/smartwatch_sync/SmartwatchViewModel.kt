package com.amanai.features.smartwatch_sync

import android.content.Context
import androidx.lifecycle.ViewModel
import com.amanai.data.wearable.WearableManager
import kotlinx.coroutines.flow.StateFlow

class SmartwatchViewModel(context: Context) : ViewModel() {
    private val wearableManager = WearableManager.getInstance(context)
    private val bleHeartRateManager = com.amanai.data.wearable.BleHeartRateManager.getInstance(context)

    val heartRate: StateFlow<Int?> = wearableManager.heartRate
    val temperature: StateFlow<Float?> = wearableManager.temperature
    val isConnected: StateFlow<Boolean> = wearableManager.isConnected
    val connectedNodes = wearableManager.connectedNodes

    val isSimulationActive: StateFlow<Boolean> = wearableManager.isSimulationActive
    val simulatedBpm: StateFlow<Int> = wearableManager.simulatedBpm
    val simulatedTemp: StateFlow<Float> = wearableManager.simulatedTemp

    // BLE states
    val bleScanResults = bleHeartRateManager.scanResults
    val bleConnectionState = bleHeartRateManager.connectionState
    val isBleScanning = bleHeartRateManager.isScanningState
    val bleConnectedDeviceName = bleHeartRateManager.connectedDeviceName

    fun refreshConnections() {
        wearableManager.checkConnection()
    }

    fun setSimulationActive(active: Boolean) {
        wearableManager.setSimulationActive(active)
    }

    fun setSimulatedHeartRate(bpm: Int) {
        wearableManager.setSimulatedHeartRate(bpm)
    }

    fun setSimulatedTemperature(temp: Float) {
        wearableManager.setSimulatedTemperature(temp)
    }

    fun startBleScan() {
        bleHeartRateManager.startScan()
    }

    fun stopBleScan() {
        bleHeartRateManager.stopScan()
    }

    fun connectBleDevice(device: android.bluetooth.BluetoothDevice) {
        bleHeartRateManager.connect(device)
    }

    fun disconnectBleDevice() {
        bleHeartRateManager.disconnect()
    }
}
