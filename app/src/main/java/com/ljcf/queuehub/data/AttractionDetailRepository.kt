package com.ljcf.queuehub.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Repositorio con caché en memoria por parque para las 3 capas de datos de cada atracción:
 * - Capa 1: `park_attraction_specs/{parkId}` (estático, 1 lectura/sesión por parque)
 * - Capa 2: `park_attraction_stats/{parkId}` (diario park.fan, TTL 60 min por parque)
 * - Capa 3: `park_rides_daily_history/{parkId}_{YYYY-MM-DD}` + `park_rides_status_tracker/{parkId}` (TTL 5 min)
 */
class AttractionDetailRepository(
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) {
    companion object {
        val instance: AttractionDetailRepository by lazy { AttractionDetailRepository() }

        private const val COLLECTION_SPECS = "park_attraction_specs"
        private const val COLLECTION_STATS = "park_attraction_stats"
        private const val COLLECTION_RIDES_DAILY = "park_rides_daily_history"
        private const val COLLECTION_STATUS_TRACKER = "park_rides_status_tracker"
        private const val COLLECTION_RATINGS = "park_attraction_ratings"

        private const val STATS_CACHE_TTL_MS = 60L * 60L * 1000L // 60 min
        private const val LIVE_HISTORY_CACHE_TTL_MS = 5L * 60L * 1000L // 5 min
    }

    private data class TimedCache<T>(val value: T, val fetchedAtMs: Long)
    private data class CachedOptional<T>(val value: T?)
    private data class ParsedParkStatusTracker(
        val rides: Map<String, RideStatusTrackerEntry> = emptyMap(),
        val availableDates: List<String> = emptyList(),
    )

    private val specsCache = ConcurrentHashMap<String, ParkAttractionSpecsDocument>()
    private val statsCache = ConcurrentHashMap<String, TimedCache<Map<String, ParkFanAttractionStats>>>()
    private val dailyHistoryCache = ConcurrentHashMap<String, TimedCache<ParsedParkDailyRidesHistory>>()
    private val historicalDailyCache = ConcurrentHashMap<String, CachedOptional<ParsedParkDailyRidesHistory>>()
    private val statusTrackerCache = ConcurrentHashMap<String, TimedCache<ParsedParkStatusTracker>>()
    private val ratingsCache = ConcurrentHashMap<String, Map<String, AttractionGoogleRating>>()

    suspend fun loadAttractionDetail(
        park: ThemePark,
        ride: Ride,
        forceRefresh: Boolean = false,
        context: Context? = null,
        isParkOpen: Boolean? = null,
        parkClosingTimeHHmm: String? = null,
    ): AttractionDetailBundle = coroutineScope {
        val todayDate = formatParkLocalDate(park.timeZone)
        val nowLocalTime = formatParkLocalTime(park.timeZone)

        val specsDeferred = async { fetchParkSpecs(park.id, forceRefresh) }
        val statsDeferred = async { fetchParkStats(park.id, forceRefresh) }
        val dailyDeferred = async { fetchParkDailyRides(park.id, todayDate, forceRefresh) }
        val trackerDeferred = async { fetchParkStatusTracker(park.id, forceRefresh) }
        val ratingsDeferred = async { fetchParkRatings(park.id, forceRefresh) }

        val specsDoc = specsDeferred.await()
        val statsMap = statsDeferred.await()
        val dailyDoc = dailyDeferred.await()
        val trackerDoc = trackerDeferred.await()
        val trackerMap = trackerDoc.rides
        val ratingsMap = ratingsDeferred.await()

        val candidates = buildRideMatchCandidates(ride.name, park)
        val matchedSpecs = resolveSpecsForRide(
            attractions = specsDoc?.attractions.orEmpty(),
            externalId = ride.externalId,
            candidates = candidates,
        )
        val extraAliases = buildRideAliasesWithSpecs(ride, park, matchedSpecs)

        val matchedStats = resolveStatsForRide(
            stats = statsMap,
            externalId = ride.externalId ?: matchedSpecs?.themeParksEntityId,
            preferredSlug = matchedSpecs?.parkFanSlug,
            candidates = extraAliases,
        )
        val matchedDaily = resolveDailyRideSamples(
            rides = dailyDoc?.rides.orEmpty(),
            externalId = ride.externalId ?: matchedSpecs?.themeParksEntityId,
            candidates = extraAliases,
        )
        val matchedTracker = resolveTrackerEntry(
            entries = trackerMap,
            externalId = ride.externalId ?: matchedSpecs?.themeParksEntityId,
            candidates = extraAliases,
        )
        val localSamples = LocalRideObservationStore.getObservationsForRide(
            context = context,
            park = park,
            todayDate = todayDate,
            externalId = ride.externalId ?: matchedSpecs?.themeParksEntityId,
            candidates = extraAliases,
        )
        val mergedSamples = mergeDailySamples(
            firestoreSamples = matchedDaily?.samples.orEmpty(),
            localSamples = localSamples,
            liveRide = ride,
            todayDate = todayDate,
            parkTimeZoneId = park.timeZone,
            nowLocalTime = nowLocalTime,
        )

        val availability = computeAvailabilitySummary(
            samples = mergedSamples,
            intervalMinutes = dailyDoc?.intervalMinutes ?: 30,
            liveRide = ride,
            trackerEntry = matchedTracker,
            todayDate = todayDate,
            parkTimeZoneId = park.timeZone,
            nowLocalTime = nowLocalTime,
            isParkOpen = isParkOpen,
            parkClosingTimeHHmm = parkClosingTimeHHmm,
        )

        val parkReportsDownInParkFan = statsMap.values.any { (it.reliability30d?.totalDownCount ?: 0) > 0 }
        val mergedReliability30d = computeMergedReliability30d(
            parkFanReliability = matchedStats?.reliability30d,
            trackerEntry = matchedTracker,
            todayAvailability = availability,
            todayDate = todayDate,
            parkReportsDownInParkFan = parkReportsDownInParkFan,
        )

        val longTermReliability = computeLongTermReliability(
            parkFanDowntime = matchedStats?.downtime,
            trackerEntry = matchedTracker,
            todayAvailability = availability,
            todayDate = todayDate,
        )

        val availablePastDates = resolveAvailablePastDates(
            trackerEntry = matchedTracker,
            parkAvailableDates = trackerDoc.availableDates,
            todayDate = todayDate,
        )

        val matchedRating = resolveRatingForRide(
            ratings = ratingsMap,
            candidates = extraAliases,
        )

        AttractionDetailBundle(
            specs = matchedSpecs,
            specsAttribution = specsDoc?.attribution,
            parkFanStats = matchedStats,
            availability = availability,
            trackerEntry = matchedTracker,
            mergedReliability30d = mergedReliability30d,
            longTermReliability = longTermReliability,
            availablePastDates = availablePastDates,
            googleRating = matchedRating,
            parkTodayDate = todayDate,
            isLoading = false,
        )
    }

    /**
     * Consulta síncrona en caché de una jornada cerrada ya descargada para evitar spinners innecesarios.
     */
    fun getCachedHistoricalRideDay(
        park: ThemePark,
        ride: Ride,
        dateIso: String,
        specs: AttractionSpecs? = null,
    ): RideAvailabilitySummary? {
        val docId = "${park.id}_$dateIso"
        val cached = historicalDailyCache[docId] ?: return null
        return computeHistoricalSummaryFromDoc(
            dailyDoc = cached.value,
            park = park,
            ride = ride,
            dateIso = dateIso,
            specs = specs,
        )
    }

    /**
     * Carga bajo demanda una jornada cerrada (`park_rides_daily_history/{parkId}_{YYYY-MM-DD}`).
     * Los días pasados son inmutables y se cachean en memoria toda la sesión para todas las atracciones del parque.
     */
    suspend fun loadHistoricalRideDay(
        park: ThemePark,
        ride: Ride,
        dateIso: String,
        specs: AttractionSpecs? = null,
    ): RideAvailabilitySummary {
        val docId = "${park.id}_$dateIso"
        val cached = historicalDailyCache[docId]
        val dailyDoc = if (cached != null) {
            cached.value
        } else {
            val fetched = try {
                val snap = firestoreProvider().collection(COLLECTION_RIDES_DAILY).document(docId).get().await()
                snap.data?.let { parseDailyHistoryDocument(it) }
            } catch (_: Exception) {
                null
            }
            if (fetched != null) {
                historicalDailyCache[docId] = CachedOptional(fetched)
            }
            fetched
        }
        return computeHistoricalSummaryFromDoc(
            dailyDoc = dailyDoc,
            park = park,
            ride = ride,
            dateIso = dateIso,
            specs = specs,
        )
    }

    private fun buildRideAliasesWithSpecs(
        ride: Ride,
        park: ThemePark,
        specs: AttractionSpecs?,
    ): List<String> {
        val candidates = buildRideMatchCandidates(ride.name, park)
        return buildList {
            addAll(candidates)
            specs?.canonicalKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            specs?.aliases?.map { normalizeRideKey(it) }?.filter { it.isNotBlank() }?.let { addAll(it) }
            specs?.name?.let { normalizeRideKey(it) }?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.distinct()
    }

    private fun computeHistoricalSummaryFromDoc(
        dailyDoc: ParsedParkDailyRidesHistory?,
        park: ThemePark,
        ride: Ride,
        dateIso: String,
        specs: AttractionSpecs?,
    ): RideAvailabilitySummary {
        if (dailyDoc == null) return RideAvailabilitySummary()
        val aliases = buildRideAliasesWithSpecs(ride, park, specs)
        val matched = resolveDailyRideSamples(
            rides = dailyDoc.rides,
            externalId = ride.externalId ?: specs?.themeParksEntityId,
            candidates = aliases,
        ) ?: return RideAvailabilitySummary(intervalMinutes = dailyDoc.intervalMinutes)
        return computeAvailabilitySummary(
            samples = matched.samples,
            intervalMinutes = dailyDoc.intervalMinutes,
            liveRide = null,
            trackerEntry = null,
            todayDate = dateIso,
            parkTimeZoneId = park.timeZone,
            nowLocalTime = null,
            isParkOpen = false,
            parkClosingTimeHHmm = null,
            isHistoricalDay = true,
        )
    }

    fun clearCacheForPark(parkId: String) {
        specsCache.remove(parkId)
        statsCache.remove(parkId)
        statusTrackerCache.remove(parkId)
        ratingsCache.remove(parkId)
        dailyHistoryCache.keys.filter { it.startsWith("${parkId}_") }.forEach { dailyHistoryCache.remove(it) }
        historicalDailyCache.keys.filter { it.startsWith("${parkId}_") }.forEach { historicalDailyCache.remove(it) }
    }

    private suspend fun fetchParkSpecs(parkId: String, forceRefresh: Boolean): ParkAttractionSpecsDocument? {
        if (!forceRefresh) {
            specsCache[parkId]?.let { return it }
        }
        return try {
            val snap = firestoreProvider().collection(COLLECTION_SPECS).document(parkId).get().await()
            val data = snap.data ?: return null
            val parsed = parseSpecsDocument(parkId, data)
            specsCache[parkId] = parsed
            parsed
        } catch (_: Exception) {
            specsCache[parkId]
        }
    }

    private suspend fun fetchParkStats(
        parkId: String,
        forceRefresh: Boolean,
    ): Map<String, ParkFanAttractionStats> {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            statsCache[parkId]?.takeIf { now - it.fetchedAtMs < STATS_CACHE_TTL_MS }?.let { return it.value }
        }
        return try {
            val snap = firestoreProvider().collection(COLLECTION_STATS).document(parkId).get().await()
            val data = snap.data ?: return emptyMap()
            val parsed = parseStatsDocument(data)
            statsCache[parkId] = TimedCache(parsed, now)
            parsed
        } catch (_: Exception) {
            statsCache[parkId]?.value.orEmpty()
        }
    }

    private suspend fun fetchParkDailyRides(
        parkId: String,
        todayDate: String,
        forceRefresh: Boolean,
    ): ParsedParkDailyRidesHistory? {
        val docId = "${parkId}_${todayDate}"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            dailyHistoryCache[docId]?.takeIf { now - it.fetchedAtMs < LIVE_HISTORY_CACHE_TTL_MS }?.let { return it.value }
        }
        return try {
            val snap = firestoreProvider().collection(COLLECTION_RIDES_DAILY).document(docId).get().await()
            val data = snap.data ?: return null
            val parsed = parseDailyHistoryDocument(data)
            dailyHistoryCache[docId] = TimedCache(parsed, now)
            parsed
        } catch (_: Exception) {
            dailyHistoryCache[docId]?.value
        }
    }

    private suspend fun fetchParkStatusTracker(
        parkId: String,
        forceRefresh: Boolean,
    ): ParsedParkStatusTracker {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            statusTrackerCache[parkId]?.takeIf { now - it.fetchedAtMs < LIVE_HISTORY_CACHE_TTL_MS }?.let { return it.value }
        }
        return try {
            val snap = firestoreProvider().collection(COLLECTION_STATUS_TRACKER).document(parkId).get().await()
            val data = snap.data ?: return ParsedParkStatusTracker()
            val parsed = ParsedParkStatusTracker(
                rides = parseStatusTrackerDocument(data),
                availableDates = parseStatusTrackerAvailableDates(data),
            )
            statusTrackerCache[parkId] = TimedCache(parsed, now)
            parsed
        } catch (_: Exception) {
            statusTrackerCache[parkId]?.value ?: ParsedParkStatusTracker()
        }
    }

    private suspend fun fetchParkRatings(
        parkId: String,
        forceRefresh: Boolean,
    ): Map<String, AttractionGoogleRating> {
        if (!forceRefresh) {
            ratingsCache[parkId]?.let { return it }
        }
        return try {
            val snap = firestoreProvider().collection(COLLECTION_RATINGS).document(parkId).get().await()
            val data = snap.data ?: return emptyMap()
            val parsed = parseRatingsDocument(data)
            ratingsCache[parkId] = parsed
            parsed
        } catch (_: Exception) {
            ratingsCache[parkId].orEmpty()
        }
    }
}

