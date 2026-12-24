package com.ljcf.queuehub.wear.data

import android.content.Context
import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.Wearable
import com.ljcf.queuehub.wear.tile.ParkQueueTileService
import com.ljcf.queuehub.wear.tile.ParkShowsTileService
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

data class ParkEntityInfo(
    val id: String,
    val name: String,
    val entityId: String,
    val lat: Double = 40.2312,
    val lon: Double = -3.5939,
    val timeZone: String = "Europe/Madrid",
    val forecastDocId: String = id.uppercase(Locale.ROOT),
    val scheduleEntityId: String? = null,
) {
    val scheduleId: String get() = scheduleEntityId ?: entityId
}

data class WearScheduleDay(
    val date: String,
    val type: String = "CLOSED",
    val openingTime: String? = null,
    val closingTime: String? = null,
    val extendedOpeningTime: String? = null,
    val extendedClosingTime: String? = null,
    val specialOpeningTime: String? = null,
    val specialClosingTime: String? = null,
    val hasExtended: Boolean = false,
    val hasSpecial: Boolean = false,
)

data class WearForecastDay(
    val date: String,
    val crowdLevel: String = "",
    val status: String = "",
    val avgWaitTime: Int = 0,
    val recommendation: String = "",
    val isHoliday: Boolean = false,
    val isBridgeDay: Boolean = false,
    val isSchoolVacation: Boolean = false,
    val holidayName: String? = null,
)

data class WearParkCalendarData(
    val parkId: String,
    val timeZone: String,
    val schedule: List<WearScheduleDay> = emptyList(),
    val forecastByDate: Map<String, WearForecastDay> = emptyMap(),
    val fetchedAtMillis: Long = System.currentTimeMillis(),
)

