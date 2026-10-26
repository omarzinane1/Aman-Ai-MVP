package com.amanai.features.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PermissionsUiState(
    val isMicrophoneGranted: Boolean = false,
    val isActivityGranted: Boolean = false,
    val isLocationGranted: Boolean = false,
    val isNotificationsGranted: Boolean = false,
    val isBatteryOptimized: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val hasPinSet: Boolean = false,
    val isSmsGranted: Boolean = false,
    val isCameraGranted: Boolean = false
) {
    val allRequiredGranted: Boolean
        get() = isMicrophoneGranted && isActivityGranted && isLocationGranted && isSmsGranted && isCameraGranted
}

class PermissionsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PermissionsUiState())
    val uiState: StateFlow<PermissionsUiState> = _uiState.asStateFlow()

    fun checkPermissions(context: Context) {
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            val isBatteryExempt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            } else true

            val areNotificationsEnabled = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

            val preferenceManager = com.amanai.data.local.PreferenceManager(context)

            _uiState.update { state ->
                state.copy(
                    isMicrophoneGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO),
                    isActivityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        hasPermission(context, Manifest.permission.ACTIVITY_RECOGNITION)
                    } else true,
                    isLocationGranted = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) || 
                                        hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION),
                    isNotificationsGranted = areNotificationsEnabled,
                    isBatteryOptimized = isBatteryExempt,
                    isBiometricEnabled = preferenceManager.isBiometricEnabled,
                    hasPinSet = preferenceManager.userPin != null,
                    isSmsGranted = hasPermission(context, Manifest.permission.SEND_SMS),
                    isCameraGranted = hasPermission(context, Manifest.permission.CAMERA)
                )
            }
            android.util.Log.d("AMAN-AI", "Permissions status updated: ${_uiState.value}")
        } catch (e: Exception) {
            android.util.Log.e("AMAN-AI", "Error checking permissions: ${e.message}", e)
        }
    }

    fun toggleBiometric(context: Context, enabled: Boolean, onNeedsEnrollment: () -> Unit = {}) {
        if (enabled) {
            val biometricManager = androidx.biometric.BiometricManager.from(context)
            val authStatus = biometricManager.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            
            if (authStatus != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                android.util.Log.d("AMAN-AI", "Biometric enrollment needed, status: $authStatus")
                onNeedsEnrollment()
                return
            }
        }
        
        val preferenceManager = com.amanai.data.local.PreferenceManager(context)
        preferenceManager.isBiometricEnabled = enabled
        _uiState.update { it.copy(isBiometricEnabled = enabled) }
    }

    private fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun updatePermissionStatus(permission: String, isGranted: Boolean) {
        android.util.Log.d("AMAN-AI", "Updating permission: $permission granted: $isGranted")
        try {
            _uiState.update { state ->
                when (permission) {
                    Manifest.permission.RECORD_AUDIO -> state.copy(isMicrophoneGranted = isGranted)
                    Manifest.permission.ACTIVITY_RECOGNITION -> state.copy(isActivityGranted = isGranted)
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION -> state.copy(isLocationGranted = isGranted)
                    Manifest.permission.POST_NOTIFICATIONS -> state.copy(isNotificationsGranted = isGranted)
                    Manifest.permission.SEND_SMS -> state.copy(isSmsGranted = isGranted)
                    Manifest.permission.CAMERA -> state.copy(isCameraGranted = isGranted)
                    else -> state
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("AMAN-AI", "Error in updatePermissionStatus: ${e.message}")
        }
    }
}
