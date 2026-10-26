package com.amanai.features.alert_history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amanai.data.GlobalMonitoringState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.amanai.data.local.PreferenceManager
import com.amanai.data.HistoricalAlert
import com.amanai.data.HistoricalAlertCategory
import com.amanai.data.HistoricalAlertStatus
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

enum class AlertCategory {
    ALL, SENT, CANCELED, FAILED, PANIC, DELIVERED, SMS_SENT, NO_TOKEN, OFFLINE_PENDING
}

enum class AlertSeverity {
    CRITICAL, WARNING, RESOLVED, AUTO_UPDATE, LOCKED
}

data class AlertEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val time: String,
    val category: AlertCategory,
    val severity: AlertSeverity,
    val section: String, // e.g. "TODAY", "YESTERDAY"
    val isOfflinePending: Boolean = false
)

data class AlertHistoryUiState(
    val events: List<AlertEvent> = emptyList(),
    val filteredEvents: List<AlertEvent> = emptyList(),
    val selectedCategory: AlertCategory = AlertCategory.ALL,
    val safetyRating: String = "98.2%",
    val totalEvents: Int = 0,
    val isSystemOperational: Boolean = true,
    val audioHistory: List<Float> = emptyList(),
    val motionHistory: List<Float> = emptyList()
)