// =========================================================================
// Helpers puros de emparejamiento, Disponibilidad y parseo (100% testeables JVM)
// =========================================================================

data class ParsedRideDailyRecord(
    val canonicalKey: String,
    val name: String,
    val entityId: String?,
    val samples: List<RideDailySample>,
)

data class ParsedParkDailyRidesHistory(
    val intervalMinutes: Int,
    val rides: Map<String, ParsedRideDailyRecord>,
)

fun resolveSpecsForRide(
    attractions: Map<String, AttractionSpecs>,
    externalId: String?,
    candidates: List<String>,
): AttractionSpecs? {
    if (attractions.isEmpty()) return null
    if (!externalId.isNullOrBlank()) {
        attractions.values.firstOrNull {
            it.themeParksEntityId.equals(externalId, ignoreCase = true)
        }?.let { return it }
    }
    for (key in candidates) {
        attractions[key]?.let { return it }
    }
    for (key in candidates) {
        attractions.values.firstOrNull { spec ->
            normalizeRideKey(spec.name) == key ||
                spec.aliases.any { normalizeRideKey(it) == key }
        }?.let { return it }
    }
    // Coincidencia parcial segura solo con nombres suficientemente descriptivos
    for (key in candidates.filter { it.length >= 5 }) {
        attractions.values.firstOrNull { spec ->
            val specKey = normalizeRideKey(spec.name)
            specKey.length >= 5 && (specKey.contains(key) || key.contains(specKey))
        }?.let { return it }
    }
    return null
}

fun resolveStatsForRide(
    stats: Map<String, ParkFanAttractionStats>,
    externalId: String?,
    preferredSlug: String?,
    candidates: List<String>,
): ParkFanAttractionStats? {
    if (stats.isEmpty()) return null
    if (!externalId.isNullOrBlank()) {
        stats.values.firstOrNull { it.entityId.equals(externalId, ignoreCase = true) }?.let { return it }
    }
    if (!preferredSlug.isNullOrBlank()) {
        stats.values.firstOrNull { it.slug.equals(preferredSlug, ignoreCase = true) }?.let { return it }
    }
    for (key in candidates) {
        stats[key]?.let { return it }
    }
    for (key in candidates) {
        stats.values.firstOrNull { entry ->
            normalizeRideKey(entry.name) == key || normalizeRideKey(entry.slug) == key
        }?.let { return it }
    }
    return null
}

fun resolveDailyRideSamples(
    rides: Map<String, ParsedRideDailyRecord>,
    externalId: String?,
    candidates: List<String>,
): ParsedRideDailyRecord? {
    if (rides.isEmpty()) return null
    if (!externalId.isNullOrBlank()) {
        rides.values.firstOrNull { it.entityId.equals(externalId, ignoreCase = true) }?.let { return it }
    }
    for (key in candidates) {
        rides[key]?.let { return it }
    }
    for (key in candidates) {
        rides.values.firstOrNull { normalizeRideKey(it.name) == key }?.let { return it }
    }
    return null
}

fun resolveTrackerEntry(
    entries: Map<String, RideStatusTrackerEntry>,
    externalId: String?,
    candidates: List<String>,
): RideStatusTrackerEntry? {
    if (entries.isEmpty()) return null
    if (!externalId.isNullOrBlank()) {
        entries.values.firstOrNull { it.entityId.equals(externalId, ignoreCase = true) }?.let { return it }
    }
    for (key in candidates) {
        entries[key]?.let { return it }
    }
    for (key in candidates) {
        entries.values.firstOrNull { normalizeRideKey(it.name) == key }?.let { return it }
    }
    return null
}

fun resolveRatingForRide(
    ratings: Map<String, AttractionGoogleRating>,
    candidates: List<String>,
): AttractionGoogleRating? {
    if (ratings.isEmpty()) return null
    for (key in candidates) {
        ratings[key]?.let { return it }
    }
    for (key in candidates) {
        ratings.values.firstOrNull { entry ->
            normalizeRideKey(entry.name) == key ||
                entry.googlePlaceName?.let { normalizeRideKey(it) == key } == true
        }?.let { return it }
    }
    for (key in candidates.filter { it.length >= 5 }) {
        ratings.values.firstOrNull { entry ->
            val nameKey = normalizeRideKey(entry.name)
            val placeKey = entry.googlePlaceName?.let { normalizeRideKey(it) }.orEmpty()
            (nameKey.length >= 5 && (nameKey.contains(key) || key.contains(nameKey))) ||
                (placeKey.length >= 5 && (placeKey.contains(key) || key.contains(placeKey)))
        }?.let { return it }
    }
    return null
}

private const val ONGOING_TEMP_CLOSURE_MAX_MINUTES = 90
private const val PARK_CLOSING_GUARD_MINUTES = 30

/**
 * Extrae la hora de cierre más tardía de hoy (`HH:mm` local del parque) a partir de `parkSchedule`.
 */
fun extractTodayClosingTimeHHmm(
    schedule: List<ParkScheduleDay>,
    todayDate: String,
    parkTimeZoneId: String,
): String? {
    if (schedule.isEmpty() || todayDate.isBlank()) return null
    val todayEntries = schedule.filter { it.date.startsWith(todayDate) && !it.type.equals("CLOSED", ignoreCase = true) }
    if (todayEntries.isEmpty()) return null

    fun parseCloseToHHmm(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        parseIsoToLocalDateTime(trimmed, parkTimeZoneId)?.second?.let { return it }
        if (trimmed.length >= 5 && trimmed[2] == ':') {
            val hhmm = trimmed.substring(0, 5)
            if (parseHHmmToMinutes(hhmm) != null) return hhmm
        }
        return null
    }

    val candidates = todayEntries.flatMap { day ->
        listOfNotNull(
            parseCloseToHHmm(day.closingTime),
            parseCloseToHHmm(day.extendedClosingTime),
            parseCloseToHHmm(day.specialClosingTime),
        )
    }
    if (candidates.isEmpty()) return null

    // Si algún horario pasa de medianoche (00:00..05:59), cuenta como posterior a 23:59
    return candidates.maxByOrNull { hhmm ->
        val m = parseHHmmToMinutes(hhmm) ?: 0
        if (m < 360) m + 1440 else m
    }
}

