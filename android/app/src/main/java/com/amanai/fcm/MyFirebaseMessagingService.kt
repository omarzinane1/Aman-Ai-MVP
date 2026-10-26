package com.amanai.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.amanai.MainActivity
import com.amanai.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        Log.d("FCM_SERVICE", "Emergency message received! Data: ${remoteMessage.data}")
        val data = remoteMessage.data
        val userId = data["userId"]
        val senderName = data["senderName"]
        val riskLevel = data["riskLevel"]
        val lat = data["lat"]
        val lon = data["lon"]

        // Support both data-only payloads and standard notifications
        val title = data["title"] ?: remoteMessage.notification?.title ?: "🚨 AMAN-AI URGENCE !"
        val body = data["body"] ?: remoteMessage.notification?.body ?: "Un contact est en danger !"

        // Display a visual Toast immediately even if the app is in the foreground
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                applicationContext,
                "🚨 AMAN-AI URGENCE : $body",
                Toast.LENGTH_LONG
            ).show()
        }

        sendNotification(title, body, userId, senderName, riskLevel, lat, lon)
    }

    override fun onNewToken(token: String) {
        // In a real app, you would send this token to your backend
        // For the MVP, we just log it or save it in preferences
    }

    private fun sendNotification(
        title: String, 
        messageBody: String,
        userId: String? = null,
        senderName: String? = null,
        riskLevel: String? = null,
        lat: String? = null,
        lon: String? = null
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val route = "emergency_received?userId=$userId&senderName=$senderName&riskLevel=$riskLevel&lat=$lat&lon=$lon"
            putExtra("TARGET_ROUTE", route)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val channelId = "aman_ai_fcm_channel"
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(messageBody)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX) // Max priority for high importance
            .setCategory(NotificationCompat.CATEGORY_ALARM) // Alarm/Critical category
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Make content public on lock screen
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true) // Force high-importance Heads-Up pop-up & screen wake

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "AMAN-AI Notifications",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Canal pour les alertes d'urgence critiques"
            enableLights(true)
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(true) // Bypass Do Not Disturb mode
        }
        notificationManager.createNotificationChannel(channel)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}
