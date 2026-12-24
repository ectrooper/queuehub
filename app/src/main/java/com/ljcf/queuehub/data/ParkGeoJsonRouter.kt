package com.ljcf.queuehub.data

import android.content.Context
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.PriorityQueue
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ParkGeoJsonRouter {

    private data class NodeKey(val lonRounded: Int, val latRounded: Int, val rawLon: Double, val rawLat: Double) {
        fun toGeoPoint() = GeoPoint(rawLat, rawLon)
    }

    private data class Edge(val target: NodeKey, val weightMeters: Double)

    private fun approxDistanceMeters(p1Lon: Double, p1Lat: Double, p2Lon: Double, p2Lat: Double): Double {
        val dx = (p1Lon - p2Lon) * 85000.0
        val dy = (p1Lat - p2Lat) * 111000.0
        return sqrt(dx * dx + dy * dy)
    }

    /**
     * Calcula una ruta interna a pie usando el GeoJSON de caminos del parque.
     * Si no existe localmente ni en assets, lo descarga automáticamente de OpenStreetMap (Overpass API) para cualquier parque.
     */
    fun calculateRoute(
        context: Context,
        parkId: String,
        parkLat: Double,
        parkLon: Double,
        start: GeoPoint,
        destination: GeoPoint,
        onDownloadingState: (() -> Unit)? = null
    ): PedestrianRouteResult? {
        val jsonString = loadOrDownloadGeoJsonString(context, parkId, parkLat, parkLon, onDownloadingState) ?: return null

        return try {
            val geoJson = JSONObject(jsonString)
            val features = geoJson.optJSONArray("features") ?: return null

            val graph = mutableMapOf<NodeKey, MutableList<Edge>>()
            val keyCache = mutableMapOf<Pair<Int, Int>, NodeKey>()

            fun getOrCreateKey(lon: Double, lat: Double): NodeKey {
                val rLon = (lon * 100000).roundToInt()
                val rLat = (lat * 100000).roundToInt()
                val pair = Pair(rLon, rLat)
                return keyCache.getOrPut(pair) {
                    val key = NodeKey(rLon, rLat, lon, lat)
                    graph[key] = mutableListOf()
                    key
                }
            }

            for (i in 0 until features.length()) {
                val feat = features.optJSONObject(i) ?: continue
                val props = feat.optJSONObject("properties")
                val highway = props?.optString("highway") ?: ""
                val access = props?.optString("access") ?: "public"

                if (highway !in listOf("footway", "pedestrian", "path", "steps")) continue
                if (access in listOf("private", "no", "employees")) continue

                val geom = feat.optJSONObject("geometry") ?: continue
                if (geom.optString("type") != "LineString") continue
                val coords = geom.optJSONArray("coordinates") ?: continue

                for (j in 0 until coords.length() - 1) {
                    val c1 = coords.optJSONArray(j) ?: continue
                    val c2 = coords.optJSONArray(j + 1) ?: continue
                    if (c1.length() >= 2 && c2.length() >= 2) {
                        val lon1 = c1.getDouble(0)
                        val lat1 = c1.getDouble(1)
                        val lon2 = c2.getDouble(0)
                        val lat2 = c2.getDouble(1)

                        val k1 = getOrCreateKey(lon1, lat1)
                        val k2 = getOrCreateKey(lon2, lat2)
                        val dist = approxDistanceMeters(lon1, lat1, lon2, lat2)

                        graph[k1]?.add(Edge(k2, dist))
                        graph[k2]?.add(Edge(k1, dist))
                    }
                }
            }

            if (graph.isEmpty()) return null

            // Unir únicamente extremos de vías (nodos terminales sin salida) si hay una brecha real muy pequeña (< 7m)
            val deadEndKeys = graph.filter { it.value.size == 1 }.keys
            for (k1 in deadEndKeys) {
                val edges1 = graph[k1] ?: continue
                for (k2 in graph.keys) {
                    if (k1 != k2) {
                        val d = approxDistanceMeters(k1.rawLon, k1.rawLat, k2.rawLon, k2.rawLat)
                        if (d < 7.0) {
                            edges1.add(Edge(k2, d))
                            graph[k2]?.add(Edge(k1, d))
                        }
                    }
                }
            }

            val allKeys = graph.keys
            val startNode =     allKeys.minByOrNull { approxDistanceMeters(it.rawLon, it.rawLat, start.longitude, start.latitude) } ?: return null
            val endNode = allKeys.minByOrNull { approxDistanceMeters(it.rawLon, it.rawLat, destination.longitude, destination.latitude) } ?: return null

            data class PathState(val node: NodeKey, val cost: Double, val prev: PathState?) : Comparable<PathState> {
                override fun compareTo(other: PathState): Int = cost.compareTo(other.cost)
            }

            val distances = mutableMapOf<NodeKey, Double>()
            val pq = PriorityQueue<PathState>()

            distances[startNode] = 0.0
            pq.add(PathState(startNode, 0.0, null))

            var finalState: PathState? = null
            var bestFallbackState: PathState? = null
            var minDistToDest = Double.MAX_VALUE

            while (pq.isNotEmpty()) {
                val curr = pq.poll() ?: break
                if (curr.cost > (distances[curr.node] ?: Double.MAX_VALUE)) continue

                // Seguimiento del nodo alcanzable desde el inicio que queda más cerca del destino
                val distToDest = approxDistanceMeters(curr.node.rawLon, curr.node.rawLat, destination.longitude, destination.latitude)
                if (distToDest < minDistToDest) {
                    minDistToDest = distToDest
                    bestFallbackState = curr
                }

                if (curr.node == endNode) {
                    finalState = curr
                    break
                }

                val edges = graph[curr.node] ?: emptyList()
                for (edge in edges) {
                    val newDist = curr.cost + edge.weightMeters
                    if (newDist < (distances[edge.target] ?: Double.MAX_VALUE)) {
                        distances[edge.target] = newDist
                        pq.add(PathState(edge.target, newDist, curr))
                    }
                }
            }

            // Si no se pudo llegar exactamente al nodo final (ej. POI fuera de caminos o en subgrafo aislado), usar el nodo más cercano alcanzable
            val targetState = finalState ?: bestFallbackState

            if (targetState != null) {
                val waypoints = mutableListOf<GeoPoint>()
                var curr: PathState? = targetState
                while (curr != null) {
                    waypoints.add(0, curr.node.toGeoPoint())
                    curr = curr.prev
                }

                if (waypoints.isNotEmpty()) {
                    waypoints.add(0, start)
                    waypoints.add(destination)
                }

                val lastPathNode = targetState.node
                val remainingDistToDest = approxDistanceMeters(lastPathNode.rawLon, lastPathNode.rawLat, destination.longitude, destination.latitude)
                val totalMeters = targetState.cost + remainingDistToDest
                val durationSecs = totalMeters / 1.4

                PedestrianRouteResult(
                    waypoints = waypoints,
                    distanceMeters = totalMeters,
                    durationSeconds = durationSecs,
                    isFallbackLine = false
                )
            } else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun isLocalGeoJsonStale(context: Context, parkId: String, maxAgeDays: Int = 30): Boolean {
        val localFile = File(File(context.filesDir, "parks"), "$parkId.geojson")
        if (!localFile.exists() || localFile.length() <= 10) return true
        val ageMillis = System.currentTimeMillis() - localFile.lastModified()
        val maxAgeMillis = maxAgeDays.toLong() * 24 * 60 * 60 * 1000
        return ageMillis > maxAgeMillis
    }

    fun shouldAttemptBackgroundDownload(context: Context, parkId: String, retryIntervalMinutes: Long = 15): Boolean {
        val prefs = context.getSharedPreferences("QueueHubGeoJsonPrefs", Context.MODE_PRIVATE)
        val lastAttempt = prefs.getLong("last_attempt_$parkId", 0L)
        val elapsed = System.currentTimeMillis() - lastAttempt
        val minIntervalMillis = retryIntervalMinutes * 60 * 1000
        return elapsed >= minIntervalMillis
    }

    fun recordBackgroundDownloadAttempt(context: Context, parkId: String) {
        val prefs = context.getSharedPreferences("QueueHubGeoJsonPrefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_attempt_$parkId", System.currentTimeMillis()).apply()
    }

    fun loadLocalGeoJsonString(context: Context, parkId: String): String? {
        val localDir = File(context.filesDir, "parks")
        val localFile = File(localDir, "$parkId.geojson")

        // 1. Si existe en archivos locales del dispositivo
        if (localFile.exists() && localFile.length() > 10) {
            try { return localFile.readText() } catch (_: Exception) {}
        }

        // 2. Si existe en assets, copiarlo a disco y devolverlo
        try {
            val assetStr = context.assets.open("parks/$parkId.geojson").bufferedReader().use { it.readText() }
            if (assetStr.length > 10) {
                localDir.mkdirs()
                localFile.writeText(assetStr)
                return assetStr
            }
        } catch (_: Exception) {}

        return null
    }

    fun downloadAndSaveGeoJson(context: Context, parkId: String, lat: Double, lon: Double): Boolean {
        if (lat == 0.0 || lon == 0.0) return false
        val downloadedJson = fetchGeoJsonFromOverpass(lat, lon)
        if (!downloadedJson.isNullOrEmpty() && downloadedJson.length > 50) {
            val localDir = File(context.filesDir, "parks")
            val localFile = File(localDir, "$parkId.geojson")
            localDir.mkdirs()
            localFile.writeText(downloadedJson)
            Log.d("ParkGeoJsonRouter", "GeoJSON de $parkId actualizado correctamente en disco.")
            return true
        }
        return false
    }

    private fun loadOrDownloadGeoJsonString(
        context: Context,
        parkId: String,
        lat: Double,
        lon: Double,
        onDownloadingState: (() -> Unit)? = null
    ): String? {
        // 1 & 2. Cargar de disco o assets si ya existe (instantáneo)
        val localStr = loadLocalGeoJsonString(context, parkId)
        if (localStr != null) return localStr

        // 3. Si no existe en ningún lado (primera vez que se abre el parque y no estaba pre-incluido)
        if (lat != 0.0 && lon != 0.0) {
            try {
                onDownloadingState?.invoke()
                if (downloadAndSaveGeoJson(context, parkId, lat, lon)) {
                    return loadLocalGeoJsonString(context, parkId)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return null
    }

    private val overpassClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun fetchGeoJsonFromOverpass(lat: Double, lon: Double): String? {
        val delta = 0.018 // ~2km bbox
        val south = lat - delta
        val north = lat + delta
        val west = lon - delta
        val east = lon + delta

        val query = "[out:json][timeout:10];(way[\"highway\"~\"footway|pedestrian|path|steps\"]($south,$west,$north,$east););out body;>;out skel qt;"

        val endpoints = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )

        val requestBody = query.toRequestBody("text/plain; charset=utf-8".toMediaType())

        for (url in endpoints) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .post(requestBody)
                    .header("User-Agent", "QueueHubApp/1.0")
                    .build()

                overpassClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bodyStr = response.body.string()
                        if (bodyStr.isNotEmpty()) {
                            val geoJson = convertOverpassJsonToGeoJson(bodyStr)
                            if (!geoJson.isNullOrEmpty() && geoJson.length > 50) {
                                Log.d("ParkGeoJsonRouter", "GeoJSON descargado exitosamente de: $url")
                                return geoJson
                            }
                        }
                    } else {
                        Log.w("ParkGeoJsonRouter", "Overpass HTTP ${response.code} en $url, probando siguiente espejo...")
                    }
                }
            } catch (e: Exception) {
                Log.w("ParkGeoJsonRouter", "Error al conectar con $url (${e.message}), probando siguiente espejo...")
            }
        }

        return null
    }

    private fun convertOverpassJsonToGeoJson(overpassJson: String): String? {
        try {
            val root = JSONObject(overpassJson)
            val elements = root.optJSONArray("elements") ?: return null
            val nodes = mutableMapOf<Long, Pair<Double, Double>>()
            val ways = mutableListOf<JSONObject>()

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                if (el.optString("type") == "node") {
                    val id = el.optLong("id")
                    val lon = el.optDouble("lon")
                    val lat = el.optDouble("lat")
                    nodes[id] = Pair(lon, lat)
                } else if (el.optString("type") == "way") {
                    ways.add(el)
                }
            }

            val features = JSONArray()
            for (way in ways) {
                val tags = way.optJSONObject("tags") ?: continue
                val highway = tags.optString("highway")
                val access = tags.optString("access") ?: "public"

                if (highway !in listOf("footway", "pedestrian", "path", "steps")) continue
                if (access in listOf("private", "no", "employees")) continue

                val nodeRefs = way.optJSONArray("nodes") ?: continue
                val coords = JSONArray()
                for (j in 0 until nodeRefs.length()) {
                    val nodeId = nodeRefs.optLong(j)
                    val pt = nodes[nodeId]
                    if (pt != null) {
                        val ptArr = JSONArray()
                        ptArr.put(pt.first)
                        ptArr.put(pt.second)
                        coords.put(ptArr)
                    }
                }

                if (coords.length() >= 2) {
                    val feature = JSONObject()
                    feature.put("type", "Feature")
                    val props = JSONObject()
                    props.put("highway", highway)
                    props.put("access", access)
                    feature.put("properties", props)

                    val geom = JSONObject()
                    geom.put("type", "LineString")
                    geom.put("coordinates", coords)
                    feature.put("geometry", geom)

                    features.put(feature)
                }
            }

            val featureCollection = JSONObject()
            featureCollection.put("type", "FeatureCollection")
            featureCollection.put("features", features)
            return featureCollection.toString()
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