/**
 * Fusiona las 3 fuentes intradía en una sola serie cronológica coherente:
 * 1) Muestras oficiales de Firestore (`park_rides_daily_history`).
 * 2) Observaciones locales registradas hoy por la app (`LocalRideObservationStore`).
 * 3) Estado instantáneo en vivo (`liveRide`), usando `liveRide.lastUpdated` si aporta el minuto exacto de transición.
 */
fun mergeDailySamples(
    firestoreSamples: List<RideDailySample>,
    localSamples: List<RideDailySample>,
    liveRide: Ride? = null,
    todayDate: String = "",
    parkTimeZoneId: String = "Europe/Madrid",
    nowLocalTime: String? = null,
): List<RideDailySample> {
    val liveIsExplicitlyInactive = liveRide?.status == RideStatus.NOT_OPERATING ||
        liveRide?.status == RideStatus.CLOSED_TODAY ||
        liveRide?.status == RideStatus.REFURBISHMENT
    val hasAnyOperatingSample = firestoreSamples.any { it.status == RideSampleStatus.OPERATING } ||
        localSamples.any { it.status == RideSampleStatus.OPERATING }
    val sanitizedLocalSamples = if (liveIsExplicitlyInactive && !hasAnyOperatingSample) {
        localSamples.filterNot { it.status == RideSampleStatus.DOWN }
    } else {
        localSamples
    }

    val combined = buildList {
        firestoreSamples.forEach { add(it.copy(isLocalOrLive = false)) }
        sanitizedLocalSamples.forEach { add(it.copy(isLocalOrLive = true)) }
    }.mapNotNull { s ->
        val m = parseHHmmToMinutes(s.time) ?: return@mapNotNull null
        m to s
    }.sortedWith(compareBy<Pair<Int, RideDailySample>> { it.first }.thenBy { if (it.second.isLocalOrLive) 1 else 0 })

    // Deduplicación inteligente: colapsa puntos del mismo estado a <=2 min, pero conserva siempre cambios de estado
    val deduped = mutableListOf<Pair<Int, RideDailySample>>()
    for ((minute, sample) in combined) {
        val prev = deduped.lastOrNull()
        if (prev != null && prev.second.status == sample.status && abs(minute - prev.first) <= 2) {
            val preferred = when {
                prev.second.waitTime == null && sample.waitTime != null -> minute to sample
                prev.second.isLocalOrLive && !sample.isLocalOrLive -> prev // conserva precisión local si coinciden
                else -> prev
            }
            deduped[deduped.lastIndex] = preferred
        } else {
            deduped.add(minute to sample)
        }
    }

    // Inyectar muestra sintética en vivo (`liveRide`) si aporta transición o dato más reciente
    val liveStatus = liveRide?.let { LocalRideObservationStore.mapRideStatusToSampleStatus(it.status) }
    val nowMin = nowLocalTime?.let { parseHHmmToMinutes(it) }
    if (liveRide != null && liveStatus != null && nowLocalTime != null && nowMin != null) {
        val liveWait = if (liveStatus == RideSampleStatus.OPERATING && liveRide.waitTime >= 0) liveRide.waitTime else null
        val updatedLocal = parseIsoToLocalDateTime(liveRide.lastUpdated, parkTimeZoneId)
            ?.takeIf { todayDate.isBlank() || it.first == todayDate }
            ?.second
        val updatedMin = updatedLocal?.let { parseHHmmToMinutes(it) }

        val last = deduped.lastOrNull()
        if (last == null) {
            if (liveStatus == RideSampleStatus.OPERATING || liveStatus == RideSampleStatus.DOWN) {
                val pointTime = if (updatedLocal != null && updatedMin != null && updatedMin <= nowMin) {
                    updatedLocal
                } else {
                    nowLocalTime
                }
                val pointMin = parseHHmmToMinutes(pointTime) ?: nowMin
                deduped.add(pointMin to RideDailySample(pointTime, liveWait, liveStatus, isLocalOrLive = true))
            }
        } else {
            val (lastMin, lastSample) = last
            if (lastSample.status != liveStatus) {
                // Cambio real de estado respecto a la última muestra registrada
                val transitionMin = if (updatedMin != null && updatedMin in (lastMin + 1)..nowMin) updatedMin else nowMin
                val transitionTime = if (updatedLocal != null && transitionMin == updatedMin) updatedLocal else nowLocalTime

                if (transitionMin > lastMin) {
                    deduped.add(transitionMin to RideDailySample(transitionTime, liveWait, liveStatus, isLocalOrLive = true))
                } else if (transitionMin == lastMin) {
                    deduped[deduped.lastIndex] = transitionMin to RideDailySample(transitionTime, liveWait, liveStatus, isLocalOrLive = true)
                }

                // Si reabrió hace >=3 min y sigue operativa, añadimos también el punto actual para llegar hasta "ahora"
                if (liveStatus == RideSampleStatus.OPERATING && nowMin - transitionMin >= 3) {
                    deduped.add(nowMin to RideDailySample(nowLocalTime, liveWait, liveStatus, isLocalOrLive = true))
                }
            } else if (liveStatus == RideSampleStatus.OPERATING && nowMin > lastMin) {
                // Sigue operativa: proyectar la curva hasta el tiempo en vivo actual
                deduped.add(nowMin to RideDailySample(nowLocalTime, liveWait, liveStatus, isLocalOrLive = true))
            }
        }
    }

    return deduped.map { it.second }
}

/**
 * Calcula el resumen de evolución diaria y disponibilidad con reglas anti-falsos positivos y cálculo temporal real:
 * 1. `DOWN` explícito -> incidencia confirmada (`CONFIRMED_DOWN`), en curso o finalizada.
 * 2. Regla del sándwich `O -> C -> O` -> cierre temporal confirmado (`TEMP_CLOSURE`).
 * 3. `O -> C` en curso a mitad del día (parque abierto, >60 min para cierre oficial y <=90 min cerrada) ->
 *    cierre temporal en curso (`TEMP_CLOSURE`, `isOngoing = true`).
 * 4. `REFURBISHMENT` -> mantenimiento programado (nunca cuenta como parada/incidencia diaria).
 */
