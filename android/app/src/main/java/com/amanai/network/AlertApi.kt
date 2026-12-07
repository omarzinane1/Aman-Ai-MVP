package com.amanai.network

import retrofit2.http.Body
import retrofit2.http.POST

data class AlertRequest(
    val userId: String,
    val riskLevel: Int,
    val location: Location,
    val scores: Map<String, Float>,
    val contacts: List<Map<String, String>>
)

data class ContactDeliveryStatus(
    val name: String,
    val phone: String,
    val status: String,
    val message: String
)

data class AlertResponse(
    val success: Boolean,
    val message: String,
    val deliveryReport: List<ContactDeliveryStatus>? = null
)

interface AlertApi {
    @POST("api/v1/alerts")
    suspend fun sendAlert(@Body request: AlertRequest): AlertResponse
}
