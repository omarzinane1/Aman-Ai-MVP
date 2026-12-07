package com.amanai

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import com.amanai.app.AmanAiApp
import android.content.Intent
import android.os.Build
import android.view.WindowManager

import com.amanai.data.local.PreferenceManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue


class MainActivity : FragmentActivity() {
    private var currentRoute by mutableStateOf<String?>(null)


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Allow showing over lock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }

        val preferenceManager = PreferenceManager(this)
        
        // Handle background trigger
        val targetRoute = intent.getStringExtra("TARGET_ROUTE")
        if (targetRoute != null) {
            currentRoute = targetRoute
        } else {
            // Fallback for system tray notifications when app is closed/in background
            // Android OS packs data payload keys directly as strings inside the launcher intent
            val userId = intent.getStringExtra("userId")
            val riskLevel = intent.getStringExtra("riskLevel")
            val lat = intent.getStringExtra("lat")
            val lon = intent.getStringExtra("lon")
            if (userId != null || riskLevel != null || lat != null || lon != null) {
                currentRoute = "emergency_received?userId=$userId&riskLevel=$riskLevel&lat=$lat&lon=$lon"
            }
        }
        
        setContent {
            AmanAiApp(preferenceManager, currentRoute)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val route = intent.getStringExtra("TARGET_ROUTE")
        if (route != null) {
            currentRoute = route
        } else {
            val userId = intent.getStringExtra("userId")
            val riskLevel = intent.getStringExtra("riskLevel")
            val lat = intent.getStringExtra("lat")
            val lon = intent.getStringExtra("lon")
            if (userId != null || riskLevel != null || lat != null || lon != null) {
                currentRoute = "emergency_received?userId=$userId&riskLevel=$riskLevel&lat=$lat&lon=$lon"
            }
        }
    }

}