val PARK_ENTITIES = mapOf(
    "warner" to ParkEntityInfo("warner", "Parque Warner", "5adbd2f7-3694-4d23-aaec-4037a056573f", 40.2312, -3.5939, "Europe/Madrid", "WARNER"),
    "portaventura" to ParkEntityInfo("portaventura", "PortAventura World", "32608bdc-b3fa-478e-a8c0-9dde197a4212", 41.0876, 1.1572, "Europe/Madrid", "PORT_AVENTURA"),
    "pam" to ParkEntityInfo("pam", "Parque Atracciones de Madrid", "1ea86991-e2c2-4771-8a32-c6e14c8298a9", 40.4113, -3.7518, "Europe/Madrid", "PAM"),
    "ferrariland" to ParkEntityInfo("ferrariland", "Ferrari Land", "d06d91b8-7702-42c3-a8af-7d0161d471bf", 41.0842, 1.1513, "Europe/Madrid", "FERRARI_LAND"),
    "isla_magica" to ParkEntityInfo("isla_magica", "Isla Mágica", "isla_magica", 37.4081, -5.9996, "Europe/Madrid", "ISLA_MAGICA"),
    "dlp" to ParkEntityInfo("dlp", "Disneyland Park", "dae968d5-630d-4719-8b06-3d107e944401", 48.8702, 2.7799, "Europe/Paris", "DISNEYLAND_PARIS"),
    "daw" to ParkEntityInfo("daw", "Disney Adventure World", "ca888437-ebb4-4d50-aed2-d227f7096968", 48.8684, 2.7808, "Europe/Paris", "DISNEY_ADVENTURE_WORLD"),
    "parcasterix" to ParkEntityInfo("parcasterix", "Parc Astérix", "9e938687-fd99-46f3-986a-1878210378f8", 49.1351, 2.5710, "Europe/Paris", "PARC_ASTERIX"),
    "walibi_ra" to ParkEntityInfo("walibi_ra", "Walibi Rhône-Alpes", "28aee1df-1d05-4f53-bbf5-08f7aabff3a1", 45.6185, 5.5691, "Europe/Paris", "WALIBI_RA"),
    "europapark" to ParkEntityInfo("europapark", "Europa-Park", "639738d3-9574-4f60-ab5b-4c392901320b", 48.2662, 7.7220, "Europe/Berlin", "EUROPA_PARK"),
    "phantasialand" to ParkEntityInfo("phantasialand", "Phantasialand", "abb67808-61e3-49ef-996c-1b97ed64fac6", 50.7989, 6.8804, "Europe/Berlin", "PHANTASIALAND"),
    "movie_park_ger" to ParkEntityInfo("movie_park_ger", "Movie Park Germany", "bb26f3ad-3cad-4565-81b1-1ced1ed802c4", 51.6200, 6.9720, "Europe/Berlin", "MOVIE_PARK_GER"),
    "plopsa_de" to ParkEntityInfo("plopsa_de", "Plopsaland Deutschland", "3ad67aac-0b97-4961-8aa8-c3b8d2350873", 49.3220, 8.2930, "Europe/Berlin", "PLOPSA_DE"),
    "heide" to ParkEntityInfo("heide", "Heide Park", "66e12a41-3a09-40cd-8f55-8d335d9d7d93", 53.0249, 9.8781, "Europe/Berlin", "HEIDE_PARK"),
    "hansa" to ParkEntityInfo("hansa", "Hansa-Park", "5f28a518-dfb4-4650-a642-2d88c8e30d8e", 54.0754, 10.7797, "Europe/Berlin", "HANSA_PARK"),
    "efteling" to ParkEntityInfo("efteling", "Efteling", "30713cf6-69a9-47c9-a505-52bb965f01be", 51.6499, 5.0435, "Europe/Amsterdam", "EFTELING"),
    "toverland" to ParkEntityInfo("toverland", "Toverland", "c11ad942-8f5d-4642-862c-30d8b7a414e3", 51.3967, 5.9833, "Europe/Amsterdam", "TOVERLAND", "f4bd1a23-44f0-444b-a91c-8d24f6ec5b1f"),
    "walibi_holland" to ParkEntityInfo("walibi_holland", "Walibi Holland", "18635b3e-fa23-4284-89dd-9fcd0aaa9c9c", 52.4381, 5.7517, "Europe/Amsterdam", "WALIBI_HOLLAND"),
    "walibibelgium" to ParkEntityInfo("walibibelgium", "Walibi Belgium", "21897ba2-cc63-460e-99b0-fcd4ca7c18ef", 50.7011, 4.5933, "Europe/Brussels", "WALIBI_BELGIUM"),
    "plopsa_belg" to ParkEntityInfo("plopsa_belg", "Plopsaland Belgium", "f0ea9b9c-1ccb-4860-bfe6-b5aea7e4db2b", 51.0808, 2.5975, "Europe/Brussels", "PLOPSA_BELGIUM"),
    "bobbejaanland" to ParkEntityInfo("bobbejaanland", "Bobbejaanland", "b4c6ca41-1cf6-465b-9f65-aea736a308cb", 51.2014, 4.9047, "Europe/Brussels", "BOBBEJAANLAND"),
    "bellewaerde" to ParkEntityInfo("bellewaerde", "Bellewaerde", "164f3ee7-5fd7-47ac-addc-40b5e3e2b144", 50.8468, 2.9498, "Europe/Brussels", "BELLEWAERDE"),
    "gardaland" to ParkEntityInfo("gardaland", "Gardaland", "043211c0-76f2-4456-89f8-4001be01018d", 45.4553, 10.7137, "Europe/Rome", "GARDALAND"),
    "mirabilandia" to ParkEntityInfo("mirabilandia", "Mirabilandia", "8bd6937c-71da-4c56-b780-600de69ba874", 44.3378, 12.2634, "Europe/Rome", "MIRABILANDIA"),
    "liseberg" to ParkEntityInfo("liseberg", "Liseberg", "93142d7e-024a-4877-9c72-f8e904a37c0c", 57.6946, 11.9934, "Europe/Stockholm", "LISEBERG"),
    "energylandia" to ParkEntityInfo("energylandia", "Energylandia", "d13baede-ab6d-419e-930a-ce7029a092e5", 49.9972, 19.4124, "Europe/Warsaw", "ENERGYLANDIA"),
    "canadaw" to ParkEntityInfo("canadaw", "Canada's Wonderland", "66f5d97a-a530-40bf-a712-a6317c96b06d", 43.8430, -79.5390, "America/Toronto", "CANADA_WONDERLAND"),
    "altontowers" to ParkEntityInfo("altontowers", "Alton Towers", "0d8ea921-37b1-4a9a-b8ef-5b45afea847b", 52.9875, -1.8864, "Europe/London", "ALTON_TOWERS"),
    "thorpe" to ParkEntityInfo("thorpe", "Thorpe Park", "b08d9272-d070-4580-9fcd-375270b191a7", 51.4045, -0.5147, "Europe/London", "THORPE_PARK"),
    "chessington" to ParkEntityInfo("chessington", "Chessington World", "ae959d1f-9fcc-4aab-8063-71e641fa57f4", 51.3478, -0.3172, "Europe/London", "CHESSINGTON"),
    "paultons" to ParkEntityInfo("paultons", "Paultons Park", "6535c36f-ea51-4156-824e-f304b27fb1f6", 50.9472, -1.5528, "Europe/London", "PAULTONS_PARK"),
    "blackpool" to ParkEntityInfo("blackpool", "Blackpool Pleasure", "3782a489-b9ca-428f-8bb5-4de4fc38d815", 53.7925, -3.0558, "Europe/London", "BLACKPOOL"),
    "dmk" to ParkEntityInfo("dmk", "Magic Kingdom", "75ea578a-adc8-4116-a54d-dccb60765ef9", 28.4177, -81.5812, "America/New_York", "DMK"),
    "epcot" to ParkEntityInfo("epcot", "Disney EPCOT", "47f90d2c-e191-4239-a466-5892ef59a88b", 28.3747, -81.5494, "America/New_York", "EPCOT"),
    "dhs" to ParkEntityInfo("dhs", "Hollywood Studios", "288747d1-8b4f-4a64-867e-ea7c9b27bad8", 28.3575, -81.5583, "America/New_York", "DHS"),
    "dak" to ParkEntityInfo("dak", "Animal Kingdom", "1c84a229-8862-4648-9c71-378ddd2c7693", 28.3553, -81.5901, "America/New_York", "ANIMAL_KINGDOM"),
    "dlc" to ParkEntityInfo("dlc", "Disneyland California", "7340550b-c14d-4def-80bb-acdb51d49a66", 33.8121, -117.9190, "America/Los_Angeles", "DISNEYLAND_CALIFORNIA"),
    "dca" to ParkEntityInfo("dca", "California Adventure", "832fcd51-ea19-4e77-85c7-75d5843b127c", 33.8061, -117.9190, "America/Los_Angeles", "DISNEY_CALIFORNIA_ADVENTURE"),
    "usf" to ParkEntityInfo("usf", "Universal Studios FL", "eb3f4560-2383-4a36-9152-6b3e5ed6bc57", 28.4750, -81.4682, "America/New_York", "UNIVERSAL_STUDIOS_FLORIDA"),
    "islands_adventure" to ParkEntityInfo("islands_adventure", "Islands of Adventure", "267615cc-8943-4c2a-ae2c-5da728ca591f", 28.4710, -81.4720, "America/New_York", "UNIVERSAL_ISLANDS_ADVENTURE"),
    "epic_universe" to ParkEntityInfo("epic_universe", "Universal Epic Universe", "12dbb85b-265f-44e6-bccf-f1faa17211fc", 28.4350, -81.4420, "America/New_York", "UNIVERSAL_EPIC_UNIVERSE"),
    "universal_hollywood" to ParkEntityInfo("universal_hollywood", "Universal Hollywood", "bc4005c5-8c7e-41d7-b349-cdddf1796427", 34.1381, -118.3534, "America/Los_Angeles", "UNIVERSAL_HOLLYWOOD"),
    "seaworld_orl" to ParkEntityInfo("seaworld_orl", "SeaWorld Orlando", "27d64dee-d85e-48dc-ad6d-8077445cd946", 28.4114, -81.4611, "America/New_York", "SEAWORLD_ORLANDO"),
    "bg_tampa" to ParkEntityInfo("bg_tampa", "Busch Gardens Tampa", "fc40c99a-be0a-42f4-a483-1e939db275c2", 28.0372, -82.4214, "America/New_York", "BUSCH_GARDENS_TAMPA"),
    "silver_dollar_city" to ParkEntityInfo("silver_dollar_city", "Silver Dollar City", "d21fac4f-1099-4461-849c-0f8e0d6e85a6", 36.6672, -93.3389, "America/Chicago", "SILVER_DOLLAR_CITY"),
    "dollywood" to ParkEntityInfo("dollywood", "Dollywood", "7502308a-de08-41a3-b997-961f8275ab3c", 35.7953, -83.5311, "America/New_York", "DOLLYWOOD"),
)

