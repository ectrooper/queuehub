package com.ljcf.queuehub.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import okhttp3.OkHttpClient
import okhttp3.Request
import org.osmdroid.util.GeoPoint
import java.util.concurrent.TimeUnit

@Keep
@JsonClass(generateAdapter = true)
data class OsrmResponse(
    @param:Json(name = "code") val code: String? = null,
    @param:Json(name = "routes") val routes: List<OsrmRoute>? = null
)

@Keep
@JsonClass(generateAdapter = true)
data class OsrmRoute(
    @param:Json(name = "distance") val distanceMeters: Double = 0.0,
    @param:Json(name = "duration") val durationSeconds: Double = 0.0,
    @param:Json(name = "geometry") val geometry: OsrmGeometry? = null
)

@Keep
@JsonClass(generateAdapter = true)
data class OsrmGeometry(
    @param:Json(name = "type") val type: String? = null,
    @param:Json(name = "coordinates") val coordinates: List<List<Double>>? = null
)

enum class RouteCalculationStatus {
    CALCULATING,
    DOWNLOADING_PARK_DATA
}

data class PedestrianRouteResult(
    val waypoints: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val isFallbackLine: Boolean = false
)

object RoutingService {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val osrmAdapter = moshi.adapter(OsrmResponse::class.java)

    /**
     * Obtiene la ruta peatonal desde [start] hasta [destination].
     * 1. Intenta calcular la ruta con el grafo interno de caminos peatonales (descargando el GeoJSON de OpenStreetMap automáticamente si no existe).
     * 2. Si falla, recurre a OSRM con filtro anti-desvíos exteriores o línea directa.
     */
    suspend fun getPedestrianRoute(
        context: Context,
        parkId: String?,
        parkLat: Double,
        parkLon: Double,
        start: GeoPoint,
        destination: GeoPoint,
        onStatusUpdate: ((RouteCalculationStatus) -> Unit)? = null
    ): PedestrianRouteResult = withContext(Dispatchers.IO) {
        onStatusUpdate?.invoke(RouteCalculationStatus.CALCULATING)

        // 1. Ruteo interno sobre GeoJSON del parque (automático universal para cualquier parque)
        if (!parkId.isNullOrEmpty()) {
            val localRoute = ParkGeoJsonRouter.calculateRoute(
                context = context,
                parkId = parkId,
                parkLat = parkLat,
                parkLon = parkLon,
                start = start,
                destination = destination,
                onDownloadingState = {
                    onStatusUpdate?.invoke(RouteCalculationStatus.DOWNLOADING_PARK_DATA)
                }
            )
            if (localRoute != null) {
                return@withContext localRoute
            }
        }

        // 2. Fallback OSRM
        val directDistance = start.distanceToAsDouble(destination)
        val url = "https://router.project-osrm.org/route/v1/foot/" +
                "${start.longitude},${start.latitude};${destination.longitude},${destination.latitude}" +
                "?overview=full&geometries=geojson&radiuses=80;80"

        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "QueueHubApp/1.0")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body.string()
                    if (bodyString.isNotEmpty()) {
                        val osrmRes = osrmAdapter.fromJson(bodyString)
                        val route = osrmRes?.routes?.firstOrNull()
                        if (route != null && osrmRes.code == "Ok") {
                            val coords = route.geometry?.coordinates ?: emptyList()
                            val geoPoints = coords.mapNotNull { point ->
                                if (point.size >= 2) {
                                    val lon = point[0]
                                    val lat = point[1]
                                    GeoPoint(lat, lon)
                                } else null
                            }

                            val maxAllowedDistance = (directDistance * 2.2) + 200.0
                            val isUnreasonableDetour = route.distanceMeters > maxAllowedDistance

                            if (!isUnreasonableDetour && geoPoints.size >= 2) {
                                return@withContext PedestrianRouteResult(
                                    waypoints = geoPoints,
                                    distanceMeters = route.distanceMeters,
                                    durationSeconds = route.durationSeconds,
                                    isFallbackLine = false
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Fallback: Línea directa
        val estimatedDuration = directDistance / 1.4

        PedestrianRouteResult(
            waypoints = listOf(start, destination),
            distanceMeters = directDistance,
            durationSeconds = estimatedDuration,
            isFallbackLine = true
        )
    }

    fun checkAndTriggerBackgroundMapUpdate(context: Context, parkId: String?, lat: Double, lon: Double) {
        if (parkId.isNullOrEmpty() || lat == 0.0 || lon == 0.0) return

        val isStale = ParkGeoJsonRouter.isLocalGeoJsonStale(context, parkId, maxAgeDays = 30)
        val shouldRetry = ParkGeoJsonRouter.shouldAttemptBackgroundDownload(context, parkId, retryIntervalMinutes = 15)

        if (isStale && shouldRetry) {
            CoroutineScope(Dispatchers.IO).launch {
                ParkGeoJsonRouter.recordBackgroundDownloadAttempt(context, parkId)
                ParkGeoJsonRouter.downloadAndSaveGeoJson(context, parkId, lat, lon)
            }
        }
    }

    fun checkAndTriggerAllParksBackgroundUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            for (park in ThemePark.entries) {
                if (park.lat == 0.0 || park.lon == 0.0) continue
                val isStale = ParkGeoJsonRouter.isLocalGeoJsonStale(context, park.id, maxAgeDays = 30)
                val shouldRetry = ParkGeoJsonRouter.shouldAttemptBackgroundDownload(context, park.id, retryIntervalMinutes = 15)

                if (isStale && shouldRetry) {
                    ParkGeoJsonRouter.recordBackgroundDownloadAttempt(context, park.id)
                    val success = ParkGeoJsonRouter.downloadAndSaveGeoJson(context, park.id, park.lat, park.lon)
                    if (success) {
                        Log.d("RoutingService", "Mapa para ${park.displayName} (${park.id}) actualizado silenciosamente en segundo plano.")
                    }
                    delay(1000.milliseconds)
                }
            }
        }
    }
}