fun computeAvailabilitySummary(
    samples: List<RideDailySample>,
    intervalMinutes: Int = 30,
    liveRide: Ride? = null,
    trackerEntry: RideStatusTrackerEntry? = null,
    todayDate: String = "",
    parkTimeZoneId: String = "Europe/Madrid",
    nowLocalTime: String? = null,
    isParkOpen: Boolean? = null,
    parkClosingTimeHHmm: String? = null,
    isHistoricalDay: Boolean = false,
): RideAvailabilitySummary {
    val safeInterval = intervalMinutes.coerceAtLeast(1)
    val sorted = samples.sortedBy { parseHHmmToMinutes(it.time) ?: Int.MAX_VALUE }
    val nowMin = if (isHistoricalDay) null else nowLocalTime?.let { parseHHmmToMinutes(it) }

    val operatingWithWait = sorted.filter {
        it.status == RideSampleStatus.OPERATING && it.waitTime != null && it.waitTime >= 0
    }
    val waitValues = operatingWithWait.mapNotNull { it.waitTime }
    val minSample = operatingWithWait.minByOrNull { it.waitTime ?: Int.MAX_VALUE }
    val minWait = minSample?.waitTime
    val minWaitTime = minSample?.time
    val avgWait = if (waitValues.isNotEmpty()) kotlin.math.round(waitValues.average()).toInt() else null
    val peakSample = operatingWithWait.maxByOrNull { it.waitTime ?: -1 }
    val maxWait = peakSample?.waitTime
    val maxWaitTime = peakSample?.time

    val firstOperatingIdx = sorted.indexOfFirst { it.status == RideSampleStatus.OPERATING }
    val lastOperatingIdx = sorted.indexOfLast { it.status == RideSampleStatus.OPERATING }
    val lastDownIdx = sorted.indexOfLast { it.status == RideSampleStatus.DOWN }

    // Si la atracción no ha operado en todo el día y su estado es inactivo (NOT_OPERATING / CLOSED_TODAY /
    // REFURBISHMENT), lleva varios días en D sin haber operado nunca, o es un día pasado cerrado sin
    // muestras operativas, no interpretar las muestras `D` como averías técnicas ni disponibilidad 0%.
    val liveIsInactiveState = liveRide?.status == RideStatus.NOT_OPERATING ||
        liveRide?.status == RideStatus.CLOSED_TODAY ||
        liveRide?.status == RideStatus.REFURBISHMENT
    val isMultiDayUnobservedDown = trackerEntry != null &&
        !trackerEntry.observedTransition &&
        trackerEntry.lastOperatingDate == null &&
        !trackerEntry.statusSinceDate.isNullOrBlank() &&
        todayDate.isNotBlank() &&
        trackerEntry.statusSinceDate < todayDate
    val suppressDownIntervals = firstOperatingIdx < 0 && (
        isHistoricalDay ||
            liveIsInactiveState ||
            isMultiDayUnobservedDown ||
            (liveRide != null && liveRide.status != RideStatus.DOWN)
        )

    val intervals = mutableListOf<RideAvailabilityInterval>()
    var confirmedDownMinutes = 0
    var tempClosureMinutes = 0
    var ongoingTempClosureEndIdx = -1

    fun computeIntervalDuration(startIdx: Int, endIdx: Int, nextIdx: Int?, isOngoing: Boolean): Pair<Int, Boolean> {
        val startSample = sorted[startIdx]
        val startMin = parseHHmmToMinutes(startSample.time)
        val hasExactEdge = startSample.isLocalOrLive ||
            (nextIdx != null && sorted[nextIdx].isLocalOrLive) ||
            isOngoing

        if (nextIdx != null && startMin != null) {
            val nextMin = parseHHmmToMinutes(sorted[nextIdx].time)
            if (nextMin != null && nextMin > startMin) {
                val span = nextMin - startMin
                // Si ambos extremos son muestras de servidor uniformes, conservar exactitud ~intervalo
                val approx = !startSample.isLocalOrLive && !sorted[nextIdx].isLocalOrLive && safeInterval >= 15
                return span.coerceAtLeast(1) to approx
            }
        }
        if (isOngoing && startMin != null && nowMin != null && nowMin > startMin) {
            return (nowMin - startMin).coerceAtLeast(1) to (!startSample.isLocalOrLive && safeInterval >= 15)
        }
        val countBased = (endIdx - startIdx + 1) * safeInterval
        return countBased to (!hasExactEdge || safeInterval >= 15)
    }

    fun isWithinMidDayClosureWindow(startMin: Int?): Boolean {
        if (isParkOpen != true) return false
        if (startMin == null || nowMin == null || nowMin < startMin) return false
        val elapsed = nowMin - startMin
        if (elapsed > ONGOING_TEMP_CLOSURE_MAX_MINUTES) return false

        val closeMinRaw = parkClosingTimeHHmm?.let { parseHHmmToMinutes(it) }
        if (closeMinRaw != null) {
            val effectiveCloseMin = if (closeMinRaw < 360 && nowMin >= 360) closeMinRaw + 1440 else closeMinRaw
            val minutesUntilClose = effectiveCloseMin - nowMin
            if (minutesUntilClose <= PARK_CLOSING_GUARD_MINUTES) return false
        }
        return true
    }

    var idx = 0
    while (idx < sorted.size) {
        val st = sorted[idx].status
        if (st == RideSampleStatus.DOWN && !suppressDownIntervals) {
            val startIdx = idx
            while (idx < sorted.size && sorted[idx].status == RideSampleStatus.DOWN) idx++
            val endIdx = idx - 1
            val isOngoing = !isHistoricalDay &&
                endIdx == sorted.lastIndex &&
                (liveRide == null || liveRide.status == RideStatus.DOWN)
            val nextIdx = if (idx < sorted.size) idx else null
            val (minutes, isApprox) = computeIntervalDuration(startIdx, endIdx, nextIdx, isOngoing)
            val endTime = when {
                nextIdx != null -> sorted[nextIdx].time
                isOngoing && nowLocalTime != null -> nowLocalTime
                else -> sorted[endIdx].time
            }
            confirmedDownMinutes += minutes
            intervals.add(
                RideAvailabilityInterval(
                    startTime = sorted[startIdx].time,
                    endTime = endTime,
                    estimatedMinutes = minutes,
                    type = RideAvailabilityIssueType.CONFIRMED_DOWN,
                    isOngoing = isOngoing,
                    isDurationApproximate = isApprox,
                )
            )
        } else if (st == RideSampleStatus.CLOSED && firstOperatingIdx >= 0) {
            val startIdx = idx
            while (idx < sorted.size && sorted[idx].status == RideSampleStatus.CLOSED) idx++
            val endIdx = idx - 1
            val isSandwich = lastOperatingIdx > firstOperatingIdx && startIdx > firstOperatingIdx && endIdx < lastOperatingIdx
            val startMin = parseHHmmToMinutes(sorted[startIdx].time)
            val isOngoingMidDayClosure = !isHistoricalDay &&
                !isSandwich &&
                startIdx > firstOperatingIdx &&
                endIdx == sorted.lastIndex &&
                (liveRide?.status == RideStatus.CLOSED || liveRide?.status == RideStatus.CLOSED_TODAY) &&
                isWithinMidDayClosureWindow(startMin)

            if (isSandwich) {
                val nextIdx = idx
                val (minutes, isApprox) = computeIntervalDuration(startIdx, endIdx, nextIdx, isOngoing = false)
                tempClosureMinutes += minutes
                intervals.add(
                    RideAvailabilityInterval(
                        startTime = sorted[startIdx].time,
                        endTime = sorted[nextIdx].time,
                        estimatedMinutes = minutes,
                        type = RideAvailabilityIssueType.TEMP_CLOSURE,
                        isOngoing = false,
                        isDurationApproximate = isApprox,
                    )
                )
            } else if (isOngoingMidDayClosure) {
                val (minutes, isApprox) = computeIntervalDuration(startIdx, endIdx, nextIdx = null, isOngoing = true)
                tempClosureMinutes += minutes
                ongoingTempClosureEndIdx = endIdx
                intervals.add(
                    RideAvailabilityInterval(
                        startTime = sorted[startIdx].time,
                        endTime = nowLocalTime ?: sorted[endIdx].time,
                        estimatedMinutes = minutes,
                        type = RideAvailabilityIssueType.TEMP_CLOSURE,
                        isOngoing = true,
                        isDurationApproximate = isApprox,
                    )
                )
            }
        } else {
            idx++
        }
    }

    val operatingCount = sorted.count { it.status == RideSampleStatus.OPERATING }
    val effectiveLastDownIdx = if (suppressDownIntervals) -1 else lastDownIdx
    val windowStart = when {
        firstOperatingIdx >= 0 -> firstOperatingIdx
        !suppressDownIntervals -> sorted.indexOfFirst { it.status == RideSampleStatus.DOWN }
        else -> -1
    }
    val windowEnd = maxOf(lastOperatingIdx, effectiveLastDownIdx, ongoingTempClosureEndIdx)
    val activeWindowCount = if (windowStart >= 0 && windowEnd >= windowStart) {
        sorted.subList(windowStart, windowEnd + 1).count { it.status != RideSampleStatus.REFURBISHMENT }
    } else {
        0
    }

    // Disponibilidad ponderada por tiempo real entre muestras (evita distorsiones al mezclar 30m + 5m + vivo)
    val weightedWindow = computeTimeWeightedAvailabilityWindow(
        sorted = sorted,
        windowStart = windowStart,
        windowEnd = windowEnd,
        safeInterval = safeInterval,
        nowMin = nowMin,
        hasOngoingTail = intervals.any { it.isOngoing },
    )

    val trend = if (isHistoricalDay) null else computeWaitTrend(operatingWithWait, liveRide, nowLocalTime)

    val currentStopNotice = if (isHistoricalDay) {
        null
    } else {
        resolveCurrentStopNotice(
            sorted = sorted,
            firstOperatingIdx = firstOperatingIdx,
            lastOperatingIdx = lastOperatingIdx,
            intervalMinutes = safeInterval,
            liveRide = liveRide,
            trackerEntry = trackerEntry,
            todayDate = todayDate,
            parkTimeZoneId = parkTimeZoneId,
            nowLocalTime = nowLocalTime,
        )
    }

    return RideAvailabilitySummary(
        samples = sorted,
        intervalMinutes = safeInterval,
        minWaitToday = minWait,
        minWaitTimeToday = minWaitTime,
        avgWaitToday = avgWait,
        maxWaitToday = maxWait,
        maxWaitTimeToday = maxWaitTime,
        operatingSamplesCount = operatingCount,
        activeWindowSamplesCount = activeWindowCount,
        operatingMinutesToday = weightedWindow?.operatingMinutes ?: 0,
        unavailableMinutesToday = weightedWindow?.unavailableMinutes ?: 0,
        availabilityPercentage = weightedWindow?.availabilityPct,
        confirmedDownMinutes = confirmedDownMinutes,
        tempClosureMinutes = tempClosureMinutes,
        interruptionCount = intervals.size,
        intervals = intervals,
        trend = trend,
        currentStopNotice = currentStopNotice,
    )
}

private data class TimeWeightedAvailabilityWindow(
    val operatingMinutes: Int,
    val unavailableMinutes: Int,
    val availabilityPct: Int,
)

private fun computeTimeWeightedAvailabilityWindow(
    sorted: List<RideDailySample>,
    windowStart: Int,
    windowEnd: Int,
    safeInterval: Int,
    nowMin: Int?,
    hasOngoingTail: Boolean,
): TimeWeightedAvailabilityWindow? {
    if (windowStart < 0 || windowEnd < windowStart || windowEnd >= sorted.size) return null

    val maxSegmentMinutes = maxOf(safeInterval, 30)
    var operatingMinutes = 0
    var totalActiveMinutes = 0

    for (i in windowStart..windowEnd) {
        val sample = sorted[i]
        if (sample.status == RideSampleStatus.REFURBISHMENT) continue

        val startM = parseHHmmToMinutes(sample.time)
        val duration = when {
            i < windowEnd -> {
                val nextM = parseHHmmToMinutes(sorted[i + 1].time)
                if (startM != null && nextM != null && nextM > startM) {
                    (nextM - startM).coerceAtMost(maxSegmentMinutes)
                } else {
                    safeInterval
                }
            }
            hasOngoingTail && startM != null -> {
                val elapsed = if (nowMin != null && nowMin > startM) nowMin - startM else 1
                elapsed.coerceAtLeast(1).coerceAtMost(ONGOING_TEMP_CLOSURE_MAX_MINUTES)
            }
            // Última muestra operativa: si es sintética en vivo sin tramo posterior, ya quedó cubierta por el tramo anterior
            sample.isLocalOrLive && i > windowStart -> 0
            else -> safeInterval
        }

        if (duration > 0) {
            totalActiveMinutes += duration
            if (sample.status == RideSampleStatus.OPERATING) {
                operatingMinutes += duration
            }
        }
    }

    if (totalActiveMinutes <= 0) return null
    val unavailableMinutes = (totalActiveMinutes - operatingMinutes).coerceAtLeast(0)
    val pct = ((operatingMinutes * 100.0) / totalActiveMinutes).toInt().coerceIn(0, 100)
    return TimeWeightedAvailabilityWindow(
        operatingMinutes = operatingMinutes,
        unavailableMinutes = unavailableMinutes,
        availabilityPct = pct,
    )
}

/**
 * Fusiona la fiabilidad histórica de `park.fan` con nuestro acumulado propio de 30 días (`h30` del tracker)
 * y el resumen en vivo de hoy (incluyendo cierres temporales `O -> C -> O` de parques como Parque Warner
 * que `park.fan` reporta como 0).
 */
