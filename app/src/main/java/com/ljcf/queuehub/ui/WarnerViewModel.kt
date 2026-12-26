package com.ljcf.queuehub.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.edit
import com.ljcf.queuehub.data.ParkGeoJsonRouter
import com.ljcf.queuehub.data.ParkElevationManager
import org.osmdroid.util.GeoPoint
import com.ljcf.queuehub.data.QueueTimesApi
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.ShowItem
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.ParkScheduleDay
import com.ljcf.queuehub.data.ParkForecast
import com.ljcf.queuehub.data.ParkingRoute
import com.ljcf.queuehub.data.RideStatus
import com.ljcf.queuehub.data.RideFilterHelper
import com.ljcf.queuehub.data.simplifyRideName
import com.ljcf.queuehub.data.CrowdLevelCalculator
import com.ljcf.queuehub.data.LocalRideObservationStore
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownRepository
import com.ljcf.queuehub.notifications.NotificationProcessor
import com.ljcf.queuehub.notifications.data.AlertEntity
import com.ljcf.queuehub.notifications.data.AppDatabase
import com.ljcf.queuehub.widget.TripCountdownWidgetUpdater
import com.ljcf.queuehub.widget.WidgetUpdateWorker
import com.ljcf.queuehub.widget.WarnerWidget
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class POIType { ATTRACTION, RESTAURANT, SHOW, SHOP, TERROR_PASSAGE, SCARE_ZONE }

data class MapPOI(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val waitTime: Int,
    val status: RideStatus,
    val type: POIType,
    val parkId: String,
    val zoneName: String? = null,
    val scheduleText: String? = null
)

enum class HardnessLevel { EASY, MODERATE, HIGH, VERY_HIGH }

data class ElevationRouteResult(
    val originName: String,
    val destinationName: String,
    val distanceMeters: Double,
    val elevationDiffMeters: Double,
    val slopePercentage: Double,
    val hardnessLevel: HardnessLevel
)

data class MapSavedState(
    val centerLatitude: Double,
    val centerLongitude: Double,
    val zoom: Double,
    val orientation: Float
)

sealed interface WarnerUiState {
    object Loading : WarnerUiState
    data class Success(
        val lastUpdated: String,
        val rides: List<Ride>,
        val averageWaitTime: Int,
        val isRefreshing: Boolean = false,
        val isParkOpen: Boolean = true,
        val temp: Double? = null,
        val weatherCode: Int? = null,
        val parkSchedule: List<ParkScheduleDay> = emptyList(),
        val crowdLevel: String? = null,
        val parkForecast: ParkForecast? = null,
        val mapAttractions: List<MapPOI> = emptyList(),
        val parkingWaitTime: Int? = null,
        val parkingWaitLastUpdate: String? = null,
        val parkingWaitRoutes: List<ParkingRoute>? = null,
        val isParkingRefreshing: Boolean = false,
        val shows: List<ShowItem> = emptyList()
    ) : WarnerUiState
    data class Error(val message: String) : WarnerUiState
}

class WarnerViewModel(application: Application) : AndroidViewModel(application) {
    private val _selectedPark = MutableStateFlow(loadLastSelectedPark(application))
    val selectedPark: StateFlow<ThemePark> = _selectedPark.asStateFlow()

    private val _isHsnActive = MutableStateFlow(loadHsnState(application))
    val isHsnActive: StateFlow<Boolean> = _isHsnActive.asStateFlow()

    private val _isHsnVisible = MutableStateFlow(false)
    val isHsnVisible: StateFlow<Boolean> = _isHsnVisible.asStateFlow()

    private val _mapSavedState = MutableStateFlow<MapSavedState?>(null)
    val mapSavedState: StateFlow<MapSavedState?> = _mapSavedState.asStateFlow()

    private val _pendingTab = MutableStateFlow<String?>(null)
    val pendingTab: StateFlow<String?> = _pendingTab.asStateFlow()

    fun setPendingTab(tab: String?) {
        _pendingTab.value = tab
    }

    private val _targetRideName = MutableStateFlow<String?>(null)
    val targetRideName: StateFlow<String?> = _targetRideName.asStateFlow()

    fun setTargetRideName(rideName: String?) {
        _targetRideName.value = rideName
    }

    private val _uiState = MutableStateFlow<WarnerUiState>(WarnerUiState.Loading)
    val uiState: StateFlow<WarnerUiState> = _uiState.asStateFlow()

    private val alertDao = AppDatabase.getDatabase(application).alertDao()
    private val tripCountdownRepository = TripCountdownRepository(application)

    private val _pendingOpenCountdowns = MutableStateFlow(false)
    val pendingOpenCountdowns: StateFlow<Boolean> = _pendingOpenCountdowns.asStateFlow()

    fun setPendingOpenCountdowns(open: Boolean) {
        _pendingOpenCountdowns.value = open
    }

    private val _tripCountdowns = MutableStateFlow(tripCountdownRepository.loadEvents())
    val tripCountdowns: StateFlow<List<TripCountdownEvent>> = _tripCountdowns.asStateFlow()

    fun addTripCountdown(event: TripCountdownEvent) {
        _tripCountdowns.value = tripCountdownRepository.addEvent(event)
        TripCountdownWidgetUpdater.refreshAllAsync(getApplication())
    }

    fun updateTripCountdown(event: TripCountdownEvent) {
        _tripCountdowns.value = tripCountdownRepository.updateEvent(event)
        TripCountdownWidgetUpdater.refreshAllAsync(getApplication())
    }

    fun deleteTripCountdown(eventId: String) {
        _tripCountdowns.value = tripCountdownRepository.deleteEvent(eventId)
        TripCountdownWidgetUpdater.refreshAllAsync(getApplication())
    }

