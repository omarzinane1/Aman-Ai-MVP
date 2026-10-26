package com.amanai.features.trust_contacts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import com.amanai.app.theme.AmanAiTheme
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amanai.data.local.PreferenceManager
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.json.JSONObject

@Composable
fun TrustContactsScreen(
    modifier: Modifier = Modifier,
    preferenceManager: PreferenceManager? = null,
    onSaveContinue: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onForecastClick: () -> Unit = {},
    onSafetyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onShowMyQr: () -> Unit = {}
) {
    val viewModel: TrustContactsViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return TrustContactsViewModel(preferenceManager!!) as T
            }
        }
    )
    val uiState by viewModel.uiState.collectAsState()
    var showScanner by remember { mutableStateOf(false) }
    var showPairingOptionsFor by remember { mutableStateOf<Int?>(null) }

    if (uiState.pairingMessage != null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { viewModel.clearPairingMessage() }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState.isPairing) {
                        androidx.compose.material3.CircularProgressIndicator(color = TrustNavy)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(
                        text = uiState.pairingMessage ?: "",
                        style = TrustBodyStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        color = TrustNavy,
                        textAlign = TextAlign.Center
                    )
                    if (!uiState.isPairing) {
                        Spacer(modifier = Modifier.height(24.dp))
                        androidx.compose.material3.Button(
                            onClick = { viewModel.clearPairingMessage() },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = TrustNavy)
                        ) {
                            Text("OK", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showPairingOptionsFor != null) {
        PairingMethodDialog(
            onSearchPhone = {
                viewModel.pairWithContact(showPairingOptionsFor!!)
                showPairingOptionsFor = null
            },
            onScanQr = {
                showScanner = true
                showPairingOptionsFor = null
            },
            onShowMyQr = {
                showPairingOptionsFor = null
                onShowMyQr()
            },
            onDismiss = { showPairingOptionsFor = null }
        )
    }

    if (showScanner) {
        QrScannerDialog(
            onQrScanned = { data ->
                try {
                    val json = JSONObject(data)
                    val phone = json.getString("phone")
                    val pushToken = json.optString("pushToken")
                    val name = json.optString("name", "New Contact")
                    viewModel.addContactFromQr(name, phone, pushToken)
                } catch (e: Exception) {
                    android.util.Log.e("TrustContacts", "Invalid QR: ${e.message}")
                }
                showScanner = false
            },
            onDismiss = { showScanner = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrustBackground)
    ) {
        TrustContactsHeader(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            onScanClick = { showScanner = true },
            onAvatarClick = onShowMyQr
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 72.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(bottom = 98.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(13.dp))
            SecurityLayerPill()
            Spacer(modifier = Modifier.height(14.dp))
            TrustTitle()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Add up to 3 trust contacts who will be\nnotified instantly in case of an emergency.",
                style = TrustBodyStyle.copy(
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TrustBodyText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            PrimaryContactCard(
                name = uiState.contact1.name,
                phone = uiState.contact1.phone,
                isAppUser = uiState.contact1.isAppUser,
                onNameChange = { viewModel.updateContact1(it, uiState.contact1.phone) },
                onPhoneChange = { viewModel.updateContact1(uiState.contact1.name, it) },
                onPairClick = { showPairingOptionsFor = 1 }
            )
            Spacer(modifier = Modifier.height(14.dp))
            
            if (uiState.contact2Enabled) {
                PrimaryContactCard(
                    badgeText = "CONTACT 02",
                    badgeColor = TrustBadgeGray,
                    badgeTextColor = TrustMuted,
                    sideColor = TrustBadgeGray,
                    name = uiState.contact2.name,
                    phone = uiState.contact2.phone,
                    isAppUser = uiState.contact2.isAppUser,
                    onNameChange = { viewModel.updateContact2(it, uiState.contact2.phone) },
                    onPhoneChange = { viewModel.updateContact2(uiState.contact2.name, it) },
                    onPairClick = { showPairingOptionsFor = 2 }
                )
            } else {
                SecondaryContactCard(
                    title = "CONTACT 02",
                    onAddClick = { viewModel.enableContact2() }
                )
            }
            
            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.contact3Enabled) {
                PrimaryContactCard(
                    badgeText = "CONTACT 03",
                    badgeColor = TrustBadgeGray,
                    badgeTextColor = TrustMuted,
                    sideColor = TrustBadgeGray,
                    name = uiState.contact3.name,
                    phone = uiState.contact3.phone,
                    isAppUser = uiState.contact3.isAppUser,
                    onNameChange = { viewModel.updateContact3(it, uiState.contact3.phone) },
                    onPhoneChange = { viewModel.updateContact3(uiState.contact3.name, it) },
                    onPairClick = { showPairingOptionsFor = 3 }
                )
            } else if (uiState.contact2Enabled) {
                SecondaryContactCard(
                    title = "CONTACT 03",
                    onAddClick = { viewModel.enableContact3() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            InfoTrustCard()
            Spacer(modifier = Modifier.height(12.dp))
            EncryptedCard()
            Spacer(modifier = Modifier.height(18.dp))
            SaveContinueButton(onClick = {
                viewModel.saveContacts()
                onSaveContinue()
            })
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Setup later",
                style = TrustBodyStyle.copy(
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TrustMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        TrustBottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            onWeatherClick = onWeatherClick,
            onForecastClick = onForecastClick,
            onSafetyClick = onSafetyClick,
            onSettingsClick = onSettingsClick
        )
    }
}

@Composable
private fun TrustContactsHeader(
    modifier: Modifier = Modifier,
    onScanClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {}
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
            TrustCloudLogo(modifier = Modifier.size(width = 15.dp, height = 10.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AMAN-AI",
                style = TrustBodyStyle.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TrustNavy
            )
            Spacer(modifier = Modifier.weight(1f))
            
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .background(TrustImportBg, RoundedCornerShape(14.dp))
                    .clickable(onClick = onScanClick)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "[QR SCAN]",
                    style = TrustBodyStyle.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = TrustNavy
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            TrustAvatar(modifier = Modifier.clickable(onClick = onAvatarClick))
        }
    }
}

@Composable
private fun SecurityLayerPill() {
    Row(
        modifier = Modifier
            .height(18.dp)
            .background(TrustPillGreen, RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShieldMiniIcon(modifier = Modifier.size(9.dp), tint = TrustNavy)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "SECURITY LAYER",
            style = TrustBodyStyle.copy(
                fontSize = 6.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TrustNavy
        )
    }
}

@Composable
private fun TrustTitle() {
    Text(
        text = "Trust contacts\nsetup",
        style = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 22.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.ExtraBold
        ),
        color = TrustNavy,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun PrimaryContactCard(
    badgeText: String = "CONTACT 01",
    badgeColor: Color = TrustGreen,
    badgeTextColor: Color = Color.White,
    sideColor: Color = TrustGreen,
    name: String,
    phone: String,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    isAppUser: Boolean = false,
    onPairClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Row {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(142.dp)
                    .background(sideColor, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
            )
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContactBadge(text = badgeText, color = badgeColor, textColor = badgeTextColor)
                    Spacer(modifier = Modifier.weight(1f))
                    ImportContactsButton()
                }
                Spacer(modifier = Modifier.height(12.dp))
                FieldLabel(text = "FULL NAME", active = true)
                Spacer(modifier = Modifier.height(5.dp))
                ContactField(
                    value = name,
                    onValueChange = onNameChange,
                    placeholder = "e.g. Sarah Jenkins"
                )
                Spacer(modifier = Modifier.height(10.dp))
                FieldLabel(text = "PHONE NUMBER", active = true)
                Spacer(modifier = Modifier.height(5.dp))
                ContactField(
                    value = phone,
                    onValueChange = onPhoneChange,
                    placeholder = "+1 (555) 000-000"
                )
                
                if (phone.length >= 8) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PairButton(isAppUser = isAppUser, onClick = onPairClick)
                }
            }
        }
    }
}

@Composable
private fun PairButton(isAppUser: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clickable(enabled = !isAppUser, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isAppUser) TrustPillGreen else TrustImportBg,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isAppUser) {
                ShieldMiniIcon(modifier = Modifier.size(10.dp), tint = TrustNavy)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "LINKED TO AMAN-AI",
                    style = TrustBodyStyle.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = TrustNavy
                )
            } else {
                Text(
                    "PAIR WITH APP USER",
                    style = TrustBodyStyle.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = TrustNavy
                )
            }
        }
    }
}

