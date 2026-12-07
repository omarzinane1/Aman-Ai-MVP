package com.amanai.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amanai.data.local.PreferenceManager
import com.amanai.network.AuthRepository
import com.amanai.network.RegisterRequest
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
    onAuthComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferenceManager = remember { PreferenceManager(context) }
    val authRepository = remember { AuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showTakeoverDialog by remember { mutableStateOf(false) }
    var verificationPin by remember { mutableStateOf("") }
    var verificationError by remember { mutableStateOf<String?>(null) }
    var isVerifyingPin by remember { mutableStateOf(false) }

    if (showTakeoverDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isVerifyingPin) {
                    showTakeoverDialog = false
                    isLoading = false
                    verificationPin = ""
                    verificationError = null
                }
            },
            title = {
                Text(
                    text = "Transfer Phone Number",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF08056E),
                    fontSize = 18.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "Ce numéro de téléphone est déjà enregistré sur un autre appareil. Veuillez saisir votre code PIN de sécurité pour valider le transfert.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = verificationPin,
                        onValueChange = { if (it.length <= 6) verificationPin = it },
                        label = { Text("Recovery Security PIN") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                        ),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        enabled = !isVerifyingPin
                    )
                    if (verificationError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = verificationError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (verificationPin.length >= 4) {
                            isVerifyingPin = true
                            verificationError = null
                            coroutineScope.launch {
                                try {
                                    val token = try {
                                        FirebaseMessaging.getInstance().token.await()
                                    } catch (e: Exception) {
                                        "mock_push_token_${System.currentTimeMillis()}"
                                    }
                                    val request = com.amanai.network.VerifyPinRequest(
                                        deviceId = preferenceManager.userId,
                                        pushToken = token,
                                        phone = phone,
                                        pin = verificationPin
                                    )
                                    val verifyResult = authRepository.verifyPin(request)
                                    if (verifyResult.isSuccess) {
                                        preferenceManager.userPhone = phone
                                        preferenceManager.userName = name
                                        preferenceManager.userPin = verificationPin
                                        showTakeoverDialog = false
                                        onAuthComplete()
                                    } else {
                                        val ex = verifyResult.exceptionOrNull()
                                        if (ex is retrofit2.HttpException && ex.code() == 429) {
                                            verificationError = "Trop de tentatives infructueuses. Compte verrouillé pour 15 minutes."
                                        } else if (ex is retrofit2.HttpException && ex.code() == 401) {
                                            val body = ex.response()?.errorBody()?.string() ?: ""
                                            val message = if (body.contains("incorrect")) {
                                                body.substringAfter("\"error\":\"").substringBefore("\"")
                                            } else {
                                                "Code PIN incorrect."
                                            }
                                            verificationError = message
                                        } else {
                                            verificationError = "Erreur: ${ex?.message ?: "Connexion échouée."}"
                                        }
                                    }
                                } catch (e: Exception) {
                                    verificationError = "Erreur inattendue: ${e.message}"
                                } finally {
                                    isVerifyingPin = false
                                }
                            }
                        } else {
                            verificationError = "Le code PIN doit comporter au moins 4 chiffres."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF08056E)),
                    enabled = !isVerifyingPin
                ) {
                    if (isVerifyingPin) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 1.5.dp)
                    } else {
                        Text("Confirmer le transfert")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTakeoverDialog = false
                        isLoading = false
                        verificationPin = ""
                        verificationError = null
                    },
                    enabled = !isVerifyingPin
                ) {
                    Text("Annuler")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FF))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Welcome to AMAN-AI",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF08056E)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Register your identity to enable trusted pairing",
            fontSize = 14.sp,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.height(36.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            enabled = !isLoading
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 6) pin = it },
            label = { Text("Secret Recovery PIN (4-6 digits)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            enabled = !isLoading,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
            ),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
        )
        
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        
        Button(
            onClick = {
                if (name.isNotBlank() && phone.isNotBlank() && pin.length >= 4) {
                    isLoading = true
                    errorMessage = null
                    coroutineScope.launch {
                        try {
                            val token = try {
                                FirebaseMessaging.getInstance().token.await()
                            } catch (e: Exception) {
                                android.util.Log.e("AuthScreen", "Error getting FCM token: ${e.message}")
                                "mock_push_token_${System.currentTimeMillis()}"
                            }

                            val registerRequest = RegisterRequest(
                                deviceId = preferenceManager.userId,
                                pushToken = token,
                                phone = phone,
                                username = name,
                                pin = pin
                            )
                            val result = authRepository.register(registerRequest)
                            
                            if (result.isSuccess) {
                                preferenceManager.userPhone = phone
                                preferenceManager.userName = name
                                preferenceManager.userPin = pin
                                isLoading = false
                                onAuthComplete()
                            } else {
                                val ex = result.exceptionOrNull()
                                if (ex is retrofit2.HttpException && ex.code() == 403) {
                                    showTakeoverDialog = true
                                } else {
                                    isLoading = false
                                    errorMessage = "Registration failed. Server is unreachable. Make sure the backend server is running."
                                }
                            }
                        } catch (e: Exception) {
                            isLoading = false
                            errorMessage = "An unexpected error occurred: ${e.message}"
                        }
                    }
                } else {
                    if (pin.length < 4) {
                        errorMessage = "Please choose a Secret Recovery PIN of at least 4 digits."
                    } else {
                        errorMessage = "Please enter both your name and phone number."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF08056E)),
            enabled = !isLoading
        ) {
            if (isLoading && !showTakeoverDialog) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Complete Registration", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