    val activeNotificationsCount: StateFlow<Int> = combine(_selectedPark, alertDao.getAllAlertsFlow()) { park, alerts ->
        alerts.filter { it.parkId == park.id }.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeParkAlerts: StateFlow<List<AlertEntity>> = combine(_selectedPark, alertDao.getAllAlertsFlow()) { park, alerts ->
        alerts.filter { it.parkId == park.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        setupHsnVisibilityListener()
        refreshData()
        startPeriodicUpdate()
    }

    private fun setupHsnVisibilityListener() {
        try {
            val dbUrl = "https://proyecto-queue-hub-default-rtdb.europe-west1.firebasedatabase.app"
            val hsnRef = FirebaseDatabase.getInstance(dbUrl).getReference("config/hsn_visible")
            hsnRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val isVisible = snapshot.getValue(Boolean::class.java) ?: false
                    _isHsnVisible.value = isVisible

                    // Si el modo HSN estaba activo pero ahora el botón no es visible,
                    // lo desactivamos para evitar estados inconsistentes
                    if (!isVisible && _isHsnActive.value) {
                        _isHsnActive.value = false
                        saveHsnState(false)
                        refreshData()
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        } catch (_: Exception) {}
    }

    fun selectPark(park: ThemePark) {
        if (_selectedPark.value != park) {
            _selectedPark.value = park
            _mapSavedState.value = null // Reset map state when changing park

            // Reset traffic data when changing park
            val currentState = _uiState.value
            if (currentState is WarnerUiState.Success) {
                _uiState.value = currentState.copy(
                    parkingWaitTime = null,
                    parkingWaitLastUpdate = null,
                    parkingWaitRoutes = null,
                    isParkingRefreshing = false
                )
            }

            saveSelectedPark(park)
            refreshData()
        }
    }

    fun updateMapSavedState(state: MapSavedState) {
        _mapSavedState.value = state
    }

    fun toggleHsnMode() {
        val newState = !_isHsnActive.value
        _isHsnActive.value = newState
        saveHsnState(newState)
        refreshData()
    }

    private fun loadHsnState(application: Application): Boolean {
        val prefs = application.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("is_hsn_active", false)
    }

    private fun saveHsnState(isActive: Boolean) {
        val prefs = getApplication<Application>().getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        prefs.edit {
            putBoolean("is_hsn_active", isActive)
        }

        // Sincronizar con el Widget
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(WarnerWidget::class.java)
                for (id in ids) {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { widgetPrefs ->
                        widgetPrefs.toMutablePreferences().apply {
                            this[booleanPreferencesKey("is_hsn_active")] = isActive
                        }
                    }
                    WarnerWidget().update(context, id)
                }
            } catch (_: Exception) {}
            WidgetUpdateWorker.startImmediately(context)
        }
    }

    private fun loadLastSelectedPark(application: Application): ThemePark {
        val prefs = application.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        val parkId = prefs.getString("last_selected_park_id", ThemePark.WARNER.id)
        return ThemePark.entries.find { it.id == parkId } ?: ThemePark.WARNER
    }

    private fun saveSelectedPark(park: ThemePark) {
        val prefs = getApplication<Application>().getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        prefs.edit {
            putString("last_selected_park_id", park.id)
        }
    }

    fun addRideAlert(alert: AlertEntity) {
        viewModelScope.launch {
            alertDao.insertAlert(alert)
        }
    }

    fun clearParkAlerts(parkId: String) {
        viewModelScope.launch {
            alertDao.clearParkAlerts(parkId)
        }
    }

    fun deleteRideAlert(rideId: String) {
        viewModelScope.launch {
            alertDao.deleteAlert(rideId)
        }
    }

    private fun startPeriodicUpdate() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(5.minutes) // update every 5 minutes
                refreshData(isSilent = true)
            }
        }
    }

    fun refreshData(isSilent: Boolean = false) {
        viewModelScope.launch {
            val currentState = _uiState.value
            val activePark = _selectedPark.value
            val isHsn = _isHsnActive.value && (activePark == ThemePark.WARNER)
            if (!isSilent) {
                if (currentState is WarnerUiState.Success) {
                    _uiState.value = currentState.copy(isRefreshing = true)
                } else {
                    _uiState.value = WarnerUiState.Loading
                }
            }
            try {
                val responseDeferred = viewModelScope.async { QueueTimesApi.instance.getQueueTimes(activePark) }
                val isParkOpenDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.isParkOpen(activePark)
                    } catch (_: Exception) {
                        false
                    }
                }
                val weatherDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getCurrentWeather(activePark)
                    } catch (_: Exception) {
                        null
                    }
                }
                val scheduleDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getParkSchedule(activePark)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                val crowdDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getParkCrowdLevel(activePark)
                    } catch (_: Exception) {
                        null
                    }
                }
                val forecastDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getParkForecast(activePark)
                    } catch (_: Exception) {
                        null
                    }
                }
                val locationsDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getParkLocations(activePark)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                val showsDeferred = viewModelScope.async {
                    try {
                        QueueTimesApi.instance.getParkShows(activePark)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                val response = responseDeferred.await()
                val isParkOpen = isParkOpenDeferred.await()
                val weather = weatherDeferred.await()
                val schedule = scheduleDeferred.await()
                var crowdLevel = crowdDeferred.await()
                val forecast = forecastDeferred.await()
                val locations = locationsDeferred.await()
                val shows = showsDeferred.await()

                val aggregator = mutableListOf<Ride>()
                response.lands.forEach { land ->
                    aggregator.addAll(land.rides)
                }
                aggregator.addAll(response.rides)

                // Filtrar pasajes y eventos navideños del listado de tiempos para Warner
                if (activePark == ThemePark.WARNER) {
                    if (isHsn) {
                        // MODO HSN: Batman, Enigma, Superman, Shadows of Arkham, Hotel Embrujado, Lex Luthor, Coaster Express, Joker Coches de choque + los que traigan [hsn] de la API
                        aggregator.retainAll {
                            val up = it.name.uppercase()
                            (up.contains("GOTHAM CITY ESCAPE") ||
                            up.contains("ENIGMA") ||
                            up.contains("SUPERMAN") ||
                            up.contains("ARKHAM") ||
                            up.contains("HOTEL") ||
                            up.contains("LEX LUTHOR") ||
                            up.contains("COASTER") ||
                            up.contains("JOKER") ||
                            up.contains("CHOQUE") ||
                            up.contains("PASAGE") ||
                            up.contains("PASAJE") ||
                            up.contains("HORROR") ||
                            up.contains("LLORONA") ||
                            up.contains("HUNT CLUB") ||
                            up.contains("RIO BRAVO") ||
                            up.contains("SLASHER") ||
                            up.contains("[HSN]") ||
                            up.startsWith("[")) && !up.contains("NUEVO PASAJE INFANTIL")
                        }
                    } else {
                        // MODO NORMAL: Ocultar HSN y pasajes del terror (La Monja, IT Experience, Crime Alley)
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

                // Filtrar Makamanu Trail de PortAventura ya que no reporta tiempos
                if (activePark == ThemePark.PORT_AVENTURA) {
                    aggregator.removeAll { it.name.contains("Makamanu Trail", ignoreCase = true) }
                }

                // Unified sorting according to requested specifications
                val allUnique = aggregator.distinctBy { it.id }

                if (isParkOpen) {
                    crowdLevel = CrowdLevelCalculator.calculate(allUnique)
                }

                // Fetch rides from other parks in the resort for the map if necessary
                val resortRides = if (activePark.mapEntityId != null) {
                    val otherParks = ThemePark.entries.filter { it.mapEntityId == activePark.mapEntityId && it != activePark }
                    val resortAggregator = aggregator.toMutableList()
                    otherParks.forEach { p ->
                        try {
                            val resp = QueueTimesApi.instance.getQueueTimes(p)
                            resp.lands.forEach { l -> resortAggregator.addAll(l.rides) }
                            resortAggregator.addAll(resp.rides)
                        } catch (_: Exception) {}
                    }
                    resortAggregator.distinctBy { it.id }
                } else {
                    allUnique
                }

                val prefs = getApplication<Application>().getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
                val sortByWaitTimeOnly = prefs.getBoolean("sort_by_wait_time_only", false)

                val orderedRides = if (sortByWaitTimeOnly) {
                    val openRides = allUnique.filter { it.isOpen }.sortedByDescending { it.waitTime }
                    val closedRides = allUnique.filter { !it.isOpen }.sortedBy { it.name }
                    openRides + closedRides
                } else {
                    val pinnedRides = allUnique.filter { activePark.getPinnedIndex(it.name) != -1 }
                        .sortedBy { activePark.getPinnedIndex(it.name) }
                    val restRides = allUnique.filter { activePark.getPinnedIndex(it.name) == -1 }
                    val openRest = restRides.filter { it.isOpen }.sortedByDescending { it.waitTime }
                    val closedRest = restRides.filter { !it.isOpen }.sortedBy { it.name }
                    pinnedRides + openRest + closedRest
                }

                val openPinned = if (sortByWaitTimeOnly) {
                    allUnique.filter { it.isOpen }
                } else {
                    allUnique.filter { activePark.getPinnedIndex(it.name) != -1 && it.isOpen }
                }
                val avgWait = if (isHsn) {
                    val openHsn = allUnique.filter { it.isOpen }
                    if (openHsn.isNotEmpty()) openHsn.sumOf { it.waitTime } / openHsn.size else 0
                } else if (openPinned.isNotEmpty()) {
                    openPinned.sumOf { it.waitTime } / openPinned.size
                } else {
                    0
                }

                val timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

                val baseMapAttractions = locations
                    .filterNot { loc ->
                        // Eliminar duplicados de Warren que vengan de la API, manteniendo solo nuestro pin manual
                        // Y filtrar atracciones de Warner Beach que no pertenecen al mapa principal
                        // En modo normal, filtrar además los pasajes y eventos exclusivos de HSN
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
                        val normalizedLocName = normalizeForMatching(loc.name)

                    val ride = resortRides.find {
                        val normalizedRideName = normalizeForMatching(it.name)
                        normalizedRideName == normalizedLocName ||
                        it.name.equals(loc.name, ignoreCase = true) ||
                        it.name.contains(loc.name, ignoreCase = true) ||
                        loc.name.contains(it.name, ignoreCase = true) ||
                        (activePark == ThemePark.PAM && isPamMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.WARNER && isWarnerMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.DOLLYWOOD && isDollywoodMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.PLOPSA_BELGIUM && isPlopsaMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.PLOPSA_DE && isPlopsaDeMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.MIRABILANDIA && isMirabilandiaMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.BOBBEJAANLAND && isBobbejaanlandMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.ALTON_TOWERS && isAltonTowersMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.THORPE_PARK && isThorpeParkMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.CHESSINGTON && isChessingtonMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.PAULTONS_PARK && isPaultonsMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.BLACKPOOL && isBlackpoolMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.TOVERLAND && isToverlandMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.HANSA_PARK && isHansaParkMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.BELLEWAERDE && isBellewaerdeMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.LISEBERG && isLisebergMatch(loc.name, it.name)) ||
                        (activePark == ThemePark.CANADA_WONDERLAND && isCanadaWonderlandMatch(loc.name, it.name))
                    }
                    val upper = loc.name.uppercase()
                    var lat = loc.location?.latitude
                    var lon = loc.location?.longitude
                    
                    if (isHsn) {
                        when {
                            (upper.contains("ARKHAM") && !upper.contains("SHADOWS")) && (upper.contains("[HSN]") || upper.contains("HSN") || upper.contains("PASAJE")) -> {
                                lat = 40.22848292942734
                                lon = -3.5924090535152033
                            }
                            (upper.contains("RIO BRAVO") || upper.contains("RÍO BRAVO")) && (upper.contains("[HSN]") || upper.contains("HSN")) -> {
                                lat = 40.22880251559696
                                lon = -3.595444311247852
                            }
                            upper.contains("LLORONA") -> {
                                lat = 40.228449503443606
                                lon = -3.5945496505654035
                            }
                            upper.contains("HUNT CLUB") -> {
                                lat = 40.23096536385893
                                lon = -3.5937544497560947
                            }
                            upper.contains("SLASHER") -> {
                                lat = 40.23033415359063
                                lon = -3.5938616913191286
                            }
                        }
                    }
                    
                    val poiType = when (loc.entityType.uppercase()) {
                        "RESTAURANT" -> {
                            if (isHsn) {
                                val up = loc.name.uppercase()
                                if (up.contains("GOTHAM CITY GRILL") || up.contains("JACK") || up.contains("ROBINSON") || 
                                    up.contains("CANTINA") || up.contains("COYOTE") || up.contains("STARBUCKS") || 
                                    up.contains("SWEET SHOP") || up.contains("JOKER CANDY") || up.contains("CATRINA")) {
                                    POIType.RESTAURANT
                                } else null
                            } else POIType.RESTAURANT
                        }
                        "SHOW" -> {
                            if (isHsn) {
                                // En HSN omitimos los shows de la API, el único permitido se añade manualmente
                                null
                            } else POIType.SHOW
                        }
                        else -> {
                            if (isHsn) {
                                val up = loc.name.uppercase()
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

                    // Try to get zone and park ID from internal DB
                    var zone = RideFilterHelper.getZoneForRide(activePark, loc.name)
                    var specificParkId = activePark.id
                    
                    // If RideFilterHelper didn't find it in the active park, look in others of the resort
                    if (zone == activePark.displayName && activePark.mapEntityId != null) {
                        val otherParksInResort = ThemePark.entries.filter { it.mapEntityId == activePark.mapEntityId && it != activePark }
                        for (p in otherParksInResort) {
                            val otherZone = RideFilterHelper.getZoneForRide(p, loc.name)
                            if (otherZone != p.displayName) {
                                zone = otherZone
                                specificParkId = p.id
                                break
                            }
                        }
                    }

                    // If still using park name and we have an API zone, use it as fallback
                    if (zone == activePark.displayName && loc.zoneName != null) {
                        zone = loc.zoneName
                    }

                    if (lat != null && lon != null) {
                        val isNormalTerrorPassage = !isHsn && (
                            loc.name.contains("LA MONJA", ignoreCase = true) ||
                            loc.name.contains("IT EXPERIENCE", ignoreCase = true) ||
                            loc.name.contains("CRIME ALLEY", ignoreCase = true) ||
                            (loc.name.contains("MONJA", ignoreCase = true) && !loc.name.contains("MONJAS", ignoreCase = true))
                        )
                        val finalStatus = when {
                            isNormalTerrorPassage -> RideStatus.NO_DATA
                            ride != null -> ride.status
                            poiType == POIType.ATTRACTION || poiType == POIType.TERROR_PASSAGE -> RideStatus.NO_DATA
                            else -> RideStatus.CLOSED
                        }
                        MapPOI(
                            id = loc.id,
                            name = if (ride != null) simplifyRideName(ride.name, activePark) else (if (poiType == POIType.ATTRACTION) simplifyRideName(loc.name, activePark) else loc.name),
                            latitude = lat,
                            longitude = lon,
                            waitTime = if (isNormalTerrorPassage) 0 else (ride?.waitTime ?: 0),
                            status = finalStatus,
                            type = poiType,
                            parkId = specificParkId,
                            zoneName = zone
                        )
                    } else null
                }

                val manualPois = if (isHsn) getHsnManualPois() else emptyList()

                val finalBaseAttractions = if (isHsn) {
                    baseMapAttractions.filter { basePoi ->
                        !manualPois.any { manual -> isWarnerMatch(basePoi.name, manual.name) }
                    }
                } else baseMapAttractions

                val updatedManualPois = manualPois.map { manual ->
                    val liveRide = allUnique.find { ride -> isWarnerMatch(ride.name, manual.name) }
                    if (liveRide != null) {
                        manual.copy(waitTime = liveRide.waitTime, status = liveRide.status)
                    } else manual
                }

                val rawMapAttractions = (finalBaseAttractions + updatedManualPois).distinctBy { "${it.type}_${it.name}" }
                val currentParkTimeStr = getCurrentParkTimeStr(activePark.timeZone)
                val mapAttractions = enrichPoisWithShowSchedules(rawMapAttractions, shows, activePark, currentParkTimeStr)

                val finalSchedule = if (isHsn) {
                    listOf(
                        ParkScheduleDay(date = "2026-10-02", type = "OPEN", openingTime = "2026-10-02T20:00:00Z", closingTime = "2026-10-03T01:00:00Z", specialOpeningTime = "2026-10-02T19:00:00Z", hasSpecial = true),
                        ParkScheduleDay(date = "2026-10-09", type = "OPEN", openingTime = "2026-10-09T20:00:00Z", closingTime = "2026-10-10T01:00:00Z", specialOpeningTime = "2026-10-09T18:00:00Z", hasSpecial = true),
                        ParkScheduleDay(date = "2026-10-16", type = "OPEN", openingTime = "2026-10-16T20:00:00Z", closingTime = "2026-10-17T01:00:00Z", specialOpeningTime = "2026-10-16T18:00:00Z", hasSpecial = true),
                        ParkScheduleDay(date = "2026-10-23", type = "OPEN", openingTime = "2026-10-23T20:00:00Z", closingTime = "2026-10-24T01:00:00Z", specialOpeningTime = "2026-10-23T18:00:00Z", hasSpecial = true),
                        ParkScheduleDay(date = "2026-10-31", type = "OPEN", openingTime = "2026-10-30T22:00:00Z", closingTime = "2026-10-31T03:00:00Z", specialOpeningTime = "2026-10-30T20:00:00Z", hasSpecial = true)
                    )
                } else schedule

                _uiState.value = WarnerUiState.Success(
                    lastUpdated = timestamp,
                    rides = orderedRides,
                    averageWaitTime = avgWait,
                    isRefreshing = false,
                    isParkOpen = isParkOpen,
                    temp = weather?.temperature2m,
                    weatherCode = weather?.weatherCode,
                    parkSchedule = finalSchedule,
                    crowdLevel = if (isHsn) "NORMAL" else crowdLevel,
                    parkForecast = forecast,
                    mapAttractions = mapAttractions,
                    parkingWaitTime = (currentState as? WarnerUiState.Success)?.parkingWaitTime,
                    parkingWaitLastUpdate = (currentState as? WarnerUiState.Success)?.parkingWaitLastUpdate,
                    parkingWaitRoutes = (currentState as? WarnerUiState.Success)?.parkingWaitRoutes,
                    isParkingRefreshing = (currentState as? WarnerUiState.Success)?.isParkingRefreshing ?: false,
                    shows = shows
                )

                // Registrar transiciones y muestras en vivo para enriquecer las gráficas de paradas breves
                LocalRideObservationStore.recordObservations(
                    context = getApplication(),
                    park = activePark,
                    rides = orderedRides,
                    isParkOpen = isParkOpen,
                )

                // Procesar notificaciones locales cada vez que los datos se actualizan
                NotificationProcessor(getApplication()).processNotifications()

                // Forzar actualización del Widget tras recalcular la afluencia
                WidgetUpdateWorker.startImmediately(getApplication())
            } catch (e: Exception) {
                e.printStackTrace()
                if (!isSilent) {
                    val fallbackState = _uiState.value
                    if (fallbackState is WarnerUiState.Success) {
                        _uiState.value = fallbackState.copy(isRefreshing = false)
                    } else {
                        _uiState.value = WarnerUiState.Error(e.message ?: "No se pudo conectar con el servidor de tiempos.")
                    }
                }
            }
        }
    }

    fun refreshParkingTraffic() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is WarnerUiState.Success || currentState.isParkingRefreshing) return@launch

            val activePark = _selectedPark.value
            _uiState.value = currentState.copy(isParkingRefreshing = true)

            try {
                val parkingWait = QueueTimesApi.instance.getParkingWaitTime(activePark)
                val updatedState = _uiState.value
                if (updatedState is WarnerUiState.Success && _selectedPark.value == activePark) {
                    _uiState.value = updatedState.copy(
                        parkingWaitTime = parkingWait?.waitTimeMin,
                        parkingWaitLastUpdate = parkingWait?.lastUpdated?.let {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(it)
                        },
                        parkingWaitRoutes = parkingWait?.routes,
                        isParkingRefreshing = false
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                val updatedState = _uiState.value
                if (updatedState is WarnerUiState.Success) {
                    _uiState.value = updatedState.copy(isParkingRefreshing = false)
                }
            }
        }
    }

    private fun normalizeForMatching(name: String): String {
        return name.lowercase()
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

        // Evitar cruces entre pasajes HSN y atracciones normales con el mismo nombre base (Arkham)
        val up1 = locName.uppercase()
        val up2 = rideName.uppercase()
        val is1Hsn = up1.contains("HSN") || up1.contains("[HSN]") || up1.contains("PASAJE")
        val is2Hsn = up2.contains("HSN") || up2.contains("[HSN]") || up2.contains("PASAJE")

        if (is1Hsn != is2Hsn) {
            if (n1.contains("arkham") && n2.contains("arkham")) return false
        }

        // Distinguir Shadows of Arkham de Arkham (pasaje) cuando ninguno tiene el tag HSN
        if (n1.contains("arkham") && n2.contains("arkham")) {
            val s1 = n1.contains("shadows") || n1.contains("asylum")
            val s2 = n2.contains("shadows") || n2.contains("asylum")
            if (s1 != s2) return false
        }

        // Distinguir la atracción de Batman Gotham City Escape/Scape de los escenarios y DJ set de Gotham
        if (n1.contains("gotham") && n2.contains("gotham")) {
            val isStage1 = n1.contains("escenario") || n1.contains("stage") || n1.contains("dj") || n1.contains("plaza")
            val isStage2 = n2.contains("escenario") || n2.contains("stage") || n2.contains("dj") || n2.contains("plaza")
            if (isStage1 != isStage2) return false
        }

        // Distinguir atracciones de Scooby-Doo (Las Aventuras de Scooby-Doo vs Las Tazas de Scooby-Doo / Tea Party)
        val is1Tazas = n1.contains("tazas") || n1.contains("teaparty") || n1.contains("mistery") || n1.contains("mystery")
        val is2Tazas = n2.contains("tazas") || n2.contains("teaparty") || n2.contains("mistery") || n2.contains("mystery")
        val is1Aventura = n1.contains("aventura") || n1.contains("adventure")
        val is2Aventura = n2.contains("aventura") || n2.contains("adventure")
        
        if ((is1Tazas || is1Aventura) && (is2Tazas || is2Aventura)) {
            if (is1Tazas != is2Tazas || is1Aventura != is2Aventura) return false
        }

        // Coincidencias por palabras clave para manejar variaciones de nombres (ej. "de" vs "del", o nombres largos)
        val keywords = listOf(
            "enigma", "arkham", "gotham", "superman", "stuntfall", "coasterexpress",
            "cataratas", "bravo", "rapidosacme", "tom", "jerry", "scooby", "correcaminos",
            "patolucas", "joker", "yogui", "lexluthor", "freeze", "atodamaquina",
            "academiadepilotos", "cinetour", "carrosdelamina", "convoydecamiones",
            "piolin", "emergencias", "lindogatito", "coyote", "yabba", "gossamer",
            "carousel", "carrousel", "carrusel", "teaparty", "llorona", "huntclub", "slasher", "carroussel",
            "warren", "expedientes", "crimealley", "crime", "itexperience", "monja", "truco", "trato", "candies", "factory",
            "ghosttown", "ghost", "dionesium"
        )

        // Caso especial para el Carrusel de Cartoon Village
        val isCarousel1 = n1.contains("carousel") || n1.contains("carrusel") || n1.contains("carrousel") || n1.contains("carroussel")
        val isCarousel2 = n2.contains("carousel") || n2.contains("carrusel") || n2.contains("carrousel") || n2.contains("carroussel")
        if (isCarousel1 && isCarousel2) return true

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isPamMatch(wikiName: String, speedyName: String): Boolean {
        val w = wikiName.uppercase()
        val s = speedyName.uppercase()

        // Mapeos específicos para corregir discrepancias conocidas entre themeparks.wiki y Speedy Pass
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

        val keywords = listOf(
            "lightningrod", "bigbearmountain", "thunderhead", "wildeagle", "mysterymine",
            "firechaserexpress", "tennesseetornado", "dragonflier", "daredevilfalls",
            "blazingfury", "dollywoodexpress", "villagecarousel", "scrambler",
            "waltzingswinger", "demolitionderby", "skyrider", "rockinroadway",
            "busybees", "luckyducky", "piggyparade", "frogs", "lumberjacklifts",
            "treetoptower", "blackbeartrail", "madmockingbird", "greattreeswing",
            "barnstormer", "riverrampage"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isPlopsaMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "ridetohappiness", "anubis", "heidi", "supersplash", "dinosplash",
            "bigwave", "grotegolf", "worldtrip", "reismetbumba", "plopwoods",
            "bosvanplop", "nachtwachtflyer", "draconis", "draak", "tractors",
            "tractorride", "flowery", "bloemenmolen", "rabbits", "konijntjes",
            "fallingtower", "valtoren", "merrygoround", "carrousel", "carousel",
            "bumballoon", "ballonnenkoets", "trafficpark", "verkeerspark",
            "wickiethebattle", "watergevecht", "animalcarousel", "dierenmolen",
            "ducks", "eendjes", "stormatsea", "stormopwind", "rockintug",
            "pirateship", "waterlilies", "waterlelies", "flyingbikes",
            "vliegendefietsen", "frogs", "kikkers", "playground", "speeltuin",
            "betsyfarm", "samsonmarie", "suspensionbridge", "hangbrug",
            "wipper", "torenvanbumba", "aardbeienmolen", "strawberry"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isPlopsaDeMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "geforce", "skyscream", "bigwave", "dinosplash", "anubis", "freefall",
            "wickiesplash", "lighthousetower", "splashbattle", "express", "ghosthouse",
            "burgfalkenstein", "wolf", "tabaluga", "bounty", "riesenrutsche", "marienkafer",
            "schmetterling", "fischerboote", "beachrescue", "elfenflug", "riesentonnen",
            "verruckterbaum", "kleinewelle", "blumenturm", "biene", "balloon", "fahrschule",
            "redbaron", "skater", "playground", "speeltuin", "adventureforest", "abenteuerwald",
            "ballenbad", "billebad", "bienchen", "frogs", "frosche"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isMirabilandiaMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "katun", "ispeed", "divertical", "desmorace", "reset", "masterthai",
            "columbia", "discovery", "raratonga", "eldoradofalls", "oiltower",
            "golddigger", "goldriver", "buffalobill", "leprotto", "kmotion",
            "diavel", "streetfighter", "scrambler", "brontocars", "monosaurus",
            "reptilium", "bikatonga", "raptotana", "rexplorer", "casamatta",
            "santafe", "carosello", "ottoland", "eurowheel", "grotto",
            "autopolis", "riobravo", "autosplash", "grizzly", "rodeo",
            "pawpatrol", "bikinibottom", "rubblesrapids", "jellyfishjam",
            "dorasbigriver", "bootsballoons", "cowabungacarts", "bluriver",
            "bicisauro", "torrigeronimo", "aquilatonante", "simulatori",
            "kiddymonster", "walkingdead", "monosauro"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isBobbejaanlandMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "fury", "typhoon", "sledgehammer", "revolution", "mountmara", "dreamcatcher",
            "bobexpress", "terramagma", "indianariver", "elrio", "speedybob", "forbiddencaves",
            "nagabay", "okidoki", "wildwaterslide", "elpasospecial", "elpaso", "aztekexpress",
            "bigbang", "kinderland", "wildwhirl", "kingkong",
            "flyaway", "bootstocht", "bootjes", "bootvaart", "convoytrucks", "dinoride",
            "kettingmolen", "ponyride", "wondergarden", "monorail", "waterfietsen",
            "bananabattle", "reuzenrad", "rodebaron", "flyingorca", "balloonrace"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isAltonTowersMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "smiler", "nemesisreborn", "nemesis", "wickerman", "oblivion", "rita",
            "th13teen", "thirteen", "galactica", "curse", "altonmanor", "toxicator",
            "subterra", "spinballwhizzer", "cuckoocars", "hex", "gangstagranny",
            "raj", "bouncybottomburp", "battlegalleons", "heaveho", "sharkbait",
            "sealife", "congoriver", "rapids", "runawayminetrain", "minetrain",
            "bluey", "octonauts", "treetop", "nightgarden", "bugbie", "vroomster",
            "peterrabbit", "hippityhop", "justins", "duggee", "jojo", "grangran",
            "andys", "sensorygarden", "skyride", "monorail", "royalcarousel"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isThorpeParkMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "hyperia", "stealth", "swarm", "colossus", "saw", "inferno", "tidalwave",
            "samurai", "vortex", "rush", "detonator", "ghosttrain", "quantum",
            "stormsurge", "rumbarapids", "zodiac", "flyingfish", "highstriker",
            "depthcharge", "mrmonkey", "bananaride", "teacup", "amitybeach", "wetwetwet",
            "bigeasybumpers", "bumpers", "dobble", "teaparty", "readyplayerone", "4dexperience", "playground", "walkingdead"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isChessingtonMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "mandrill", "mayhem", "vampire", "dragon", "fury", "kobra", "gruffalo",
            "tiger", "rock", "croc", "drop", "rattlesnake", "ostrich", "stampede",
            "mamba", "strike", "tuktuk", "turmoil", "monkeyswinger", "barrelbailout",
            "trawler", "trouble", "seastorm", "junglerangers", "riverrafts",
            "treetop", "hoppers", "apprentice", "canopy", "capers", "elmer",
            "boulderdash", "tombblaster", "tinytruckers", "zufari", "carousel",
            "bluebarnacle", "griffin", "roomonthebroom", "sealife"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }



    private fun isHansaParkMatch(locName: String, rideName: String): Boolean {
        val n1 = normalizeForMatching(locName)
        val n2 = normalizeForMatching(rideName)
        if (n1 == n2) return true

        val keywords = listOf(
            "karnan", "kärnan", "novgorod", "highlander", "nessie", "stortebeker", "störtebeker",
            "crazymine", "midgard", "karnapulten", "kärnapulten", "scotsman", "roland", "kleinezar",
            "supersplash", "wildwasser", "awilda", "fliegenderhai", "hai", "wellenreiter",
            "koggenfahrt", "bumper", "choque", "ponypost", "blumenmeer", "livingstone",
            "kiddiecamp", "holstein", "express", "hanseflieger", "flieger", "wikinger",
            "odysseus", "piraten", "fondaco", "carrousel", "barencamp", "baarencamp",
            "somerset", "barracuda", "einar", "fjord", "elin", "orcas", "indianriver",
            "luftikus", "powwow", "safari", "spacescooter", "stormydragon", "swingboat",
            "peterhof", "cornwall", "tierkinder", "dino"
        )

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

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

        for (key in keywords) {
            if (n1.contains(key) && n2.contains(key)) return true
        }

        return false
    }

    suspend fun calculateElevationRoute(
        context: Context,
        park: ThemePark,
        startLat: Double,
        startLon: Double,
        originName: String,
        destLat: Double,
        destLon: Double,
        destinationName: String,
        originPoiId: String? = null,
        destPoiId: String? = null
    ): ElevationRouteResult {
        val startGeo = GeoPoint(startLat, startLon)
        val destGeo = GeoPoint(destLat, destLon)

        val routeResult = ParkGeoJsonRouter.calculateRoute(
            context = context,
            parkId = park.id,
            parkLat = park.lat,
            parkLon = park.lon,
            start = startGeo,
            destination = destGeo
        )

        val distMeters = routeResult?.distanceMeters ?: run {
            val dx = (startLon - destLon) * 85000.0
            val dy = (startLat - destLat) * 111000.0
            kotlin.math.sqrt(dx * dx + dy * dy)
        }

        val startElev = ParkElevationManager.getElevation(context, park.id, startLat, startLon, originPoiId) ?: 0.0
        val destElev = ParkElevationManager.getElevation(context, park.id, destLat, destLon, destPoiId) ?: 0.0

        val elevDiff = destElev - startElev
        val slope = if (distMeters > 0) (kotlin.math.abs(elevDiff) / distMeters) * 100.0 else 0.0

        val hardness = when {
            slope > 10.0 || kotlin.math.abs(elevDiff) > 10.0 -> HardnessLevel.VERY_HIGH
            slope > 6.0 || kotlin.math.abs(elevDiff) > 5.0 -> HardnessLevel.HIGH
            slope > 3.0 || kotlin.math.abs(elevDiff) > 2.0 -> HardnessLevel.MODERATE
            else -> HardnessLevel.EASY
        }

        return ElevationRouteResult(
            originName = originName,
            destinationName = destinationName,
            distanceMeters = distMeters,
            elevationDiffMeters = elevDiff,
            slopePercentage = slope,
            hardnessLevel = hardness
        )
    }

    private fun getHsnManualPois(): List<MapPOI> {
        return listOf(
            // Terror Passages
            MapPOI("hsn-bravo-pasaje", "La Maldición de Río Bravo", 40.22880251559696, -3.595444311247852, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Old West Territory"),
            MapPOI("hsn-arkham-pasaje", "Arkham", 40.22848292942734, -3.5924090535152033, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "DC Super Heroes World"),
            MapPOI("hsn-llorona-pasaje", "La Llorona", 40.228449503443606, -3.5945496505654035, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Old West Territory"),
            MapPOI("hsn-hunt-pasaje", "The Hunt Club", 40.23096536385893, -3.5937544497560947, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Movie World Studios"),
            MapPOI("hsn-slasher-pasaje", "Slasher Royale", 40.23033415359063, -3.5938616913191286, 0, RideStatus.OPERATING, POIType.TERROR_PASSAGE, ThemePark.WARNER.id, "Movie World Studios"),

            // Scare Zones
            MapPOI("hsn-cronohorror", "Cronohorror", 40.23020542938548, -3.592864997821777, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
            MapPOI("hsn-evil-party", "The Evil Party", 40.228963073925954, -3.5931304072365244, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
            MapPOI("hsn-eternal-winter", "Eternal Winterland", 40.23098936388434, -3.592064418603521, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World"),
            MapPOI("hsn-old-west", "Old West Invasion", 40.22874715420883, -3.5951579611262368, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "Old West Territory"),
            MapPOI("hsn-dionesium", "Dionesium Escape", 40.229475125189154, -3.5935149281909298, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World", "22:30 / 23:30 / 00:30 / 01:30 / 02:30"),
            MapPOI("hsn-eterna-noche", "La Eterna Noche", 40.230483998014265, -3.593877602022882, 0, RideStatus.OPERATING, POIType.SCARE_ZONE, ThemePark.WARNER.id, "DC Super Heroes World", "00:00 a 02:30"),

            // Show
            MapPOI("hsn-gotham-stage", "Escenario de Gotham City", 40.2291603518738, -3.5931611850638037, 0, RideStatus.OPERATING, POIType.SHOW, ThemePark.WARNER.id, "DC Super Heroes World", "Show bienvenida 21:50"),
            MapPOI("hsn-dj-gotham", "DJ Set Gotham City Plaza", 40.229120513375214, -3.593065600391173, 0, RideStatus.OPERATING, POIType.SHOW, ThemePark.WARNER.id, "DC Super Heroes World", "22:15 a 02:50"),

            // Tiendas
            MapPOI("hsn-rio-bravo-shop", "Río Bravo Outfitters", 40.22911415403406, -3.5953844773794312, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "Old West Territory"),
            MapPOI("hsn-metropolis-shop", "Metrópolis Boutique", 40.229360797764976, -3.5909582921397196, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "DC Super Heroes World"),
            MapPOI("hsn-ace-shop", "Ace Chemical", 40.22882559280364, -3.59357546979247, 0, RideStatus.OPERATING, POIType.SHOP, ThemePark.WARNER.id, "DC Super Heroes World"),

            // Restauración adicional
        )
    }

    private fun getCurrentParkTimeStr(timeZoneStr: String): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone(timeZoneStr)
        return sdf.format(Date())
    }

    private fun getTodayDateStr(timeZoneStr: String): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone(timeZoneStr)
        return sdf.format(Date())
    }

    private fun formatShowScheduleText(showItem: ShowItem, parkTimeZone: String, currentParkTimeStr: String): String? {
        val todayStr = getTodayDateStr(parkTimeZone)
        val timesForToday = if (showItem.dates.isNotEmpty()) {
            showItem.dates[todayStr] ?: emptyList()
        } else {
            showItem.showtimes
        }

        if (timesForToday.isEmpty()) return null

        val futureTimes = timesForToday.filter { timeStr ->
            !hasShowtimePassed(timeStr, todayStr, todayStr, currentParkTimeStr)
        }.sortedBy { parseShowtimeStart(it) }

        if (futureTimes.isEmpty()) {
            return "Finalizado por hoy"
        }

        val hasRanges = futureTimes.any { parseShowtimeStart(it) != parseShowtimeEnd(it) }

        if (futureTimes.size <= 3) {
            val formattedTimes = futureTimes.joinToString(" • ") { timeStr ->
                val start = parseShowtimeStart(timeStr)
                val end = parseShowtimeEnd(timeStr)
                if (start != end) normalizeShowtimeDisplay(timeStr) else start
            }
            return if (hasRanges) "Horario: $formattedTimes" else "Próximos: $formattedTimes"
        }

        if (futureTimes.size in 4..6) {
            val firstTwo = futureTimes.take(2).joinToString(", ") { parseShowtimeStart(it) }
            val remaining = futureTimes.size - 2
            return "Próximos: $firstTwo (+$remaining más)"
        }

        // 7 or more times, try to find a regular interval
        val firstFutureTime = parseShowtimeStart(futureTimes.first())
        val interval = detectShowInterval(futureTimes)
        return if (interval != null) {
            "Próximo: $firstFutureTime (Cada $interval min)"
        } else {
            val remaining = futureTimes.size - 1
            "Próximo: $firstFutureTime (+$remaining pases hoy)"
        }
    }

    private fun detectShowInterval(times: List<String>): Int? {
        if (times.size < 3) return null
        try {
            val sdf = SimpleDateFormat("HH:mm", Locale.US)
            val minutesList = times.mapNotNull { sdf.parse(parseShowtimeStart(it))?.time?.div(60000)?.toInt() }
            if (minutesList.size < 3) return null

            val intervals = minutesList.zipWithNext { a, b -> b - a }
            val commonIntervals = listOf(15, 20, 30, 45, 60)
            
            // Check if the first 2 intervals match and are in the common list
            if (intervals[0] == intervals[1] && commonIntervals.contains(intervals[0])) {
                return intervals[0]
            }
        } catch (_: Exception) {
            return null
        }
        return null
    }

    private fun enrichPoisWithShowSchedules(
        mapAttractions: List<MapPOI>,
        shows: List<ShowItem>,
        park: ThemePark,
        currentParkTimeStr: String
    ): List<MapPOI> {
        if (shows.isEmpty()) return mapAttractions

        return mapAttractions.map { poi ->
            if (poi.type == POIType.SHOW || poi.type == POIType.SCARE_ZONE) {
                // If it already has a manually assigned schedule text (like HSN), keep it.
                if (!poi.scheduleText.isNullOrEmpty()) {
                    return@map poi
                }
                
                val matchingShow = shows.find { show ->
                    isWarnerMatch(show.name, poi.name) || 
                    (show.locationName != null && isWarnerMatch(show.locationName, poi.name))
                }
                
                if (matchingShow != null) {
                    val formattedSchedule = formatShowScheduleText(matchingShow, park.timeZone, currentParkTimeStr)
                    if (formattedSchedule != null) {
                        return@map poi.copy(scheduleText = formattedSchedule)
                    }
                }
            }
            poi
        }
    }
}
