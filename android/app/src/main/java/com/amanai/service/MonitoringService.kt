package com.amanai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.util.Log
import android.os.Build
import android.os.IBinder
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import com.amanai.ai.TFLiteClassifier
import com.amanai.sensors.AudioProvider
import com.amanai.sensors.SensorProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.sqrt
import com.amanai.MainActivity
import com.amanai.app.navigation.Routes
import kotlinx.coroutines.tasks.await


class MonitoringService : Service() {

    private var audioClassifier: TFLiteClassifier? = null
    private var movementClassifier: TFLiteClassifier? = null
    private val audioProvider = AudioProvider()
    private lateinit var sensorProvider: SensorProvider
    private val audioProcessor = com.amanai.ai.AudioProcessor()
    
    private val recentScores = mutableListOf<Float>()

    
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private var monitoringJob: Job? = null
    private var audioDataJob: Job? = null

    companion object {
        private const val CHANNEL_ID = "monitoring_channel"
        private const val SMOOTHING_WINDOW = 3
        private const val NOTIFICATION_ID = 1
        private const val AUDIO_WINDOW_SIZE = 67072 // 128 frames * 512 hop + 2048 nFft
        private const val MOTION_WINDOW_SIZE = 512
    }

    private var lastTapTime = 0L
    private var tapCount = 0
    private val panicReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pm = com.amanai.data.local.PreferenceManager(this@MonitoringService)
            if (!pm.isPanicTriggerEnabled) return

            val currentTime = System.currentTimeMillis()
            val isFirstTap = currentTime - lastTapTime > pm.panicTapInterval
            
            if (isFirstTap) {
                tapCount = 1
                Log.d("AMAN-AI", "Panic Trigger: First tap detected")
            } else {
                tapCount++
                Log.d("AMAN-AI", "Panic Trigger: Tap $tapCount detected")
            }
            lastTapTime = currentTime

            // Visible debugging for the user
            val message = if (isFirstTap) "Panic Tap 1/${pm.panicTapCount}" else "Panic Tap $tapCount/${pm.panicTapCount}"
            android.widget.Toast.makeText(this@MonitoringService, message, android.widget.Toast.LENGTH_SHORT).show()
            
            com.amanai.data.GlobalMonitoringState.addLogs(listOf(
                com.amanai.features.detection_status.AnalysisLog(
                    "Panic Trigger Debug",
                    message + " detected via power button",
                    currentTime()
                )
            ))

            if (tapCount >= pm.panicTapCount) {
                Log.e("AMAN-AI", "Panic Trigger: Threshold reached ($tapCount taps)")
                tapCount = 0
                triggerPanic()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_SCREEN_ON)
            addAction(android.content.Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(panicReceiver, filter)
        registerNetworkCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val hasMicPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) == 
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val type = if (hasMicPermission) {
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0 
                }

