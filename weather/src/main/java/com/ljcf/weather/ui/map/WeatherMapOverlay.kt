package com.ljcf.weather.ui.map

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import kotlin.math.max
import kotlin.math.sqrt

enum class MapMode { RAIN, CLOUDS }

data class WeatherMapPoint(
    val lat: Double,
    val lon: Double,
    val value: Double // Precipitación en mm o Porcentaje de nubes (0-100)
)

class WeatherMapOverlay(
    var points: List<WeatherMapPoint> = emptyList(),
    var mode: MapMode = MapMode.RAIN,
    var alphaValue: Int = 180
) : Overlay() {

    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    companion object {
        fun getPrecipitationColor(value: Double, alpha: Int): Int {
            return when {
                value < 0.2 -> Color.argb(alpha, 0, 255, 255)   // Cyan (Muy débil)
                value < 0.6 -> Color.argb(alpha, 0, 100, 255)   // Azul (Débil)
                value < 1.2 -> Color.argb(alpha, 0, 180, 0)     // Verde (Moderada)
                value < 2.5 -> Color.argb(alpha, 255, 255, 0)   // Amarillo (Fuerte)
                value < 5.0 -> Color.argb(alpha, 255, 140, 0)   // Naranja (Muy fuerte)
                value < 10.0 -> Color.argb(alpha, 255, 0, 0)    // Rojo (Torrencial)
                else -> Color.argb(alpha, 180, 0, 180)          // Púrpura (Extrema)
            }
        }

        fun getCloudColor(value: Double, alpha: Int): Int {
            return when {
                value < 10.0 -> Color.argb(0, 255, 255, 255) 
                value < 30.0 -> Color.argb((alpha * 0.3).toInt(), 255, 255, 255) 
                value < 60.0 -> Color.argb((alpha * 0.6).toInt(), 245, 245, 245) 
                value < 90.0 -> Color.argb((alpha * 0.85).toInt(), 230, 230, 230) 
                else -> Color.argb(alpha, 210, 210, 210) 
            }
        }
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || points.isEmpty()) return

        val projection = mapView.projection
        val screenRect = projection.intrinsicScreenRect
        
        // Paso de dibujo aumentado para optimizar rendimiento con mayor área
        val step = 24 
        val rows = (screenRect.height() / step) + 1
        val cols = (screenRect.width() / step) + 1

        val screenPoints = points.map { 
            val pix = projection.toPixels(GeoPoint(it.lat, it.lon), null)
            it.value to pix
        }

        // Calculamos la distancia en píxeles entre dos puntos de la rejilla (separados 0.45 grados)
        // para escalar el radio de influencia dinámicamente con el zoom.
        val p1 = screenPoints[0].second
        val p2 = projection.toPixels(GeoPoint(points[0].lat, points[0].lon + 0.45), null)
        val dP = sqrt(((p1.x - p2.x) * (p1.x - p2.x) + (p1.y - p2.y) * (p1.y - p2.y)).toDouble())
        
        // El radio de influencia se adapta al zoom. Ajustado para la nueva escala de 400km.
        val influenceRadius = max(dP * 2.8, step * 2.0)
        val maxDistSq = influenceRadius * influenceRadius

        paint.style = Paint.Style.FILL
        paint.maskFilter = BlurMaskFilter(step * 0.9f, BlurMaskFilter.Blur.NORMAL)
        
        val radius = step * 1.0f 

        for (r in 0 until rows) {
            val y = (r * step).toFloat()
            for (c in 0 until cols) {
                val x = (c * step).toFloat()
                
                val idwResult = calculateIDWUltraFast(x, y, screenPoints)
                val valPoint = idwResult.first
                val distSq = idwResult.second
                
                val minVisible = if (mode == MapMode.RAIN) 0.08 else 5.0
                
                if ((valPoint > minVisible) && (distSq < maxDistSq)) {
                    val distance = sqrt(distSq)
                    val centerX = x + step / 2f
                    val centerY = y + step / 2f

                    // Escalado dinámico de sombras y desvanecimiento
                    val shadowLimit1 = influenceRadius * 0.4
                    val shadowLimit2 = influenceRadius * 0.85
                    
                    val shadowAlphaFactor = if (mode == MapMode.CLOUDS) 0.35f else 0.25f
                    val shadowAlpha = when {
                        distance < shadowLimit1 -> shadowAlphaFactor
                        distance > shadowLimit2 -> 0.0f
                        else -> shadowAlphaFactor * (1f - (distance.toFloat() - shadowLimit1.toFloat()) / (shadowLimit2 - shadowLimit1).toFloat())
                    }
                    
                    if (shadowAlpha > 0.02f) {
                        paint.color = Color.argb((50 * shadowAlpha).toInt(), 0, 0, 0)
                        canvas.drawCircle(centerX + 5, centerY + 5, radius, paint)
                    }

                    val fadeLimit1 = influenceRadius * 0.25
                    val fadeLimit2 = influenceRadius
                    val fadeFactor = when {
                        distance < fadeLimit1 -> 1.0
                        distance > fadeLimit2 -> 0.0
                        else -> 1.0 - (distance - fadeLimit1) / (fadeLimit2 - fadeLimit1)
                    }
                    
                    if (fadeFactor > 0.01) {
                        val finalAlpha = (alphaValue * fadeFactor).toInt()
                        paint.color = if (mode == MapMode.RAIN) {
                            getPrecipitationColor(valPoint, finalAlpha)
                        } else {
                            getCloudColor(valPoint, finalAlpha)
                        }
                        canvas.drawCircle(centerX, centerY, radius, paint)
                    }
                }
            }
        }
        
        paint.maskFilter = null
    }

    private fun calculateIDWUltraFast(x: Float, y: Float, screenPoints: List<Pair<Double, android.graphics.Point>>): Pair<Double, Double> {
        var weightedSum = 0.0
        var totalWeight = 0.0
        var minDistanceSq = Double.MAX_VALUE
        
        for (item in screenPoints) {
            val valPoint = item.first
            val screenPt = item.second
            
            val dx = x - screenPt.x
            val dy = y - screenPt.y
            
            val d2 = (dx * dx + dy * dy).toDouble()
            if (d2 < minDistanceSq) minDistanceSq = d2
            
            if (d2 < 1.0) return Pair(valPoint, d2)

            val weight = 1.0 / d2
            weightedSum += weight * valPoint
            totalWeight += weight
        }

        val value = if (totalWeight == 0.0) 0.0 else weightedSum / totalWeight
        return Pair(value, minDistanceSq)
    }
}