@Composable
private fun SecondaryContactCard(
    title: String,
    onAddClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = TrustDashedBorder,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            ContactBadge(text = title, color = TrustBadgeGray, textColor = TrustMuted)
            Spacer(modifier = Modifier.height(13.dp))
            FieldLabel(text = "FULL NAME", active = false)
            Spacer(modifier = Modifier.height(5.dp))
            ContactField(value = "", onValueChange = {}, placeholder = "Optional", enabled = false)
            Spacer(modifier = Modifier.height(11.dp))
            FieldLabel(text = "PHONE NUMBER", active = false)
            Spacer(modifier = Modifier.height(5.dp))
            ContactField(value = "", onValueChange = {}, placeholder = "Optional", enabled = false)
            Spacer(modifier = Modifier.height(14.dp))
            AddSecondContactButton(onAddClick = onAddClick)
        }
    }
}

@Composable
private fun ContactBadge(text: String, color: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .height(16.dp)
            .background(color, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TrustBodyStyle.copy(
                fontSize = 6.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor
        )
    }
}

@Composable
private fun ImportContactsButton() {
    Row(
        modifier = Modifier
            .height(18.dp)
            .background(TrustImportBg, RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ImportIcon(modifier = Modifier.size(9.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Import from contacts",
            style = TrustBodyStyle.copy(
                fontSize = 6.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TrustNavy
        )
    }
}

@Composable
private fun FieldLabel(text: String, active: Boolean) {
    Text(
        text = text,
        style = TrustBodyStyle.copy(
            fontSize = 6.sp,
            lineHeight = 8.sp,
            fontWeight = FontWeight.Bold
        ),
        color = if (active) TrustFieldLabel else TrustMuted
    )
}

@Composable
private fun ContactField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(
                color = if (enabled) TrustFieldBg else TrustFieldDisabled,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TrustBodyStyle.copy(
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TrustFieldPlaceholder
            )
        }
        
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            textStyle = TrustBodyStyle.copy(
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TrustNavy
            ),
            cursorBrush = SolidColor(TrustNavy),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@Composable
private fun AddSecondContactButton(onAddClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(22.dp)
            .background(TrustImportBg, RoundedCornerShape(11.dp))
            .clickable(onClick = onAddClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "+",
            style = TrustBodyStyle.copy(
                fontSize = 10.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TrustNavy
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "Add Second Contact",
            style = TrustBodyStyle.copy(
                fontSize = 7.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TrustNavy
        )
    }
}

@Composable
private fun InfoTrustCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(TrustInfoTop, TrustInfoBottom)
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Column {
                Text(
                    text = "How it works",
                    style = TrustBodyStyle.copy(
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "When an alert is triggered, these contacts\nreceive your real-time location via secure SMS\nand an automated AMAN-AI voice call.",
                    style = TrustBodyStyle.copy(
                        fontSize = 8.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TrustInfoText
                )
            }
        }
    }
}

@Composable
private fun EncryptedCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TrustEncrypted,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShieldMiniIcon(modifier = Modifier.size(16.dp), tint = TrustNavy)
            Spacer(modifier = Modifier.width(9.dp))
            Column {
                Text(
                    text = "Encrypted",
                    style = TrustBodyStyle.copy(
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TrustNavy
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "End-to-end data safety",
                    style = TrustBodyStyle.copy(
                        fontSize = 7.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TrustNavy.copy(alpha = 0.65f)
                )
            }
        }
    }
}

@Composable
private fun SaveContinueButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(39.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = TrustNavy,
        shadowElevation = 8.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "Save & Continue",
                style = TrustBodyStyle.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun TrustBottomNav(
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
            TrustNavItem(type = TrustIconType.Weather, label = "Weather", selected = false, onClick = onWeatherClick)
            TrustNavItem(type = TrustIconType.Forecast, label = "Forecast", selected = false, onClick = onForecastClick)
            TrustNavItem(type = TrustIconType.Safety, label = "Safety", selected = true, onClick = onSafetyClick)
            TrustNavItem(type = TrustIconType.Settings, label = "Settings", selected = false, onClick = onSettingsClick)
        }
    }
}

@Composable
private fun TrustNavItem(type: TrustIconType, label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) TrustNavy else TrustNavMuted
    Column(
        modifier = Modifier
            .width(44.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(29.dp)
                    .background(TrustSelectedPill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                TrustIcon(type = type, modifier = Modifier.size(15.dp), tint = tint)
            }
            Spacer(modifier = Modifier.height(3.dp))
        } else {
            Spacer(modifier = Modifier.height(5.dp))
            TrustIcon(type = type, modifier = Modifier.size(15.dp), tint = tint)
            Spacer(modifier = Modifier.height(7.dp))
        }
        Text(
            text = label,
            style = TrustBodyStyle.copy(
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
private fun TrustAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        drawCircle(color = TrustNavy)
        drawCircle(
            color = TrustAvatarFace,
            radius = size.minDimension * 0.18f,
            center = Offset(size.width * 0.50f, size.height * 0.36f)
        )
        drawOval(
            color = TrustAvatarFace,
            topLeft = Offset(size.width * 0.30f, size.height * 0.52f),
            size = Size(size.width * 0.40f, size.height * 0.22f)
        )
        drawCircle(
            color = TrustGreen,
            radius = size.minDimension * 0.12f,
            center = Offset(size.width * 0.76f, size.height * 0.32f)
        )
    }
}

@Composable
private fun TrustCloudLogo(modifier: Modifier = Modifier) {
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
        drawPath(path = path, color = TrustNavy, style = stroke)
    }
}

@Composable
private fun ShieldMiniIcon(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.50f, size.height * 0.10f)
            lineTo(size.width * 0.78f, size.height * 0.22f)
            lineTo(size.width * 0.72f, size.height * 0.60f)
            quadraticBezierTo(size.width * 0.66f, size.height * 0.80f, size.width * 0.50f, size.height * 0.92f)
            lineTo(size.width * 0.34f, size.height * 0.80f)
            quadraticBezierTo(size.width * 0.28f, size.height * 0.60f, size.width * 0.22f, size.height * 0.22f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
private fun PairingMethodDialog(
    onSearchPhone: () -> Unit,
    onScanQr: () -> Unit,
    onShowMyQr: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pairing Method",
                    style = TrustBodyStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = TrustNavy
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "How would you like to pair with this contact?",
                    style = TrustBodyStyle.copy(fontSize = 12.sp),
                    color = TrustMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                
                PairingOptionButton(
                    text = "Scan Contact's QR Code",
                    icon = { QrIcon(modifier = Modifier.size(20.dp), tint = Color.White) },
                    onClick = onScanQr,
                    containerColor = TrustNavy
                )
                Spacer(modifier = Modifier.height(12.dp))
                PairingOptionButton(
                    text = "Search by Phone Number",
                    icon = { ShieldMiniIcon(modifier = Modifier.size(16.dp), tint = TrustNavy) },
                    onClick = onSearchPhone,
                    containerColor = TrustImportBg,
                    textColor = TrustNavy
                )
                Spacer(modifier = Modifier.height(12.dp))
                PairingOptionButton(
                    text = "Show My QR Identity",
                    icon = { TrustAvatar(modifier = Modifier.size(16.dp)) },
                    onClick = onShowMyQr,
                    containerColor = Color.Transparent,
                    textColor = TrustNavy,
                    border = BorderStroke(1.dp, TrustNavy)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TrustMuted)
                }
            }
        }
    }
}

