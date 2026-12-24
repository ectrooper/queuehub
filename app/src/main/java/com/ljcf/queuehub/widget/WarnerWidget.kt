package com.ljcf.queuehub.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.SizeMode
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.ColorFilter
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.ljcf.queuehub.ui.components.SeasonalLogoTheme
import com.google.firebase.database.*
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.simplifyRideName
import com.ljcf.queuehub.data.QueueTimesApi
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.RideStatus
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.CrowdLevelCalculator
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.time.Duration.Companion.milliseconds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.location.LocationManager
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import org.osmdroid.util.GeoPoint
import com.ljcf.queuehub.data.RideFilterHelper
import com.ljcf.queuehub.data.RideRowItem
import com.ljcf.queuehub.ui.MapPOI
import com.ljcf.queuehub.ui.POIType
import com.ljcf.queuehub.data.ThemeParksEntity

@JsonClass(generateAdapter = true)
data class RideWidgetState(
    val name: String,
    val waitTime: Int,
    val isOpen: Boolean,
    val isHighWait: Boolean = false,
    val status: RideStatus = if (isOpen) RideStatus.OPERATING else RideStatus.CLOSED,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val type: POIType = POIType.ATTRACTION
)

@JsonClass(generateAdapter = true)
data class WidgetDataState(
    val lastUpdated: String,
    val rides: List<RideWidgetState>,
    val errorMessage: String? = null,
    val isRefreshing: Boolean = false,
    val isParkOpen: Boolean = true,
    val temp: Double? = null,
    val weatherCode: Int? = null,
    val tempUnit: String = "C",
    val crowdLevel: String? = null,
    val bannerActive: Boolean = false,
    val bannerType: String = "info",
    val bannerParkId: String = "",
    val userLat: Double? = null,
    val userLon: Double? = null,
    val isInPark: Boolean = false,
    val distUnit: String = "KM",
    val mapPOIs: List<RideWidgetState> = emptyList()
)