@JsonClass(generateAdapter = true)
data class LiveQueueWaitTime(
    @param:Json(name = "waitTime") val waitTime: Int? = null,
)

@JsonClass(generateAdapter = true)
data class LiveQueueData(
    @param:Json(name = "STANDBY") val standby: LiveQueueWaitTime? = null,
)

@JsonClass(generateAdapter = true)
data class LiveShowtime(
    @param:Json(name = "type") val type: String? = null,
    @param:Json(name = "startTime") val startTime: String? = null,
    @param:Json(name = "endTime") val endTime: String? = null,
)

@JsonClass(generateAdapter = true)
data class LiveEntityItem(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "entityType") val entityType: String? = null,
    @param:Json(name = "status") val status: String? = null,
    @param:Json(name = "queue") val queue: LiveQueueData? = null,
    @param:Json(name = "showtimes") val showtimes: List<LiveShowtime> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LiveResponse(
    @param:Json(name = "id") val id: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "liveData") val liveData: List<LiveEntityItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrentData(
    @param:Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @param:Json(name = "weather_code") val weatherCode: Int = 0,
)

@JsonClass(generateAdapter = true)
data class OpenMeteoWeatherResponse(
    @param:Json(name = "current") val current: OpenMeteoCurrentData? = null,
)

@JsonClass(generateAdapter = true)
data class WarnerCorrecaminosRide(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "state") val state: String = "",
    @param:Json(name = "waitTimeMins") val waitTimeMins: Float = 0f,
    @param:Json(name = "canReserve") val canReserve: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class QueueTimesRide(
    @param:Json(name = "id") val id: Int = 0,
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "is_open") val isOpen: Boolean = false,
    @param:Json(name = "wait_time") val waitTime: Int = 0,
)

@JsonClass(generateAdapter = true)
data class QueueTimesLand(
    @param:Json(name = "id") val id: Int = 0,
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "rides") val rides: List<QueueTimesRide> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class QueueTimesResponse(
    @param:Json(name = "lands") val lands: List<QueueTimesLand> = emptyList(),
    @param:Json(name = "rides") val rides: List<QueueTimesRide> = emptyList(),
)

@Suppress("unused")
sealed class WearRequestResult {
    data class Success(val data: WearQueueData) : WearRequestResult()
    object NoConnection : WearRequestResult()
    object Timeout : WearRequestResult()
}

object WearQueueRepository {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val liveAdapter = moshi.adapter(LiveResponse::class.java)
    private val weatherAdapter = moshi.adapter(OpenMeteoWeatherResponse::class.java)
    private val correcaminosListAdapter = moshi.adapter<List<WarnerCorrecaminosRide>>(
        com.squareup.moshi.Types.newParameterizedType(List::class.java, WarnerCorrecaminosRide::class.java)
    )
    private val queueTimesAdapter = moshi.adapter(QueueTimesResponse::class.java)
    private val showListAdapter = moshi.adapter<List<WearShowState>>(
        com.squareup.moshi.Types.newParameterizedType(List::class.java, WearShowState::class.java)
    )
    private val genericMapAdapter = moshi.adapter<Map<String, Any>>(
        com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )
    private val genericListOfMapsAdapter = moshi.adapter<List<Map<String, Any>>>(
        com.squareup.moshi.Types.newParameterizedType(
            List::class.java,
            com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
        ),
    )

    private const val FIRESTORE_API_KEY = "AIzaSyBqvzCKVMZRbeBSDGSSqcvYaJPh-5Qy7_8"
    private const val CONTINUOUS_SHOW_THRESHOLD_MINUTES = 45
    private const val CALENDAR_CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    private val calendarCache = mutableMapOf<String, WearParkCalendarData>()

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

    /**
     * Solicita la información del parque. Intenta primero vía Data Layer con la app del teléfono.
     * Si no hay teléfono conectado o la app no responde dentro del tiempo límite, realiza una consulta directa por internet.
     */
    suspend fun requestParkData(context: Context, parkId: String): WearRequestResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var hasConnectedNodes = false