@Composable
private fun PairingOptionButton(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    containerColor: Color,
    textColor: Color = Color.White,
    border: BorderStroke? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = border
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = TrustBodyStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = textColor
            )
        }
    }
}

@Composable
private fun QrIcon(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier = modifier) {
        val s = size.width
        drawRect(color = tint, topLeft = Offset(0f, 0f), size = Size(s * 0.4f, s * 0.4f), style = Stroke(2.dp.toPx()))
        drawRect(color = tint, topLeft = Offset(s * 0.6f, 0f), size = Size(s * 0.4f, s * 0.4f), style = Stroke(2.dp.toPx()))
        drawRect(color = tint, topLeft = Offset(0f, s * 0.6f), size = Size(s * 0.4f, s * 0.4f), style = Stroke(2.dp.toPx()))
        drawRect(color = tint, topLeft = Offset(s * 0.7f, s * 0.7f), size = Size(s * 0.2f, s * 0.2f))
    }
}

@Composable
private fun ImportIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(TrustNavy, Offset(size.width * 0.18f, size.height * 0.78f), Offset(size.width * 0.82f, size.height * 0.78f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(TrustNavy, Offset(size.width * 0.50f, size.height * 0.18f), Offset(size.width * 0.50f, size.height * 0.62f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(TrustNavy, Offset(size.width * 0.34f, size.height * 0.46f), Offset(size.width * 0.50f, size.height * 0.62f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(TrustNavy, Offset(size.width * 0.66f, size.height * 0.46f), Offset(size.width * 0.50f, size.height * 0.62f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(TrustNavy, radius = size.minDimension * 0.34f, center = Offset(size.width / 2f, size.height / 2f), style = stroke)
    }
}

@Composable
private fun TrustIcon(
    type: TrustIconType,
    modifier: Modifier = Modifier,
    tint: Color = TrustNavy
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            TrustIconType.Weather, TrustIconType.Forecast -> {
                drawCircle(tint, radius = size.minDimension * 0.18f, center = Offset(size.width * 0.38f, size.height * 0.58f))
                drawCircle(tint, radius = size.minDimension * 0.23f, center = Offset(size.width * 0.56f, size.height * 0.50f))
                drawOval(tint, topLeft = Offset(size.width * 0.18f, size.height * 0.56f), size = Size(size.width * 0.64f, size.height * 0.22f))
                if (type == TrustIconType.Forecast) {
                    drawLine(tint, Offset(size.width * 0.32f, size.height * 0.90f), Offset(size.width * 0.68f, size.height * 0.90f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            TrustIconType.Safety -> {
                val path = Path().apply {
                    moveTo(size.width * 0.50f, size.height * 0.10f)
                    lineTo(size.width * 0.78f, size.height * 0.22f)
                    lineTo(size.width * 0.72f, size.height * 0.60f)
                    quadraticBezierTo(size.width * 0.66f, size.height * 0.80f, size.width * 0.50f, size.height * 0.92f)
                    quadraticBezierTo(size.width * 0.34f, size.height * 0.80f, size.width * 0.28f, size.height * 0.60f)
                    lineTo(size.width * 0.22f, size.height * 0.22f)
                    close()
                }
                drawPath(path = path, color = tint)
            }
            TrustIconType.Settings -> {
                drawCircle(tint, radius = size.minDimension * 0.30f, center = Offset(size.width / 2f, size.height / 2f), style = stroke)
                drawCircle(tint, radius = size.minDimension * 0.09f, center = Offset(size.width / 2f, size.height / 2f))
                repeat(6) { index ->
                    val angle = Math.toRadians((index * 60).toDouble())
                    drawLine(
                        color = tint,
                        start = Offset(size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.39f, size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.39f),
                        end = Offset(size.width / 2f + kotlin.math.cos(angle).toFloat() * size.minDimension * 0.49f, size.height / 2f + kotlin.math.sin(angle).toFloat() * size.minDimension * 0.49f),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private enum class TrustIconType {
    Weather,
    Forecast,
    Safety,
    Settings
}

private val TrustBackground = Color(0xFFF3F3F3)
private val TrustNavy = Color(0xFF11156D)
private val TrustGreen = Color(0xFF2BC56B)
private val TrustPillGreen = Color(0xFF8DF184)
private val TrustBodyText = Color(0xFF555B71)
private val TrustMuted = Color(0xFFADB1BE)
private val TrustBadgeGray = Color(0xFFF0F1F5)
private val TrustDashedBorder = Color(0xFFE0E2EA)
private val TrustFieldBg = Color(0xFFF1F2F6)
private val TrustFieldDisabled = Color(0xFFF5F6F9)
private val TrustFieldLabel = Color(0xFF6A7088)
private val TrustFieldPlaceholder = Color(0xFFA3A8B7)
private val TrustImportBg = Color(0xFFE9ECFF)
private val TrustInfoTop = Color(0xFF232D98)
private val TrustInfoBottom = Color(0xFF141A6A)
private val TrustInfoText = Color(0xFFA4A9DF)
private val TrustEncrypted = Color(0xFF8CF17E)
private val TrustSelectedPill = Color(0xFFE5EAFF)
private val TrustNavMuted = Color(0xFFA0A6C8)
private val TrustAvatarFace = Color(0xFFE3B987)

private val TrustBodyStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp
)

@Preview(name = "Trust Contacts", showBackground = true, backgroundColor = 0xFFF3F3F3)
@Composable
private fun TrustContactsScreenPreview() {
    AmanAiTheme {
        TrustContactsScreen()
    }
}
