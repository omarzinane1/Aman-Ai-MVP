package com.amanai.features.safety_settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amanai.data.local.PreferenceManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSensitivityScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferenceManager = remember { PreferenceManager(context) }
    val viewModel: AiSensitivityViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return AiSensitivityViewModel(preferenceManager, context) as T
            }
        }
    )
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Sensitivity", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color(0xFF08056E)
                )
            )
        },
        containerColor = Color(0xFFF8F9FF)
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF08056E).copy(alpha = 0.1f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = Color(0xFF08056E),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                "Neural Engine Tuning",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF08056E)
                            )
                            Text(
                                "Calibrate detection precision",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Monitoring State (Threat Awareness)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (uiState.liveStatus == "SECURE") Color(0xFFECFDF5) else Color(0xFFFEF2F2)),
                border = BorderStroke(1.dp, if (uiState.liveStatus == "SECURE") Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "LIVE THREAT AWARENESS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (uiState.liveStatus == "SECURE") Color(0xFF065F46) else Color(0xFF991B1B)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(if (uiState.liveStatus == "SECURE") Color(0xFF10B981) else Color(0xFFEF4444), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Risk: ${uiState.liveRiskLevel} (${uiState.liveStatus})",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }
                    
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.6f)
                    ) {
                        Text(
                            "ACTIVE",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Smartwatch Integration Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, if (uiState.isWatchConnected) Color(0xFFFF5252).copy(alpha = 0.2f) else Color.LightGray.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (uiState.isWatchConnected) Color(0xFFFF5252) else Color.Gray).copy(alpha = 0.1f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = if (uiState.isWatchConnected) Color(0xFFFF5252) else Color.Gray,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Smartwatch Biometrics",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                if (uiState.isWatchConnected) "Streaming WearOS telemetry" else "No smartwatch paired",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                    
                    Text(
                        text = if (uiState.isWatchConnected && uiState.watchHeartRate != null && uiState.watchHeartRate!! > 0) "${uiState.watchHeartRate} bpm" else "Inactive",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = if (uiState.isWatchConnected) Color(0xFFFF5252) else Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Profiles Section
            Text(
                "ENVIRONMENT PROFILES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            EnvironmentProfileRow(
                currentProfile = uiState.activeProfile,
                onProfileSelect = { viewModel.applyProfile(it) }
            )


            Spacer(modifier = Modifier.height(24.dp))

            // Sensitivity Section
            Text(
                "SENSOR SENSITIVITY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            SensitivitySliderCard(
                title = "Audio Sensitivity",
                description = "Affects background noise & scream detection",
                value = uiState.audioSensitivity,
                onValueChange = { viewModel.updateAudioSensitivity(it) },
                range = 0.5f..2.0f,
                iconColor = Color(0xFF4F46E5),
                valueLabel = "%.1fx".format(uiState.audioSensitivity)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SensitivitySliderCard(
                title = "Motion Sensitivity",
                description = "Affects fall & sudden movement detection",
                value = uiState.motionSensitivity,
                onValueChange = { viewModel.updateMotionSensitivity(it) },
                range = 0.5f..2.0f,
                iconColor = Color(0xFF8B5CF6),
                valueLabel = "%.1fx".format(uiState.motionSensitivity)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SensitivitySliderCard(
                title = "Sensor Bias",
                description = "Balance between Audio (Left) and Motion (Right)",
                value = uiState.sensorBias,
                onValueChange = { viewModel.updateSensorBias(it) },
                range = 0f..1f,
                iconColor = Color(0xFF10B981),
                valueLabel = if (uiState.sensorBias < 0.45f) "Audio Heavy" else if (uiState.sensorBias > 0.55f) "Motion Heavy" else "Balanced"
            )

            Spacer(modifier = Modifier.height(24.dp))


            // Logic Section
            Text(
                "DETECTION LOGIC",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            SensitivitySliderCard(
                title = "Risk Threshold",
                description = "Minimum probability to trigger alert",
                value = uiState.riskThreshold,
                onValueChange = { viewModel.updateRiskThreshold(it) },
                range = 0.1f..0.9f,
                iconColor = Color(0xFFEF4444),
                valueLabel = "${(uiState.riskThreshold * 100).toInt()}%"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SensitivitySliderCard(
                title = "Persistence Frames",
                description = "Consecutive hits required for confirmation",
                value = uiState.persistenceCount.toFloat(),
                onValueChange = { viewModel.updatePersistenceCount(it.toInt()) },
                range = 1f..10f,
                iconColor = Color(0xFFF59E0B),
                valueLabel = "${uiState.persistenceCount}s"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SensitivitySliderCard(
                title = "Cooldown Period",
                description = "Pause monitoring after cancellation",
                value = uiState.monitoringPauseDuration.toFloat(),
                onValueChange = { viewModel.updatePauseDuration(it.toInt()) },
                range = 5f..120f,
                iconColor = Color(0xFF64748B),
                valueLabel = "${uiState.monitoringPauseDuration}s"
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Auto-Escalation Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Auto-Escalation",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            "Skip confirmation & start timer immediately",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    Switch(
                        checked = uiState.autoEscalate,
                        onCheckedChange = { viewModel.updateAutoEscalate(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF08056E)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            // Panic Trigger Section
            Text(
                "PANIC TRIGGER",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Power Button Panic",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                "Trigger emergency via rapid power taps",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = uiState.isPanicTriggerEnabled,
                            onCheckedChange = { viewModel.updatePanicTriggerEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFEF4444)
                            )
                        )
                    }
                    
                    if (uiState.isPanicTriggerEnabled) {
                        Divider(modifier = Modifier.padding(vertical = 16.dp), color = Color.LightGray.copy(alpha = 0.2f))
                        
                        Text(
                            "Tap Count: ${uiState.panicTapCount}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFF1E293B)
                        )
                        Slider(
                            value = uiState.panicTapCount.toFloat(),
                            onValueChange = { viewModel.updatePanicTapCount(it.toInt()) },
                            valueRange = 2f..7f,
                            steps = 4,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFEF4444),
                                activeTrackColor = Color(0xFFEF4444)
                            )
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            "Tap Interval: ${uiState.panicTapInterval}ms",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFF1E293B)
                        )
                        Slider(
                            value = uiState.panicTapInterval.toFloat(),
                            onValueChange = { viewModel.updatePanicTapInterval(it.toInt()) },
                            valueRange = 300f..3000f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFEF4444),
                                activeTrackColor = Color(0xFFEF4444)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Bottom Actions
            Button(
                onClick = { 
                    viewModel.saveSettings()
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF08056E))
            ) {
                Text("Apply Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = { viewModel.resetToDefaults() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restore Factory Defaults", color = Color.Gray)
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun SensitivitySliderCard(
    title: String,
    description: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    iconColor: Color,
    valueLabel: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        description,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = iconColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        valueLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = iconColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = iconColor,
                    activeTrackColor = iconColor,
                    inactiveTrackColor = iconColor.copy(alpha = 0.1f)
                )
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Low", fontSize = 10.sp, color = Color.LightGray)
                Text("High", fontSize = 10.sp, color = Color.LightGray)
            }
        }
    }
}

@Composable
fun EnvironmentProfileRow(
    currentProfile: String,
    onProfileSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Standard", "Quiet Home", "Urban Noise", "High Activity").forEach { profile ->
            val isSelected = currentProfile == profile
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onProfileSelect(profile) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color(0xFF08056E) else Color.White,
                border = if (isSelected) null else BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
            ) {
                Text(
                    text = profile,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else Color(0xFF1E293B)
                )
            }
        }
    }
}


