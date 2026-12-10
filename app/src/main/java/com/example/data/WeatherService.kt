package com.example.data

import android.util.Log
import com.example.model.DailyWeather
import com.example.model.WeatherSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class WeatherService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchDestinationWeather(
        destinationName: String,
        lat: Double,
        lng: Double
    ): Result<WeatherSummary> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lng" +
                "&current=temperature_2m,wind_speed_10m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&forecast_days=5&timezone=auto"

            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Weather API returned HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val current = json.getJSONObject("current")
                val tempC = current.optDouble("temperature_2m", 15.0)
                val windKmh = current.optDouble("wind_speed_10m", 10.0)
                val code = current.optInt("weather_code", 0)

                val daily = json.getJSONObject("daily")
                val dates = daily.getJSONArray("time")
                val maxTemps = daily.getJSONArray("temperature_2m_max")
                val minTemps = daily.getJSONArray("temperature_2m_min")
                val rainProbs = daily.getJSONArray("precipitation_probability_max")

                val forecasts = (0 until dates.length()).map { i ->
                    DailyWeather(
                        dateLabel = dates.getString(i).takeLast(5),
                        minC = minTemps.optDouble(i, tempC - 4),
                        maxC = maxTemps.optDouble(i, tempC + 4),
                        rainPct = rainProbs.optInt(i, 10)
                    )
                }

                Result.success(
                    WeatherSummary(
                        destination = destinationName,
                        temperatureC = tempC,
                        windKmh = windKmh,
                        rainProbabilityPct = forecasts.firstOrNull()?.rainPct ?: 10,
                        conditionLabel = weatherCodeToLabel(code),
                        dailyForecasts = forecasts
                    )
                )
            }
        } catch (e: Exception) {
            Log.w("WeatherService", "Live weather fetch failed for $destinationName", e)
            Result.failure(e)
        }
    }

    private fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Coastal Mist"
        51, 53, 55, 61, 63, 65 -> "Rain Showers"
        71, 73, 75 -> "Light Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Mild Breeze"
    }
}
