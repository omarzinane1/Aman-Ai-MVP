package com.amanai.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AlertRepository {
    private var cachedUrl: String? = null
    private var cachedApi: AlertApi? = null

    private fun getApi(): AlertApi {
        val pref = com.amanai.data.local.PreferenceManager(com.amanai.app.AmanAiApplication.instance)
        val currentUrl = pref.apiBaseUrl
        if (cachedApi == null || cachedUrl != currentUrl) {
            cachedUrl = currentUrl
            val retrofit = Retrofit.Builder()
                .baseUrl(currentUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            cachedApi = retrofit.create(AlertApi::class.java)
        }
        return cachedApi!!
    }

    suspend fun sendAlert(request: AlertRequest): Result<AlertResponse> {
        return try {
            val response = getApi().sendAlert(request)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