fun computeMergedReliability30d(
    parkFanReliability: Reliability30dSummary?,
    trackerEntry: RideStatusTrackerEntry?,
    todayAvailability: RideAvailabilitySummary,
    todayDate: String,
    parkReportsDownInParkFan: Boolean = true,
): Reliability30dSummary? {
    val rolling = LinkedHashMap<String, DailyReliabilityEntry>()
    val todayEpochDay = parseIsoDateToEpochDay(todayDate)

    trackerEntry?.recent30d?.forEach { (dKey, entry) ->
        val dEpoch = parseIsoDateToEpochDay(dKey)
        val isWithin30d = if (todayEpochDay != null && dEpoch != null) {
            val diff = todayEpochDay - dEpoch
            diff in 0L..30L
        } else {
            true
        }
        if (isWithin30d && entry.operatingMinutes > 0) {
            rolling[dKey] = entry
        }
    }

    val hasLiveActivityToday = todayDate.isNotBlank() && todayAvailability.operatingMinutesToday > 0
    val liveTodayStops = if (hasLiveActivityToday) todayAvailability.interruptionCount else 0

    if (hasLiveActivityToday) {
        val existingToday = rolling[todayDate]
        rolling[todayDate] = DailyReliabilityEntry(
            stops = maxOf(existingToday?.stops ?: 0, liveTodayStops),
            operatingMinutes = maxOf(existingToday?.operatingMinutes ?: 0, todayAvailability.operatingMinutesToday),
            downMinutes = maxOf(existingToday?.downMinutes ?: 0, todayAvailability.unavailableMinutesToday),
        )
    }

    val ownDays = rolling.size
    val hasParkFanDataForRide = parkReportsDownInParkFan && (parkFanReliability?.hasMeaningfulData() == true)
    if (ownDays == 0) {
        if (!hasParkFanDataForRide) return null
        return parkFanReliability?.takeIf { it.hasMeaningfulData() }
    }

    val ownStops = rolling.values.sumOf { it.stops }
    val ownOpMin = rolling.values.sumOf { it.operatingMinutes }
    val ownDownMin = rolling.values.sumOf { it.downMinutes }
    val rawOwnAvailPct = if (ownOpMin + ownDownMin > 0) {
        ((ownOpMin * 100.0) / (ownOpMin + ownDownMin)).toInt().coerceIn(0, 100)
    } else {
        null
    }

    // Duración media por parada calculada exclusivamente sobre nuestras propias paradas medidas (`ownDownMin / ownStops`).
    // Evitamos distorsión cuando el único registro existente es una parada que acaba de empezar y sigue en curso.
    val pastStops = rolling.filterKeys { it != todayDate }.values.sumOf { it.stops }
    val todayHasCompletedInterval = todayAvailability.intervals.any { !it.isOngoing }
    val isSingleOngoingOnlyStop = pastStops == 0 &&
        ownStops == 1 &&
        !todayHasCompletedInterval &&
        todayAvailability.intervals.any { it.isOngoing }
    val avgDownDurationMinutes = if (ownStops > 0 && ownDownMin > 0 && !isSingleOngoingOnlyStop) {
        (ownDownMin.toDouble() / ownStops.toDouble()).roundToInt().coerceAtLeast(1)
    } else {
        null
    }

    // Si park.fan no reporta DOWN en este parque (o no tiene historial para esta atracción),
    // usamos exclusivamente nuestra ventana propia real (ocultando en día 1 para no duplicar hoy
    // ni fingir "Últimos 30 días", y mostrando "Últimos N días" reales del día 2 al 30).
    if (!hasParkFanDataForRide) {
        if (ownDays < 2) return null
        val availPct = when {
            rawOwnAvailPct == null -> null
            ownStops > 0 && ownDownMin <= 0 -> null
            ownStops > 0 -> rawOwnAvailPct.coerceAtMost(99)
            else -> rawOwnAvailPct
        }
        return Reliability30dSummary(
            daysTracked = ownDays,
            operatingDays = ownDays,
            totalDownCount = ownStops,
            availabilityPercentage = availPct,
            avgDownDurationMinutes = avgDownDurationMinutes,
            isLiveMerged = true,
            windowDays = ownDays.coerceAtMost(30),
        ).takeIf { it.hasMeaningfulData() }
    }

    val pfDown = parkFanReliability?.totalDownCount ?: 0
    // park.fan solo cubre días cerrados anteriores (nunca incluye hoy), así que durante los primeros
    // 28 días propios sumamos hoy al dato de park.fan sin duplicar días pasados.
    val mergedStops = if (ownDays >= 28) {
        maxOf(ownStops, pfDown)
    } else {
        maxOf(ownStops, pfDown + liveTodayStops)
    }

    // Solo mostrar el % de disponibilidad 30d cuando nuestra base propia es coherente con `mergedStops`:
    // - Evita contradicciones tipo "33 paradas · 100% disponibilidad" cuando park.fan aporta 33 paradas
    //   de 30 días pero Queue Hub aún solo ha monitorizado 1 día con 0 paradas.
    // - Si hay paradas registradas (`mergedStops > 0`), nunca mostrar 100% (tope 99% si hubo downMin > 0).
    val coherentAvailPct = when {
        rawOwnAvailPct == null -> null
        mergedStops > 0 && ownDownMin <= 0 -> null
        mergedStops > 0 && (ownStops >= mergedStops || ownDays >= 7) -> rawOwnAvailPct.coerceAtMost(99)
        mergedStops == 0 && ownDays >= 3 -> rawOwnAvailPct
        else -> null
    }

    val mergedDaysTracked = maxOf(ownDays, parkFanReliability?.daysTracked ?: 0)
    val mergedOperatingDays = maxOf(ownDays, parkFanReliability?.operatingDays ?: 0)

    return Reliability30dSummary(
        daysTracked = mergedDaysTracked,
        operatingDays = mergedOperatingDays,
        totalDownCount = mergedStops,
        availabilityPercentage = coherentAvailPct,
        avgDownDurationMinutes = avgDownDurationMinutes,
        isLiveMerged = true,
        windowDays = 30,
    ).takeIf { it.hasMeaningfulData() }
}

private const val LONG_TERM_MIN_OWN_SPAN_DAYS = 45
private const val LONG_TERM_MIN_OWN_OPERATING_DAYS = 15
private const val LONG_TERM_TAKEOVER_SPAN_DAYS = 90
private const val LONG_TERM_TAKEOVER_OPERATING_DAYS = 30

/**
 * Calcula la fiabilidad a largo plazo con enfoque híbrido:
 * 1. Mientras nuestra BD propia (`hm` + días no consolidados de `h30` + hoy) no supere los 90 días
 *    (>90 días de recorrido y >=30 días operativos), usa `park.fan` (`downtime` 90d) cuando exista.
 * 2. Al superar los 90 días propios, usa exclusivamente nuestra BD propia (hasta 12 meses móviles).
 * 3. En parques sin `downtime` en `park.fan`, permanece oculto hasta tener >=45 días de recorrido y
 *    >=15 días operativos propios, mostrando dinámicamente "Últimos 2..12 meses".
 */