class WarnerWidget : GlanceAppWidget() {
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    companion object {
        val DATA_KEY = stringPreferencesKey("warner_rides_data")
        val ANIM_LIMIT_KEY = intPreferencesKey("warner_rides_anim_limit")
        val FILTER_MENU_OPEN = booleanPreferencesKey("widget_filter_menu_open")
        val ACTIVE_FILTER = stringPreferencesKey("widget_active_filter")
        val SORT_BY_WAIT = booleanPreferencesKey("widget_sort_by_wait")

        private val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        suspend fun refreshData(context: Context) = withContext(Dispatchers.IO) {
            val globalPrefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
            val tempUnit = globalPrefs.getString("temp_unit", "C") ?: "C"

            val glanceIds = try {
                GlanceAppWidgetManager(context).getGlanceIds(WarnerWidget::class.java)
            } catch (_: Exception) {
                emptyList()
            }
            if (glanceIds.isEmpty()) return@withContext

            glanceIds.forEach { id ->
                var parkId = "warner"
                var sortByWaitTimeOnly = false
                var isHsnActive = false
                // First, display the loading/refreshing indicator immediately
                try {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                        parkId = prefs[stringPreferencesKey("selected_park_id")] ?: "warner"
                        sortByWaitTimeOnly = prefs[SORT_BY_WAIT] ?: false
                        isHsnActive = prefs[booleanPreferencesKey("is_hsn_active")] ?: false
                        val mutablePrefs = prefs.toMutablePreferences()
                        mutablePrefs.apply {
                            this[ANIM_LIMIT_KEY] = 0 // Reset animation limit
                            val currentJson = this[DATA_KEY]
                            if (currentJson != null) {
                                try {
                                    val currentState = moshi.adapter(WidgetDataState::class.java).fromJson(currentJson)
                                    if (currentState != null) {
                                        this[DATA_KEY] = moshi.adapter(WidgetDataState::class.java).toJson(currentState.copy(isRefreshing = true))
                                    }
                                } catch (_: Exception) {}
                            } else {
                                val placeholderState = WidgetDataState(
                                    lastUpdated = "--/-- --:--",
                                    rides = emptyList(),
                                    errorMessage = null,
                                    isRefreshing = true
                                )
                                this[DATA_KEY] = moshi.adapter(WidgetDataState::class.java).toJson(placeholderState)
                            }
                        }
                        mutablePrefs
                    }
                    WarnerWidget().update(context, id)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val activePark = ThemePark.entries.firstOrNull { it.id == parkId } ?: ThemePark.WARNER

                // Load wait times for the active widget park
                try {
                    val fetchResult = coroutineScope {
                        val responseDeferred = async { QueueTimesApi.instance.getQueueTimes(activePark) }
                        val isParkOpenDeferred = async {
                            try {
                                QueueTimesApi.instance.isParkOpen(activePark)
                            } catch (_: Exception) {
                                false
                            }
                        }
                        val weatherDeferred = async {
                            try {
                                QueueTimesApi.instance.getCurrentWeather(activePark)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        val crowdLevelDeferred = async {
                            try {
                                QueueTimesApi.instance.getParkCrowdLevel(activePark)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        val bannerDeferred = async {
                            try {
                                val dbUrl = "https://proyecto-queue-hub-default-rtdb.europe-west1.firebasedatabase.app"
                                val ref = FirebaseDatabase.getInstance(dbUrl).getReference("config/banner")
                                suspendCancellableCoroutine<DataSnapshot?> { continuation ->
                                    ref.get().addOnSuccessListener { continuation.resume(it) }
                                             .addOnFailureListener { continuation.resume(null) }
                                }
                            } catch (_: Exception) {
                                null
                            }
                        }
                        val locationsDeferred = async {
                            try {
                                QueueTimesApi.instance.getParkLocations(activePark)
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        WidgetFetchResult(
                            response = responseDeferred.await(),
                            isParkOpen = isParkOpenDeferred.await(),
                            weather = weatherDeferred.await(),
                            crowdLevel = crowdLevelDeferred.await(),
                            bannerSnapshot = bannerDeferred.await(),
                            locations = locationsDeferred.await()
                        )
                    }
                    val response = fetchResult.response
                    val isParkOpen = fetchResult.isParkOpen
                    val weather = fetchResult.weather
                    var crowdLevel = fetchResult.crowdLevel
                    val bannerSnapshot = fetchResult.bannerSnapshot
                    val locations = fetchResult.locations ?: emptyList()

                    // Detección de ubicación
                    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    var userLat: Double? = null
                    var userLon: Double? = null
                    var isInPark = false
                    val distUnit = globalPrefs.getString("dist_unit", "KM") ?: "KM"

                    if (globalPrefs.getBoolean("location_usage_enabled", false)) {
                        try {
                            val location = when {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                        ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                }
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                                    locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                }
                                else -> null
                            }

                            if (location != null) {
                                userLat = location.latitude
                                userLon = location.longitude
                                val userPos = GeoPoint(userLat, userLon)
                                val parkPos = GeoPoint(activePark.lat, activePark.lon)
                                isInPark = userPos.distanceToAsDouble(parkPos) <= 2000.0
                            }
                        } catch (_: Exception) {}
                    }
                    
                    val banners = mutableListOf<Triple<Boolean, String, String>>()
                    
                    // 1. Módulos nuevos
                    bannerSnapshot?.children?.forEach { child ->
                        if (child.hasChild("active")) {
                            banners.add(Triple(
                                child.child("active").getValue(Boolean::class.java) ?: false,
                                child.child("type").getValue(String::class.java) ?: "info",
                                child.child("park_id").getValue(String::class.java) ?: ""
                            ))
                        }
                    }

                    // 2. Formato antiguo en la raíz
                    if (bannerSnapshot?.hasChild("message_es") == true && bannerSnapshot.hasChild("active")) {
                        banners.add(Triple(
                            bannerSnapshot.child("active").getValue(Boolean::class.java) ?: false,
                            bannerSnapshot.child("type").getValue(String::class.java) ?: "info",
                            bannerSnapshot.child("park_id").getValue(String::class.java) ?: ""
                        ))
                    }

                    val relevantBanners = banners.filter { banner ->
                        val active = banner.first
                        val pId = banner.third
                        active && (pId.isEmpty() || pId.split(",").any { it.trim().equals(parkId, ignoreCase = true) })
                    }

                    val isHsn = isHsnActive && activePark == ThemePark.WARNER

                    val bannerActive = relevantBanners.isNotEmpty()
                    val bannerType = if (relevantBanners.any { it.second == "error" }) "error"
                                     else if (relevantBanners.any { it.second == "warning" }) "warning"
                                     else "info"
                    val bannerParkId = ""
                    
                    val aggregator = mutableListOf<Ride>()
                    response.lands.forEach { land ->
                        aggregator.addAll(land.rides)
                    }
                    aggregator.addAll(response.rides)

                    // Filtrar pasajes y eventos navideños del listado de tiempos para Warner
                    if (activePark == ThemePark.WARNER) {
                        if (isHsn) {
                            aggregator.retainAll {
                                val up = it.name.uppercase()
                                up.contains("GOTHAM CITY ESCAPE") ||
                                up.contains("ENIGMA") ||
                                up.contains("SUPERMAN") ||
                                up.contains("ARKHAM") ||
                                up.contains("HOTEL") ||
                                up.contains("LEX LUTHOR") ||
                                up.contains("COASTER") ||
                                up.contains("JOKER") ||
                                up.contains("CHOQUE") ||
                                up.contains("PASAJE") ||
                                up.contains("PASAGE") ||
                                up.contains("HORROR") ||
                                up.contains("[HSN]") ||
                                up.startsWith("[")
                            }
                        } else {
                            aggregator.removeAll { 
                                val up = it.name.uppercase()
                                up.contains("[HSN]") ||
                                up.contains("LA MONJA") ||
                                (up.contains("MONJA") && !up.contains("MONJAS")) ||
                                up.contains("IT EXPERIENCE") ||
                                up.contains("CRIME ALLEY")
                            }
                        }
                    }

                    // Unified sorting according to requested specifications
                    val allUnique = aggregator.distinctBy { it.id }

                    if (isParkOpen) {
                        crowdLevel = if (isHsn) {
                            val openHsn = allUnique.filter { it.isOpen }
                            val avg = if (openHsn.isNotEmpty()) openHsn.sumOf { it.waitTime } / openHsn.size else 0
                            when {
                                avg < 10 -> "MUY BAJA"
                                avg in 10..19 -> "BAJA"
                                avg in 20..29 -> "MEDIA"
                                avg in 30..44 -> "ALTA"
                                avg in 45..59 -> "MUY ALTA"
                                else -> "EXTREMA"
                            }
                        } else CrowdLevelCalculator.calculate(allUnique)
                    }
                    
                    val sortedAll = if (sortByWaitTimeOnly) {
                        val openAll = allUnique.filter { it.isOpen }.sortedByDescending { it.waitTime }
                        val closedAll = allUnique.filter { !it.isOpen }.sortedBy { it.name }
                        openAll + closedAll
                    } else {
                        val pinnedRides = allUnique.filter { activePark.getPinnedIndex(it.name) != -1 }
                            .sortedBy { activePark.getPinnedIndex(it.name) }
                        val restRides = allUnique.filter { activePark.getPinnedIndex(it.name) == -1 }
                        val openRest = restRides.filter { it.isOpen }.sortedByDescending { it.waitTime }
                        val closedRest = restRides.filter { !it.isOpen }.sortedBy { it.name }
                        pinnedRides + openRest + closedRest
                    }

                    val orderedRides = sortedAll.map { ride ->
                        val loc = locations.find { isMatch(it.name, ride.name, activePark) }
                        RideWidgetState(
                            name = ride.name,
                            waitTime = ride.waitTime,
                            isOpen = ride.isOpen,
                            isHighWait = ride.isHighWait,
                            status = ride.status,
                            latitude = loc?.location?.latitude,
                            longitude = loc?.location?.longitude
                        )
                    }

                    // Build MapPOIs for distance filter (parity with App)
                    val baseMapAttractions = locations
                        .filterNot { loc ->
                            val up = loc.name.uppercase()
                            (activePark == ThemePark.WARNER && 
                            (up.contains("WARREN") || up.contains("EXPEDIENTES") || up.contains("TUBO DE LA RISA")) && 
                            loc.id != "warner-warren") ||
                            (!isHsn && activePark == ThemePark.WARNER && (
                                up.contains("LLORONA") ||
                                up.contains("SLASHER") ||
                                up.contains("HUNT CLUB") ||
                                up.contains("[HSN]") ||
                                up.contains("CRONOHORROR") ||
                                up.contains("EVIL PARTY") ||
                                up.contains("ETERNAL WINTER") ||
                                up.contains("OLD WEST INVASION") ||
                                up.contains("ETERNA NOCHE")
                            ))
                        }
                        .mapNotNull { loc ->
                            val ride = allUnique.find { isMatch(loc.name, it.name, activePark) }
                            
                            val pType = when (loc.entityType.uppercase(Locale.getDefault())) {
                                "RESTAURANT" -> {
                                    if (isHsn) {
                                        val up = loc.name.uppercase(Locale.getDefault())
                                        if (up.contains("GOTHAM CITY GRILL") || up.contains("JACK") || up.contains("ROBINSON") || 
                                            up.contains("CANTINA") || up.contains("COYOTE") || up.contains("STARBUCKS") || 
                                            up.contains("SWEET SHOP") || up.contains("JOKER CANDY") || up.contains("CATRINA")) {
                                            POIType.RESTAURANT
                                        } else null
                                    } else POIType.RESTAURANT
                                }
                                "SHOW" -> {
                                    if (isHsn) null else POIType.SHOW
                                }
                                else -> {
                                    if (isHsn) {
                                        val up = loc.name.uppercase(Locale.getDefault())
                                        if (up.contains("WARREN") || up.contains("EXPEDIENTES") || up.contains("CRIME ALLEY") || 
                                            up.contains("IT EXPERIENCE") || up.contains("LA MONJA") || 
                                            up.contains("PASAJE") || up.contains("PASAGE") || up.contains("HORROR") ||
                                            up.contains("LLORONA") || up.contains("HUNT CLUB") || up.contains("RIO BRAVO") || 
                                            up.contains("SLASHER") ||
                                            up.contains("[HSN]") || up.startsWith("[")) {
                                            POIType.TERROR_PASSAGE
                                        } else if (up.contains("GOTHAM CITY ESCAPE") || up.contains("GOTHAM CITY SCAPE") ||
                                                   (up.contains("BATMAN") && up.contains("GOTHAM")) ||
                                                   up.contains("ENIGMA") || 
                                                   up.contains("SUPERMAN") || up.contains("ARKHAM") || up.contains("SHADOWS") ||
                                                   up.contains("HOTEL") || up.contains("LEX LUTHOR") ||
                                                   up.contains("COASTER") || up.contains("JOKER") || up.contains("CHOQUE")) {
                                            POIType.ATTRACTION
                                        } else null
                                    } else POIType.ATTRACTION
                                }
                            } ?: return@mapNotNull null

                            val locLat = loc.location?.latitude
                            val locLon = loc.location?.longitude
                            if (locLat != null && locLon != null) {
                                val finalStatus = when {
                                    ride != null -> ride.status
                                    pType == POIType.ATTRACTION || pType == POIType.TERROR_PASSAGE -> RideStatus.NO_DATA
                                    else -> RideStatus.CLOSED
                                }
                                RideWidgetState(
                                    name = if (pType == POIType.ATTRACTION) simplifyRideName(loc.name, activePark) else loc.name,
                                    waitTime = ride?.waitTime ?: 0,
                                    isOpen = ride?.isOpen ?: false,
                                    isHighWait = ride?.isHighWait ?: false,
                                    status = finalStatus,
                                    latitude = locLat,
                                    longitude = locLon,
                                    type = pType
                                )
                            } else null
                        }

                    val hsnManualRides = if (isHsn) {
                        getHsnManualPois().map { poi ->
                            RideWidgetState(
                                name = poi.name,
                                waitTime = poi.waitTime,
                                isOpen = poi.status == RideStatus.OPERATING,
                                isHighWait = poi.waitTime >= 46,
                                status = poi.status,
                                latitude = poi.latitude,
                                longitude = poi.longitude,
                                type = poi.type
                            )
                        }
                    } else emptyList()

                    val mapPOIs = baseMapAttractions + hsnManualRides

                    val timestamp = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                    val widgetState = WidgetDataState(
                        lastUpdated = timestamp,
                        rides = orderedRides,
                        errorMessage = null,
                        isRefreshing = false,
                        isParkOpen = isParkOpen,
                        temp = weather?.temperature2m,
                        weatherCode = weather?.weatherCode,
                        tempUnit = tempUnit,
                        crowdLevel = crowdLevel,
                        bannerActive = bannerActive,
                        bannerType = bannerType,
                        bannerParkId = bannerParkId,
                        userLat = userLat,
                        userLon = userLon,
                        isInPark = isInPark,
                        distUnit = distUnit,
                        mapPOIs = mapPOIs
                    )

                    val stateJsonString = moshi.adapter(WidgetDataState::class.java).toJson(widgetState)

                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[DATA_KEY] = stateJsonString
                            this[ANIM_LIMIT_KEY] = 0
                        }
                    }
                    WarnerWidget().update(context, id)

                    // Incremental unfolding animation sequence (only animate the first 10 visible items)
                    val totalRides = orderedRides.size
                    if (totalRides > 0) {
                        val endLimit = minOf(10, totalRides)
                        for (limit in 1..endLimit) {
                            kotlinx.coroutines.delay(30.milliseconds) // Fast and elegant step-by-step unfolding
                            updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                                prefs.toMutablePreferences().apply {
                                        this[ANIM_LIMIT_KEY] = limit
                                }
                            }
                            WarnerWidget().update(context, id)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    try {
                        val timestamp = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                        var errorState = WidgetDataState(
                            lastUpdated = timestamp,
                            rides = emptyList(),
                            errorMessage = e.message ?: "Error de red",
                            isRefreshing = false
                        )
                        
                        updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                            prefs.toMutablePreferences().apply {
                                val currentJson = this[DATA_KEY]
                                if (currentJson != null) {
                                    try {
                                        val currentState = moshi.adapter(WidgetDataState::class.java).fromJson(currentJson)
                                        if (currentState != null) {
                                            errorState = currentState.copy(isRefreshing = false, errorMessage = e.message ?: "Error de red")
                                        }
                                    } catch (_: Exception) {}
                                }
                                this[DATA_KEY] = moshi.adapter(WidgetDataState::class.java).toJson(errorState)
                            }
                        }
                        WarnerWidget().update(context, id)
                    } catch (innerEx: Exception) {
                        innerEx.printStackTrace()
                    }
                }
            }
        }

        private fun normalizeForMatching(name: String): String {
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

        private fun isWarnerMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true

            val up1 = locName.uppercase(Locale.getDefault())
            val up2 = rideName.uppercase(Locale.getDefault())
            val is1Hsn = up1.contains("HSN") || up1.contains("[HSN]") || up1.contains("PASAJE")
            val is2Hsn = up2.contains("HSN") || up2.contains("[HSN]") || up2.contains("PASAJE")

            if (is1Hsn != is2Hsn) {
                if (n1.contains("arkham") && n2.contains("arkham")) return false
            }

            if (n1.contains("arkham") && n2.contains("arkham")) {
                val s1 = n1.contains("shadows") || n1.contains("asylum")
                val s2 = n2.contains("shadows") || n2.contains("asylum")
                if (s1 != s2) return false
            }

            // Distinguir atracciones de Scooby-Doo (Las Aventuras de Scooby-Doo vs Las Tazas de Scooby-Doo / Tea Party)
            val is1Tazas = n1.contains("tazas") || n1.contains("teaparty") || n1.contains("mistery") || n1.contains("mystery")
            val is2Tazas = n2.contains("tazas") || n2.contains("teaparty") || n2.contains("mistery") || n2.contains("mystery")
            val is1Aventura = n1.contains("aventura") || n1.contains("adventure")
            val is2Aventura = n2.contains("aventura") || n2.contains("adventure")

            if ((is1Tazas || is1Aventura) && (is2Tazas || is2Aventura)) {
                if (is1Tazas != is2Tazas || is1Aventura != is2Aventura) return false
            }

            val keywords = listOf(
                "enigma", "arkham", "gotham", "superman", "stuntfall", "coasterexpress",
                "cataratas", "bravo", "rapidosacme", "tom", "jerry", "scooby", "correcaminos",
                "patolucas", "joker", "yogui", "lexluthor", "freeze", "atodamaquina",
                "academiadepilotos", "cinetour", "carrosdelamina", "convoydecamiones",
                "piolin", "emergencias", "lindogatito", "coyote", "yabba", "gossamer",
                "carousel", "carrousel", "carrusel", "teaparty", "llorona", "huntclub", "slasher", "carroussel",
                "warren", "expedientes", "crimealley", "crime", "itexperience", "monja", "truco", "trato",
                "ghosttown", "ghost", "dionesium"
            )

            val isCarousel1 = n1.contains("carousel") || n1.contains("carrusel") || n1.contains("carrousel") || n1.contains("carroussel")
            val isCarousel2 = n2.contains("carousel") || n2.contains("carrusel") || n2.contains("carrousel") || n2.contains("carroussel")
            if (isCarousel1 && isCarousel2) return true

            for (key in keywords) {
                if (n1.contains(key) && n2.contains(key)) return true
            }

            return false
        }

        private fun isPamMatch(wikiName: String, speedyName: String): Boolean {
            val w = wikiName.uppercase(Locale.getDefault())
            val s = speedyName.uppercase(Locale.getDefault())
            return when {
                w.contains("TARÁNTULA") && s.contains("TARANTULA") -> true
                w.contains("MÁQUINA") && s.contains("MAQUINA") -> true
                w.contains("TIFÓN") && s.contains("TIFON") -> true
                w.contains("VÉRTIGO") && s.contains("VERTIGO") -> true
                w.contains("FIORDOS") && s.contains("FIORDOS") -> true
                w.contains("RÁPIDOS") && s.contains("RAPIDOS") -> true
                w.contains("CUEVA") && w.contains("TARÁNTULAS") && s.contains("CUEVA") -> true
                w.contains("PATRULLA CANINA") && s.contains("PATRULLA CANINA") -> true
                w.contains("HERO SPIN") && s.contains("HERO SPIN") -> true
                w.contains("DORA") && s.contains("DORA") -> true
                w.contains("CAZAMEDUSAS") && s.contains("CAZAMEDUSAS") -> true
                else -> false
            }
        }

        private fun isDollywoodMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("lightningrod", "bigbearmountain", "thunderhead", "wildeagle", "mysterymine", "firechaserexpress", "tennesseetornado", "dragonflier", "daredevilfalls", "blazingfury", "dollywoodexpress", "villagecarousel", "scrambler", "waltzingswinger", "demolitionderby", "skyrider", "rockinroadway", "busybees", "luckyducky", "piggyparade", "frogs", "lumberjacklifts", "treetoptower", "blackbeartrail", "madmockingbird", "greattreeswing", "barnstormer", "riverrampage")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isPlopsaDeMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("geforce", "skyscream", "bigwave", "dinosplash", "anubis", "freefall", "wickiesplash", "lighthousetower", "splashbattle", "express", "ghosthouse", "burgfalkenstein", "wolf", "tabaluga", "bounty", "riesenrutsche", "marienkafer", "schmetterling", "fischerboote", "beachrescue", "elfenflug", "riesentonnen", "verruckterbaum", "kleinewelle", "blumenturm", "biene", "balloon", "fahrschule", "redbaron", "skater", "playground", "speeltuin", "adventureforest", "abenteuerwald", "ballenbad", "billebad", "bienchen", "frogs", "frosche")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isMirabilandiaMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("katun", "ispeed", "divertical", "desmorace", "reset", "masterthai", "columbia", "discovery", "raratonga", "eldoradofalls", "oiltower", "golddigger", "goldriver", "buffalobill", "leprotto", "kmotion", "diavel", "streetfighter", "scrambler", "brontocars", "monosaurus", "reptilium", "bikatonga", "raptotana", "rexplorer", "casamatta", "santafe", "carosello", "ottoland", "eurowheel", "grotto", "autopolis", "riobravo", "autosplash", "grizzly", "rodeo", "pawpatrol", "bikinibottom", "rubblesrapids", "jellyfishjam", "dorasbigriver", "bootsballoons", "cowabungacarts", "bluriver", "bicisauro", "torrigeronimo", "aquilatonante", "simulatori", "kiddymonster", "walkingdead", "monosauro")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isBobbejaanlandMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("fury", "typhoon", "naga", "hammer", "sledge", "revolution", "mount", "mara", "dream", "catcher", "bob", "express", "okidoki", "el", "paso", "indiana", "river", "terra", "magma", "wild", "water", "speed", "resort", "big", "bang", "king", "kong", "naja", "kinderland", "playground", "speeltuin", "nauta", "azteca", "horse", "pedalo", "bootjes", "carrousel", "carousel", "monorail", "ferris", "wheel", "reuzenrad")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isPlopsaMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("ridetohappiness", "anubis", "heidi", "supersplash", "dinosplash", "bigwave", "grotegolf", "worldtrip", "reismetbumba", "plopwoods", "bosvanplop", "nachtwachtflyer", "draconis", "draak", "tractors", "tractorride", "flowery", "bloemenmolen", "rabbits", "konijntjes", "fallingtower", "valtoren", "merrygoround", "carrousel", "carousel", "bumballoon", "ballonnenkoets", "trafficpark", "verkeerspark", "wickiethebattle", "watergevecht", "animalcarousel", "dierenmolen", "ducks", "eendjes", "stormatsea", "stormopwind", "rockintug", "pirateship", "waterlilies", "waterlelies", "flyingbikes", "vliegendefietsen", "frogs", "kikkers", "playground", "speeltuin", "betsyfarm", "samsonmarie", "suspensionbridge", "hangbrug", "wipper", "torenvanbumba", "aardbeienmolen", "strawberry")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isChessingtonMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf("mandrill", "mayhem", "vampire", "dragon", "fury", "kobra", "gruffalo", "tiger", "rock", "croc", "drop", "rattlesnake", "ostrich", "stampede", "mamba", "strike", "tuktuk", "turmoil", "monkeyswinger", "barrelbailout", "trawler", "trouble", "seastorm", "junglerangers", "riverrafts", "treetop", "hoppers", "apprentice", "canopy", "capers", "elmer", "boulderdash", "tombblaster", "tinytruckers", "zufari", "carousel", "bluebarnacle", "griffin", "roomonthebroom", "sealife")
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isPaultonsMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "volkie", "cobra", "storm", "chaser", "edge", "farmyard", "farmhouse",
                "flyer", "pterosaur", "velociraptor", "boulderdash", "cyclonator",
                "auto", "academy", "magma", "catoppillar", "dino", "chase", "windmill",
                "towers", "buffalo", "falls", "water", "kingdom", "roundabout",
                "professor", "blast", "peppa", "balloon", "george", "dinosaur",
                "adventure", "daddy", "car", "grampy", "rabbit", "sailing", "club",
                "miss", "helicopter", "flight", "queen", "flying", "coach", "grandpa",
                "train", "boat", "trip", "splash", "spaceship", "playzone", "muddy",
                "puddles", "house", "tour", "jeeps", "temple", "heights", "little",
                "explorers", "play", "expedition", "express", "beastie", "burrow",
                "raging", "river", "log", "flume", "vikings", "rapids", "rio", "grande",
                "seal", "sky", "swings", "victorian", "carousel", "wild", "lands",
                "penguin", "enclosure", "aviaries", "flamingo"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isBlackpoolMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "bigone", "icon", "enso", "valhalla", "revolution", "infusion",
                "grandnational", "national", "bigdipper", "dipper", "steeplechase",
                "launchpad", "iceblast", "derbyracer", "dodgems", "redarrows",
                "skyforce", "avatar", "airbender", "streak", "wallace", "gromit",
                "thrillomatic", "hiram", "flyingmachines", "alice", "wonderland",
                "ghosttrain", "rivercaves", "rugrats", "avalanche", "krusty", "krab",
                "spongebob", "splashbash", "blueflyer", "dora", "diego", "fairyworld",
                "bikinibottom", "wonderpets", "gallopers", "carousel", "stobart",
                "convoy", "express", "alpinerallye", "backyardigans", "chinese",
                "maze", "impossible"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isToverlandMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "fenix", "troy", "boosterbike", "booster", "dwervelkring",
                "dwervelkolder", "wervelwind", "maximus", "blitzbahn", "blitz",
                "merlinsquest", "merlin", "djengu", "zork", "expedition", "pixarus",
                "dragonwatch", "scorpios", "toos", "toosexpress", "juju",
                "gardentour", "paarden", "tollymolly", "cocopaultje", "wirbelbaum",
                "fiasko", "appelcarrousel", "morrel", "simsala", "drakenslangen",
                "djumbo", "theekopjes", "toverhuis", "klimhoed", "doolhof",
                "magistralis", "waterfestijn", "sparky"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isBellewaerdeMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "amazonia", "huracan", "wakala", "boomerang", "dawson", "screaming", "eagle",
                "bengal", "river", "splash", "niagara", "houdini", "pirate", "piratenboot",
                "volador", "toro", "expresstrein", "hampi", "jungle", "carrousel", "koffietassen",
                "peterpan", "chute", "timber", "seesaw", "kikker", "vlinders", "ballonnen",
                "koets", "psssht", "minirad", "tuff", "cacao", "buggies"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isLisebergMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "helix", "balder", "valkyria", "lisebergbanan", "atmosfear", "luna",
                "mechanica", "loke", "aerospin", "flumeride", "kallerado", "kållerado",
                "underlandet", "gasten", "spokhotellet", "spökhotellet", "slanggungan",
                "slänggungan", "juke", "jukebox", "farfars", "blomsterkarusellen",
                "hanghai", "lisebergshjulet", "stormvag", "stormvåg", "rabalder",
                "stampbanan", "hogspanningen", "högspänningen", "hissningen", "cyklonen",
                "fisketuren", "kaffekoppen", "kaninlandsbanan", "lillalots", "skepp",
                "morotsresan", "flygis", "hoppalang", "hoppalång", "paradis", "turbo",
                "tempus", "kraftverket", "radiobilarna"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isCanadaWonderlandMatch(locName: String, rideName: String): Boolean {
            val n1 = normalizeForMatching(locName)
            val n2 = normalizeForMatching(rideName)
            if (n1 == n2) return true
            val keywords = listOf(
                "alpenfury", "leviathan", "yukon", "behemoth", "flightdeck", "timewarp",
                "vortex", "minebuster", "wildebeast", "bat", "dragonfyre", "backlot",
                "thefly", "thunderrun", "silverstreak", "ghoster", "snoopy", "taxijam",
                "droptower", "psyclone", "sledgehammer", "shockwave", "riptide", "nightmares",
                "crypt", "krachenwagen", "windseeker", "tundra", "lumberjack", "soaringtimbers",
                "skyhawk", "swingofthecentury", "viking", "klockwerks", "spinovator",
                "flyingcanoes", "timberwolf", "whitewater", "booblasters", "guardian",
                "carrousel", "swanlake", "kidzville", "eagles", "jokeys", "peanuts",
                "slingshot", "raceway", "swingtime", "treetop", "whirlybirds", "barracuda",
                "blackhole", "carnevil", "cornstalkers", "darkride", "demons", "gates",
                "carnage", "lakeside", "lagoon", "lazyriver", "moosehorn", "muskoka",
                "necropolis", "pumphouse", "spiritmanor", "splashstation", "sprayground",
                "undead", "supersoaker", "conjuring", "daredeviler", "plunge", "ruins",
                "trickortreat", "typhoon", "waterways", "whirlwinds", "wicked"
            )
            for (key in keywords) { if (n1.contains(key) && n2.contains(key)) return true }
            return false
        }

        private fun isMatch(locName: String, rideName: String, park: ThemePark): Boolean {
            return locName.equals(rideName, ignoreCase = true) || when (park) {
                ThemePark.WARNER -> isWarnerMatch(locName, rideName)
                ThemePark.PAM -> isPamMatch(locName, rideName)
                ThemePark.DOLLYWOOD -> isDollywoodMatch(locName, rideName)
                ThemePark.PLOPSA_BELGIUM -> isPlopsaMatch(locName, rideName)
                ThemePark.PLOPSA_DE -> isPlopsaDeMatch(locName, rideName)
                ThemePark.MIRABILANDIA -> isMirabilandiaMatch(locName, rideName)
                ThemePark.BOBBEJAANLAND -> isBobbejaanlandMatch(locName, rideName)
                ThemePark.CHESSINGTON -> isChessingtonMatch(locName, rideName)
                ThemePark.PAULTONS_PARK -> isPaultonsMatch(locName, rideName)
                ThemePark.BLACKPOOL -> isBlackpoolMatch(locName, rideName)
                ThemePark.TOVERLAND -> isToverlandMatch(locName, rideName)
                ThemePark.BELLEWAERDE -> isBellewaerdeMatch(locName, rideName)
                ThemePark.LISEBERG -> isLisebergMatch(locName, rideName)
                ThemePark.CANADA_WONDERLAND -> isCanadaWonderlandMatch(locName, rideName)
                else -> {
                    val n1 = normalizeForMatching(locName)
                    val n2 = normalizeForMatching(rideName)
                    n1 == n2 || n1.contains(n2) || n2.contains(n1)
                }
            }
        }

        private fun getHsnManualPois(): List<MapPOI> {
            return listOf(
                MapPOI("hsn-bravo-pasaje", "La Maldición de Río Bravo", 40.22880251559696, -3.595444311247852, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Old West Territory"),
                MapPOI("hsn-arkham-pasaje", "Arkham", 40.22848292942734, -3.5924090535152033, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-llorona-pasaje", "La Llorona", 40.228449503443606, -3.5945496505654035, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Old West Territory"),
                MapPOI("hsn-hunt-pasaje", "The Hunt Club", 40.23096536385893, -3.5937544497560947, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Movie World Studios"),
                MapPOI("hsn-slasher-pasaje", "Slasher Royale", 40.23033415359063, -3.5938616913191286, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Movie World Studios"),
                MapPOI("hsn-cronohorror", "Cronohorror", 40.23020542938548, -3.592864997821777, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-evil-party", "The Evil Party", 40.228963073925954, -3.5931304072365244, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-eternal-winter", "Eternal Winterland", 40.23098936388434, -3.592064418603521, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-old-west", "Old West Invasion", 40.22874715420883, -3.5951579611262368, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "Old West Territory"),
                MapPOI("hsn-dionesium", "Dionesium Escape", 40.229475125189154, -3.5935149281909298, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World", "22:30 / 23:30 / 00:30 / 01:30 / 02:30"),
                MapPOI("hsn-eterna-noche", "La Eterna Noche", 40.230483998014265, -3.593877602022882, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World", "00:00 a 02:30"),
                MapPOI("hsn-gotham-stage", "Escenario de Gotham City", 40.2291603518738, -3.5931611850638037, 0, RideStatus.OPERATING, POIType.SHOW, ThemePark.WARNER.id, "DC Super Heroes World", "Show bienvenida 21:50"),
                MapPOI("hsn-dj-gotham", "DJ Set Gotham City Plaza", 40.229120513375214, -3.593065600391173, 0, RideStatus.OPERATING, POIType.SHOW, ThemePark.WARNER.id, "DC Super Heroes World", "22:15 a 02:50"),
                MapPOI("hsn-rio-bravo-shop", "Río Bravo Outfitters", 40.22911415403406, -3.5953844773794312, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "Old West Territory"),
                MapPOI("hsn-metropolis-shop", "Metrópolis Boutique", 40.229360797764976, -3.5909582921397196, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-ace-shop", "Ace Chemical", 40.22882559280364, -3.59357546979247, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "DC Super Heroes World"),
                MapPOI("hsn-catrina", "La Catrina: Cena de los Muertos", 40.230533440424246, -3.5940501570373478, 0, RideStatus.OPERATING, POIType.RESTAURANT, ThemePark.WARNER.id, "Old West Territory")
            )
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                WidgetView()
            }
        }
    }
}

// Extensión para obtener dimensiones fijas que no escalan con la fuente del sistema
private val Int.fixedSp: TextUnit
    @Composable get() {
        val configuration = LocalContext.current.resources.configuration
        val fontScale = configuration.fontScale
        val screenWidth = configuration.run { screenWidthDp }
        
        // Aplicamos el mismo factor adaptativo que en la App:
        // Si la pantalla es estrecha, reducimos ligeramente el tamaño base.
        val adaptiveFactor = if (screenWidth < 360) (screenWidth / 375f).coerceIn(0.85f, 1f) else 1f
        
        return TextUnit((this.toFloat() * adaptiveFactor) / fontScale, TextUnitType.Sp)
    }

@SuppressLint("RestrictedApi")
@Composable
fun WidgetView() {
    val prefs = currentState<Preferences>()
    val jsonString = prefs[WarnerWidget.DATA_KEY]
    val parkId = prefs[stringPreferencesKey("selected_park_id")] ?: "warner"
    val isHsnActive = prefs[booleanPreferencesKey("is_hsn_active")] ?: false
    val activePark = ThemePark.entries.firstOrNull { it.id == parkId } ?: ThemePark.WARNER

    val context = LocalContext.current
    val currentLang = AppLanguage.getSelectedLanguage(context)

    val dataState: WidgetDataState? = try {
        if (!jsonString.isNullOrEmpty()) {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            moshi.adapter(WidgetDataState::class.java).fromJson(jsonString)
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    val activeFilter = prefs[WarnerWidget.ACTIVE_FILTER] ?: "destacadas"
    val widgetFilterMenuOpen = prefs[WarnerWidget.FILTER_MENU_OPEN] ?: false

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .cornerRadius(24.dp)
            .padding(16.dp)
    ) {
        // Encabezado
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .width(46.dp)
                    .height(46.dp)
                    .cornerRadius(23.dp)
                    .background(ColorProvider(R.color.white)),
                contentAlignment = Alignment.Center
            ) {
                val logoRes = if (activePark == ThemePark.WARNER && isHsnActive) R.drawable.logo_pw_hsn else activePark.logoRes
                Image(
                    provider = ImageProvider(logoRes),
                    contentDescription = activePark.displayName,
                    modifier = GlanceModifier.width(42.dp).height(42.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(12.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                val seasonalTheme = SeasonalLogoTheme.current()
                val titleBitmap = remember(context, seasonalTheme) {
                    createSeasonalWidgetTitleBitmap(
                        context = context,
                        text = "QUEUE Hub",
                        color = context.getColor(R.color.widget_gold),
                        sizeSp = 15f,
                        theme = seasonalTheme
                    )
                }
                val isSeasonalLogo = seasonalTheme != SeasonalLogoTheme.DEFAULT
                Image(
                    provider = ImageProvider(titleBitmap),
                    contentDescription = "QUEUE Hub",
                    modifier = GlanceModifier
                        .width(if (isSeasonalLogo) 108.dp else 90.dp)
                        .height(if (isSeasonalLogo) 28.dp else 20.dp)
                        .clickable(
                            actionStartActivity(
                                android.content.Intent(context, com.ljcf.queuehub.MainActivity::class.java).apply {
                                    putExtra("park_id", parkId)
                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        )
                )
                // Información del parque organizada en dos líneas para evitar desbordes
                val updatingLabel = when(currentLang) {
                    AppLanguage.EN -> "UPDATING..."
                    AppLanguage.FR -> "CHARGEMENT..."
                    AppLanguage.DE -> "AKTUALISIERUNG..."
                    AppLanguage.IT -> "AGGIORNAMENTO..."
                    AppLanguage.PT -> "ATUALIZANDO..."
                    AppLanguage.NL -> "BIJWERKEN..."
                    else -> "ACTUALIZANDO..."
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (dataState?.isRefreshing == true) updatingLabel 
                               else if (activePark == ThemePark.WARNER && isHsnActive) "HSN PARQUE WARNER"
                               else if (activePark == ThemePark.PAM) "P. ATRACCIONES MAD" 
                               else activePark.displayName.uppercase(),
                        style = TextStyle(
                            color = ColorProvider(
                                if (dataState?.isRefreshing == true)
                                    R.color.widget_gold
                                else
                                    R.color.widget_gray_text
                            ),
                            fontFamily = FontFamily("sans-serif"),
                            fontWeight = if (dataState?.isRefreshing == true) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.fixedSp
                        )
                    )
                    
                    if (dataState?.bannerActive == true && (dataState.bannerParkId.isEmpty() || dataState.bannerParkId == parkId)) {
                        val bannerIcon = when(dataState.bannerType) {
                            "error" -> "🚫"
                            "warning" -> "⚠️"
                            else -> "ℹ️"
                        }
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text(
                            text = bannerIcon,
                            style = TextStyle(fontSize = 10.fixedSp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier.padding(top = 2.dp)
                ) {
                    if (dataState != null && !dataState.isParkOpen) {
                        Row(
                            modifier = GlanceModifier
                                .background(ColorProvider(R.color.widget_dark_red))
                                .cornerRadius(3.dp)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TranslationProvider.translate("CERRADO_UPPER", currentLang),
                                style = TextStyle(
                                    color = ColorProvider(R.color.widget_light_red),
                                    fontFamily = FontFamily("sans-serif"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.fixedSp
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    if (dataState != null && dataState.isParkOpen && !dataState.crowdLevel.isNullOrEmpty()) {
                        val crowd = dataState.crowdLevel
                        val crowdUpper = crowd.uppercase()
                        val crowdColors = when {
                            crowdUpper.contains("MUY BAJA") || crowdUpper.contains("VERY_LOW") || crowdUpper.contains("VACIO") || crowdUpper.contains("VACÍO") -> {
                                R.color.widget_green to R.color.widget_dark_green
                            }
                            crowdUpper.contains("BAJA") || crowdUpper.contains("LOW") -> {
                                R.color.widget_green to R.color.widget_dark_green
                            }
                            crowdUpper.contains("EXTREME") || crowdUpper.contains("EXTREMA") -> {
                                R.color.widget_purple to R.color.widget_dark_purple
                            }
                            crowdUpper.contains("MUY ALTA") || crowdUpper.contains("VERY_HIGH") || crowdUpper.contains("LLENO") -> {
                                R.color.widget_light_red to R.color.widget_dark_red
                            }
                            crowdUpper.contains("ALTA") || crowdUpper.contains("HIGH") -> {
                                R.color.widget_light_red to R.color.widget_dark_red
                            }
                            else -> {
                                R.color.widget_gold to R.color.widget_orange
                            }
                        }
                        val textColor = crowdColors.first
                        val bgColor = crowdColors.second
                        Row(
                            modifier = GlanceModifier
                                .background(ColorProvider(bgColor))
                                .cornerRadius(3.dp)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_groups),
                                contentDescription = null,
                                modifier = GlanceModifier.width(8.dp).height(8.dp),
                                colorFilter = ColorFilter.tint(ColorProvider(textColor))
                            )
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Text(
                                text = TranslationProvider.translateCrowdLevel(crowd, currentLang),
                                style = TextStyle(
                                    color = ColorProvider(textColor),
                                    fontFamily = FontFamily("sans-serif"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.fixedSp
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    val tempValue = dataState?.temp
                    if (tempValue != null) {
                        val displayTempValue = if (dataState.tempUnit == "F") (tempValue * 9.0 / 5.0 + 32.0).toInt() else tempValue.toInt()
                        val tempSuffix = if (dataState.tempUnit == "F") "°F" else "°C"
                        Text(
                            text = "${getWeatherEmojiWidget(dataState.weatherCode)} $displayTempValue$tempSuffix",
                            style = TextStyle(
                                color = ColorProvider(
                                    if (dataState.isRefreshing)
                                        R.color.widget_gold
                                    else
                                        R.color.widget_gray_text
                                ),
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = if (dataState.isRefreshing) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.fixedSp
                            )
                        )
                    }
                }
            }

            // Circular manual refresh button mimicking actual design
            Box(
                modifier = GlanceModifier
                    .width(36.dp)
                    .height(36.dp)
                    .cornerRadius(18.dp)
                    .background(ColorProvider(R.color.widget_dark_blue))
                    .clickable(actionRunCallback<RefreshActionCallback>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(
                        if (dataState?.isRefreshing == true)
                            R.drawable.ic_refresh_animated
                        else
                            R.drawable.ic_refresh
                    ),
                    contentDescription = TranslationProvider.translate("WIDGET_RECARGAR", currentLang),
                    modifier = GlanceModifier
                        .width(16.dp)
                        .height(16.dp)
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(14.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = TranslationProvider.translate("TIEMPOS_DE_ESPERA", currentLang),
                style = TextStyle(
                    color = ColorProvider(R.color.widget_gold_alpha80),
                    fontSize = 10.fixedSp,
                    fontFamily = FontFamily("sans-serif"),
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .background(ColorProvider(R.color.widget_dark_blue))
                    .cornerRadius(12.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable(actionRunCallback<ToggleWidgetFilterMenuActionCallback>())
            ) {
                val filterNameLabel = when(activeFilter) {
                    "destacadas" -> "⭐"
                    "tiempos" -> "⏱️"
                    "zonas" -> "🗺️"
                    "acuaticas" -> "🌊"
                    "distancia" -> "📍"
                    "solo" -> "👤"
                    "maxima" -> "🚫"
                    "hsn_atracciones" -> "🎢"
                    "hsn_pasajes" -> "👻"
                    else -> "📏"
                }
                Image(
                    provider = ImageProvider(R.drawable.ic_filter),
                    contentDescription = "Filtro",
                    modifier = GlanceModifier.width(10.dp).height(10.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_gold))
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = filterNameLabel,
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_gold),
                        fontSize = 9.fixedSp,
                        fontFamily = FontFamily("sans-serif"),
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(4.dp))

        if (widgetFilterMenuOpen) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(R.color.widget_menu_bg))
                    .cornerRadius(12.dp)
                    .padding(6.dp)
            ) {
                val filters = if (activePark == ThemePark.WARNER && isHsnActive) {
                    listOf(
                        "tiempos" to "FILTER_TIEMPOS",
                        "zonas" to "FILTER_ZONAS",
                        "hsn_atracciones" to "HSN_FILTER_ATTRACTIONS",
                        "hsn_pasajes" to "HSN_FILTER_PASSAGES"
                    ).let { list ->
                        if (dataState?.isInPark == true) list + ("distancia" to "FILTER_DISTANCIA") else list
                    }
                } else {
                    listOf(
                        "destacadas" to "FILTER_DESTACADAS",
                        "tiempos" to "FILTER_TIEMPOS",
                        "zonas" to "FILTER_ZONAS",
                        "acuaticas" to "FILTER_ACUATICAS",
                        "altura" to "FILTER_ALTURA",
                        "solo" to "FILTER_SOLO",
                        "maxima" to "FILTER_MAXIMA"
                    ).let { list ->
                        if (dataState?.isInPark == true) list + ("distancia" to "FILTER_DISTANCIA") else list
                    }
                }
                filters.forEach { filter ->
                    val filterKey = filter.first
                    val translationKey = filter.second
                    val isSelected = activeFilter == filterKey
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(8.dp)
                            .background(
                                ColorProvider(
                                    if (isSelected)
                                        R.color.widget_gold_alpha15
                                    else
                                        android.R.color.transparent
                                )
                            )
                            .clickable(
                                actionRunCallback<SelectFilterActionCallback>(
                                    actionParametersOf(
                                        SelectFilterActionCallback.FilterKey to filterKey
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconUnicode = when(filterKey) {
                            "destacadas" -> "⭐"
                            "tiempos" -> "⏱️"
                            "zonas" -> "🗺️"
                            "acuaticas" -> "🌊"
                            "distancia" -> "📍"
                            "solo" -> "👤"
                            "maxima" -> "🚫"
                            "hsn_atracciones" -> "🎢"
                            "hsn_pasajes" -> "👻"
                            else -> "📏"
                        }
                        Text(
                            text = iconUnicode,
                            style = TextStyle(fontSize = 12.fixedSp)
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = TranslationProvider.translate(translationKey, currentLang),
                            style = TextStyle(
                                color = ColorProvider(
                                    if (isSelected)
                                        R.color.widget_gold
                                    else
                                        R.color.white
                                ),
                                fontSize = 11.fixedSp,
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        if (isSelected) {
                            Text(
                                text = "✔",
                                style = TextStyle(
                                    color = ColorProvider(R.color.widget_gold),
                                    fontSize = 11.fixedSp,
                                    fontFamily = FontFamily("sans-serif"),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
        }

        if (dataState == null) {
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = GlanceModifier.fillMaxWidth()
                ) {
                    Text(
                        text = TranslationProvider.translate("WIDGET_SIN_DATOS", currentLang),
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_gray_text),
                            fontSize = 12.fixedSp,
                            fontFamily = FontFamily("sans-serif"),
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Text(
                        text = TranslationProvider.translate("PULSE_PARA_CARGAR", currentLang),
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_gold),
                            fontSize = 10.fixedSp,
                            fontFamily = FontFamily("sans-serif"),
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier
                            .clickable(actionRunCallback<RefreshActionCallback>())
                            .padding(8.dp)
                    )
                }
            }
        } else {
            val rawRides = remember(dataState) {
                dataState.rides.map {
                    Ride(
                        id = it.name.hashCode(),
                        name = it.name,
                        isOpen = it.isOpen,
                        waitTime = it.waitTime,
                        lastUpdated = "",
                        isHighWait = it.isHighWait,
                        status = it.status
                    )
                }
            }

            val filterRows = remember(rawRides, activeFilter, currentLang, isHsnActive, dataState) {
                val mapAttractions = dataState.mapPOIs.map { r ->
                    MapPOI(
                        id = r.name,
                        name = r.name,
                        latitude = r.latitude ?: 0.0,
                        longitude = r.longitude ?: 0.0,
                        waitTime = r.waitTime,
                        status = r.status,
                        type = r.type,
                        parkId = activePark.id
                    )
                }
                RideFilterHelper.getFilteredRows(
                    park = activePark,
                    rides = rawRides,
                    filter = activeFilter,
                    lang = currentLang,
                    isHsn = isHsnActive,
                    userLocation = if (dataState.userLat != null && dataState.userLon != null) GeoPoint(dataState.userLat, dataState.userLon) else null,
                    mapAttractions = mapAttractions,
                    distUnit = dataState.distUnit
                )
            }

            if (filterRows.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                Text(
                    text = TranslationProvider.translate("SIN_ATRACCIONES_ACTIVAS", currentLang),
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_gray_text_alpha60),
                        fontSize = 13.fixedSp,
                        fontWeight = FontWeight.Medium
                    )
                )
                }
            } else {
                LazyColumn(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                ) {
                    items(filterRows) { rowItem ->
                        when (rowItem) {
                            is RideRowItem.HeaderRow -> {
                                val dividerColor = Color(0xFF5A4F31)
                                val miniLogoBitmap = remember { createMiniLogoBitmap(dividerColor.toArgb()) }
                                Column(modifier = GlanceModifier.fillMaxWidth()) {
                                    Row(
                                        modifier = GlanceModifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            provider = ImageProvider(miniLogoBitmap),
                                            contentDescription = null,
                                            modifier = GlanceModifier.width(9.dp).height(9.dp)
                                        )
                                        Box(
                                            modifier = GlanceModifier
                                                .defaultWeight()
                                                .height(1.3.dp)
                                                .background(ColorProvider(dividerColor))
                                        ) {}
                                        Spacer(modifier = GlanceModifier.width(6.dp))
                                        Text(
                                            text = rowItem.title.uppercase(),
                                            style = TextStyle(
                                                color = ColorProvider(R.color.widget_gold_alpha80),
                                                fontSize = 9.fixedSp,
                                                fontFamily = FontFamily("sans-serif"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Spacer(modifier = GlanceModifier.width(6.dp))
                                        Box(
                                            modifier = GlanceModifier
                                                .defaultWeight()
                                                .height(1.3.dp)
                                                .background(ColorProvider(dividerColor))
                                        ) {}
                                        Image(
                                            provider = ImageProvider(miniLogoBitmap),
                                            contentDescription = null,
                                            modifier = GlanceModifier.width(9.dp).height(9.dp)
                                        )
                                    }
                                }
                            }
                            is RideRowItem.RideRow -> {
                                val ride = rowItem.ride
                                val emoji = activePark.getEmojiForRide(ride.name)
                                Column(modifier = GlanceModifier.fillMaxWidth()) {
                                    Box(
                                        modifier = GlanceModifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                    ) {
                                        Row(
                                            modifier = GlanceModifier
                                                .fillMaxWidth()
                                                .background(ColorProvider(R.color.widget_dark_blue))
                                                .cornerRadius(12.dp)
                                                .padding(start = if (rowItem.distanceText != null) 6.dp else 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (rowItem.distanceText != null) {
                                                Text(
                                                    text = rowItem.distanceText,
                                                    style = TextStyle(
                                                        color = ColorProvider(R.color.widget_gold),
                                                        fontSize = 11.fixedSp,
                                                        fontFamily = FontFamily("sans-serif"),
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center
                                                    ),
                                                    modifier = GlanceModifier.width(48.dp).padding(end = 4.dp)
                                                )
                                            }

                                            if (emoji.startsWith("RES:")) {
                                                val resName = emoji.substring(4)
                                                @Suppress("DiscouragedApi")
                                                val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                                                if (resId != 0) {
                                                    Image(
                                                        provider = ImageProvider(resId),
                                                        contentDescription = null,
                                                        modifier = GlanceModifier.width(20.dp).height(20.dp)
                                                    )
                                                } else {
                                                    Text(text = "🎢", style = TextStyle(fontSize = 16.fixedSp))
                                                }
                                            } else {
                                                Text(
                                                    text = emoji,
                                                    style = TextStyle(fontSize = 16.fixedSp)
                                                )
                                            }
                                            Spacer(modifier = GlanceModifier.width(8.dp))
                                            Column(modifier = GlanceModifier.defaultWeight()) {
                                                Text(
                                                    text = simplifyRideName(ride.name, ThemePark.WARNER),
                                                    style = TextStyle(
                                                        color = ColorProvider(R.color.white),
                                                        fontSize = 12.fixedSp,
                                                        fontFamily = FontFamily("sans-serif"),
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                )
                                                if (rowItem.displaySubtext != null) {
                                                    Text(
                                                        text = rowItem.displaySubtext,
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_gold_alpha80),
                                                            fontSize = 9.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    )
                                                }
                                            }

                                            when (ride.status) {
                                                RideStatus.OPERATING, RideStatus.FULL -> {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (ride.isHighWait) {
                                                            Image(
                                                                provider = ImageProvider(R.drawable.ic_high_wait),
                                                                contentDescription = "Espera alta",
                                                                modifier = GlanceModifier.width(16.dp).height(16.dp),
                                                                colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_bright_red))
                                                            )
                                                            Spacer(modifier = GlanceModifier.width(4.dp))
                                                        }
                                                        Text(
                                                            text = "${ride.waitTime} min",
                                                            style = TextStyle(
                                                                color = ColorProvider(if (ride.isHighWait) R.color.widget_bright_red else R.color.widget_green),
                                                                fontSize = 12.fixedSp,
                                                                fontFamily = FontFamily("sans-serif"),
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }
                                                }
                                                RideStatus.DOWN, RideStatus.NOT_OPERATING -> {
                                                    val textKey = if (ride.status == RideStatus.DOWN) "STATUS_DOWN" else "STATUS_NOT_OPERATING"
                                                    Text(
                                                        text = TranslationProvider.translate(textKey, currentLang),
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_gold),
                                                            fontSize = 9.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                                RideStatus.REFURBISHMENT -> {
                                                    Text(
                                                        text = TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang),
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_gray_text),
                                                            fontSize = 9.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                                RideStatus.CLOSED_TODAY -> {
                                                    Text(
                                                        text = TranslationProvider.translate("STATUS_CLOSED_TODAY", currentLang),
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_bright_red),
                                                            fontSize = 9.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                                RideStatus.CLOSED -> {
                                                    Text(
                                                        text = TranslationProvider.translate("CERRADA", currentLang),
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_bright_red),
                                                            fontSize = 11.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                                RideStatus.NO_DATA -> {
                                                    Text(
                                                        text = "—",
                                                        style = TextStyle(
                                                            color = ColorProvider(R.color.widget_gray_text),
                                                            fontSize = 12.fixedSp,
                                                            fontFamily = FontFamily("sans-serif"),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(14.dp))
                // Pie de página adaptativo: una fila si hay espacio, dos si no.
                val size = LocalSize.current
                val isWide = size.width >= 260.dp

                if (isWide) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Powered by Themeparks.wiki",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_gold_alpha80),
                                fontSize = 9.fixedSp,
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = "${TranslationProvider.translate("ACTUALIZADO", currentLang)}${dataState.lastUpdated}",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_gray_text),
                                fontSize = 9.fixedSp,
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                } else {
                    Column(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "Powered by Themeparks.wiki",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_gold_alpha80),
                                fontSize = 9.fixedSp,
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = "${TranslationProvider.translate("ACTUALIZADO", currentLang)}${dataState.lastUpdated}",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_gray_text),
                                fontSize = 9.fixedSp,
                                fontFamily = FontFamily("sans-serif"),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

class ToggleWidgetFilterMenuActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val isOpen = prefs[WarnerWidget.FILTER_MENU_OPEN] ?: false
            prefs.toMutablePreferences().apply {
                this[WarnerWidget.FILTER_MENU_OPEN] = !isOpen
            }
        }
        WarnerWidget().update(context, glanceId)
    }
}

class SelectFilterActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val filterKey = parameters[FilterKey] ?: "destacadas"
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[WarnerWidget.ACTIVE_FILTER] = filterKey
                this[WarnerWidget.SORT_BY_WAIT] = (filterKey == "tiempos")
                this[WarnerWidget.FILTER_MENU_OPEN] = false
            }
        }
        WarnerWidget().update(context, glanceId)
        
        // Refresh to apply sorting/filtering immediately
        try {
            WarnerWidget.refreshData(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        val FilterKey = ActionParameters.Key<String>("filter_key")
    }
}

class RefreshActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        try {
            // Feedback inmediato de "Actualizando..."
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val currentJson = prefs[WarnerWidget.DATA_KEY]
                if (currentJson != null) {
                    val mutablePrefs = prefs.toMutablePreferences()
                    try {
                        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                        val currentState = moshi.adapter(WidgetDataState::class.java).fromJson(currentJson)
                        if (currentState != null) {
                            mutablePrefs[WarnerWidget.DATA_KEY] = 
                                moshi.adapter(WidgetDataState::class.java).toJson(currentState.copy(isRefreshing = true))
                        }
                    } catch (_: Exception) {}
                    mutablePrefs
                } else {
                    prefs
                }
            }
            WarnerWidget().update(context, glanceId)

            // Usar startImmediately para mayor robustez en dispositivos reales
            WidgetUpdateWorker.startImmediately(context)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}

fun getWeatherEmojiWidget(code: Int?): String {
    if (code == null) return "☀️"
    return when (code) {
        0 -> "☀️" // Soleado
        1, 2 -> "⛅" // Parcialmente nublado
        3 -> "☁️" // Nublado
        45, 48 -> "🌫️" // Niebla
        51, 53, 55, 56, 57 -> "🌦️" // Llovizna
        61, 63, 65 -> "🌧️" // Lluvia
        66, 67 -> "🌨️" // Lluvia helada
        71, 73, 75, 77 -> "❄️" // Nieve
        80, 81, 82 -> "🌧️" // Chubascos
        85, 86 -> "❄️" // Chubascos nieve
        95, 96, 99 -> "⛈️" // Tormenta
        else -> "☀️"
    }
}

private fun createMiniLogoBitmap(colorInt: Int): Bitmap {
    val sizePx = 32
    val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val strokeWidth = sizePx * 0.145f
    val radius = (sizePx - strokeWidth) / 2f
    val centerX = sizePx / 2f
    val centerY = sizePx / 2f

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = Paint.Cap.ROUND
    }

    // Círculo Q
    canvas.drawCircle(centerX, centerY, radius, strokePaint)

    // Rabillo de la Q
    strokePaint.strokeWidth = strokeWidth * 1.2f
    canvas.drawLine(
        centerX + radius * 0.45f,
        centerY + radius * 0.45f,
        centerX + radius * 0.95f,
        centerY + radius * 0.95f,
        strokePaint
    )

    // Centro / eje
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        style = Paint.Style.FILL
    }
    canvas.drawCircle(centerX, centerY, strokeWidth * 0.7f, fillPaint)

    // Aguja minutero
    strokePaint.strokeWidth = strokeWidth * 0.9f
    canvas.drawLine(centerX, centerY, centerX, centerY - radius * 0.60f, strokePaint)

    // Aguja horaria
    canvas.drawLine(centerX, centerY, centerX + radius * 0.42f, centerY - radius * 0.25f, strokePaint)

    return bitmap
}

private data class WidgetFetchResult(
    val response: com.ljcf.queuehub.data.QueueResponse,
    val isParkOpen: Boolean,
    val weather: com.ljcf.queuehub.data.OpenMeteoCurrent?,
    val crowdLevel: String?,
    val bannerSnapshot: DataSnapshot?,
    val locations: List<ThemeParksEntity>? = null
)
