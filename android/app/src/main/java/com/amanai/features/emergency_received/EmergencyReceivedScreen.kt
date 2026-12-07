package com.amanai.features.emergency_received

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyReceivedScreen(
    userId: String?,
    senderName: String?,
    riskLevel: String?,
    lat: String?,
    lon: String?,
    onReturnToDashboard: () -> Unit
) {
    val context = LocalContext.current
    
    // Save received alert to local database history when opened
    LaunchedEffect(userId, senderName, riskLevel, lat, lon) {
        try {
            val pref = com.amanai.data.local.PreferenceManager(context)
            val gson = com.google.gson.Gson()
            val historyType = object : com.google.gson.reflect.TypeToken<MutableList<com.amanai.data.HistoricalAlert>>() {}.type
            val existingHistory: MutableList<com.amanai.data.HistoricalAlert> = try {
                gson.fromJson(pref.alertHistoryJson, historyType) ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }

            // Check duplicate to prevent double entries on screen rotate/recomposition
            val isDuplicate = existingHistory.any {
                it.category == com.amanai.data.HistoricalAlertCategory.RECEIVED &&
                it.riskLevel == (riskLevel?.toIntOrNull() ?: 100) &&
                System.currentTimeMillis() - it.timestamp < 10000
            }

            if (!isDuplicate) {
                val newEvent = com.amanai.data.HistoricalAlert(
                    id = System.currentTimeMillis().toString(),
                    title = "Alerte reçue",
                    subtitle = "Alerte de : ${senderName ?: "Contact de confiance"}. Niveau de risque : ${riskLevel ?: "100"}%. Position partagée.",
                    timestamp = System.currentTimeMillis(),
                    category = com.amanai.data.HistoricalAlertCategory.RECEIVED,
                    status = com.amanai.data.HistoricalAlertStatus.RECEIVED,
                    riskLevel = riskLevel?.toIntOrNull() ?: 100
                )
                existingHistory.add(0, newEvent)
                val trimmedHistory = existingHistory.take(50)
                pref.alertHistoryJson = gson.toJson(trimmedHistory)
            }
        } catch (e: Exception) {
            android.util.Log.e("EmergencyReceivedScreen", "Failed to save alert to history: ${e.message}")
        }
    }
    
    // Pulsing animation for the warning icon
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🚨 URGENCE REÇUE", fontWeight = FontWeight.Bold, color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF8B0000)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF8B0000), Color(0xFF1A0000))
                    )
                )
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Urgency Alert Badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(120.dp)
                        .background(Color(0xFFFF3333).copy(alpha = 0.2f), CircleShape)
                        .scale(pulseScale)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(90.dp)
                            .background(Color(0xFFFF3333), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Alerte de Sécurité !",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "${senderName ?: "Votre contact de confiance"} est en danger critique.",
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }

            // Info Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Niveau de Risque AI", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        Text("${riskLevel ?: "100"}%", color = Color(0xFFFF4D4D), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Divider(color = Color.White.copy(alpha = 0.15f))
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Position GPS", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        Text(
                            text = if (lat != null && lon != null) "${lat.take(7)}, ${lon.take(7)}" else "Non disponible",
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Rescue Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = {
                        if (lat != null && lon != null) {
                            val gmapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(Victime)"))
                            gmapsIntent.setPackage("com.google.android.apps.maps")
                            try {
                                context.startActivity(gmapsIntent)
                            } catch (e: Exception) {
                                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon"))
                                context.startActivity(webIntent)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3333))
                ) {
                    Icon(imageVector = Icons.Default.Place, contentDescription = "Navigate", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("📍 ITINÉRAIRE DE SECOURS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = onReturnToDashboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.linearGradient(listOf(Color.White, Color.White)))
                    ) {
                        Text("Ignorer", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
