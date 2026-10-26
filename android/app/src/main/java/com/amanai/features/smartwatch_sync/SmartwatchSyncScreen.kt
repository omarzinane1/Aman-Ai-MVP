package com.amanai.features.smartwatch_sync

import android.Manifest
import android.os.Build
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import com.google.android.gms.wearable.Node
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amanai.app.theme.AmanAiTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartwatchSyncScreen(
    modifier: Modifier = Modifier,
    viewModel: SmartwatchViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
        val context = LocalContext.current
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T = SmartwatchViewModel(context) as T
    }),
    onIotHubClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
    val connectedNodes by viewModel.connectedNodes.collectAsStateWithLifecycle()

    val isSimulationActive by viewModel.isSimulationActive.collectAsStateWithLifecycle()
    val simulatedBpm by viewModel.simulatedBpm.collectAsStateWithLifecycle()
    val simulatedTemp by viewModel.simulatedTemp.collectAsStateWithLifecycle()

    val bleScanResults by viewModel.bleScanResults.collectAsStateWithLifecycle()
    val bleConnectionState by viewModel.bleConnectionState.collectAsStateWithLifecycle()
    val isBleScanning by viewModel.isBleScanning.collectAsStateWithLifecycle()
    val bleConnectedDeviceName by viewModel.bleConnectedDeviceName.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val scanGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions[Manifest.permission.BLUETOOTH_SCAN] == true &&
                    permissions[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
        if (scanGranted) {
            viewModel.startBleScan()
        }
    }

    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B19), // Deep dark indigo
                        Color(0xFF0F142D)  // Sleek titanium navy
                    )
                )
            )
    ) {
        // Futuristic abstract glow in the background
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-50).dp)
                .background(Color(0xFF2C39B7).copy(alpha = 0.15f), CircleShape)
                .blur(80.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant Header
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CloudLogo(modifier = Modifier.size(width = 24.dp, height = 18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "AMAN-AI WEAR",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        color = Color.White
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                
                // Glowing IoT Hub navigation capsule
                Box(
                    modifier = Modifier
                        .clickable(onClick = onIotHubClick)
                        .background(Color(0xFF00E5FF).copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "🎛️ IoT HUB",
                        style = TextStyle(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00E5FF)
                        )
                    )
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                StatusIndicatorDot(isConnected = isConnected, isSimulation = isSimulationActive)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Realistic 3D-like Smartwatch View
            RealisticSmartwatchView(
                heartRate = heartRate,
                temperature = temperature,
                isConnected = isConnected,
                isSimulationActive = isSimulationActive
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Glassmorphic Control Panel
            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Title and toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Simulation Mode",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = if (isSimulationActive) "Simulating physiological signals" else "Listening to real Wear OS device",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            )
                        }
                        Switch(
                            checked = isSimulationActive,
                            onCheckedChange = { active ->
                                viewModel.setSimulationActive(active)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1CD457),
                                checkedTrackColor = Color(0xFF165C2B),
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFF272A3C)
                            )
                        )
                    }

                    if (isSimulationActive) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Divider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(20.dp))

                        // Heart Rate Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Heart Rate (BPM)",
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            Text(
                                text = "$simulatedBpm bpm",
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (simulatedBpm > 120) Color(0xFFFF5252) else Color(0xFFFF8A80)
                                )
                            )
                        }
                        Slider(
                            value = simulatedBpm.toFloat(),
                            onValueChange = { viewModel.setSimulatedHeartRate(it.toInt()) },
                            valueRange = 50f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFF5252),
                                activeTrackColor = Color(0xFFFF5252),
                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Temperature Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Body Temperature (°C)",
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f °C", simulatedTemp),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (simulatedTemp > 38.5f || simulatedTemp < 35.0f) Color(0xFFFFB300) else Color(0xFF40C4FF)
                                )
                            )
                        }
                        Slider(
                            value = simulatedTemp,
                            onValueChange = { viewModel.setSimulatedTemperature(it) },
                            valueRange = 34.0f..42.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF40C4FF),
                                activeTrackColor = Color(0xFF40C4FF),
                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                            )
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Physiological Presets",
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Preset buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetChip(
                                label = "Resting",
                                selected = simulatedBpm == 72 && simulatedTemp == 36.6f,
                                onClick = {
                                    viewModel.setSimulatedHeartRate(72)
                                    viewModel.setSimulatedTemperature(36.6f)
                                }
                            )
                            PresetChip(
                                label = "Active Cardio",
                                selected = simulatedBpm == 130 && simulatedTemp == 37.2f,
                                onClick = {
                                    viewModel.setSimulatedHeartRate(130)
                                    viewModel.setSimulatedTemperature(37.2f)
                                }
                            )
                            PresetChip(
                                label = "Stress Spike",
                                selected = simulatedBpm == 155 && simulatedTemp == 38.0f,
                                onClick = {
                                    viewModel.setSimulatedHeartRate(155)
                                    viewModel.setSimulatedTemperature(38.0f)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetChip(
                                label = "Cold Shock",
                                selected = simulatedBpm == 62 && simulatedTemp == 34.6f,
                                onClick = {
                                    viewModel.setSimulatedHeartRate(62)
                                    viewModel.setSimulatedTemperature(34.6f)
                                }
                            )
                            PresetChip(
                                label = "Fever Spike",
                                selected = simulatedBpm == 98 && simulatedTemp == 39.8f,
                                onClick = {
                                    viewModel.setSimulatedHeartRate(98)
                                    viewModel.setSimulatedTemperature(39.8f)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Simulated Panic Trigger
                        Button(
                            onClick = {
                                viewModel.setSimulatedHeartRate(165)
                                viewModel.setSimulatedTemperature(38.5f)
                                coroutineScope.launch {
                                    com.amanai.data.GlobalSafetyState.triggerEvent(com.amanai.data.SafetyEvent.PanicTriggered)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF3B30),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "SIMULATE WATCH PANIC TRIGGER",
                                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                            )
                        }

                    } else {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Real Hardware Mode Detail
                        Text(
                            text = "Wear OS Device Integration",
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This application synchronizes dynamically with our custom companion app running on WearOS devices. Biometrics are received via Google Play Services Wearable APIs.",
                            style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = 0.6f))
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { viewModel.refreshConnections() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF27309A),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Refresh Sync Connections")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Connected Devices Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Available Wearable Nodes",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (connectedNodes.isEmpty()) {
                        Text(
                            text = "No real watches detected. Start \"Simulation Mode\" above to test device features instantly.",
                            style = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, color = Color.White.copy(alpha = 0.5f))
                        )
                    } else {
                        connectedNodes.forEach { node ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Canvas(modifier = Modifier.size(24.dp)) {
                                    drawCircle(color = Color(0xFF40C4FF), radius = size.minDimension * 0.4f)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = node.displayName,
                                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    )
                                    Text(
                                        text = if (isSimulationActive) "Engine Pipeline Connection" else "Hardware Connected (WearOS Protocol)",
                                        style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Generic BLE Heart Rate Scanner Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Standard BLE Heart Rate Monitor",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Connect Laxasfit watches or any standard Bluetooth Low Energy (BLE) heart rate monitor broadcasting on service 0x180D.",
                        style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = 0.6f))
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (bleConnectionState == BluetoothProfile.STATE_CONNECTED) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF00E5FF), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bleConnectedDeviceName ?: "Generic BLE Watch",
                                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                )
                                Text(
                                    text = "Connected (Bluetooth GATT standard)",
                                    style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.5f))
                                )
                            }
                            Button(
                                onClick = { viewModel.disconnectBleDevice() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF5252),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Disconnect", style = TextStyle(fontSize = 10.sp))
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (isBleScanning) {
                                    viewModel.stopBleScan()
                                } else {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.BLUETOOTH_SCAN,
                                                Manifest.permission.BLUETOOTH_CONNECT
                                            )
                                        )
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBleScanning) Color(0xFFFF9100) else Color(0xFF1D5D9B),
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (isBleScanning) "Stop BLE Scan" else "Scan for BLE Monitors")
                        }

                        if (isBleScanning) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(2.dp),
                                color = Color(0xFF00E5FF),
                                trackColor = Color.White.copy(alpha = 0.1f)
                            )
                        }

                        if (bleScanResults.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Discovered BLE Devices:",
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                bleScanResults.forEach { device ->
                                    val isConnecting = bleConnectionState == BluetoothProfile.STATE_CONNECTING
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                            .clickable(enabled = !isConnecting) {
                                                viewModel.connectBleDevice(device)
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val deviceLabel = device.name ?: device.address ?: "Unknown BLE Device"
                                            Text(
                                                text = deviceLabel,
                                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            )
                                            Text(
                                                text = device.address,
                                                style = TextStyle(fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
                                            )
                                        }
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFF00E5FF)
                                            )
                                        } else {
                                            Text(
                                                text = "Connect",
                                                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (isBleScanning) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Searching for standard heart rate services...",
                                style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HelpTipsCard()
        }

        // Deep Glassmorphic Navigation Bar
        SmartwatchBottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            onWeatherClick = onWeatherClick,
            onForecastClick = onForecastClick,
            onSafetyClick = onSafetyClick,
            onSettingsClick = onSettingsClick
        )
    }
}