fun computeLongTermReliability(
    parkFanDowntime: ParkFanDowntimeSummary?,
    trackerEntry: RideStatusTrackerEntry?,
    todayAvailability: RideAvailabilitySummary,
    todayDate: String,
): LongTermReliabilitySummary? {
    val todayEpochDay = parseIsoDateToEpochDay(todayDate)
    val todayYmIdx = parseYearMonthIndex(todayDate.take(7))

    var ownOpDays = 0
    var ownStops = 0
    var ownOpMin = 0
    var ownDownMin = 0
    var earliestYm: String? = null
    var earliestEpochDay: Long? = null

    if (trackerEntry != null && todayYmIdx != null) {
        for ((ym, entry) in trackerEntry.monthly12m) {
            val ymIdx = parseYearMonthIndex(ym) ?: continue
            val diff = todayYmIdx - ymIdx
            if (diff < 0 || diff > 11) continue
            if (entry.operatingDays <= 0 || entry.operatingMinutes <= 0) continue
            ownOpDays += entry.operatingDays
            ownStops += entry.stops.coerceAtLeast(0)
            ownOpMin += entry.operatingMinutes
            ownDownMin += entry.downMinutes.coerceAtLeast(0)
            if (earliestYm == null || ym < earliestYm) {
                earliestYm = ym
            }
        }
    }

    val cutoff = trackerEntry?.monthlyCutoffDate?.takeIf { it.length >= 10 }?.substring(0, 10)
    if (trackerEntry != null) {
        for ((dKey, entry) in trackerEntry.recent30d) {
            if (dKey.length < 10) continue
            val dateOnly = dKey.substring(0, 10)
            if (dateOnly >= todayDate) continue
            if (cutoff != null && dateOnly <= cutoff) continue
            if (entry.operatingMinutes <= 0) continue
            val dEpoch = parseIsoDateToEpochDay(dateOnly)
            if (todayEpochDay != null && dEpoch != null) {
                val age = todayEpochDay - dEpoch
                if (age < 0L || age > 365L) continue
                if (earliestEpochDay == null || dEpoch < earliestEpochDay) {
                    earliestEpochDay = dEpoch
                }
            }
            ownOpDays += 1
            ownStops += entry.stops.coerceAtLeast(0)
            ownOpMin += entry.operatingMinutes
            ownDownMin += entry.downMinutes.coerceAtLeast(0)
        }
    }

    if (cutoff == null || todayDate > cutoff) {
        val liveOpMin = todayAvailability.operatingMinutesToday
        val fallbackToday = trackerEntry?.recent30d?.get(todayDate)
        val todayDownMin = maxOf(todayAvailability.unavailableMinutesToday, todayAvailability.totalUnavailableMinutes)
        if (liveOpMin > 0) {
            ownOpDays += 1
            ownStops += maxOf(fallbackToday?.stops ?: 0, todayAvailability.interruptionCount.coerceAtLeast(0))
            ownOpMin += maxOf(fallbackToday?.operatingMinutes ?: 0, liveOpMin)
            ownDownMin += maxOf(fallbackToday?.downMinutes ?: 0, todayDownMin.coerceAtLeast(0))
            if (todayEpochDay != null && (earliestEpochDay == null || todayEpochDay < earliestEpochDay)) {
                earliestEpochDay = todayEpochDay
            }
        } else if (fallbackToday != null && fallbackToday.operatingMinutes > 0) {
            ownOpDays += 1
            ownStops += fallbackToday.stops.coerceAtLeast(0)
            ownOpMin += fallbackToday.operatingMinutes
            ownDownMin += fallbackToday.downMinutes.coerceAtLeast(0)
            if (todayEpochDay != null && (earliestEpochDay == null || todayEpochDay < earliestEpochDay)) {
                earliestEpochDay = todayEpochDay
            }
        }
    }

    if (earliestYm != null) {
        val monthFloorEpoch = parseIsoDateToEpochDay("$earliestYm-01")
        val rawStartEpoch = trackerEntry?.monthlyStartDate
            ?.takeIf { it.length >= 10 }
            ?.let { parseIsoDateToEpochDay(it.substring(0, 10)) }
        val boundedStartEpoch = when {
            rawStartEpoch != null && monthFloorEpoch != null -> maxOf(rawStartEpoch, monthFloorEpoch)
            rawStartEpoch != null -> rawStartEpoch
            else -> monthFloorEpoch
        }
        if (boundedStartEpoch != null && (earliestEpochDay == null || boundedStartEpoch < earliestEpochDay)) {
            earliestEpochDay = boundedStartEpoch
        }
    }

    val calendarSpanDays = if (todayEpochDay != null && earliestEpochDay != null && todayEpochDay >= earliestEpochDay) {
        (todayEpochDay - earliestEpochDay + 1L).toInt().coerceIn(1, 366)
    } else {
        0
    }

    val ownSummary = if (
        ownOpDays >= LONG_TERM_MIN_OWN_OPERATING_DAYS &&
        ownOpMin > 0 &&
        calendarSpanDays >= LONG_TERM_MIN_OWN_SPAN_DAYS
    ) {
        val totalMin = ownOpMin + ownDownMin
        val rawAvailPct = ((ownOpMin.toDouble() / totalMin.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        val availPct = if (ownStops > 0 && ownDownMin > 0) rawAvailPct.coerceAtMost(99) else rawAvailPct
        val avgDownPerDay = (ownDownMin.toDouble() / ownOpDays.toDouble()).roundToInt().coerceAtLeast(0)
        val monthsCovered = ((calendarSpanDays + 15) / 30).coerceIn(2, 12)
        LongTermReliabilitySummary(
            source = LongTermReliabilitySource.OWN_TRACKER,
            windowMonths = monthsCovered,
            windowDays = null,
            avgDownMinutesPerDay = avgDownPerDay,
            availabilityPercentage = availPct,
            totalStops = ownStops,
            medianDownMinutes = null,
            operatingDays = ownOpDays,
        ).takeIf { it.hasMeaningfulData() }
    } else {
        null
    }

    val parkFanSummary = if (parkFanDowntime != null && parkFanDowntime.hasMeaningfulData()) {
        val share = parkFanDowntime.downShare?.coerceIn(0.0, 1.0)
        val availPct = share?.let {
            val raw = ((1.0 - it) * 100.0).roundToInt().coerceIn(0, 100)
            if (parkFanDowntime.outages > 0 && it > 0.0) raw.coerceAtMost(99) else raw
        }
        LongTermReliabilitySummary(
            source = LongTermReliabilitySource.PARK_FAN_90D,
            windowMonths = null,
            windowDays = parkFanDowntime.windowDays,
            avgDownMinutesPerDay = null,
            availabilityPercentage = availPct,
            totalStops = parkFanDowntime.outages.coerceAtLeast(0),
            medianDownMinutes = parkFanDowntime.medianMinutes?.takeIf { it > 0 },
            operatingDays = parkFanDowntime.observedDays,
        ).takeIf { it.hasMeaningfulData() }
    } else {
        null
    }

    val ownExceedsParkFan90d =
        ownSummary != null &&
            calendarSpanDays > LONG_TERM_TAKEOVER_SPAN_DAYS &&
            ownOpDays >= LONG_TERM_TAKEOVER_OPERATING_DAYS

    return when {
        ownExceedsParkFan90d -> ownSummary
        parkFanSummary != null -> parkFanSummary
        else -> ownSummary
    }
}

private fun parseYearMonthIndex(ym: String): Int? {
    if (ym.length != 7 || ym[4] != '-') return null
    val y = ym.substring(0, 4).toIntOrNull() ?: return null
    val m = ym.substring(5, 7).toIntOrNull() ?: return null
    if (m !in 1..12) return null
    return y * 12 + (m - 1)
}

private fun parseIsoDateToEpochDay(dateStr: String): Long? {
    if (dateStr.length < 10) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val d = sdf.parse(dateStr.substring(0, 10)) ?: return null
        d.time / 86_400_000L
    } catch (_: Exception) {
        null
    }
}

private fun computeWaitTrend(
    operatingWithWait: List<RideDailySample>,
    liveRide: Ride?,
    nowLocalTime: String? = null,
): RideWaitTrend? {
    val liveIsOperating = liveRide != null &&
        (liveRide.status == RideStatus.OPERATING || liveRide.status == RideStatus.FULL)
    val currentVal: Int
    val previousVal: Int

    if (liveIsOperating && operatingWithWait.isNotEmpty()) {
        currentVal = liveRide.waitTime
        // Comparar contra la última muestra anterior al punto sintético en vivo para no anular la tendencia
        val prevSample = operatingWithWait.lastOrNull { !(it.isLocalOrLive && it.time == nowLocalTime) }
            ?: operatingWithWait.last()
        previousVal = prevSample.waitTime ?: return null
    } else if (operatingWithWait.size >= 2) {
        currentVal = operatingWithWait.last().waitTime ?: return null
        previousVal = operatingWithWait[operatingWithWait.lastIndex - 1].waitTime ?: return null
    } else {
        return null
    }

    val diff = currentVal - previousVal
    return when {
        diff >= 5 -> RideWaitTrend.UP
        diff <= -5 -> RideWaitTrend.DOWN
        else -> RideWaitTrend.STABLE
    }
}

private fun resolveCurrentStopNotice(
    sorted: List<RideDailySample>,
    firstOperatingIdx: Int,
    lastOperatingIdx: Int,
    intervalMinutes: Int,
    liveRide: Ride?,
    trackerEntry: RideStatusTrackerEntry?,
    todayDate: String,
    parkTimeZoneId: String,
    nowLocalTime: String?,
): CurrentStopNotice? {
    val isNonOperatingLive = liveRide?.status == RideStatus.NOT_OPERATING ||
        liveRide?.status == RideStatus.CLOSED_TODAY
    val currentStatus = when (liveRide?.status) {
        RideStatus.OPERATING, RideStatus.FULL -> return null
        RideStatus.DOWN -> RideSampleStatus.DOWN
        RideStatus.REFURBISHMENT -> RideSampleStatus.REFURBISHMENT
        RideStatus.CLOSED, RideStatus.CLOSED_TODAY, RideStatus.NOT_OPERATING -> RideSampleStatus.CLOSED
        RideStatus.NO_DATA, null -> {
            val fallback = sorted.lastOrNull()?.status ?: trackerEntry?.currentStatus ?: return null
            if (fallback == RideSampleStatus.OPERATING) return null
            fallback
        }
    }

    // 1. Priorizar tracker persistente (cubre paradas del mismo día y multi-día sin perder el origen)
    val trackerMatchesCurrent = trackerEntry != null && (
        trackerEntry.currentStatus == currentStatus ||
            (isNonOperatingLive && trackerEntry.currentStatus != RideSampleStatus.OPERATING)
        )
    if (trackerMatchesCurrent && !trackerEntry.statusSinceDate.isNullOrBlank()) {
        val sinceDate = trackerEntry.statusSinceDate
        var sinceTime = trackerEntry.statusSinceTime
        val isMultiDay = todayDate.isNotBlank() && sinceDate < todayDate
        var isApprox = true

        // Si es "No operativa" / "Cerrada hoy" sin fecha previa a hoy y no abrió hoy,
        // evitamos mostrar un banner redundante o una hora falsa de parada (el chip superior ya lo indica).
        if (isNonOperatingLive && !isMultiDay && firstOperatingIdx < 0) {
            return null
        }

        // Solo consideramos observada una transición real si es mantenimiento programado, si tenemos
        // evidencia de que llegó a operar (hoy o en el tracker), o si es una avería nueva del mismo día.
        // Evita decir "Parada desde ~13:31 del 26 dic" cuando solo cambió C -> D en cierre invernal.
        val hasOperatingEvidence = firstOperatingIdx >= 0 || !trackerEntry.lastOperatingDate.isNullOrBlank()
        val trulyObservedTransition = trackerEntry.observedTransition && (
            currentStatus == RideSampleStatus.REFURBISHMENT ||
                hasOperatingEvidence ||
                (!isNonOperatingLive && !isMultiDay)
            )

        // Afinar al minuto exacto si liveRide.lastUpdated ISO cae justo dentro de la ventana de muestreo de hoy
        if (!isMultiDay && trulyObservedTransition && sinceTime != null) {
            val refined = parseIsoToLocalDateTime(liveRide?.lastUpdated, parkTimeZoneId)
            if (refined != null && refined.first == todayDate) {
                val trackerMins = parseHHmmToMinutes(sinceTime)
                val refinedMins = parseHHmmToMinutes(refined.second)
                if (trackerMins != null && refinedMins != null &&
                    refinedMins in (trackerMins - intervalMinutes)..trackerMins
                ) {
                    sinceTime = refined.second
                    isApprox = false
                }
            }
        }

        val elapsed = if (!isMultiDay && sinceTime != null && nowLocalTime != null) {
            val startM = parseHHmmToMinutes(sinceTime)
            val nowM = parseHHmmToMinutes(nowLocalTime)
            if (startM != null && nowM != null && nowM >= startM) nowM - startM else null
        } else {
            null
        }

        return CurrentStopNotice(
            status = currentStatus,
            sinceDate = sinceDate,
            sinceTime = sinceTime,
            isMultiDay = isMultiDay,
            isApproximate = isApprox,
            isUnobservedOrigin = !trulyObservedTransition,
            elapsedMinutesToday = elapsed,
        )
    }

    // 2. Fallback con las muestras de hoy (cuando aún no existe tracker o cambió entre crons)
    if (currentStatus == RideSampleStatus.DOWN && sorted.isNotEmpty() && sorted.last().status == RideSampleStatus.DOWN) {
        var streakStart = sorted.lastIndex
        while (streakStart > 0 && sorted[streakStart - 1].status == RideSampleStatus.DOWN) {
            streakStart--
        }
        val sinceTime = sorted[streakStart].time
        val elapsed = computeElapsedMinutes(sinceTime, nowLocalTime)
        return CurrentStopNotice(
            status = RideSampleStatus.DOWN,
            sinceDate = todayDate.ifBlank { null },
            sinceTime = sinceTime,
            isMultiDay = false,
            isApproximate = true,
            isUnobservedOrigin = false,
            elapsedMinutesToday = elapsed,
        )
    }

    if (currentStatus == RideSampleStatus.CLOSED &&
        firstOperatingIdx >= 0 &&
        lastOperatingIdx in 0 until sorted.lastIndex
    ) {
        val closedStart = sorted[lastOperatingIdx + 1]
        if (closedStart.status == RideSampleStatus.CLOSED) {
            val elapsed = computeElapsedMinutes(closedStart.time, nowLocalTime)
            return CurrentStopNotice(
                status = RideSampleStatus.CLOSED,
                sinceDate = todayDate.ifBlank { null },
                sinceTime = closedStart.time,
                isMultiDay = false,
                isApproximate = true,
                isUnobservedOrigin = false,
                elapsedMinutesToday = elapsed,
            )
        }
    }

    return null
}

private fun computeElapsedMinutes(sinceTime: String, nowLocalTime: String?): Int? {
    val startM = parseHHmmToMinutes(sinceTime) ?: return null
    val nowM = nowLocalTime?.let { parseHHmmToMinutes(it) } ?: return null
    return if (nowM >= startM) nowM - startM else null
}

fun parseHHmmToMinutes(hhmm: String): Int? {
    val parts = hhmm.trim().split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun formatParkLocalDate(timeZoneId: String, now: Date = Date()): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone(timeZoneId)
    return fmt.format(now)
}

fun formatParkLocalTime(timeZoneId: String, now: Date = Date()): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone(timeZoneId)
    return fmt.format(now)
}

