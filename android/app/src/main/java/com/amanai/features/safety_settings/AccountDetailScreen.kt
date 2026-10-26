package com.amanai.features.safety_settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AccountDetailScreen(
    onModifyAccount: () -> Unit,
    onTrustAccount: () -> Unit,
    onPermissionSetup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
    ) {
        Text(
            text = "Account Details",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF08056E)
        )
        Spacer(modifier = Modifier.height(32.dp))
        
        AccountItem("Modify Account", onModifyAccount)
        AccountItem("Trust Account Page", onTrustAccount)
        AccountItem("Permission Setup", onPermissionSetup)
        
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Retour")
        }
    }
}

@Composable
private fun AccountItem(text: String, onClick: () -> Unit, color: Color = Color.Black) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
    ) {
        Text(text = text, color = color, fontSize = 18.sp)
        Divider(modifier = Modifier.padding(top = 8.dp))
    }
}
