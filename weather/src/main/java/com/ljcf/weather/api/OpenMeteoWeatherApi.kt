package com.ljcf.weather.api

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getFullWeather(
        @Query("latitude") lat: String,
        @Query("longitude") lon: String,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m,wind_direction_10m,uv_index,pressure_msl,dewpoint_2m,precipitation,rain,showers,cloud_cover",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,wind_speed_10m_max",
        @Query("hourly") hourly: String = "precipitation,rain,showers,temperature_2m,weather_code,wind_speed_10m,precipitation_probability,uv_index,wind_gusts_10m,relative_humidity_2m,pressure_msl,dewpoint_2m,apparent_temperature,cloud_cover",
        @Query("past_hours") pastHours: Int = 24,
        @Query("forecast_days") forecastDays: Int = 10,
        @Query("timezone") timezone: String = "auto"
    ): List<FullWeatherResponse>

    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("hourly") hourly: String = "european_aqi,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen",
        @Query("timezone") timezone: String = "auto"
    ): AirQualityResponse
}
