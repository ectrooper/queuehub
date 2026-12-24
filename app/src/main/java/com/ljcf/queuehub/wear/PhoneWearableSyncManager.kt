package com.ljcf.queuehub.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.ljcf.queuehub.data.CrowdLevelCalculator
import com.ljcf.queuehub.data.QueueTimesApi
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.simplifyRideName
import com.ljcf.queuehub.widget.RideWidgetState
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@JsonClass(generateAdapter = true)
data class WearRideState(
    val name: String,
    val waitTime: Int,
    val isOpen: Boolean,
    val status: String? = null,
)

@JsonClass(generateAdapter = true)
data class WearShowState(
    val id: String = "",
    val name: String = "",
    val locationName: String? = null,
    @param:Json(name = "status") val status: String = "OPERATING",
    val dates: Map<String, List<String>> = emptyMap(),
    val showtimes: List<String> = emptyList(),
    val durationMinutes: Int? = null,
    val durationText: String? = null,
    val source: String = "Web Oficial",
)

@JsonClass(generateAdapter = true)
data class WearQueueData(
    val parkId: String,
    val parkName: String,
    val lastUpdated: String,
    val isParkOpen: Boolean,
    val crowdLevel: String? = null,
    val temp: Double? = null,
    val weatherCode: Int? = null,
    val rides: List<WearRideState> = emptyList(),
    val shows: List<WearShowState> = emptyList(),
    val timeZone: String? = null,
    val languageCode: String? = "es"
)

object PhoneWearableSyncManager {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(WearQueueData::class.java)

    /**
     * Sincroniza los datos actuales del parque con los dispositivos Wear OS conectados.
     */
    suspend fun syncDataToWear(
        context: Context,
        parkId: String,
        rides: List<RideWidgetState>,
        isParkOpen: Boolean,
        crowdLevel: String?,
        temp: Double?,
        weatherCode: Int? = null,
        shows: List<WearShowState> = emptyList(),
        timeZone: String? = null,
    ): Unit = withContext(Dispatchers.IO) {
        try {
            val park = ThemePark.entries.firstOrNull { it.id == parkId } ?: ThemePark.WARNER
            val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val currentLangCode = com.ljcf.queuehub.data.AppLanguage.getSelectedLanguage(context).code

            val wearRides = rides.map {
                WearRideState(
                    name = it.name,
                    waitTime = it.waitTime,
                    isOpen = it.isOpen,
                    status = it.status.name
                )
            }

            val finalCrowdLevel = if (!isParkOpen || wearRides.none { it.isOpen }) {
                "CERRADO"
            } else {
                crowdLevel ?: try {
                    CrowdLevelCalculator.calculate(rides.map { Ride(id = 0, name = it.name, isOpen = it.isOpen, waitTime = it.waitTime) })
                } catch (_: Exception) {
                    "BAJA"
                }
            }

            val wearData = WearQueueData(
                parkId = park.id,
                parkName = park.displayName,
                lastUpdated = currentTime,
                isParkOpen = isParkOpen,
                crowdLevel = finalCrowdLevel,
                temp = temp,
                weatherCode = weatherCode,
                rides = wearRides,
                shows = shows,
                timeZone = timeZone ?: park.timeZone,
                languageCode = currentLangCode
            )

            val jsonString = adapter.toJson(wearData)

            val putDataMapReq = PutDataMapRequest.create("/queue_data").apply {
                dataMap.putString("json_data", jsonString)
                dataMap.putString("language_code", currentLangCode)
                dataMap.putLong("timestamp", System.currentTimeMillis())
            }

            val putDataReq = putDataMapReq.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(putDataReq).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Carga y sincroniza los datos para un parque específico de forma asíncrona.
     */
    fun fetchAndSyncPark(context: Context, parkId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val park = ThemePark.entries.firstOrNull { it.id == parkId } ?: ThemePark.WARNER
                
                val ridesResponse = async { QueueTimesApi.instance.getQueueTimes(park) }.await()
                val isParkOpen = async {
                    try { QueueTimesApi.instance.isParkOpen(park) } catch (_: Exception) { true }
                }.await()
                val crowdLevel = async {
                    try { QueueTimesApi.instance.getParkCrowdLevel(park) } catch (_: Exception) { null }
                }.await()
                val weatherDeferred = async {
                    try { QueueTimesApi.instance.getCurrentWeather(park) } catch (_: Exception) { null }
                }
                val showsDeferred = async {
                    try { QueueTimesApi.instance.getParkShows(park) } catch (_: Exception) { emptyList() }
                }
                val weather = weatherDeferred.await()
                val rawShows = showsDeferred.await()

                val todayParkStr = try {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone(park.timeZone)
                    }.format(Date())
                } catch (_: Exception) {
                    ""
                }

                val wearShows = rawShows.map { show ->
                    val filteredDates = if (todayParkStr.isNotEmpty() && show.dates.isNotEmpty()) {
                        show.dates.filterKeys { it >= todayParkStr }
                    } else {
                        show.dates
                    }
                    WearShowState(
                        id = show.id,
                        name = show.name,
                        locationName = show.locationName,
                        status = show.status.name,
                        dates = filteredDates,
                        showtimes = show.showtimes,
                        durationMinutes = show.durationMinutes,
                        durationText = show.durationText,
                        source = show.source
                    )
                }

                val rawRides = (ridesResponse.lands.flatMap { it.rides } + ridesResponse.rides)
                    .distinctBy { it.id }
                    .let { list ->
                        if (park == ThemePark.WARNER) {
                            list.filterNot { ride ->
                                val up = ride.name.uppercase()
                                up.contains("[HSN]") ||
                                    up.contains("LA MONJA") ||
                                    (up.contains("MONJA") && !up.contains("MONJAS")) ||
                                    up.contains("IT EXPERIENCE") ||
                                    up.contains("CRIME ALLEY")
                            }
                        } else if (park == ThemePark.PORT_AVENTURA) {
                            list.filterNot { it.name.contains("Makamanu Trail", ignoreCase = true) }
                        } else {
                            list
                        }
                    }

                val rideStates = rawRides.map { ride ->
                    val normalizedName = if (park == ThemePark.WARNER) {
                        simplifyRideName(ride.name, park)
                    } else {
                        ride.name
                    }
                    RideWidgetState(
                        name = normalizedName,
                        waitTime = ride.waitTime,
                        isOpen = ride.isOpen,
                        status = ride.status
                    )
                }.distinctBy { it.name.lowercase() }

                syncDataToWear(
                    context = context,
                    parkId = park.id,
                    rides = rideStates,
                    isParkOpen = isParkOpen,
                    crowdLevel = crowdLevel ?: CrowdLevelCalculator.calculate(rawRides),
                    temp = weather?.temperature2m,
                    weatherCode = weather?.weatherCode,
                    shows = wearShows,
                    timeZone = park.timeZone
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