@Composable
fun StatusIndicatorDot(isConnected: Boolean, isSimulation: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        val color = when {
            isSimulation -> Color(0xFF1CD457) // Glowing simulated green
            isConnected -> Color(0xFF00E5FF)  // Icy hardware blue
            else -> Color(0xFFFF5252)         // Warning red
        }
        val text = when {
            isSimulation -> "SIM ENGINE"
            isConnected -> "HARDWARE"
            else -> "DISCONNECTED"
        }
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = TextStyle(
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

@Composable
fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clickable(onClick = onClick)
            .background(
                color = if (selected) Color(0xFF11156D) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) Color(0xFF3340B5) else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
fun RealisticSmartwatchView(
    heartRate: Int?,
    temperature: Float?,
    isConnected: Boolean,
    isSimulationActive: Boolean
) {
    // Continuous Heart pulse animation based on current BPM
    val bpmValue = heartRate ?: 72
    val pulseDuration = (60_000 / bpmValue.coerceIn(40, 220)).toInt()

    val infiniteTransition = rememberInfiniteTransition(label = "watchSystem")
    
    // Smooth pulse dynamic scaling
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (pulseDuration / 2).coerceAtLeast(100), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartScale"
    )

    // Moving electrocardiogram phase offset
    val ecgPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ecgPhase"
    )

    val currentBpmText = heartRate?.toString() ?: "--"
    val currentTempText = if (temperature != null && temperature > 0) String.format(Locale.US, "%.1f°C", temperature) else "--°C"

    // Circular progress levels (0.0 to 1.0)
    val heartProgress = ((bpmValue - 50).toFloat() / 110f).coerceIn(0f, 1f)
    val tempProgress = (((temperature ?: 36.6f) - 34.0f) / 8f).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(230.dp)
                .height(340.dp),
            contentAlignment = Alignment.Center
        ) {
            // Smartwatch straps & metal bezel Canvas background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Draw matte silicone straps extending vertically
                val strapWidth = w * 0.38f
                val strapColor = Color(0xFF13172F)
                val strapAccent = Color(0xFF1D2245)

                // Top Strap
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset((w - strapWidth) / 2f, 0f),
                    size = Size(strapWidth, h * 0.28f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                // Top Strap micro grooved textures
                for (i in 4..12 step 4) {
                    drawLine(
                        color = strapAccent,
                        start = Offset((w - strapWidth) / 2f + 8.dp.toPx(), i.dp.toPx()),
                        end = Offset((w + strapWidth) / 2f - 8.dp.toPx(), i.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Bottom Strap
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset((w - strapWidth) / 2f, h * 0.72f),
                    size = Size(strapWidth, h * 0.28f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                // Bottom Strap micro textures
                for (i in 0..8 step 4) {
                    drawLine(
                        color = strapAccent,
                        start = Offset((w - strapWidth) / 2f + 8.dp.toPx(), h * 0.72f + i.dp.toPx() + 10.dp.toPx()),
                        end = Offset((w + strapWidth) / 2f - 8.dp.toPx(), h * 0.72f + i.dp.toPx() + 10.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Draw hardware side buttons (Steel Digital Crown on the right, Action Button on the left)
                val buttonGrad = Brush.horizontalGradient(listOf(Color(0xFF5A6275), Color(0xFF7F8B9F), Color(0xFF383E4C)))
                // Right crown
                drawRoundRect(
                    brush = buttonGrad,
                    topLeft = Offset(w * 0.9f - 4.dp.toPx(), h * 0.42f),
                    size = Size(10.dp.toPx(), h * 0.16f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                // Left button
                drawRoundRect(
                    brush = buttonGrad,
                    topLeft = Offset(w * 0.1f - 6.dp.toPx(), h * 0.48f),
                    size = Size(8.dp.toPx(), h * 0.08f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // Sleek space-metallic bezel ring
                val bezelGradient = Brush.radialGradient(
                    colors = listOf(Color(0xFF383F51), Color(0xFF1E222D), Color(0xFF12151D)),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.48f
                )
                drawCircle(
                    brush = bezelGradient,
                    radius = w * 0.45f,
                    center = Offset(w / 2f, h / 2f)
                )

                // High-polish bezel inner steel highlight ring
                drawCircle(
                    color = Color(0xFF8F9BB4),
                    radius = w * 0.408f,
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Deep pitch AMOLED active display background
                drawCircle(
                    color = Color(0xFF030303),
                    radius = w * 0.40f,
                    center = Offset(w / 2f, h / 2f)
                )
            }

            // Interactive UI layer superimposed over the smartwatch display
            Box(
                modifier = Modifier
                    .size(175.dp)
                    .clip(CircleShape)
            ) {
                // Outer Radial neon tracking rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. Glowing Heart Rate Progress Arc
                    val hrArcColor = when {
                        bpmValue > 140 -> Color(0xFFFF3B30) // Danger Red
                        bpmValue > 100 -> Color(0xFFFF9500) // Elevated Orange
                        else -> Color(0xFF34C759)           // Optimal Green
                    }
                    drawArc(
                        color = hrArcColor.copy(alpha = 0.15f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(w * 0.06f, h * 0.06f),
                        size = Size(w * 0.88f, h * 0.88f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = hrArcColor,
                        startAngle = 135f,
                        sweepAngle = 270f * heartProgress,
                        useCenter = false,
                        topLeft = Offset(w * 0.06f, h * 0.06f),
                        size = Size(w * 0.88f, h * 0.88f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 2. Cyan Temperature Progress Arc
                    val tempArcColor = Color(0xFF40C4FF)
                    drawArc(
                        color = tempArcColor.copy(alpha = 0.12f),
                        startAngle = 145f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(w * 0.13f, h * 0.13f),
                        size = Size(w * 0.74f, h * 0.74f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = tempArcColor,
                        startAngle = 145f,
                        sweepAngle = 250f * tempProgress,
                        useCenter = false,
                        topLeft = Offset(w * 0.13f, h * 0.13f),
                        size = Size(w * 0.74f, h * 0.74f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // AMOLED Screen Layout Elements
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Widget Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "12:45",
                            style = TextStyle(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f),
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "⚡82%",
                                style = TextStyle(
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF34C759)
                                )
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            BluetoothStatusIcon(isConnected = isConnected)
                        }
                    }

                    // Biometrics Heart & BPM Display
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset(y = (-6).dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            // Pulsing Heart Icon
                            Canvas(
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer(
                                        scaleX = heartScale,
                                        scaleY = heartScale
                                    )
                            ) {
                                val heartPath = Path().apply {
                                    val sizeX = size.width
                                    val sizeY = size.height
                                    moveTo(sizeX * 0.5f, sizeY * 0.25f)
                                    cubicTo(sizeX * 0.2f, sizeY * 0.05f, sizeX * -0.05f, sizeY * 0.4f, sizeX * 0.5f, sizeY * 0.9f)
                                    cubicTo(sizeX * 1.05f, sizeY * 0.4f, sizeX * 0.8f, sizeY * 0.05f, sizeX * 0.5f, sizeY * 0.25f)
                                    close()
                                }
                                drawPath(
                                    path = heartPath,
                                    color = if (bpmValue > 120) Color(0xFFFF3B30) else Color(0xFFFF5252)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = currentBpmText,
                                style = TextStyle(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = (-1).sp
                                )
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "BPM",
                                style = TextStyle(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            )
                        }

                        // Temp Display
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "TEMP: ",
                                style = TextStyle(fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                            )
                            Text(
                                text = currentTempText,
                                style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF40C4FF))
                            )
                        }
                    }

                    // Bottom mini ECG Oscilloscope View
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val phase = ecgPhase
                            val ecgPath = Path()
                            val w = size.width
                            val h = size.height
                            val midY = h / 2f

                            ecgPath.moveTo(0f, midY)
                            val points = 80
                            for (i in 0..points) {
                                val x = (i.toFloat() / points) * w
                                val xNormalized = (i.toFloat() / points) * 3f * Math.PI.toFloat() - phase

                                // Synthesize an extremely realistic ECG heartbeat waveform
                                val angle = (xNormalized + (2 * Math.PI.toFloat())) % (Math.PI.toFloat() * 1.5f)
                                val yOffset = when {
                                    angle in 0.8f..1.2f -> {
                                        // R peak - sharp high spike
                                        -midY * 0.8f * kotlin.math.sin((angle - 0.8f) * Math.PI.toFloat() / 0.4f).toFloat()
                                    }
                                    angle in 0.5f..0.8f -> {
                                        // Q dip - slight downward drop
                                        midY * 0.18f * kotlin.math.sin((angle - 0.5f) * Math.PI.toFloat() / 0.3f).toFloat()
                                    }
                                    angle in 1.2f..1.5f -> {
                                        // S dip - post-spike drop
                                        midY * 0.22f * kotlin.math.sin((angle - 1.2f) * Math.PI.toFloat() / 0.3f).toFloat()
                                    }
                                    angle in 1.8f..2.5f -> {
                                        // T wave - medium broad recovery wave
                                        -midY * 0.18f * kotlin.math.sin((angle - 1.8f) * Math.PI.toFloat() / 0.7f).toFloat()
                                    }
                                    else -> 0f
                                }
                                ecgPath.lineTo(x, midY + yOffset)
                            }

                            // Glowing glowing green oscilloscope line
                            drawPath(
                                path = ecgPath,
                                color = Color(0xFF1CD457),
                                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    // Security Indicator Badge
                    val badgeColor = if (bpmValue > 120) Color(0xFFFF3B30) else Color(0xFF34C759)
                    val badgeText = if (bpmValue > 120) "ELEVATED RISK" else "ACTIVE MONITOR"
                    Text(
                        text = badgeText,
                        style = TextStyle(
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = badgeColor,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Curved overlay representing realistic light reflection on the glass panel
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.0f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        ),
                        startAngle = 180f,
                        sweepAngle = 90f,
                        useCenter = true,
                        size = Size(w * 2f, h * 2f),
                        topLeft = Offset(-w, -h)
                    )
                }
            }
        }
    }
}

@Composable
fun BluetoothStatusIcon(isConnected: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 6.dp, height = 10.dp)) {
        val w = size.width
        val h = size.height
        val color = if (isConnected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.3f)
        
        val path = Path().apply {
            moveTo(w * 0.2f, h * 0.2f)
            lineTo(w * 0.8f, h * 0.5f)
            lineTo(w * 0.2f, h * 0.8f)
            moveTo(w * 0.5f, h * 0.0f)
            lineTo(w * 0.5f, h * 1.0f)
            lineTo(w * 0.8f, h * 0.7f)
            lineTo(w * 0.2f, h * 0.3f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF141A35).copy(alpha = 0.65f), // Premium deep glass
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = 8.dp
    ) {
        content()
    }
}

@Composable
fun HelpTipsCard() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawCircle(color = Color(0xFF27309A), radius = size.minDimension * 0.5f)
                drawLine(
                    color = Color.White,
                    start = Offset(size.width * 0.5f, size.height * 0.35f),
                    end = Offset(size.width * 0.5f, size.height * 0.75f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Did You Know?",
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "High physiological stress triggers a dramatic heart rate spike. Slide BPM above 120 with Simulation Active to see the app's real-time risk scores fusion respond immediately!",
                    style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
private fun SmartwatchBottomNav(
    modifier: Modifier = Modifier,
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(65.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xFF0C0E1E).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(label = "Weather", selected = false, onClick = onWeatherClick) {
                // Weather icon (cloud outline)
                Canvas(modifier = it) {
                    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val path = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.75f)
                        quadraticBezierTo(size.width * 0.05f, size.height * 0.54f, size.width * 0.3f, size.height * 0.50f)
                        quadraticBezierTo(size.width * 0.4f, size.height * 0.2f, size.width * 0.65f, size.height * 0.3f)
                        quadraticBezierTo(size.width * 0.85f, size.height * 0.35f, size.width * 0.85f, size.height * 0.6f)
                        quadraticBezierTo(size.width * 0.95f, size.height * 0.65f, size.width * 0.9f, size.height * 0.75f)
                        close()
                    }
                    drawPath(path = path, color = Color.White.copy(alpha = 0.5f), style = stroke)
                }
            }

            BottomNavItem(label = "Forecast", selected = false, onClick = onForecastClick) {
                // Forecast icon (chart lines)
                Canvas(modifier = it) {
                    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.15f, size.height * 0.8f), Offset(size.width * 0.4f, size.height * 0.5f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.4f, size.height * 0.5f), Offset(size.width * 0.65f, size.height * 0.65f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.65f, size.height * 0.65f), Offset(size.width * 0.85f, size.height * 0.25f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            BottomNavItem(label = "Safety", selected = false, onClick = onSafetyClick) {
                // Safety icon (shield)
                Canvas(modifier = it) {
                    val shield = Path().apply {
                        moveTo(size.width * 0.50f, size.height * 0.10f)
                        lineTo(size.width * 0.80f, size.height * 0.22f)
                        lineTo(size.width * 0.75f, size.height * 0.60f)
                        quadraticBezierTo(size.width * 0.68f, size.height * 0.82f, size.width * 0.50f, size.height * 0.94f)
                        quadraticBezierTo(size.width * 0.32f, size.height * 0.82f, size.width * 0.25f, size.height * 0.60f)
                        lineTo(size.width * 0.20f, size.height * 0.22f)
                        close()
                    }
                    drawPath(shield, color = Color.White.copy(alpha = 0.5f))
                }
            }

            BottomNavItem(label = "Settings", selected = true, onClick = onSettingsClick) {
                // Settings active icon (gears)
                Canvas(modifier = it) {
                    val stroke = Stroke(width = 1.5.dp.toPx())
                    drawCircle(color = Color(0xFF3340B5), radius = size.minDimension * 0.3f, style = stroke)
                    drawCircle(color = Color(0xFF3340B5), radius = size.minDimension * 0.1f)
                    repeat(6) { index ->
                        val angle = Math.toRadians((index * 60).toDouble())
                        drawLine(
                            color = Color(0xFF3340B5),
                            start = Offset(
                                size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.3f,
                                size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.3f
                            ),
                            end = Offset(
                                size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.48f,
                                size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.48f
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Modifier) -> Unit
) {
    val tint = if (selected) Color(0xFF40C4FF) else Color.White.copy(alpha = 0.5f)
    Column(
        modifier = Modifier
            .widthIn(min = 50.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = TextStyle(
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        )
    }
}

@Composable
private fun CloudLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(size.width * 0.10f, size.height * 0.75f)
            quadraticBezierTo(size.width * 0.02f, size.height * 0.54f, size.width * 0.27f, size.height * 0.50f)
            quadraticBezierTo(size.width * 0.38f, size.height * 0.13f, size.width * 0.63f, size.height * 0.32f)
            quadraticBezierTo(size.width * 0.80f, size.height * 0.36f, size.width * 0.82f, size.height * 0.62f)
            quadraticBezierTo(size.width * 0.96f, size.height * 0.65f, size.width * 0.91f, size.height * 0.79f)
            close()
        }
        drawPath(path = path, color = Color.White, style = stroke)
    }
}

@Preview(name = "Smartwatch Sync Master", showBackground = true, backgroundColor = 0xFF070B19)
@Composable
private fun SmartwatchSyncScreenPreview() {
    AmanAiTheme {
        SmartwatchSyncScreen()
    }
}
