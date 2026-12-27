package com.example.a209470_sadiq_drnorizal_project2

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// WEB API (Retrofit) = live data from the internet.
// Open-Meteo is a free weather API that needs no API key. Data: Open-Meteo.com (CC BY 4.0).
// Example call:
// https://api.open-meteo.com/v1/forecast?latitude=2.9&longitude=101.8
//     &current=temperature_2m,cloud_cover&daily=shortwave_radiation_sum&forecast_days=1&timezone=auto

/** The Retrofit interface: each function is one HTTP request. */
interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,cloud_cover",
        @Query("daily") daily: String = "shortwave_radiation_sum",
        @Query("forecast_days") forecastDays: Int = 1,
        @Query("timezone") timezone: String = "auto",
    ): WeatherResponse
}

// JSON -> Kotlin classes (Gson matches the JSON names; @SerializedName maps different names)

data class WeatherResponse(
    /** Real time zone of the coordinates (because we send timezone=auto), e.g. "America/Los_Angeles". */
    val timezone: String?,
    @SerializedName("utc_offset_seconds") val utcOffsetSeconds: Int?,
    val current: CurrentWeather?,
    val daily: DailyWeather?,
)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("cloud_cover") val cloudCover: Double?,
)

data class DailyWeather(
    /** Solar radiation per day in MJ/m². Divide by 3.6 to get kWh/m² = peak sun hours. */
    @SerializedName("shortwave_radiation_sum") val radiationSum: List<Double?>?,
)

/** Builds the Retrofit object once and reuses it. */
object WeatherService {
    val api: WeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApi::class.java)
    }
}
