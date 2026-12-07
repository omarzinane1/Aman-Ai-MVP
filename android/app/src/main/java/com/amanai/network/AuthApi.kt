package com.amanai.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class RegisterRequest(
    val deviceId: String,
    val pushToken: String,
    val phone: String? = null,
    val username: String? = null,
    val pin: String? = null
)

data class VerifyPinRequest(
    val deviceId: String,
    val pushToken: String,
    val phone: String,
    val pin: String
)

data class UserSearchResponse(
    val userId: String,
    val pushToken: String?
)

interface AuthApi {
    @POST("api/v1/register")
    suspend fun register(@Body request: RegisterRequest): Map<String, String>

    @POST("api/v1/register/verify-pin")
    suspend fun verifyPin(@Body request: VerifyPinRequest): Map<String, String>

    @GET("api/v1/users/search")
    suspend fun searchUser(@Query("phone") phone: String): UserSearchResponse
}
