package com.amanai.features.detection_status

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amanai.app.theme.AmanAiTheme

@Composable
fun DetectionStatusScreen(
    modifier: Modifier = Modifier,
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: DetectionViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DetectionBackground)
    ) {
        DetectionStatusHeader(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            isMonitoringActive = uiState.isMonitoringActive,
            onToggleMonitoring = { viewModel.toggleMonitoring(context) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 72.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(bottom = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            SystemIntegrityCard(
                riskLevel = uiState.riskLevel,
                status = uiState.integrityStatus
            )
            Spacer(modifier = Modifier.height(14.dp))
            DetectionModuleCard(
                icon = DetectionModuleIcon.Microphone,
                title = "Audio Detection",
                footer = "Threat Probability: ${"%.1f".format(uiState.audioScore * 100)}%",
                pulseMode = false,
                isActive = uiState.isMonitoringActive,
                score = uiState.audioScore,
                liveLevel = uiState.audioLevel
            )
            Spacer(modifier = Modifier.height(14.dp))
            DetectionModuleCard(
                icon = DetectionModuleIcon.Motion,
                title = "Motion Detection",
                footer = "Threat Probability: ${"%.1f".format(uiState.motionScore * 100)}%",
                pulseMode = true,
                isActive = uiState.isMonitoringActive,
                score = uiState.motionScore,
                liveLevel = uiState.motionMagnitude
            )
            Spacer(modifier = Modifier.height(14.dp))
            SmartwatchBiometricsCard(
                isWatchConnected = uiState.isWatchConnected,
                watchHeartRate = uiState.watchHeartRate
            )
            Spacer(modifier = Modifier.height(14.dp))
            LiveAiAnalysisCard(
                logs = uiState.logs,
                audioHistory = uiState.audioHistory,
                motionHistory = uiState.motionHistory
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        DetectionBottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            onWeatherClick = onWeatherClick,
            onForecastClick = onForecastClick,
            onSafetyClick = onSafetyClick,
            onSettingsClick = onSettingsClick
        )
    }
}

@Composable
private fun DetectionStatusHeader(
    modifier: Modifier = Modifier,
    isMonitoringActive: Boolean = false,
    onToggleMonitoring: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallCloudLogo(modifier = Modifier.size(width = 15.dp, height = 10.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AMAN-AI",
                style = DetectionBodyStyle.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = DetectionNavy
            )
            Spacer(modifier = Modifier.weight(1f))
            // Monitoring Toggle
            Box(
                modifier = Modifier
                    .background(
                        if (isMonitoringActive) DetectionGreen.copy(alpha = 0.1f) 
                        else DetectionNavy.copy(alpha = 0.1f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onToggleMonitoring() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isMonitoringActive) "STOP MONITORING" else "START MONITORING",
                    style = DetectionBodyStyle.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isMonitoringActive) DetectionGreenDark else DetectionNavy
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            DetectionAvatar()
        }
    }
}

@Composable
private fun SystemIntegrityCard(riskLevel: String, status: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DetectionCardTop,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            DetectionCardTop,
                            DetectionCardBottom
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SYSTEM INTEGRITY",
                    style = DetectionCapsStyle.copy(
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp
                    ),
                    color = if (status == "SECURE") DetectionGreenDark else Color.Red
                )
                Spacer(modifier = Modifier.weight(1f))
                StatePill(text = status)
            }
            Spacer(modifier = Modifier.height(13.dp))
            Text(
                text = "Risk Level: $riskLevel",
                style = DetectionBodyStyle.copy(
                    fontSize = 23.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = DetectionText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (status == "SECURE") "The environment is stable. AI sensory\nmonitoring indicates no immediate\nbiometric or environmental threats."
                     else "ANOMALY DETECTED. Environment is unstable.\nImmediate caution advised.",
                style = DetectionBodyStyle.copy(
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = DetectionBodyMuted
            )
        }
    }
}

