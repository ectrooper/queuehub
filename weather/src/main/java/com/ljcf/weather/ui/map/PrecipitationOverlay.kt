package com.ljcf.weather.ui.map

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Overlay
import kotlin.math.pow
import kotlin.math.sqrt

data class PrecipitationPoint(
    val lat: Double,
    val lon: Double,
    val value: Double, // Precipitación en mm
)

@Suppress("unused")
class PrecipitationOverlay(
    var points: List<PrecipitationPoint> = emptyList(),
    var alpha: Int = 180,
) : Overlay() {

    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || points.isEmpty()) return

        val projection = mapView.projection
        val screenRect = projection.intrinsicScreenRect
        
        // Dividimos la pantalla en una rejilla para la interpolación
        val step = 40 // Tamaño de la celda en píxeles
        val rows = (screenRect.height() / step) + 1
        val cols = (screenRect.width() / step) + 1

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = (c * step).toFloat()
                val y = (r * step).toFloat()
                
                // Convertir píxel a coordenadas geográficas para calcular distancias reales si fuera necesario,
                // pero para IDW visual podemos usar distancias en píxeles hacia los puntos proyectados.
                val pointValue = calculateIDW(x, y, projection)
                
                if (pointValue > 0.1) { // Umbral mínimo para pintar
                    paint.color = getPrecipitationColor(pointValue, alpha)
                    canvas.drawRect(x, y, x + step, y + step, paint)
                }
            }
        }
    }

    private fun calculateIDW(x: Float, y: Float, projection: Projection): Double {
        var weightedSum = 0.0
        var totalWeight = 0.0
        val p = 2.0 // Exponente de potencia

        for ((lat, lon, value) in points) {
            val geoPoint = GeoPoint(lat, lon)
            val screenPt = projection.toPixels(geoPoint, null)
            
            val dx = x - screenPt.x
            val dy = y - screenPt.y
            val distance = sqrt((dx * dx + dy * dy).toDouble())

            if (distance < 1.0) return value // Evitar división por cero

            val weight = 1.0 / distance.pow(p)
            weightedSum += weight * value
            totalWeight += weight
        }

        return if (totalWeight == 0.0) 0.0 else weightedSum / totalWeight
    }

    private fun getPrecipitationColor(value: Double, alpha: Int): Int {
        // Escala de colores para lluvia: Celeste -> Azul -> Violeta -> Rojo
        return when {
            value < 0.5 -> Color.argb(alpha, 135, 206, 250) // Light Sky Blue
            value < 2.0 -> Color.argb(alpha, 30, 144, 255)  // Dodger Blue
            value < 5.0 -> Color.argb(alpha, 0, 0, 255)      // Blue
            value < 10.0 -> Color.argb(alpha, 138, 43, 226) // Blue Violet
            else -> Color.argb(alpha, 255, 0, 0)            // Red (Torrencial)
        }
    }
}
