package com.ljcf.queuehub.data

import androidx.annotation.Keep
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.toObject
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import com.google.net.cronet.okhttptransport.CronetCallFactory
import com.ljcf.queuehub.BuildConfig
import com.ljcf.queuehub.R
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GoogleDistanceMatrixResponse(
    @param:Json(name = "rows") val rows: List<DistanceMatrixRow> = emptyList(),
    @param:Json(name = "status") val status: String = "",
)

@JsonClass(generateAdapter = true)
data class DistanceMatrixRow(
    @param:Json(name = "elements") val elements: List<DistanceMatrixElement> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DistanceMatrixElement(
    @param:Json(name = "duration_in_traffic") val durationInTraffic: DistanceMatrixValue? = null,
    @param:Json(name = "duration") val duration: DistanceMatrixValue? = null,
    @param:Json(name = "status") val status: String = "",
)

@JsonClass(generateAdapter = true)
data class DistanceMatrixValue(
    @param:Json(name = "value") val value: Int = 0,
    @param:Json(name = "text") val text: String = "",
)

@JsonClass(generateAdapter = true)
data class GoogleElevationResponse(
    @param:Json(name = "results") val results: List<GoogleElevationResult> = emptyList(),
    @param:Json(name = "status") val status: String = ""
)

@JsonClass(generateAdapter = true)
data class GoogleElevationResult(
    @param:Json(name = "elevation") val elevation: Double = 0.0,
    @param:Json(name = "location") val location: GoogleElevationLocation? = null,
    @param:Json(name = "resolution") val resolution: Double? = null
)

@JsonClass(generateAdapter = true)
data class GoogleElevationLocation(
    @param:Json(name = "lat") val lat: Double = 0.0,
    @param:Json(name = "lng") val lng: Double = 0.0
)

@Keep
data class ParkingWaitData(
    val waitTimeMin: Int = 0,
    val lastUpdated: Date? = null,
    val isRealTime: Boolean = false,
    val routes: List<ParkingRoute>? = null
)

@Keep
data class ParkingRoute(
    val nameKey: String = "",
    val waitTimeMin: Int = 0
)

@JsonClass(generateAdapter = true)
data class QueueResponse(
    @param:Json(name = "lands") val lands: List<Land> = emptyList(),
    @param:Json(name = "rides") val rides: List<Ride> = emptyList(),
)

@Keep
@JsonClass(generateAdapter = true)
data class ParkScheduleDay(
    @param:Json(name = "date") val date: String = "",
    @param:Json(name = "type") val type: String = "CLOSED",
    @param:Json(name = "openingTime") val openingTime: String? = null,
    @param:Json(name = "closingTime") val closingTime: String? = null,
    @param:Json(name = "extendedOpeningTime") val extendedOpeningTime: String? = null,
    @param:Json(name = "extendedClosingTime") val extendedClosingTime: String? = null,
    @param:Json(name = "specialOpeningTime") val specialOpeningTime: String? = null,
    @param:Json(name = "specialClosingTime") val specialClosingTime: String? = null,
    @param:Json(name = "hasExtended") val hasExtended: Boolean = false,
    @param:Json(name = "hasSpecial") val hasSpecial: Boolean = false
)

@Keep
@JsonClass(generateAdapter = true)
data class DayOfWeekStat(
    val dayOfWeek: Int = 0,
    val dayName: String = "",
    val avgCrowdScore: Double = 0.0,
    val avgWaitTime: Int = 0,
    val bestFor: String = "",
    val status: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class HolidayInfo(
    val date: String = "",
    val name: String = "",
    val type: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class HourlyPrediction(
    val hour: Int = 0,
    val predictedWaitTime: Int = 0,
    val crowdLevel: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class HeadlinerRide(
    val attractionId: String = "",
    val name: String = "",
    val waitTime: Int = 0,
    val uncertaintyMinutes: Int = 0
)

@Keep
@JsonClass(generateAdapter = true)
data class HeadlinerForecast(
    val avgWait: Int = 0,
    val rides: List<HeadlinerRide> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class ParkForecast(
    val parkId: String = "",
    val lastUpdated: Date? = null,
    val generatedAt: String? = null,
    val byDayOfWeek: List<DayOfWeekStat> = emptyList(),
    val holidays: List<HolidayInfo> = emptyList(),
    val predictions: List<DayPrediction> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class DayPrediction(
    val date: String = "",
    val crowdLevel: String = "",
    val status: String = "",
    val confidencePercentage: Double = 0.0,
    val recommendation: String = "",
    val source: String = "",
    val avgWaitTime: Int = 0,
    val operatingHours: String = "",
    val minWaitPredictedTime: String = "",
    val maxWaitPredictedTime: String = "",
    @get:PropertyName("isHoliday") @field:PropertyName("isHoliday") @param:Json(name = "isHoliday") val isHoliday: Boolean = false,
    @get:PropertyName("isBridgeDay") @field:PropertyName("isBridgeDay") @param:Json(name = "isBridgeDay") val isBridgeDay: Boolean = false,
    @get:PropertyName("isSchoolVacation") @field:PropertyName("isSchoolVacation") @param:Json(name = "isSchoolVacation") val isSchoolVacation: Boolean = false,
    val holidayName: String? = null,
    val headlinerForecast: HeadlinerForecast? = null,
    val hourly: List<HourlyPrediction> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Land(
    @param:Json(name = "id") val id: Int,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "rides") val rides: List<Ride>
)

@JsonClass(generateAdapter = true)
data class Ride(
    @param:Json(name = "id") val id: Int,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "is_open") val isOpen: Boolean,
    @param:Json(name = "wait_time") val waitTime: Int,
    @param:Json(name = "last_updated") val lastUpdated: String? = null,
    @param:Json(name = "is_high_wait") val isHighWait: Boolean = false,
    val status: RideStatus = if (isOpen) RideStatus.OPERATING else RideStatus.CLOSED,
    val externalId: String? = null
)

enum class RideStatus {
    OPERATING,
    DOWN,
    CLOSED,
    REFURBISHMENT,
    NO_DATA,
    NOT_OPERATING,
    FULL,
    CLOSED_TODAY
}

@JsonClass(generateAdapter = true)
data class ThemeParkShowtime(
    @param:Json(name = "type") val type: String? = null,
    @param:Json(name = "startTime") val startTime: String? = null,
    @param:Json(name = "endTime") val endTime: String? = null
)

@JsonClass(generateAdapter = true)
data class ThemeParksWikiResponse(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "entityType") val entityType: String,
    @param:Json(name = "liveData") val liveData: List<ThemeParksLiveData> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ThemeParksLiveData(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "entityType") val entityType: String,
    @param:Json(name = "status") val status: String,
    @param:Json(name = "queue") val queue: ThemeParksQueue? = null,
    @param:Json(name = "showtimes") val showtimes: List<ThemeParkShowtime> = emptyList(),
    @param:Json(name = "lastUpdated") val lastUpdated: String? = null
)

@JsonClass(generateAdapter = true)
data class ThemeParksQueue(
    @param:Json(name = "STANDBY") val standby: ThemeParksStandby? = null
)

@JsonClass(generateAdapter = true)
data class ThemeParksStandby(
    @param:Json(name = "waitTime") val waitTime: Int? = null,
    @param:Json(name = "status") val status: String? = null
)

@JsonClass(generateAdapter = true)
@Keep
data class ThemeParksLocation(
    @param:Json(name = "latitude") val latitude: Double? = null,
    @param:Json(name = "longitude") val longitude: Double? = null
)

@JsonClass(generateAdapter = true)
@Keep
data class ThemeParksEntity(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "entityType") val entityType: String = "",
    @param:Json(name = "location") val location: ThemeParksLocation? = null,
    val zoneName: String? = null
)

@Keep
data class CustomPoisDocument(
    val pois: List<ThemeParksEntity> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ThemeParksChildrenResponse(
    @param:Json(name = "children") val children: List<ThemeParksEntity> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SpeedyPassRide(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "state") val state: String,
    @param:Json(name = "waitTimeMins") val waitTimeMins: Float = 0f,
    @param:Json(name = "canReserve") val canReserve: Boolean = true
)

fun ThemeParksWikiResponse.toQueueResponse(): QueueResponse {
    val ridesMapped = liveData
        .asSequence()
        .filter { it.entityType == "ATTRACTION" }
        .map { liveItem ->
            val isRideOpen = liveItem.status == "OPERATING"
            val waitMins = liveItem.queue?.standby?.waitTime ?: 0
            val isHigh = waitMins >= 46
            val rideStatus = when (liveItem.status.uppercase()) {
                "OPERATING" -> RideStatus.OPERATING
                "DOWN" -> RideStatus.DOWN
                "REFURBISHMENT" -> RideStatus.REFURBISHMENT
                else -> RideStatus.CLOSED
            }
            Ride(
                id = liveItem.id.hashCode(),
                name = liveItem.name,
                isOpen = isRideOpen,
                waitTime = waitMins,
                lastUpdated = liveItem.lastUpdated,
                isHighWait = isHigh,
                status = rideStatus,
                externalId = liveItem.id
            )
        }
        .toList()
    return QueueResponse(
        lands = emptyList(),
        rides = ridesMapped
    )
}

@Keep
data class ShowItem(
    val id: String = "",
    val name: String = "",
    val locationName: String? = null,
    @param:Json(name = "status") val statusStr: String = "OPERATING",
    val dates: Map<String, List<String>> = emptyMap(),
    val showtimes: List<String> = emptyList(),
    val durationMinutes: Int? = null,
    val durationText: String? = null,
    val source: String = "Web Oficial"
) {
    val status: RideStatus
        get() = when (statusStr.uppercase()) {
            "OPERATING" -> RideStatus.OPERATING
            "DOWN" -> RideStatus.DOWN
            "REFURBISHMENT" -> RideStatus.REFURBISHMENT
            else -> RideStatus.CLOSED
        }
}

private const val CONTINUOUS_SHOW_THRESHOLD_MINUTES = 45

private fun extractIsoHHMM(rawIso: String?): String? {
    if (rawIso.isNullOrBlank()) return null
    return try {
        if (rawIso.length >= 16 && rawIso.contains("T")) {
            rawIso.substringAfter("T").take(5)
        } else {
            rawIso.trim()
        }
    } catch (_: Exception) {
        rawIso.trim()
    }
}

private fun hhmmToMinutes(hhmm: String?): Int? {
    if (hhmm.isNullOrBlank()) return null
    val parts = hhmm.trim().split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].take(2).toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun ThemeParksWikiResponse.toShowsList(): List<ShowItem> {
    return liveData
        .asSequence()
        .filter { it.entityType == "SHOW" }
        .map { liveItem ->
            var hasRange = false
            var detectedDuration: Int? = null

            val formattedTimes = liveItem.showtimes.mapNotNull { st ->
                val startHHMM = extractIsoHHMM(st.startTime) ?: return@mapNotNull null
                val endHHMM = extractIsoHHMM(st.endTime)
                val sMin = hhmmToMinutes(startHHMM)
                val eMin = hhmmToMinutes(endHHMM)
                val duration = if (sMin != null && eMin != null) {
                    var diff = eMin - sMin
                    if (diff < 0) diff += 1440
                    diff.takeIf { it > 0 }
                } else {
                    null
                }

                val isOperatingType = st.type.equals("Operating", ignoreCase = true)
                if (duration != null && endHHMM != null && (duration > CONTINUOUS_SHOW_THRESHOLD_MINUTES || isOperatingType)) {
                    hasRange = true
                    "$startHHMM - $endHHMM"
                } else {
                    if (duration != null && detectedDuration == null) {
                        detectedDuration = duration
                    }
                    startHHMM
                }
            }.distinct()

            val status = when (liveItem.status.uppercase()) {
                "OPERATING" -> RideStatus.OPERATING
                "DOWN" -> RideStatus.DOWN
                "REFURBISHMENT" -> RideStatus.REFURBISHMENT
                else -> RideStatus.CLOSED
            }
            ShowItem(
                id = liveItem.id,
                name = liveItem.name,
                locationName = null,
                statusStr = status.name,
                showtimes = formattedTimes,
                durationMinutes = if (hasRange) null else detectedDuration,
                source = "ThemeParks.wiki"
            )
        }
        .toList()
}

interface ThemeParksWikiApi {
    @GET("v1/entity/{entityId}/live")
    suspend fun getLive(@retrofit2.http.Path("entityId") entityId: String): ThemeParksWikiResponse

    @GET("v1/entity/{entityId}/children")
    suspend fun getChildren(@retrofit2.http.Path("entityId") entityId: String): ThemeParksChildrenResponse

    @GET("v1/entity/{entityId}/schedule")
    suspend fun getSchedule(@retrofit2.http.Path("entityId") entityId: String): okhttp3.ResponseBody
}

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    @param:Json(name = "current") val current: OpenMeteoCurrent? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrent(
    @param:Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @param:Json(name = "weather_code") val weatherCode: Int = 0
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("timezone") timezone: String = "Europe/Madrid"
    ): OpenMeteoResponse
}


interface QueueTimesSpecificRideApi {
    @GET("parks/298/queue_times.json")
    suspend fun getWarnerQueueTimes(): QueueResponse
}

interface WarnerCorrecaminosApi {
    @GET("api/api/guest/rides")
    suspend fun getRides(): List<SpeedyPassRide>
}

interface SpeedyPassApi {
    @GET("api/guest/rides")
    suspend fun getRides(): List<SpeedyPassRide>
}

interface GoogleMapsApi {
    @GET("maps/api/distancematrix/json")
    suspend fun getDistanceMatrix(
        @Query("origins") origins: String,
        @Query("destinations") destinations: String,
        @Query("departure_time") departureTime: String,
        @Query("traffic_model") trafficModel: String = "best_guess",
        @Query("mode") mode: String = "driving",
        @Query("key") apiKey: String
    ): GoogleDistanceMatrixResponse

    @GET("maps/api/elevation/json")
    suspend fun getElevation(
        @Query("locations") locations: String,
        @Query("key") apiKey: String
    ): GoogleElevationResponse
}

interface FirestoreRestApi {
    @GET("v1/projects/proyecto-queue-hub/databases/(default)/documents/park_schedules/isla_magica")
    suspend fun getIslaMagicaDocument(@Query("key") apiKey: String = "AIzaSyBqvzCKVMZRbeBSDGSSqcvYaJPh-5Qy7_8"): Map<String, Any>

    @GET("v1/projects/proyecto-queue-hub/databases/(default)/documents/park_shows/{parkId}")
    suspend fun getParkShowsDocument(
        @retrofit2.http.Path("parkId") parkId: String,
        @Query("key") apiKey: String = "AIzaSyBqvzCKVMZRbeBSDGSSqcvYaJPh-5Qy7_8"
    ): Map<String, Any>
}

interface IslaMagicaApi {
    @GET("publica/json_estado_atracciones.php")
    suspend fun getLiveData(): Map<String, Any>
}

@JsonClass(generateAdapter = true)
data class IslaMagicaSchedule(
    val lastUpdated: Date? = null,
    val schedule: List<ParkScheduleDay> = emptyList()
)

@Keep
enum class ThemePark(
    val id: String,
    val displayName: String,
    val entityId: String,
    val lat: Double,
    val lon: Double,
    val logoRes: Int,
    val country: String,
    val timeZone: String = "Europe/Madrid",
    val mapEntityId: String? = null,
    @Suppress("Unused")
    val parkFanPath: String? = null,
    val scheduleEntityId: String? = null,
    val entranceLat: Double = lat,
    val entranceLon: Double = lon,
    val officialAppName: String? = null,
    val playStorePackage: String? = null
) {
    WARNER(
        id = "warner",
        displayName = "Parque Warner",
        entityId = "5adbd2f7-3694-4d23-aaec-4037a056573f",
        lat = 40.2312,
        lon = -3.5939,
        logoRes = R.drawable.logopw,
        country = "COUNTRY_SPAIN",
        mapEntityId = "5adbd2f7-3694-4d23-aaec-4037a056573f",
        parkFanPath = "v1/parks/europe/spain/san-martin-de-la-vega/parque-warner-madrid",
        entranceLat = 40.2317426216469,
        entranceLon = -3.594306088213294,
        officialAppName = "Parque Warner Madrid",
        playStorePackage = "com.mobail.parquewarner"
    ),
    PORT_AVENTURA(
        id = "portaventura",
        displayName = "Port Aventura",
        entityId = "32608bdc-b3fa-478e-a8c0-9dde197a4212",
        lat = 41.0876,
        lon = 1.1572,
        logoRes = R.drawable.logopasol,
        country = "COUNTRY_SPAIN",
        mapEntityId = "498b1747-cc17-4490-aee9-a45147f0f706",
        parkFanPath = "v1/parks/europe/spain/vila-seca/portaventura-park",
        entranceLat = 41.085987307632415,
        entranceLon = 1.1539048590028445,
        officialAppName = "PortAventura World",
        playStorePackage = "portaventura.android"
    ),
    PAM(
        id = "pam",
        displayName = "Parque Atracciones de Madrid",
        entityId = "1ea86991-e2c2-4771-8a32-c6e14c8298a9",
        lat = 40.4113,
        lon = -3.7518,
        logoRes = R.drawable.logopam,
        country = "COUNTRY_SPAIN",
        mapEntityId = "17058277-57f8-43f1-91c8-0af2c2fe50bc",
        parkFanPath = "v1/parks/europe/spain/madrid/parque-de-atracciones-de-madrid",
        entranceLat = 40.413140305782704,
        entranceLon = -3.7508744940659677,
        officialAppName = "Parque Atracciones Madrid",
        playStorePackage = "com.mobail.parquedeatracciones"
    ),
    FERRARI_LAND(
        id = "ferrariland",
        displayName = "Ferrari Land",
        entityId = "d06d91b8-7702-42c3-a8af-7d0161d471bf",
        lat = 41.0842,
        lon = 1.1513,
        logoRes = R.drawable.logoferrariland2026,
        country = "COUNTRY_SPAIN",
        mapEntityId = "498b1747-cc17-4490-aee9-a45147f0f706",
        parkFanPath = "v1/parks/europe/spain/vila-seca/ferrari-land",
        entranceLat = 41.085716194759655,
        entranceLon = 1.153279700259844,
        officialAppName = "PortAventura World",
        playStorePackage = "portaventura.android"
    ),
    EFTELING(
        id = "efteling",
        displayName = "Efteling",
        entityId = "30713cf6-69a9-47c9-a505-52bb965f01be",
        lat = 51.6499,
        lon = 5.0435,
        logoRes = R.drawable.logoefteling,
        country = "COUNTRY_NETHERLANDS",
        timeZone = "Europe/Amsterdam",
        mapEntityId = "21776b5a-1444-4924-8ab2-6c66d9219628",
        parkFanPath = "v1/parks/europe/netherlands/kaatsheuvel/efteling",
        entranceLat = 51.64909286001348,
        entranceLon = 5.044009594928679,
        officialAppName = "Efteling",
        playStorePackage = "nl.efteling.android"
    ),
    PHANTASIALAND(
        id = "phantasialand",
        displayName = "Phantasialand",
        entityId = "abb67808-61e3-49ef-996c-1b97ed64fac6",
        lat = 50.7989,
        lon = 6.8804,
        logoRes = R.drawable.logophantasialand,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "0257ff9f-c73c-4855-b5b4-774755c4d146",
        parkFanPath = "v1/parks/europe/germany/bruehl/phantasialand",
        entranceLat = 50.799061521142,
        entranceLon = 6.879477207134145,
        officialAppName = "Phantasialand",
        playStorePackage = "de.phantasialand"
    ),
    DISNEYLAND_PARIS(
        id = "dlp",
        displayName = "Disneyland Park",
        entityId = "dae968d5-630d-4719-8b06-3d107e944401",
        lat = 48.8702050,
        lon = 2.7799130,
        logoRes = R.drawable.logodlp,
        country = "COUNTRY_FRANCE",
        timeZone = "Europe/Paris",
        mapEntityId = "e8d0207f-da8a-4048-bec8-117aa946b2c2",
        parkFanPath = "v1/parks/europe/france/paris/disneyland-park",
        entranceLat = 48.870570370661866,
        entranceLon = 2.77943535152455,
        officialAppName = "Disneyland Paris",
        playStorePackage = "fr.disneylandparis.android"
    ),
    DISNEY_ADVENTURE_WORLD(
        id = "daw",
        displayName = "Disney Adventure World",
        entityId = "ca888437-ebb4-4d50-aed2-d227f7096968",
        lat = 48.8683910,
        lon = 2.7808020,
        logoRes = R.drawable.logodaw,
        country = "COUNTRY_FRANCE",
        timeZone = "Europe/Paris",
        mapEntityId = "e8d0207f-da8a-4048-bec8-117aa946b2c2",
        parkFanPath = "v1/parks/europe/france/paris/disney-adventure-world",
        entranceLat = 48.86793621064678,
        entranceLon = 2.7801656832698405,
        officialAppName = "Disneyland Paris",
        playStorePackage = "fr.disneylandparis.android"
    ),
    EUROPA_PARK(
        id = "europapark",
        displayName = "Europa Park",
        entityId = "639738d3-9574-4f60-ab5b-4c392901320b",
        lat = 48.2662,
        lon = 7.7220,
        logoRes = R.drawable.logoeuropapark,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "85e3b542-af91-4f8a-8d28-445868a7c8fd",
        parkFanPath = "v1/parks/europe/germany/rust/europa-park",
        entranceLat = 48.26887166226386,
        entranceLon = 7.721674041518074,
        officialAppName = "Europa-Park Resort",
        playStorePackage = "com.EuropaParkMackKG.EPGuide"
    ),
    PARC_ASTERIX(
        id = "parcasterix",
        displayName = "Parc Asterix",
        entityId = "9e938687-fd99-46f3-986a-1878210378f8",
        lat = 49.1351,
        lon = 2.5710,
        logoRes = R.drawable.logoparcasterix,
        country = "COUNTRY_FRANCE",
        timeZone = "Europe/Paris",
        mapEntityId = "6cc48df2-f126-4f28-905d-b4c2c15765f2",
        parkFanPath = "v1/parks/europe/france/plailly/parc-asterix",
        entranceLat = 49.135964837655784,
        entranceLon = 2.572618093680982,
        officialAppName = "Parc Astérix",
        playStorePackage = "fr.parcasterix.appli.android"
    ),
    WALIBI_RA(
        id = "walibi_ra",
        displayName = "Walibi Rhône-Alpes",
        entityId = "28aee1df-1d05-4f53-bbf5-08f7aabff3a1",
        lat = 45.6185,
        lon = 5.5691,
        logoRes = R.drawable.walibirhonealpeslogo,
        country = "COUNTRY_FRANCE",
        timeZone = "Europe/Paris",
        mapEntityId = "f9497403-adf3-4409-bd79-bb5b54000e45",
        parkFanPath = "v1/parks/europe/france/lyon/walibi-rhone-alpes",
        entranceLat = 45.620332597571604,
        entranceLon = 5.569513709373235
    ),
    WALIBI_HOLLAND(
        id = "walibi_holland",
        displayName = "Walibi Holland",
        entityId = "18635b3e-fa23-4284-89dd-9fcd0aaa9c9c",
        lat = 52.4381,
        lon = 5.7656,
        logoRes = R.drawable.logowalibiholland,
        country = "COUNTRY_NETHERLANDS",
        timeZone = "Europe/Amsterdam",
        mapEntityId = "9c6a0987-e519-4d6e-b011-e6c47a60641b",
        parkFanPath = "v1/parks/europe/netherlands/biddinghuizen/walibi-holland",
        entranceLat = 52.43908361258397,
        entranceLon = 5.766553932102317,
        officialAppName = "Walibi Holland",
        playStorePackage = "nl.walibi.corporate"
    ),
    WALIBI_BELGIUM(
        id = "walibibelgium",
        displayName = "Walibi Belgium",
        entityId = "21897ba2-cc63-460e-99b0-fcd4ca7c18ef",
        lat = 50.6997,
        lon = 4.5885,
        logoRes = R.drawable.logowalibibelgium,
        country = "COUNTRY_BELGIUM",
        timeZone = "Europe/Brussels",
        mapEntityId = "8d8a8cc7-4523-4437-8bb6-5c87a26ba5ce",
        parkFanPath = "v1/parks/europe/belgium/wavre/walibi-belgium",
        entranceLat = 50.70182981121315,
        entranceLon = 4.59367098334185,
        officialAppName = "Walibi Belgium",
        playStorePackage = "com.adyax.walibi.android.wbe"
    ),
    GARDALAND(
        id = "gardaland",
        displayName = "Gardaland",
        entityId = "043211c0-76f2-4456-89f8-4001be01018d",
        lat = 45.4550,
        lon = 10.7136,
        logoRes = R.drawable.logogardaland,
        country = "COUNTRY_ITALY",
        timeZone = "Europe/Rome",
        mapEntityId = "be901819-52b2-4a98-8f31-5fecb993bcd6",
        parkFanPath = "v1/parks/europe/italy/ronchi/gardaland",
        entranceLat = 45.45490188625038,
        entranceLon = 10.714095467796923,
        officialAppName = "Gardaland Resort",
        playStorePackage = "com.merlin.gardaland"
    ),
    UNIVERSAL_HOLLYWOOD(
        id = "universal_hollywood",
        displayName = "Universal Studios Hollywood",
        entityId = "bc4005c5-8c7e-41d7-b349-cdddf1796427",
        lat = 34.1381,
        lon = -118.3534,
        logoRes = R.drawable.logouniversalstudioshollywood,
        country = "COUNTRY_USA",
        timeZone = "America/Los_Angeles",
        mapEntityId = "9fc68f1c-3f5e-4f09-89f2-aab2cf1a0741",
        parkFanPath = "v1/parks/north-america/united-states/los-angeles/universal-studios-hollywood",
        entranceLat = 34.13706501493055,
        entranceLon = -118.35542420647829,
        officialAppName = "Universal Hollywood",
        playStorePackage = "com.universalstudios.hollywoodresort"
    ),
    SILVER_DOLLAR_CITY(
        id = "silver_dollar_city",
        displayName = "Silver Dollar City",
        entityId = "d21fac4f-1099-4461-849c-0f8e0d6e85a6",
        lat = 36.6681,
        lon = -93.3387,
        logoRes = R.drawable.logosilverdollarcity,
        country = "COUNTRY_USA",
        timeZone = "America/Chicago",
        mapEntityId = "8fba5a14-8d04-455c-acf8-eccaaa0f58d9",
        parkFanPath = "v1/parks/north-america/united-states/branson/silver-dollar-city",
        entranceLat = 36.66696943366386,
        entranceLon = -93.33905213625874,
        officialAppName = "Silver Dollar City",
        playStorePackage = "com.silverdollarcity.parkguide"
    ),
    DISNEYLAND_CALIFORNIA(
        id = "dlc",
        displayName = "Disneyland Park",
        entityId = "7340550b-c14d-4def-80bb-acdb51d49a66",
        lat = 33.8121,
        lon = -117.9190,
        logoRes = R.drawable.logodisneyland,
        country = "COUNTRY_USA",
        timeZone = "America/Los_Angeles",
        mapEntityId = "bfc89fd6-314d-44b4-b89e-df1a89cf991e",
        parkFanPath = "v1/parks/north-america/united-states/anaheim/disneyland-park",
        entranceLat = 33.80971987686604,
        entranceLon = -117.9189893020119,
        officialAppName = "Disneyland",
        playStorePackage = "com.disney.wdw.android"
    ),
    DISNEY_CALIFORNIA_ADVENTURE(
        id = "dca",
        displayName = "Disney California Adventure",
        entityId = "832fcd51-ea19-4e77-85c7-75d5843b127c",
        lat = 33.8061,
        lon = -117.9208,
        logoRes = R.drawable.logodca,
        country = "COUNTRY_USA",
        timeZone = "America/Los_Angeles",
        mapEntityId = "bfc89fd6-314d-44b4-b89e-df1a89cf991e",
        parkFanPath = "v1/parks/north-america/united-states/anaheim/disney-california-adventure-park",
        entranceLat = 33.808454148289144,
        entranceLon = -117.9189831672424,
        officialAppName = "Disneyland",
        playStorePackage = "com.disney.wdw.android"
    ),
    DMK(
        id = "dmk",
        displayName = "Disney Magic Kingdom",
        entityId = "75ea578a-adc8-4116-a54d-dccb60765ef9",
        lat = 28.4177,
        lon = -81.5812,
        logoRes = R.drawable.logomagickingdom,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "e957da41-3552-4cf6-b636-5babc5cbc4e5",
        parkFanPath = "v1/parks/north-america/united-states/orlando/magic-kingdom-park",
        entranceLat = 28.41662258726155,
        entranceLon = -81.58120770071007,
        officialAppName = "My Disney Experience",
        playStorePackage = "com.disney.wdw.android"
    ),
    EPCOT(
        id = "epcot",
        displayName = "Disney EPCOT",
        entityId = "47f90d2c-e191-4239-a466-5892ef59a88b",
        lat = 28.3747,
        lon = -81.5494,
        logoRes = R.drawable.logoepcot,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "e957da41-3552-4cf6-b636-5babc5cbc4e5",
        parkFanPath = "v1/parks/north-america/united-states/orlando/epcot",
        entranceLat = 28.37612707808902,
        entranceLon = -81.54941006063274,
        officialAppName = "My Disney Experience",
        playStorePackage = "com.disney.wdw.android"
    ),
    DHS(
        id = "dhs",
        displayName = "Disney's Hollywood Studios",
        entityId = "288747d1-8b4f-4a64-867e-ea7c9b27bad8",
        lat = 28.3575,
        lon = -81.5583,
        logoRes = R.drawable.logodhs,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "e957da41-3552-4cf6-b636-5babc5cbc4e5",
        parkFanPath = "v1/parks/north-america/united-states/orlando/disneys-hollywood-studios",
        entranceLat = 28.358206384456313,
        entranceLon = -81.55893619489166,
        officialAppName = "My Disney Experience",
        playStorePackage = "com.disney.wdw.android"
    ),
    MOVIE_PARK_GER(
        id = "movie_park_ger",
        displayName = "Movie Park Germany",
        entityId = "bb26f3ad-3cad-4565-81b1-1ced1ed802c4",
        lat = 51.6200,
        lon = 6.9723,
        logoRes = R.drawable.logomovieparkger,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "7b1d2346-363e-4a36-be23-5637fc6d508a",
        parkFanPath = "v1/parks/europe/germany/bottrop/movie-park-germany",
        entranceLat = 51.62088700427621,
        entranceLon = 6.9724571304016765,
        officialAppName = "Movie Park Germany",
        playStorePackage = "de.movieparkgermany.app"
    ),
    PLOPSA_DE(
        id = "plopsa_de",
        displayName = "Plopsaland Deutschland",
        entityId = "3ad67aac-0b97-4961-8aa8-c3b8d2350873",
        lat = 49.3183,
        lon = 8.2966,
        logoRes = R.drawable.logoplopsade,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "22489737-c1f7-4ac9-b79b-b664e5efd866",
        parkFanPath = "v1/parks/europe/germany/hassloch/plopsaland-deutschland",
        entranceLat = 49.31832558397654,
        entranceLon = 8.29878275384173,
        officialAppName = "Plopsaland Resort",
        playStorePackage = "com.plopsa.plopsalandresort"
    ),
    ANIMAL_KINGDOM(
        id = "dak",
        displayName = "Disney's Animal Kingdom",
        entityId = "1c84a229-8862-4648-9c71-378ddd2c7693",
        lat = 28.3553,
        lon = -81.5901,
        logoRes = R.drawable.logoanimalkingdom,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "e957da41-3552-4cf6-b636-5babc5cbc4e5",
        parkFanPath = "v1/parks/north-america/united-states/orlando/disneys-animal-kingdom-theme-park",
        officialAppName = "My Disney Experience",
        playStorePackage = "com.disney.wdw.android"
    ),
    UNIVERSAL_EPIC_UNIVERSE(
        id = "epic_universe",
        displayName = "Universal Epic Universe",
        entityId = "12dbb85b-265f-44e6-bccf-f1faa17211fc",
        lat = 28.4422,
        lon = -81.4490,
        logoRes = R.drawable.logoepicuniverse,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "89db5d43-c434-4097-b71f-f6869f495a22",
        parkFanPath = "v1/parks/north-america/united-states/orlando/universal-epic-universe",
        officialAppName = "Universal Orlando",
        playStorePackage = "com.universalstudios.orlandoresort"
    ),
    UNIVERSAL_STUDIOS_FLORIDA(
        id = "usf",
        displayName = "Universal Studios Florida",
        entityId = "eb3f4560-2383-4a36-9152-6b3e5ed6bc57",
        lat = 28.4750,
        lon = -81.4682,
        logoRes = R.drawable.logousf,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "89db5d43-c434-4097-b71f-f6869f495a22",
        parkFanPath = "v1/parks/north-america/united-states/orlando/universal-studios-florida",
        officialAppName = "Universal Orlando",
        playStorePackage = "com.universalstudios.orlandoresort"
    ),
    UNIVERSAL_ISLANDS_ADVENTURE(
        id = "islands_adventure",
        displayName = "Islands of Adventure",
        entityId = "267615cc-8943-4c2a-ae2c-5da728ca591f",
        lat = 28.4712,
        lon = -81.4725,
        logoRes = R.drawable.logoislandsadventure,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "89db5d43-c434-4097-b71f-f6869f495a22",
        parkFanPath = "v1/parks/north-america/united-states/orlando/universal-islands-of-adventure",
        entranceLat = 28.47219810316027,
        entranceLon = -81.4681163765032,
        officialAppName = "Universal Orlando",
        playStorePackage = "com.universalstudios.orlandoresort"
    ),
    SEAWORLD_ORLANDO(
        id = "seaworld_orl",
        displayName = "SeaWorld Orlando",
        entityId = "27d64dee-d85e-48dc-ad6d-8077445cd946",
        lat = 28.4116,
        lon = -81.4601,
        logoRes = R.drawable.logoseaworldorl,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "643e837e-b244-4663-8d3a-148c26ecba9c",
        parkFanPath = "v1/parks/north-america/united-states/orlando/seaworld-orlando",
        entranceLat = 28.41133220794211,
        entranceLon = -81.46332955023658,
        officialAppName = "SeaWorld",
        playStorePackage = "com.seaworld.mobile"
    ),
    PLOPSA_BELGIUM(
        id = "plopsa_belg",
        displayName = "Plopsaland Belgium",
        entityId = "f0ea9b9c-1ccb-4860-bfe6-b5aea7e4db2b",
        lat = 51.0804,
        lon = 2.5980,
        logoRes = R.drawable.logoplopsabelg,
        country = "COUNTRY_BELGIUM",
        timeZone = "Europe/Brussels",
        mapEntityId = "c0eddd5b-da82-4161-9a5f-2eb4ab5f82e7",
        parkFanPath = "v1/parks/europe/belgium/de-panne/plopsaland-belgium",
        entranceLat = 51.081385465909314,
        entranceLon = 2.6003659142003395,
        officialAppName = "Plopsaland Resort",
        playStorePackage = "com.plopsa.plopsalandresort"
    ),
    BUSCH_GARDENS_TAMPA(
        id = "bg_tampa",
        displayName = "Busch Gardens Tampa",
        entityId = "fc40c99a-be0a-42f4-a483-1e939db275c2",
        lat = 28.0373,
        lon = -82.4214,
        logoRes = R.drawable.logobuschgardenstampa,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "1d92560c-474f-4425-906d-e9dd2f2da6ca",
        parkFanPath = "v1/parks/north-america/united-states/tampa/busch-gardens-tampa",
        entranceLat = 28.033003482625233,
        entranceLon = -82.42164492597016,
        officialAppName = "Busch Gardens",
        playStorePackage = "com.buschgardens.mobile"
    ),
    ISLA_MAGICA(
        id = "isla_magica",
        displayName = "Isla Mágica",
        entityId = "isla_magica_internal", // Not used for ThemeParksWiki
        lat = 37.4080,
        lon = -5.9995,
        logoRes = R.drawable.logoim,
        country = "COUNTRY_SPAIN",
        mapEntityId = null,
        entranceLat = 37.405758016469434,
        entranceLon = -5.9995208529202975
    ),
    DOLLYWOOD(
        id = "dollywood",
        displayName = "Dollywood",
        entityId = "7502308a-de08-41a3-b997-961f8275ab3c",
        lat = 35.7953,
        lon = -83.5312,
        logoRes = R.drawable.logodollywood,
        country = "COUNTRY_USA",
        timeZone = "America/New_York",
        mapEntityId = "6c3cd0cc-57b5-431b-926c-2658e8104057",
        parkFanPath = "v1/parks/north-america/united-states/pigeon-forge/dollywood",
        entranceLat = 35.795871321496314,
        entranceLon = -83.53418036106562,
        officialAppName = "Dollywood",
        playStorePackage = "com.dollywood.parkguide"
    ),
    MIRABILANDIA(
        id = "mirabilandia",
        displayName = "Mirabilandia",
        entityId = "8bd6937c-71da-4c56-b780-600de69ba874",
        lat = 44.337805,
        lon = 12.263399,
        logoRes = R.drawable.mirabilandia,
        country = "COUNTRY_ITALY",
        timeZone = "Europe/Rome",
        mapEntityId = "d7d1b145-234d-4c30-91e9-e0638cc1e4d8",
        parkFanPath = "v1/parks/europe/italy/ravenna/mirabilandia",
        entranceLat = 44.33589510409886,
        entranceLon = 12.265502563128768,
        officialAppName = "Mirabilandia App",
        playStorePackage = "mirabilandia.app"
    ),
    BOBBEJAANLAND(
        id = "bobbejaanland",
        displayName = "Bobbejaanland",
        entityId = "b4c6ca41-1cf6-465b-9f65-aea736a308cb",
        lat = 51.1993,
        lon = 4.9015,
        logoRes = R.drawable.logobobbejaanland,
        country = "COUNTRY_BELGIUM",
        timeZone = "Europe/Brussels",
        mapEntityId = "7e95a960-dd7f-41a4-938c-4abe417c24f2",
        parkFanPath = "v1/parks/europe/belgium/kasterlee/bobbejaanland",
        entranceLat = 51.20069113153592,
        entranceLon = 4.903526464711836,
        officialAppName = "Bobbejaanland",
        playStorePackage = "be.bobbejaanland.app"
    ),
    ALTON_TOWERS(
        id = "altontowers",
        displayName = "Alton Towers",
        entityId = "0d8ea921-37b1-4a9a-b8ef-5b45afea847b",
        lat = 52.9874,
        lon = -1.8860,
        logoRes = R.drawable.logoaltontowers,
        country = "COUNTRY_UK",
        timeZone = "Europe/London",
        mapEntityId = "8e6bf2ae-77ac-403d-8e10-d7cd9b6c05d7",
        parkFanPath = "v1/parks/europe/united-kingdom/farley/alton-towers",
        entranceLat = 52.99099403570641,
        entranceLon = -1.8923025101691384,
        officialAppName = "Alton Towers",
        playStorePackage = "com.thrillseeker.altontowers"
    ),
    THORPE_PARK(
        id = "thorpe",
        displayName = "Thorpe Park",
        entityId = "b08d9272-d070-4580-9fcd-375270b191a7",
        lat = 51.4045,
        lon = -0.5147,
        logoRes = R.drawable.logothorpepark,
        country = "COUNTRY_UK",
        timeZone = "Europe/London",
        mapEntityId = "818f544a-38db-4255-b5db-6bf2cb39b7b3",
        parkFanPath = "v1/parks/europe/united-kingdom/chertsey/thorpe-park",
        entranceLat = 51.40547705474222,
        entranceLon = -0.5105545335530076,
        officialAppName = "Thorpe Park",
        playStorePackage = "io.attractions.thorpepark"
    ),
    CHESSINGTON(
        id = "chessington",
        displayName = "Chessington World of Adventures",
        entityId = "ae959d1f-9fcc-4aab-8063-71e641fa57f4",
        lat = 51.3478,
        lon = -0.3168,
        logoRes = R.drawable.logochessington,
        country = "COUNTRY_UK",
        timeZone = "Europe/London",
        mapEntityId = "c4307928-fc3c-47df-b976-305026751727",
        parkFanPath = "v1/parks/europe/united-kingdom/chessington/chessington-world-of-adventures",
        entranceLat = 51.34726687582271,
        entranceLon = -0.3190702887407448,
        officialAppName = "Chessington",
        playStorePackage = "thrillseeker.app.chessington"
    ),
    PAULTONS_PARK(
        id = "paultons",
        displayName = "Paultons Park",
        entityId = "6535c36f-ea51-4156-824e-f304b27fb1f6",
        lat = 50.9472,
        lon = -1.5522,
        logoRes = R.drawable.logopaultons,
        country = "COUNTRY_UK",
        timeZone = "Europe/London",
        mapEntityId = "bda7d2f4-6622-4f8f-80c6-a46986d73469",
        parkFanPath = "v1/parks/europe/united-kingdom/havant/paultons-park",
        entranceLat = 50.94846301549662,
        entranceLon = -1.5527930715553362,
        officialAppName = "Paultons Park",
        playStorePackage = "thrillseeker.app.paultons"
    ),
    BLACKPOOL(
        id = "blackpool",
        displayName = "Blackpool Pleasure Beach",
        entityId = "3782a489-b9ca-428f-8bb5-4de4fc38d815",
        lat = 53.7915,
        lon = -3.0558,
        logoRes = R.drawable.logoblackpool,
        country = "COUNTRY_UK",
        timeZone = "Europe/London",
        mapEntityId = "66fbd0d1-14dd-4f1a-bb18-5e0b7447f07d",
        parkFanPath = "v1/parks/europe/united-kingdom/blackpool/blackpool-pleasure-beach",
        entranceLat = 53.792489950467555,
        entranceLon = -3.0554393150184973,
        officialAppName = "Pleasure Beach Resort",
        playStorePackage = "com.bpb.pleasurebeach"
    ),
    TOVERLAND(
        id = "toverland",
        displayName = "Attractiepark Toverland",
        entityId = "c11ad942-8f5d-4642-862c-30d8b7a414e3",
        lat = 51.3971,
        lon = 5.9836,
        logoRes = R.drawable.logotoverland,
        country = "COUNTRY_NETHERLANDS",
        timeZone = "Europe/Amsterdam",
        mapEntityId = "c11ad942-8f5d-4642-862c-30d8b7a414e3",
        scheduleEntityId = "f4bd1a23-44f0-444b-a91c-8d24f6ec5b1f",
        parkFanPath = "v1/parks/europe/netherlands/sevenum/attractiepark-toverland",
        entranceLat = 51.397807419540165,
        entranceLon = 5.981991201502319,
        officialAppName = "Toverland",
        playStorePackage = "com.toverland.app"
    ),
    ENERGYLANDIA(
        id = "energylandia",
        displayName = "Energylandia",
        entityId = "d13baede-ab6d-419e-930a-ce7029a092e5",
        lat = 49.9972,
        lon = 19.4124,
        logoRes = R.drawable.logoenergylandia,
        country = "COUNTRY_POLAND",
        timeZone = "Europe/Warsaw",
        mapEntityId = "993e7c34-2947-4f3e-b886-10485ed7ce76",
        parkFanPath = "v1/parks/europe/poland/zator/energylandia",
        entranceLat = 49.99951392870472,
        entranceLon = 19.411229831531394,
        officialAppName = "Energylandia",
        playStorePackage = "com.energylandiamob"
    ),
    HEIDE_PARK(
        id = "heide",
        displayName = "Heide Park",
        entityId = "66e12a41-3a09-40cd-8f55-8d335d9d7d93",
        lat = 53.0249,
        lon = 9.8781,
        logoRes = R.drawable.logoheide,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "0976f1b8-5782-4cda-887f-dc1d537d8d6e",
        parkFanPath = "v1/parks/europe/germany/soltau/heide-park",
        entranceLat = 53.022471847279576,
        entranceLon = 9.87340545174535,
        officialAppName = "Heide Park Resort",
        playStorePackage = "de.heide_park.heidepark"
    ),
    HANSA_PARK(
        id = "hansa",
        displayName = "Hansa-Park",
        entityId = "5f28a518-dfb4-4650-a642-2d88c8e30d8e",
        lat = 54.0754,
        lon = 10.7797,
        logoRes = R.drawable.logohansa,
        country = "COUNTRY_GERMANY",
        timeZone = "Europe/Berlin",
        mapEntityId = "c3975a6c-bd4c-4757-9a24-e67047a56cde",
        parkFanPath = "v1/parks/europe/germany/sierksdorf/hansa-park",
        scheduleEntityId = "5f28a518-dfb4-4650-a642-2d88c8e30d8e",
        entranceLat = 54.074776514335916,
        entranceLon = 10.77788656592235,
        officialAppName = "Hansa-Park",
        playStorePackage = "de.evenmedia.hansa_park_webapp"
    ),
    BELLEWAERDE(
        id = "bellewaerde",
        displayName = "Bellewaerde",
        entityId = "164f3ee7-5fd7-47ac-addc-40b5e3e2b144",
        lat = 50.8468,
        lon = 2.9498,
        logoRes = R.drawable.logobellewaerde,
        country = "COUNTRY_BELGIUM",
        timeZone = "Europe/Brussels",
        mapEntityId = "85c5cdc5-95c3-4190-9a05-9707b634889d",
        parkFanPath = "v1/parks/europe/belgium/ieper/bellewaerde",
        scheduleEntityId = "164f3ee7-5fd7-47ac-addc-40b5e3e2b144",
        entranceLat = 50.84674555010662,
        entranceLon = 2.9504125700049846,
        officialAppName = "Bellewaerde",
        playStorePackage = "bellewaerde.appreciate.be.bellewaerde"
    ),
    LISEBERG(
        id = "liseberg",
        displayName = "Liseberg",
        entityId = "93142d7e-024a-4877-9c72-f8e904a37c0c",
        lat = 57.6946,
        lon = 11.9934,
        logoRes = R.drawable.logoliseberg,
        country = "COUNTRY_SWEDEN",
        timeZone = "Europe/Stockholm",
        mapEntityId = "b1387675-bb84-4eb4-aae6-af96d586c3d6",
        parkFanPath = "v1/parks/europe/sweden/gothenburg/liseberg",
        scheduleEntityId = "93142d7e-024a-4877-9c72-f8e904a37c0c",
        entranceLat = 57.696912334839205,
        entranceLon = 11.991050648815177,
        officialAppName = "Liseberg",
        playStorePackage = "se.liseberg.liseberg"
    ),
    CANADA_WONDERLAND(
        id = "canadaw",
        displayName = "Canada's Wonderland",
        entityId = "66f5d97a-a530-40bf-a712-a6317c96b06d",
        lat = 43.8430,
        lon = -79.5390,
        logoRes = R.drawable.logocanadaw,
        country = "COUNTRY_CANADA",
        timeZone = "America/Toronto",
        mapEntityId = "66f5d97a-a530-40bf-a712-a6317c96b06d",
        parkFanPath = "v1/parks/north-america/canada/vaughan/canadas-wonderland",
        scheduleEntityId = "66f5d97a-a530-40bf-a712-a6317c96b06d",
        entranceLat = 43.84296213431289,
        entranceLon = -79.5391034983289,
        officialAppName = "Canada's Wonderland",
        playStorePackage = "com.cedarfair.canadaswonderland"
    );

    val scheduleId: String get() = scheduleEntityId ?: entityId

    fun getCountryFlag(): String {
        return when (country) {
            "COUNTRY_SPAIN" -> "🇪🇸"
            "COUNTRY_FRANCE" -> "🇫🇷"
            "COUNTRY_GERMANY" -> "🇩🇪"
            "COUNTRY_NETHERLANDS" -> "🇳🇱"
            "COUNTRY_BELGIUM" -> "🇧🇪"
            "COUNTRY_SWEDEN" -> "🇸🇪"
            "COUNTRY_CANADA" -> "🇨🇦"
            "COUNTRY_ITALY" -> "🇮🇹"
            "COUNTRY_USA" -> "🇺🇸"
            "COUNTRY_UK" -> "🇬🇧"
            "COUNTRY_POLAND" -> "🇵🇱"
            else -> ""
        }
    }

    fun getPinnedIndex(rideName: String): Int {
        val upper = rideName.uppercase()
        return when (this) {
            CHESSINGTON -> {
                when {
                    upper.contains("MANDRILL MAYHEM") -> 0
                    upper.contains("VAMPIRE") -> 1
                    upper.contains("DRAGON'S FURY") || upper.contains("DRAGONS FURY") -> 2
                    upper.contains("KOBRA") -> 3
                    upper.contains("GRUFFALO") -> 4
                    upper.contains("TIGER ROCK") -> 5
                    upper.contains("CROC DROP") -> 6
                    upper.contains("RATTLESNAKE") -> 7
                    else -> -1
                }
            }
            PAULTONS_PARK -> {
                when {
                    upper.contains("VOLKIE") -> 0
                    upper.contains("COBRA") -> 1
                    upper.contains("STORM CHASER") -> 2
                    upper.contains("EDGE") -> 3
                    upper.contains("FARMYARD FLYER") || upper.contains("FARMHOUSE FLYER") -> 4
                    upper.contains("FLIGHT OF THE PTEROSAUR") -> 5
                    upper.contains("VELOCIRAPTOR") -> 6
                    upper.contains("BOULDER DASH") || upper.contains("PTEROSAUR RANGERS") -> 7
                    else -> -1
                }
            }
            BLACKPOOL -> {
                when {
                    upper.contains("BIG ONE") -> 0
                    upper.contains("ICON") || upper.contains("ENSO") || upper.contains("ENSŌ") -> 1
                    upper.contains("VALHALLA") -> 2
                    upper.contains("REVOLUTION") -> 3
                    upper.contains("INFUSION") -> 4
                    upper.contains("GRAND NATIONAL") -> 5
                    upper.contains("BIG DIPPER") -> 6
                    upper.contains("STEEPLECHASE") -> 7
                    else -> -1
                }
            }
            TOVERLAND -> {
                when {
                    upper.contains("FĒNIX") || upper.contains("FENIX") -> 0
                    upper.contains("TROY") -> 1
                    upper.contains("DWERVELKRING") || upper.contains("DWERVELKOLDER") || upper.contains("WERVELWIND") -> 2
                    upper.contains("MAXIMUS") || upper.contains("BLITZ BAHN") -> 3
                    upper.contains("BOOSTER BIKE") -> 4
                    upper.contains("MERLIN'S QUEST") || upper.contains("MERLINS QUEST") -> 5
                    upper.contains("DJENGU") -> 6
                    upper.contains("DRAGON FLIES") || upper.contains("DRAGONWATCH") -> 7
                    else -> -1
                }
            }
            THORPE_PARK -> {
                when {
                    upper.contains("HYPERIA") -> 0
                    upper.contains("STEALTH") -> 1
                    upper.contains("SWARM") -> 2
                    upper.contains("COLOSSUS") -> 3
                    upper.contains("SAW") -> 4
                    upper.contains("NEMESIS INFERNO") || upper.contains("INFERNO") -> 5
                    upper.contains("TIDAL WAVE") -> 6
                    upper.contains("SAMURAI") -> 7
                    else -> -1
                }
            }
            ALTON_TOWERS -> {
                when {
                    upper.contains("SMILER") -> 0
                    upper.contains("NEMESIS REBORN") || upper.contains("NEMESIS") -> 1
                    upper.contains("WICKER MAN") -> 2
                    upper.contains("OBLIVION") -> 3
                    upper.contains("RITA") -> 4
                    upper.contains("TH13TEEN") || upper.contains("THIRTEEN") -> 5
                    upper.contains("GALACTICA") -> 6
                    upper.contains("CURSE AT ALTON MANOR") || upper.contains("ALTON MANOR") -> 7
                    else -> -1
                }
            }
            WARNER -> {
                when {
                    upper.contains("GOTHAM CITY ESCAPE") || (upper.contains("BATMAN") && upper.contains("GOTHAM")) -> 0
                    upper.contains("SUPERMAN") -> 1
                    upper.contains("SHADOWS OF ARKHAM") || upper.contains("ARKHAM") -> 2
                    upper.contains("COASTER EXPRESS") || upper.contains("COASTER") -> 3
                    upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> 4
                    upper.contains("ENIGMA") -> 5
                    upper.contains("CORRECAMINOS") -> 6
                    upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> 7
                    else -> -1
                }
            }
            PORT_AVENTURA -> {
                when {
                    upper.contains("FURIUS BACO") || upper.contains("FURIUS") -> 0
                    upper.contains("SHAMBHALA") || upper.contains("SHAMABALA") -> 1
                    upper.contains("DRAGON KHAN") -> 2
                    upper.contains("UNCHARTED") -> 3
                    upper.contains("STAMPIDA") -> 4
                    upper.contains("TOMAHAWK") -> 5
                    upper.contains("HURAKAN CONDOR") || upper.contains("HURACAN CONDOR") || upper.contains("HURAKAN") -> 6
                    upper.contains("STREET MISSION") || upper.contains("MISSION") -> 7
                    else -> -1
                }
            }
            PAM -> {
                when {
                    upper.contains("ABISMO") -> 0
                    upper.contains("TORNADO") -> 1
                    upper.contains("TARÁNTULA") || upper.contains("TARANTULA") -> 2
                    upper.contains("LANZADERA") -> 3
                    upper.contains("TNT") || upper.contains("TREN DE LA MINA") -> 4
                    upper.contains("JUNGLA") -> 5
                    else -> -1
                }
            }
            FERRARI_LAND -> {
                when {
                    upper.contains("RED FORCE") && !upper.contains("JUNIOR") -> 0
                    upper.contains("FLYING DREAMS") -> 1
                    else -> -1
                }
            }
            EFTELING -> {
                when {
                    upper.contains("BARON 1898") -> 0
                    upper.contains("VLIEGENDE HOLLANDER") -> 1
                    upper.contains("SYMBOLICA") -> 2
                    upper.contains("DANSE MACABRE") -> 3
                    upper.contains("JORIS EN DE DRAAK") -> 4
                    upper.contains("PYTHON") -> 5
                    upper.contains("PAGODE") -> 6
                    upper.contains("DROOMVLUCHT") -> 7
                    else -> -1
                }
            }
            PHANTASIALAND -> {
                when {
                    upper.contains("TARON") -> 0
                    upper.contains("F.L.Y.") || upper.contains("FLY") -> 1
                    upper.contains("BLACK MAMBA") -> 2
                    upper.contains("TALOCAN") -> 3
                    upper.contains("COLORADO ADVENTURE") || (upper.contains("COLORADO") && upper.contains("ADVENTURE")) -> 4
                    upper.contains("CHIAPAS") -> 5
                    upper.contains("WINJA") && (upper.contains("FEAR") || upper.contains("FEAR")) -> 6
                    upper.contains("WINJA") && upper.contains("FORCE") -> 7
                    else -> -1
                }
            }
            DISNEYLAND_PARIS -> {
                when {
                    upper.contains("BIG THUNDER MOUNTAIN") -> 0
                    upper.contains("HYPERSPACE MOUNTAIN") || upper.contains("SPACE MOUNTAIN") -> 1
                    upper.contains("INDIANA JONES") -> 2
                    upper.contains("PIRATES OF THE CARIBBEAN") || upper.contains("PIRATAS") -> 3
                    upper.contains("PHANTAM MANOR") -> 4
                    upper.contains("PETER PAN") -> 5
                    upper.contains("SMALL WORLD") -> 6
                    else -> -1
                }
            }
            DISNEY_ADVENTURE_WORLD -> {
                when {
                    upper.contains("AVENGERS ASSEMBLE") || upper.contains("FLIGHT FORCE") -> 0
                    upper.contains("CRUSH") -> 1
                    upper.contains("TOWER OF TERROR") || upper.contains("TERROR") -> 2
                    upper.contains("FROZEN EVER AFTER") -> 3
                    else -> -1
                }
            }
            EUROPA_PARK -> {
                when {
                    upper.contains("VOLTRON") -> 0
                    upper.contains("SILVER STAR") -> 1
                    upper.contains("BLUE FIRE") -> 2
                    upper.contains("WODAN") -> 3
                    upper.contains("VOLETARIUM") -> 4
                    upper.contains("CAN CAN") || upper.contains("CANCAN") -> 5
                    upper.contains("ARTHUR") -> 6
                    upper.contains("PIRATEN IN BATAVIA") || upper.contains("PIRATAS") -> 7
                    else -> -1
                }
            }
            PARC_ASTERIX -> {
                when {
                    upper.contains("TOUTATIS") -> 0
                    upper.contains("TONNERRE") || upper.contains("ZEUS") -> 1
                    upper.contains("OZIRIS") || upper.contains("OSIRIS") -> 2
                    upper.contains("GOUDURIX") || upper.contains("JUSTFORKIX") -> 3
                    upper.contains("DÉFI DE CÉSAR") || upper.contains("DEFI DE CESAR") || upper.contains("CHALLENGE OF CAESAR") -> 4
                    upper.contains("DISCOBÉLIX") || upper.contains("DISCOBELIX") -> 5
                    upper.contains("PÉGASE") || upper.contains("PEGASE") || upper.contains("PEGASUS") -> 6
                    upper.contains("MENHIR EXPRESS") || (upper.contains("MENHIR") && !upper.contains("BEWARE")) -> 7
                    else -> -1
                }
            }
            WALIBI_RA -> {
                when {
                    upper.contains("MAHUKA") -> 0
                    upper.contains("MYSTIC") -> 1
                    upper.contains("TIMBER") -> 2
                    upper.contains("GENERATOR") -> 3
                    upper.contains("TOTEM") -> 4
                    else -> -1
                }
            }
            WALIBI_HOLLAND -> {
                when {
                    upper.contains("UNTAMED") -> 0
                    upper.contains("GOLIATH") -> 1
                    upper.contains("LOST GRAVITY") -> 2
                    upper.contains("YOY") && upper.contains("THRILL") -> 3
                    upper.contains("YOY") && upper.contains("CHILL") -> 4
                    upper.contains("YOY") -> 3
                    upper.contains("SPACE SHOT") -> 5
                    else -> -1
                }
            }
            WALIBI_BELGIUM -> {
                when {
                    upper.contains("KONDAA") -> 0
                    upper.contains("MECALODON") -> 1
                    upper.contains("PULSAR") -> 2
                    upper.contains("TURBINE") || upper.contains("PSYKE") -> 3
                    upper.contains("WEREWOLF") || upper.contains("LOUP-GAROU") -> 4
                    upper.contains("TIKI-WAKA") -> 5
                    upper.contains("TUTANKHAMON") -> 6
                    upper.contains("POPCORN REVENGE") -> 7
                    upper.contains("VAMPIRE") -> 8
                    else -> -1
                }
            }
            GARDALAND -> {
                when {
                    upper.contains("RAPTOR") -> 0
                    upper.contains("OBLIVION") -> 1
                    upper.contains("BLUE TORNADO") -> 2
                    upper.contains("SHAMAN") -> 3
                    upper.contains("WOLF LEGEND") -> 4
                    upper.contains("JUMANJI") && upper.contains("ADVENTURE") -> 5
                    upper.contains("MAMMUT") -> 6
                    upper.contains("CORSARI") -> 7
                    else -> -1
                }
            }
            UNIVERSAL_HOLLYWOOD -> {
                when {
                    upper.contains("HOLLYWOOD DRIFT") || (upper.contains("FAST") && upper.contains("FURIOUS")) -> 0
                    upper.contains("STUDIO TOUR") -> 1
                    upper.contains("HARRY POTTER") && upper.contains("FORBIDDEN JOURNEY") -> 2
                    upper.contains("MARIO KART") -> 3
                    upper.contains("JURASSIC WORLD") -> 4
                    upper.contains("MUMMY") -> 5
                    else -> -1
                }
            }
            SILVER_DOLLAR_CITY -> {
                when {
                    upper.contains("TIME TRAVELER") -> 0
                    upper.contains("OUTLAW RUN") -> 1
                    upper.contains("POWDERKEG") || (upper.contains("POWDER") && upper.contains("KEG")) -> 2
                    upper.contains("WILDFIRE") -> 3
                    upper.contains("FIRE IN THE HOLE") -> 4
                    upper.contains("MYSTIC RIVER FALLS") -> 5
                    upper.contains("MARVEL CAVE") -> 6
                    else -> -1
                }
            }
            DISNEYLAND_CALIFORNIA -> {
                when {
                    upper.contains("SPACE MOUNTAIN") -> 0
                    upper.contains("PIRATES OF THE CARIBBEAN") -> 1
                    upper.contains("INDIANA JONES") -> 2
                    upper.contains("HAUNTED MANSION") -> 3
                    upper.contains("BIG THUNDER MOUNTAIN") -> 4
                    upper.contains("RUNAWAY RAILWAY") -> 5
                    upper.contains("MATTERHORN BOBSLEDS") -> 6
                    upper.contains("RISE OF THE RESISTANCE") -> 7
                    else -> -1
                }
            }
            DISNEY_CALIFORNIA_ADVENTURE -> {
                when {
                    upper.contains("RADIATOR SPRINGS") -> 0
                    upper.contains("MISSION: BREAKOUT") || upper.contains("GUARDIANS OF THE GALAXY") -> 1
                    upper.contains("WEB SLINGERS") || (upper.contains("SPIDER") && upper.contains("MAN")) -> 2
                    upper.contains("INCREDICOASTER") -> 3
                    upper.contains("SOARIN") -> 4
                    upper.contains("TOY STORY") -> 5
                    upper.contains("PAL-A-ROUND") && upper.contains("SWINGING") -> 6
                    upper.contains("GRIZZLY RIVER") -> 7
                    else -> -1
                }
            }
            MOVIE_PARK_GER -> {
                when {
                    upper.contains("STAR TREK") -> 0
                    upper.contains("STUDIO TOUR") -> 1
                    upper.contains("VAN HELSING") -> 2
                    upper.contains("HIGH FALL") -> 3
                    upper.contains("AREA 51") -> 4
                    upper.contains("BANDIT") -> 5
                    upper.contains("EXCALIBUR") -> 6
                    upper.contains("TIME RIDERS") -> 7
                    else -> -1
                }
            }
            DMK -> {
                when {
                    upper.contains("TRON") -> 0
                    upper.contains("SEVEN DWARFS") -> 1
                    upper.contains("SPACE MOUNTAIN") -> 2
                    upper.contains("BIG THUNDER") -> 3
                    upper.contains("HAUNTED MANSION") -> 4
                    upper.contains("PIRATES") -> 5
                    upper.contains("PETER PAN") -> 6
                    upper.contains("TIANA") -> 7
                    else -> -1
                }
            }
            EPCOT -> {
                when {
                    upper.contains("COSMIC REWIND") -> 0
                    upper.contains("TEST TRACK") -> 1
                    upper.contains("SOARIN") -> 2
                    upper.contains("RATATOUILLE") -> 3
                    upper.contains("FROZEN EVER AFTER") -> 4
                    upper.contains("SPACESHIP EARTH") -> 5
                    upper.contains("MISSION") && upper.contains("SPACE") -> 6
                    else -> -1
                }
            }
            DHS -> {
                when {
                    upper.contains("RISE OF THE RESISTANCE") -> 0
                    upper.contains("TOWER OF TERROR") -> 1
                    upper.contains("SLINKY DOG DASH") -> 2
                    upper.contains("SMUGGLERS RUN") -> 3
                    upper.contains("RUNAWAY RAILWAY") -> 4
                    upper.contains("ROCK 'N' ROLLER COASTER") -> 5
                    upper.contains("TOY STORY MANIA") -> 6
                    upper.contains("STAR TOURS") -> 7
                    else -> -1
                }
            }
            ANIMAL_KINGDOM -> {
                when {
                    upper.contains("AVATAR FLIGHT OF PASSAGE") || (upper.contains("FLIGHT") && upper.contains("PASSAGE")) -> 0
                    upper.contains("EXPEDITION EVEREST") || upper.contains("EVEREST") -> 1
                    upper.contains("KILIMANJARO SAFARIS") || upper.contains("SAFARIS") -> 2
                    upper.contains("NA'VI RIVER JOURNEY") || upper.contains("NAVI RIVER") -> 3
                    upper.contains("KALI RIVER RAPIDS") || (upper.contains("KALI") && upper.contains("RAPIDS")) -> 4
                    else -> -1
                }
            }
            UNIVERSAL_EPIC_UNIVERSE -> {
                when {
                    upper.contains("STARDUST RACERS") -> 0
                    upper.contains("MARIO KART") && upper.contains("BOWSER") -> 1
                    upper.contains("HARRY POTTER") && upper.contains("MINISTRY") -> 2
                    upper.contains("HICCUP") && upper.contains("WING GLIDERS") -> 3
                    upper.contains("MONSTERS UNCHAINED") || upper.contains("FRANKENSTEIN") -> 4
                    else -> -1
                }
            }
            UNIVERSAL_STUDIOS_FLORIDA -> {
                when {
                    upper.contains("ESCAPE FROM GRINGOTTS") || upper.contains("GRINGOTTS") -> 0
                    upper.contains("REVENGE OF THE MUMMY") || (upper.contains("MUMMY") && !upper.contains("JURASSIC")) -> 1
                    upper.contains("TRANSFORMERS") -> 2
                    upper.contains("MEN IN BLACK") || upper.contains("ALIEN ATTACK") -> 3
                    upper.contains("E.T. ADVENTURE") || upper.contains("E.T.") -> 4
                    upper.contains("MINION MAYHEM") -> 5
                    upper.contains("VILLAIN-CON") || upper.contains("MINION BLAST") -> 6
                    upper.contains("SIMPSONS RIDE") -> 7
                    else -> -1
                }
            }
            UNIVERSAL_ISLANDS_ADVENTURE -> {
                when {
                    upper.contains("HAGRID") -> 0
                    upper.contains("JURASSIC WORLD") -> 1
                    upper.contains("VELOCICOASTER") -> 2
                    upper.contains("FORBIDDEN JOURNEY") -> 3
                    upper.contains("SPIDER-MAN") -> 4
                    upper.contains("INCREDIBLE HULK") -> 5
                    upper.contains("RIVER ADVENTURE") -> 6
                    upper.contains("REIGN OF KONG") || upper.contains("SKULL ISLAND") -> 7
                    else -> -1
                }
            }
            SEAWORLD_ORLANDO -> {
                when {
                    upper.contains("MAKO") -> 0
                    upper.contains("MANTA") -> 1
                    upper.contains("PIPELINE") -> 2
                    upper.contains("PENGUIN TREK") || upper.contains("PENGUIN") -> 3
                    upper.contains("ICE BREAKER") -> 4
                    else -> -1
                }
            }
            BUSCH_GARDENS_TAMPA -> {
                when {
                    upper.contains("IRON GWAZI") -> 0
                    upper.contains("SHEIKRA") -> 1
                    upper.contains("MONTU") -> 2
                    upper.contains("CHEETAH HUNT") -> 3
                    upper.contains("KUMBA") -> 4
                    upper.contains("TIGRIS") -> 5
                    upper.contains("COBRA'S CURSE") || upper.contains("COBRA") -> 6
                    upper.contains("PHOENIX RISING") -> 7
                    else -> -1
                }
            }
            ISLA_MAGICA -> {
                when {
                    upper.contains("JAGUAR") -> 0
                    upper.contains("DESAFÍO") || upper.contains("DESAFIO") -> 1
                    upper.contains("IGUAZÚ") || upper.contains("IGUAZU") -> 2
                    upper.contains("ORINOCO") -> 3
                    else -> -1
                }
            }
            DOLLYWOOD -> {
                when {
                    upper.contains("LIGHTNING ROD") -> 0
                    upper.contains("BIG BEAR MOUNTAIN") -> 1
                    upper.contains("THUNDERHEAD") -> 2
                    upper.contains("WILD EAGLE") -> 3
                    upper.contains("MYSTERY MINE") -> 4
                    upper.contains("FIRECHASER EXPRESS") -> 5
                    upper.contains("TENNESSEE TORNADO") -> 6
                    upper.contains("DRAGONFLIER") -> 7
                    upper.contains("DAREDEVIL FALLS") -> 8
                    upper.contains("BLAZING FURY") -> 9
                    else -> -1
                }
            }
            PLOPSA_BELGIUM -> {
                when {
                    upper.contains("RIDE TO HAPPINESS") -> 0
                    upper.contains("ANUBIS") -> 1
                    upper.contains("HEIDI") -> 2
                    upper.contains("SUPERSPLASH") -> 3
                    upper.contains("DINOSPLASH") -> 4
                    upper.contains("BIG WAVE") || upper.contains("GROTE GOLF") -> 5
                    upper.contains("BUMBA'S WORLD TRIP") || upper.contains("REIS MET BUMBA") -> 6
                    upper.contains("PLOP'S WOODS") || upper.contains("BOS VAN PLOP") -> 7
                    upper.contains("NACHTWACHT-FLYER") || upper.contains("NACHTWACHT FLYER") -> 8
                    upper.contains("DRAAK") || upper.contains("DRACONIS") -> 9
                    else -> -1
                }
            }
            PLOPSA_DE -> {
                when {
                    upper.contains("GEFORCE") -> 0
                    upper.contains("SKY SCREAM") -> 1
                    upper.contains("BIG WAVE") || upper.contains("GROSSE WELLE") || upper.contains("GROẞE WELLE") -> 2
                    upper.contains("DINO") -> 3
                    upper.contains("FREE FALL") || upper.contains("ANUBIS") -> 4
                    upper.contains("WICKIE SPLASH") || (upper.contains("WICKIE") && upper.contains("SPLASH")) -> 5
                    upper.contains("LIGHTHOUSE") -> 6
                    upper.contains("SPLASH BATTLE") || (upper.contains("SPLASH") && upper.contains("BATTLE")) -> 7
                    upper.contains("EXPRESS") || upper.contains("GREENVILLE") -> 8
                    upper.contains("SMURF") || upper.contains("SCHLUMPF") || upper.contains("GHOST") || upper.contains("FALKENSTEIN") -> 9
                    else -> -1
                }
            }
            MIRABILANDIA -> {
                when {
                    upper.contains("KATUN") -> 0
                    upper.contains("ISPEED") -> 1
                    upper.contains("DIVERTICAL") -> 2
                    upper.contains("DESMO RACE") -> 3
                    upper.contains("RESET") -> 4
                    upper.contains("MASTER THAI") -> 5
                    upper.contains("COLUMBIA") || upper.contains("OIL TOWER 1") || upper.contains("SPACE SHOT") -> 6
                    upper.contains("DISCOVERY") || upper.contains("OIL TOWER 2") || upper.contains("FREE FALL") -> 7
                    upper.contains("RARATONGA") -> 8
                    upper.contains("EL DORADO") -> 9
                    else -> -1
                }
            }
            BOBBEJAANLAND -> {
                when {
                    upper.contains("FURY") -> 0
                    upper.contains("TYPHOON") -> 1
                    upper.contains("SLEDGE HAMMER") -> 2
                    upper.contains("REVOLUTION") || upper.contains("MOUNT MARA") -> 3
                    upper.contains("AZTEK EXPRESS") -> 4
                    upper.contains("DREAMCATCHER") -> 5
                    upper.contains("BOB EXPRESS") -> 6
                    upper.contains("TERRA MAGMA") || upper.contains("INDIANA RIVER") -> 7
                    upper.contains("EL RIO") -> 8
                    upper.contains("SPEEDY BOB") -> 9
                    upper.contains("FORBIDDEN CAVES") -> 10
                    else -> -1
                }
            }
            ENERGYLANDIA -> {
                when {
                    upper.contains("ZADRA") -> 0
                    upper.contains("HYPERION") -> 1
                    upper.contains("ABYSSUS") -> 2
                    upper.contains("CHADRICK") || upper.contains("CHOCO CHIP") -> 3
                    upper.contains("SPEED") -> 4
                    upper.contains("MAYAN") -> 5
                    upper.contains("RFF DRAGON") || upper.contains("RMF DRAGON") || (upper.contains("DRAGON") && !upper.contains("ADVENTURE") && !upper.contains("DRAKEN")) -> 6
                    upper.contains("FORMULA") || upper.contains("FORMUŁA") -> 7
                    else -> -1
                }
            }
            HEIDE_PARK -> {
                when {
                    upper.contains("COLOSSOS") -> 0
                    upper.contains("FLUG DER DÄMONEN") || upper.contains("FLUG DER DAMONEN") -> 1
                    upper.contains("KRAKE") && !upper.contains("DESERT") -> 2
                    upper.contains("DESERT RACE") -> 3
                    upper.contains("BIG LOOP") -> 4
                    upper.contains("TOXIC GARDEN") || upper.contains("LIMIT") -> 5
                    upper.contains("GHOSTBUSTERS") -> 6
                    upper.contains("SCREAM") && !upper.contains("SCREAMIE") -> 7
                    else -> -1
                }
            }
            HANSA_PARK -> {
                when {
                    upper.contains("KÄRNAN") || upper.contains("KARNAN") || upper.contains("OATH OF KÄRNAN") || upper.contains("SCHWUR DES KÄRNAN") -> 0
                    upper.contains("NOVGOROD") || upper.contains("FLUCH VON NOVGOROD") || upper.contains("ESCAPE OF NOVGOROD") -> 1
                    upper.contains("HIGHLANDER") -> 2
                    upper.contains("NESSIE") -> 3
                    upper.contains("STÖRTEBEKER") || upper.contains("STORTEBEKER") -> 4
                    upper.contains("CRAZY MINE") -> 5
                    upper.contains("MIDGARD") || upper.contains("SCHLANGE VON MIDGARD") || upper.contains("MIDGARD SERPENT") -> 6
                    upper.contains("KÄRNAPULTEN") || upper.contains("KARNAPULTEN") -> 7
                    else -> -1
                }
            }
            BELLEWAERDE -> {
                when {
                    upper.contains("AMAZONIA") -> 0
                    upper.contains("HURACAN") -> 1
                    upper.contains("WAKALA") -> 2
                    upper.contains("BOOMERANG") -> 3
                    upper.contains("DAWSON DUEL") -> 4
                    upper.contains("SCREAMING EAGLE") -> 5
                    upper.contains("BENGAL RAPID RIVER") -> 6
                    upper.contains("RIVER SPLASH") || upper.contains("NIAGARA") || upper.contains("RIO DO CAFÉ") -> 7
                    else -> -1
                }
            }
            LISEBERG -> {
                when {
                    upper.contains("HELIX") -> 0
                    upper.contains("BALDER") && !upper.contains("RABALDER") -> 1
                    upper.contains("VALKYRIA") -> 2
                    upper.contains("LISEBERGBANAN") -> 3
                    upper.contains("ATMOSFEAR") -> 4
                    upper.contains("LUNA") -> 5
                    upper.contains("MECHANICA") -> 6
                    upper.contains("LOKE") -> 7
                    else -> -1
                }
            }
            CANADA_WONDERLAND -> {
                when {
                    upper.contains("LEVIATHAN") -> 0
                    upper.contains("BEHEMOTH") -> 1
                    upper.contains("YUKON STRIKER") -> 2
                    upper.contains("ALPENFURY") -> 3
                    upper.contains("VORTEX") -> 4
                    upper.contains("GUARDIAN") -> 5
                    upper.contains("BACKLOT STUNT") -> 6
                    upper.contains("DROP TOWER") -> 7
                    else -> -1
                }
            }
        }
    }

    fun getEmojiForRide(rideName: String): String {
        val upper = rideName.uppercase()
        return when (this) {
            CHESSINGTON -> {
                when {
                    upper.contains("MANDRILL") -> "🐒"
                    upper.contains("VAMPIRE") -> "🦇"
                    upper.contains("DRAGON") -> "🐉"
                    upper.contains("KOBRA") -> "🐍"
                    upper.contains("GRUFFALO") -> "🐻"
                    upper.contains("TIGER") -> "🐯"
                    upper.contains("CROC") -> "🐊"
                    upper.contains("RATTLESNAKE") -> "🐍"
                    upper.contains("ZUFARI") -> "🦒"
                    upper.contains("JUMANJI") || upper.contains("OSTRICH") || upper.contains("MAMBA") -> "🌴"
                    else -> "🎢"
                }
            }
            PAULTONS_PARK -> {
                when {
                    upper.contains("COBRA") -> "🐍"
                    upper.contains("STORM") -> "🌪️"
                    upper.contains("EDGE") -> "🛸"
                    upper.contains("PTEROSAUR") || upper.contains("VELOCIRAPTOR") || upper.contains("DINO") -> "🦖"
                    upper.contains("FLYER") || upper.contains("FLIGHT") -> "✈️"
                    upper.contains("WATER") || upper.contains("SPLASH") || upper.contains("FALLS") -> "🌊"
                    else -> "🎢"
                }
            }
            BLACKPOOL -> {
                when {
                    upper.contains("BIG ONE") -> "🎢"
                    upper.contains("ICON") || upper.contains("ENSO") -> "⚡"
                    upper.contains("VALHALLA") || upper.contains("RIVER") || upper.contains("SPLASH") -> "🌊"
                    upper.contains("NICKELODEON") || upper.contains("SPONGEBOB") || upper.contains("RUGRATS") || upper.contains("DORA") -> "🧽"
                    upper.contains("AVATAR") -> "🌪️"
                    upper.contains("WALLACE") || upper.contains("GHOST") -> "👻"
                    upper.contains("RED ARROWS") || upper.contains("SKYFORCE") || upper.contains("FLYING") -> "✈️"
                    else -> "🎢"
                }
            }
            TOVERLAND -> {
                when {
                    upper.contains("FENIX") || upper.contains("FĒNIX") -> "🦅"
                    upper.contains("TROY") -> "🐴"
                    upper.contains("BOOSTER") || upper.contains("BLITZ") -> "🏍️"
                    upper.contains("DJENGU") || upper.contains("ZORK") || upper.contains("RIVER") || upper.contains("SPLASH") -> "🌊"
                    upper.contains("WERVELWIND") || upper.contains("DWERVEL") -> "🌪️"
                    upper.contains("MERLIN") || upper.contains("TOVER") || upper.contains("MAGISCHE") -> "🧙‍♂️"
                    upper.contains("DRAGON") || upper.contains("DRAK") -> "🐉"
                    else -> "🎢"
                }
            }
            THORPE_PARK -> {
                when {
                    upper.contains("HYPERIA") -> "✨"
                    upper.contains("STEALTH") -> "🚀"
                    upper.contains("SWARM") -> "🐝"
                    upper.contains("COLOSSUS") -> "🔄"
                    upper.contains("SAW") -> "🪚"
                    upper.contains("INFERNO") -> "🌋"
                    upper.contains("TIDAL WAVE") -> "🌊"
                    upper.contains("SAMURAI") -> "⚔️"
                    upper.contains("DOBBLE") || upper.contains("TEA") || upper.contains("TEACUP") -> "☕"
                    else -> "🎢"
                }
            }
            ALTON_TOWERS -> {
                when {
                    upper.contains("SMILER") -> "🙃"
                    upper.contains("NEMESIS") -> "👽"
                    upper.contains("WICKER MAN") -> "🪵"
                    upper.contains("OBLIVION") -> "🕳️"
                    upper.contains("RITA") -> "🚀"
                    upper.contains("TH13TEEN") -> "🌲"
                    upper.contains("GALACTICA") -> "🛸"
                    upper.contains("CURSE") || upper.contains("MANOR") -> "👻"
                    else -> "🎢"
                }
            }
            WARNER -> {
                when {
                    upper.contains("BATMAN") || upper.contains("GOTHAM") -> "🦇"
                    upper.contains("SUPERMAN") -> "🦸"
                    upper.contains("COASTER EXPRESS") || upper.contains("COASTER") -> "🎢"
                    upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> "🎭"
                    upper.contains("ENIGMA") -> "💥"
                    upper.contains("CORRECAMINOS") -> "🐦"
                    upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> "🐱"
                    upper.contains("SCOOBY") -> "🐶"
                    upper.contains("FROZEN") -> "❄️"
                    upper.contains("YOGUI") -> "🐻"
                    upper.contains("BUGS") || upper.contains("LOLA") || upper.contains("CONEJO") -> "🐰"
                    upper.contains("DAFFY") || upper.contains("PATO") -> "🦆"
                    upper.contains("SILVESTRE") -> "🐱"
                    upper.contains("TWEETY") || upper.contains("PIOLIN") || upper.contains("PIOLÍN") -> "🐥"
                    upper.contains("DIABLO") || upper.contains("TASMANIA") -> "🌪️"
                    
                    // --- HSN Passages ---
                    upper.contains("WARREN") || upper.contains("EXPEDIENTES") -> "🏚️"
                    upper.contains("MONJA") -> "✝️"
                    upper.contains("IT EXPERIENCE") -> "🎈"
                    upper.contains("CRIME ALLEY") -> "🤡"
                    upper.contains("ARKHAM") -> "🧟"
                    upper.contains("LLORONA") -> "🕯️"
                    upper.contains("HUNT CLUB") -> "🏹"
                    upper.contains("SLASHER") -> "🔪"
                    upper.contains("MALDICIÓN") || upper.contains("MALDICION") -> "💀"
                    
                    upper.contains("RAPIDOS") || upper.contains("RÁPIDOS") || upper.contains("ACME") || upper.contains("RIO BRAVO") || upper.contains("RÍO BRAVO") || upper.contains("TRONCOS") -> "🌊"
                    upper.contains("SILLAS") -> "🪑"
                    upper.contains("COCHES") || upper.contains("CAR") -> "🚗"
                    upper.contains("CINE") || upper.contains("TEATRO") || upper.contains("SHOW") -> "🎬"
                    
                    else -> "🎢"
                }
            }
            PORT_AVENTURA -> {
                when {
                    upper.contains("FURIUS BACO") || upper.contains("FURIUS") -> "🍷"
                    upper.contains("SHAMBHALA") || upper.contains("SHAMABALA") -> "🏔️"
                    upper.contains("DRAGON KHAN") || upper.contains("DRAGON") -> "🐉"
                    upper.contains("UNCHARTED") -> "🗺️"
                    upper.contains("STAMPIDA") -> "🐂"
                    upper.contains("TOMAHAWK") -> "🪓"
                    upper.contains("HURAKAN CONDOR") || upper.contains("HURACAN CONDOR") || upper.contains("HURAKAN") -> "🦅"
                    upper.contains("STREET MISSION") || upper.contains("MISSION") -> "🕵️"
                    upper.contains("EL DIABLO") || upper.contains("DIABLO") -> "🚂"
                    upper.contains("CANYON") || upper.contains("RAPIDS") || upper.contains("TUTUKI") || upper.contains("SPLASH") || upper.contains("SILVER RIVER") || upper.contains("CANOAS") -> "🌊"
                    upper.contains("TEA CUP") || upper.contains("TAZAS") -> "☕"
                    upper.contains("CAROUSEL") || upper.contains("CARRUSEL") -> "🎠"
                    upper.contains("SERPIENTE") || upper.contains("SNAKE") -> "🐍"
                    upper.contains("COCO PILOTO") -> "✈️"
                    upper.contains("MARIPOSAS") -> "🦋"
                    upper.contains("ANGKOR") -> "⛵"
                    else -> "🎢"
                }
            }
            PAM -> {
                when {
                    upper.contains("ABISMO") -> "🎢"
                    upper.contains("TORNADO") -> "🌪️"
                    upper.contains("TARÁNTULA") || upper.contains("TARANTULA") -> "🕷️"
                    upper.contains("LANZADERA") -> "🚀"
                    upper.contains("TNT") || upper.contains("TREN DE LA MINA") -> "🚂"
                    upper.contains("JUNGLA") -> "🌴"
                    upper.contains("CARRUSEL") -> "🎠"
                    upper.contains("AVIÓN") || upper.contains("AVION") -> "✈️"
                    upper.contains("RÁPIDOS") || upper.contains("RAPIDOS") || upper.contains("FIORDOS") || upper.contains("ASERRADERO") || upper.contains("ASERADERO") -> "🌊"
                    upper.contains("STAR FLYER") || upper.contains("SILLAS") -> "🪑"
                    upper.contains("ZEPPELIN") -> "🎈"
                    upper.contains("CHOQUE") || upper.contains("AUTOS") -> "🚗"
                    upper.contains("SIMULADOR") || upper.contains("SPLATTER") -> "🎮"
                    upper.contains("PATRULLA CANINA") || upper.contains("CHASE") || upper.contains("MARSHALL") -> "🐶"
                    upper.contains("BOB ESPONJA") -> "🧽"
                    upper.contains("DORA") -> "🎒"
                    else -> "🎢"
                }
            }
            FERRARI_LAND -> {
                when {
                    upper.contains("RED FORCE") && !upper.contains("JUNIOR") -> "🏎️"
                    upper.contains("FLYING DREAMS") -> "✈️"
                    upper.contains("JUNIOR") -> "🧒"
                    upper.contains("MARANELLO") -> "🏁"
                    upper.contains("CHAMPIONS") -> "🏆"
                    upper.contains("GEARS") || upper.contains("PISTONS") -> "⚙️"
                    upper.contains("TOWER") || upper.contains("THRUST") || upper.contains("FALL") -> "🗼"
                    else -> "🎢"
                }
            }
            EFTELING -> {
                when {
                    upper.contains("BARON 1898") -> "🪙"
                    upper.contains("VLIEGENDE HOLLANDER") -> "⛵"
                    upper.contains("SYMBOLICA") -> "🏰"
                    upper.contains("DANSE MACABRE") -> "🎻"
                    upper.contains("JORIS EN DE DRAAK") -> "🐉"
                    upper.contains("PYTHON") -> "🐍"
                    upper.contains("PAGODE") -> "🏮"
                    upper.contains("DROOMVLUCHT") -> "🧚"
                    upper.contains("MAX & MORITZ") || upper.contains("MAX EN MORITZ") -> "👦"
                    upper.contains("CAROUSEL") || upper.contains("CARRUSEL") || upper.contains("CARROUSEL") -> "🎠"
                    upper.contains("PIRANA") || upper.contains("PIRAÑA") -> "🌊"
                    upper.contains("VILLA VOLTA") -> "🏚️"
                    upper.contains("FATA MORGANA") -> "🕌"
                    upper.contains("BOB") -> "🛷"
                    upper.contains("SIROCCO") -> "🌀"
                    upper.contains("MONORAIL") -> "🚝"
                    upper.contains("NEST") -> "🪺"
                    upper.contains("HALVE MAEN") -> "🚢"
                    upper.contains("CARNAVAL") -> "🤡"
                    else -> "🎢"
                }
            }
            PHANTASIALAND -> {
                when {
                    upper.contains("TARON") -> "🐉"
                    upper.contains("F.L.Y.") || upper.contains("FLY") -> "🦅"
                    upper.contains("BLACK MAMBA") -> "🐍"
                    upper.contains("TALOCAN") -> "🔥"
                    upper.contains("COLORADO") -> "🚂"
                    upper.contains("CHIAPAS") -> "🌊"
                    upper.contains("WINJA") -> "🌀"
                    upper.contains("MYSTERY CASTLE") || upper.contains("CASTLE") -> "🏰"
                    upper.contains("RIVER QUEST") || upper.contains("QUEST") || upper.contains("RIVER") -> "🌊"
                    upper.contains("MAUS") || upper.contains("CHOCOLAT") -> "🐭"
                    upper.contains("GEISTER") || upper.contains("RIKSCHA") -> "👻"
                    upper.contains("FENG JU") || upper.contains("PALACE") -> "⛩️"
                    upper.contains("RAIK") -> "⏱️"
                    upper.contains("CRAZY BATS") || upper.contains("BATS") -> "🦇"
                    upper.contains("CAROUSEL") || upper.contains("CARRUSEL") || upper.contains("WELLENFLUG") -> "🎠"
                    upper.contains("TIKAL") -> "🗼"
                    upper.contains("TITTLE TATTLE") -> "🌲"
                    else -> "🎢"
                }
            }
            DISNEYLAND_PARIS -> {
                when {
                    upper.contains("BIG THUNDER MOUNTAIN") -> "🏔️"
                    upper.contains("HYPERSPACE MOUNTAIN") || upper.contains("SPACE MOUNTAIN") -> "🚀"
                    upper.contains("INDIANA JONES") -> "🤠"
                    upper.contains("PIRATES OF THE CARIBBEAN") || upper.contains("PIRATAS") -> "🏴‍☠️"
                    upper.contains("PHANTOM MANOR") -> "👻"
                    upper.contains("PETER PAN") -> "🧚"
                    upper.contains("SMALL WORLD") -> "🌎"
                    upper.contains("BUZZ LIGHTYEAR") || upper.contains("LASER") -> "🔫"
                    upper.contains("ORBITRON") -> "🪐"
                    upper.contains("STAR TOURS") -> "🌟"
                    upper.contains("CASEY JR") -> "🚂"
                    upper.contains("DUMBO") -> "🐘"
                    upper.contains("AUTOPIA") -> "🚗"
                    upper.contains("CAROUSEL") || upper.contains("CARRUSEL") -> "🎠"
                    upper.contains("TAZAS") || upper.contains("CUPS") -> "☕"
                    upper.contains("PINOCCHIO") || upper.contains("PINOCHO") -> "🤥"
                    upper.contains("BLANCA NIEVES") || upper.contains("SNOW WHITE") -> "🍎"
                    else -> "🎢"
                }
            }
            DISNEY_ADVENTURE_WORLD -> {
                when {
                    upper.contains("FLIGHT FORCE") || upper.contains("AVENGERS") -> "🦸"
                    upper.contains("CRUSH") -> "🐢"
                    upper.contains("TOWER OF TERROR") || upper.contains("TERROR") -> "🏨"
                    upper.contains("FROZEN") -> "❄️"
                    upper.contains("WEB SLINGERS") || upper.contains("SPIDER") -> "🕷️"
                    upper.contains("RATATOUILLE") -> "🐭"
                    upper.contains("RC RACER") -> "🏎️"
                    upper.contains("SLINKY") -> "🐶"
                    upper.contains("PARACHUTE") -> "🪂"
                    upper.contains("CARS") -> "🚗"
                    upper.contains("FLYING CARPETS") || upper.contains("TAPIS") -> "🧞"
                    else -> "🎢"
                }
            }
            EUROPA_PARK -> {
                when {
                    upper.contains("VOLTRON") -> "⚡"
                    upper.contains("SILVER STAR") -> "🏎️"
                    upper.contains("BLUE FIRE") -> "🔥"
                    upper.contains("WODAN") -> "🪵"
                    upper.contains("VOLETARIUM") -> "✈️"
                    upper.contains("CAN CAN") || upper.contains("CANCAN") -> "💃"
                    upper.contains("ARTHUR") -> "🍄"
                    upper.contains("PIRATEN") || upper.contains("BATAVIA") -> "🏴‍☠️"
                    upper.contains("EURO-MIR") -> "🛰️"
                    upper.contains("POSEIDON") -> "🔱"
                    upper.contains("MATTERHORN") -> "❄️"
                    upper.contains("ATLANTICA") -> "🚢"
                    upper.contains("RAFTING") -> "🌊"
                    upper.contains("WILDWASSERBAHN") -> "🛶"
                    upper.contains("BOBBAHN") -> "🛷"
                    upper.contains("ALPENEXPRESS") -> "🏔️"
                    upper.contains("PEGASUS") -> "🎠"
                    upper.contains("SNORRI") -> "🐙"
                    upper.contains("CURSE") || upper.contains("KASSANDRA") -> "🔮"
                    upper.contains("GEISTERSCHLOSS") -> "👻"
                    upper.contains("VOLO DA VINCI") -> "🚲"
                    upper.contains("SILVERSTONE") -> "🏁"
                    else -> "🎢"
                }
            }
            PARC_ASTERIX -> {
                when {
                    upper.contains("TOUTATIS") -> "⚡"
                    upper.contains("OZIRIS") || upper.contains("OSIRIS") -> "🦅"
                    upper.contains("TONNERRE") || upper.contains("ZEUS") -> "⛈️"
                    upper.contains("PÉGASE") || upper.contains("PEGASE") || upper.contains("PEGASUS") -> "🐎"
                    upper.contains("TRACE DU HOURRA") || upper.contains("HOURRA") || upper.contains("HURRA") -> "🛷"
                    upper.contains("GOUDURIX") || upper.contains("JUSTFORKIX") -> "🎢"
                    upper.contains("MENHIR") -> "🗿"
                    upper.contains("ROMUS") || upper.contains("ROMULUS") -> "🌊"
                    upper.contains("GRAND SPLATCH") || upper.contains("PIRATE'S REVENGE") -> "💧"
                    upper.contains("OXYGÉNARIUM") || upper.contains("OXYGENARIUM") -> "🌀"
                    upper.contains("CHAISE") || upper.contains("CHAIR") -> "🪑"
                    upper.contains("CHEVAL DE TROIE") || upper.contains("TROJAN") -> "🐴"
                    upper.contains("AÉRODYNAMIX") -> "🚲"
                    upper.contains("ENIGMATIX") -> "🗼"
                    upper.contains("LAVOMATIX") || upper.contains("LAUNDROMATIX") -> "🧺"
                    upper.contains("HYDROLIX") -> "🚣"
                    upper.contains("ETAMINE") -> "🥣"
                    upper.contains("DRAKKARS") || upper.contains("DRAGON SHIP") -> "⛵"
                    upper.contains("ESPIONS") || upper.contains("SPIES") -> "🕵️"
                    upper.contains("CROISIÈRES") || upper.contains("EKONOMIKRISIS") -> "🛳️"
                    upper.contains("CÉSAR") || upper.contains("CAESAR") -> "🏛️"
                    upper.contains("DISCOB") -> "🥏"
                    upper.contains("CATACOMB") -> "🪦"
                    upper.contains("ANUBIS") -> "🧟"
                    upper.contains("POMPEII") || upper.contains("POMPÉI") -> "🌋"
                    upper.contains("TOMB") -> "🏺"
                    upper.contains("FOREST") -> "🌲"
                    upper.contains("ICE RINK") || upper.contains("PATINAGE") -> "❄️"
                    upper.contains("ENCHANTING GARDENS") || upper.contains("CHRISTMAS") || upper.contains("NOËL") || upper.contains("NOEL") -> "🎅"
                    else -> "🎢"
                }
            }
            WALIBI_RA -> {
                when {
                    upper.contains("MAHUKA") -> "🎢"
                    upper.contains("MYSTIC") -> "🧙"
                    upper.contains("TIMBER") -> "🪵"
                    upper.contains("GENERATOR") -> "⚡"
                    upper.contains("TOTEM") -> "🗼"
                    upper.contains("AIRBOAT") -> "🚤"
                    upper.contains("HURRICANE") -> "🌀"
                    upper.contains("BAMBOOZ") -> "🐼"
                    upper.contains("TAM TAM") -> "🛶"
                    upper.contains("GOLD RIVER") || upper.contains("SURF MUSIC") || upper.contains("ACUÁTICA") -> "🌊"
                    upper.contains("W.A.B") -> "🎸"
                    upper.contains("CONCERT'O") -> "🎺"
                    upper.contains("ROCKIN' TUG") -> "🚢"
                    upper.contains("TIKI") -> "🗿"
                    upper.contains("BALLOON") -> "🎈"
                    upper.contains("ROAD") || upper.contains("VOLANTIX") -> "🚗"
                    upper.contains("MONORAIL") -> "🚝"
                    else -> "🎢"
                }
            }
            WALIBI_HOLLAND -> {
                when {
                    upper.contains("UNTAMED") -> "🎢"
                    upper.contains("GOLIATH") -> "🎢"
                    upper.contains("LOST GRAVITY") -> "🎢"
                    upper.contains("XPRESS") || upper.contains("PLATFORM 13") -> "🎢"
                    upper.contains("SPEED OF SOUND") -> "🎢"
                    upper.contains("YOY") -> "🎢"
                    upper.contains("CONDOR") -> "🎢"
                    upper.contains("SPACE SHOT") -> "🗼"
                    upper.contains("G-FORCE") || upper.contains("ENTERPRISE") -> "🎡"
                    upper.contains("EAT MY DUST") || upper.contains("DRAKO") -> "🎢"
                    upper.contains("CRAZY RIVER") || upper.contains("RIO GRANDE") -> "🌊"
                    upper.contains("CASTLE") -> "🏰"
                    upper.contains("BLAST") -> "💥"
                    upper.contains("SWING") -> "🪑"
                    upper.contains("TEA") || upper.contains("TE") -> "☕"
                    upper.contains("ROUE") || upper.contains("NORIA") -> "🎡"
                    upper.contains("FLIGHT") || upper.contains("AVIONES") -> "✈️"
                    upper.contains("BUBBLE") || upper.contains("GLOBOS") -> "🎈"
                    upper.contains("ZENITH") -> "🗼"
                    upper.contains("HAUNTED") -> "👻"
                    else -> "🎢"
                }
            }
            WALIBI_BELGIUM -> {
                when {
                    upper.contains("KONDAA") -> "🐉"
                    upper.contains("MECALODON") -> "🦈"
                    upper.contains("PULSAR") -> "⚡"
                    upper.contains("TIKI-WAKA") -> "🗿"
                    upper.contains("TUTANKHAMON") -> "🏺"
                    upper.contains("POPCORN REVENGE") -> "🍿"
                    upper.contains("VAMPIRE") -> "🧛"
                    upper.contains("PSYKE") || upper.contains("PSYKÉ") || upper.contains("TURBINE") -> "🌀"
                    upper.contains("WEREWOLF") || upper.contains("LOUP-GAROU") -> "🐺"
                    upper.contains("CALAMITY MINE") -> "🚂"
                    upper.contains("RADJA RIVER") || upper.contains("FLASH BACK") || upper.contains("FLASH-BACK") -> "🌊"
                    upper.contains("DALTON TERROR") -> "🗼"
                    upper.contains("BUZZSAW") -> "🪚"
                    upper.contains("COBRA") -> "🐍"
                    upper.contains("OCTOPUS") -> "🐙"
                    upper.contains("GRANDE ROUE") -> "🎡"
                    upper.contains("FUN PILOT") -> "✈️"
                    else -> "🎢"
                }
            }
            GARDALAND -> {
                when {
                    upper.contains("OBLIVION") || upper.contains("RAPTOR") || upper.contains("BLUE TORNADO") || upper.contains("SHAMAN") || upper.contains("WOLF LEGEND") -> "🎢"
                    upper.contains("JUMANJI") || upper.contains("CORSARI") -> "🗿"
                    upper.contains("MAMMUT") -> "🚂"
                    upper.contains("FUGA") || upper.contains("ATLANTIDE") || upper.contains("COLORADO") || upper.contains("RAPIDS") -> "🌊"
                    upper.contains("SPACE VERTIGO") -> "🗼"
                    upper.contains("KUNG FU PANDA") -> "🐼"
                    upper.contains("CINEMA") -> "🎬"
                    upper.contains("ORTOBRUCO") -> "🐛"
                    upper.contains("VOLAPLANO") || upper.contains("PILOTA") -> "✈️"
                    upper.contains("DOREMISOLAS") -> "🚜"
                    upper.contains("PETER PAN") || upper.contains("PIRATI") -> "🚢"
                    upper.contains("PEPPA") -> "🐷"
                    upper.contains("TRENINO") -> "🚂"
                    upper.contains("MONGOLFIERA") -> "🎈"
                    else -> "🎢"
                }
            }
            UNIVERSAL_HOLLYWOOD -> {
                when {
                    upper.contains("HOLLYWOOD DRIFT") || (upper.contains("FAST") && upper.contains("FURIOUS")) -> "🏎️"
                    upper.contains("STUDIO TOUR") -> "🚌"
                    upper.contains("HARRY POTTER") || upper.contains("HOGWARTS") || upper.contains("HIPPOGRIFF") -> "🪄"
                    upper.contains("MARIO KART") || upper.contains("BOWSER") -> "🏎️"
                    upper.contains("JURASSIC WORLD") || upper.contains("DINO") -> "🦖"
                    upper.contains("MUMMY") -> "⚖️"
                    upper.contains("SIMPSONS") -> "🍩"
                    upper.contains("TRANSFORMERS") -> "🤖"
                    upper.contains("MINION") -> "🍌"
                    upper.contains("SECRET LIFE OF PETS") || upper.contains("PETS") -> "🐶"
                    upper.contains("SILLY SWIRLY") -> "🍭"
                    else -> "🎢"
                }
            }
            SILVER_DOLLAR_CITY -> {
                when {
                    upper.contains("TIME TRAVELER") -> "⌛"
                    upper.contains("OUTLAW RUN") -> "🤠"
                    upper.contains("POWDERKEG") || upper.contains("POWDER") -> "🧨"
                    upper.contains("WILDFIRE") -> "🔥"
                    upper.contains("FIRE IN THE HOLE") || upper.contains("FIRE") -> "🚒"
                    upper.contains("MYSTIC RIVER FALLS") || upper.contains("RIVER") || upper.contains("PLUNGE") || upper.contains("BLAST") -> "🌊"
                    upper.contains("MARVEL CAVE") || upper.contains("CAVE") -> "🦇"
                    upper.contains("THUNDERATION") -> "🚂"
                    upper.contains("GIANT BARN SWING") || upper.contains("SWING") -> "🪑"
                    upper.contains("STEAM TRAIN") -> "🚂"
                    upper.contains("FLOODED MINE") -> "💎"
                    upper.contains("GRAND EXPOSITION") -> "🎢"
                    upper.contains("TEA PARTY") -> "☕"
                    upper.contains("HAPPY FROGS") -> "🐸"
                    upper.contains("WAVE CAROUSEL") -> "🎠"
                    upper.contains("ELECTRO SPIN") -> "🌀"
                    upper.contains("GALLEON") -> "🚢"
                    upper.contains("REGATTA") -> "⛵"
                    upper.contains("WONDER") -> "🦋"
                    upper.contains("LADYBUGS") -> "🐞"
                    upper.contains("ELEPHANT") -> "🐘"
                    upper.contains("DOGS") -> "🐶"
                    upper.contains("FRENZY") -> "🚑"
                    upper.contains("SILOS") -> "🌾"
                    upper.contains("FIREHOUSE PLAY PLACE") -> "🏠"
                    upper.contains("HUGO & MARY") -> "🎠"
                    upper.contains("GRANDFATHER'S MANSION") -> "🏚️"
                    else -> "🎢"
                }
            }
            DISNEYLAND_CALIFORNIA -> {
                when {
                    upper.contains("SPACE MOUNTAIN") -> "🚀"
                    upper.contains("PIRATES OF THE CARIBBEAN") -> "🏴‍☠️"
                    upper.contains("INDIANA JONES") -> "🤠"
                    upper.contains("HAUNTED MANSION") -> "👻"
                    upper.contains("BIG THUNDER MOUNTAIN") -> "🏔️"
                    upper.contains("RUNAWAY RAILWAY") -> "🚂"
                    upper.contains("MATTERHORN BOBSLEDS") -> "🏔️"
                    upper.contains("RISE OF THE RESISTANCE") -> "⚔️"
                    upper.contains("JUNGLE CRUISE") -> "🚢"
                    upper.contains("TIKI ROOM") -> "🦜"
                    upper.contains("PETER PAN") -> "🧚"
                    upper.contains("SMALL WORLD") -> "🌎"
                    upper.contains("DUMBO") -> "🐘"
                    upper.contains("MAD TEA PARTY") -> "☕"
                    upper.contains("AUTOPIA") -> "🚗"
                    upper.contains("MONORAIL") -> "🚝"
                    upper.contains("SUBMARINE") -> "⚓"
                    upper.contains("STAR TOURS") -> "🌟"
                    upper.contains("BUZZ LIGHTYEAR") -> "🔫"
                    upper.contains("SMUGGLERS RUN") -> "🚀"
                    upper.contains("WINNIE THE POOH") -> "🍯"
                    upper.contains("TIANA") -> "🐸"
                    upper.contains("ALICE") -> "🐇"
                    else -> "🎢"
                }
            }
            DISNEY_CALIFORNIA_ADVENTURE -> {
                when {
                    upper.contains("RADIATOR SPRINGS") -> "🏎️"
                    upper.contains("MISSION: BREAKOUT") || upper.contains("GUARDIANS") -> "🚀"
                    upper.contains("WEB SLINGERS") || upper.contains("SPIDER") -> "🕷️"
                    upper.contains("INCREDICOASTER") -> "⚡"
                    upper.contains("SOARIN") -> "✈️"
                    upper.contains("TOY STORY") -> "🎯"
                    upper.contains("PAL-A-ROUND") || upper.contains("WHEEL") -> "🎡"
                    upper.contains("GRIZZLY RIVER") -> "🌊"
                    upper.contains("MONSTERS") -> "👁️"
                    upper.contains("LITTLE MERMAID") || upper.contains("ARIEL") -> "🧜‍♀️"
                    upper.contains("MATER") || upper.contains("LUIGI") -> "🚜"
                    upper.contains("SYMPHONY SWINGS") -> "🪑"
                    upper.contains("GOOFY'S SKY SCHOOL") -> "🎢"
                    upper.contains("EMOTIONAL WHIRLWIND") -> "🌀"
                    upper.contains("GOLDEN ZEPHYR") -> "🚀"
                    upper.contains("JUMPIN' JELLYFISH") -> "🐙"
                    upper.contains("ANIMATION") || upper.contains("TURTLE TALK") -> "🎬"
                    upper.contains("PHILHARMAGIC") -> "🪄"
                    upper.contains("JESSIE") && upper.contains("CAROUSEL") -> "🎠"
                    upper.contains("GAMES OF PIXAR PIER") -> "🎯"
                    upper.contains("BAKERY TOUR") -> "🥖"
                    else -> "🎢"
                }
            }
            MOVIE_PARK_GER -> {
                when {
                    upper.contains("STAR TREK") -> "🖖"
                    upper.contains("STUDIO TOUR") -> "🎬"
                    upper.contains("VAN HELSING") -> "🧛"
                    upper.contains("HIGH FALL") -> "🗼"
                    upper.contains("AREA 51") -> "👽"
                    upper.contains("BANDIT") -> "🪵"
                    upper.contains("EXCALIBUR") -> "🗡️"
                    upper.contains("TIME RIDERS") -> "⏳"
                    upper.contains("MP-XPRESS") || upper.contains("IRON CLAW") -> "🎢"
                    upper.contains("NYC TRANSFORMER") -> "💥"
                    upper.contains("GHOST CHASERS") -> "👻"
                    upper.contains("JIMMY NEUTRON") -> "🚀"
                    upper.contains("BACK AT THE BARNYARD") || upper.contains("BUMPERS") -> "🚗"
                    upper.contains("SPLISH SPLASH") -> "💦"
                    upper.contains("PAW PATROL") -> "🐶"
                    upper.contains("ZUMA") -> "🚁"
                    upper.contains("SPONGEBOB") -> "🧽"
                    upper.contains("FAIRY WORLD") -> "🪄"
                    upper.contains("AVATAR") -> "💨"
                    upper.contains("NINJA TURTLES") -> "🐢"
                    upper.contains("DORA") -> "🎒"
                    upper.contains("DIEGO") -> "🐾"
                    upper.contains("SEA SWING") -> "🪑"
                    upper.contains("SANTA MONICA") -> "🎡"
                    upper.contains("STORMY CRUISE") -> "🚢"
                    upper.contains("CRAZY COPS") -> "🚓"
                    upper.contains("SKYE") -> "🚁"
                    else -> "🎢"
                }
            }
            DMK -> {
                when {
                    upper.contains("TRON") -> "🏍️"
                    upper.contains("SEVEN DWARFS") || upper.contains("MINE TRAIN") -> "💎"
                    upper.contains("SPACE MOUNTAIN") -> "🚀"
                    upper.contains("BIG THUNDER") -> "🏔️"
                    upper.contains("HAUNTED MANSION") -> "👻"
                    upper.contains("PIRATE") -> "🏴‍☠️"
                    upper.contains("PETER PAN") -> "🧚"
                    upper.contains("TIANA") -> "🐸"
                    upper.contains("WINNIE") -> "🍯"
                    upper.contains("SMALL WORLD") -> "🌎"
                    upper.contains("DUMBO") -> "🐘"
                    upper.contains("BUZZ") -> "🔫"
                    upper.contains("PHILHARMAGIC") -> "🪄"
                    upper.contains("BELLE") -> "📖"
                    upper.contains("LAUGH FLOOR") -> "🔋"
                    upper.contains("CASEY JR") -> "🎪"
                    upper.contains("CASTLE") -> "🏰"
                    upper.contains("PEOPLEMOVER") -> "🚝"
                    upper.contains("SPEEDWAY") -> "🏎️"
                    upper.contains("TEA PARTY") -> "☕"
                    upper.contains("CAROUSEL OF PROGRESS") -> "🔄"
                    upper.contains("CARROUSEL") -> "🎠"
                    upper.contains("JUNGLE CRUISE") -> "🚢"
                    upper.contains("TIKI ROOM") -> "🦜"
                    upper.contains("ASTRO ORBITER") -> "🪐"
                    upper.contains("BARNSTORMER") -> "✈️"
                    upper.contains("HALL OF PRESIDENTS") -> "🇺🇸"
                    upper.contains("TREEHOUSE") -> "🌳"
                    upper.contains("TOWN SQUARE THEATER") || upper.contains("MICKEY") -> "🐭"
                    upper.contains("FAIRYTALE HALL") || upper.contains("PRINCESS") -> "👸"
                    else -> "🎢"
                }
            }
            EPCOT -> {
                when {
                    upper.contains("COSMIC REWIND") -> "🚀"
                    upper.contains("TEST TRACK") -> "🚗"
                    upper.contains("SOARIN") -> "✈️"
                    upper.contains("RATATOUILLE") -> "🐭"
                    upper.contains("FROZEN") -> "❄️"
                    upper.contains("SPACESHIP EARTH") -> "🔮"
                    upper.contains("MISSION") && upper.contains("SPACE") -> "🚀"
                    upper.contains("LIVING WITH THE LAND") -> "🌱"
                    upper.contains("NEMO") -> "🐠"
                    upper.contains("FIGMENT") -> "🐉"
                    upper.contains("MOANA") -> "🌊"
                    upper.contains("GRAN FIESTA TOUR") -> "🇲🇽"
                    upper.contains("BEAUTY AND THE BEAST") -> "🌹"
                    upper.contains("AMERICAN ADVENTURE") -> "🇺🇸"
                    upper.contains("AWESOME PLANET") -> "🌍"
                    upper.contains("REFLECTIONS OF CHINA") -> "🇨🇳"
                    upper.contains("CANADA FAR AND WIDE") -> "🇨🇦"
                    upper.contains("IMPRESSIONS DE FRANCE") -> "🇫🇷"
                    else -> "🎢"
                }
            }
            DHS -> {
                when {
                    upper.contains("RISE OF THE RESISTANCE") -> "⚔️"
                    upper.contains("TOWER OF TERROR") -> "🏨"
                    upper.contains("SLINKY DOG DASH") -> "🐶"
                    upper.contains("SMUGGLERS RUN") -> "🚀"
                    upper.contains("RUNAWAY RAILWAY") -> "🚂"
                    upper.contains("ROCK 'N' ROLLER COASTER") -> "🎸"
                    upper.contains("TOY STORY") -> "🎯"
                    upper.contains("STAR TOURS") -> "🌟"
                    upper.contains("ALIEN SWIRLING SAUCERS") -> "👽"
                    upper.contains("MUPPET") -> "🐸"
                    upper.contains("FROZEN SING-ALONG") -> "❄️"
                    upper.contains("INDIANA JONES") -> "🤠"
                    upper.contains("BEAUTY AND THE BEAST") -> "🌹"
                    upper.contains("WALT DISNEY PRESENTS") -> "🎬"
                    upper.contains("VACATION FUN") -> "🎞️"
                    upper.contains("LIGHTNING MCQUEEN") -> "🏎️"
                    upper.contains("VILLAINS") -> "😈"
                    upper.contains("DISNEY JUNIOR") -> "🕺"
                    upper.contains("MEET") || upper.contains("DREAMS") || upper.contains("SPOTLIGHT") || upper.contains("PLAZA") -> "👤"
                    else -> "🎢"
                }
            }
            ANIMAL_KINGDOM -> {
                when {
                    upper.contains("AVATAR") || upper.contains("FLIGHT OF PASSAGE") || upper.contains("BANSHEE") -> "🐉"
                    upper.contains("EVEREST") || upper.contains("YETI") -> "🏔️"
                    upper.contains("KILIMANJARO") || upper.contains("SAFARI") || upper.contains("ANIMALS") -> "🦁"
                    upper.contains("RIVER JOURNEY") || upper.contains("NA'VI") || upper.contains("NAVI") -> "🛶"
                    upper.contains("KALI") || upper.contains("RAPIDS") -> "🌊"
                    upper.contains("DINOSAUR") || upper.contains("DINO") -> "🦖"
                    upper.contains("TRICERATOP") -> "🚜"
                    upper.contains("BUG") || upper.contains("TOUGH TO BE A BUG") -> "🐜"
                    upper.contains("WILDLIFE EXPRESS") || upper.contains("TRAIN") -> "🚂"
                    upper.contains("GORILLA") || upper.contains("EXPLORATION TRAIL") -> "🦍"
                    upper.contains("MAHARAJAH") || upper.contains("TREK") || upper.contains("TIGER") -> "🐅"
                    upper.contains("OASIS") -> "🌴"
                    upper.contains("BONEYARD") -> "🦴"
                    upper.contains("FEATHERED FRIENDS") || upper.contains("FLIGHT!") || upper.contains("BIRD") -> "🦜"
                    upper.contains("ZOOTOPIA") -> "🦊"
                    upper.contains("TREE OF LIFE") -> "🌳"
                    upper.contains("MEET") || upper.contains("CHARACTER") || upper.contains("PAL") -> "👤"
                    else -> "🐾"
                }
            }
            UNIVERSAL_EPIC_UNIVERSE -> {
                when {
                    upper.contains("STARDUST RACERS") -> "✨"
                    upper.contains("MARIO KART") || upper.contains("BOWSER") -> "🏎️"
                    upper.contains("HARRY POTTER") || upper.contains("MINISTRY") -> "🪄"
                    upper.contains("HICCUP") || upper.contains("GLIDERS") || upper.contains("DRAGON") -> "🐉"
                    upper.contains("MONSTERS UNCHAINED") || upper.contains("FRANKENSTEIN") || upper.contains("WEREWOLF") -> "🧟"
                    upper.contains("CAROUSEL") || upper.contains("CONSTELLATION") -> "🎠"
                    upper.contains("WATER PLAY") || upper.contains("ASTRONOMICAL") -> "⛲"
                    upper.contains("YOSHI") -> "🥚"
                    upper.contains("MINE-CART") || upper.contains("DONKEY KONG") -> "🍌"
                    upper.contains("FYRE DRILL") -> "🔥"
                    upper.contains("DRAGON RACER") -> "🏇"
                    upper.contains("VIKING") || upper.contains("CAMP") -> "🛡️"
                    else -> "🎢"
                }
            }
            UNIVERSAL_STUDIOS_FLORIDA -> {
                when {
                    upper.contains("GRINGOTTS") -> "🪄"
                    upper.contains("MUMMY") -> "⚖️"
                    upper.contains("TRANSFORMERS") -> "🤖"
                    upper.contains("MEN IN BLACK") -> "🔫"
                    upper.contains("E.T.") -> "🚲"
                    upper.contains("MINION") -> "🍌"
                    upper.contains("SIMPSONS") -> "🍩"
                    upper.contains("RIP RIDE ROCKIT") -> "🎸"
                    upper.contains("JIMMY FALLON") -> "🗽"
                    upper.contains("FAST & FURIOUS") -> "🚗"
                    upper.contains("HOGWARTS EXPRESS") -> "🚂"
                    upper.contains("KANG & KODOS") -> "🛸"
                    upper.contains("TROLLS") -> "🌈"
                    upper.contains("PO LIVE") || upper.contains("KUNG FU") -> "🐼"
                    else -> "🎢"
                }
            }
            UNIVERSAL_ISLANDS_ADVENTURE -> {
                when {
                    upper.contains("HAGRID") -> "🏍️"
                    upper.contains("VELOCICOASTER") || upper.contains("JURASSIC WORLD") || upper.contains("RIVER ADVENTURE") || upper.contains("PTERANODON") || upper.contains("CAMP JURASSIC") -> "🦖"
                    upper.contains("FORBIDDEN JOURNEY") || upper.contains("HIPPOGRIFF") || upper.contains("HOGWARTS EXPRESS") -> "🪄"
                    upper.contains("SPIDER-MAN") -> "🕷️"
                    upper.contains("HULK") -> "💪"
                    upper.contains("DOCTOR DOOM") -> "🚀"
                    upper.contains("REIGN OF KONG") || upper.contains("SKULL ISLAND") -> "🦍"
                    upper.contains("RIPSAW FALLS") || upper.contains("BILGE-RAT BARGES") || upper.contains("OLIVE") -> "🌊"
                    upper.contains("CAT IN THE HAT") -> "🎩"
                    upper.contains("SEUSS") || upper.contains("FISH") || upper.contains("ZOO") -> "🎈"
                    else -> "🎢"
                }
            }
            SEAWORLD_ORLANDO -> {
                when {
                    upper.contains("MAKO") || upper.contains("SHARK") -> "🦈"
                    upper.contains("MANTA") || upper.contains("RAY") || upper.contains("DOLPHIN") -> "🐟"
                    upper.contains("PIPELINE") || upper.contains("SURF") -> "🏄"
                    upper.contains("PENGUIN") || upper.contains("ICE BREAKER") || upper.contains("ICE") || upper.contains("WILD ARCTIC") || upper.contains("ARCTIC") -> "❄️"
                    upper.contains("KRAKEN") -> "🦑"
                    upper.contains("INFINITY FALLS") || upper.contains("ATLANTIS") || upper.contains("WATER") -> "🌊"
                    upper.contains("SESAME") || upper.contains("ELMO") || upper.contains("GROVER") || upper.contains("COOKIE") || upper.contains("BIRD") || upper.contains("ABBY") -> "👶"
                    else -> "🎢"
                }
            }
            BUSCH_GARDENS_TAMPA -> {
                when {
                    upper.contains("IRON GWAZI") -> "🦓"
                    upper.contains("SHEIKRA") -> "🦅"
                    upper.contains("MONTU") -> "👺"
                    upper.contains("CHEETAH HUNT") -> "🐆"
                    upper.contains("KUMBA") -> "🦁"
                    upper.contains("TIGRIS") -> "🐯"
                    upper.contains("COBRA") -> "🐍"
                    upper.contains("PHOENIX RISING") -> "🔥"
                    upper.contains("FALCON") -> "🦅"
                    upper.contains("CONGO RIVER") || upper.contains("RAPIDS") -> "🌊"
                    upper.contains("STANLEY FALLS") || upper.contains("FLUME") -> "🌊"
                    upper.contains("SCORPION") -> "🦂"
                    upper.contains("GROVER") || upper.contains("AIR GROVER") -> "👶"
                    upper.contains("WILD SURGE") -> "💦"
                    upper.contains("SERENGETI FLYER") -> "🪁"
                    upper.contains("UBANGA") || upper.contains("BUMPER") -> "🚗"
                    upper.contains("BIG BIRD") || upper.contains("WHIRLY") -> "🦜"
                    upper.contains("ELMO") -> "🎠"
                    upper.contains("ZAMBEZI") || upper.contains("RALLY") -> "🏎️"
                    upper.contains("ZOE") || upper.contains("HIPPO") -> "🦛"
                    upper.contains("GWAZI GLIDERS") -> "🪁"
                    upper.contains("ROSITA") || upper.contains("HARMONY") -> "🎶"
                    upper.contains("TRAIN") || upper.contains("SERENGETI EXPRESS") -> "🚂"
                    upper.contains("SKYRIDE") -> "🚠"
                    upper.contains("MYOMBE") || upper.contains("GORILLA") -> "🦍"
                    upper.contains("EDGE OF AFRICA") || upper.contains("LION") || upper.contains("HYENA") -> "🦁"
                    upper.contains("ANIMAL CARE") -> "🏥"
                    upper.contains("LORY LANDING") || upper.contains("BIRD") -> "🦜"
                    upper.contains("PENGUIN") -> "🐧"
                    upper.contains("ELEPHANT") -> "🐘"
                    upper.contains("TREE TOP") -> "🌳"
                    upper.contains("CAROUSEL") -> "🎠"
                    else -> "🎢"
                }
            }
            ISLA_MAGICA -> {
                when {
                    upper.contains("JAGUAR") -> "🎢"
                    upper.contains("DESAFÍO") || upper.contains("DESAFIO") -> "🗼"
                    upper.contains("IGUAZÚ") || upper.contains("IGUAZU") -> "🌊"
                    upper.contains("ANACONDA") -> "🐍"
                    upper.contains("ORINOCO") -> "🌊"
                    upper.contains("BARBARROJA") -> "🚢"
                    upper.contains("HALCÓN") || upper.contains("HALCON") -> "🪑"
                    upper.contains("BALAS") -> "🔫"
                    upper.contains("TONELES") -> "☕"
                    upper.contains("POTOSÍ") || upper.contains("POTOSI") -> "🚂"
                    upper.contains("ZUM") -> "🐝"
                    upper.contains("TIOVIVO") || upper.contains("CARRUSEL") -> "🎠"
                    upper.contains("TRAVESÍA") || upper.contains("TRAVESIA") -> "🚢"
                    upper.contains("CARABELAS") -> "⛵"
                    else -> "🎢"
                }
            }
            DOLLYWOOD -> {
                when {
                    upper.contains("LIGHTNING ROD") -> "⚡"
                    upper.contains("BIG BEAR MOUNTAIN") -> "🐻"
                    upper.contains("THUNDERHEAD") -> "⛈️"
                    upper.contains("WILD EAGLE") -> "🦅"
                    upper.contains("MYSTERY MINE") -> "🧨"
                    upper.contains("FIRECHASER EXPRESS") -> "🚒"
                    upper.contains("TENNESSEE TORNADO") -> "🌪️"
                    upper.contains("DRAGONFLIER") -> "🐲"
                    upper.contains("BLAZING FURY") -> "🔥"
                    upper.contains("EXPRESS") && upper.contains("DOLLY") -> "🚂"
                    upper.contains("BARNSTORMER") -> "🪑"
                    upper.contains("RIVER RAMPAGE") -> "🌊"
                    upper.contains("DAREDEVIL FALLS") -> "🌊"
                    upper.contains("CAROUSEL") -> "🎠"
                    upper.contains("SKY RIDER") -> "✈️"
                    upper.contains("DERBY") -> "🚗"
                    upper.contains("MOUNTAIN SLIDE") -> "🛷"
                    upper.contains("LUMBERJACK") || upper.contains("TREETOP") -> "🌲"
                    else -> "🎢"
                }
            }
            PLOPSA_BELGIUM -> {
                when {
                    upper.contains("RIDE TO HAPPINESS") -> "RES:logotomorroland"
                    upper.contains("ANUBIS") -> "⚖️"
                    upper.contains("HEIDI") -> "🐐"
                    upper.contains("SUPERSPLASH") || upper.contains("DINOSPLASH") || upper.contains("WATER") -> "🌊"
                    upper.contains("DRAAK") || upper.contains("DRACONIS") -> "🐉"
                    upper.contains("BUMBA") -> "🤡"
                    upper.contains("PLOP") -> "🍄"
                    upper.contains("NACHTWACHT") || upper.contains("FLYER") -> "🪑"
                    upper.contains("BIG WAVE") || upper.contains("GROTE GOLF") -> "🌊"
                    upper.contains("K3") || upper.contains("SKATER") -> "⛸️"
                    upper.contains("JET-SKI") -> "🚤"
                    upper.contains("TRACTOR") -> "🚜"
                    upper.contains("CARROUSEL") || upper.contains("CAROUSEL") || upper.contains("MERRY-GO-ROUND") -> "🎠"
                    upper.contains("FALLING TOWER") || upper.contains("VALTOREN") || upper.contains("WIPPER") -> "🗼"
                    upper.contains("FIETSEN") || upper.contains("BIKES") -> "🚲"
                    upper.contains("KIKKERS") || upper.contains("FROGS") -> "🐸"
                    upper.contains("EENDJES") || upper.contains("DUCKS") -> "🦆"
                    upper.contains("KONIJNTJES") || upper.contains("RABBITS") -> "🐰"
                    upper.contains("BALLOON") || upper.contains("BALLON") -> "🎈"
                    upper.contains("TRAFFIC") || upper.contains("VERKEERSPARK") -> "🚗"
                    else -> "🎢"
                }
            }
            PLOPSA_DE -> {
                when {
                    upper.contains("GEFORCE") -> "🎢"
                    upper.contains("SKY SCREAM") -> "🧛"
                    upper.contains("BIG WAVE") || upper.contains("GROSSE WELLE") -> "🌊"
                    upper.contains("DINO SPLASH") -> "🦖"
                    upper.contains("ANUBIS") || upper.contains("FREE FALL") -> "🗼"
                    upper.contains("WICKIE SPLASH") -> "🛶"
                    upper.contains("LIGHTHOUSE") -> "🗼"
                    upper.contains("SPLASH BATTLE") -> "🔫"
                    upper.contains("EXPRESS") -> "🚂"
                    upper.contains("GHOST") || upper.contains("FALKENSTEIN") -> "👻"
                    upper.contains("WOLF") -> "🐺"
                    upper.contains("TABALUGA") -> "🐉"
                    upper.contains("BOUNTY") -> "🚢"
                    upper.contains("RUTSCH") -> "🛷"
                    upper.contains("MARIENK") -> "🐞"
                    upper.contains("SCHMETTERLING") -> "🦋"
                    upper.contains("FISCHER") -> "🛶"
                    upper.contains("BEACH RESCUE") -> "🚤"
                    upper.contains("ELFENFLUG") -> "🧚"
                    upper.contains("RIESENTONNEN") -> "☕"
                    upper.contains("VRECKTER BAUM") || upper.contains("CRAZY TREE") -> "🪵"
                    upper.contains("KLEINE WELLE") -> "🪑"
                    upper.contains("BLUMENTURM") -> "🌻"
                    upper.contains("BIENE") -> "🐝"
                    upper.contains("BALLOON") -> "🎈"
                    upper.contains("FAHRSCHULE") -> "🚗"
                    upper.contains("RED BARON") -> "✈️"
                    upper.contains("SKATER") -> "⛸️"
                    else -> "🎢"
                }
            }
            MIRABILANDIA -> {
                when {
                    upper.contains("KATUN") -> "🏺"
                    upper.contains("ISPEED") -> "🏎️"
                    upper.contains("DIVERTICAL") -> "🌊"
                    upper.contains("DESMO RACE") -> "🏍️"
                    upper.contains("RESET") -> "☣️"
                    upper.contains("MASTER THAI") -> "⛩️"
                    upper.contains("COLUMBIA") || upper.contains("DISCOVERY") || upper.contains("OIL TOWER") || upper.contains("TORRI GERONIMO") || upper.contains("SPACE SHOT") || upper.contains("FREE FALL") -> "🗼"
                    upper.contains("RARATONGA") -> "🛶"
                    upper.contains("EL DORADO") || upper.contains("RIO BRAVO") || upper.contains("AUTOSPLASH") || upper.contains("GOLD RIVER") || upper.contains("GRIZZLY") || upper.contains("RUBBLE") || upper.contains("DORA") || upper.contains("BLU RIVER") -> "🌊"
                    upper.contains("LEPROTTO") -> "🐰"
                    upper.contains("BUFFALO BILL") -> "🐂"
                    upper.contains("GOLD DIGGER") -> "⛏️"
                    upper.contains("BRONTOCARS") || upper.contains("MONOSAURUS") || upper.contains("RAPTOTANA") || upper.contains("REXPLORER") || upper.contains("REPTILIUM") || upper.contains("MONOSAURO") || upper.contains("BICISAURO") -> "🦖"
                    upper.contains("CAROSELLO") || upper.contains("CARROUSELLO") -> "🎠"
                    upper.contains("SANTA FE") || upper.contains("BIKINI BOTTOM") -> "🚂"
                    upper.contains("DIAVEL") || upper.contains("SCRAMBLER") || upper.contains("KIDDY MONSTER") -> "🏍️"
                    upper.contains("PAW PATROL") -> "🐶"
                    upper.contains("JELLYFISH") -> "🪼"
                    upper.contains("BOOTS") && upper.contains("BALLOON") -> "🎈"
                    upper.contains("SIMULATORI") || upper.contains("SIMULATORE") -> "🎮"
                    upper.contains("COWABUNGA") -> "🐢"
                    upper.contains("AQUILA") -> "🦅"
                    upper.contains("WALKING DEAD") -> "🧟"
                    else -> "🎢"
                }
            }
            BOBBEJAANLAND -> {
                when {
                    upper.contains("FURY") -> "🔥"
                    upper.contains("TYPHOON") -> "🌪️"
                    upper.contains("SLEDGE HAMMER") -> "🔨"
                    upper.contains("AZTEK EXPRESS") -> "🛤️"
                    upper.contains("REVOLUTION") || upper.contains("MOUNT MARA") -> "🌀"
                    upper.contains("DREAMCATCHER") -> "🦅"
                    upper.contains("BOB EXPRESS") -> "🚂"
                    upper.contains("TERRA MAGMA") || upper.contains("INDIANA RIVER") -> "🌋"
                    upper.contains("EL RIO") -> "🌊"
                    upper.contains("BIG BANG") -> "🌊"
                    upper.contains("SPEEDY BOB") -> "🐭"
                    upper.contains("FORBIDDEN CAVES") -> "🔦"
                    upper.contains("NAGA BAY") -> "🌀"
                    upper.contains("OKI DOKI") -> "🐟"
                    upper.contains("WILD WATER SLIDE") -> "🌊"
                    upper.contains("EL PASO") -> "🌵"
                    upper.contains("WILD WHIRL") -> "☕"
                    upper.contains("KING KONG") -> "🦍"
                    upper.contains("FLY AWAY") -> "🪑"
                    upper.contains("BOOTSTOCHT") || upper.contains("BOOTJES") || upper.contains("BOOTVAART") -> "⛵"
                    upper.contains("CONVOY TRUCKS") -> "🚚"
                    upper.contains("DINO RIDE") -> "🦖"
                    upper.contains("KETTINGMOLEN") -> "🪑"
                    upper.contains("PONY RIDE") || upper.contains("PONYRIDE") -> "🐴"
                    upper.contains("WONDER GARDEN") || upper.contains("WONDERGARDEN") -> "🌸"
                    upper.contains("KINDERLAND") -> "🧸"
                    upper.contains("MONORAIL") -> "🚝"
                    upper.contains("PEDAL BOATS") || upper.contains("WATERFIETSEN") -> "🚲"
                    upper.contains("BANANA BATTLE") -> "🍌"
                    upper.contains("REUZENRAD") -> "🎡"
                    upper.contains("RODE BARON") -> "✈️"
                    upper.contains("FLYING ORCA") -> "🐳"
                    upper.contains("BALLOON RACE") -> "🎈"
                    else -> "🎢"
                }
            }
            ENERGYLANDIA -> {
                when {
                    upper.contains("ZADRA") || upper.contains("HYPERION") || upper.contains("ABYSSUS") || upper.contains("MAYAN") || upper.contains("FORMULA") || upper.contains("FORMUŁA") || upper.contains("SPEED") || upper.contains("VIKING") || upper.contains("FRIDA") || upper.contains("DRAKEN") || upper.contains("ENERGUŚ") || upper.contains("ENERGUS") || upper.contains("LOOPS") || upper.contains("CIRCUS COASTER") -> "🎢"
                    upper.contains("DRAGON") -> "🐉"
                    upper.contains("CHOCO") || upper.contains("CANDY") || upper.contains("TEA CUPS") || upper.contains("MOKATE") -> "🍬"
                    upper.contains("SLIDE") || upper.contains("BASEN") || upper.contains("POOL") || upper.contains("OASIS") || upper.contains("PAPALIA") || upper.contains("PLUM") || upper.contains("RUBA") || upper.contains("FUEGO") || upper.contains("EXOTIC") || upper.contains("TIRIKI") || upper.contains("KAMIKADZE") || upper.contains("ANACONDA") || upper.contains("JUNGLE") || upper.contains("ATLANTIS") || upper.contains("SPLASH") || upper.contains("RIVER") || upper.contains("TOFFIFEE") || upper.contains("WATER") || upper.contains("SUBMARINE") || upper.contains("GROTTO") || upper.contains("PUMP") || upper.contains("POMPA") || upper.contains("POND") || upper.contains("LEO") || upper.contains("SKARBÓW") || upper.contains("SKARBOW") || upper.contains("BOATS") -> "🌊"
                    upper.contains("STATEK") || upper.contains("SHIP") -> "⛵"
                    upper.contains("WONDER WHEEL") -> "🎡"
                    upper.contains("TSUNAMI") || upper.contains("DROP") -> "🚀"
                    upper.contains("HUŚTAWKI") || upper.contains("HUSTAWKI") || upper.contains("SWINGS") || upper.contains("SWING") -> "🪑"
                    upper.contains("SAMOLOTY") || upper.contains("AIR SHOW") || upper.contains("MAGIC FLY") -> "✈️"
                    upper.contains("BALLOON") -> "🎈"
                    upper.contains("CAR") || upper.contains("AUTODROM") || upper.contains("ZDERZAKI") || upper.contains("JEEP") || upper.contains("FARMA") || upper.contains("TRACK") -> "🏎️"
                    upper.contains("SHOW") || upper.contains("THEATRE") || upper.contains("PLANETARIUM") -> "🎪"
                    else -> "🎢"
                }
            }
            HEIDE_PARK -> {
                when {
                    upper.contains("COLOSSOS") || upper.contains("FLUG DER DÄMONEN") || upper.contains("FLUG DER DAMONEN") || upper.contains("KRAKE") || upper.contains("DESERT RACE") || upper.contains("BIG LOOP") || upper.contains("TOXIC GARDEN") || upper.contains("LIMIT") || upper.contains("BOBBAHN") || upper.contains("GROTTENBLITZ") || upper.contains("INDY-BLITZ") -> "🎢"
                    upper.contains("MOUNTAIN RAFTING") || upper.contains("WILDWASSERBAHN") || upper.contains("DRACHENGROTTE") || upper.contains("TOPILAULA") || upper.contains("FLOßFAHRT") || upper.contains("FLOSSFAHRT") || upper.contains("KÄPT'N") || upper.contains("KAPTN") || upper.contains("BOOTSFAHRT") -> "🌊"
                    upper.contains("SCREAM") -> "🚀"
                    upper.contains("LA OLA") || upper.contains("HICKELS") -> "🪑"
                    upper.contains("MAGIC") || upper.contains("BREAKDANCE") || upper.contains("BOUNTY") -> "🎪"
                    upper.contains("PEPPA") || upper.contains("WUTZ") || upper.contains("SCHORSCH") -> "🐷"
                    upper.contains("DRACHEN") -> "🐉"
                    upper.contains("GHOSTBUSTERS") || upper.contains("DÄMONEN GRUFT") || upper.contains("DAMONEN GRUFT") -> "👻"
                    else -> "🎢"
                }
            }
            HANSA_PARK -> {
                when {
                    upper.contains("KÄRNAN") || upper.contains("KARNAN") -> "🏰"
                    upper.contains("NOVGOROD") -> "👑"
                    upper.contains("HIGHLANDER") -> "🗼"
                    upper.contains("NESSIE") -> "🐍"
                    upper.contains("STÖRTEBEKER") || upper.contains("STORTEBEKER") -> "🏴‍☠️"
                    upper.contains("CRAZY MINE") -> "⛏️"
                    upper.contains("MIDGARD") -> "🐉"
                    upper.contains("KÄRNAPULTEN") || upper.contains("KARNAPULTEN") -> "🪂"
                    upper.contains("SPLASH") || upper.contains("WILDWASSER") || upper.contains("WATER") || upper.contains("BOOT") || upper.contains("BUMPER") || upper.contains("FLUME") || upper.contains("AWILDA") -> "🌊"
                    upper.contains("EXPRESS") || upper.contains("ZUG") || upper.contains("TRAIN") -> "🚂"
                    upper.contains("TURM") || upper.contains("TOWER") -> "🏙️"
                    upper.contains("FLIEGER") || upper.contains("HAI") || upper.contains("SAFARI") || upper.contains("FLUG") -> "✈️"
                    else -> "🎢"
                }
            }
            BELLEWAERDE -> {
                when {
                    upper.contains("AMAZONIA") -> "🦜"
                    upper.contains("HURACAN") -> "🌪️"
                    upper.contains("WAKALA") -> "🪓"
                    upper.contains("BOOMERANG") -> "🪃"
                    upper.contains("DAWSON DUEL") -> "🌲"
                    upper.contains("SCREAMING EAGLE") -> "🦅"
                    upper.contains("BENGAL RAPID RIVER") || upper.contains("NIAGARA") || upper.contains("RIO DO CAFÉ") || upper.contains("RIO DO CACAO") || upper.contains("RIVER SPLASH") || upper.contains("CHUTE") -> "🌊"
                    upper.contains("HOUDINI") -> "🎩"
                    upper.contains("PIRATENBOOT") || upper.contains("PIRATE") -> "🏴‍☠️"
                    upper.contains("VOLADOR") || upper.contains("TORO") -> "🐂"
                    upper.contains("BENGAL EXPRESS") || upper.contains("EXPRESSTREIN") -> "🚂"
                    upper.contains("HAMPI") -> "🕌"
                    upper.contains("JUNGLE") -> "🌴"
                    upper.contains("CARROUSEL") || upper.contains("KOFFIETASSEN") || upper.contains("PETER PAN") -> "🎠"
                    else -> "🎢"
                }
            }
            LISEBERG -> {
                when {
                    upper.contains("HELIX") -> "⚡"
                    upper.contains("BALDER") -> "🪵"
                    upper.contains("VALKYRIA") -> "🦅"
                    upper.contains("LISEBERGBANAN") -> "🚂"
                    upper.contains("ATMOSFEAR") -> "🚀"
                    upper.contains("LUNA") -> "🌙"
                    upper.contains("MECHANICA") -> "⚙️"
                    upper.contains("LOKE") || upper.contains("UPPSWINGET") -> "🪓"
                    upper.contains("FLUMERIDE") || upper.contains("KÅLLERADO") || upper.contains("KALLERADO") || upper.contains("MOROTSRESAN") || upper.contains("SKEPP") -> "🌊"
                    upper.contains("LISEBERGSHJULET") -> "🎡"
                    upper.contains("UNDERLANDET") || upper.contains("RABALDER") || upper.contains("KANIN") -> "🐰"
                    upper.contains("GASTEN") || upper.contains("ZOMBIE") || upper.contains("SPÖKHOTELLET") || upper.contains("SPOKHOTELLET") || upper.contains("SEVEN") || upper.contains("SKOGEN") || upper.contains("VINDEN") -> "👻"
                    upper.contains("BLOMSTERKARUSELLEN") || upper.contains("KAFFEKOPPEN") -> "🎠"
                    else -> "🎢"
                }
            }
            CANADA_WONDERLAND -> {
                when {
                    upper.contains("LEVIATHAN") || upper.contains("YUKON") -> "🦅"
                    upper.contains("BEHEMOTH") || upper.contains("ALPENFURY") || upper.contains("VORTEX") || upper.contains("BAT") || upper.contains("FLY") || upper.contains("FLIGHT DECK") || upper.contains("TIME WARP") || upper.contains("DRAGON FYRE") -> "🎢"
                    upper.contains("GUARDIAN") || upper.contains("BOO BLASTERS") -> "🎯"
                    upper.contains("BACKLOT") || upper.contains("RACEN") || upper.contains("TAXI") -> "🏎️"
                    upper.contains("DROP TOWER") || upper.contains("BLAST OFF") -> "🚀"
                    upper.contains("WINDSEEKER") || upper.contains("PSYCLONE") || upper.contains("SLEDGE") || upper.contains("SHOCKWAVE") || upper.contains("TUNDRA") || upper.contains("SOARING") || upper.contains("SKYHAWK") -> "🎡"
                    upper.contains("RIPTIDE") || upper.contains("TIMBERWOLF") || upper.contains("WHITE WATER") || upper.contains("SPLASH") || upper.contains("PLUNGE") || upper.contains("WATER") || upper.contains("SWAN") -> "🌊"
                    upper.contains("MINEBUSTER") || upper.contains("WILDE BEAST") || upper.contains("GHOSTER") -> "🪵"
                    upper.contains("SNOOPY") || upper.contains("PEANUTS") || upper.contains("BEAGLE") || upper.contains("CHARLIE") || upper.contains("LUCY") || upper.contains("SALLY") || upper.contains("WOODSTOCK") -> "🐶"
                    upper.contains("CARROUSEL") || upper.contains("KRACHENWAGEN") || upper.contains("SPINOVATOR") || upper.contains("VIKING") -> "🎠"
                    upper.contains("TERROR") || upper.contains("GHOST") || upper.contains("HAUNT") || upper.contains("CONJURING") || upper.contains("DEMONS") || upper.contains("SKELE") || upper.contains("CRYPT") || upper.contains("NIGHT MARES") -> "👻"
                    else -> "🎢"
                }
            }
        }
    }
}

interface QueueTimesApi {
    suspend fun getQueueTimes(park: ThemePark): QueueResponse
    suspend fun getParkShows(park: ThemePark): List<ShowItem>
    suspend fun isParkOpen(park: ThemePark): Boolean
    suspend fun getCurrentWeather(park: ThemePark): OpenMeteoCurrent?
    suspend fun getParkSchedule(park: ThemePark): List<ParkScheduleDay>
    suspend fun getParkCrowdLevel(park: ThemePark): String?
    suspend fun getParkForecast(park: ThemePark): ParkForecast?
    suspend fun getParkLocations(park: ThemePark): List<ThemeParksEntity>
    suspend fun getParkingWaitTime(park: ThemePark): ParkingWaitData?
    suspend fun getElevationData(locations: String): GoogleElevationResponse?

    companion object {
        private const val BASE_URL = "https://api.themeparks.wiki/"

        private val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val cronetCallFactory: okhttp3.Call.Factory? by lazy {
            try {
                CronetProvider.getEngine()?.let { engine ->
                    CronetCallFactory.newBuilder(engine).build()
                }
            } catch (_: Exception) {
                null
            }
        }

        private val secureClient: OkHttpClient by lazy {
            try {
                // Cliente ligero para las peticiones DNS con timeout corto (3s) para saltar rápido entre proveedores
                val bootstrapClient = OkHttpClient.Builder()
                    .fastFallback(true)
                    .connectTimeout(3, TimeUnit.SECONDS)
                    .readTimeout(3, TimeUnit.SECONDS)
                    .writeTimeout(3, TimeUnit.SECONDS)
                    .build()

                // 1. AdGuard DNS (Filtra trackers, pero sensible a bloqueos ISP)
                val adGuardDns = DnsOverHttps.Builder()
                    .client(bootstrapClient)
                    .url("https://dns.adguard-dns.com/dns-query".toHttpUrl())
                    .bootstrapDnsHosts(
                        listOf(
                            InetAddress.getByName("94.140.14.14"),
                            InetAddress.getByName("94.140.15.15"),
                            InetAddress.getByName("2a10:50c0::ad1:ff"),
                            InetAddress.getByName("2a10:50c0::ad2:ff")
                        )
                    )
                    .includeIPv6(includeIPv6 = true)
                    .build()

                // 2. Google DNS (Alta disponibilidad, raramente bloqueado)
                val googleDns = DnsOverHttps.Builder()
                    .client(bootstrapClient)
                    .url("https://dns.google/dns-query".toHttpUrl())
                    .bootstrapDnsHosts(
                        listOf(
                            InetAddress.getByName("8.8.8.8"),
                            InetAddress.getByName("8.8.4.4"),
                            InetAddress.getByName("2001:4860:4860::8888"),
                            InetAddress.getByName("2001:4860:4860::8844")
                        )
                    )
                    .includeIPv6(includeIPv6 = true)
                    .build()

                // 3. Cloudflare DNS (Excelente rendimiento)
                val cloudflareDns = DnsOverHttps.Builder()
                    .client(bootstrapClient)
                    .url("https://cloudflare-dns.com/dns-query".toHttpUrl())
                    .bootstrapDnsHosts(
                        listOf(
                            InetAddress.getByName("1.1.1.1"),
                            InetAddress.getByName("1.0.0.1"),
                            InetAddress.getByName("2606:4700:4700::1111"),
                            InetAddress.getByName("2606:4700:4700::1001")
                        )
                    )
                    .includeIPv6(includeIPv6 = true)
                    .build()

                // Combinación en cascada: intenta AdGuard -> Google -> Cloudflare -> Sistema
                val fallbackDns = FallbackDns(listOf(adGuardDns, googleDns, cloudflareDns))

                OkHttpClient.Builder()
                    .fastFallback(true)
                    .dns(fallbackDns)
                    .addInterceptor { chain ->
                        val request = chain.request().newBuilder()
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; SM-S901B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36")
                            .header("Accept", "application/json, text/plain, */*")
                            .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                            .header("X-Requested-With", "XMLHttpRequest")
                            .build()
                        
                        val response = try {
                            chain.proceed(request)
                        } catch (e: java.io.IOException) {
                            // FALLBACK PASO 4: HTTP/3 (Cronet)
                            val factory = cronetCallFactory
                            if (factory != null) {
                                android.util.Log.w("QueueTimesApi", "Bloqueo detectado o fallo de red. Reintentando con HTTP/3 (Cronet)...")
                                factory.newCall(request).execute()
                            } else {
                                throw e
                            }
                        }
                        response
                    }
                    .build()
            } catch (_: Exception) {
                OkHttpClient.Builder().build()
            }
        }

        private val themeParksApi: ThemeParksWikiApi by lazy {
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ThemeParksWikiApi::class.java)
        }

        private val islaMagicaApi: IslaMagicaApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://signaling.islamagica.es/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(IslaMagicaApi::class.java)
        }

        private val openMeteoApi: OpenMeteoApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://api.open-meteo.com/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(OpenMeteoApi::class.java)
        }


        private val queueTimesSpecificRideApi: QueueTimesSpecificRideApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://queue-times.com/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(QueueTimesSpecificRideApi::class.java)
        }

        private val warnerCorrecaminosApi: WarnerCorrecaminosApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://pasecorrecaminos.es/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WarnerCorrecaminosApi::class.java)
        }

        private val speedyPassApi: SpeedyPassApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://pam.speedy-pass.com/api/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SpeedyPassApi::class.java)
        }

        private val firestoreRestApi: FirestoreRestApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://firestore.googleapis.com/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(FirestoreRestApi::class.java)
        }

        private val googleMapsApi: GoogleMapsApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://maps.googleapis.com/")
                .client(secureClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GoogleMapsApi::class.java)
        }

        val instance: QueueTimesApi = object : QueueTimesApi {
            private val ISLA_MAGICA_NAMES = mapOf(
                "1" to "Nao Vigía",
                "2" to "La Flota Mercante",
                "3" to "Navío Barbarroja",
                "4" to "El Desafío",
                "5" to "La Travesía",
                "6" to "La Rana Saltarina",
                "7" to "Carrusel Mágico",
                "8" to "Los Toneles",
                "9" to "Rueda Primavera",
                "10" to "Dimensión 4",
                "11" to "El Vuelo del Halcón",
                "12" to "Capitán Balas",
                "13" to "¡A los cañones!",
                "14" to "El Caimán Bailón",
                "16" to "El Desfiladero",
                "17" to "El Tren de Potosí",
                "18" to "Anaconda",
                "19" to "Las Llamas",
                "20" to "Iguazú",
                "21" to "Rápidos del Orinoco",
                "22" to "Los Náufragos",
                "23" to "La Crisálida",
                "24" to "Topetazú",
                "25" to "Jaguar",
                "26" to "Zum Zum",
                "27" to "Sapo Saltón"
            )

            private val cachedIsParkOpen = mutableMapOf<ThemePark, Boolean>()
            private val lastCacheTime = mutableMapOf<ThemePark, Long>()
            private val CACHE_DURATION_MS = 2 * 60 * 1000 // Reducido a 2 mins

            private val cachedWeather = mutableMapOf<ThemePark, OpenMeteoCurrent>()
            private val lastWeatherCacheTime = mutableMapOf<ThemePark, Long>()

            private val cachedSchedule = mutableMapOf<ThemePark, List<ParkScheduleDay>>()
            private val lastScheduleCacheTime = mutableMapOf<ThemePark, Long>()

            private val cachedCrowd = mutableMapOf<ThemePark, String>()

            private val cachedForecast = mutableMapOf<ThemePark, ParkForecast>()
            private val lastForecastCacheTime = mutableMapOf<ThemePark, Long>()
            private val FORECAST_CACHE_DURATION_MS = 24 * 60 * 60 * 1000 // 24 horas

            private val cachedLocations = mutableMapOf<ThemePark, List<ThemeParksEntity>>()
            private val lastLocationCacheTime = mutableMapOf<ThemePark, Long>()

            private val PARK_ACCESS_COORDINATES = mapOf(
                ThemePark.WARNER to listOf(
                    Triple("ROUTE_WARNER_M506", "40.222124,-3.616545", "40.234528,-3.597554")
                ),
                ThemePark.PORT_AVENTURA to listOf(
                    Triple("ROUTE_LOCAL", "41.09545,1.15209", "41.09741,1.15379"),
                    Triple("ROUTE_A7_SOUTH", "41.09990,1.14515", "41.09741,1.15379"),
                    Triple("ROUTE_A7_NORTH", "41.10784,1.15618", "41.09741,1.15379")
                )
            )
            private val BASE_TRAVEL_TIME_SEC = mapOf(
                "ROUTE_WARNER_M506" to 180,
                "ROUTE_LOCAL" to 100,
                "ROUTE_A7_SOUTH" to 78,
                "ROUTE_A7_NORTH" to 120
            )

            private suspend fun fetchAllAttractionsRecursive(entityId: String, currentZoneName: String? = null): List<ThemeParksEntity> {
                return try {
                    val response = themeParksApi.getChildren(entityId)
                    
                    // Si encontramos entidades de tipo LAND, sus hijos heredarán ese nombre de zona
                    val allEntities = mutableListOf<ThemeParksEntity>()
                    
                    response.children.forEach { child ->
                        val isPOI = (child.entityType == "ATTRACTION") || (child.entityType == "RESTAURANT") || (child.entityType == "SHOW")
                        val hasLocation = ((child.location?.latitude != null) && (child.location.longitude != null))
                        
                        if (isPOI && hasLocation) {
                            allEntities.add(child.copy(zoneName = currentZoneName))
                        } else if (child.entityType == "LAND") {
                            // Recursividad con el nuevo nombre de zona
                            allEntities.addAll(fetchAllAttractionsRecursive(child.id, child.name))
                        } else if (child.entityType == "PARK") {
                            // Recursividad normal para sub-parques
                            allEntities.addAll(fetchAllAttractionsRecursive(child.id, currentZoneName))
                        }
                    }
                    
                    allEntities
                } catch (_: Exception) {
                    emptyList()
                }
            }

            private fun normalizePoisKey(name: String): String {
                val upper = name.uppercase()
                if (upper.contains("ARKHAM") && (upper.contains("SHADOWS") || upper.contains("BATMAN")) && !upper.contains("[HSN]") && !upper.contains("PASAJE")) {
                    return "shadowsofarkham"
                }
                return name.lowercase(Locale.getDefault())
                    .replace(Regex("[áàäâ]"), "a")
                    .replace(Regex("[éèëê]"), "e")
                    .replace(Regex("[íìïî]"), "i")
                    .replace(Regex("[óòöô]"), "o")
                    .replace(Regex("[úùüû]"), "u")
                    .replace(Regex("ñ"), "n")
                    .replace(Regex("[^a-z0-9]"), "")
                    .trim()
            }

            override suspend fun getParkLocations(park: ThemePark): List<ThemeParksEntity> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val cached = cachedLocations[park]
                val lastTime = lastLocationCacheTime[park] ?: 0L
                if (cached != null && (now - lastTime < FORECAST_CACHE_DURATION_MS)) {
                    return@withContext cached
                }

                try {
                    coroutineScope {
                        val wikiDeferred = async {
                            try {
                                if (park == ThemePark.PAM) return@async emptyList()
                                val targetId = park.mapEntityId ?: park.entityId
                                fetchAllAttractionsRecursive(targetId)
                            } catch (e: Exception) {
                                e.printStackTrace()
                                emptyList()
                            }
                        }

                        val firebaseDeferred = async {
                            try {
                                val db = FirebaseFirestore.getInstance()
                                val docRef = db.collection("custom_park_pois").document(park.id)
                                val snapshot = docRef.get().await()
                                if (snapshot.exists()) {
                                    snapshot.toObject(CustomPoisDocument::class.java)?.pois ?: emptyList()
                                } else {
                                    emptyList()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                emptyList()
                            }
                        }

                        val wikiLocations = wikiDeferred.await()
                        val firebaseLocations = firebaseDeferred.await()
                        
                        // Fusionar listas, dando prioridad a Firebase si la ID o el nombre coincide
                        val firebaseKeys = firebaseLocations.map { normalizePoisKey(it.name) }.toSet()
                        val filteredWikiLocations = wikiLocations.filterNot { wikiLoc ->
                            firebaseKeys.contains(normalizePoisKey(wikiLoc.name))
                        }

                        val combined = (firebaseLocations + filteredWikiLocations)
                            .asSequence()
                            .distinctBy { normalizePoisKey(it.name) }
                            .toMutableList()

                        // Inyección manual de pines estacionales para Warner (solo como fallback si no existen en Firestore)
                        if (park == ThemePark.WARNER) {
                            val seasonalPois = listOf(
                                ThemeParksEntity(
                                    id = "warner-acme-factory",
                                    name = "ACME Factory",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.230706078870206, -3.5965348651784264)
                                ),
                                ThemeParksEntity(
                                    id = "warner-acme-truco-trato",
                                    name = "ACME Factory: Truco o Trato",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.230706078870206, -3.5965348651784264)
                                ),
                                ThemeParksEntity(
                                    id = "warner-la-monja",
                                    name = "La Monja",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.22990636162853, -3.5919680044250879)
                                ),
                                ThemeParksEntity(
                                    id = "warner-it-experience",
                                    name = "IT Experience",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.2313123, -3.5934974)
                                ),
                                ThemeParksEntity(
                                    id = "warner-crime-alley",
                                    name = "Crime Alley",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.228832658352125, -3.5933970056884754)
                                ),
                                ThemeParksEntity(
                                    id = "warner-ghost-town",
                                    name = "Ghost Town Scare Zone",
                                    entityType = "SHOW",
                                    location = ThemeParksLocation(40.228721016421176, -3.5950911165037875)
                                ),
                                ThemeParksEntity(
                                    id = "warner-dionesium-escape",
                                    name = "Dionesium Escape",
                                    entityType = "SHOW",
                                    location = ThemeParksLocation(40.229475125189154, -3.5935149281909298)
                                ),
                                ThemeParksEntity(
                                    id = "warner-taller-papa-noel",
                                    name = "El Taller de Papá Noel",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.22842785700202, -3.595518294582675)
                                ),
                                ThemeParksEntity(
                                    id = "warner-reyes-magos",
                                    name = "Los Reyes Magos",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.23084223194649, -3.5943713310888405)
                                ),
                                ThemeParksEntity(
                                    id = "warner-stunt-fall",
                                    name = "Stunt Fall",
                                    entityType = "ATTRACTION",
                                    location = ThemeParksLocation(40.231544, -3.5917313)
                                )
                            )
                            // Reemplazar únicamente si NO existe previamente en Firestore
                            seasonalPois.forEach { sp ->
                                val key = normalizePoisKey(sp.name)
                                if (!firebaseKeys.contains(key)) {
                                    combined.removeAll { normalizePoisKey(it.name) == key || it.id == sp.id }
                                    combined.add(sp)
                                }
                            }
                        }
                        
                        if (combined.isNotEmpty()) {
                            cachedLocations[park] = combined
                            lastLocationCacheTime[park] = now
                        }
                        combined
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    cached ?: emptyList()
                }
            }

            override suspend fun getParkingWaitTime(park: ThemePark): ParkingWaitData? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val db = FirebaseFirestore.getInstance()
                val docRef = db.collection("park_access_times").document(park.id)
                
                try {
                    // 1. Leer de Firestore (Caché compartida)
                    val snapshot = docRef.get().await()
                    if (snapshot.exists()) {
                        val data = snapshot.toObject(ParkingWaitData::class.java)
                        val lastUpdate = data?.lastUpdated?.time ?: 0L
                        val now = System.currentTimeMillis()
                        
                        if (now - lastUpdate < CACHE_DURATION_MS) {
                            return@withContext data?.copy(isRealTime = false)
                        }
                    }
                    
                    // 2. Si no hay datos o son viejos, el usuario actualiza (Lazy Update)
                    val routesConfig = PARK_ACCESS_COORDINATES[park] ?: return@withContext null
                    
                    val apiKey = BuildConfig.GOOGLE_MAPS_API_KEY
                    if (apiKey.isBlank()) return@withContext null
                    
                    val results = mutableListOf<ParkingRoute>()
                    
                    routesConfig.forEach { (nameKey, origin, dest) ->
                        try {
                            val response = googleMapsApi.getDistanceMatrix(
                                origins = origin,
                                destinations = dest,
                                departureTime = "now",
                                trafficModel = "best_guess",
                                apiKey = apiKey
                            )
                            
                            val element = response.rows.firstOrNull()?.elements?.firstOrNull()
                            val trafficTimeSec = element?.durationInTraffic?.value ?: element?.duration?.value ?: 0
                            // Usamos exclusivamente los tiempos base manuales definidos en BASE_TRAVEL_TIME_SEC
                            val baseTime = BASE_TRAVEL_TIME_SEC[nameKey] ?: 0
                            
                            // LOGS DE ALTA PRECISIÓN
                            android.util.Log.d("TRAFFIC_DEBUG", "--- RESPUESTA GOOGLE ---")
                            android.util.Log.d("TRAFFIC_DEBUG", "Parque: ${park.id} | Ruta: $nameKey")
                            android.util.Log.d("TRAFFIC_DEBUG", "Base Manual: ${baseTime}s")
                            android.util.Log.d("TRAFFIC_DEBUG", "Tiempo Google (Tráfico): ${trafficTimeSec}s")
                            android.util.Log.d("TRAFFIC_DEBUG", "Retraso Calculado: ${trafficTimeSec - baseTime}s")
                            android.util.Log.d("TRAFFIC_DEBUG", "------------------------")

                            // Nueva fórmula sin redondeo forzado de +30s para evitar el "1 min" constante
                            val waitTimeMin = if (trafficTimeSec > 0) {
                                ((trafficTimeSec - baseTime).coerceAtLeast(0)) / 60
                            } else 0
                            results.add(ParkingRoute(nameKey, waitTimeMin))
                        } catch (_: Exception) {}
                    }
                    
                    if (results.isEmpty()) return@withContext null

                    val maxWait = results.maxOf { it.waitTimeMin }
                    val newData = ParkingWaitData(
                        waitTimeMin = maxWait,
                        lastUpdated = Date(),
                        isRealTime = true,
                        routes = results
                    )
                    
                    // 3. Guardar en Firestore para los demás usuarios
                    docRef.set(newData).await()
                    
                    newData
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }

            override suspend fun getElevationData(locations: String): GoogleElevationResponse? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val apiKey = BuildConfig.GOOGLE_MAPS_API_KEY
                    if (apiKey.isBlank()) return@withContext null
                    googleMapsApi.getElevation(locations = locations, apiKey = apiKey)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }

            override suspend fun getParkForecast(park: ThemePark): ParkForecast? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val lastTime = lastForecastCacheTime[park] ?: 0L
                
                if (cachedForecast.containsKey(park) && (now - lastTime < FORECAST_CACHE_DURATION_MS)) {
                    return@withContext cachedForecast[park]
                }

                    try {
                        val db = FirebaseFirestore.getInstance()
                        
                        // Intentar cargar valoración de Google Maps desde 'park_ratings'
                        try {
                            val ratingDoc = db.collection("park_ratings").document(park.name).get().await()
                            val rating = ratingDoc.getDouble("rating")?.toFloat()
                            val total = ratingDoc.getLong("userRatingsTotal")?.toInt()
                            if (rating != null && total != null) {
                                ParkMetadataProvider.updateRating(park, rating, total)
                            }
                        } catch (_: Exception) {}

                        val docRef = db.collection("park_forecasts").document(park.name)
                        val snapshot = docRef.get().await()
                        
                        val forecast = snapshot.toObject<ParkForecast>()
                        if (forecast != null) {
                            cachedForecast[park] = forecast
                            lastForecastCacheTime[park] = now
                        }
                        forecast
                    } catch (e: Exception) {
                        e.printStackTrace()
                        null
                    }
            }

            override suspend fun getQueueTimes(park: ThemePark): QueueResponse {
                if (park == ThemePark.PAM) {
                    try {
                        val speedyRides = speedyPassApi.getRides()

                        val ridesMapped = speedyRides.map { spRide ->
                            val cleanName = spRide.name.replace("(VIRTUAL)", "").trim()
                            val rawState = spRide.state.lowercase()
                            val rideStatus = when {
                                rawState.contains("closed_indefinitely") || rawState.contains("cerrado_indefinidamente") || rawState.contains("closed today") || rawState.contains("cerrado hoy") || rawState.contains("cerrada hoy") -> RideStatus.CLOSED_TODAY
                                rawState.contains("not_operat") || rawState.contains("no operat") || rawState.contains("no operativ") -> RideStatus.NOT_OPERATING
                                rawState.contains("maintenance") || rawState.contains("mantenimiento") || rawState.contains("revis") -> RideStatus.REFURBISHMENT
                                rawState.contains("temporal") || rawState.contains("cerrada temporal") || rawState.contains("testing") || rawState.contains("pruebas") || rawState.contains("test") || rawState.contains("down") || rawState.contains("parada") || rawState.contains("aver") || rawState.contains("tecnic") || rawState.contains("técnic") -> RideStatus.DOWN
                                rawState.contains("open") || rawState.contains("operating") || rawState.contains("abiert") || rawState.contains("funcion") || rawState.contains("lleno") || rawState.contains("aforo") || (rawState.contains("full") && !rawState.contains("closed")) -> RideStatus.OPERATING
                                else -> RideStatus.CLOSED
                            }
                            Ride(
                                id = spRide.id.hashCode(),
                                name = cleanName,
                                isOpen = rideStatus == RideStatus.OPERATING,
                                waitTime = if (rideStatus == RideStatus.OPERATING) spRide.waitTimeMins.toInt() else 0,
                                lastUpdated = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                                isHighWait = spRide.waitTimeMins >= 46,
                                status = rideStatus
                            )
                        }
                        return QueueResponse(lands = emptyList(), rides = ridesMapped)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        // Si falla Speedy Pass, intentamos ThemeParksWiki como fallback
                    }
                }

                if (park == ThemePark.ISLA_MAGICA) {
                    try {
                        val rawData = islaMagicaApi.getLiveData()
                        val rides = mutableListOf<Ride>()
                        
                        ISLA_MAGICA_NAMES.forEach { (id, name) ->
                            val info = rawData[id] as? Map<*, *>
                            if (info != null) {
                                val waitTime = (info["tiempo_espera"] as? Double)?.toInt() ?: 0
                                val estadoStr = info["estado"] as? String ?: ""
                                
                                val status = when {
                                    estadoStr.contains("Cerrada", ignoreCase = true) -> RideStatus.CLOSED
                                    estadoStr.contains("Avería", ignoreCase = true) || 
                                    estadoStr.contains("Técnica", ignoreCase = true) || 
                                    estadoStr.contains("Parada", ignoreCase = true) -> RideStatus.DOWN
                                    estadoStr.contains("Mantenimiento", ignoreCase = true) -> RideStatus.REFURBISHMENT
                                    else -> RideStatus.OPERATING
                                }
                                val isOpen = status == RideStatus.OPERATING
                                
                                rides.add(
                                    Ride(
                                        id = id.toInt(),
                                        name = name,
                                        isOpen = isOpen,
                                        waitTime = waitTime,
                                        isHighWait = waitTime >= 46,
                                        status = status,
                                        lastUpdated = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                                        externalId = id
                                    )
                                )
                            }
                        }
                        return QueueResponse(lands = emptyList(), rides = rides)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (park == ThemePark.WARNER) {
                    try {
                        val correcaminosRides = warnerCorrecaminosApi.getRides()
                        val qtResponse = try { queueTimesSpecificRideApi.getWarnerQueueTimes() } catch (_: Exception) { null }
                        val allQTRides = if (qtResponse != null) qtResponse.lands.flatMap { it.rides } + qtResponse.rides else emptyList()
                        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

                        // Filtrar duplicados técnicos de Correcaminos ([RESERVA], [BEACH])
                        val ridesMapped = correcaminosRides
                            .filter { cr ->
                                val up = cr.name.uppercase()
                                !up.contains("[RESERVA]") && !up.contains("[BEACH]")
                            }
                            .map { cr ->
                                val rawState = cr.state.lowercase()
                                val rideStatus = when {
                                    rawState.contains("closed_indefinitely") || rawState.contains("cerrado_indefinidamente") || rawState.contains("closed today") || rawState.contains("cerrado hoy") || rawState.contains("cerrada hoy") -> RideStatus.CLOSED_TODAY
                                    rawState.contains("not_operat") || rawState.contains("no operat") || rawState.contains("no operativ") -> RideStatus.NOT_OPERATING
                                    rawState.contains("maintenance") || rawState.contains("mantenimiento") || rawState.contains("revis") -> RideStatus.REFURBISHMENT
                                    rawState.contains("temporal") || rawState.contains("cerrada temporal") || rawState.contains("testing") || rawState.contains("pruebas") || rawState.contains("test") || rawState.contains("down") || rawState.contains("parada") || rawState.contains("aver") || rawState.contains("tecnic") || rawState.contains("técnic") -> RideStatus.DOWN
                                    rawState.contains("open") || rawState.contains("operating") || rawState.contains("abiert") || rawState.contains("funcion") || rawState.contains("lleno") || rawState.contains("aforo") || (rawState.contains("full") && !rawState.contains("closed")) -> RideStatus.OPERATING
                                    else -> RideStatus.CLOSED
                                }
                                Ride(
                                    id = cr.id.hashCode(),
                                    name = cr.name,
                                    isOpen = rideStatus == RideStatus.OPERATING,
                                    waitTime = cr.waitTimeMins.toInt(),
                                    lastUpdated = timestamp,
                                    isHighWait = cr.waitTimeMins >= 46,
                                    status = rideStatus
                                )
                            }.toMutableList()

                        // Añadir únicamente las atracciones que no suelen aparecer en Correcaminos pero sí en Queue-Times
                        // Principalmente: Escuela de Conducción y Oso Yogui (o si alguna falta por error de feed)
                        allQTRides.filter { !it.name.uppercase().contains("[RESERVA]") && !it.name.uppercase().contains("[BEACH]") }.forEach { qtr ->
                            val normalizedQT = qtr.name.lowercase().replace("??", "o").replace("??", "u") // Parche para caracteres raros en stream
                            val exists = ridesMapped.any { 
                                val normalizedCr = it.name.lowercase()
                                normalizedCr.contains(normalizedQT) || normalizedQT.contains(normalizedCr) ||
                                (it.name.contains("Batman", ignoreCase = true) && qtr.name.contains("Batman", ignoreCase = true)) ||
                                (it.name.contains("Superman", ignoreCase = true) && qtr.name.contains("Superman", ignoreCase = true)) ||
                                (it.name.contains("Arkham", ignoreCase = true) && qtr.name.contains("Arkham", ignoreCase = true)) ||
                                (it.name.contains("Enigma", ignoreCase = true) && qtr.name.contains("Enigma", ignoreCase = true)) ||
                                (it.name.contains("Stunt Fall", ignoreCase = true) && qtr.name.contains("Stunt Fall", ignoreCase = true)) ||
                                (it.name.contains("Coaster", ignoreCase = true) && qtr.name.contains("Coaster", ignoreCase = true)) ||
                                (it.name.contains("Río Bravo", ignoreCase = true) && qtr.name.contains("Río Bravo", ignoreCase = true)) ||
                                (it.name.contains("Cataratas", ignoreCase = true) && qtr.name.contains("Cataratas", ignoreCase = true)) ||
                                (it.name.contains("Rápidos ACME", ignoreCase = true) && qtr.name.contains("Rápidos ACME", ignoreCase = true)) ||
                                ((it.name.contains("Scooby", ignoreCase = true) && qtr.name.contains("Scooby", ignoreCase = true)) &&
                                    ((it.name.contains("tazas", ignoreCase = true) || it.name.contains("tea", ignoreCase = true) || it.name.contains("mistery", ignoreCase = true) || it.name.contains("mystery", ignoreCase = true)) ==
                                     (qtr.name.contains("tazas", ignoreCase = true) || qtr.name.contains("tea", ignoreCase = true) || qtr.name.contains("mistery", ignoreCase = true) || qtr.name.contains("mystery", ignoreCase = true))))
                            }
                            
                            // Si es una de las "especiales" o simplemente no existe en el feed de Correcaminos, la añadimos
                            if (!exists) {
                                ridesMapped.add(qtr.copy(lastUpdated = timestamp))
                            }
                        }

                        return QueueResponse(lands = emptyList(), rides = ridesMapped)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        // Si falla Correcaminos, intentamos Queue-Times como fallback completo
                        try {
                            val qtResponse = queueTimesSpecificRideApi.getWarnerQueueTimes()
                            val allQTRides = qtResponse.lands.flatMap { it.rides } + qtResponse.rides
                            return QueueResponse(lands = emptyList(), rides = allQTRides)
                        } catch (_: Exception) {}
                    }
                }

                val response = themeParksApi.getLive(park.entityId).toQueueResponse()
                return response
            }

            private suspend fun fetchShowsFromFirestore(parkId: String): List<ShowItem> {
                return try {
                    val response = firestoreRestApi.getParkShowsDocument(parkId)
                    val fields = response["fields"] as? Map<*, *>
                    val rawJsonObj = fields?.get("raw_json") as? Map<*, *>
                    val rawJson = rawJsonObj?.get("stringValue") as? String ?: return emptyList()

                    val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, ShowItem::class.java)
                    val adapter: com.squareup.moshi.JsonAdapter<List<ShowItem>> = moshi.adapter(listType)
                    adapter.fromJson(rawJson) ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
            }

            override suspend fun getParkShows(park: ThemePark): List<ShowItem> {
                val firestoreShows = fetchShowsFromFirestore(park.id)
                if (firestoreShows.isNotEmpty()) {
                    return firestoreShows
                }
                return try {
                    val response = themeParksApi.getLive(park.entityId)
                    response.toShowsList()
                } catch (_: Exception) {
                    emptyList()
                }
            }

            override suspend fun isParkOpen(park: ThemePark): Boolean {
                val now = System.currentTimeMillis()
                val cached = cachedIsParkOpen[park]
                val lastTime = lastCacheTime[park] ?: 0L
                if (cached != null && (now - lastTime < CACHE_DURATION_MS)) {
                    return cached
                }
                return try {
                    if (park == ThemePark.ISLA_MAGICA) {
                        val response = firestoreRestApi.getIslaMagicaDocument()
                        val fields = response["fields"] as? Map<*, *>
                        val rawJsonObj = fields?.get("raw_json") as? Map<*, *>
                        val rawJson = rawJsonObj?.get("stringValue") as? String
                        
                        val scheduleResult = rawJson?.let { parseIsParkOpen(it, park) } ?: false

                        if (scheduleResult) {
                            cachedIsParkOpen[park] = true
                            lastCacheTime[park] = now
                            return true
                        }
                    } else {
                        // 1. Prioridad al horario oficial (calendario)
                        val scheduleResult = try {
                            val rawBody = themeParksApi.getSchedule(park.scheduleId)
                            val rawJson = rawBody.string()
                            parseIsParkOpen(rawJson, park)
                        } catch (_: Exception) {
                            false
                        }

                        if (scheduleResult) {
                            cachedIsParkOpen[park] = true
                            lastCacheTime[park] = now
                            return true
                        }
                    }

                    // 2. Heurística de respaldo: Si el calendario falla o dice cerrado, pero hay atracciones abiertas en vivo, confiar en los tiempos.
                    val finalResult = when (park) {
                        ThemePark.EUROPA_PARK -> {
                            val liveData = try { getQueueTimes(park) } catch(_: Exception) { null }
                            val operatingCount = liveData?.rides?.count { it.isOpen } ?: 0
                            operatingCount > 10
                        }
                        ThemePark.PAM -> {
                            val liveData = try { getQueueTimes(park) } catch(_: Exception) { null }
                            val operatingCount = liveData?.rides?.count { it.isOpen } ?: 0
                            operatingCount > 7
                        }
                        else -> false
                    }
                    
                    cachedIsParkOpen[park] = finalResult
                    lastCacheTime[park] = now
                    finalResult
                } catch (_: Exception) {
                    cached ?: false 
                }
            }

            override suspend fun getCurrentWeather(park: ThemePark): OpenMeteoCurrent? {
                val now = System.currentTimeMillis()
                val cached = cachedWeather[park]
                val lastTime = lastWeatherCacheTime[park] ?: 0L
                if (cached != null && (now - lastTime < CACHE_DURATION_MS)) {
                    return cached
                }
                return try {
                    val resp = openMeteoApi.getCurrentWeather(park.lat, park.lon, timezone = park.timeZone)
                    val result = resp.current
                    if (result != null) {
                        cachedWeather[park] = result
                        lastWeatherCacheTime[park] = now
                    }
                    result
                } catch (e: Exception) {
                    e.printStackTrace()
                    cached
                }
            }

            override suspend fun getParkSchedule(park: ThemePark): List<ParkScheduleDay> {
                val now = System.currentTimeMillis()
                val cached = cachedSchedule[park]
                val lastTime = lastScheduleCacheTime[park] ?: 0L
                if (cached != null && (now - lastTime < CACHE_DURATION_MS)) {
                    return cached
                }

                if (park == ThemePark.ISLA_MAGICA) {
                    try {
                        val response = firestoreRestApi.getIslaMagicaDocument()
                        val fields = response["fields"] as? Map<*, *>
                        val rawJsonObj = fields?.get("raw_json") as? Map<*, *>
                        val rawJson = rawJsonObj?.get("stringValue") as? String
                        
                        if (rawJson != null) {
                            val result = parseSchedule(rawJson, park)
                            cachedSchedule[park] = result
                            lastScheduleCacheTime[park] = now
                            return result
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                return try {
                    val rawBody = themeParksApi.getSchedule(park.scheduleId)
                    val rawJson = rawBody.string()
                    val result = parseSchedule(rawJson, park)
                    val augmentedResult = ensureSixMonthsSchedule(result, park)
                    cachedSchedule[park] = augmentedResult
                    lastScheduleCacheTime[park] = now
                    augmentedResult
                } catch (e: Exception) {
                    e.printStackTrace()
                    val fallback = ensureSixMonthsSchedule(emptyList(), park)
                    cachedSchedule[park] = fallback
                    lastScheduleCacheTime[park] = now
                    fallback
                }
            }

            override suspend fun getParkCrowdLevel(park: ThemePark): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                // La afluencia ahora se calcula dinámicamente en el cliente (CrowdLevelCalculator)
                // a partir de los tiempos de espera obtenidos.
                // Este método queda como fallback o para parques sin tiempos en vivo si fuera necesario.
                cachedCrowd[park]
            }
        }

        fun ensureSixMonthsSchedule(parsedList: List<ParkScheduleDay>, park: ThemePark): List<ParkScheduleDay> {
            return parsedList.sortedBy { it.date }
        }

        fun parseIsParkOpen(rawJson: String, park: ThemePark): Boolean {
            val scheduleList = convertToScheduleList(rawJson)
            return isParkOpenFromList(scheduleList, park)
        }

        private fun convertToScheduleList(rawJson: String): List<Map<String, Any>>? {
            return try {
                val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, Map::class.java)
                val adapter = moshi.adapter<List<Map<String, Any>>>(listType)
                adapter.fromJson(rawJson)
            } catch (_: Exception) {
                try {
                    val mapType = com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                    val adapter = moshi.adapter<Map<String, Any>>(mapType)
                    val responseMap = adapter.fromJson(rawJson)
                    val scheduleValue = responseMap?.get("schedule")
                    (scheduleValue as? List<*>)?.filterIsInstance<Map<String, Any>>()
                } catch (_: Exception) {
                    null
                }
            }
        }

        private fun isParkOpenFromList(scheduleList: List<Map<String, Any>>?, park: ThemePark): Boolean {
            if (scheduleList != null) {
                val now = Date()
                return scheduleList.any { entry ->
                    val type = (entry["type"] as? String)?.uppercase() ?: ""
                    if (type != "CLOSED") {
                        val openTime = entry["openingTime"] as? String
                        val closeTime = entry["closingTime"] as? String
                        isTimeBetween(now, openTime, closeTime, park.timeZone)
                    } else false
                }
            }
            return false
        }

        fun parseSchedule(rawJson: String, park: ThemePark): List<ParkScheduleDay> {
            val scheduleList = convertToScheduleList(rawJson)
            return processRawScheduleList(scheduleList, park)
        }

        fun processRawScheduleList(scheduleList: List<Map<String, Any>>?, park: ThemePark): List<ParkScheduleDay> {
            val resultList = mutableListOf<ParkScheduleDay>()
            if (scheduleList != null) {
                val groupedByDate = scheduleList
                    .filter { it["date"] is String && (it["date"] as String).length >= 10 }
                    .groupBy { (it["date"] as String).substring(0, 10) }
                
                for ((date, entries) in groupedByDate) {
                    if (date.isEmpty()) continue
                    val activeEntries = entries.filter { (it["type"] as? String)?.uppercase() != "CLOSED" }
                    
                    if (activeEntries.isNotEmpty()) {
                        val sorted = activeEntries.sortedBy { it["openingTime"] as? String ?: "" }
                        if (sorted.size >= 3) {
                            val early = sorted[0]; val reg = sorted[1]; val special = sorted[2]
                            resultList.add(ParkScheduleDay(date, "OPERATING", reg["openingTime"] as? String, reg["closingTime"] as? String, early["openingTime"] as? String, early["closingTime"] as? String, special["openingTime"] as? String, special["closingTime"] as? String, hasExtended = true, hasSpecial = true))
                        } else if (sorted.size == 2) {
                            if (park == ThemePark.WARNER) {
                                val reg = sorted[0]; val ext = sorted[1]
                                resultList.add(ParkScheduleDay(date, "OPERATING", reg["openingTime"] as? String, reg["closingTime"] as? String, ext["openingTime"] as? String, ext["closingTime"] as? String, hasExtended = true))
                            } else {
                                val ext = sorted[0]; val reg = sorted[1]
                                resultList.add(ParkScheduleDay(date, "OPERATING", reg["openingTime"] as? String, reg["closingTime"] as? String, ext["openingTime"] as? String, ext["closingTime"] as? String, hasExtended = true))
                            }
                        } else {
                            val entry = sorted[0]
                            resultList.add(ParkScheduleDay(date, "OPERATING", entry["openingTime"] as? String, entry["closingTime"] as? String))
                        }
                    } else {
                        resultList.add(ParkScheduleDay(date, "CLOSED", null, null))
                    }
                }
            }
            return resultList.sortedBy { it.date }
        }

        private fun isTimeBetween(now: Date, startStr: String?, endStr: String?, timeZoneId: String = "Europe/Madrid"): Boolean {
            if (startStr.isNullOrEmpty() || endStr.isNullOrEmpty()) return false
            try {
                // Función para asegurar que el string ISO tenga un offset, usándolo si existe o añadiendo el local si no
                fun ensureOffset(iso: String): String {
                    // Si ya tiene Z o un offset +/- (buscamos el signo después de la 'T')
                    val hasOffset = iso.contains("Z") || (iso.indexOf("T") != -1 && (iso.indexOf("+", iso.indexOf("T")) != -1 || iso.lastIndexOf("-") > 10))
                    if (hasOffset) {
                        return iso.replace("Z", "+00:00")
                    }
                    
                    // Si no tiene offset, parseamos como local y aplicamos la zona del parque
                    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        try {
                            val ldt = java.time.LocalDateTime.parse(iso)
                            val zone = java.time.ZoneId.of(timeZoneId)
                            ldt.atZone(zone).toOffsetDateTime().toString()
                        } catch (_: Exception) {
                            "$iso+02:00" // Fallback seguro
                        }
                    } else {
                        "$iso+02:00"
                    }
                }

                val cleanStart = ensureOffset(startStr)
                val cleanEnd = ensureOffset(endStr)
                
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val nowTime = now.toInstant()
                    val startTime = java.time.OffsetDateTime.parse(cleanStart).toInstant()
                    var endTime = java.time.OffsetDateTime.parse(cleanEnd).toInstant()
                    
                    // Si el cierre es anterior a la apertura (pasa medianoche), sumamos un día
                    if (endTime.isBefore(startTime)) {
                        endTime = endTime.plus(1, java.time.temporal.ChronoUnit.DAYS)
                    }
                    return nowTime == startTime || (nowTime.isAfter(startTime) && nowTime.isBefore(endTime))
                } else {
                    // Fallback para versiones antiguas
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    
                    fun parseIsoToDate(iso: String): Date? {
                        val base = iso.substring(0, 19)
                        val offsetPart = if (iso.length > 19) iso.substring(19) else "+02:00"
                        val baseDate = sdf.parse(base) ?: return null
                        
                        if (offsetPart == "Z" || offsetPart == "+00:00" || offsetPart == "-00:00") return baseDate
                        
                        val sign = if (offsetPart.startsWith("-")) -1 else 1
                        val hours = try { offsetPart.substring(1, 3).toInt() } catch(_: Exception) { 2 }
                        val mins = try { offsetPart.substring(4, 6).toInt() } catch(_: Exception) { 0 }
                        val offsetMs = sign * (hours * 3600000L + mins * 60000L)
                        
                        return Date(baseDate.time - offsetMs)
                    }

                    val startDate = parseIsoToDate(cleanStart) ?: return false
                    var endDate = parseIsoToDate(cleanEnd) ?: return false
                    
                    if (endDate.before(startDate)) {
                        endDate = Date(endDate.time + 24 * 60 * 60 * 1000)
                    }
                    return (now == startDate || now.after(startDate)) && now.before(endDate)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return false
        }
    }
}
