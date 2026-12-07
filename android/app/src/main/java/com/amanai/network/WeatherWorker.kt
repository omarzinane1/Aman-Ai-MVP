package com.amanai.network

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.amanai.data.GlobalWeatherState
import com.amanai.utils.NotificationUtils
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

class WeatherWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = WeatherRepository()
        
        // Default location (Marrakech) if GPS fails
        var lat = 31.6295
        var lon = -7.9811

        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(applicationContext)
            val location = fusedLocationClient.lastLocation.await()
            if (location != null) {
                lat = location.latitude
                lon = location.longitude
            }
        } catch (e: Exception) {
            // Fallback to default
        }

        val weatherResult = repository.getWeather(lat, lon)
        val forecastResult = repository.getForecast(lat, lon)
        
        if (weatherResult.isSuccess) {
            val weather = weatherResult.getOrNull()!!
            GlobalWeatherState.updateWeather(weather)
            
            if (GlobalWeatherState.isSevereWeather.value) {
                NotificationUtils.sendWeatherNotification(
                    applicationContext,
                    "Severe Weather Alert",
                    "Conditions in ${weather.name} are unstable (${weather.weather.firstOrNull()?.main}). Stay safe!"
                )
            }
        }

        if (forecastResult.isSuccess) {
            val forecast = forecastResult.getOrNull()!!
            GlobalWeatherState.updateForecast(forecast)
        }

        return if (weatherResult.isSuccess) Result.success() else Result.retry()
    }
}
