package com.ljcf.queuehub.data

import androidx.annotation.Keep

// =========================================================================
// CAPA 1: Ficha técnica estática y foto libre (park_attraction_specs/{parkId})
// =========================================================================

@Keep
data class AttractionSpecs(
    val canonicalKey: String = "",
    val coasterpediaId: Int? = null,
    val wikidataId: String? = null,
    val parkFanSlug: String? = null,
    val themeParksEntityId: String? = null,
    val name: String = "",
    val aliases: List<String> = emptyList(),
    val category: String? = null,
    val area: String? = null,
    val opened: String? = null,
    val manufacturer: String? = null,
    val model: String? = null,
    val modelTotalCount: Int? = null,
    val modelOperatingCount: Int? = null,
    val restraints: String? = null,
    val propulsion: String? = null,
    val trackMaterial: String? = null,
    val minHeightCm: Int? = null,
    val maxHeightCm: Int? = null,
    val imageUrl: String? = null,
    val imageAttribution: String? = null,
    val source: String? = null,
    val stats: AttractionTechnicalStats = AttractionTechnicalStats(),
    val trains: AttractionTrainInfo? = null,
    val elements: List<String> = emptyList(),
) {
    /** Indica si existe al menos un dato técnico que justifique mostrar la tarjeta de Ficha Técnica. */
    fun hasTechnicalContent(): Boolean {
        return !manufacturer.isNullOrBlank() ||
            !model.isNullOrBlank() ||
            !opened.isNullOrBlank() ||
            !restraints.isNullOrBlank() ||
            !propulsion.isNullOrBlank() ||
            !trackMaterial.isNullOrBlank() ||
            minHeightCm != null ||
            maxHeightCm != null ||
            stats.hasAnyMetric() ||
            (trains?.hasAnyDetail() == true) ||
            elements.isNotEmpty()
    }

    /** Indica si existen detalles avanzados para mostrar el expansor "Ver más datos". */
    fun hasExpandableDetails(): Boolean {
        return stats.dropM != null ||
            stats.maxAngleDeg != null ||
            stats.gForce != null ||
            stats.capacityPerHour != null ||
            stats.tracks != null ||
            !propulsion.isNullOrBlank() ||
            !trackMaterial.isNullOrBlank() ||
            !restraints.isNullOrBlank() ||
            maxHeightCm != null ||
            (trains?.hasAnyDetail() == true) ||
            elements.isNotEmpty()
    }
}

@Keep
data class AttractionTechnicalStats(
    val speedKmh: Double? = null,
    val heightM: Double? = null,
    val dropM: Double? = null,
    val lengthM: Double? = null,
    val inversions: Int? = null,
    val maxAngleDeg: Double? = null,
    val gForce: Double? = null,
    val durationSec: Int? = null,
    val capacityPerHour: Int? = null,
    val tracks: Int? = null,
) {
    fun hasAnyMetric(): Boolean {
        return speedKmh != null ||
            heightM != null ||
            dropM != null ||
            lengthM != null ||
            inversions != null ||
            maxAngleDeg != null ||
            gForce != null ||
            durationSec != null ||
            capacityPerHour != null ||
            tracks != null
    }
}

@Keep
data class AttractionTrainInfo(
    val count: Int? = null,
    val carsPerTrain: Int? = null,
    val rowsPerCar: Int? = null,
    val ridersPerRow: Int? = null,
    val ridersPerTrain: Int? = null,
    val trainManufacturer: String? = null,
) {
    fun hasAnyDetail(): Boolean {
        return count != null ||
            carsPerTrain != null ||
            rowsPerCar != null ||
            ridersPerRow != null ||
            ridersPerTrain != null ||
            !trainManufacturer.isNullOrBlank()
    }
}

@Keep
data class ParkAttractionSpecsDocument(
    val parkId: String = "",
    val attribution: String? = null,
    val lastUpdated: String? = null,
    val attractions: Map<String, AttractionSpecs> = emptyMap(),
)

// =========================================================================
// CAPA 2: Previsión y estadísticas diarias park.fan (park_attraction_stats/{parkId})
// =========================================================================

@Keep
data class HourlyForecastPoint(
    val predictedTimeUtc: String,
    val predictedWaitTime: Int,
    val confidence: Double? = null,
    val trend: String? = null,
)

@Keep
data class BestVisitSlot(
    val timeUtc: String,
    val predictedWaitTime: Int,
    val rating: String = "good",
)

@Keep
data class RopeDropAdvice(
    val worth: Boolean = false,
    val openWait: Int? = null,
    val busyPeak: Int? = null,
    val savings: Int? = null,
    val rideByUtc: String? = null,
    val bestSlotUtc: String? = null,
    val endOfDayWorth: Boolean = false,
    val endOfDaySavings: Int? = null,
)

