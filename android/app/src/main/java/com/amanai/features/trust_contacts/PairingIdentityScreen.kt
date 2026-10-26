package com.amanai.features.trust_contacts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amanai.data.local.PreferenceManager
import com.amanai.utils.QrGenerator
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

@Composable
fun PairingIdentityScreen(
    preferenceManager: PreferenceManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var qrBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            val userId = preferenceManager.userId
            val phone = preferenceManager.userPhone ?: "No Phone"
            val name = preferenceManager.userName ?: "User"
            
            val pairingData = "{\"userId\":\"$userId\",\"phone\":\"$phone\",\"name\":\"$name\",\"pushToken\":\"$token\"}"
            qrBitmap = QrGenerator.generateQrCode(pairingData)
        } catch (e: Exception) {
            android.util.Log.e("PairingIdentity", "Error generating QR: ${e.message}")
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3F3F3))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "My Pairing Identity",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF11156D)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Show this QR code to your trust contact\nso they can pair with you instantly.",
            fontSize = 12.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Surface(
            modifier = Modifier.size(280.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color(0xFF11156D))
                } else if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap!!.asImageBitmap(),
                        contentDescription = "Pairing QR Code",
                        modifier = Modifier.size(240.dp)
                    )
                } else {
                    Text("Failed to generate QR")
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(25.dp)
        ) {
            Text("Retour")
        }
    }
}
