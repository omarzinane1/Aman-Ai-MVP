package com.amanai.features.iot_sync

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IotSyncScreen(
    modifier: Modifier = Modifier,
    viewModel: IotViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val breathingRate by viewModel.breathingRate.collectAsStateWithLifecycle()
    val posture by viewModel.posture.collectAsStateWithLifecycle()
    val isBeltConnected by viewModel.isBeltConnected.collectAsStateWithLifecycle()

    val gasLevel by viewModel.gasLevel.collectAsStateWithLifecycle()
    val isPanicButtonPressed by viewModel.isPanicButtonPressed.collectAsStateWithLifecycle()
    val isEsp32Connected by viewModel.isEsp32Connected.collectAsStateWithLifecycle()

    val isSirenActive by viewModel.isSirenActive.collectAsStateWithLifecycle()
    val isRelayLightsActive by viewModel.isRelayLightsActive.collectAsStateWithLifecycle()

    val isSimulationActive by viewModel.isSimulationActive.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060914), // Deep indigo
                        Color(0xFF0D1022)  // Sleek cyber navy
                    )
                )
            )
    ) {
        // Futuristic cyber glow
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-40).dp)
                .background(Color(0xFF00E5FF).copy(alpha = 0.08f), CircleShape)
                .blur(90.dp)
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
            Spacer(modifier = Modifier.height(16.dp))

            // Elegant Top Header with back button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                        .border(0.5.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                ) {
                    Canvas(modifier = Modifier.size(12.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.7f, size.height * 0.15f)
                            lineTo(size.width * 0.35f, size.height * 0.5f)
                            lineTo(size.width * 0.7f, size.height * 0.85f)
                        }
                        drawPath(path, color = Color.White, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "IoT Connection Hub",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                    )
                    Text(
                        text = "Manage smart belts, sensors, & smart triggers",
                        style = TextStyle(fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                StatusIndicatorDot(isConnected = isBeltConnected || isEsp32Connected, isSimulation = isSimulationActive)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Glowing Network Mesh Visualizer
            IotMeshVisualizer(
                isBeltConnected = isBeltConnected,
                isEsp32Connected = isEsp32Connected,
                isSimulationActive = isSimulationActive
            )

            Spacer(modifier = Modifier.height(24.dp))

            // RACK OF CONNECTED DEVICES
            // 1. SMART BELT (Ceinture Connectée)
            IotBeltCard(
                isConnected = isBeltConnected,
                breathingRate = breathingRate,
                posture = posture
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. ESP32 ENVIRONMENTAL SENSOR BOARD
            IotEsp32Card(
                isConnected = isEsp32Connected,
                gasLevel = gasLevel,
                isPanicPressed = isPanicButtonPressed
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. SMART SURROUND RELAYS (Siren & Lights)
            IotRelaysCard(
                isConnected = isBeltConnected || isEsp32Connected,
                isSirenActive = isSirenActive,
                isLightsActive = isRelayLightsActive,
                onSirenToggle = { viewModel.setSirenActive(it) },
                onLightsToggle = { viewModel.setRelayLightsActive(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // INTERACTIVE SIMULATION PANEL
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "IoT Simulation Platform",
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            Text(
                                text = "Generate virtual sensors & physical alerts",
                                style = TextStyle(fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                            )
                        }
                        Switch(
                            checked = isSimulationActive,
                            onCheckedChange = { viewModel.setSimulationActive(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF00E5FF),
                                checkedTrackColor = Color(0xFF005860),
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFF272A3C)
                            )
                        )
                    }

                    if (isSimulationActive) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Smart Belt Posture Simulator
                        Text(
                            text = "Smart Belt Posture Simulator",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetChip(label = "Standing", selected = posture == "Standing", onClick = { viewModel.setBeltPosture("Standing") })
                            PresetChip(label = "Walking", selected = posture == "Walking", onClick = { viewModel.setBeltPosture("Walking") })
                            PresetChip(
                                label = "💥 Fallen (ALARM)",
                                selected = posture == "Fallen",
                                onClick = { viewModel.setBeltPosture("Fallen") }
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // ESP32 Gas Leak Simulator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ESP32 Gas Level (Smoke/CO)",
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                            )
                            Text(
                                text = "$gasLevel PPM",
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (gasLevel > 300) Color(0xFFFF5252) else Color(0xFF00E5FF)
                                )
                            )
                        }
                        Slider(
                            value = gasLevel.toFloat(),
                            onValueChange = { viewModel.setGasLevel(it.toInt()) },
                            valueRange = 20f..800f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF00E5FF),
                                activeTrackColor = Color(0xFF00E5FF),
                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // ESP32 Panic button press
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Simulate ESP32 Physical Distress Button",
                                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                                )
                                Text(
                                    text = "Press button wired to GPIO PIN 12 of ESP32",
                                    style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
                                )
                            }
                            Switch(
                                checked = isPanicButtonPressed,
                                onCheckedChange = { viewModel.setPanicButtonPressed(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFF3B30),
                                    checkedTrackColor = Color(0xFF7F1F1B)
                                )
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "BLE Scanning Enabled",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "To sync hardware nodes, flash the custom AMAN BLE firmware to your ESP32 board or enable BLE advertising on your smart belt.",
                            style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = 0.5f))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HelpTipsCard()
        }

        // Cyber glassmorphic navigation bar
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
fun IotMeshVisualizer(
    isBeltConnected: Boolean,
    isEsp32Connected: Boolean,
    isSimulationActive: Boolean
) {
    // Pulse animation for network routes
    val infiniteTransition = rememberInfiniteTransition(label = "meshPulse")
    val networkOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "networkOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .background(Color(0xFF141A35).copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = w / 2f
            val centerY = h / 2f

            val beltX = w * 0.18f
            val beltY = h * 0.5f

            val espX = w * 0.5f
            val espY = h * 0.18f

            val relayX = w * 0.82f
            val relayY = h * 0.5f

            // Draw connection channels
            val pathPaint = Paint().apply {
                color = Color.White.copy(alpha = 0.08f)
                style = PaintingStyle.Stroke
                strokeWidth = 2.dp.toPx()
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            }
            drawContext.canvas.drawLine(Offset(centerX, centerY), Offset(beltX, beltY), pathPaint)
            drawContext.canvas.drawLine(Offset(centerX, centerY), Offset(espX, espY), pathPaint)
            drawContext.canvas.drawLine(Offset(centerX, centerY), Offset(relayX, relayY), pathPaint)

            // Draw pulsing connection highlights if connected
            if (isBeltConnected || isSimulationActive) {
                val dx = (beltX - centerX) * networkOffset + centerX
                val dy = (beltY - centerY) * networkOffset + centerY
                drawCircle(color = Color(0xFF00E5FF), radius = 3.5.dp.toPx(), center = Offset(dx, dy))
            }
            if (isEsp32Connected || isSimulationActive) {
                val dx = (espX - centerX) * networkOffset + centerX
                val dy = (espY - centerY) * networkOffset + centerY
                drawCircle(color = Color(0xFF00E5FF), radius = 3.5.dp.toPx(), center = Offset(dx, dy))
            }

            // Central Phone Node
            drawCircle(color = Color(0xFF11156D), radius = 22.dp.toPx(), center = Offset(centerX, centerY))
            drawCircle(color = Color(0xFF3340B5), radius = 22.dp.toPx(), center = Offset(centerX, centerY), style = Stroke(width = 1.dp.toPx()))
            
            // Outer glowing peripheral circles
            drawCircle(color = if (isBeltConnected) Color(0xFF1CD457) else Color(0xFFFF5252), radius = 16.dp.toPx(), center = Offset(beltX, beltY))
            drawCircle(color = if (isEsp32Connected) Color(0xFF1CD457) else Color(0xFFFF5252), radius = 16.dp.toPx(), center = Offset(espX, espY))
            drawCircle(color = Color(0xFF3340B5), radius = 16.dp.toPx(), center = Offset(relayX, relayY))
        }

        // Labels over nodes
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.fillMaxHeight().weight(1.3f).padding(start = 10.dp), contentAlignment = Alignment.Center) {
                Text("Smart Belt", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Column(modifier = Modifier.fillMaxHeight().weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ESP32 Sensor", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.offset(y = (-26).dp))
                Text("📱 Hub", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
            Box(modifier = Modifier.fillMaxHeight().weight(1.3f).padding(end = 10.dp), contentAlignment = Alignment.Center) {
                Text("Surround Act", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun IotBeltCard(
    isConnected: Boolean,
    breathingRate: Int?,
    posture: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "respiration")
    val breathingRateValue = breathingRate ?: 16
    val animDuration = (60_000 / breathingRateValue.coerceIn(8, 40))

    // Wave phase animation
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val isFallen = posture == "Fallen"
    val borderGradient = if (isFallen) {
        BorderStroke(1.dp, Color(0xFFFF3B30))
    } else {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isFallen) Color(0xFF2C0F10).copy(alpha = 0.7f) else Color(0xFF141A35).copy(alpha = 0.5f),
        border = borderGradient
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Belt Icon shape
                Canvas(modifier = Modifier.size(24.dp)) {
                    drawRoundRect(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(0f, size.height * 0.35f),
                        size = Size(size.width, size.height * 0.3f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF11156D),
                        radius = size.minDimension * 0.22f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Smart Belt (Ceinture Connectée)",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    Text(
                        text = if (isConnected) "Connected & Syncing Respiration" else "Disconnected",
                        style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = posture.uppercase(),
                    style = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isFallen) Color(0xFFFF3B30) else Color(0xFF1CD457)
                    ),
                    modifier = Modifier
                        .background(
                            if (isFallen) Color(0xFFFF3B30).copy(alpha = 0.1f) else Color(0xFF1CD457).copy(alpha = 0.1f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (isConnected) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = breathingRate?.toString() ?: "--",
                                style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "BrPM",
                                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f)),
                                modifier = Modifier.offset(y = (-3).dp)
                            )
                        }
                        Text(
                            text = "Breaths Per Minute",
                            style = TextStyle(fontSize = 8.sp, color = Color.White.copy(alpha = 0.5f))
                        )
                    }

                    // Scrolling breathing sine wave oscilloscope
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(28.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val phase = wavePhase
                            val path = Path()
                            val w = size.width
                            val h = size.height
                            val midY = h / 2f

                            path.moveTo(0f, midY)
                            val pts = 60
                            for (i in 0..pts) {
                                val x = (i.toFloat() / pts) * w
                                val xNorm = (i.toFloat() / pts) * 2f * Math.PI.toFloat() - phase
                                val y = midY + kotlin.math.sin(xNorm).toFloat() * (h * 0.4f)
                                path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF00E5FF),
                                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IotEsp32Card(
    isConnected: Boolean,
    gasLevel: Int,
    isPanicPressed: Boolean
) {
    val isCritical = gasLevel > 300
    val borderGradient = if (isCritical || isPanicPressed) {
        BorderStroke(1.dp, Color(0xFFFF3B30))
    } else {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isCritical || isPanicPressed) Color(0xFF2C0F10).copy(alpha = 0.7f) else Color(0xFF141A35).copy(alpha = 0.5f),
        border = borderGradient
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Microchip Icon
                Canvas(modifier = Modifier.size(24.dp)) {
                    val stroke = Stroke(width = 1.2.dp.toPx())
                    drawRoundRect(
                        color = Color(0xFFFF8A80),
                        topLeft = Offset(size.width * 0.2f, size.height * 0.2f),
                        size = Size(size.width * 0.6f, size.height * 0.6f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = stroke
                    )
                    // pins
                    repeat(3) { i ->
                        drawLine(Color(0xFFFF8A80), Offset(size.width * 0.1f, size.height * (0.35f + i * 0.15f)), Offset(size.width * 0.2f, size.height * (0.35f + i * 0.15f)), strokeWidth = 1.2.dp.toPx())
                        drawLine(Color(0xFFFF8A80), Offset(size.width * 0.8f, size.height * (0.35f + i * 0.15f)), Offset(size.width * 0.9f, size.height * (0.35f + i * 0.15f)), strokeWidth = 1.2.dp.toPx())
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ESP32 Board Node",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    Text(
                        text = if (isConnected) "Active Environmental Sentinel" else "Disconnected",
                        style = TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (isPanicPressed) "PANIC DOWN" else "SECURE",
                    style = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isPanicPressed) Color(0xFFFF3B30) else Color(0xFF1CD457)
                    ),
                    modifier = Modifier
                        .background(
                            if (isPanicPressed) Color(0xFFFF3B30).copy(alpha = 0.1f) else Color(0xFF1CD457).copy(alpha = 0.1f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (isConnected) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$gasLevel",
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isCritical) Color(0xFFFF3B30) else Color.White
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "PPM",
                                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f)),
                                modifier = Modifier.offset(y = (-3).dp)
                            )
                        }
                        Text(
                            text = "Ambient Smoke & Air quality",
                            style = TextStyle(fontSize = 8.sp, color = Color.White.copy(alpha = 0.5f))
                        )
                    }

                    if (isCritical) {
                        // Flashing Warning Smoke Rings
                        val warningPulse = rememberInfiniteTransition(label = "smokePulse")
                        val warningScale by warningPulse.animateFloat(
                            initialValue = 0.6f,
                            targetValue = 1.3f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = FastOutLinearInEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "warningScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0xFFFF3B30).copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFFF9500),
                                    radius = (size.minDimension * 0.4f) * warningScale,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            Text("⚠️", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IotRelaysCard(
    isConnected: Boolean,
    isSirenActive: Boolean,
    isLightsActive: Boolean,
    onSirenToggle: (Boolean) -> Unit,
    onLightsToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF141A35).copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Surround Emergency Relays (Output control)",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Siren Relay Controller
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Siren active visual sound ripple
                    if (isSirenActive) {
                        val sirenWave = rememberInfiniteTransition(label = "sirenRipple")
                        val rippleRadius by sirenWave.animateFloat(
                            initialValue = 0.5f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, easing = LinearOutSlowInEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "rippleRadius"
                        )
                        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFFF5252),
                                    radius = (size.minDimension * 0.45f) * rippleRadius,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                            Text("🚨", fontSize = 9.sp)
                        }
                    } else {
                        Text("🚨", fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Distress Surround Siren", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("GPIO Relays #4 sound alarm buzzer", fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
                    }
                }
                Switch(
                    checked = isSirenActive,
                    onCheckedChange = onSirenToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFFF5252),
                        checkedTrackColor = Color(0xFF6B1D1D)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Lights Relay Controller
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLightsActive) {
                        val lightPulse = rememberInfiniteTransition(label = "lightPulse")
                        val brightness by lightPulse.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 0.9f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "brightness"
                        )
                        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFFFD54F).copy(alpha = brightness),
                                    radius = size.minDimension * 0.4f
                                )
                            }
                            Text("💡", fontSize = 9.sp)
                        }
                    } else {
                        Text("💡", fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Emergency Strobe Lights", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("GPIO Relays #5 flash high brightness lights", fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
                    }
                }
                Switch(
                    checked = isLightsActive,
                    onCheckedChange = onLightsToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFFFD54F),
                        checkedTrackColor = Color(0xFF7A641A)
                    )
                )
            }
        }
    }
}