@Keep
data class TypicalWaitsSummary(
    val weekdayTypical: Int? = null,
    val weekdayBusy: Int? = null,
    val weekendTypical: Int? = null,
    val weekendBusy: Int? = null,
    val peakValue: Int? = null,
    val peakDate: String? = null,
) {
    fun hasAnyValue(): Boolean = weekdayTypical != null || weekendTypical != null || peakValue != null
}

@Keep
data class Reliability30dSummary(
    val daysTracked: Int = 0,
    val operatingDays: Int = 0,
    val totalDownCount: Int = 0,
    val availabilityPercentage: Int? = null,
    val avgDownDurationMinutes: Int? = null,
    val isLiveMerged: Boolean = false,
    val windowDays: Int = 30,
) {
    fun hasMeaningfulData(): Boolean =
        daysTracked > 0 && (operatingDays > 0 || totalDownCount > 0 || availabilityPercentage != null)
}

@Keep
data class ParkFanDowntimeSummary(
    val basis: String? = null,
    val windowDays: Int = 90,
    val outages: Int = 0,
    val observedDays: Int = 0,
    val medianMinutes: Int? = null,
    val longestMinutes: Int? = null,
    val downShare: Double? = null,
) {
    fun hasMeaningfulData(): Boolean =
        windowDays > 0 && observedDays > 0 && (downShare != null || outages > 0)
}

@Keep
data class ParkFanAttractionStats(
    val canonicalKey: String = "",
    val slug: String = "",
    val entityId: String? = null,
    val name: String = "",
    val land: String? = null,
    val isSeasonal: Boolean = false,
    val hourlyForecast: List<HourlyForecastPoint> = emptyList(),
    val bestVisitTimes: List<BestVisitSlot> = emptyList(),
    val ropeDrop: RopeDropAdvice? = null,
    val typicalWaits: TypicalWaitsSummary? = null,
    val reliability30d: Reliability30dSummary? = null,
    val downtime: ParkFanDowntimeSummary? = null,
) {
    fun hasRecommendations(): Boolean {
        return bestVisitTimes.isNotEmpty() ||
            (ropeDrop != null && (ropeDrop.worth || ropeDrop.endOfDayWorth || ropeDrop.savings != null)) ||
            (typicalWaits?.hasAnyValue() == true)
    }
}

// =========================================================================
// CAPA 3: Evolución intradía, Disponibilidad y Tracker de Estado
// =========================================================================

enum class RideSampleStatus(val code: String) {
    OPERATING("O"),
    DOWN("D"),
    CLOSED("C"),
    REFURBISHMENT("R");

    companion object {
        fun fromCode(raw: String?): RideSampleStatus = when (raw?.trim()?.uppercase()) {
            "O", "OPERATING" -> OPERATING
            "D", "DOWN" -> DOWN
            "R", "REFURBISHMENT" -> REFURBISHMENT
            else -> CLOSED
        }
    }
}

@Keep
data class RideDailySample(
    val time: String, // HH:mm en hora local del parque
    val waitTime: Int? = null,
    val status: RideSampleStatus = RideSampleStatus.CLOSED,
    val isLocalOrLive: Boolean = false,
)

enum class RideAvailabilityIssueType {
    CONFIRMED_DOWN,
    TEMP_CLOSURE,
}

@Keep
data class RideAvailabilityInterval(
    val startTime: String,
    val endTime: String,
    val estimatedMinutes: Int,
    val type: RideAvailabilityIssueType,
    val isOngoing: Boolean = false,
    val isDurationApproximate: Boolean = true,
)

enum class RideWaitTrend {
    UP,
    DOWN,
    STABLE,
}

@Keep
data class DailyReliabilityEntry(
    val stops: Int = 0,
    val operatingMinutes: Int = 0,
    val downMinutes: Int = 0,
)

@Keep
data class MonthlyReliabilityEntry(
    val operatingDays: Int = 0,
    val stops: Int = 0,
    val operatingMinutes: Int = 0,
    val downMinutes: Int = 0,
)

enum class LongTermReliabilitySource {
    OWN_TRACKER,
    PARK_FAN_90D,
}

@Keep
data class LongTermReliabilitySummary(
    val source: LongTermReliabilitySource,
    val windowMonths: Int? = null,
    val windowDays: Int? = null,
    val avgDownMinutesPerDay: Int? = null,
    val availabilityPercentage: Int? = null,
    val totalStops: Int = 0,
    val medianDownMinutes: Int? = null,
    val operatingDays: Int = 0,
) {
    fun hasMeaningfulData(): Boolean =
        operatingDays > 0 && (availabilityPercentage != null || avgDownMinutesPerDay != null || totalStops > 0)
}

