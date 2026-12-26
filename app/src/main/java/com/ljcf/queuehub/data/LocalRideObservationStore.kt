package com.ljcf.queuehub.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import kotlin.math.abs

/**
 * Almacén ligero por día (`parkId_YYYY-MM-DD`) de transiciones y muestras en vivo observadas
 * por la propia app (tanto en la lista principal como en segundo plano mediante alertas).
 *
 * Permite capturar paradas breves (< 30 min) ocurridas entre ciclos de escritura en Firestore
 * sin coste adicional de servidor ni red.
 */
object LocalRideObservationStore {

    private const val PREFS_NAME = "queuehub_local_ride_observations"
    private const val KEY_PREFIX = "obs_"
    private const val MAX_SAMPLES_PER_RIDE = 60
    private const val OPERATIONAL_SAMPLE_MIN_GAP_MINUTES = 10
    private const val OPERATIONAL_WAIT_DELTA_THRESHOLD = 10
    private const val LAST_UPDATED_MAX_AGE_MINUTES = 20

    internal data class LocalRideBucket(
        val canonicalKey: String,
        val entityId: String? = null,
        val name: String = "",
        val samples: MutableList<RideDailySample> = mutableListOf(),
    )

    private val lock = Any()
    private val memoryCache = mutableMapOf<String, MutableMap<String, LocalRideBucket>>()
    private val hydratedKeys = mutableSetOf<String>()

    fun recordObservations(
        context: Context?,
        park: ThemePark,
        rides: List<Ride>,
        isParkOpen: Boolean,
        now: Date = Date(),
    ) {
        if (rides.isEmpty()) return
        val hasAnyOperating = rides.any { it.status == RideStatus.OPERATING || it.status == RideStatus.FULL }
        if (!isParkOpen && !hasAnyOperating) return

        val todayDate = formatParkLocalDate(park.timeZone, now)
        val nowLocalTime = formatParkLocalTime(park.timeZone, now)
        val docKey = "$KEY_PREFIX${park.id}_$todayDate"

        synchronized(lock) {
            val parkMap = getOrLoadParkMapLocked(context, park.id, todayDate, docKey)
            var dirty = false

            for (ride in rides) {
                val sampleStatus = mapRideStatusToSampleStatus(ride.status) ?: continue
                val key = normalizeRideKey(ride.name).ifBlank {
                    normalizeRideKey(simplifyRideName(ride.name, park))
                }
                if (key.isBlank()) continue

                val bucket = parkMap.getOrPut(key) {
                    LocalRideBucket(
                        canonicalKey = key,
                        entityId = ride.externalId?.takeIf { it.isNotBlank() },
                        name = ride.name,
                    )
                }

                val isTransition = bucket.samples.lastOrNull()?.let { it.status != sampleStatus } ?: false
                val sampleTime = resolveObservationTime(
                    ride = ride,
                    todayDate = todayDate,
                    nowLocalTime = nowLocalTime,
                    parkTimeZoneId = park.timeZone,
                    preferApiTimestamp = isTransition,
                )
                val wait = if (sampleStatus == RideSampleStatus.OPERATING && ride.waitTime >= 0) {
                    ride.waitTime
                } else {
                    null
                }
                val candidate = RideDailySample(
                    time = sampleTime,
                    waitTime = wait,
                    status = sampleStatus,
                    isLocalOrLive = true,
                )

                if (appendLocalSampleIfNeeded(bucket.samples, candidate)) {
                    dirty = true
                }
                if (bucket.entityId.isNullOrBlank() && !ride.externalId.isNullOrBlank()) {
                    parkMap[key] = bucket.copy(entityId = ride.externalId)
                    dirty = true
                }
            }

            if (dirty && context != null) {
                persistParkMapLocked(context, park.id, todayDate, docKey, parkMap)
            }
        }
    }

    fun getObservationsForRide(
        context: Context?,
        park: ThemePark,
        todayDate: String,
        externalId: String?,
        candidates: List<String>,
    ): List<RideDailySample> {
        val docKey = "$KEY_PREFIX${park.id}_$todayDate"
        synchronized(lock) {
            val parkMap = getOrLoadParkMapLocked(context, park.id, todayDate, docKey)
            if (parkMap.isEmpty()) return emptyList()

            val matched = findMatchingBucket(parkMap, externalId, candidates) ?: return emptyList()
            return matched.samples.sortedBy { it.time }
        }
    }

