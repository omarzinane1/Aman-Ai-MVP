package com.amanai.network

import com.google.gson.annotations.SerializedName

data class WeatherResponse(
    val main: MainData,
    val weather: List<WeatherDescription>,
    val wind: WindData,
    val name: String
)

data class ForecastResponse(
    val list: List<ForecastItem>,
    val city: CityData
)

data class ForecastItem(
    val dt: Long,
    val main: MainData,
    val weather: List<WeatherDescription>,
    val wind: WindData,
    @SerializedName("dt_txt") val dtTxt: String
)

data class CityData(
    val name: String,
    val country: String
)

data class MainData(
    val temp: Float,
    val pressure: Int,
    val humidity: Int,
    @SerializedName("temp_min") val tempMin: Float,
    @SerializedName("temp_max") val tempMax: Float
)

data class WeatherDescription(
    val main: String,
    val description: String,
    val icon: String
)

data class WindData(
    val speed: Float
)

interface WeatherApi {
    @retrofit2.http.GET("weather")
    suspend fun getCurrentWeather(
        @retrofit2.http.Query("lat") lat: Double,
        @retrofit2.http.Query("lon") lon: Double,
        @retrofit2.http.Query("appid") apiKey: String,
        @retrofit2.http.Query("units") units: String = "metric"
    ): WeatherResponse

    @retrofit2.http.GET("forecast")
    suspend fun getForecast(
        @retrofit2.http.Query("lat") lat: Double,
        @retrofit2.http.Query("lon") lon: Double,
        @retrofit2.http.Query("appid") apiKey: String,
        @retrofit2.http.Query("units") units: String = "metric"
    ): ForecastResponse
}
