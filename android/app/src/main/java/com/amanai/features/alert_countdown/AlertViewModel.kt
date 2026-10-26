package com.amanai.features.alert_countdown

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.amanai.data.HistoricalAlert
import com.amanai.data.HistoricalAlertCategory
import com.amanai.data.HistoricalAlertStatus
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class AlertViewModel(
    private val context: android.content.Context? = null,
    private val preferenceManager: com.amanai.data.local.PreferenceManager? = null,
    private val locationProvider: com.amanai.location.LocationProvider? = null,
    private val alertRepository: com.amanai.network.AlertRepository = com.amanai.network.AlertRepository()
) : ViewModel() {

    private val _secondsRemaining = MutableStateFlow(preferenceManager?.alertDelay ?: 10)
    val secondsRemaining: StateFlow<Int> = _secondsRemaining.asStateFlow()

    private val _isAlertSent = MutableStateFlow(false)
    val isAlertSent: StateFlow<Boolean> = _isAlertSent.asStateFlow()

    private var countdownJob: Job? = null

    fun startCountdown(isPanic: Boolean = false) {
        countdownJob?.cancel()
        
        // Use a shorter 5-second countdown for panic triggers
        if (isPanic) {
            _secondsRemaining.value = 5
        } else {
            _secondsRemaining.value = preferenceManager?.alertDelay ?: 10
        }

        val audioScore = com.amanai.data.GlobalMonitoringState.audioScore.value
        val motionScore = com.amanai.data.GlobalMonitoringState.motionScore.value
        val riskLevel = (maxOf(audioScore, motionScore) * 100).toInt()
        
        saveAlertToHistory(
            title = if (isPanic) "Panic Triggered" else "Potential Danger Detected",
            subtitle = if (isPanic) "Emergency protocol initiated via physical trigger." else "Sensors detected high risk activity ($riskLevel%). Starting 10s countdown.",
            category = if (isPanic) HistoricalAlertCategory.PANIC else HistoricalAlertCategory.SECURITY,
            status = HistoricalAlertStatus.DETECTED,
            riskLevel = if (isPanic) 100 else riskLevel
        )
        
        countdownJob = viewModelScope.launch {
            while (_secondsRemaining.value > 0) {
                delay(1000)
                _secondsRemaining.value -= 1
            }
            _isAlertSent.value = true
            sendAlert(isPanic = isPanic)
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        saveAlertToHistory(
            title = "Potential Danger - Canceled",
            subtitle = "The user manually dismissed the potential danger detection.",
            category = HistoricalAlertCategory.SECURITY,
            status = HistoricalAlertStatus.CANCELED,
            riskLevel = 0
        )
        _secondsRemaining.value = preferenceManager?.alertDelay ?: 10
    }

    fun confirmAlert(isPanic: Boolean = false) {
        countdownJob?.cancel()
        _isAlertSent.value = true
        saveAlertToHistory(
            title = if (isPanic) "Panic Protocol Confirmed" else "Manual SOS Triggered",
            subtitle = if (isPanic) "User confirmed emergency via physical trigger." else "User initiated emergency protocols via SOS button.",
            category = if (isPanic) HistoricalAlertCategory.PANIC else HistoricalAlertCategory.SECURITY,
            status = HistoricalAlertStatus.DETECTED,
            riskLevel = 100
        )
        sendAlert(isManual = true, isPanic = isPanic)
    }

    private fun sendAlert(isManual: Boolean = false, isPanic: Boolean = false) {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            com.amanai.data.GlobalAlertState.updateStatus(com.amanai.data.AlertStatus.SENDING)
            try {
                val location = locationProvider?.getCurrentLocation() ?: com.amanai.network.Location(0.0, 0.0)
                com.amanai.data.GlobalAlertState.setLastLocation(location)
                val audioScore = com.amanai.data.GlobalMonitoringState.audioScore.value
                val motionScore = com.amanai.data.GlobalMonitoringState.motionScore.value
                val (bpm, _) = com.amanai.data.GlobalSafetyState.getCurrentBiometrics()
                
                val contacts = mutableListOf<Map<String, String>>()
                val stateContacts = mutableListOf<com.amanai.data.ContactInfo>()
                
                preferenceManager?.let { pref ->
                    pref.contact1Name?.takeIf { it.isNotEmpty() }?.let { name ->
                        val phone = pref.contact1Phone ?: ""
                        contacts.add(mapOf("name" to name, "phone" to phone))
                        stateContacts.add(com.amanai.data.ContactInfo(name, phone))
                    }
                    pref.contact2Name?.takeIf { it.isNotEmpty() }?.let { name ->
                        val phone = pref.contact2Phone ?: ""
                        contacts.add(mapOf("name" to name, "phone" to phone))
                        stateContacts.add(com.amanai.data.ContactInfo(name, phone))
                    }
                    pref.contact3Name?.takeIf { it.isNotEmpty() }?.let { name ->
                        val phone = pref.contact3Phone ?: ""
                        contacts.add(mapOf("name" to name, "phone" to phone))
                        stateContacts.add(com.amanai.data.ContactInfo(name, phone))
                    }
                }

                com.amanai.data.GlobalAlertState.setSentContacts(stateContacts)

                val riskLevel = (maxOf(audioScore, motionScore) * 100).toInt()
                
                // 1. Generate WhatsApp Rapport
                val rapport = buildString {
                    append("*AMAN-AI EMERGENCY ALERT*\n\n")
                    append("*Status:* High Risk Detected\n")
                    append("*Risk Level:* $riskLevel%\n")
                    append("*Location:* https://www.google.com/maps/search/?api=1&query=${location.lat},${location.lon}\n")
                    append("*Audio Risk:* ${(audioScore * 100).toInt()}%\n")
                    append("*Motion Risk:* ${(motionScore * 100).toInt()}%\n")
                    if (bpm > 0) append("*Heart Rate:* $bpm BPM\n")
                    append("\nPlease check on me immediately!")
                }
                com.amanai.data.GlobalAlertState.setWhatsappMessage(rapport)

                // 2. Send to Backend (Legacy/Custom Storage)
                val request = com.amanai.network.AlertRequest(
                    userId = preferenceManager?.userId ?: "anonymous",
                    riskLevel = riskLevel,
                    location = location,
                    scores = mapOf("audio" to audioScore, "motion" to motionScore),
                    contacts = contacts
                )

                val backendResult = alertRepository.sendAlert(request)
                var deliveryReportJson: String? = null
                if (backendResult.isSuccess) {
                    android.util.Log.i("AlertViewModel", "Alert stored in backend")
                    com.amanai.data.GlobalAlertState.setIsSavedInDb(true)
                    val response = backendResult.getOrNull()
                    if (response != null && response.deliveryReport != null) {
                        com.amanai.data.GlobalAlertState.setDeliveryReport(response.deliveryReport)
                        deliveryReportJson = com.google.gson.Gson().toJson(response.deliveryReport)
                    }
                } else {
                    com.amanai.data.GlobalAlertState.setIsSavedInDb(false)
                    val error = backendResult.exceptionOrNull()
                    com.amanai.data.GlobalAlertState.setErrorMessage(error?.message ?: "Erreur de connexion au serveur AMAN-AI")
                }

                // 3. Send via Firebase Functions
                try {
                    val functions = FirebaseFunctions.getInstance()
                    
                    // The existing Firebase function 'sendAlert' expects:
                    // { riskLevel, location: { lat, lon }, scores, contacts }
                    val data = hashMapOf(
                        "riskLevel" to riskLevel,
                        "location" to mapOf(
                            "lat" to location.lat,
                            "lon" to location.lon
                        ),
                        "scores" to mapOf("audio" to audioScore, "motion" to motionScore),
                        "contacts" to contacts,
                        "bpm" to bpm,
                        "rapport" to rapport // Extra info for app-side display
                    )
                    
                    val fbResult = functions
                        .getHttpsCallable("sendAlert")
                        .call(data)
                        .await()
                    
                    val fbData = fbResult.data as? Map<String, Any>
                    val alertId = fbData?.get("alertId")?.toString() ?: "fb_${System.currentTimeMillis()}"
                    com.amanai.data.GlobalAlertState.setFirebaseTrackingId(alertId)
                    
                    android.util.Log.i("AlertViewModel", "Firebase alert sent: $alertId")
                    
                    // 4. Send Direct SMS from Phone (Backup/Direct notification)
                    try {
                        val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            context?.getSystemService(android.telephony.SmsManager::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            android.telephony.SmsManager.getDefault()
                        }
                        
                        stateContacts.forEach { contact ->
                            if (contact.phone.isNotEmpty()) {
                                try {
                                    // Divide message if it's too long for a single SMS
                                    val parts = smsManager?.divideMessage(rapport)
                                    if (parts != null) {
                                        smsManager?.sendMultipartTextMessage(contact.phone, null, parts, null, null)
                                    }
                                    android.util.Log.i("AlertViewModel", "SMS sent to ${contact.name}")
                                } catch (e: Exception) {
                                    android.util.Log.e("AlertViewModel", "Failed to send SMS to ${contact.name}: ${e.message}")
                                }
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("AlertViewModel", "SMS Manager failed: ${e.message}")
                    }

                com.amanai.data.GlobalAlertState.updateStatus(com.amanai.data.AlertStatus.SENT)
                saveAlertToHistory(
                    title = if (isManual) "Manual Emergency Alert" else "Emergency Alert Sent",
                    subtitle = (if (isManual) "Triggered by user. " else "Auto-triggered. ") + 
                               "Risk level: $riskLevel%. Contacts notified.",
                    category = if (isPanic) HistoricalAlertCategory.PANIC else HistoricalAlertCategory.SECURITY,
                    status = HistoricalAlertStatus.SENT,
                    riskLevel = riskLevel,
                    deliveryReportJson = deliveryReportJson
                )
            } catch (e: Exception) {
                android.util.Log.e("AlertViewModel", "Firebase call failed: ${e.message}")
                // Still mark as SENT if backend succeeded, or FAILED if both failed
                if (backendResult.isSuccess) {
                    com.amanai.data.GlobalAlertState.updateStatus(com.amanai.data.AlertStatus.SENT)
                    com.amanai.data.GlobalAlertState.setFirebaseTrackingId("ERROR: ${e.message}")
                    saveAlertToHistory(
                        title = "Emergency Alert Sent",
                        subtitle = "Sent via backup channel. Firebase failed: ${e.message}",
                        category = if (isPanic) HistoricalAlertCategory.PANIC else HistoricalAlertCategory.SECURITY,
                        status = HistoricalAlertStatus.SENT,
                        riskLevel = riskLevel,
                        deliveryReportJson = deliveryReportJson
                    )
                } else {
                    val alertId = "offline_${System.currentTimeMillis()}"
                    com.amanai.data.GlobalAlertState.setIsOfflinePending(true)
                    com.amanai.data.GlobalAlertState.setIsSavedInDb(false)
                    com.amanai.data.GlobalAlertState.setFirebaseTrackingId("PENDING_SYNC_$alertId")
                    
                    // Trigger Local backup SMS notification
                    try {
                        val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            context?.getSystemService(android.telephony.SmsManager::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            android.telephony.SmsManager.getDefault()
                        }
                        stateContacts.forEach { contact ->
                            if (contact.phone.isNotEmpty()) {
                                try {
                                    val parts = smsManager?.divideMessage(rapport)
                                    if (parts != null) {
                                        smsManager?.sendMultipartTextMessage(contact.phone, null, parts, null, null)
                                    }
                                    android.util.Log.i("AlertViewModel", "Offline SMS sent to ${contact.name}")
                                } catch (e2: Exception) {
                                    android.util.Log.e("AlertViewModel", "Offline SMS Backup failed for ${contact.name}: ${e2.message}")
                                }
                            }
                        }
                    } catch (e2: Exception) {
                        android.util.Log.e("AlertViewModel", "Offline SMS Manager failed: ${e2.message}")
                    }

                    queueOfflineAlert(
                        id = alertId,
                        userId = preferenceManager?.userId ?: "anonymous",
                        riskLevel = riskLevel,
                        lat = location.lat,
                        lon = location.lon,
                        audioScore = audioScore,
                        motionScore = motionScore,
                        bpm = bpm,
                        contacts = contacts,
                        rapport = rapport
                    )

                    com.amanai.data.GlobalAlertState.updateStatus(com.amanai.data.AlertStatus.SENT)
                    
                    saveAlertToHistory(
                        title = if (isManual) "Alerte de détresse (Hors-ligne)" else "Alerte automatique (Hors-ligne)",
                        subtitle = "Sauvegardée localement. En attente de connexion pour transmission au serveur. SMS envoyé.",
                        category = if (isPanic) HistoricalAlertCategory.PANIC else HistoricalAlertCategory.SECURITY,
                        status = HistoricalAlertStatus.FAILED,
                        riskLevel = riskLevel,
                        isOfflinePending = true,
                        customId = alertId
                    )
                }
            }
        } catch (e: Exception) {
            com.amanai.data.GlobalAlertState.setIsSavedInDb(false)
            com.amanai.data.GlobalAlertState.setErrorMessage(e.message ?: "Unknown Exception")
            com.amanai.data.GlobalAlertState.updateStatus(com.amanai.data.AlertStatus.FAILED)
            android.util.Log.e("AlertViewModel", "Error in sendAlert: ${e.message}")
            saveAlertToHistory(
                title = "System Error",
                subtitle = "Alert failed due to internal error: ${e.message}",
                category = HistoricalAlertCategory.SYSTEM,
                status = HistoricalAlertStatus.FAILED,
                riskLevel = 0
            )
        }
    }
}

    private fun queueOfflineAlert(
        id: String,
        userId: String,
        riskLevel: Int,
        lat: Double,
        lon: Double,
        audioScore: Float,
        motionScore: Float,
        bpm: Int,
        contacts: List<Map<String, String>>,
        rapport: String
    ) {
        val pref = preferenceManager ?: return
        try {
            val gson = Gson()
            val type = object : TypeToken<MutableList<com.amanai.data.PendingOfflineAlert>>() {}.type
            val pendingList: MutableList<com.amanai.data.PendingOfflineAlert> = try {
                gson.fromJson(pref.pendingAlertsJson, type) ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            val newPending = com.amanai.data.PendingOfflineAlert(
                id = id,
                userId = userId,
                riskLevel = riskLevel,
                lat = lat,
                lon = lon,
                audioScore = audioScore,
                motionScore = motionScore,
                bpm = bpm,
                contacts = contacts,
                rapport = rapport
            )
            
            pendingList.add(newPending)
            pref.pendingAlertsJson = gson.toJson(pendingList)
            android.util.Log.i("AlertViewModel", "Alert $id queued offline successfully!")
        } catch (e: Exception) {
            android.util.Log.e("AlertViewModel", "Failed to queue offline alert: ${e.message}")
        }
    }

    private fun saveAlertToHistory(
        title: String,
        subtitle: String,
        category: HistoricalAlertCategory,
        status: HistoricalAlertStatus,
        riskLevel: Int,
        deliveryReportJson: String? = null,
        isOfflinePending: Boolean = false,
        customId: String? = null
    ) {
        val pref = preferenceManager ?: return
        try {
            val gson = Gson()
            val historyType = object : TypeToken<MutableList<HistoricalAlert>>() {}.type
            val existingHistory: MutableList<HistoricalAlert> = try {
                gson.fromJson(pref.alertHistoryJson, historyType) ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            val alertId = customId ?: System.currentTimeMillis().toString()
            val existingIndex = existingHistory.indexOfFirst { it.id == alertId }
            
            val newEvent = HistoricalAlert(
                id = alertId,
                title = title,
                subtitle = subtitle,
                timestamp = if (existingIndex >= 0) existingHistory[existingIndex].timestamp else System.currentTimeMillis(),
                category = category,
                status = status,
                riskLevel = riskLevel,
                deliveryReportJson = deliveryReportJson,
                isOfflinePending = isOfflinePending
            )
            
            if (existingIndex >= 0) {
                existingHistory[existingIndex] = newEvent
            } else {
                existingHistory.add(0, newEvent) // Add to top
            }
            
            // Keep only last 50
            val trimmedHistory = existingHistory.take(50)
            pref.alertHistoryJson = gson.toJson(trimmedHistory)
        } catch (e: Exception) {
            android.util.Log.e("AlertViewModel", "Failed to save history: ${e.message}")
        }
    }
}