                startForeground(
                    NOTIFICATION_ID, 
                    createNotification(hasMicPermission),
                    type
                )
            } else {
                startForeground(NOTIFICATION_ID, createNotification(hasMicPermission))
            }
            
            startMonitoring(hasMicPermission)
            
        } catch (e: Exception) {
            Log.e("AMAN-AI", "CRITICAL: Failed to start foreground service: ${e.message}")
            stopSelf()
        }
        return START_STICKY
    }

    private fun startMonitoring(hasMicPermission: Boolean) {
        Log.i("AMAN-AI", "Starting Monitoring Service Engine...")
        com.amanai.data.GlobalMonitoringState.setServiceRunning(true)
        
        serviceScope.launch(Dispatchers.IO) {
            try {
                audioClassifier = TFLiteClassifier(this@MonitoringService, "audio_model.tflite")
                movementClassifier = TFLiteClassifier(this@MonitoringService, "movement_model.tflite")
                com.amanai.data.GlobalMonitoringState.addLogs(listOf(com.amanai.features.detection_status.AnalysisLog(
                    "System Initialized", "AI Models loaded successfully", currentTime()
                )))
            } catch (e: Exception) {
                Log.e("AMAN-AI", "Failed to load models: ${e.message}")
            }
        }


        sensorProvider = SensorProvider(this)
        sensorProvider.startListening()

        if (hasMicPermission) {
            if (audioProvider.startRecording()) {
                audioDataJob?.cancel()
                audioDataJob = serviceScope.launch { audioProvider.collectData() }
            }
        }

        // Periodic Sync Loop for offline alerts
        serviceScope.launch {
            while (isActive) {
                syncPendingAlerts()
                delay(30 * 1000L) // retry every 30 seconds
            }
        }

        // Real-time Indicators Loop (Visual Feedback)
        serviceScope.launch {
            while (isActive) {
                val audioLevel = audioProvider.currentLevel.value
                val motionMagnitude = sensorProvider.currentMagnitude.value
                // Normalize motion for display (relative to gravity) with a noise deadzone
                // Using 9.80665 for precision and a 0.08 deadzone to ignore micro-vibrations
                val delta = abs(motionMagnitude - 9.80665f)
                val normalizedMotion = ((delta - 0.08f).coerceAtLeast(0f) / 4f).coerceAtMost(1f)
                
                com.amanai.data.GlobalMonitoringState.updateRealtimeIndicators(audioLevel, normalizedMotion)
                delay(100)
            }
        }

        // Analysis Loop
        monitoringJob?.cancel()
        monitoringJob = serviceScope.launch {
            Log.i("AMAN-AI", "Analysis Loop Started")
            var iterationCounter = 0
            var highRiskPersistence = 0
            val preferenceManager = com.amanai.data.local.PreferenceManager(this@MonitoringService)
            
            while (isActive) {
                if (com.amanai.data.GlobalSafetyState.isMonitoringPaused()) {
                    com.amanai.data.GlobalMonitoringState.updateScores(0f, 0f)
                    delay(1000)
                    continue
                }
                iterationCounter++
                val startTime = System.currentTimeMillis()
                try {
                    val audioWindow = audioProvider.getLatestWindow(AUDIO_WINDOW_SIZE)
                    val motionWindow = sensorProvider.getLatestWindow(MOTION_WINDOW_SIZE)
                    
                    // Audio Inference - Check if we have any data (not just zeros)
                    val hasAudioData = audioWindow.any { it != 0f }
                    val audioRisk = if (hasAudioData && audioClassifier != null) {
                        val melSpec = audioProcessor.calculateMelSpectrogram(audioWindow)
                        val input = Array(1) { Array(128) { Array(128) { FloatArray(1) } } }
                        for (i in 0 until 128) for (j in 0 until 128) {
                            input[0][j][i][0] = melSpec[i][j]
                        }
                        val output = Array(1) { FloatArray(1) }
                        audioClassifier?.classify(input, output)
                        
                        (output[0][0] * preferenceManager.audioSensitivity).coerceIn(0f, 1f)
                    } else 0f

                    // Motion Inference - Check if we have any data
                    val hasMotionData = motionWindow.any { it != 0f }
                    val motionRisk = if (hasMotionData && movementClassifier != null) {
                        val input = Array(1) { Array(512) { FloatArray(1) } }
                        for (i in 0 until 512) {
                            val magnitudeG = motionWindow[i] / 9.80665f
                            var rawSignalG = magnitudeG - 1.0f
                            if (abs(rawSignalG) < 0.015f) rawSignalG = 0f
                            val normalized = (rawSignalG - (-0.03061f)) / 0.10518f
                            input[0][i][0] = normalized
                        }
                        val output = Array(1) { FloatArray(1) }
                        movementClassifier?.classify(input, output)
                        
                        (output[0][0] * preferenceManager.motionSensitivity).coerceIn(0f, 1f)
                    } else 0f

                    val (bpm, temp) = com.amanai.data.GlobalSafetyState.getCurrentBiometrics()
                    
                    // Weighted Fusion based on User Bias
                    val bias = preferenceManager.sensorBias
                    val audioWeight = (1.0f - bias) * 2f // Scale to 0-2 range for fusion
                    val motionWeight = bias * 2f
                    
                    val fusedRisk = ((audioRisk * audioWeight + motionRisk * motionWeight) / 2f).coerceIn(0f, 1f)

                    // Non-linear Biometric Impact (Exponential increase for higher heart rates)
                    var biometricRiskBonus = 0f
                    if (bpm > 100) {
                        val delta = (bpm - 100).toFloat()
                        biometricRiskBonus = (delta * delta / 4000f).coerceIn(0f, 0.4f)
                    }

                    val totalRisk = (fusedRisk + biometricRiskBonus).coerceIn(0f, 1f)
                    
                    // Temporal Smoothing to avoid "spiky" triggers
                    recentScores.add(totalRisk)
                    if (recentScores.size > SMOOTHING_WINDOW) recentScores.removeAt(0)
                    val maxRisk = recentScores.average().toFloat()

                    
                    val threshold = preferenceManager.riskThreshold
                    val targetPersistence = preferenceManager.persistenceCount
                    
                    if (iterationCounter % 5 == 0) {
                        Log.d("AMAN-AI", "Iteration #$iterationCounter | Audio: %.4f | Motion: %.4f | BPM: %d".format(audioRisk, motionRisk, bpm))
                    }
                    
                    if (maxRisk >= threshold) {
                        highRiskPersistence++
                        Log.w("AMAN-AI", "High Risk Persistence: $highRiskPersistence/$targetPersistence")
                    } else {
                        highRiskPersistence = 0
                    }

                    val statusTitle = when {
                        !hasAudioData && !hasMotionData -> "Initializing Sensors..."
                        highRiskPersistence > 0 -> "POTENTIAL THREAT [$highRiskPersistence/$targetPersistence]"
                        maxRisk >= threshold -> "CRITICAL RISK"
                        maxRisk >= (threshold / 2f) -> "MODERATE RISK"
                        else -> "AI Monitoring Active [#$iterationCounter]"
                    }

                    val bioLog = if (bpm > 0) " | BPM: $bpm" else ""
                    com.amanai.data.GlobalMonitoringState.updateStatus(
                        risk = if (maxRisk >= threshold) "High" else if (maxRisk >= (threshold / 2f)) "Moderate" else "Low",
                        status = if (maxRisk >= threshold) "THREAT DETECTED" else "SECURE",
                        newLogs = listOf(
                            com.amanai.features.detection_status.AnalysisLog(
                                statusTitle,
                                "Audio: ${"%.1f".format(audioRisk * 100)}%, Motion: ${"%.1f".format(motionRisk * 100)}%$bioLog",
                                currentTime()
                            )
                        ),
                        audio = audioRisk,
                        motion = motionRisk
                    )

                    if (highRiskPersistence >= targetPersistence) {
                        Log.e("AMAN-AI", "THREAT CONFIRMED - Triggering Safety Event")
                        
                        val nextRoute = if (preferenceManager.autoEscalate) Routes.ALERT_COUNTDOWN else Routes.ALERT_DETECTED
                        
                        val intent = Intent(this@MonitoringService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            putExtra("TARGET_ROUTE", nextRoute)
                        }
                        
                        val pendingIntent = PendingIntent.getActivity(
                            this@MonitoringService,
                            0,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        val fullScreenNotification = NotificationCompat.Builder(this@MonitoringService, CHANNEL_ID)
                            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                            .setContentTitle("CRITICAL THREAT DETECTED")
                            .setContentText("Emergency timer started. Tap to manage.")
                            .setPriority(NotificationCompat.PRIORITY_MAX)
                            .setCategory(NotificationCompat.CATEGORY_ALARM)
                            .setFullScreenIntent(pendingIntent, true)
                            .setAutoCancel(true)
                            .build()

                        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        notificationManager.notify(NOTIFICATION_ID + 100, fullScreenNotification)

                        startActivity(intent)

                        com.amanai.data.GlobalSafetyState.triggerEvent(com.amanai.data.SafetyEvent.HighRiskDetected)
                        highRiskPersistence = 0 
                    }
                } catch (e: Exception) {
                    Log.e("AMAN-AI", "Analysis Loop Error: ${e.message}")
                    com.amanai.data.GlobalMonitoringState.addLogs(listOf(
                        com.amanai.features.detection_status.AnalysisLog("System Error", e.message ?: "Unknown error", currentTime())
                    ))
                }
                
                val elapsed = System.currentTimeMillis() - startTime
                val nextDelay = maxOf(0L, 1000L - elapsed)
                delay(nextDelay)
            }
        }



    }

    private fun triggerPanic() {
        Log.e("AMAN-AI", "PANIC TRIGGER DETECTED!")
        val nextRoute = Routes.ALERT_COUNTDOWN + "?panic=true"
        
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("TARGET_ROUTE", nextRoute)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("PANIC TRIGGER ACTIVATED")
            .setContentText("Emergency protocols initiated via power button.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID + 200, notification)
        
        startActivity(intent)
        serviceScope.launch {
            com.amanai.data.GlobalSafetyState.triggerEvent(com.amanai.data.SafetyEvent.PanicTriggered)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "System Monitoring", NotificationManager.IMPORTANCE_LOW)
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(hasPermission: Boolean): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AMAN-AI Active")
            .setContentText(if (hasPermission) "Continuous security monitoring active" else "Permission required")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .build()
    }

    private fun currentTime(): String = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())

    override fun onBind(intent: Intent?): IBinder? = null

    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null
    
    private fun registerNetworkCallback() {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        networkCallback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                super.onAvailable(network)
                Log.d("AMAN-AI", "Network Callback: Connection restored. Starting offline alerts sync...")
                serviceScope.launch(Dispatchers.IO) {
                    syncPendingAlerts()
                }
            }
        }
        val request = android.net.NetworkRequest.Builder()
            .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback!!)
    }

    private fun unregisterNetworkCallback() {
        networkCallback?.let {
            val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            try {
                connectivityManager.unregisterNetworkCallback(it)
            } catch (e: Exception) {
                Log.e("AMAN-AI", "Failed to unregister network callback: ${e.message}")
            }
        }
    }

    private suspend fun syncPendingAlerts() {
        val pm = com.amanai.data.local.PreferenceManager(this@MonitoringService)
        val gson = com.google.gson.Gson()
        val type = object : com.google.gson.reflect.TypeToken<MutableList<com.amanai.data.PendingOfflineAlert>>() {}.type
        
        val pendingList: MutableList<com.amanai.data.PendingOfflineAlert> = try {
            gson.fromJson(pm.pendingAlertsJson, type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
        
        if (pendingList.isEmpty()) {
            Log.d("AMAN-AI", "Sync: No pending offline alerts to sync.")
            return
        }
        
        Log.i("AMAN-AI", "Sync: Found ${pendingList.size} pending alerts to sync.")
        
        val alertRepository = com.amanai.network.AlertRepository()
        val functions = com.google.firebase.functions.FirebaseFunctions.getInstance()
        val syncedIds = mutableListOf<String>()
        
        for (pending in pendingList) {
            try {
                // 1. Send to Retrofit Custom Backend API
                val request = com.amanai.network.AlertRequest(
                    userId = pending.userId,
                    riskLevel = pending.riskLevel,
                    location = com.amanai.network.Location(pending.lat, pending.lon),
                    scores = mapOf("audio" to pending.audioScore, "motion" to pending.motionScore),
                    contacts = pending.contacts
                )
                
                val backendResult = alertRepository.sendAlert(request)
                if (backendResult.isFailure) {
                    Log.e("AMAN-AI", "Sync: Custom backend API failed for alert ${pending.id}: ${backendResult.exceptionOrNull()?.message}")
                }
                
                // Extract delivery report if available
                var deliveryReportJson: String? = null
                val response = backendResult.getOrNull()
                if (response != null && response.deliveryReport != null) {
                    deliveryReportJson = gson.toJson(response.deliveryReport)
                }
                
                // 2. Send to Firebase functions
                val firebaseData = hashMapOf(
                    "riskLevel" to pending.riskLevel,
                    "location" to mapOf(
                        "lat" to pending.lat,
                        "lon" to pending.lon
                    ),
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
                    Log.i("AMAN-AI", "Sync: Firebase alert ${pending.id} sent successfully")
                    firebaseSuccess = true
                } catch (e: Exception) {
                    Log.e("AMAN-AI", "Sync: Firebase callable failed for alert ${pending.id}: ${e.message}")
                }
                
                // Synced if either succeeded!
                if (backendResult.isSuccess || firebaseSuccess) {
                    // Update this alert in the history
                    val historyType = object : com.google.gson.reflect.TypeToken<MutableList<com.amanai.data.HistoricalAlert>>() {}.type
                    val existingHistory: MutableList<com.amanai.data.HistoricalAlert> = try {
                        gson.fromJson(pm.alertHistoryJson, historyType) ?: mutableListOf()
                    } catch (e: Exception) {
                        mutableListOf()
                    }
                    
                    val existingIndex = existingHistory.indexOfFirst { it.id == pending.id }
                    if (existingIndex >= 0) {
                        val originalAlert = existingHistory[existingIndex]
                        val updatedAlert = originalAlert.copy(
                            status = com.amanai.data.HistoricalAlertStatus.SENT,
                            isOfflinePending = false,
                            deliveryReportJson = deliveryReportJson,
                            subtitle = originalAlert.subtitle.replace("Sauvegardée localement. En attente de connexion pour transmission au serveur.", "Transmise avec succès au serveur après rétablissement de la connexion.")
                        )
                        existingHistory[existingIndex] = updatedAlert
                        pm.alertHistoryJson = gson.toJson(existingHistory)
                        Log.i("AMAN-AI", "Sync: Alert history status updated for ${pending.id}")
                    }
                    
                    syncedIds.add(pending.id)
                }
            } catch (e: Exception) {
                Log.e("AMAN-AI", "Sync: Exception syncing alert ${pending.id}: ${e.message}")
            }
        }
        
        // Remove synced alerts from pending list
        if (syncedIds.isNotEmpty()) {
            val updatedPendingList = pendingList.filterNot { it.id in syncedIds }
            pm.pendingAlertsJson = gson.toJson(updatedPendingList)
            Log.i("AMAN-AI", "Sync: Synchronized and removed ${syncedIds.size} alerts from offline queue.")
            
            withContext(Dispatchers.Main) {
                android.widget.Toast.makeText(
                    this@MonitoringService,
                    "Transmission réussie de ${syncedIds.size} alerte(s) hors-ligne !",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(panicReceiver)
        unregisterNetworkCallback()
        com.amanai.data.GlobalMonitoringState.setServiceRunning(false)
        serviceScope.cancel()
        audioProvider.stopRecording()
        sensorProvider.stopListening()
        audioClassifier?.close()
        movementClassifier?.close()
    }
}
