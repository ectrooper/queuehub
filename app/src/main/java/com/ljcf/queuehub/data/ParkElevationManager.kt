package com.ljcf.queuehub.data

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.Locale

object ParkElevationManager {

    private const val TAG = "ParkElevationManager"
    private val ramCache = ConcurrentHashMap<String, Double>()

    private fun makeKey(parkId: String, lat: Double, lon: Double): String {
        val latStr = String.format(Locale.US, "%.5f", lat)
        val lonStr = String.format(Locale.US, "%.5f", lon)
        return "${parkId}_${latStr}_${lonStr}"
    }

    private fun makePoiKey(parkId: String, poiId: String): String {
        return "${parkId}_poi_${poiId}"
    }

    /**
     * Obtiene la altitud (en metros) para una posición geográfica o POI.
     * Busca en 4 niveles: RAM -> Disco Local -> Assets -> Google Maps Elevation API.
     */
    suspend fun getElevation(
        context: Context,
        parkId: String,
        lat: Double,
        lon: Double,
        poiId: String? = null
    ): Double? {
        val key = makeKey(parkId, lat, lon)
        val pKey = poiId?.let { makePoiKey(parkId, it) }

        // Level 1: RAM Cache
        if (ramCache.containsKey(key)) return ramCache[key]
        if (pKey != null && ramCache.containsKey(pKey)) return ramCache[pKey]

        // Level 2: Local Disk JSON
        val diskElev = loadFromDisk(context, parkId, key, pKey)
        if (diskElev != null) {
            ramCache[key] = diskElev
            if (pKey != null) ramCache[pKey] = diskElev
            return diskElev
        }

        // Level 3: Assets JSON
        val assetElev = loadFromAssets(context, parkId, key, pKey)
        if (assetElev != null) {
            ramCache[key] = assetElev
            if (pKey != null) ramCache[pKey] = assetElev
            // Guardar también en disco local para acelerar accesos futuros
            saveToDisk(context, parkId, key, pKey, assetElev)
            return assetElev
        }

        // Level 4: Google Maps Elevation API (Network Fallback)
        val locationsStr = String.format(Locale.US, "%.6f,%.6f", lat, lon)
        val apiResponse = QueueTimesApi.instance.getElevationData(locationsStr)
        val resultElev = apiResponse?.results?.firstOrNull()?.elevation

        if (resultElev != null) {
            ramCache[key] = resultElev
            if (pKey != null) ramCache[pKey] = resultElev
            saveToDisk(context, parkId, key, pKey, resultElev)
            Log.d(TAG, "Elevación obtenida vía API de Google para $parkId ($lat, $lon): $resultElev m")
            return resultElev
        }

        return null
    }

    /**
     * Carga altitudes batch para múltiples puntos (ej. Origen y Destino).
     */
    suspend fun getElevations(
        context: Context,
        parkId: String,
        points: List<Pair<Double, Double>>
    ): Map<Pair<Double, Double>, Double> {
        val resultMap = mutableMapOf<Pair<Double, Double>, Double>()
        val missingPoints = mutableListOf<Pair<Double, Double>>()

        for (pt in points) {
            val (lat, lon) = pt
            val key = makeKey(parkId, lat, lon)
            val cached = ramCache[key]
                ?: loadFromDisk(context, parkId, key, null)
                ?: loadFromAssets(context, parkId, key, null)

            if (cached != null) {
                ramCache[key] = cached
                resultMap[pt] = cached
            } else {
                missingPoints.add(pt)
            }
        }

        if (missingPoints.isNotEmpty()) {
            val locsParam = missingPoints.joinToString("|") { (lat, lon) ->
                String.format(Locale.US, "%.6f,%.6f", lat, lon)
            }
            val response = QueueTimesApi.instance.getElevationData(locsParam)
            val results = response?.results ?: emptyList()

            for (i in missingPoints.indices) {
                val pt = missingPoints[i]
                val elev = results.getOrNull(i)?.elevation
                if (elev != null) {
                    val key = makeKey(parkId, pt.first, pt.second)
                    ramCache[key] = elev
                    resultMap[pt] = elev
                    saveToDisk(context, parkId, key, null, elev)
                }
            }
        }

        return resultMap
    }

    private fun loadFromDisk(context: Context, parkId: String, key: String, poiKey: String?): Double? {
        return try {
            val dir = File(context.filesDir, "elevation")
            val file = File(dir, "${parkId}_elevation.json")
            if (!file.exists()) return null
            val json = JSONObject(file.readText())
            val elevs = json.optJSONObject("elevations") ?: return null
            val valByKey = elevs.optDouble(key, Double.NaN)
            if (!valByKey.isNaN()) return valByKey
            if (poiKey != null) {
                val valByPoi = elevs.optDouble(poiKey, Double.NaN)
                if (!valByPoi.isNaN()) return valByPoi
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun loadFromAssets(context: Context, parkId: String, key: String, poiKey: String?): Double? {
        return try {
            val jsonString = context.assets.open("elevation/$parkId.json").bufferedReader().use { it.readText() }
            val json = JSONObject(jsonString)
            val elevs = json.optJSONObject("elevations") ?: return null
            val valByKey = elevs.optDouble(key, Double.NaN)
            if (!valByKey.isNaN()) return valByKey
            if (poiKey != null) {
                val valByPoi = elevs.optDouble(poiKey, Double.NaN)
                if (!valByPoi.isNaN()) return valByPoi
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToDisk(context: Context, parkId: String, key: String, poiKey: String?, elevation: Double) {
        try {
            val dir = File(context.filesDir, "elevation")
            dir.mkdirs()
            val file = File(dir, "${parkId}_elevation.json")
            val json = if (file.exists() && file.length() > 0) {
                JSONObject(file.readText())
            } else {
                JSONObject().apply {
                    put("parkId", parkId)
                    put("elevations", JSONObject())
                }
            }
            val elevs = json.optJSONObject("elevations") ?: JSONObject().also { json.put("elevations", it) }
            elevs.put(key, elevation)
            if (poiKey != null) {
                elevs.put(poiKey, elevation)
            }
            file.writeText(json.toString(2))
        } catch (e: Exception) {
            Log.e(TAG, "Error guardando elevación en disco", e)
        }
    }
}