@Composable
private fun StatePill(text: String) {
    Row(
        modifier = Modifier
            .height(18.dp)
            .background(DetectionStatePill, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(DetectionGreen, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = DetectionCapsStyle.copy(
                fontSize = 7.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = DetectionGreenDark
        )
    }
}

@Composable
private fun DetectionModuleCard(
    icon: DetectionModuleIcon,
    title: String,
    footer: String,
    pulseMode: Boolean,
    isActive: Boolean,
    score: Float = 0f,
    liveLevel: Float = 0f
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (pulseMode) 148.dp else 128.dp)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(DetectionIconCircle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ModuleIcon(
                        type = icon,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                ActivePill(isActive = isActive)
            }
            Spacer(modifier = Modifier.height(if (pulseMode) 26.dp else 34.dp))
            Text(
                text = title,
                style = DetectionBodyStyle.copy(
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = DetectionText
            )
            if (pulseMode) {
                Spacer(modifier = Modifier.height(9.dp))
                MotionPulseIndicator(intensity = if (isActive) score else 0f, liveLevel = if (isActive) liveLevel else 0f)
            } else {
                Spacer(modifier = Modifier.height(9.dp))
                AudioWaveIndicator(intensity = if (isActive) score else 0f, liveLevel = if (isActive) liveLevel else 0f)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = footer,
                style = DetectionBodyStyle.copy(
                    fontSize = 7.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = DetectionFooter
            )
        }
    }
}

@Composable
private fun ActivePill(isActive: Boolean) {
    Text(
        modifier = Modifier
            .height(18.dp)
            .background(
                if (isActive) DetectionStatePill else Color.LightGray.copy(alpha = 0.2f), 
                RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
        text = if (isActive) "ACTIVE" else "INACTIVE",
        style = DetectionCapsStyle.copy(
            fontSize = 7.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold
        ),
        color = if (isActive) DetectionGreenDark else Color.Gray
    )
}

 @Composable
private fun MotionPulseIndicator(intensity: Float, liveLevel: Float) {
    // liveLevel is normalized roughly 0..1 for motion magnitude
    val scale = 0.8f + (liveLevel * 1.5f) // Much more sensitive for real-time feedback
    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp * scale)
                .background(
                    if (intensity > 0.5f) Color.Red.copy(alpha = 0.2f) else DetectionPulseOuter, 
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(14.dp * scale)
                .background(
                    if (intensity > 0.5f) Color.Red.copy(alpha = 0.4f) else DetectionPulseMid, 
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(
                    if (intensity > 0.5f) Color.Red else DetectionPulseCore, 
                    CircleShape
                )
        )
    }
}

@Composable
private fun AudioWaveIndicator(intensity: Float, liveLevel: Float) {
    // liveLevel is RMS volume 0..1
    Row(
        modifier = Modifier.height(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(8) { index ->
            val heightFactor = when(index) {
                0, 7 -> 0.3f
                1, 6 -> 0.6f
                2, 5 -> 0.8f
                else -> 1.0f
            }
            // Use liveLevel for height to show it's working, intensity for color
            val barHeight = 4.dp + (20.dp * liveLevel * heightFactor)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .background(
                        if (intensity > 0.5f) Color.Red else DetectionNavy, 
                        RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

@Composable
private fun LiveAiAnalysisCard(
    logs: List<AnalysisLog>,
    audioHistory: List<Float>,
    motionHistory: List<Float>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DetectionAnalysisContainer,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live AI Analysis",
                    style = DetectionBodyStyle.copy(
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DetectionText
                )
                Spacer(modifier = Modifier.weight(1f))
                RadarIcon(
                    modifier = Modifier.size(16.dp),
                    tint = DetectionPurple
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            // Probability Graph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(Color.White, RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                ProbabilityGraph(
                    audioHistory = audioHistory,
                    motionHistory = motionHistory,
                    modifier = Modifier.fillMaxSize()
                )
                
                // Legend
                Column(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(DetectionNavy, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Audio", style = DetectionBodyStyle.copy(fontSize = 7.sp), color = DetectionBodyMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(DetectionPurple, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Motion", style = DetectionBodyStyle.copy(fontSize = 7.sp), color = DetectionBodyMuted)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            logs.forEachIndexed { index, log ->
                AnalysisRow(
                    title = log.title,
                    subtitle = log.subtitle,
                    time = log.time
                )
                if (index < logs.size - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ProbabilityGraph(
    audioHistory: List<Float>,
    motionHistory: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val maxPoints = 20
        
        // Draw Grid
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = height * (i.toFloat() / gridLines)
            drawLine(
                color = Color.LightGray.copy(alpha = 0.2f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Helper to draw a line
        fun drawLineGraph(data: List<Float>, color: Color) {
            if (data.size < 2) return
            val path = Path()
            val xStep = width / (maxPoints - 1)
            
            data.forEachIndexed { index, value ->
                val x = index * xStep
                val y = height - (value.coerceIn(0f, 1f) * height)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        drawLineGraph(audioHistory, DetectionNavy)
        drawLineGraph(motionHistory, DetectionPurple)
    }
}

@Composable
private fun AnalysisRow(
    title: String,
    subtitle: String,
    time: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            CheckStatusIcon(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(14.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = DetectionBodyStyle.copy(
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DetectionText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = DetectionBodyStyle.copy(
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = DetectionBodyMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = time,
                style = DetectionBodyStyle.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = DetectionTimestamp,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun DetectionBottomNav(
    modifier: Modifier = Modifier,
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(63.dp)
            .navigationBarsPadding(),
        color = Color.White,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            BottomNavItem(type = BottomNavType.Weather, label = "Weather", selected = false, onClick = onWeatherClick)
            BottomNavItem(type = BottomNavType.Forecast, label = "Forecast", selected = false, onClick = onForecastClick)
            BottomNavItem(type = BottomNavType.Safety, label = "Safety", selected = true, onClick = onSafetyClick)
            BottomNavItem(type = BottomNavType.Settings, label = "Settings", selected = false, onClick = onSettingsClick)
        }
    }
}

@Composable
private fun BottomNavItem(type: BottomNavType, label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) DetectionNavy else DetectionNavMuted
    Column(
        modifier = Modifier
            .widthIn(min = 40.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(29.dp)
                    .background(DetectionSelectedPill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BottomNavIcon(
                    type = type,
                    modifier = Modifier.size(15.dp),
                    tint = tint
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
        } else {
            Spacer(modifier = Modifier.height(5.dp))
            BottomNavIcon(
                type = type,
                modifier = Modifier.size(15.dp),
                tint = tint
            )
            Spacer(modifier = Modifier.height(7.dp))
        }
        Text(
            text = label,
            style = DetectionBodyStyle.copy(
                fontSize = 7.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Medium
            ),
            color = tint,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DetectionAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        drawCircle(color = DetectionAvatarBg)
        drawCircle(
            color = DetectionAvatarFace,
            radius = size.minDimension * 0.17f,
            center = Offset(size.width * 0.50f, size.height * 0.36f)
        )
        drawOval(
            color = DetectionAvatarFace,
            topLeft = Offset(size.width * 0.32f, size.height * 0.52f),
            size = Size(size.width * 0.36f, size.height * 0.20f)
        )
        drawArc(
            color = DetectionAvatarHair,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(size.width * 0.26f, size.height * 0.12f),
            size = Size(size.width * 0.48f, size.height * 0.34f)
        )
        drawRect(
            color = DetectionAvatarAccent,
            topLeft = Offset(size.width * 0.60f, size.height * 0.54f),
            size = Size(size.width * 0.10f, size.height * 0.24f)
        )
    }
}

@Composable
private fun SmallCloudLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(size.width * 0.10f, size.height * 0.75f)
            quadraticBezierTo(size.width * 0.02f, size.height * 0.54f, size.width * 0.27f, size.height * 0.50f)
            quadraticBezierTo(size.width * 0.38f, size.height * 0.13f, size.width * 0.63f, size.height * 0.32f)
            quadraticBezierTo(size.width * 0.80f, size.height * 0.36f, size.width * 0.82f, size.height * 0.62f)
            quadraticBezierTo(size.width * 0.96f, size.height * 0.65f, size.width * 0.91f, size.height * 0.79f)
            close()
        }
        drawPath(path = path, color = DetectionNavy, style = stroke)
    }
}

@Composable
private fun ModuleIcon(
    type: DetectionModuleIcon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            DetectionModuleIcon.Microphone -> {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.34f, size.height * 0.16f),
                    size = Size(size.width * 0.32f, size.height * 0.34f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = stroke
                )
                drawLine(
                    color = Color.White,
                    start = Offset(size.width * 0.50f, size.height * 0.50f),
                    end = Offset(size.width * 0.50f, size.height * 0.76f),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(size.width * 0.36f, size.height * 0.76f),
                    end = Offset(size.width * 0.64f, size.height * 0.76f),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = Color.White,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.34f),
                    size = Size(size.width * 0.56f, size.height * 0.34f),
                    style = stroke
                )
            }
            DetectionModuleIcon.Motion -> {
                drawCircle(
                    color = Color.White,
                    radius = size.minDimension * 0.09f,
                    center = Offset(size.width * 0.50f, size.height * 0.50f)
                )
                drawArc(
                    color = Color.White,
                    startAngle = 40f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
                    size = Size(size.width * 0.64f, size.height * 0.64f),
                    style = stroke
                )
                drawArc(
                    color = Color.White,
                    startAngle = 160f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
                    size = Size(size.width * 0.64f, size.height * 0.64f),
                    style = stroke
                )
                drawArc(
                    color = Color.White,
                    startAngle = 250f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.08f, size.height * 0.08f),
                    size = Size(size.width * 0.84f, size.height * 0.84f),
                    style = stroke
                )
            }
            DetectionModuleIcon.Watch -> {
                val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                // Draw Watch Strap
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.35f, size.height * 0.05f),
                    size = Size(size.width * 0.30f, size.height * 0.15f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.35f, size.height * 0.80f),
                    size = Size(size.width * 0.30f, size.height * 0.15f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Draw Watch Body
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.20f),
                    size = Size(size.width * 0.56f, size.height * 0.60f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = stroke
                )
                // Draw Heart center
                drawCircle(
                    color = Color.White,
                    radius = size.minDimension * 0.08f,
                    center = Offset(size.width * 0.50f, size.height * 0.50f)
                )
            }
        }
    }
}

@Composable
private fun RadarIcon(
    modifier: Modifier = Modifier,
    tint: Color = DetectionPurple
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.46f, size.height * 0.50f),
            style = stroke
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.10f,
            center = Offset(size.width * 0.46f, size.height * 0.50f)
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.46f, size.height * 0.50f),
            end = Offset(size.width * 0.26f, size.height * 0.28f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.62f, size.height * 0.58f),
            end = Offset(size.width * 0.80f, size.height * 0.76f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CheckStatusIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(
            color = DetectionCheckBg,
            radius = size.minDimension * 0.42f,
            center = Offset(size.width / 2f, size.height / 2f)
        )
        drawLine(
            color = DetectionCheck,
            start = Offset(size.width * 0.28f, size.height * 0.52f),
            end = Offset(size.width * 0.44f, size.height * 0.68f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = DetectionCheck,
            start = Offset(size.width * 0.44f, size.height * 0.68f),
            end = Offset(size.width * 0.72f, size.height * 0.34f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun BottomNavIcon(
    type: BottomNavType,
    modifier: Modifier = Modifier,
    tint: Color = DetectionNavy
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            BottomNavType.Weather -> {
                drawCircle(tint, radius = size.minDimension * 0.18f, center = Offset(size.width * 0.38f, size.height * 0.58f))
                drawCircle(tint, radius = size.minDimension * 0.23f, center = Offset(size.width * 0.56f, size.height * 0.50f))
                drawOval(tint, topLeft = Offset(size.width * 0.18f, size.height * 0.56f), size = Size(size.width * 0.64f, size.height * 0.22f))
            }
            BottomNavType.Forecast -> {
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.18f, size.height * 0.74f),
                    end = Offset(size.width * 0.42f, size.height * 0.48f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.42f, size.height * 0.48f),
                    end = Offset(size.width * 0.60f, size.height * 0.58f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.60f, size.height * 0.58f),
                    end = Offset(size.width * 0.82f, size.height * 0.28f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.64f, size.height * 0.28f),
                    end = Offset(size.width * 0.82f, size.height * 0.28f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.82f, size.height * 0.28f),
                    end = Offset(size.width * 0.82f, size.height * 0.46f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            BottomNavType.Safety -> {
                val shield = Path().apply {
                    moveTo(size.width * 0.50f, size.height * 0.10f)
                    lineTo(size.width * 0.78f, size.height * 0.22f)
                    lineTo(size.width * 0.72f, size.height * 0.60f)
                    quadraticBezierTo(size.width * 0.66f, size.height * 0.80f, size.width * 0.50f, size.height * 0.92f)
                    quadraticBezierTo(size.width * 0.34f, size.height * 0.80f, size.width * 0.28f, size.height * 0.60f)
                    lineTo(size.width * 0.22f, size.height * 0.22f)
                    close()
                }
                drawPath(shield, color = tint)
            }
            BottomNavType.Settings -> {
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.30f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.09f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
                repeat(6) { index ->
                    val angle = Math.toRadians((index * 60).toDouble())
                    drawLine(
                        color = tint,
                        start = Offset(
                            size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.39f,
                            size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.39f
                        ),
                        end = Offset(
                            size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.49f,
                            size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.49f
                        ),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private enum class BottomNavType {
    Weather,
    Forecast,
    Safety,
    Settings
}

private enum class DetectionModuleIcon {
    Microphone,
    Motion,
    Watch
}

private val DetectionBackground = Color(0xFFF4F5F8)
private val DetectionNavy = Color(0xFF11156D)
private val DetectionText = Color(0xFF1F222A)
private val DetectionBodyMuted = Color(0xFF6F7486)
private val DetectionFooter = Color(0xFF7A7F8F)
private val DetectionCardTop = Color(0xFFEFF4EE)
private val DetectionCardBottom = Color(0xFFF2F4F2)
private val DetectionStatePill = Color(0xFFDDF7D5)
private val DetectionGreen = Color(0xFF59DF64)
private val DetectionGreenDark = Color(0xFF1F983A)
private val DetectionIconCircle = Color(0xFF23318E)
private val DetectionPulseOuter = Color(0xFFE2DFFB)
private val DetectionPulseMid = Color(0xFFBDB8F8)
private val DetectionPulseCore = Color(0xFF5B58D9)
private val DetectionAnalysisContainer = Color(0xFFEDEEF1)
private val DetectionPurple = Color(0xFF655BE7)
private val DetectionCheckBg = Color(0xFFE6F8E6)
private val DetectionCheck = Color(0xFF179B34)
private val DetectionTimestamp = Color(0xFFA3A7B5)
private val DetectionSelectedPill = Color(0xFFE5EAFF)
private val DetectionNavMuted = Color(0xFFA0A6C8)
private val DetectionAvatarBg = Color(0xFF2B5668)
private val DetectionAvatarFace = Color(0xFFF0BF8D)
private val DetectionAvatarHair = Color(0xFF1D2A3D)
private val DetectionAvatarAccent = Color(0xFFEC6A4B)

private val DetectionBodyStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.Normal
)

private val DetectionCapsStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = 7.sp,
    lineHeight = 9.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.9.sp
)

@Composable
private fun SmartwatchBiometricsCard(
    isWatchConnected: Boolean,
    watchHeartRate: Int?
) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.3f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "heartPulse"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(DetectionIconCircle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ModuleIcon(
                        type = DetectionModuleIcon.Watch,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Smartwatch Sync",
                    style = DetectionBodyStyle.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DetectionNavy
                )
                Spacer(modifier = Modifier.weight(1f))
                ActivePill(isActive = isWatchConnected)
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            if (isWatchConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pulsing heart animation using canvas
                    Canvas(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                    ) {
                        val path = Path().apply {
                            val width = size.width
                            val height = size.height
                            
                            // Heart path
                            moveTo(width / 2f, height * 0.25f)
                            cubicTo(width * 0.20f, height * 0.05f, 0f, height * 0.35f, width / 2f, height * 0.85f)
                            cubicTo(width, height * 0.35f, width * 0.80f, height * 0.05f, width / 2f, height * 0.25f)
                            close()
                        }
                        drawPath(path = path, color = Color(0xFFFF5252))
                    }

                    Column {
                        Text(
                            text = if (watchHeartRate != null && watchHeartRate > 0) "$watchHeartRate bpm" else "-- bpm",
                            style = DetectionBodyStyle.copy(
                                fontSize = 28.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFFFF5252)
                        )
                        Text(
                            text = "Real-time Telemetry Active",
                            style = DetectionBodyStyle.copy(
                                fontSize = 9.sp,
                                lineHeight = 11.sp
                            ),
                            color = DetectionBodyMuted
                        )
                    }
                }
            } else {
                Text(
                    text = "No active smartwatch detected. Tap Settings > Pair Smartwatch to link your Wear OS device.",
                    style = DetectionBodyStyle.copy(
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    ),
                    color = DetectionBodyMuted
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Preview(name = "Detection Status", showBackground = true, backgroundColor = 0xFFF4F5F8)
@Composable
private fun DetectionStatusScreenPreview() {
    AmanAiTheme {
        DetectionStatusScreen()
    }
}