        try {
            val nodeClient = Wearable.getNodeClient(context)
            val nodes = nodeClient.connectedNodes.await()
            if (nodes.isNotEmpty()) {
                hasConnectedNodes = true
                val messageClient = Wearable.getMessageClient(context)
                for (node in nodes) {
                    messageClient.sendMessage(node.id, "/select_park", parkId.toByteArray(Charsets.UTF_8)).await()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (hasConnectedNodes) {
            // Esperar a que la app del teléfono responda y envíe los datos actualizados al reloj
            repeat(8) {
                delay(500.milliseconds)
                val currentData = WearDataStore.getQueueData(context)
                val lastUpdated = WearDataStore.getLastUpdatedMillis(context)
                if (currentData != null && currentData.parkId == parkId && lastUpdated >= startTime) {
                    return@withContext WearRequestResult.Success(currentData)
                }
            }
        }

        // Si no hay teléfono conectado o no respondió a tiempo, intentar consulta directa por internet
        val directData = fetchDirectFromApi(context, parkId)
        if (directData != null) {
            return@withContext WearRequestResult.Success(directData)
        }

        val cachedData = WearDataStore.getQueueData(context)
        if (cachedData != null && cachedData.parkId == parkId) {
            return@withContext WearRequestResult.Success(cachedData)
        }

        return@withContext WearRequestResult.NoConnection
    }

    fun getTimeZoneForPark(parkId: String): String {
        return PARK_ENTITIES[parkId]?.timeZone ?: "Europe/Madrid"
    }

    suspend fun fetchShowsDirect(parkId: String): List<WearShowState> = withContext(Dispatchers.IO) {
        val parkInfo = PARK_ENTITIES[parkId] ?: PARK_ENTITIES["warner"]!!
        fetchShowsForPark(parkInfo, cachedLiveResponse = null)
    }

    fun getCachedParkCalendar(parkId: String): WearParkCalendarData? {
        val cached = calendarCache[parkId] ?: return null
        return if ((System.currentTimeMillis() - cached.fetchedAtMillis) < CALENDAR_CACHE_TTL_MS) {
            cached
        } else {
            null
        }
    }

    suspend fun fetchParkCalendar(
        parkId: String,
        forceRefresh: Boolean = false,
    ): WearParkCalendarData = withContext(Dispatchers.IO) {
        val parkInfo = PARK_ENTITIES[parkId] ?: PARK_ENTITIES["warner"]!!
        if (!forceRefresh) {
            val cached = getCachedParkCalendar(parkInfo.id)
            if (cached != null) return@withContext cached
        }

        val fetched = coroutineScope {
            val scheduleDeferred = async { fetchScheduleForPark(parkInfo) }
            val forecastDeferred = async { fetchForecastForPark(parkInfo) }
            Pair(scheduleDeferred.await(), forecastDeferred.await())
        }

        val result = WearParkCalendarData(
            parkId = parkInfo.id,
            timeZone = parkInfo.timeZone,
            schedule = fetched.first,
            forecastByDate = fetched.second,
            fetchedAtMillis = System.currentTimeMillis(),
        )
        if (result.schedule.isNotEmpty() || result.forecastByDate.isNotEmpty()) {
            calendarCache[parkInfo.id] = result
        }
        result
    }

    private fun fetchScheduleForPark(parkInfo: ParkEntityInfo): List<WearScheduleDay> {
        return try {
            if (parkInfo.id == "isla_magica") {
                val url = "https://firestore.googleapis.com/v1/projects/proyecto-queue-hub/databases/(default)/documents/park_schedules/isla_magica?key=$FIRESTORE_API_KEY"
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return emptyList()
                    val body = response.body.string()
                    val root = genericMapAdapter.fromJson(body) ?: return emptyList()
                    val fields = root["fields"] as? Map<*, *> ?: return emptyList()
                    val rawJsonObj = fields["raw_json"] as? Map<*, *> ?: return emptyList()
                    val rawJson = rawJsonObj["stringValue"] as? String ?: return emptyList()
                    parseScheduleJson(rawJson, parkInfo.id)
                }
            } else {
                val url = "https://api.themeparks.wiki/v1/entity/${parkInfo.scheduleId}/schedule"
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return emptyList()
                    val body = response.body.string()
                    parseScheduleJson(body, parkInfo.id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseScheduleJson(rawJson: String, parkId: String): List<WearScheduleDay> {
        val scheduleList: List<Map<String, Any>>? = try {
            genericListOfMapsAdapter.fromJson(rawJson)
        } catch (_: Exception) {
            try {
                val rootMap = genericMapAdapter.fromJson(rawJson)
                val rawEntries = rootMap?.get("schedule") as? List<*>
                rawEntries?.mapNotNull { item ->
                    @Suppress("UNCHECKED_CAST")
                    item as? Map<String, Any>
                }
            } catch (_: Exception) {
                null
            }
        }

        if (scheduleList.isNullOrEmpty()) return emptyList()

        val groupedByDate = scheduleList
            .filter { entry ->
                val d = entry["date"] as? String
                d != null && d.length >= 10
            }
            .groupBy { entry -> (entry["date"] as String).substring(0, 10) }

        val resultList = mutableListOf<WearScheduleDay>()
        groupedByDate.entries.forEach { mapEntry ->
            val date = mapEntry.key
            val entries = mapEntry.value
            val activeEntries = entries.filter { (it["type"] as? String)?.uppercase(Locale.ROOT) != "CLOSED" }
            if (activeEntries.isNotEmpty()) {
                val sorted = activeEntries.sortedBy { it["openingTime"] as? String ?: "" }
                when {
                    sorted.size >= 3 -> {
                        val early = sorted[0]
                        val reg = sorted[1]
                        val special = sorted[2]
                        resultList.add(
                            WearScheduleDay(
                                date = date,
                                type = "OPERATING",
                                openingTime = reg["openingTime"] as? String,
                                closingTime = reg["closingTime"] as? String,
                                extendedOpeningTime = early["openingTime"] as? String,
                                extendedClosingTime = early["closingTime"] as? String,
                                specialOpeningTime = special["openingTime"] as? String,
                                specialClosingTime = special["closingTime"] as? String,
                                hasExtended = true,
                                hasSpecial = true,
                            ),
                        )
                    }
                    sorted.size == 2 -> {
                        if (parkId == "warner") {
                            val reg = sorted[0]
                            val ext = sorted[1]
                            resultList.add(
                                WearScheduleDay(
                                    date = date,
                                    type = "OPERATING",
                                    openingTime = reg["openingTime"] as? String,
                                    closingTime = reg["closingTime"] as? String,
                                    extendedOpeningTime = ext["openingTime"] as? String,
                                    extendedClosingTime = ext["closingTime"] as? String,
                                    hasExtended = true,
                                ),
                            )
                        } else {
                            val ext = sorted[0]
                            val reg = sorted[1]
                            resultList.add(
                                WearScheduleDay(
                                    date = date,
                                    type = "OPERATING",
                                    openingTime = reg["openingTime"] as? String,
                                    closingTime = reg["closingTime"] as? String,
                                    extendedOpeningTime = ext["openingTime"] as? String,
                                    extendedClosingTime = ext["closingTime"] as? String,
                                    hasExtended = true,
                                ),
                            )
                        }
                    }
                    else -> {
                        val single = sorted[0]
                        resultList.add(
                            WearScheduleDay(
                                date = date,
                                type = "OPERATING",
                                openingTime = single["openingTime"] as? String,
                                closingTime = single["closingTime"] as? String,
                            ),
                        )
                    }
                }
            } else {
                resultList.add(WearScheduleDay(date = date, type = "CLOSED"))
            }
        }
        return resultList.sortedBy { it.date }
    }

    private fun fetchForecastForPark(parkInfo: ParkEntityInfo): Map<String, WearForecastDay> {
        if (parkInfo.id == "isla_magica") return emptyMap()
        return try {
            val url = "https://firestore.googleapis.com/v1/projects/proyecto-queue-hub/databases/(default)/documents/park_forecasts/${parkInfo.forecastDocId}?key=$FIRESTORE_API_KEY"
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyMap()
                val body = response.body.string()
                val root = genericMapAdapter.fromJson(body) ?: return emptyMap()
                val fields = root["fields"] as? Map<*, *> ?: return emptyMap()
                val predictionsField = fields["predictions"] as? Map<*, *> ?: return emptyMap()
                val arrayValue = predictionsField["arrayValue"] as? Map<*, *> ?: return emptyMap()
                val values = arrayValue["values"] as? List<*> ?: return emptyList<WearForecastDay>().associateBy { it.date }

                val limitDateStr = try {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone(parkInfo.timeZone)).apply {
                        add(Calendar.DAY_OF_YEAR, 60)
                    }
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone(parkInfo.timeZone)
                    }.format(cal.time)
                } catch (_: Exception) {
                    "9999-12-31"
                }

                val result = LinkedHashMap<String, WearForecastDay>()
                values.forEach { rawItem ->
                    val itemMap = rawItem as? Map<*, *> ?: return@forEach
                    val mapValue = itemMap["mapValue"] as? Map<*, *> ?: return@forEach
                    val itemFields = mapValue["fields"] as? Map<*, *> ?: return@forEach

                    val date = readFirestoreString(itemFields, "date")
                    if (date.length < 10 || date > limitDateStr) return@forEach

                    result[date.substring(0, 10)] = WearForecastDay(
                        date = date.substring(0, 10),
                        crowdLevel = readFirestoreString(itemFields, "crowdLevel"),
                        status = readFirestoreString(itemFields, "status"),
                        avgWaitTime = readFirestoreAvgWait(itemFields),
                        recommendation = readFirestoreString(itemFields, "recommendation"),
                        isHoliday = readFirestoreBool(itemFields, "isHoliday"),
                        isBridgeDay = readFirestoreBool(itemFields, "isBridgeDay"),
                        isSchoolVacation = readFirestoreBool(itemFields, "isSchoolVacation"),
                        holidayName = readFirestoreString(itemFields, "holidayName").takeIf { it.isNotBlank() },
                    )
                }
                result
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun readFirestoreString(fields: Map<*, *>, key: String): String {
        val wrapper = fields[key] as? Map<*, *> ?: return ""
        return wrapper["stringValue"] as? String ?: ""
    }

    private fun readFirestoreAvgWait(fields: Map<*, *>): Int {
        val wrapper = fields["avgWaitTime"] as? Map<*, *> ?: return 0
        val intStr = wrapper["integerValue"] as? String
        if (intStr != null) return intStr.toIntOrNull() ?: 0
        val num = wrapper["integerValue"] as? Number ?: wrapper["doubleValue"] as? Number
        return num?.toInt() ?: 0
    }

    private fun readFirestoreBool(fields: Map<*, *>, key: String): Boolean {
        val wrapper = fields[key] as? Map<*, *> ?: return false
        return wrapper["booleanValue"] as? Boolean ?: false
    }

    private suspend fun fetchDirectFromApi(context: Context, parkId: String): WearQueueData? = withContext(Dispatchers.IO) {
        val parkInfo = PARK_ENTITIES[parkId] ?: PARK_ENTITIES["warner"]!!

        val fetched = coroutineScope {
            val wikiLiveDeferred = if (parkId != "isla_magica" && parkId != "warner") {
                async { fetchThemeParksWikiLive(parkInfo.entityId) }
            } else {
                null
            }
            val ridesDeferred = async {
                when (parkId) {
                    "isla_magica" -> fetchIslaMagicaRides()
                    "warner" -> fetchWarnerRides(parkInfo.entityId)
                    else -> wikiLiveDeferred?.await()?.let { extractThemeParksWikiRides(it) } ?: emptyList()
                }
            }
            val showsDeferred = async {
                fetchShowsForPark(parkInfo, cachedLiveResponse = wikiLiveDeferred?.await())
            }
            val weatherDeferred = async {
                fetchWeather(parkInfo.lat, parkInfo.lon)
            }
            Triple(ridesDeferred.await(), showsDeferred.await(), weatherDeferred.await())
        }
        val rides = fetched.first
        val shows = fetched.second
        val weather = fetched.third

        if (rides.isEmpty()) return@withContext null

        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val crowdLevel = calculateCrowdLevel(rides)
        val currentLang = WearDataStore.getLanguageCode(context)

        val queueData = WearQueueData(
            parkId = parkInfo.id,
            parkName = parkInfo.name,
            lastUpdated = currentTime,
            isParkOpen = rides.any { it.isOpen },
            crowdLevel = crowdLevel,
            temp = weather?.current?.temperature2m,
            weatherCode = weather?.current?.weatherCode,
            rides = rides,
            shows = shows,
            timeZone = parkInfo.timeZone,
            languageCode = currentLang
        )

        val jsonString = moshi.adapter(WearQueueData::class.java).toJson(queueData)
        WearDataStore.saveQueueData(context, jsonString)

        try {
            val updater = TileService.getUpdater(context)
            updater.requestUpdate(ParkQueueTileService::class.java)
            updater.requestUpdate(ParkShowsTileService::class.java)
        } catch (_: Exception) {}

        return@withContext queueData
    }

    private fun fetchWarnerRides(entityId: String): List<WearRideState> {
        val correcaminosRides = try {
            val request = Request.Builder()
                .url("https://pasecorrecaminos.es/api/api/guest/rides")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body.string()
                    correcaminosListAdapter.fromJson(body) ?: emptyList()
                } else {
                    emptyList()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }

        val allQTRides = try {
            val request = Request.Builder()
                .url("https://queue-times.com/parks/298/queue_times.json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body.string()
                    val parsed = queueTimesAdapter.fromJson(body)
                    if (parsed != null) {
                        parsed.lands.flatMap { it.rides } + parsed.rides
                    } else {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }
        } catch (_: Exception) {
            emptyList()
        }

        val rawRides: List<WearRideState> = if (correcaminosRides.isNotEmpty()) {
            // Filtrar duplicados técnicos de Correcaminos ([RESERVA], [BEACH]) igual que en la app de Android
            val ridesMapped = correcaminosRides
                .filter { cr ->
                    val up = cr.name.uppercase()
                    !up.contains("[RESERVA]") && !up.contains("[BEACH]")
                }
                .map { cr ->
                    val rawState = cr.state.lowercase()
                    val rideStatus = when {
                        rawState.contains("closed_indefinitely") || rawState.contains("cerrado_indefinidamente") || rawState.contains("closed today") || rawState.contains("cerrado hoy") || rawState.contains("cerrada hoy") -> "CLOSED_TODAY"
                        rawState.contains("not_operat") || rawState.contains("no operat") || rawState.contains("no operativ") -> "NOT_OPERATING"
                        rawState.contains("maintenance") || rawState.contains("mantenimiento") || rawState.contains("revis") -> "REFURBISHMENT"
                        rawState.contains("temporal") || rawState.contains("cerrada temporal") || rawState.contains("testing") || rawState.contains("pruebas") || rawState.contains("test") || rawState.contains("down") || rawState.contains("parada") || rawState.contains("aver") || rawState.contains("tecnic") || rawState.contains("técnic") -> "DOWN"
                        rawState.contains("open") || rawState.contains("operating") || rawState.contains("abiert") || rawState.contains("funcion") || rawState.contains("lleno") || rawState.contains("aforo") || (rawState.contains("full") && !rawState.contains("closed")) -> "OPERATING"
                        else -> "CLOSED"
                    }
                    val isOpen = rideStatus == "OPERATING"
                    WearRideState(
                        name = cr.name,
                        waitTime = if (isOpen) cr.waitTimeMins.toInt() else 0,
                        isOpen = isOpen,
                        status = rideStatus
                    )
                }.toMutableList()

            // Añadir únicamente las atracciones que no aparecen en Correcaminos pero sí en Queue-Times
            // (ej. Escuela de Conducción, Oso Yogui, etc.)
            allQTRides
                .filter { !it.name.uppercase().contains("[RESERVA]") && !it.name.uppercase().contains("[BEACH]") }
                .forEach { qtr ->
                    val normalizedQT = qtr.name.lowercase().replace("??", "o").replace("??", "u")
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
                    if (!exists) {
                        ridesMapped.add(
                            WearRideState(
                                name = qtr.name,
                                waitTime = if (qtr.isOpen) qtr.waitTime else 0,
                                isOpen = qtr.isOpen,
                                status = if (qtr.isOpen) "OPERATING" else "CLOSED"
                            )
                        )
                    }
                }
            ridesMapped
        } else if (allQTRides.isNotEmpty()) {
            // Fallback 1: Queue-Times completo si falla Correcaminos
            allQTRides
                .filter { !it.name.uppercase().contains("[RESERVA]") && !it.name.uppercase().contains("[BEACH]") }
                .map { qtr ->
                    WearRideState(
                        name = qtr.name,
                        waitTime = if (qtr.isOpen) qtr.waitTime else 0,
                        isOpen = qtr.isOpen,
                        status = if (qtr.isOpen) "OPERATING" else "CLOSED"
                    )
                }
        } else {
            // Fallback 2: ThemeParks.wiki (conservando nombre crudo para filtrar [HSN])
            fetchThemeParksWikiLive(entityId)?.let { extractThemeParksWikiRides(it, preserveRawName = true) } ?: emptyList()
        }

        // Aplicar filtrado de modo normal (ocultar HSN y pasajes del terror) y normalización de nombres de PW
        return rawRides
            .filterNot { ride ->
                val up = ride.name.uppercase()
                up.contains("[HSN]") ||
                    up.contains("LA MONJA") ||
                    (up.contains("MONJA") && !up.contains("MONJAS")) ||
                    up.contains("IT EXPERIENCE") ||
                    up.contains("CRIME ALLEY")
            }
            .map { ride ->
                ride.copy(name = normalizeWarnerRideName(ride.name))
            }
            .distinctBy { it.name.lowercase() }
    }

    private fun fetchThemeParksWikiLive(entityId: String): LiveResponse? {
        return try {
            val url = "https://api.themeparks.wiki/v1/entity/$entityId/live"
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseBody = response.body.string()
                    liveAdapter.fromJson(responseBody)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun extractThemeParksWikiRides(parsed: LiveResponse, preserveRawName: Boolean = false): List<WearRideState> {
        return parsed.liveData
            .filter { it.entityType == "ATTRACTION" || it.entityType == null }
            .map { item ->
                val isOpen = item.status == "OPERATING"
                val waitTime = item.queue?.standby?.waitTime ?: 0
                val displayName = if (preserveRawName) item.name else cleanRideName(item.name)
                val normalizedStatus = when (item.status?.uppercase()) {
                    "OPERATING" -> "OPERATING"
                    "DOWN" -> "DOWN"
                    "REFURBISHMENT" -> "REFURBISHMENT"
                    else -> "CLOSED"
                }
                WearRideState(
                    name = displayName,
                    waitTime = if (isOpen) waitTime else 0,
                    isOpen = isOpen,
                    status = normalizedStatus
                )
            }
    }

    private fun fetchShowsForPark(
        parkInfo: ParkEntityInfo,
        cachedLiveResponse: LiveResponse? = null,
    ): List<WearShowState> {
        val firestoreShows = fetchShowsFromFirestore(parkInfo)
        if (firestoreShows.isNotEmpty()) {
            return firestoreShows
        }
        if (parkInfo.id == "isla_magica") {
            return emptyList()
        }
        val live = cachedLiveResponse ?: fetchThemeParksWikiLive(parkInfo.entityId) ?: return emptyList()
        return extractThemeParksWikiShows(live)
    }

    private fun fetchShowsFromFirestore(parkInfo: ParkEntityInfo): List<WearShowState> {
        return try {
            val url = "https://firestore.googleapis.com/v1/projects/proyecto-queue-hub/databases/(default)/documents/park_shows/${parkInfo.id}?key=$FIRESTORE_API_KEY"
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body.string()
                val root = genericMapAdapter.fromJson(body) ?: return emptyList()
                val fields = root["fields"] as? Map<*, *> ?: return emptyList()
                val rawJsonObj = fields["raw_json"] as? Map<*, *> ?: return emptyList()
                val rawJson = rawJsonObj["stringValue"] as? String ?: return emptyList()

                val parsedShows = showListAdapter.fromJson(rawJson) ?: return emptyList()
                val todayParkStr = try {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone(parkInfo.timeZone)
                    }.format(Date())
                } catch (_: Exception) {
                    ""
                }

                parsedShows.map { show ->
                    val filteredDates = if (todayParkStr.isNotEmpty() && show.dates.isNotEmpty()) {
                        show.dates.filterKeys { it >= todayParkStr }
                    } else {
                        show.dates
                    }
                    show.copy(dates = filteredDates)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractThemeParksWikiShows(parsed: LiveResponse): List<WearShowState> {
        return parsed.liveData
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

                val normalizedStatus = when (liveItem.status?.uppercase()) {
                    "OPERATING" -> "OPERATING"
                    "DOWN" -> "DOWN"
                    "REFURBISHMENT" -> "REFURBISHMENT"
                    else -> "CLOSED"
                }

                WearShowState(
                    id = liveItem.id,
                    name = liveItem.name,
                    locationName = null,
                    status = normalizedStatus,
                    showtimes = formattedTimes,
                    durationMinutes = if (hasRange) null else detectedDuration,
                    source = "ThemeParks.wiki"
                )
            }
            .toList()
    }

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

    private fun fetchIslaMagicaRides(): List<WearRideState> {
        return try {
            val request = Request.Builder().url("https://signaling.islamagica.es/publica/json_estado_atracciones.php").build()
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body.string()
                val mapType = com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                val adapter = moshi.adapter<Map<String, Any>>(mapType)
                val rawData = adapter.fromJson(body) ?: return emptyList()

                val rides = mutableListOf<WearRideState>()
                ISLA_MAGICA_NAMES.entries.forEach { entry ->
                    val info = rawData[entry.key] as? Map<*, *>
                    if (info != null) {
                        val waitTime = (info["tiempo_espera"] as? Number)?.toInt() ?: 0
                        val estadoStr = info["estado"] as? String ?: ""
                        val isOpen = estadoStr.contains("Abierta", ignoreCase = true)
                        rides.add(
                            WearRideState(
                                name = entry.value,
                                waitTime = if (isOpen) waitTime else 0,
                                isOpen = isOpen
                            )
                        )
                    }
                }
                rides
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun fetchWeather(lat: Double, lon: Double): OpenMeteoWeatherResponse? {
        return try {
            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code"
            val req = Request.Builder().url(weatherUrl).build()
            val resp = httpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                val body = resp.body.string()
                weatherAdapter.fromJson(body)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun cleanRideName(rawName: String): String {
        var name = rawName.replace(Regex("""\[.*?]"""), "").trim()
        if (name.contains(" - ")) {
            val parts = name.split(" - ")
            if (parts.size >= 2) {
                val potentialName = parts.drop(1).joinToString(" - ").trim()
                if (potentialName.isNotEmpty()) {
                    name = potentialName
                }
            }
        }
        return name
    }

    private fun normalizeWarnerRideName(fullName: String): String {
        val cleanName = fullName.replace(Regex("""\[.*?]"""), "").trim()
        val upper = cleanName.uppercase()
        if (upper.contains("KIOSKO") || upper.contains("SNACK") || upper.contains("FOOD") ||
            upper.contains("RESTAURANTE") || upper.contains("TIENDA") || upper.contains("BUFFET") || upper.contains("GRILL")) {
            return formatTitleCaseIfNeeded(cleanName)
        }
        val simplified = when {
            upper.contains("EXPEDIENTES") || upper.contains("WARREN") -> "Expedientes Warren"
            upper.contains("CANDIES") || upper.contains("CHRISTMAS CANDIES") -> "ACME Factory: Christmas Candies 🎄"
            upper.contains("TRUCO") || upper.contains("TRATO") -> "ACME Factory: Truco o Trato 🎃"
            upper.contains("ACME FACTORY") -> "ACME Factory"
            upper.contains("GHOST TOWN") -> "Ghost Town Scare Zone 🎃"
            upper.contains("DIONESIUM") -> "Dionesium Escape 🎃"

            upper.contains("GOTHAM CITY ESCAPE") || upper.contains("GOTHAM CITY SCAPE") || (upper.contains("BATMAN") && upper.contains("GOTHAM")) -> "Batman Gotham City Scape"
            upper.contains("SUPERMAN") -> "Superman"
            upper.contains("SHADOWS OF ARKHAM") || upper.contains("ARKHAM") -> "Shadows of Arkham"
            upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> "Stuntfall"
            upper.contains("ENIGMA") && !upper.contains("ENIGMATIX") -> "Venganza de Enigma"
            upper.contains("ENIGMATIX") -> "Enigmatix"
            upper.contains("CORRECAMINOS") -> "Correcaminos Bip Bip"
            upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> "Tom & Jerry Picnic en el parque"
            upper.contains("COASTER EXPRESS") || upper.contains("COASTER-EXPRESS") -> "Coaster Express"
            upper.contains("RÁPIDOS ACME") || upper.contains("RAPIDOS ACME") -> "Rápidos ACME"
            upper.contains("RÍO BRAVO") || upper.contains("RIO BRAVO") -> "Río Bravo"
            upper.contains("CATARATAS SALVAJES") -> "Cataratas Salvajes"
            upper.contains("HOTEL EMBRUJADO") -> "Hotel Embrujado"
            upper.contains("CINE TOUR") -> "Cine Tour"
            upper.contains("CARROS DE LA MINA") -> "Los Carros de la Mina"
            upper.contains("COCHES LOCOS") && upper.contains("PATO LUCAS") -> "Los Coches Locos del Pato Lucas"
            upper.contains("COCHES DE CHOQUE") && upper.contains("JOKER") -> "Los Coches de Choque de El Joker"
            upper.contains("ACADEMIA DE PILOTOS") -> "Academia de Pilotos"
            upper.contains("CARROUSEL") || upper.contains("CARRUSEL") || upper.contains("CAROUSEL") -> "Cartoon Carousel"
            upper.contains("LA AVENTURA DE SCOOBY-DOO") || (upper.contains("SCOOBY") && (upper.contains("AVENTURA") || upper.contains("ADVENTURE"))) -> "La Aventura de Scooby-Doo"
            (upper.contains("SCOOBY") && (upper.contains("TAZAS") || upper.contains("TEA") || upper.contains("MISTERY") || upper.contains("MYSTERY") || upper.contains("SCOOBY-DOO'S"))) -> "Las Tazas de Scooby-Doo"
            upper.contains("CORREO AÉREO") -> "Correo Aéreo"
            upper.contains("COHETES ESPACIALES") || (upper.contains("COHETES") && upper.contains("MARCIANO")) -> "Cohetes Espaciales"
            upper.contains("CONVOY DE CAMIONES") -> "Convoy de Camiones"
            upper.contains("PIOLÍN") && upper.contains("AUTOBÚS") -> "Paseo en Autobús de Piolín y Silvestre"
            upper.contains("EMERGENCIAS PATO LUCAS") -> "Emergencias Pato Lucas"
            upper.contains("LINDO GATITO") -> "He Visto un Lindo Gatito"
            upper.contains("COYOTE") && (upper.contains("EXPLOSIÓN") || upper.contains("EXPLOSION")) -> "Wile E. Coyote: Zona de Explosión"
            upper.contains("ESCUELA DE CONDUCCIÓN") || upper.contains("ESCUELA DE CONDUCCION") -> "Escuela de Conducción Yabba-Dabba-Doo"
            upper.contains("CAPTURA DE GOSSAMER") -> "La Captura de Gossamer"
            upper.contains("A TODA MÁQUINA") || upper.contains("A TODA MAQUINA") -> "¡A Toda Máquina!"
            upper.contains("LEX LUTHOR") -> "Lex Luthor Invertatrón"
            upper.contains("FREEZE") -> "Mr. Freeze: Fábrica de Hielo"
            upper.contains("OSO YOGUI") -> "Oso Yogui"
            else -> cleanName
        }
        return formatTitleCaseIfNeeded(simplified)
    }

    private fun formatTitleCaseIfNeeded(simplified: String): String {
        return if (simplified.all { it.isUpperCase() || !it.isLetter() } && simplified.length > 4) {
            simplified.lowercase().split(" ").joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }
        } else {
            simplified
        }
    }

    fun calculateCrowdLevel(rides: List<WearRideState>): String {
        val openRides = rides.filter { it.isOpen }
        if (openRides.isEmpty()) return "CERRADO"
        val targetRides = openRides.sortedByDescending { it.waitTime }.take(10)
        val avg = if (targetRides.isNotEmpty()) targetRides.sumOf { it.waitTime } / targetRides.size else 0
        return when {
            avg < 10 -> "MUY BAJA"
            avg in 10..19 -> "BAJA"
            avg in 20..29 -> "MEDIA"
            avg in 30..44 -> "ALTA"
            avg in 45..59 -> "MUY ALTA"
            else -> "EXTREMA"
        }
    }

    fun getZoneForRide(parkId: String, rideName: String): String {
        return WearRideFilterHelper.getZoneForRide(parkId, rideName)
    }

    fun getMinimumHeight(parkId: String, rideName: String): Int {
        return WearRideFilterHelper.getMinimumHeight(parkId, rideName)
    }

    fun getMinSoloHeight(parkId: String, rideName: String): Int {
        return WearRideFilterHelper.getMinSoloHeight(parkId, rideName)
    }

    fun getMaximumHeight(parkId: String, rideName: String): Int? {
        return WearRideFilterHelper.getMaximumHeight(parkId, rideName)
    }

    fun isWaterRide(parkId: String, rideName: String): Boolean {
        return WearRideFilterHelper.isWaterRide(parkId, rideName)
    }

    fun getPinnedIndex(parkId: String, rideName: String): Int {
        return WearRideFilterHelper.getPinnedIndex(parkId, rideName)
    }
}