@Keep
data class RideStatusTrackerEntry(
    val canonicalKey: String = "",
    val entityId: String? = null,
    val name: String = "",
    val currentStatus: RideSampleStatus = RideSampleStatus.CLOSED,
    val statusSinceDate: String? = null,       // YYYY-MM-DD local del parque
    val statusSinceTime: String? = null,       // HH:mm local del parque
    val statusSinceIso: String? = null,        // ISO UTC opcional
    val lastOperatingDate: String? = null,     // YYYY-MM-DD local del parque
    val lastOperatingTime: String? = null,     // HH:mm local del parque
    val observedTransition: Boolean = false,
    val recent30d: Map<String, DailyReliabilityEntry> = emptyMap(),
    val monthly12m: Map<String, MonthlyReliabilityEntry> = emptyMap(),
    val monthlyCutoffDate: String? = null,     // hmCut (YYYY-MM-DD)
    val monthlyStartDate: String? = null,      // hmStart (YYYY-MM-DD)
)

@Keep
data class CurrentStopNotice(
    val status: RideSampleStatus,
    val sinceDate: String?,   // null o igual a todayDate si empezó hoy
    val sinceTime: String?,   // HH:mm local del parque
    val isMultiDay: Boolean,
    val isApproximate: Boolean = true,
    val isUnobservedOrigin: Boolean = false,
    val elapsedMinutesToday: Int? = null,
)

@Keep
data class RideAvailabilitySummary(
    val samples: List<RideDailySample> = emptyList(),
    val intervalMinutes: Int = 30,
    val minWaitToday: Int? = null,
    val minWaitTimeToday: String? = null,
    val avgWaitToday: Int? = null,
    val maxWaitToday: Int? = null,
    val maxWaitTimeToday: String? = null,
    val operatingSamplesCount: Int = 0,
    val activeWindowSamplesCount: Int = 0,
    val operatingMinutesToday: Int = 0,
    val unavailableMinutesToday: Int = 0,
    val availabilityPercentage: Int? = null,
    val confirmedDownMinutes: Int = 0,
    val tempClosureMinutes: Int = 0,
    val interruptionCount: Int = 0,
    val intervals: List<RideAvailabilityInterval> = emptyList(),
    val trend: RideWaitTrend? = null,
    val currentStopNotice: CurrentStopNotice? = null,
) {
    val totalUnavailableMinutes: Int
        get() = confirmedDownMinutes + tempClosureMinutes

    fun hasChartData(): Boolean = samples.any { it.waitTime != null } || intervals.isNotEmpty()
}

// =========================================================================
// CAPA 4: Valoraciones de Google Maps por atracción (park_attraction_ratings/{parkId})
// =========================================================================

@Keep
data class AttractionGoogleRating(
    val canonicalKey: String = "",
    val name: String = "",
    val googlePlaceName: String? = null,
    val rating: Float,
    val userRatingCount: Int = 0,
    val placeId: String? = null,
    val googleMapsUri: String? = null,
)

// =========================================================================
// Estado consolidado para AttractionDetailBottomSheet
// =========================================================================

@Keep
data class AttractionDetailBundle(
    val specs: AttractionSpecs? = null,
    val specsAttribution: String? = null,
    val parkFanStats: ParkFanAttractionStats? = null,
    val availability: RideAvailabilitySummary = RideAvailabilitySummary(),
    val trackerEntry: RideStatusTrackerEntry? = null,
    val mergedReliability30d: Reliability30dSummary? = null,
    val longTermReliability: LongTermReliabilitySummary? = null,
    val availablePastDates: List<String> = emptyList(),
    val googleRating: AttractionGoogleRating? = null,
    val parkTodayDate: String = "",
    val isLoading: Boolean = false,
) {
    val resolvedArea: String?
        get() = specs?.area?.takeIf { it.isNotBlank() }
            ?: parkFanStats?.land?.takeIf { it.isNotBlank() }

    val hasAnyExtraContent: Boolean
        get() = !specs?.imageUrl.isNullOrBlank() ||
            (specs?.hasTechnicalContent() == true) ||
            googleRating != null ||
            availability.hasChartData() ||
            availability.currentStopNotice != null ||
            (parkFanStats?.hourlyForecast?.isNotEmpty() == true) ||
            (parkFanStats?.hasRecommendations() == true) ||
            (parkFanStats?.reliability30d?.hasMeaningfulData() == true) ||
            (longTermReliability?.hasMeaningfulData() == true) ||
            availablePastDates.isNotEmpty()
}
