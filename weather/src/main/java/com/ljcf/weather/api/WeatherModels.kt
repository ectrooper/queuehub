package com.ljcf.weather.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FullWeatherResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    @Json(name = "utc_offset_seconds") val utcOffsetSeconds: Int? = null,
    val current: CurrentWeather? = null,
    val daily: DailyForecast? = null,
    val hourly: HourlyForecast? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeather(
    val time: String,
    @Json(name = "temperature_2m") val temperature2m: Double,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int,
    @Json(name = "apparent_temperature") val apparentTemperature: Double,
    @Json(name = "is_day") val isDay: Int,
    @Json(name = "weather_code") val weatherCode: Int,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double,
    @Json(name = "wind_direction_10m") val windDirection10m: Int,
    @Json(name = "uv_index") val uvIndex: Double? = null,
    @Json(name = "pressure_msl") val pressureMsl: Double? = null,
    @Json(name = "dewpoint_2m") val dewpoint2m: Double? = null,
    val precipitation: Double? = null,
    val rain: Double? = null,
    val showers: Double? = null,
    @Json(name = "cloud_cover") val cloudCover: Double? = null
)

@JsonClass(generateAdapter = true)
data class DailyForecast(
    val time: List<String>,
    @Json(name = "weather_code") val weatherCode: List<Int>,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double>,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double>,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double>? = null,
    val sunrise: List<String>? = null,
    val sunset: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class HourlyForecast(
    val time: List<String>,
    @Json(name = "temperature_2m") val temperature2m: List<Double>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int>? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double>? = null,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int>? = null,
    @Json(name = "uv_index") val uvIndex: List<Double>? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: List<Double>? = null,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: List<Int>? = null,
    @Json(name = "pressure_msl") val pressureMsl: List<Double>? = null,
    @Json(name = "dewpoint_2m") val dewpoint2m: List<Double>? = null,
    @Json(name = "apparent_temperature") val apparentTemperature: List<Double>? = null,
    val precipitation: List<Double>? = null,
    val rain: List<Double>? = null,
    val showers: List<Double>? = null,
    @Json(name = "cloud_cover") val cloudCover: List<Int>? = null
)

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val hourly: AirQualityHourly? = null
)

@JsonClass(generateAdapter = true)
data class AirQualityHourly(
    val time: List<String>,
    @Json(name = "european_aqi") val europeanAqi: List<Int?>? = null,
    @Json(name = "alder_pollen") val alderPollen: List<Double?>? = null,
    @Json(name = "birch_pollen") val birchPollen: List<Double?>? = null,
    @Json(name = "grass_pollen") val grassPollen: List<Double?>? = null,
    @Json(name = "mugwort_pollen") val mugwortPollen: List<Double?>? = null,
    @Json(name = "olive_pollen") val olivePollen: List<Double?>? = null,
    @Json(name = "ragweed_pollen") val ragweedPollen: List<Double?>? = null
)
