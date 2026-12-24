package com.ljcf.queuehub.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.app.ActivityCompat
import org.osmdroid.util.GeoPoint
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val IN_PARK_RADIUS_METERS = 2000.0
private const val EARTH_RADIUS_METERS = 6_371_000.0
private const val METERS_PER_MILE = 1609.34

data class ParkWithDistance(
    val park: ThemePark,
    val distanceMeters: Double,
    val isInsidePark: Boolean
)

/**
 * Calcula la distancia en metros entre dos coordenadas geográficas usando la fórmula de Haversine.
 */
fun haversineDistanceMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val radLat1 = Math.toRadians(lat1)
    val radLat2 = Math.toRadians(lat2)

    val a = sin(dLat / 2).pow(2) +
        cos(radLat1) * cos(radLat2) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_METERS * c
}

/**
 * Devuelve el parque en el que se encuentra el usuario si su distancia al parque más cercano
 * está dentro de [inParkRadiusMeters]. En resorts multi-parque (p. ej. PortAventura / Ferrari Land
 * o Disneyland Paris / Disney Adventure World), solo devuelve el parque más cercano.
 */
fun detectCurrentPark(
    userLat: Double,
    userLon: Double,
    parks: List<ThemePark> = ThemePark.entries,
    inParkRadiusMeters: Double = IN_PARK_RADIUS_METERS
): ThemePark? {
    val nearest = parks.minByOrNull { park ->
        haversineDistanceMeters(userLat, userLon, park.lat, park.lon)
    } ?: return null
    val nearestDist = haversineDistanceMeters(userLat, userLon, nearest.lat, nearest.lon)
    return if (nearestDist <= inParkRadiusMeters) nearest else null
}

/**
 * Ordena [parks] de menor a mayor distancia respecto a ([userLat], [userLon]) e indica
 * si el usuario se encuentra dentro del parque más cercano de [allParksForInParkCheck].
 */
fun sortParksByDistance(
    parks: List<ThemePark>,
    userLat: Double,
    userLon: Double,
    allParksForInParkCheck: List<ThemePark> = ThemePark.entries,
    inParkRadiusMeters: Double = IN_PARK_RADIUS_METERS
): List<ParkWithDistance> {
    val currentPark = detectCurrentPark(
        userLat = userLat,
        userLon = userLon,
        parks = allParksForInParkCheck,
        inParkRadiusMeters = inParkRadiusMeters
    )
    return parks
        .map { park ->
            val distance = haversineDistanceMeters(userLat, userLon, park.lat, park.lon)
            ParkWithDistance(
                park = park,
                distanceMeters = distance,
                isInsidePark = park == currentPark
            )
        }
        .sortedBy { it.distanceMeters }
}

/**
 * Formatea una distancia en metros según la unidad seleccionada por el usuario ("KM" o "MI").
 */
fun formatParkDistance(distanceMeters: Double, distUnit: String = "KM"): String {
    val safeMeters = distanceMeters.coerceAtLeast(0.0)
    return if (distUnit == "MI") {
        val miles = safeMeters / METERS_PER_MILE
        when {
            miles >= 100.0 -> "${miles.roundToInt()} mi"
            miles < 0.1 -> "< 0.1 mi"
            else -> String.format(Locale.US, "%.1f mi", miles)
        }
    } else {
        if (safeMeters < 1000.0) {
            "${safeMeters.roundToInt()} m"
        } else {
            val km = safeMeters / 1000.0
            if (km >= 100.0) {
                "${km.roundToInt()} km"
            } else {
                String.format(Locale.US, "%.1f km", km)
            }
        }
    }
}

fun hasLocationPermission(context: Context): Boolean {
    val hasFine = ActivityCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ActivityCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return hasFine || hasCoarse
}

fun isDeviceLocationEnabled(context: Context): Boolean {
    val locMgr = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        locMgr.isLocationEnabled
    } else {
        locMgr.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locMgr.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

/**
 * Obtiene la última ubicación conocida más reciente del dispositivo para evitar esperas
 * mientras el proveedor GPS/red obtiene una posición nueva.
 */
@SuppressLint("MissingPermission")
fun getBestLastKnownLocation(context: Context): GeoPoint? {
    if (!hasLocationPermission(context)) return null
    val locMgr = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

    val providers = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(LocationManager.FUSED_PROVIDER)
        }
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
    }

    var bestLocation: Location? = null
    for (provider in providers) {
        val candidate = try {
            locMgr.getLastKnownLocation(provider)
        } catch (_: Exception) {
            null
        } ?: continue

        if (candidate.latitude == 0.0 && candidate.longitude == 0.0) continue

        if (bestLocation == null || candidate.time > bestLocation.time) {
            bestLocation = candidate
        }
    }

    return bestLocation?.let { GeoPoint(it.latitude, it.longitude) }
}

/**
 * Solicita una actualización única de ubicación de forma inmediata cuando aún no existe una posición
 * válida en caché (útil al activar la ubicación por primera vez o en interiores).
 */
@SuppressLint("MissingPermission")
fun requestImmediateLocation(context: Context, onLocation: (GeoPoint) -> Unit) {
    if (!hasLocationPermission(context) || !isDeviceLocationEnabled(context)) return
    val locMgr = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val provider = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                locMgr.allProviders.contains(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            locMgr.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locMgr.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return
        }
        try {
            locMgr.getCurrentLocation(
                provider,
                null,
                androidx.core.content.ContextCompat.getMainExecutor(context)
            ) { location ->
                if (location != null && (location.latitude != 0.0 || location.longitude != 0.0)) {
                    onLocation(GeoPoint(location.latitude, location.longitude))
                }
            }
        } catch (_: Exception) {}
    }
}