    internal fun clearMemoryForTests() {
        synchronized(lock) {
            memoryCache.clear()
            hydratedKeys.clear()
        }
    }

    private fun findMatchingBucket(
        parkMap: Map<String, LocalRideBucket>,
        externalId: String?,
        candidates: List<String>,
    ): LocalRideBucket? {
        if (!externalId.isNullOrBlank()) {
            parkMap.values.firstOrNull { it.entityId.equals(externalId, ignoreCase = true) }?.let { return it }
        }
        for (key in candidates) {
            parkMap[key]?.let { return it }
        }
        for (key in candidates) {
            parkMap.values.firstOrNull { normalizeRideKey(it.name) == key }?.let { return it }
        }
        return null
    }

    private fun getOrLoadParkMapLocked(
        context: Context?,
        parkId: String,
        todayDate: String,
        docKey: String,
    ): MutableMap<String, LocalRideBucket> {
        if (context != null && docKey !in hydratedKeys) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(docKey, null)
            if (!raw.isNullOrBlank()) {
                memoryCache[docKey] = deserializeParkMap(raw)
            }
            // Limpiar fechas antiguas del mismo parque en memoria
            val parkPrefix = "$KEY_PREFIX${parkId}_"
            memoryCache.keys.filter { it.startsWith(parkPrefix) && it != docKey }.forEach {
                memoryCache.remove(it)
                hydratedKeys.remove(it)
            }
            hydratedKeys.add(docKey)
        }
        return memoryCache.getOrPut(docKey) { mutableMapOf() }
    }

    private fun persistParkMapLocked(
        context: Context,
        parkId: String,
        todayDate: String,
        docKey: String,
        parkMap: Map<String, LocalRideBucket>,
    ) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val parkPrefix = "$KEY_PREFIX${parkId}_"
            val staleKeys = prefs.all.keys.filter { key ->
                key.startsWith(parkPrefix) && key != docKey
            }
            val encoded = serializeParkMap(parkMap)
            prefs.edit {
                staleKeys.forEach { remove(it) }
                putString(docKey, encoded)
            }
        } catch (_: Exception) {
            // Nunca bloquear la UI ni el ViewModel por un error de persistencia local
        }
    }

    private fun serializeParkMap(parkMap: Map<String, LocalRideBucket>): String {
        val root = JSONObject()
        for ((key, bucket) in parkMap) {
            val rideObj = JSONObject()
            rideObj.put("n", bucket.name)
            if (!bucket.entityId.isNullOrBlank()) {
                rideObj.put("e", bucket.entityId)
            }
            val arr = JSONArray()
            for (s in bucket.samples) {
                val item = JSONObject()
                item.put("t", s.time)
                item.put("s", s.status.code)
                if (s.waitTime != null) item.put("w", s.waitTime)
                arr.put(item)
            }
            rideObj.put("a", arr)
            root.put(key, rideObj)
        }
        return root.toString()
    }

    private fun deserializeParkMap(raw: String): MutableMap<String, LocalRideBucket> {
        val out = mutableMapOf<String, LocalRideBucket>()
        try {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val rideObj = root.optJSONObject(key) ?: continue
                val name = rideObj.optString("n", "")
                val entityId = rideObj.optString("e", "").takeIf { it.isNotBlank() }
                val arr = rideObj.optJSONArray("a") ?: continue
                val samples = mutableListOf<RideDailySample>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val t = item.optString("t", "").trim()
                    if (t.isBlank()) continue
                    val s = RideSampleStatus.fromCode(item.optString("s", "C"))
                    val w = if (item.has("w") && !item.isNull("w")) item.optInt("w") else null
                    samples.add(RideDailySample(time = t, waitTime = w, status = s, isLocalOrLive = true))
                }
                if (samples.isNotEmpty()) {
                    out[key] = LocalRideBucket(
                        canonicalKey = key,
                        entityId = entityId,
                        name = name,
                        samples = samples,
                    )
                }
            }
        } catch (_: Exception) {
            return mutableMapOf()
        }
        return out
    }

    internal fun mapRideStatusToSampleStatus(status: RideStatus): RideSampleStatus? = when (status) {
        RideStatus.OPERATING, RideStatus.FULL -> RideSampleStatus.OPERATING
        RideStatus.DOWN, RideStatus.NOT_OPERATING -> RideSampleStatus.DOWN
        RideStatus.REFURBISHMENT -> RideSampleStatus.REFURBISHMENT
        RideStatus.CLOSED, RideStatus.CLOSED_TODAY -> RideSampleStatus.CLOSED
        RideStatus.NO_DATA -> null
    }

    internal fun resolveObservationTime(
        ride: Ride,
        todayDate: String,
        nowLocalTime: String,
        parkTimeZoneId: String,
        preferApiTimestamp: Boolean,
    ): String {
        if (!preferApiTimestamp) return nowLocalTime
        val parsed = parseIsoToLocalDateTime(ride.lastUpdated, parkTimeZoneId) ?: return nowLocalTime
        if (parsed.first != todayDate) return nowLocalTime
        val updatedMin = parseHHmmToMinutes(parsed.second) ?: return nowLocalTime
        val nowMin = parseHHmmToMinutes(nowLocalTime) ?: return nowLocalTime
        val diff = nowMin - updatedMin
        return if (diff in 0..LAST_UPDATED_MAX_AGE_MINUTES) parsed.second else nowLocalTime
    }

    internal fun appendLocalSampleIfNeeded(
        samples: MutableList<RideDailySample>,
        candidate: RideDailySample,
    ): Boolean {
        val last = samples.lastOrNull()
        if (last == null) {
            samples.add(candidate)
            return true
        }

        val lastMin = parseHHmmToMinutes(last.time)
        val candMin = parseHHmmToMinutes(candidate.time)

        // Si por reloj/lastUpdated llega un punto anterior al último guardado, ignoramos salvo transición en mismo minuto
        if (lastMin != null && candMin != null && candMin < lastMin) {
            return false
        }

        // Mismo minuto exacto
        if (last.time == candidate.time) {
            if (last.status != candidate.status || last.waitTime != candidate.waitTime) {
                samples[samples.lastIndex] = candidate
                return true
            }
            return false
        }

        // Cambio de estado: registrar SIEMPRE
        if (last.status != candidate.status) {
            addCapped(samples, candidate)
            return true
        }

        // Mismo estado no operativo: evitar duplicados innecesarios
        if (candidate.status != RideSampleStatus.OPERATING) {
            return false
        }

        // Mismo estado operativo: registrar si pasaron >=10 min o cambió la espera >=10 min
        val elapsed = if (lastMin != null && candMin != null) candMin - lastMin else OPERATIONAL_SAMPLE_MIN_GAP_MINUTES
        val waitChanged = if (last.waitTime != null && candidate.waitTime != null) {
            abs(candidate.waitTime - last.waitTime) >= OPERATIONAL_WAIT_DELTA_THRESHOLD
        } else {
            last.waitTime != candidate.waitTime
        }
        if (elapsed >= OPERATIONAL_SAMPLE_MIN_GAP_MINUTES || waitChanged) {
            addCapped(samples, candidate)
            return true
        }
        return false
    }

    private fun addCapped(samples: MutableList<RideDailySample>, candidate: RideDailySample) {
        samples.add(candidate)
        if (samples.size > MAX_SAMPLES_PER_RIDE) {
            // Priorizar conservar cambios de estado eliminando primero un punto operativo intermedio redundante
            val redundantIdx = (1 until samples.lastIndex).firstOrNull { idx ->
                samples[idx].status == RideSampleStatus.OPERATING &&
                    samples[idx - 1].status == RideSampleStatus.OPERATING &&
                    samples[idx + 1].status == RideSampleStatus.OPERATING
            }
            if (redundantIdx != null) {
                samples.removeAt(redundantIdx)
            } else {
                samples.removeAt(0)
            }
        }
    }
}
