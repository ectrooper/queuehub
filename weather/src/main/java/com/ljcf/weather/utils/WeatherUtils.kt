package com.ljcf.weather.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object WeatherUtils {
    
    sealed class WeatherIcon {
        data class Emoji(val value: String) : WeatherIcon()
        data class Resource(val resId: Int) : WeatherIcon()
        data class Vector(val imageVector: ImageVector) : WeatherIcon()
    }

    /**
     * Mapea los códigos WMO de Open-Meteo a emojis o recursos de imagen.
     * Si el viento supera el umbral, se devuelve el icono de viento.
     */
    fun getWeatherIcon(code: Int?, isDay: Boolean = true, windSpeed: Double? = null): WeatherIcon {
        // Prioridad: Viento fuerte (>= 30 km/h)
        if (windSpeed != null && windSpeed >= 30.0) {
            return WeatherIcon.Vector(Icons.Default.Air)
        }

        return when (code) {
            0 -> WeatherIcon.Emoji(if (isDay) "☀️" else "🌙")
            1, 2 -> WeatherIcon.Emoji(if (isDay) "⛅" else "☁️") // Noche: Nube estándar
            3 -> WeatherIcon.Emoji("☁️")
            45, 48 -> {
                // Devolvemos un identificador especial para la niebla.
                // En WeatherScreen buscaremos el recurso 'icono_niebla'.
                WeatherIcon.Emoji("🌫️") 
            }
            51, 53, 55 -> WeatherIcon.Emoji("🌦️")
            56, 57 -> WeatherIcon.Emoji("🌨️")
            61, 63, 65 -> WeatherIcon.Emoji("🌧️")
            66, 67 -> WeatherIcon.Emoji("🌨️")
            71, 73, 75 -> WeatherIcon.Emoji("❄️")
            77 -> WeatherIcon.Emoji("❄️")
            80, 81, 82 -> WeatherIcon.Emoji("🌧️")
            85, 86 -> WeatherIcon.Emoji("🌨️")
            95 -> WeatherIcon.Emoji("⚡") // Lightning only
            96, 99 -> WeatherIcon.Emoji("⛈️")
            else -> WeatherIcon.Emoji("☁️")
        }
    }

    /**
     * Devuelve el color correspondiente según el Índice de Calidad del Aire Europeo (EAQI).
     */
    fun getAqiColor(aqi: Int?): Color {
        if (aqi == null) return Color.Transparent
        return when {
            aqi <= 20 -> Color(0xFF4CAF50) // Muy bueno (Verde)
            aqi <= 40 -> Color(0xFF8BC34A) // Bueno (Verde lima)
            aqi <= 60 -> Color(0xFFFFEB3B) // Regular (Amarillo)
            aqi <= 80 -> Color(0xFFFF9800) // Pobre (Naranja)
            aqi <= 100 -> Color(0xFFF44336) // Muy pobre (Rojo)
            else -> Color(0xFF9C27B0) // Extremadamente pobre (Púrpura)
        }
    }

    /**
     * Devuelve el color correspondiente según el Índice UV de la OMS.
     */
    fun getUvColor(uv: Double?): Color {
        if (uv == null) return Color.Transparent
        return when {
            uv <= 2.0 -> Color(0xFF4CAF50) // Bajo (Verde)
            uv <= 5.0 -> Color(0xFFFFEB3B) // Moderado (Amarillo)
            uv <= 7.0 -> Color(0xFFFF9800) // Alto (Naranja)
            uv <= 10.0 -> Color(0xFFF44336) // Muy alto (Rojo)
            else -> Color(0xFF9C27B0) // Extremo (Púrpura)
        }
    }

    /**
     * Devuelve el color correspondiente según la concentración de polen (gr/m³).
     */
    fun getPollenColor(value: Double?): Color {
        if (value == null || value < 1.0) return Color.Transparent
        return when {
            value < 30.0 -> Color(0xFF4CAF50)  // Bajo (Verde)
            value < 80.0 -> Color(0xFFFFEB3B)  // Moderado (Amarillo)
            value < 150.0 -> Color(0xFFFF9800) // Alto (Naranja)
            else -> Color(0xFFF44336)         // Muy alto (Rojo)
        }
    }

    fun formatTemp(celsius: Double?, unit: String): String {
        if (celsius == null) return "--"
        val value = if (unit == "F") (celsius * 9.0 / 5.0 + 32.0).toInt() else celsius.toInt()
        return value.toString()
    }

    fun formatWind(kmh: Double?, unit: String): String {
        if (kmh == null) return "--"
        val value = if (unit == "MI") (kmh * 0.621371).toInt() else kmh.toInt()
        return value.toString()
    }
}
