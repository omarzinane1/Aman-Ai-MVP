package com.amanai.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherRepository {
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.openweathermap.org/data/2.5/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(WeatherApi::class.java)

    // Using a placeholder key - user should replace this
    private val API_KEY = "e763dddfc6b7190556f90ac1b2b84bfa"

    suspend fun getWeather(lat: Double, lon: Double): Result<WeatherResponse> {
        if (API_KEY == "") {
            return Result.success(getMockWeather())
        }
        return try {
            val response = api.getCurrentWeather(lat, lon, API_KEY)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getForecast(lat: Double, lon: Double): Result<ForecastResponse> {
        if (API_KEY == "YOUR_OPENWEATHER_API_KEY") {
            return Result.success(getMockForecast())
        }
        return try {
            val response = api.getForecast(lat, lon, API_KEY)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getMockWeather(): WeatherResponse {
        return WeatherResponse(
            main = MainData(temp = 24.5f, pressure = 1012, humidity = 65, tempMin = 21.0f, tempMax = 28.0f),
            weather = listOf(WeatherDescription(main = "Partly Cloudy", description = "scattered clouds", icon = "03d")),
            wind = WindData(speed = 5.2f),
            name = "Marrakech (Demo)"
        )
    }

    private fun getMockForecast(): ForecastResponse {
        val items = mutableListOf<ForecastItem>()
        val now = System.currentTimeMillis() / 1000
        for (i in 0 until 40) { // 5 days, every 3 hours
            items.add(
                ForecastItem(
                    dt = now + (i * 3 * 3600),
                    main = MainData(
                        temp = 22.0f + (Math.sin(i.toDouble() / 2.0) * 5.0).toFloat(),
                        pressure = 1010,
                        humidity = 60,
                        tempMin = 20.0f,
                        tempMax = 25.0f
                    ),
                    weather = listOf(WeatherDescription(main = if (i % 5 == 0) "Rain" else "Cloudy", description = "cloudy", icon = "04d")),
                    wind = WindData(speed = 4.0f),
                    dtTxt = ""
                )
            )
        }
        return ForecastResponse(
            list = items,
            city = CityData(name = "Marrakech", country = "MA")
        )
    }
}