/** Convierte un timestamp ISO UTC (ej. `2026-08-15T18:00:00.000Z` o `+00:00`) a `Pair(YYYY-MM-DD, HH:mm)` en `parkTimeZoneId`. */
fun parseIsoToLocalDateTime(isoUtc: String?, parkTimeZoneId: String): Pair<String, String>? {
    if (isoUtc.isNullOrBlank()) return null
    val trimmed = isoUtc.trim()
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
    )
    val parsedDate = patterns.firstNotNullOfOrNull { pattern ->
        try {
            val parser = SimpleDateFormat(pattern, Locale.US)
            if (pattern.endsWith("'Z'")) {
                parser.timeZone = TimeZone.getTimeZone("UTC")
            }
            parser.parse(trimmed)
        } catch (_: Exception) {
            null
        }
    } ?: return null

    val tz = TimeZone.getTimeZone(parkTimeZoneId)
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    val timeFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
    return dateFmt.format(parsedDate) to timeFmt.format(parsedDate)
}

// =========================================================================
// Mappers defensivos desde documentos Firestore (Map<String, Any>)
// =========================================================================

@Suppress("UNCHECKED_CAST")
fun parseSpecsDocument(parkId: String, raw: Map<String, Any>): ParkAttractionSpecsDocument {
    val rawAttractions = raw["attractions"] as? Map<String, Any> ?: emptyMap()
    val mapped = LinkedHashMap<String, AttractionSpecs>()

    for ((rawKey, value) in rawAttractions) {
        val m = value as? Map<String, Any> ?: continue
        val key = normalizeRideKey(rawKey).ifEmpty { normalizeRideKey(m["name"] as? String ?: "") }
        if (key.isEmpty()) continue

        val statsMap = m["stats"] as? Map<String, Any> ?: emptyMap()
        val trainsMap = m["trains"] as? Map<String, Any>
        val aliasesList = (m["aliases"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val elementsList = (m["elements"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        mapped[key] = AttractionSpecs(
            canonicalKey = key,
            coasterpediaId = (m["coasterpediaId"] as? Number)?.toInt(),
            wikidataId = m["wikidataId"] as? String,
            parkFanSlug = m["parkFanSlug"] as? String,
            themeParksEntityId = m["themeParksEntityId"] as? String,
            name = (m["name"] as? String).orEmpty(),
            aliases = aliasesList,
            category = m["category"] as? String,
            area = m["area"] as? String,
            opened = m["opened"] as? String,
            manufacturer = m["manufacturer"] as? String,
            model = m["model"] as? String,
            modelTotalCount = (m["modelTotalCount"] as? Number)?.toInt()?.takeIf { it > 0 },
            modelOperatingCount = (m["modelOperatingCount"] as? Number)?.toInt()?.takeIf { it >= 0 },
            restraints = m["restraints"] as? String,
            propulsion = m["propulsion"] as? String,
            trackMaterial = m["trackMaterial"] as? String,
            minHeightCm = (m["minHeightCm"] as? Number)?.toInt(),
            maxHeightCm = (m["maxHeightCm"] as? Number)?.toInt(),
            imageUrl = m["imageUrl"] as? String,
            imageAttribution = m["imageAttribution"] as? String,
            source = m["source"] as? String,
            stats = AttractionTechnicalStats(
                speedKmh = (statsMap["speedKmh"] as? Number)?.toDouble(),
                heightM = (statsMap["heightM"] as? Number)?.toDouble(),
                dropM = (statsMap["dropM"] as? Number)?.toDouble(),
                lengthM = (statsMap["lengthM"] as? Number)?.toDouble(),
                inversions = (statsMap["inversions"] as? Number)?.toInt(),
                maxAngleDeg = (statsMap["maxAngleDeg"] as? Number)?.toDouble(),
                gForce = (statsMap["gForce"] as? Number)?.toDouble(),
                durationSec = (statsMap["durationSec"] as? Number)?.toInt(),
                capacityPerHour = (statsMap["capacityPerHour"] as? Number)?.toInt(),
                tracks = (statsMap["tracks"] as? Number)?.toInt(),
            ),
            trains = trainsMap?.let { t ->
                AttractionTrainInfo(
                    count = (t["count"] as? Number)?.toInt(),
                    carsPerTrain = (t["carsPerTrain"] as? Number)?.toInt(),
                    rowsPerCar = (t["rowsPerCar"] as? Number)?.toInt(),
                    ridersPerRow = (t["ridersPerRow"] as? Number)?.toInt(),
                    ridersPerTrain = (t["ridersPerTrain"] as? Number)?.toInt(),
                    trainManufacturer = t["trainManufacturer"] as? String,
                ).takeIf { it.hasAnyDetail() }
            },
            elements = elementsList,
        )
    }

    return ParkAttractionSpecsDocument(
        parkId = (raw["parkId"] as? String) ?: parkId,
        attribution = raw["attribution"] as? String,
        lastUpdated = raw["lastUpdated"] as? String,
        attractions = mapped,
    )
}

@Suppress("UNCHECKED_CAST")
fun parseStatsDocument(raw: Map<String, Any>): Map<String, ParkFanAttractionStats> {
    val rawAttractions = raw["attractions"] as? Map<String, Any> ?: emptyMap()
    val result = LinkedHashMap<String, ParkFanAttractionStats>()

    for ((rawKey, value) in rawAttractions) {
        val m = value as? Map<String, Any> ?: continue
        val key = normalizeRideKey(rawKey).ifEmpty { normalizeRideKey(m["name"] as? String ?: "") }
        if (key.isEmpty()) continue

        val forecastList = (m["hourlyForecast"] as? List<*>)?.mapNotNull { item ->
            val f = item as? Map<String, Any> ?: return@mapNotNull null
            val time = (f["predictedTime"] as? String) ?: (f["t"] as? String) ?: return@mapNotNull null
            val wait = ((f["predictedWaitTime"] as? Number) ?: (f["w"] as? Number))?.toInt() ?: return@mapNotNull null
            HourlyForecastPoint(
                predictedTimeUtc = time,
                predictedWaitTime = wait,
                confidence = (f["confidence"] as? Number)?.toDouble(),
                trend = f["trend"] as? String,
            )
        } ?: emptyList()

        val bestSlots = (m["bestVisitTimes"] as? List<*>)?.mapNotNull { item ->
            val b = item as? Map<String, Any> ?: return@mapNotNull null
            val time = b["time"] as? String ?: return@mapNotNull null
            val wait = (b["predictedWaitTime"] as? Number)?.toInt() ?: return@mapNotNull null
            BestVisitSlot(
                timeUtc = time,
                predictedWaitTime = wait,
                rating = (b["rating"] as? String) ?: "good",
            )
        } ?: emptyList()

        val ropeDropMap = m["ropeDrop"] as? Map<String, Any>
        val ropeDrop = ropeDropMap?.let { rd ->
            RopeDropAdvice(
                worth = (rd["worth"] as? Boolean) ?: false,
                openWait = (rd["openWait"] as? Number)?.toInt(),
                busyPeak = (rd["busyPeak"] as? Number)?.toInt(),
                savings = (rd["savings"] as? Number)?.toInt(),
                rideByUtc = rd["rideByUtc"] as? String,
                bestSlotUtc = rd["bestSlotUtc"] as? String,
                endOfDayWorth = (rd["endOfDayWorth"] as? Boolean) ?: false,
                endOfDaySavings = (rd["endOfDaySavings"] as? Number)?.toInt(),
            )
        }

        val typicalMap = m["typicalWaits"] as? Map<String, Any>
        val typical = typicalMap?.let { tw ->
            val wd = tw["weekday"] as? Map<String, Any>
            val we = tw["weekend"] as? Map<String, Any>
            val pk = tw["peak"] as? Map<String, Any>
            TypicalWaitsSummary(
                weekdayTypical = (wd?.get("typical") as? Number)?.toInt() ?: (tw["weekdayTypical"] as? Number)?.toInt(),
                weekdayBusy = (wd?.get("busy") as? Number)?.toInt() ?: (tw["weekdayBusy"] as? Number)?.toInt(),
                weekendTypical = (we?.get("typical") as? Number)?.toInt() ?: (tw["weekendTypical"] as? Number)?.toInt(),
                weekendBusy = (we?.get("busy") as? Number)?.toInt() ?: (tw["weekendBusy"] as? Number)?.toInt(),
                peakValue = (pk?.get("value") as? Number)?.toInt() ?: (tw["peakValue"] as? Number)?.toInt(),
                peakDate = (pk?.get("date") as? String) ?: (tw["peakDate"] as? String),
            ).takeIf { it.hasAnyValue() }
        }

        val relMap = m["history30d"] as? Map<String, Any>
        val reliability = relMap?.let { rel ->
            Reliability30dSummary(
                daysTracked = (rel["daysTracked"] as? Number)?.toInt() ?: 0,
                operatingDays = (rel["operatingDays"] as? Number)?.toInt() ?: 0,
                totalDownCount = (rel["totalDownCount"] as? Number)?.toInt() ?: 0,
            ).takeIf { it.hasMeaningfulData() }
        }

        val dtMap = m["downtime"] as? Map<String, Any>
        val downtime = dtMap?.let { dt ->
            ParkFanDowntimeSummary(
                basis = dt["basis"] as? String,
                windowDays = (dt["windowDays"] as? Number)?.toInt() ?: 90,
                outages = (dt["outages"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                observedDays = (dt["observedDays"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                medianMinutes = (dt["medianMinutes"] as? Number)?.toInt()?.takeIf { it > 0 },
                longestMinutes = (dt["longestMinutes"] as? Number)?.toInt()?.takeIf { it > 0 },
                downShare = (dt["downShare"] as? Number)?.toDouble()?.takeIf { !it.isNaN() && it in 0.0..1.0 },
            ).takeIf { it.hasMeaningfulData() }
        }

        result[key] = ParkFanAttractionStats(
            canonicalKey = key,
            slug = (m["slug"] as? String).orEmpty(),
            entityId = m["entityId"] as? String,
            name = (m["name"] as? String).orEmpty(),
            land = m["land"] as? String,
            isSeasonal = (m["isSeasonal"] as? Boolean) ?: false,
            hourlyForecast = forecastList,
            bestVisitTimes = bestSlots,
            ropeDrop = ropeDrop,
            typicalWaits = typical,
            reliability30d = reliability,
            downtime = downtime,
        )
    }
    return result
}

@Suppress("UNCHECKED_CAST")
fun parseDailyHistoryDocument(raw: Map<String, Any>): ParsedParkDailyRidesHistory {
    val interval = (raw["intervalMinutes"] as? Number)?.toInt() ?: 30
    val rawRides = raw["rides"] as? Map<String, Any> ?: emptyMap()
    val mapped = LinkedHashMap<String, ParsedRideDailyRecord>()

    for ((rawKey, value) in rawRides) {
        val m = value as? Map<String, Any> ?: continue
        val key = normalizeRideKey(rawKey).ifEmpty { normalizeRideKey(m["name"] as? String ?: "") }
        if (key.isEmpty()) continue

        val samples = (m["samples"] as? List<*>)?.mapNotNull { item ->
            val s = item as? Map<String, Any> ?: return@mapNotNull null
            val time = (s["t"] as? String) ?: (s["time"] as? String) ?: return@mapNotNull null
            val wait = ((s["w"] as? Number) ?: (s["waitTime"] as? Number))?.toInt()
            val statusCode = (s["s"] as? String) ?: (s["status"] as? String)
            RideDailySample(
                time = time,
                waitTime = wait,
                status = RideSampleStatus.fromCode(statusCode),
            )
        } ?: emptyList()

        mapped[key] = ParsedRideDailyRecord(
            canonicalKey = key,
            name = (m["name"] as? String).orEmpty(),
            entityId = m["entityId"] as? String,
            samples = samples,
        )
    }

    return ParsedParkDailyRidesHistory(intervalMinutes = interval, rides = mapped)
}

@Suppress("UNCHECKED_CAST")
fun parseStatusTrackerDocument(raw: Map<String, Any>): Map<String, RideStatusTrackerEntry> {
    val rawRides = raw["rides"] as? Map<String, Any> ?: emptyMap()
    val result = LinkedHashMap<String, RideStatusTrackerEntry>()

    for ((rawKey, value) in rawRides) {
        val m = value as? Map<String, Any> ?: continue
        val key = normalizeRideKey(rawKey).ifEmpty { normalizeRideKey(m["name"] as? String ?: "") }
        if (key.isEmpty()) continue

        val rawH30 = m["h30"] as? Map<String, Any>
        val parsedH30 = if (rawH30 != null) {
            buildMap {
                for ((dateKey, dayVal) in rawH30) {
                    val dm = dayVal as? Map<String, Any> ?: continue
                    val stops = (dm["s"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val opMin = (dm["om"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val downMin = (dm["dm"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    if (opMin > 0 || downMin > 0 || stops > 0) {
                        put(
                            dateKey,
                            DailyReliabilityEntry(
                                stops = stops,
                                operatingMinutes = opMin,
                                downMinutes = downMin,
                            ),
                        )
                    }
                }
            }
        } else {
            emptyMap()
        }

        val rawHm = m["hm"] as? Map<String, Any>
        val parsedHm = if (rawHm != null) {
            buildMap {
                for ((ymKey, monthVal) in rawHm) {
                    val mm = monthVal as? Map<String, Any> ?: continue
                    val opDays = (mm["d"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val stops = (mm["s"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val opMin = (mm["om"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val downMin = (mm["dm"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    if (opDays > 0 && opMin > 0) {
                        put(
                            ymKey,
                            MonthlyReliabilityEntry(
                                operatingDays = opDays,
                                stops = stops,
                                operatingMinutes = opMin,
                                downMinutes = downMin,
                            ),
                        )
                    }
                }
            }
        } else {
            emptyMap()
        }

        result[key] = RideStatusTrackerEntry(
            canonicalKey = key,
            entityId = m["entityId"] as? String,
            name = (m["name"] as? String).orEmpty(),
            currentStatus = RideSampleStatus.fromCode(m["currentStatus"] as? String),
            statusSinceDate = m["statusSinceDate"] as? String,
            statusSinceTime = m["statusSinceTime"] as? String,
            statusSinceIso = m["statusSinceIso"] as? String,
            lastOperatingDate = m["lastOperatingDate"] as? String,
            lastOperatingTime = m["lastOperatingTime"] as? String,
            observedTransition = (m["observedTransition"] as? Boolean) ?: false,
            recent30d = parsedH30,
            monthly12m = parsedHm,
            monthlyCutoffDate = m["hmCut"] as? String,
            monthlyStartDate = m["hmStart"] as? String,
        )
    }
    return result
}

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

fun parseStatusTrackerAvailableDates(raw: Map<String, Any>): List<String> {
    val rawList = raw["availableDates"] as? List<*> ?: return emptyList()
    return rawList.asSequence()
        .filterIsInstance<String>()
        .map { it.trim() }
        .filter { ISO_DATE_REGEX.matches(it) }
        .distinct()
        .sorted()
        .toList()
}

/**
 * Resuelve la lista ordenada ascendente de fechas pasadas (`< todayDate`) consultables para una atracción:
 * - En los últimos 30 días: únicamente jornadas donde esta atracción operó (`h30` con `operatingMinutes > 0`).
 * - Más allá de 30 días (hasta 366 días): jornadas registradas del parque (`availableDates`), permitiendo
 *   consultar meses anteriores sin lecturas extra en Firestore.
 */
fun resolveAvailablePastDates(
    trackerEntry: RideStatusTrackerEntry?,
    parkAvailableDates: List<String>,
    todayDate: String,
): List<String> {
    if (!ISO_DATE_REGEX.matches(todayDate)) return emptyList()
    val todayEpoch = parseIsoDateToEpochDay(todayDate) ?: return emptyList()
    val result = sortedSetOf<String>()

    trackerEntry?.recent30d?.forEach { (dKey, entry) ->
        if (!ISO_DATE_REGEX.matches(dKey) || dKey >= todayDate) return@forEach
        if (entry.operatingMinutes <= 0) return@forEach
        val dEpoch = parseIsoDateToEpochDay(dKey) ?: return@forEach
        val age = todayEpoch - dEpoch
        if (age in 1L..366L) {
            result.add(dKey)
        }
    }

    parkAvailableDates.forEach { dKey ->
        if (!ISO_DATE_REGEX.matches(dKey) || dKey >= todayDate) return@forEach
        val dEpoch = parseIsoDateToEpochDay(dKey) ?: return@forEach
        val age = todayEpoch - dEpoch
        if (age in 31L..366L) {
            result.add(dKey)
        }
    }

    return result.toList()
}

@Suppress("UNCHECKED_CAST")
fun parseRatingsDocument(raw: Map<String, Any>): Map<String, AttractionGoogleRating> {
    val rawAttractions = raw["attractions"] as? Map<String, Any> ?: emptyMap()
    val result = LinkedHashMap<String, AttractionGoogleRating>()

    for ((rawKey, value) in rawAttractions) {
        val m = value as? Map<String, Any> ?: continue
        val key = normalizeRideKey(rawKey).ifEmpty { normalizeRideKey(m["name"] as? String ?: "") }
        if (key.isEmpty()) continue

        val ratingVal = (m["rating"] as? Number)?.toFloat() ?: continue
        if (ratingVal < 1.0f || ratingVal > 5.0f) continue
        val countVal = (m["userRatingCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0

        result[key] = AttractionGoogleRating(
            canonicalKey = key,
            name = (m["name"] as? String).orEmpty(),
            googlePlaceName = m["googlePlaceName"] as? String,
            rating = ratingVal,
            userRatingCount = countVal,
            placeId = m["placeId"] as? String,
            googleMapsUri = m["googleMapsUri"] as? String,
        )
    }
    return result
}