@Composable
fun SmartwatchBottomNav(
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
                Canvas(modifier = it) {
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.15f, size.height * 0.8f), Offset(size.width * 0.4f, size.height * 0.5f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.4f, size.height * 0.5f), Offset(size.width * 0.65f, size.height * 0.65f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width * 0.65f, size.height * 0.65f), Offset(size.width * 0.85f, size.height * 0.25f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            BottomNavItem(label = "Safety", selected = false, onClick = onSafetyClick) {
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
fun StatusIndicatorDot(isConnected: Boolean, isSimulation: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        val color = when {
            isSimulation -> Color(0xFF00E5FF)
            isConnected -> Color(0xFF1CD457)
            else -> Color(0xFFFF5252)
        }
        val text = when {
            isSimulation -> "SIM ACTIVE"
            isConnected -> "DEVICES ONLINE"
            else -> "OFFLINE"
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
                color = if (selected) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.1f),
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
                color = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.7f)
            )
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
        color = Color(0xFF141A35).copy(alpha = 0.65f),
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
                drawCircle(color = Color(0xFF00E5FF), radius = size.minDimension * 0.5f)
                drawLine(
                    color = Color.Black,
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
                    text = "The Smart Belt monitors falls and the ESP32 acts as a smoke sentinel. Change the posture to \"Fallen\" or slide Gas level above 300 PPM in Simulation mode to witness immediate safety countdown triggers!",
                    style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Preview(name = "IoT Hub Screen", showBackground = true, backgroundColor = 0xFF060914)
@Composable
private fun IotSyncScreenPreview() {
    AmanAiTheme {
        IotSyncScreen()
    }
}
