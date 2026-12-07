package com.amanai.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthRepository {
    private var cachedUrl: String? = null
    private var cachedApi: AuthApi? = null

    private fun getApi(): AuthApi {
        val pref = com.amanai.data.local.PreferenceManager(com.amanai.app.AmanAiApplication.instance)
        val currentUrl = pref.apiBaseUrl
        if (cachedApi == null || cachedUrl != currentUrl) {
            cachedUrl = currentUrl
            val retrofit = Retrofit.Builder()
                .baseUrl(currentUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            cachedApi = retrofit.create(AuthApi::class.java)
        }
        return cachedApi!!
    }

    suspend fun register(request: RegisterRequest): Result<Map<String, String>> {
        return try {
            val response = getApi().register(request)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyPin(request: VerifyPinRequest): Result<Map<String, String>> {
        return try {
            val response = getApi().verifyPin(request)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUser(phone: String): Result<UserSearchResponse> {
        return try {
            val response = getApi().searchUser(phone)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