class AlertHistoryViewModel(
    private val preferenceManager: PreferenceManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlertHistoryUiState())
    val uiState: StateFlow<AlertHistoryUiState> = _uiState.asStateFlow()

    init {
        loadHistoryData()
        observeMonitoringState()
        syncOfflineAlerts()
    }

    private fun loadHistoryData() {
        val pref = preferenceManager ?: return
        try {
            val gson = Gson()
            val historyType = object : TypeToken<List<HistoricalAlert>>() {}.type
            val rawHistory: List<HistoricalAlert> = try {
                gson.fromJson(pref.alertHistoryJson, historyType) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            
            val timeFormat = SimpleDateFormat("HH:mm\na", Locale.getDefault())
            val now = Calendar.getInstance()
            
            val events = rawHistory.map { alert ->
                val date = Date(alert.timestamp)
                val cal = Calendar.getInstance().apply { time = date }
                
                val section = when {
                    isSameDay(now, cal) -> "TODAY"
                    isYesterday(now, cal) -> "YESTERDAY"
                    else -> "OLDER"
                }
                
                AlertEvent(
                    id = alert.id,
                    title = alert.title,
                    subtitle = alert.subtitle,
                    time = timeFormat.format(date).uppercase(),
                    category = if (alert.isOfflinePending) {
                        AlertCategory.OFFLINE_PENDING
                    } else if (alert.category == HistoricalAlertCategory.PANIC) {
                        AlertCategory.PANIC
                    } else if (alert.category == HistoricalAlertCategory.RECEIVED) {
                        AlertCategory.DELIVERED
                    } else {
                        val deliveryReport: List<com.amanai.network.ContactDeliveryStatus>? = try {
                            if (!alert.deliveryReportJson.isNullOrEmpty()) {
                                gson.fromJson(alert.deliveryReportJson, object : TypeToken<List<com.amanai.network.ContactDeliveryStatus>>() {}.type)
                            } else null
                        } catch (e: Exception) { null }

                        if (deliveryReport != null && deliveryReport.isNotEmpty()) {
                            val hasDelivered = deliveryReport.any { it.status == "DELIVERED" }
                            val allNotRegistered = deliveryReport.all { it.status == "NOT_REGISTERED" }
                            val allNoToken = deliveryReport.all { it.status == "NO_TOKEN" }
                            
                            when {
                                hasDelivered -> AlertCategory.DELIVERED
                                allNotRegistered -> AlertCategory.SMS_SENT
                                allNoToken -> AlertCategory.NO_TOKEN
                                else -> AlertCategory.SENT
                            }
                        } else {
                            when(alert.status) {
                                HistoricalAlertStatus.DETECTED -> AlertCategory.SENT
                                HistoricalAlertStatus.SENT -> AlertCategory.SENT
                                HistoricalAlertStatus.CANCELED -> AlertCategory.CANCELED
                                HistoricalAlertStatus.FAILED -> AlertCategory.FAILED
                                HistoricalAlertStatus.RECEIVED -> AlertCategory.DELIVERED
                            }
                        }
                    },
                    severity = when(alert.status) {
                        HistoricalAlertStatus.DETECTED -> AlertSeverity.WARNING
                        HistoricalAlertStatus.SENT -> AlertSeverity.CRITICAL
                        HistoricalAlertStatus.FAILED -> AlertSeverity.WARNING
                        HistoricalAlertStatus.CANCELED -> AlertSeverity.RESOLVED
                        HistoricalAlertStatus.RECEIVED -> AlertSeverity.CRITICAL
                    },
                    section = section,
                    isOfflinePending = alert.isOfflinePending
                )
            }

            _uiState.update { it.copy(
                events = events,
                filteredEvents = filterBy(events, it.selectedCategory),
                totalEvents = events.size
            ) }
        } catch (e: Exception) {
            android.util.Log.e("AlertHistoryViewModel", "Failed to load history: ${e.message}")
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun isYesterday(now: Calendar, cal: Calendar): Boolean {
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(yesterday, cal)
    }

    private fun filterBy(events: List<AlertEvent>, category: AlertCategory): List<AlertEvent> {
        return if (category == AlertCategory.ALL) events else events.filter { it.category == category }
    }

    private fun observeMonitoringState() {
        viewModelScope.launch {
            combine(
                GlobalMonitoringState.isServiceRunning,
                GlobalMonitoringState.audioHistory,
                GlobalMonitoringState.motionHistory
            ) { running, audio, motion ->
                // Calculate a pseudo safety rating based on recent scores
                val avgRisk = if (audio.isNotEmpty() || motion.isNotEmpty()) {
                    ((audio.sum() + motion.sum()) / (audio.size + motion.size).coerceAtLeast(1))
                } else 0f
                
                val rating = (100f - (avgRisk * 50f)).coerceIn(0f, 100f)
                
                Triple(running, String.format("%.1f%%", rating), audio to motion)
            }.collect { (running, rating, histories) ->
                _uiState.update { it.copy(
                    isSystemOperational = running,
                    safetyRating = rating,
                    audioHistory = histories.first,
                    motionHistory = histories.second
                ) }
            }
        }
    }

    private fun loadMockData() {
        val mockEvents = listOf(
            AlertEvent(
                "1", "Unauthorized\nEntry Attempt", 
                "Back Entrance - Zone 04,\nAutomated lockdown\ninitiated.",
                "14:22\nPM", AlertCategory.SENT, AlertSeverity.CRITICAL, "TODAY"
            ),
            AlertEvent(
                "2", "Motion Alert -\nCanceled",
                "Living Room, identified as\nDomestic Pet (Max).",
                "12:05\nPM", AlertCategory.CANCELED, AlertSeverity.RESOLVED, "TODAY"
            ),
            AlertEvent(
                "3", "System\nOptimization",
                "Internal database sync\ncompleted. Security patches\napplied.",
                "21:40\nPM", AlertCategory.SENT, AlertSeverity.AUTO_UPDATE, "YESTERDAY"
            ),
            AlertEvent(
                "4", "Perimeter Breach\nDetected",
                "Fence Line North. Motion\ndetected near gateway.",
                "18:15\nPM", AlertCategory.FAILED, AlertSeverity.WARNING, "YESTERDAY"
            ),
            AlertEvent(
                "5", "System Health\nCheck",
                "All systems nominal.\nAutomatic scan completed.",
                "10:00\nAM", AlertCategory.CANCELED, AlertSeverity.RESOLVED, "OLDER"
            )
        )

        _uiState.update { it.copy(
            events = mockEvents,
            filteredEvents = mockEvents,
            totalEvents = mockEvents.size
        ) }
    }

    fun setCategory(category: AlertCategory) {
        _uiState.update { state ->
            val filtered = filterBy(state.events, category)
            state.copy(
                selectedCategory = category,
                filteredEvents = filtered,
                totalEvents = filtered.size
            )
        }
    }

    private fun syncOfflineAlerts() {
        val pm = preferenceManager ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val gson = Gson()
            val type = object : TypeToken<MutableList<com.amanai.data.PendingOfflineAlert>>() {}.type
            
            val pendingList: MutableList<com.amanai.data.PendingOfflineAlert> = try {
                gson.fromJson(pm.pendingAlertsJson, type) ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            if (pendingList.isEmpty()) return@launch
            
            val alertRepository = com.amanai.network.AlertRepository()
            val functions = com.google.firebase.functions.FirebaseFunctions.getInstance()
            val syncedIds = mutableListOf<String>()
            
            for (pending in pendingList) {
                try {
                    val request = com.amanai.network.AlertRequest(
                        userId = pending.userId,
                        riskLevel = pending.riskLevel,
                        location = com.amanai.network.Location(pending.lat, pending.lon),
                        scores = mapOf("audio" to pending.audioScore, "motion" to pending.motionScore),
                        contacts = pending.contacts
                    )
                    
                    val backendResult = alertRepository.sendAlert(request)
                    if (backendResult.isFailure) {
                        android.util.Log.e("AlertHistoryVM", "Sync: Backend failed for ${pending.id}: ${backendResult.exceptionOrNull()?.message}")
                    }
                    
                    var deliveryReportJson: String? = null
                    val response = backendResult.getOrNull()
                    if (response != null && response.deliveryReport != null) {
                        deliveryReportJson = gson.toJson(response.deliveryReport)
                    }
                    
                    val firebaseData = hashMapOf(
                        "riskLevel" to pending.riskLevel,
                        "location" to mapOf("lat" to pending.lat, "lon" to pending.lon),
                        "scores" to mapOf("audio" to pending.audioScore, "motion" to pending.motionScore),
                        "contacts" to pending.contacts,
                        "bpm" to pending.bpm,
                        "rapport" to pending.rapport
                    )
                    
                    var firebaseSuccess = false
                    try {
                        functions.getHttpsCallable("sendAlert")
                            .call(firebaseData)
                            .await()
                        android.util.Log.i("AlertHistoryVM", "Sync: Firebase alert ${pending.id} sent successfully")
                        firebaseSuccess = true
                    } catch (e: Exception) {
                        android.util.Log.e("AlertHistoryVM", "Sync: Firebase failed for ${pending.id}: ${e.message}")
                    }
                    
                    if (backendResult.isSuccess || firebaseSuccess) {
                        val historyType = object : TypeToken<MutableList<HistoricalAlert>>() {}.type
                        val existingHistory: MutableList<HistoricalAlert> = try {
                            gson.fromJson(pm.alertHistoryJson, historyType) ?: mutableListOf()
                        } catch (e: Exception) {
                            mutableListOf()
                        }
                        
                        val existingIndex = existingHistory.indexOfFirst { it.id == pending.id }
                        if (existingIndex >= 0) {
                            val originalAlert = existingHistory[existingIndex]
                            val updatedAlert = originalAlert.copy(
                                status = HistoricalAlertStatus.SENT,
                                isOfflinePending = false,
                                deliveryReportJson = deliveryReportJson,
                                subtitle = originalAlert.subtitle.replace("Sauvegardée localement. En attente de connexion pour transmission au serveur.", "Transmise avec succès au serveur après rétablissement de la connexion.")
                            )
                            existingHistory[existingIndex] = updatedAlert
                            pm.alertHistoryJson = gson.toJson(existingHistory)
                        }
                        syncedIds.add(pending.id)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AlertHistoryVM", "Sync error: ${e.message}")
                }
            }
            
            if (syncedIds.isNotEmpty()) {
                val updatedPendingList = pendingList.filterNot { it.id in syncedIds }
                pm.pendingAlertsJson = gson.toJson(updatedPendingList)
                android.util.Log.i("AlertHistoryVM", "Sync: Synchronized and removed ${syncedIds.size} alerts.")
                
                // Reload data to update UI
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    loadHistoryData()
                }
            }
        }
    }
}
