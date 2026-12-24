package com.ljcf.queuehub.wear.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ButtonDefaults as Material3ButtonDefaults
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.ljcf.queuehub.wear.presentation.components.RollerCoasterLoader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.ljcf.queuehub.wear.R
import com.ljcf.queuehub.wear.data.WearDataStore
import com.ljcf.queuehub.wear.data.WearForecastDay
import com.ljcf.queuehub.wear.data.WearParkCalendarData
import com.ljcf.queuehub.wear.data.WearQueueData
import com.ljcf.queuehub.wear.data.WearQueueRepository
import com.ljcf.queuehub.wear.data.WearRideState
import com.ljcf.queuehub.wear.data.WearShowState
import com.ljcf.queuehub.wear.data.WearTranslationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes

data class WearParkItem(
    val id: String,
    val name: String,
    val flag: String = "🇪🇸",
    val logoRes: Int? = null
)

val POPULAR_PARKS = listOf(
    // España
    WearParkItem("warner", "Parque Warner", "🇪🇸", R.drawable.logopw),
    WearParkItem("portaventura", "PortAventura World", "🇪🇸", R.drawable.logopasol),
    WearParkItem("pam", "Parque Atracciones de Madrid", "🇪🇸", R.drawable.logopam),
    WearParkItem("ferrariland", "Ferrari Land", "🇪🇸", R.drawable.logoferrariland2026),
    WearParkItem("isla_magica", "Isla Mágica", "🇪🇸", R.drawable.logoim),

    // Francia
    WearParkItem("dlp", "Disneyland Park", "🇫🇷", R.drawable.logodlp),
    WearParkItem("daw", "Disney Adventure World", "🇫🇷", R.drawable.logodaw),
    WearParkItem("parcasterix", "Parc Astérix", "🇫🇷", R.drawable.logoparcasterix),
    WearParkItem("walibi_ra", "Walibi Rhône-Alpes", "🇫🇷", R.drawable.walibirhonealpeslogo),

    // Alemania
    WearParkItem("europapark", "Europa-Park", "🇩🇪", R.drawable.logoeuropapark),
    WearParkItem("phantasialand", "Phantasialand", "🇩🇪", R.drawable.logophantasialand),
    WearParkItem("movie_park_ger", "Movie Park Germany", "🇩🇪", R.drawable.logomovieparkger),
    WearParkItem("plopsa_de", "Plopsaland Deutschland", "🇩🇪", R.drawable.logoplopsade),
    WearParkItem("heide", "Heide Park", "🇩🇪", R.drawable.logoheide),
    WearParkItem("hansa", "Hansa-Park", "🇩🇪", R.drawable.logohansa),

    // Países Bajos
    WearParkItem("efteling", "Efteling", "🇳🇱", R.drawable.logoefteling),
    WearParkItem("toverland", "Toverland", "🇳🇱", R.drawable.logotoverland),
    WearParkItem("walibi_holland", "Walibi Holland", "🇳🇱", R.drawable.logowalibiholland),

    // Bélgica
    WearParkItem("walibibelgium", "Walibi Belgium", "🇧🇪", R.drawable.logowalibibelgium),
    WearParkItem("plopsa_belg", "Plopsaland Belgium", "🇧🇪", R.drawable.logoplopsabelg),
    WearParkItem("bobbejaanland", "Bobbejaanland", "🇧🇪", R.drawable.logobobbejaanland),
    WearParkItem("bellewaerde", "Bellewaerde", "🇧🇪", R.drawable.logobellewaerde),

    // Italia
    WearParkItem("gardaland", "Gardaland", "🇮🇹", R.drawable.logogardaland),
    WearParkItem("mirabilandia", "Mirabilandia", "🇮🇹", R.drawable.mirabilandia),

    // Suecia
    WearParkItem("liseberg", "Liseberg", "🇸🇪", R.drawable.logoliseberg),

    // Polonia
    WearParkItem("energylandia", "Energylandia", "🇵🇱", R.drawable.logoenergylandia),

    // Canadá
    WearParkItem("canadaw", "Canada's Wonderland", "🇨🇦", R.drawable.logocanadaw),

    // Reino Unido
    WearParkItem("altontowers", "Alton Towers", "🇬🇧", R.drawable.logoaltontowers),
    WearParkItem("thorpe", "Thorpe Park", "🇬🇧", R.drawable.logothorpepark),
    WearParkItem("chessington", "Chessington World", "🇬🇧", R.drawable.logochessington),
    WearParkItem("paultons", "Paultons Park", "🇬🇧", R.drawable.logopaultons),
    WearParkItem("blackpool", "Blackpool Pleasure", "🇬🇧", R.drawable.logoblackpool),

    // EE.UU.
    WearParkItem("dmk", "Disney Magic Kingdom", "🇺🇸", R.drawable.logomagickingdom),
    WearParkItem("epcot", "Disney EPCOT", "🇺🇸", R.drawable.logoepcot),
    WearParkItem("dhs", "Hollywood Studios", "🇺🇸", R.drawable.logodhs),
    WearParkItem("dak", "Animal Kingdom", "🇺🇸", R.drawable.logoanimalkingdom),
    WearParkItem("dlc", "Disneyland California", "🇺🇸", R.drawable.logodisneyland),
    WearParkItem("dca", "California Adventure", "🇺🇸", R.drawable.logodca),
    WearParkItem("usf", "Universal Studios FL", "🇺🇸", R.drawable.logousf),
    WearParkItem("islands_adventure", "Islands of Adventure", "🇺🇸", R.drawable.logoislandsadventure),
    WearParkItem("epic_universe", "Universal Epic Universe", "🇺🇸", R.drawable.logoepicuniverse),
    WearParkItem("universal_hollywood", "Universal Hollywood", "🇺🇸", R.drawable.logouniversalstudioshollywood),
    WearParkItem("seaworld_orl", "SeaWorld Orlando", "🇺🇸", R.drawable.logoseaworldorl),
    WearParkItem("bg_tampa", "Busch Gardens Tampa", "🇺🇸", R.drawable.logobuschgardenstampa),
    WearParkItem("silver_dollar_city", "Silver Dollar City", "🇺🇸", R.drawable.logosilverdollarcity),
    WearParkItem("dollywood", "Dollywood", "🇺🇸", R.drawable.logodollywood)
)

data class WearFilterOption(
    val id: String,
    val label: String,
    val icon: String
)

val FILTER_OPTIONS = listOf(
    WearFilterOption("destacadas", "FILTER_DESTACADAS", "⭐"),
    WearFilterOption("tiempos", "FILTER_TIEMPOS", "⏱️"),
    WearFilterOption("zonas", "FILTER_ZONAS", "🗺️"),
    WearFilterOption("acuaticas", "FILTER_ACUATICAS", "🌊"),
    WearFilterOption("altura", "FILTER_ALTURA", "📐"),
    WearFilterOption("solo", "FILTER_SOLO", "👤"),
    WearFilterOption("maxima", "FILTER_MAXIMA", "🚫")
)

fun getWeatherEmoji(code: Int?): String {
    if (code == null) return "☀️"
    return when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57 -> "🌦️"
        61, 63, 65, 80, 81, 82 -> "🌧️"
        66, 67, 71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "☀️"
    }
}

class MainActivity : ComponentActivity() {

    private var openShowsRequestId by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra("open_shows", false) == true) {
            openShowsRequestId++
        }

        setContent {
            MaterialTheme {
                WearApp(openShowsRequestId = openShowsRequestId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_shows", false)) {
            openShowsRequestId++
        }
    }
}

@Composable
fun WearApp(openShowsRequestId: Int = 0) {
    val context = LocalContext.current
    val detailsListState = rememberScalingLazyListState()
    val parkListState = rememberScalingLazyListState()
    val filterListState = rememberScalingLazyListState()
    val showsListState = rememberScalingLazyListState()
    val scheduleListState = rememberScalingLazyListState()
    val errorListState = rememberScalingLazyListState()
    val aboutListState = rememberScalingLazyListState()
    val scope = rememberCoroutineScope()

    var queueData by remember { mutableStateOf<WearQueueData?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showingParkSelection by remember { mutableStateOf(false) }
    var showingFilterSelection by remember { mutableStateOf(false) }
    var showingShows by remember { mutableStateOf(false) }
    var showingSchedule by remember { mutableStateOf(false) }
    var showingErrorScreen by remember { mutableStateOf(false) }
    var showingAboutApp by remember { mutableStateOf(false) }
    var pendingParkId by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf("destacadas") }

    LaunchedEffect(Unit) {
        queueData = WearDataStore.getQueueData(context)
        if (queueData == null) {
            showingParkSelection = true
        }

        // Bucle de actualización automática cada 5 minutos mientras la app permanezca abierta
        while (true) {
            delay(5.minutes)
            val currentParkId = queueData?.parkId ?: WearDataStore.getSelectedParkId(context)
            val updatedResult = WearQueueRepository.requestParkData(context, currentParkId)
            if (updatedResult is com.ljcf.queuehub.wear.data.WearRequestResult.Success) {
                queueData = updatedResult.data
            }
        }
    }

    // Acceso directo desde el Tile de Próximos Shows
    LaunchedEffect(openShowsRequestId) {
        if (openShowsRequestId > 0) {
            val loaded = queueData ?: WearDataStore.getQueueData(context)
            if (loaded != null) {
                queueData = loaded
                showingParkSelection = false
                showingFilterSelection = false
                showingAboutApp = false
                showingErrorScreen = false
                showingSchedule = false
                showingShows = true
            }
        }
    }

    // Si los datos en caché o recibidos del teléfono no incluyen shows, los descargamos en segundo plano
    LaunchedEffect(queueData?.parkId) {
        val current = queueData ?: return@LaunchedEffect
        if (current.shows.isEmpty()) {
            val fetchedShows = WearQueueRepository.fetchShowsDirect(current.parkId)
            if (fetchedShows.isNotEmpty() && queueData?.parkId == current.parkId) {
                val updated = (queueData ?: current).copy(
                    shows = fetchedShows,
                    timeZone = current.timeZone ?: WearQueueRepository.getTimeZoneForPark(current.parkId)
                )
                queueData = updated
            }
        }
    }

    val currentScreen = when {
        isLoading -> WearScreen.LOADING
        showingAboutApp -> WearScreen.ABOUT_APP
        showingErrorScreen -> WearScreen.ERROR
        showingShows -> WearScreen.SHOWS
        showingSchedule -> WearScreen.SCHEDULE
        showingFilterSelection -> WearScreen.FILTER_SELECTION
        showingParkSelection -> WearScreen.PARK_SELECTION
        else -> WearScreen.DETAILS
    }

    val activeListState = when (currentScreen) {
        WearScreen.DETAILS -> detailsListState
        WearScreen.PARK_SELECTION -> parkListState
        WearScreen.FILTER_SELECTION -> filterListState
        WearScreen.SHOWS -> showsListState
        WearScreen.SCHEDULE -> scheduleListState
        WearScreen.ERROR -> errorListState
        WearScreen.ABOUT_APP -> aboutListState
        WearScreen.LOADING -> null
    }

    var maxTopOffset by remember(activeListState) { mutableIntStateOf(-9999) }

    val timeTextAlpha by remember(activeListState) {
        derivedStateOf {
            val state = activeListState ?: return@derivedStateOf 1f
            val firstItem = state.layoutInfo.visibleItemsInfo.firstOrNull() ?: return@derivedStateOf 1f
            if (firstItem.index == 0) {
                if (firstItem.offset > maxTopOffset) {
                    maxTopOffset = firstItem.offset
                }
                if (firstItem.offset >= maxTopOffset - 8) 1f else 0f
            } else {
                0f
            }
        }
    }
    val animatedTimeTextAlpha by animateFloatAsState(
        targetValue = timeTextAlpha,
        animationSpec = tween(durationMillis = 200),
        label = "time_text_alpha"
    )

    Scaffold(
        timeText = {
            TimeText(
                modifier = Modifier.graphicsLayer { alpha = animatedTimeTextAlpha }
            )
        },
        positionIndicator = {
            if (activeListState != null) {
                PositionIndicator(scalingLazyListState = activeListState)
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (targetState == WearScreen.PARK_SELECTION || targetState == WearScreen.FILTER_SELECTION || targetState == WearScreen.SHOWS || targetState == WearScreen.SCHEDULE || targetState == WearScreen.ERROR || targetState == WearScreen.ABOUT_APP) {
                        (slideInHorizontally { width -> width } + fadeIn()) togetherWith
                        (slideOutHorizontally { width -> -width / 3 } + fadeOut())
                    } else if (initialState == WearScreen.PARK_SELECTION || initialState == WearScreen.FILTER_SELECTION || initialState == WearScreen.SHOWS || initialState == WearScreen.SCHEDULE || initialState == WearScreen.ERROR || initialState == WearScreen.ABOUT_APP) {
                        (slideInHorizontally { width -> -width / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { width -> width } + fadeOut())
                    } else {
                        fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                    }
                },
                label = "wear_screen_transition"
            ) { screen ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hierarchicalFocusGroup(active = screen == currentScreen),
                    contentAlignment = Alignment.Center
                ) {
                when (screen) {
                    WearScreen.LOADING -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            RollerCoasterLoader(
                                modifier = Modifier.width(68.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = WearTranslationProvider.getString(context, "CARGANDO_TIEMPOS"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    WearScreen.ABOUT_APP -> {
                        AboutAppScreen(
                            listState = aboutListState,
                            onBack = { showingAboutApp = false }
                        )
                    }
                    WearScreen.SHOWS -> {
                        val currentData = queueData
                        if (currentData != null) {
                            ShowsScreen(
                                data = currentData,
                                listState = showsListState,
                                onBack = { showingShows = false }
                            )
                        } else {
                            LaunchedEffect(Unit) { showingShows = false }
                        }
                    }
                    WearScreen.SCHEDULE -> {
                        val currentData = queueData
                        if (currentData != null) {
                            ParkScheduleScreen(
                                data = currentData,
                                listState = scheduleListState,
                                onBack = { showingSchedule = false }
                            )
                        } else {
                            LaunchedEffect(Unit) { showingSchedule = false }
                        }
                    }
                    WearScreen.ERROR -> {
                        BackHandler(enabled = queueData != null) {
                            showingErrorScreen = false
                            showingParkSelection = false
                        }
                        ConnectionErrorScreen(
                            listState = errorListState,
                            onRetry = {
                                isLoading = true
                                showingErrorScreen = false
                                val parkToFetch = pendingParkId ?: queueData?.parkId ?: WearDataStore.getSelectedParkId(context)
                                scope.launch(Dispatchers.IO) {
                                    val result = WearQueueRepository.requestParkData(context, parkToFetch)
                                    scope.launch(Dispatchers.Main) {
                                        isLoading = false
                                        when (result) {
                                            is com.ljcf.queuehub.wear.data.WearRequestResult.Success -> {
                                                queueData = result.data
                                                showingParkSelection = false
                                            }
                                            else -> {
                                                showingErrorScreen = true
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                    WearScreen.FILTER_SELECTION -> {
                        FilterSelectionList(
                            listState = filterListState,
                            activeFilter = activeFilter,
                            onFilterSelected = { filterId ->
                                activeFilter = filterId
                                showingFilterSelection = false
                            },
                            onBackToDetails = {
                                showingFilterSelection = false
                            },
                            onOpenAboutApp = { showingAboutApp = true }
                        )
                    }
                    WearScreen.PARK_SELECTION -> {
                        ParkSelectionList(
                            listState = parkListState,
                            onParkSelected = { park ->
                                isLoading = true
                                showingErrorScreen = false
                                showingShows = false
                                showingSchedule = false
                                pendingParkId = park.id
                                scope.launch(Dispatchers.IO) {
                                    WearDataStore.saveSelectedParkId(context, park.id)
                                    val result = WearQueueRepository.requestParkData(context, park.id)
                                    scope.launch(Dispatchers.Main) {
                                        isLoading = false
                                        when (result) {
                                            is com.ljcf.queuehub.wear.data.WearRequestResult.Success -> {
                                                queueData = result.data
                                                showingParkSelection = false
                                            }
                                            else -> {
                                                showingErrorScreen = true
                                            }
                                        }
                                    }
                                }
                            },
                            onBackToDetails = if (queueData != null) {
                                { showingParkSelection = false }
                            } else null,
                            onOpenAboutApp = { showingAboutApp = true }
                        )
                    }
                    WearScreen.DETAILS -> {
                        val currentData = queueData
                        if (currentData != null) {
                            QueueDetailsScreen(
                                listState = detailsListState,
                                data = currentData,
                                activeFilter = activeFilter,
                                onRefresh = {
                                    isLoading = true
                                    showingErrorScreen = false
                                    pendingParkId = currentData.parkId
                                    scope.launch(Dispatchers.IO) {
                                        val result = WearQueueRepository.requestParkData(context, currentData.parkId)
                                        scope.launch(Dispatchers.Main) {
                                            isLoading = false
                                            when (result) {
                                                is com.ljcf.queuehub.wear.data.WearRequestResult.Success -> {
                                                    queueData = result.data
                                                }
                                                else -> {
                                                    showingErrorScreen = true
                                                }
                                            }
                                        }
                                    }
                                },
                                onChangePark = {
                                    showingParkSelection = true
                                },
                                onOpenFilters = {
                                    showingFilterSelection = true
                                },
                                onOpenShows = {
                                    showingShows = true
                                },
                                onOpenSchedule = {
                                    showingSchedule = true
                                }
                            )
                        } else {
                            ParkSelectionList(
                                listState = parkListState,
                                onParkSelected = { park ->
                                    isLoading = true
                                    showingErrorScreen = false
                                    showingShows = false
                                    showingSchedule = false
                                    pendingParkId = park.id
                                    scope.launch(Dispatchers.IO) {
                                        WearDataStore.saveSelectedParkId(context, park.id)
                                        val result = WearQueueRepository.requestParkData(context, park.id)
                                        scope.launch(Dispatchers.Main) {
                                            isLoading = false
                                            when (result) {
                                                is com.ljcf.queuehub.wear.data.WearRequestResult.Success -> {
                                                    queueData = result.data
                                                    showingParkSelection = false
                                                }
                                                else -> {
                                                    showingErrorScreen = true
                                                }
                                            }
                                        }
                                    }
                                },
                                onOpenAboutApp = { showingAboutApp = true }
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

enum class WearScreen {
    LOADING,
    DETAILS,
    PARK_SELECTION,
    FILTER_SELECTION,
    SHOWS,
    SCHEDULE,
    ERROR,
    ABOUT_APP
}

sealed class WearListItem {
    data class Header(val title: String) : WearListItem()
    data class Ride(val ride: WearRideState, val subtext: String? = null) : WearListItem()
}

@Composable
fun SectionHeaderCard(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD54F)
        )
    }
}

@Composable
fun QueueDetailsScreen(
    data: WearQueueData,
    activeFilter: String,
    onRefresh: () -> Unit,
    onChangePark: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenShows: () -> Unit,
    onOpenSchedule: () -> Unit,
    listState: ScalingLazyListState = rememberScalingLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(data.parkId, activeFilter) {
        listState.scrollToItem(0)
    }

    val parkLogoRes = remember(data.parkId) {
        POPULAR_PARKS.firstOrNull { it.id == data.parkId }?.logoRes
    }

    val currentFilterIcon = remember(activeFilter) {
        FILTER_OPTIONS.firstOrNull { it.id == activeFilter }?.icon ?: "⭐"
    }

    val parkTimeZone = remember(data.parkId, data.timeZone) {
        data.timeZone ?: WearQueueRepository.getTimeZoneForPark(data.parkId)
    }

    val todayShowsCount = remember(data.shows, parkTimeZone) {
        if (data.shows.isEmpty()) {
            0
        } else {
            val todayParkStr = try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone(parkTimeZone)
                }.format(Date())
            } catch (_: Exception) {
                ""
            }
            data.shows.count { show ->
                val times = if (show.dates.isNotEmpty()) {
                    show.dates[todayParkStr] ?: emptyList()
                } else {
                    show.showtimes
                }
                times.isNotEmpty()
            }
        }
    }

    val displayItems = remember(data.rides, data.parkId, activeFilter, context) {
        val items = mutableListOf<WearListItem>()
        when (activeFilter) {
            "zonas" -> {
                val grouped = data.rides.groupBy { WearQueueRepository.getZoneForRide(data.parkId, it.name) }
                grouped.entries.sortedBy { it.key }.forEach { entry ->
                    items.add(WearListItem.Header("📍 ${entry.key}"))
                    entry.value.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
                        .forEach { items.add(WearListItem.Ride(it)) }
                }
            }
            "altura" -> {
                val grouped = data.rides.groupBy { r ->
                    val minH = WearQueueRepository.getMinimumHeight(data.parkId, r.name)
                    when {
                        minH >= 140 -> 0
                        minH >= 120 -> 1
                        minH >= 100 -> 2
                        else -> 3
                    }
                }
                val labels = listOf(
                    WearTranslationProvider.getString(context, "BRACKET_MIN_140"),
                    WearTranslationProvider.getString(context, "BRACKET_MIN_120"),
                    WearTranslationProvider.getString(context, "BRACKET_MIN_100"),
                    WearTranslationProvider.getString(context, "BRACKET_SIN_MIN")
                )
                for (i in 0..3) {
                    val bracketRides = grouped[i] ?: continue
                    items.add(WearListItem.Header("📏 ${labels[i]}"))
                    bracketRides.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
                        .forEach { r ->
                            val minH = WearQueueRepository.getMinimumHeight(data.parkId, r.name)
                            val subtext = if (minH > 0) {
                                String.format(WearTranslationProvider.getString(context, "SUBTEXT_MIN"), minH)
                            } else {
                                WearTranslationProvider.getString(context, "SUBTEXT_SIN_MIN")
                            }
                            items.add(WearListItem.Ride(r, subtext = subtext))
                        }
                }
            }
            "solo" -> {
                val grouped = data.rides.groupBy { r ->
                    val soloH = WearQueueRepository.getMinSoloHeight(data.parkId, r.name)
                    when {
                        soloH >= 140 -> 0
                        soloH >= 120 -> 1
                        soloH >= 100 -> 2
                        else -> 3
                    }
                }
                val labels = listOf(
                    WearTranslationProvider.getString(context, "BRACKET_SOLO_140"),
                    WearTranslationProvider.getString(context, "BRACKET_SOLO_120"),
                    WearTranslationProvider.getString(context, "BRACKET_SOLO_100"),
                    WearTranslationProvider.getString(context, "BRACKET_SOLO_MENOR_100")
                )
                for (i in 0..3) {
                    val bracketRides = grouped[i] ?: continue
                    items.add(WearListItem.Header("👤 ${labels[i]}"))
                    bracketRides.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
                        .forEach { r ->
                            val soloH = WearQueueRepository.getMinSoloHeight(data.parkId, r.name)
                            val subtext = String.format(WearTranslationProvider.getString(context, "SUBTEXT_SOLO"), soloH)
                            items.add(WearListItem.Ride(r, subtext = subtext))
                        }
                }
            }
            "maxima" -> {
                val grouped = data.rides.groupBy { r ->
                    val maxH = WearQueueRepository.getMaximumHeight(data.parkId, r.name) ?: 0
                    if (maxH > 0) 0 else 1
                }
                val labels = listOf(
                    WearTranslationProvider.getString(context, "BRACKET_MAX_LIMIT"),
                    WearTranslationProvider.getString(context, "BRACKET_NO_MAX")
                )
                for (i in 0..1) {
                    val bracketRides = grouped[i] ?: continue
                    items.add(WearListItem.Header("🚫 ${labels[i]}"))
                    bracketRides.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
                        .forEach { r ->
                            val maxH = WearQueueRepository.getMaximumHeight(data.parkId, r.name)
                            val subtext = if (maxH != null && maxH > 0) {
                                String.format(WearTranslationProvider.getString(context, "SUBTEXT_MAX"), maxH)
                            } else null
                            items.add(WearListItem.Ride(r, subtext = subtext))
                        }
                }
            }
            "destacadas" -> {
                val pinned = data.rides.filter { WearQueueRepository.getPinnedIndex(data.parkId, it.name) != -1 }
                    .sortedBy { WearQueueRepository.getPinnedIndex(data.parkId, it.name) }
                val rest = data.rides.filter { WearQueueRepository.getPinnedIndex(data.parkId, it.name) == -1 }
                    .sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime }.thenBy { it.name })
                if (pinned.isNotEmpty()) {
                    items.add(WearListItem.Header("⭐ ${WearTranslationProvider.getString(context, "PINNED_RIDES_HEADER")}"))
                    pinned.forEach { items.add(WearListItem.Ride(it)) }
                }
                if (rest.isNotEmpty()) {
                    if (pinned.isNotEmpty()) {
                        items.add(WearListItem.Header(WearTranslationProvider.getString(context, "OTHER_RIDES_HEADER")))
                    }
                    rest.forEach { items.add(WearListItem.Ride(it)) }
                }
            }
            "tiempos" -> {
                data.rides.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
                    .forEach { items.add(WearListItem.Ride(it)) }
            }
            "acuaticas" -> {
                val water = data.rides.filter { WearQueueRepository.isWaterRide(data.parkId, it.name) }
                val targetList = if (water.isNotEmpty()) water.sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime }) else data.rides
                targetList.forEach { items.add(WearListItem.Ride(it)) }
            }
            else -> {
                data.rides.forEach { items.add(WearListItem.Ride(it)) }
            }
        }
        items
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 28.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenSchedule() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                if (parkLogoRes != null) {
                    Image(
                        painter = painterResource(id = parkLogoRes),
                        contentDescription = data.parkName,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = data.parkName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // 1. Insignia de Afluencia / Cerrado
                val rawCrowd = if (!data.isParkOpen) "CERRADO" else (data.crowdLevel ?: "CERRADO")
                val translatedCrowd = when (rawCrowd.uppercase()) {
                    "CERRADO" -> WearTranslationProvider.getString(context, "CERRADO_UPPER")
                    "MUY BAJA" -> WearTranslationProvider.getString(context, "MUY_BAJA")
                    "BAJA" -> WearTranslationProvider.getString(context, "BAJA")
                    "MEDIA" -> WearTranslationProvider.getString(context, "MEDIA")
                    "ALTA" -> WearTranslationProvider.getString(context, "ALTA")
                    "MUY ALTA" -> WearTranslationProvider.getString(context, "MUY_ALTA")
                    "EXTREMA" -> WearTranslationProvider.getString(context, "EXTREMA")
                    else -> rawCrowd
                }

                if (rawCrowd.isNotEmpty()) {
                    val crowdBg = when (rawCrowd.uppercase()) {
                        "MUY BAJA", "BAJA" -> Color(0xFF1B3821)
                        "MEDIA" -> Color(0xFF38321B)
                        "ALTA" -> Color(0xFF38291B)
                        "MUY ALTA" -> Color(0xFF381B1B)
                        "EXTREMA" -> Color(0xFF381B38)
                        else -> Color(0xFF381B1B)
                    }
                    val crowdText = when (rawCrowd.uppercase()) {
                        "MUY BAJA", "BAJA" -> Color(0xFF81C784)
                        "MEDIA" -> Color(0xFFFFD54F)
                        "ALTA" -> Color(0xFFFFB74D)
                        "MUY ALTA" -> Color(0xFFE57373)
                        "EXTREMA" -> Color(0xFFE040FB)
                        else -> Color(0xFFE57373)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(crowdBg)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = translatedCrowd,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = crowdText
                        )
                    }
                }

                if (rawCrowd.isNotEmpty() && data.temp != null) {
                    Text(
                        text = "  |  ",
                        fontSize = 9.sp,
                        color = Color.Gray
                    )
                }

                // 2. Clima Open-Meteo
                if (data.temp != null) {
                    val weatherEmoji = getWeatherEmoji(data.weatherCode)
                    val tempInt = data.temp.roundToInt()
                    Text(
                        text = "$weatherEmoji $tempInt°C",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenSchedule() }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${WearTranslationProvider.getString(context, "ACTUALIZADO_PREFIX")}${data.lastUpdated}",
                    fontSize = 9.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF2B2412))
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "📅",
                        fontSize = 8.5.sp,
                        lineHeight = 9.5.sp,
                        style = WEAR_TIGHT_TEXT_STYLE
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "›",
                        fontSize = 10.5.sp,
                        lineHeight = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F),
                        style = WEAR_TIGHT_TEXT_STYLE
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = onRefresh,
                    modifier = Modifier.size(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = Color(0xFFFFD54F),
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_refresh),
                        contentDescription = WearTranslationProvider.getString(context, "REFRESCAR"),
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Chip(
                    onClick = onChangePark,
                    modifier = Modifier.height(36.dp),
                    colors = ChipDefaults.primaryChipColors(backgroundColor = Color(0xFF2C2C2C)),
                    label = { Text(WearTranslationProvider.getString(context, "PARQUE"), fontSize = 11.sp) }
                )

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = onOpenFilters,
                    modifier = Modifier.size(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = Color(0xFFFFD54F),
                        contentColor = Color.Black
                    )
                ) {
                    if (activeFilter == "destacadas") {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_star),
                            contentDescription = WearTranslationProvider.getString(context, "FILTER_DESTACADAS"),
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = currentFilterIcon,
                            fontSize = 16.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (data.shows.isNotEmpty()) {
            item {
                val showsLabel = WearTranslationProvider.getString(context, "SHOWS_BUTTON")
                val badgeText = if (todayShowsCount > 0) {
                    "🎭 $showsLabel ($todayShowsCount) ›"
                } else {
                    "🎭 $showsLabel ›"
                }
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF2B2412))
                        .border(
                            BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onOpenShows() }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (displayItems.isEmpty()) {
            item {
                Text(
                    text = WearTranslationProvider.getString(context, "SIN_ATRACCIONES"),
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            itemsIndexed(
                items = displayItems,
                key = { index, item ->
                    when (item) {
                        is WearListItem.Header -> "header_${item.title}_$index"
                        is WearListItem.Ride -> "ride_${item.ride.name}_${item.subtext ?: ""}_$index"
                    }
                }
            ) { _, item ->
                when (item) {
                    is WearListItem.Header -> SectionHeaderCard(title = item.title)
                    is WearListItem.Ride -> RideCard(ride = item.ride, subtext = item.subtext)
                }
            }
        }

        if (displayItems.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                EdgeButton(
                    onClick = {
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    colors = Material3ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = WearTranslationProvider.getString(context, "VOLVER_ARRIBA"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RideCard(ride: WearRideState, subtext: String? = null) {
    val context = LocalContext.current
    val statusUpper = ride.status?.uppercase()
    val isSpecialStatus = !ride.isOpen && (statusUpper == "DOWN" || statusUpper == "NOT_OPERATING" || statusUpper == "REFURBISHMENT" || statusUpper == "CLOSED_TODAY")

    val waitText = remember(ride.isOpen, ride.waitTime, statusUpper, context) {
        when {
            ride.isOpen || statusUpper == "OPERATING" || statusUpper == "FULL" -> "${ride.waitTime} min"
            statusUpper == "DOWN" -> WearTranslationProvider.getString(context, "STATUS_DOWN")
            statusUpper == "NOT_OPERATING" -> WearTranslationProvider.getString(context, "STATUS_NOT_OPERATING")
            statusUpper == "REFURBISHMENT" -> WearTranslationProvider.getString(context, "STATUS_REFURBISHMENT")
            statusUpper == "CLOSED_TODAY" -> WearTranslationProvider.getString(context, "STATUS_CLOSED_TODAY")
            else -> WearTranslationProvider.getString(context, "CERRADO_RIDE")
        }
    }
    val waitColor = remember(ride.isOpen, ride.waitTime, statusUpper) {
        when {
            ride.isOpen || statusUpper == "OPERATING" || statusUpper == "FULL" -> when {
                ride.waitTime <= 15 -> Color(0xFF81C784)
                ride.waitTime <= 40 -> Color(0xFFFFB74D)
                else -> Color(0xFFE57373)
            }
            statusUpper == "DOWN" || statusUpper == "NOT_OPERATING" -> Color(0xFFFFD54F)
            statusUpper == "REFURBISHMENT" -> Color(0xFF90A4AE)
            else -> Color(0xFFE57373)
        }
    }

    val borderStroke = remember { BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.35f)) }
    val cardShape = remember { RoundedCornerShape(18.dp) }

    Card(
        onClick = {},
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .border(borderStroke, shape = cardShape),
        backgroundPainter = CardDefaults.cardBackgroundPainter(
            startBackgroundColor = Color(0xFF1E1E1E),
            endBackgroundColor = Color(0xFF181818)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ride.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtext != null) {
                    Text(
                        text = subtext,
                        fontSize = 10.sp,
                        color = Color.LightGray
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = waitText,
                fontSize = if (isSpecialStatus) 9.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = waitColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FilterSelectionList(
    activeFilter: String,
    onFilterSelected: (String) -> Unit,
    onBackToDetails: () -> Unit,
    onOpenAboutApp: (() -> Unit)? = null,
    listState: ScalingLazyListState = rememberScalingLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 28.dp, bottom = 42.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (onOpenAboutApp != null) Modifier.clickable { onOpenAboutApp() } else Modifier)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "Queue Hub",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "QUEUE HUB",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = WearTranslationProvider.getString(context, "ORDENAR_Y_FILTRAR"),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.LightGray
                )
            }
        }

        item {
            Chip(
                onClick = onBackToDetails,
                colors = ChipDefaults.secondaryChipColors(),
                label = { Text(WearTranslationProvider.getString(context, "VOLVER_AL_PARQUE"), fontSize = 11.sp) }
            )
        }

        items(FILTER_OPTIONS) { option ->
            val isSelected = option.id == activeFilter
            val translatedLabel = WearTranslationProvider.getString(context, option.label)
            Chip(
                onClick = { onFilterSelected(option.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (isSelected) Color(0xFF3B3213) else Color(0xFF222222),
                    contentColor = Color.White
                ),
                label = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${option.icon}  $translatedLabel",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFFFFD54F) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Text(
                                text = "✔",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(2.dp))
            EdgeButton(
                onClick = {
                    scope.launch { listState.animateScrollToItem(0) }
                },
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "VOLVER_ARRIBA"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ParkSelectionList(
    onParkSelected: (WearParkItem) -> Unit,
    onBackToDetails: (() -> Unit)? = null,
    onOpenAboutApp: (() -> Unit)? = null,
    listState: ScalingLazyListState = rememberScalingLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 28.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (onOpenAboutApp != null) Modifier.clickable { onOpenAboutApp() } else Modifier)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "Queue Hub",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "QUEUE HUB",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = WearTranslationProvider.getString(context, "SELECCIONAR_PARQUE"),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.LightGray
                )
            }
        }

        if (onBackToDetails != null) {
            item {
                Chip(
                    onClick = onBackToDetails,
                    colors = ChipDefaults.secondaryChipColors(),
                    label = { Text(WearTranslationProvider.getString(context, "VOLVER_AL_PARQUE"), fontSize = 11.sp) }
                )
            }
        }

        items(POPULAR_PARKS) { park ->
            Chip(
                onClick = { onParkSelected(park) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF222222)),
                icon = {
                    Text(
                        text = park.flag,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        if (park.logoRes != null) {
                            Image(
                                painter = painterResource(id = park.logoRes),
                                contentDescription = park.name,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = park.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(2.dp))
            EdgeButton(
                onClick = {
                    scope.launch { listState.animateScrollToItem(0) }
                },
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "VOLVER_ARRIBA"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ConnectionErrorScreen(
    onRetry: () -> Unit,
    listState: ScalingLazyListState = rememberScalingLazyListState(initialCenterItemIndex = 0)
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 16.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.error_conex_watch),
                    contentDescription = WearTranslationProvider.getString(context, "ERROR_TITLE"),
                    modifier = Modifier.size(90.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = WearTranslationProvider.getString(context, "ERROR_TITLE"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        item {
            Text(
                text = WearTranslationProvider.getString(context, "ERROR_DESC"),
                fontSize = 10.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        item {
            Spacer(modifier = Modifier.height(14.dp))
            EdgeButton(
                onClick = onRetry,
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_refresh),
                    contentDescription = WearTranslationProvider.getString(context, "REINTENTAR"),
                    tint = Color.Black,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = WearTranslationProvider.getString(context, "REINTENTAR"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    listState: ScalingLazyListState = rememberScalingLazyListState(initialCenterItemIndex = 0)
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 20.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Queue Hub",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "QUEUE HUB",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F)
                )
            }
        }

        item {
            Card(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF222222),
                    endBackgroundColor = Color(0xFF1A1A1A)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = WearTranslationProvider.getString(context, "VERSION"),
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "2.2.5",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Card(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF222222),
                    endBackgroundColor = Color(0xFF1A1A1A)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = WearTranslationProvider.getString(context, "DESARROLLADOR"),
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Luisja / Ectrooper",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Card(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF222222),
                    endBackgroundColor = Color(0xFF1A1A1A)
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "ABOUT_DESC"),
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
            }
        }

        item {
            Card(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF222222),
                    endBackgroundColor = Color(0xFF1A1A1A)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logoinstagramblanco),
                        contentDescription = "Instagram",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "@queue_hub",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFFD54F)
                    )
                }
            }
        }

        item {
            Card(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF222222),
                    endBackgroundColor = Color(0xFF1A1A1A)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_email),
                        contentDescription = "Correo electrónico",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "queuehub.inc@gmail.com",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFFD54F)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            EdgeButton(
                onClick = onBack,
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "VOLVER"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val WEAR_SHOWTIME_HHMM_REGEX = Regex("""\b(\d{1,2}):(\d{2})\b""")
private val WEAR_LEGACY_SPACE_RANGE_REGEX = Regex("""^(\d{1,2}:\d{2})\s+(\d{1,2}:\d{2})(.*)$""")

private fun normalizeWearShowtimeDisplay(timeStr: String): String {
    val clean = timeStr.trim()
    val spaceRange = WEAR_LEGACY_SPACE_RANGE_REGEX.matchEntire(clean)
    return if (spaceRange != null) {
        val start = parseWearShowtimeStart(spaceRange.groupValues[1])
        val end = parseWearShowtimeStart(spaceRange.groupValues[2])
        val suffix = spaceRange.groupValues[3].trim()
        if (suffix.isNotEmpty()) "$start - $end $suffix" else "$start - $end"
    } else {
        clean
    }
}

private fun parseWearShowtimeStart(timeStr: String): String {
    val clean = timeStr.trim()
    val first = WEAR_SHOWTIME_HHMM_REGEX.find(clean)
    if (first != null) {
        val h = first.groupValues[1].padStart(2, '0')
        val m = first.groupValues[2]
        return "$h:$m"
    }
    return if (clean.contains("-")) {
        clean.substringBefore("-").trim()
    } else {
        clean.substringBefore(" ").trim()
    }
}

private fun parseWearShowtimeEnd(timeStr: String): String {
    val clean = timeStr.trim()
    val last = WEAR_SHOWTIME_HHMM_REGEX.findAll(clean).lastOrNull()
    if (last != null) {
        val h = last.groupValues[1].padStart(2, '0')
        val m = last.groupValues[2]
        return "$h:$m"
    }
    return parseWearShowtimeStart(clean)
}

private fun hasWearShowtimePassed(
    timeStr: String,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String
): Boolean {
    if (selectedDate < todayParkStr) return true
    if (selectedDate > todayParkStr) return false
    val startTime = parseWearShowtimeStart(timeStr)
    val endTime = parseWearShowtimeEnd(timeStr)
    return endTime in startTime..<currentParkTimeStr
}

private fun getWearNextUpcomingShowtime(
    timesForDate: List<String>,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String
): String? {
    if (selectedDate < todayParkStr) return null
    if (selectedDate > todayParkStr) return timesForDate.minOfOrNull { parseWearShowtimeStart(it) }

    return timesForDate
        .filterNot { hasWearShowtimePassed(it, selectedDate, todayParkStr, currentParkTimeStr) }
        .minOfOrNull { parseWearShowtimeStart(it) }
}

private fun convertWearShowtimeToDevice(
    timeStr: String,
    selectedDate: String,
    parkTimeZone: String
): String {
    val normalized = normalizeWearShowtimeDisplay(timeStr)
    if (selectedDate.isEmpty()) return normalized
    return try {
        val parkZone = TimeZone.getTimeZone(parkTimeZone)
        val deviceZone = TimeZone.getDefault()
        if (parkZone.id == deviceZone.id) return normalized

        val inputSdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = parkZone
        }
        val outputSdf = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = deviceZone
        }

        WEAR_SHOWTIME_HHMM_REGEX.replace(normalized) { match ->
            val rawHHMM = "${match.groupValues[1].padStart(2, '0')}:${match.groupValues[2]}"
            val parsed = inputSdf.parse("$selectedDate $rawHHMM")
            if (parsed != null) outputSdf.format(parsed) else match.value
        }
    } catch (_: Exception) {
        normalized
    }
}

private fun formatWearShowDateLabel(
    context: android.content.Context,
    dateStr: String,
    todayParkStr: String,
    tomorrowParkStr: String
): String {
    val langCode = WearDataStore.getLanguageCode(context)
    val locale = Locale.forLanguageTag(langCode)
    return try {
        val inputSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = inputSdf.parse(dateStr) ?: return dateStr
        val dayMonth = SimpleDateFormat("d MMM", locale).format(parsed).replace(".", "")
        when (dateStr) {
            todayParkStr -> "${WearTranslationProvider.getString(context, "SHOWS_TODAY")} · $dayMonth"
            tomorrowParkStr -> "${WearTranslationProvider.getString(context, "SHOWS_TOMORROW")} · $dayMonth"
            else -> {
                val dow = SimpleDateFormat("EEE", locale).format(parsed)
                    .replace(".", "")
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                "$dow · $dayMonth"
            }
        }
    } catch (_: Exception) {
        dateStr
    }
}

private data class WearParkClock(
    val today: String,
    val tomorrow: String,
    val currentTime: String
)

private data class ProcessedWearShow(
    val show: WearShowState,
    val timesForDate: List<String>,
    val hasRemaining: Boolean,
    val nextUpcomingTime: String?
)

private data class WearShowBadgeStyle(
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

@Composable
fun ShowsScreen(
    data: WearQueueData,
    onBack: () -> Unit,
    listState: ScalingLazyListState = rememberScalingLazyListState()
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    val parkTimeZone = remember(data.parkId, data.timeZone) {
        data.timeZone ?: WearQueueRepository.getTimeZoneForPark(data.parkId)
    }

    val parkClock = remember(parkTimeZone) {
        try {
            val parkZone = TimeZone.getTimeZone(parkTimeZone)
            val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = parkZone }
            val timeSdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = parkZone }
            val cal = Calendar.getInstance(parkZone)
            val today = dateSdf.format(cal.time)
            val nowTime = timeSdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val tomorrow = dateSdf.format(cal.time)
            WearParkClock(today, tomorrow, nowTime)
        } catch (_: Exception) {
            WearParkClock("", "", "00:00")
        }
    }
    val todayParkStr = parkClock.today
    val tomorrowParkStr = parkClock.tomorrow
    val currentParkTimeStr = parkClock.currentTime

    val isOnlyTodayAvailable = remember(data.shows) {
        data.shows.isNotEmpty() && data.shows.all { it.dates.isEmpty() || it.source == "ThemeParks.wiki" }
    }

    val availableDates = remember(data.shows, todayParkStr, isOnlyTodayAvailable) {
        if (isOnlyTodayAvailable) {
            listOf(todayParkStr).filter { it.isNotEmpty() }
        } else {
            val allKeys = data.shows.flatMap { it.dates.keys }.toMutableSet()
            if (todayParkStr.isNotEmpty()) allKeys.add(todayParkStr)
            val sortedFuture = if (todayParkStr.isNotEmpty()) {
                allKeys.filter { it >= todayParkStr }.sorted()
            } else {
                allKeys.sorted()
            }
            sortedFuture.ifEmpty { listOf(todayParkStr).filter { it.isNotEmpty() } }
        }
    }

    var selectedDateIndex by remember(data.parkId, availableDates) {
        val todayIdx = availableDates.indexOf(todayParkStr)
        mutableIntStateOf(if (todayIdx >= 0) todayIdx else 0)
    }

    val selectedDate = availableDates.getOrNull(selectedDateIndex) ?: todayParkStr
    val isMultiDay = !isOnlyTodayAvailable && availableDates.size > 1

    LaunchedEffect(selectedDate) {
        listState.scrollToItem(0)
    }

    val processedShows = remember(data.shows, selectedDate, todayParkStr, currentParkTimeStr) {
        data.shows.mapNotNull { showItem ->
            val timesForDate = if (showItem.dates.isNotEmpty()) {
                showItem.dates[selectedDate] ?: emptyList()
            } else if (selectedDate == todayParkStr) {
                showItem.showtimes
            } else {
                emptyList()
            }

            if (timesForDate.isEmpty()) {
                null
            } else {
                val nextUpcoming = getWearNextUpcomingShowtime(
                    timesForDate,
                    selectedDate,
                    todayParkStr,
                    currentParkTimeStr
                )
                val hasRemaining = (selectedDate > todayParkStr) ||
                    (selectedDate == todayParkStr && nextUpcoming != null)
                ProcessedWearShow(showItem, timesForDate, hasRemaining, nextUpcoming)
            }
        }.sortedWith { a, b ->
            when {
                a.hasRemaining && !b.hasRemaining -> -1
                !a.hasRemaining && b.hasRemaining -> 1
                a.hasRemaining && b.hasRemaining -> {
                    val timeCmp = (a.nextUpcomingTime ?: "99:99").compareTo(b.nextUpcomingTime ?: "99:99")
                    if (timeCmp != 0) timeCmp else a.show.name.compareTo(b.show.name, ignoreCase = true)
                }
                else -> a.show.name.compareTo(b.show.name, ignoreCase = true)
            }
        }
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 28.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = "🎭 ${WearTranslationProvider.getString(context, "SHOWS_TITLE")}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = data.parkName,
                    fontSize = 9.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            val dateLabel = formatWearShowDateLabel(context, selectedDate, todayParkStr, tomorrowParkStr)
            if (isMultiDay) {
                val canGoPrev = selectedDateIndex > 0
                val canGoNext = selectedDateIndex < availableDates.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (canGoPrev) Color(0xFF2B2412) else Color(0xFF1A1A1A))
                            .border(
                                1.dp,
                                if (canGoPrev) Color(0xFFFFD54F).copy(alpha = 0.6f) else Color(0xFF333333),
                                CircleShape
                            )
                            .clickable(enabled = canGoPrev) {
                                if (selectedDateIndex > 0) selectedDateIndex--
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "‹",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canGoPrev) Color(0xFFFFD54F) else Color(0xFF555555)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF222222))
                            .border(
                                1.dp,
                                Color(0xFFFFD54F).copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dateLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD54F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (canGoNext) Color(0xFF2B2412) else Color(0xFF1A1A1A))
                            .border(
                                1.dp,
                                if (canGoNext) Color(0xFFFFD54F).copy(alpha = 0.6f) else Color(0xFF333333),
                                CircleShape
                            )
                            .clickable(enabled = canGoNext) {
                                if (selectedDateIndex < availableDates.lastIndex) selectedDateIndex++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "›",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canGoNext) Color(0xFFFFD54F) else Color(0xFF555555)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF222222))
                        .border(
                            1.dp,
                            Color(0xFFFFD54F).copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📅 $dateLabel",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (processedShows.isEmpty()) {
            item {
                Text(
                    text = WearTranslationProvider.getString(context, "SHOWS_EMPTY_DAY"),
                    fontSize = 11.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp)
                )
            }
        } else {
            itemsIndexed(
                items = processedShows,
                key = { index, item -> "${item.show.id}_${item.show.name}_${selectedDate}_$index" }
            ) { _, item ->
                WearShowCard(
                    show = item.show,
                    timesForDate = item.timesForDate,
                    hasRemaining = item.hasRemaining,
                    nextUpcomingTime = item.nextUpcomingTime,
                    selectedDate = selectedDate,
                    todayParkStr = todayParkStr,
                    currentParkTimeStr = currentParkTimeStr,
                    parkTimeZone = parkTimeZone
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            EdgeButton(
                onClick = onBack,
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "VOLVER"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WearShowCard(
    show: WearShowState,
    timesForDate: List<String>,
    hasRemaining: Boolean,
    nextUpcomingTime: String?,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String,
    parkTimeZone: String
) {
    val context = LocalContext.current
    val sortedTimes = remember(timesForDate) {
        timesForDate.sortedBy { parseWearShowtimeStart(it) }
    }

    val durationLabel = remember(show.durationText, show.durationMinutes, sortedTimes, context) {
        val rawDuration = show.durationText?.trim()?.takeIf { it.isNotEmpty() }
            ?: show.durationMinutes?.takeIf { it > 0 }?.toString()
        if (rawDuration != null && sortedTimes.none { parseWearShowtimeStart(it) != parseWearShowtimeEnd(it) }) {
            String.format(
                WearTranslationProvider.getString(context, "SHOWS_DURATION_SHORT"),
                rawDuration
            )
        } else {
            null
        }
    }

    val isToday = selectedDate == todayParkStr
    val statusBadge: WearShowBadgeStyle? = if (isToday) {
        when {
            show.status.equals("DOWN", ignoreCase = true) ->
                WearShowBadgeStyle(
                    WearTranslationProvider.getString(context, "SHOWS_STATUS_DOWN"),
                    Color(0xFF38291B),
                    Color(0xFFFFB74D)
                )
            show.status.equals("REFURBISHMENT", ignoreCase = true) ->
                WearShowBadgeStyle(
                    WearTranslationProvider.getString(context, "SHOWS_STATUS_REFURBISHMENT"),
                    Color(0xFF381B1B),
                    Color(0xFFE57373)
                )
            !hasRemaining ->
                WearShowBadgeStyle(
                    WearTranslationProvider.getString(context, "SHOWS_STATUS_FINISHED"),
                    Color(0xFF2A2A2A),
                    Color(0xFF9E9E9E)
                )
            else -> null
        }
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A1A1A))
            .border(
                BorderStroke(
                    1.dp,
                    if (hasRemaining) Color(0xFFFFD54F).copy(alpha = 0.28f) else Color(0xFF333333)
                ),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = show.name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (hasRemaining) Color.White else Color(0xFFB0B0B0),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 13.sp
        )

        if (!show.locationName.isNullOrBlank() || durationLabel != null) {
            val metaParts = buildList {
                show.locationName?.trim()?.takeIf { it.isNotEmpty() }?.let { add("📍 $it") }
                durationLabel?.let { add("⏱ $it") }
            }
            Text(
                text = metaParts.joinToString("  ·  "),
                fontSize = 9.sp,
                color = Color(0xFF9E9E9E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (statusBadge != null) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusBadge.bgColor)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = statusBadge.label,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusBadge.textColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sortedTimes.forEach { rawTime ->
                val isPassed = hasWearShowtimePassed(
                    rawTime,
                    selectedDate,
                    todayParkStr,
                    currentParkTimeStr
                )
                val isNext = isToday && !isPassed && nextUpcomingTime != null &&
                    parseWearShowtimeStart(rawTime) == nextUpcomingTime
                val displayTime = convertWearShowtimeToDevice(rawTime, selectedDate, parkTimeZone)

                val chipBg = when {
                    isNext -> Color(0xFFFFD54F)
                    isPassed -> Color(0xFF262626)
                    else -> Color(0xFF2B2412)
                }
                val chipTextColor = when {
                    isNext -> Color.Black
                    isPassed -> Color(0xFF757575)
                    else -> Color(0xFFFFE082)
                }
                val chipBorder = when {
                    isNext -> Color(0xFFFFD54F)
                    isPassed -> Color(0xFF333333)
                    else -> Color(0xFFFFD54F).copy(alpha = 0.45f)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBg)
                        .border(1.dp, chipBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayTime,
                        fontSize = 9.sp,
                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = chipTextColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val WEAR_TIGHT_TEXT_STYLE = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

private val WEAR_SCHEDULE_REGULAR_PALETTE = listOf(
    Color(0xFF00E676),
    Color(0xFF00E5FF),
    Color(0xFFFFEA00),
    Color(0xFFE040FB),
    Color(0xFFFF6D00),
    Color(0xFF2979FF),
    Color(0xFFFF4081),
    Color(0xFF1DE9B6)
)

private val WEAR_SCHEDULE_EXTENDED_PALETTE = listOf(
    Color(0xFF8E24AA),
    Color(0xFF1565C0),
    Color(0xFFFFAB00),
    Color(0xFFFF6E40),
    Color(0xFF3D5AFE)
)

private val WEAR_SCHEDULE_SPECIAL_COLOR = Color(0xFFFF4081)

private data class WearCrowdBadgeStyle(
    val text: String,
    val bgColor: Color,
    val textColor: Color
)

private data class WearScheduleLineUi(
    val barColor: Color,
    val text: String,
    val textColor: Color
)

private data class WearCalendarDayUi(
    val dateStr: String,
    val isToday: Boolean,
    val dateLabel: String,
    val isClosed: Boolean,
    val isHighlyRecommended: Boolean,
    val badge: WearCrowdBadgeStyle?,
    val scheduleLines: List<WearScheduleLineUi>,
    val holidayLabel: String?
)

private data class WearCalendarWeek(
    val rangeLabel: String,
    val days: List<WearCalendarDayUi>
)

private data class WearParkCalendarUi(
    val todayItem: WearCalendarDayUi,
    val weeks: List<WearCalendarWeek>
)

private val WEAR_HHMM_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

private fun parseWearTimeToHHmm(rawTime: String?, parkZone: ZoneId): String? {
    val trimmed = rawTime?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.length == 5 && trimmed[2] == ':') return trimmed
    return try {
        OffsetDateTime.parse(trimmed)
            .atZoneSameInstant(parkZone)
            .format(WEAR_HHMM_FORMATTER)
    } catch (_: Exception) {
        val tIdx = trimmed.indexOf('T')
        if (tIdx >= 0 && trimmed.length >= tIdx + 6) {
            trimmed.substring(tIdx + 1, tIdx + 6)
        } else {
            null
        }
    }
}

private fun formatWearHourRange(start: String?, end: String?, parkZone: ZoneId): String? {
    val startStr = parseWearTimeToHHmm(start, parkZone) ?: return null
    val endStr = parseWearTimeToHHmm(end, parkZone) ?: return null
    return "$startStr - $endStr"
}

private fun isWearExtendedEarlier(extStart: String?, regStart: String?, parkZone: ZoneId): Boolean {
    return extStart != null && regStart != null && try {
        OffsetDateTime.parse(extStart).isBefore(OffsetDateTime.parse(regStart))
    } catch (_: Exception) {
        val extHHmm = parseWearTimeToHHmm(extStart, parkZone)
        val regHHmm = parseWearTimeToHHmm(regStart, parkZone)
        extHHmm != null && regHHmm != null && extHHmm < regHHmm
    }
}

private fun resolveWearCrowdBadge(
    context: android.content.Context,
    rawCrowdLevel: String?,
    avgWaitTime: Int
): WearCrowdBadgeStyle? {
    val normalized = rawCrowdLevel?.trim()?.uppercase(Locale.ROOT).orEmpty()
    if (normalized.isEmpty() || normalized == "CLOSED" || normalized == "CERRADO") return null

    val key: String
    val textColor: Color
    val bgColor: Color
    when {
        normalized == "VERY_LOW" || normalized.contains("MUY BAJ") || normalized.contains("VERY LOW") -> {
            key = "MUY_BAJA"
            textColor = Color(0xFF00C853)
            bgColor = Color(0xFF143320)
        }
        normalized == "LOW" || normalized.contains("BAJ") -> {
            key = "BAJA"
            textColor = Color(0xFFB2FF59)
            bgColor = Color(0xFF1F3316)
        }
        normalized == "MODERATE" || normalized == "MEDIUM" || normalized.contains("MED") -> {
            key = "MEDIA"
            textColor = Color(0xFFFFD54F)
            bgColor = Color(0xFF38321B)
        }
        normalized == "VERY_HIGH" || normalized.contains("MUY ALT") || normalized.contains("VERY HIGH") -> {
            key = "MUY_ALTA"
            textColor = Color(0xFFFF6B6B)
            bgColor = Color(0xFF381B1B)
        }
        normalized == "HIGH" || normalized.contains("ALT") -> {
            key = "ALTA"
            textColor = Color(0xFFFF9100)
            bgColor = Color(0xFF38291B)
        }
        normalized == "EXTREME" || normalized.contains("EXTREM") -> {
            key = "EXTREMA"
            textColor = Color(0xFFE040FB)
            bgColor = Color(0xFF381B38)
        }
        else -> return null
    }

    val translated = WearTranslationProvider.getString(context, key)
    val label = if (avgWaitTime > 0) "$translated · ~${avgWaitTime}m" else translated
    return WearCrowdBadgeStyle(text = label, bgColor = bgColor, textColor = textColor)
}

private fun resolveWearHolidayLabel(
    context: android.content.Context,
    forecast: WearForecastDay?
): String? {
    if (forecast == null) return null
    val customName = forecast.holidayName?.trim().orEmpty()
    if (customName.isNotEmpty() && !customName.equals("Festivo", ignoreCase = true)) {
        return customName
    }
    return when {
        forecast.isSchoolVacation -> WearTranslationProvider.getString(context, "HOLIDAY_SCHOOL_VACATION")
        forecast.isBridgeDay -> WearTranslationProvider.getString(context, "HOLIDAY_BRIDGE")
        forecast.isHoliday -> WearTranslationProvider.getString(context, "HOLIDAY_PUBLIC")
        else -> null
    }
}

private fun formatWearCalendarShortDay(date: LocalDate, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM", locale)
    return date.format(formatter).replace(".", "")
}

private fun formatWearCalendarDowDay(date: LocalDate, locale: Locale): String {
    val dowFormatter = DateTimeFormatter.ofPattern("EEE", locale)
    val dow = date.format(dowFormatter)
        .replace(".", "")
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    return "$dow · ${formatWearCalendarShortDay(date, locale)}"
}

private fun formatWearCalendarWeekRange(start: LocalDate, end: LocalDate, locale: Locale): String {
    if (start == end) return formatWearCalendarShortDay(start, locale)
    val monthFormatter = DateTimeFormatter.ofPattern("MMM", locale)
    return if (start.month == end.month && start.year == end.year) {
        val monthStr = end.format(monthFormatter).replace(".", "")
        "${start.dayOfMonth}–${end.dayOfMonth} $monthStr"
    } else {
        "${formatWearCalendarShortDay(start, locale)}–${formatWearCalendarShortDay(end, locale)}"
    }
}

private fun buildWearCalendarUi(
    context: android.content.Context,
    data: WearQueueData,
    calendarData: WearParkCalendarData?
): WearParkCalendarUi {
    val langCode = WearDataStore.getLanguageCode(context)
    val locale = Locale.forLanguageTag(langCode)
    val tzId = calendarData?.timeZone ?: data.timeZone ?: WearQueueRepository.getTimeZoneForPark(data.parkId)
    val parkZone = try {
        ZoneId.of(tzId)
    } catch (_: Exception) {
        ZoneId.of("Europe/Madrid")
    }

    val today = ZonedDateTime.now(parkZone).toLocalDate()
    val scheduleList = calendarData?.schedule.orEmpty()
    val forecastByDate = calendarData?.forecastByDate.orEmpty()
    val scheduleByDate = scheduleList.associateBy { it.date }

    val regularRangeColors = mutableMapOf<String, Color>()
    val extendedRangeColors = mutableMapOf<String, Color>()

    scheduleList
        .mapNotNull { formatWearHourRange(it.openingTime, it.closingTime, parkZone) }
        .distinct()
        .sorted()
        .forEachIndexed { index, range ->
            regularRangeColors[range] =
                WEAR_SCHEDULE_REGULAR_PALETTE[index % WEAR_SCHEDULE_REGULAR_PALETTE.size]
        }

    scheduleList
        .mapNotNull {
            if (it.hasExtended) {
                formatWearHourRange(it.extendedOpeningTime, it.extendedClosingTime, parkZone)
            } else {
                null
            }
        }
        .distinct()
        .sorted()
        .forEachIndexed { index, range ->
            extendedRangeColors[range] =
                WEAR_SCHEDULE_EXTENDED_PALETTE[index % WEAR_SCHEDULE_EXTENDED_PALETTE.size]
        }

    val maxScheduleDate = scheduleList.mapNotNull {
        try {
            LocalDate.parse(it.date)
        } catch (_: Exception) {
            null
        }
    }.maxOrNull()

    val maxForecastDate = forecastByDate.keys.mapNotNull {
        try {
            LocalDate.parse(it)
        } catch (_: Exception) {
            null
        }
    }.maxOrNull()

    val closedBadge = WearCrowdBadgeStyle(
        text = WearTranslationProvider.getString(context, "CERRADO_UPPER"),
        bgColor = Color(0xFF3A1C1C),
        textColor = Color(0xFFEF9A9A)
    )
    val closedTodayText = WearTranslationProvider.getString(context, "CALENDAR_CLOSED_TODAY")
    val closedDayText = WearTranslationProvider.getString(context, "CALENDAR_CLOSED_DAY")
    val noScheduleText = WearTranslationProvider.getString(context, "CALENDAR_NO_SCHEDULE")
    val extraEarlyTag = WearTranslationProvider.getString(context, "CALENDAR_EXTRA_EARLY")
    val extendedLateTag = WearTranslationProvider.getString(context, "CALENDAR_EXTENDED_LATE")
    val specialTag = WearTranslationProvider.getString(context, "CALENDAR_SPECIAL")

    fun buildDayUi(date: LocalDate, isToday: Boolean): WearCalendarDayUi {
        val dateStr = date.toString()
        val scheduleDay = scheduleByDate[dateStr]
        val forecast = forecastByDate[dateStr]

        val regularRange = scheduleDay?.let { formatWearHourRange(it.openingTime, it.closingTime, parkZone) }
        val extendedRange = scheduleDay?.takeIf { it.hasExtended }?.let {
            formatWearHourRange(it.extendedOpeningTime, it.extendedClosingTime, parkZone)
        }
        val specialRange = scheduleDay?.takeIf { it.hasSpecial }?.let {
            formatWearHourRange(it.specialOpeningTime, it.specialClosingTime, parkZone)
        }

        val hasAnyHours = regularRange != null || extendedRange != null || specialRange != null
        val forecastSaysClosed = forecast != null && (
            forecast.status.equals("CLOSED", ignoreCase = true) ||
                forecast.crowdLevel.equals("CLOSED", ignoreCase = true)
            )
        val scheduleExplicitlyClosed = scheduleDay != null &&
            (scheduleDay.type.equals("CLOSED", ignoreCase = true) || !hasAnyHours)
        val missingInsidePublishedSchedule = scheduleDay == null &&
            maxScheduleDate != null && !date.isAfter(maxScheduleDate)
        val todayClosedFallback = isToday && scheduleList.isEmpty() && !data.isParkOpen && data.rides.isNotEmpty()

        val isClosed = !hasAnyHours && (
            scheduleExplicitlyClosed ||
                forecastSaysClosed ||
                missingInsidePublishedSchedule ||
                todayClosedFallback
            )

        val lines = mutableListOf<WearScheduleLineUi>()
        if (isClosed) {
            lines.add(
                WearScheduleLineUi(
                    barColor = Color(0xFFEF5350).copy(alpha = 0.75f),
                    text = if (isToday) closedTodayText else closedDayText,
                    textColor = Color(0xFFEF9A9A)
                )
            )
        } else if (!hasAnyHours) {
            lines.add(
                WearScheduleLineUi(
                    barColor = Color(0xFF555555),
                    text = noScheduleText,
                    textColor = Color(0xFF9E9E9E)
                )
            )
        } else {
            val extendedIsEarly = extendedRange != null &&
                regularRange != null &&
                isWearExtendedEarlier(
                    scheduleDay.extendedOpeningTime,
                    scheduleDay.openingTime,
                    parkZone
                )

            if (extendedRange != null && extendedIsEarly) {
                lines.add(
                    WearScheduleLineUi(
                        barColor = extendedRangeColors[extendedRange] ?: WEAR_SCHEDULE_EXTENDED_PALETTE.first(),
                        text = "$extendedRange ($extraEarlyTag)",
                        textColor = Color(0xFFD0D0D0)
                    )
                )
            }
            if (regularRange != null) {
                lines.add(
                    WearScheduleLineUi(
                        barColor = regularRangeColors[regularRange] ?: WEAR_SCHEDULE_REGULAR_PALETTE.first(),
                        text = regularRange,
                        textColor = Color.White
                    )
                )
            }
            if (extendedRange != null && !extendedIsEarly) {
                lines.add(
                    WearScheduleLineUi(
                        barColor = extendedRangeColors[extendedRange] ?: WEAR_SCHEDULE_EXTENDED_PALETTE.first(),
                        text = "$extendedRange ($extendedLateTag)",
                        textColor = Color(0xFFD0D0D0)
                    )
                )
            }
            if (specialRange != null) {
                lines.add(
                    WearScheduleLineUi(
                        barColor = WEAR_SCHEDULE_SPECIAL_COLOR,
                        text = "$specialRange ($specialTag)",
                        textColor = Color(0xFFF48FB1)
                    )
                )
            }
        }

        val badge = when {
            isClosed -> closedBadge
            forecast != null -> resolveWearCrowdBadge(context, forecast.crowdLevel, forecast.avgWaitTime)
            isToday && !data.crowdLevel.isNullOrEmpty() -> resolveWearCrowdBadge(context, data.crowdLevel, 0)
            else -> null
        }

        val holidayLabel = resolveWearHolidayLabel(context, forecast)
        val isHighlyRecommended = !isClosed &&
            forecast?.recommendation.equals("highly_recommended", ignoreCase = true)

        return WearCalendarDayUi(
            dateStr = dateStr,
            isToday = isToday,
            dateLabel = if (isToday) {
                formatWearCalendarShortDay(date, locale)
            } else {
                formatWearCalendarDowDay(date, locale)
            },
            isClosed = isClosed,
            isHighlyRecommended = isHighlyRecommended,
            badge = badge,
            scheduleLines = lines,
            holidayLabel = holidayLabel
        )
    }

    val todayItem = buildDayUi(today, isToday = true)

    val furthestRaw = listOfNotNull(maxScheduleDate, maxForecastDate).maxOrNull()
    val maxCap = today.plusDays(180)
    val maxFutureDate = when {
        furthestRaw == null -> null
        furthestRaw.isAfter(maxCap) -> maxCap
        else -> furthestRaw
    }

    val weeks = mutableListOf<WearCalendarWeek>()
    if (maxFutureDate != null && maxFutureDate.isAfter(today)) {
        var cursor = today.plusDays(1)
        while (!cursor.isAfter(maxFutureDate)) {
            val weekEndCandidate = cursor.plusDays(6)
            val weekEnd = if (weekEndCandidate.isAfter(maxFutureDate)) maxFutureDate else weekEndCandidate
            val daysInWeek = mutableListOf<WearCalendarDayUi>()
            var d = cursor
            while (!d.isAfter(weekEnd)) {
                daysInWeek.add(buildDayUi(d, isToday = false))
                d = d.plusDays(1)
            }
            weeks.add(
                WearCalendarWeek(
                    rangeLabel = formatWearCalendarWeekRange(cursor, weekEnd, locale),
                    days = daysInWeek
                )
            )
            cursor = cursor.plusDays(7)
        }
    }

    return WearParkCalendarUi(todayItem = todayItem, weeks = weeks)
}

@Composable
fun ParkScheduleScreen(
    data: WearQueueData,
    onBack: () -> Unit,
    listState: ScalingLazyListState = rememberScalingLazyListState()
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    var calendarData by remember(data.parkId) {
        mutableStateOf(WearQueueRepository.getCachedParkCalendar(data.parkId))
    }
    var isLoading by remember(data.parkId) {
        mutableStateOf(calendarData == null)
    }

    LaunchedEffect(data.parkId) {
        val cached = WearQueueRepository.getCachedParkCalendar(data.parkId)
        if (cached != null) {
            calendarData = cached
            isLoading = false
        } else {
            isLoading = true
            calendarData = WearQueueRepository.fetchParkCalendar(data.parkId)
            isLoading = false
        }
    }

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                RollerCoasterLoader(modifier = Modifier.width(64.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = WearTranslationProvider.getString(context, "CALENDAR_LOADING"),
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val calendarUi = remember(data.parkId, data.isParkOpen, data.crowdLevel, calendarData, context) {
        buildWearCalendarUi(context, data, calendarData)
    }

    var selectedWeekIndex by remember(data.parkId, calendarUi.weeks.size) {
        mutableIntStateOf(0)
    }
    val safeWeekIndex = selectedWeekIndex.coerceIn(0, (calendarUi.weeks.size - 1).coerceAtLeast(0))
    val currentWeek = calendarUi.weeks.getOrNull(safeWeekIndex)

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = null,
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
            scrollableState = listState,
            hapticFeedbackEnabled = true
        ),
        contentPadding = PaddingValues(top = 26.dp, bottom = 12.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = "📅 ${WearTranslationProvider.getString(context, "CALENDAR_TITLE")}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.parkName,
                    fontSize = 9.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Tarjeta fija de HOY (siempre visible antes del selector de semana)
        item(key = "today_${calendarUi.todayItem.dateStr}") {
            WearScheduleDayCard(day = calendarUi.todayItem)
        }

        if (currentWeek != null) {
            item(key = "week_selector") {
                val canGoPrev = safeWeekIndex > 0
                val canGoNext = safeWeekIndex < calendarUi.weeks.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (canGoPrev) Color(0xFF2B2412) else Color(0xFF1A1A1A))
                            .border(
                                1.dp,
                                if (canGoPrev) Color(0xFFFFD54F).copy(alpha = 0.6f) else Color(0xFF333333),
                                CircleShape
                            )
                            .clickable(enabled = canGoPrev) {
                                if (selectedWeekIndex > 0) selectedWeekIndex--
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "‹",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canGoPrev) Color(0xFFFFD54F) else Color(0xFF555555)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF222222))
                            .border(
                                1.dp,
                                Color(0xFFFFD54F).copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentWeek.rangeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD54F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (canGoNext) Color(0xFF2B2412) else Color(0xFF1A1A1A))
                            .border(
                                1.dp,
                                if (canGoNext) Color(0xFFFFD54F).copy(alpha = 0.6f) else Color(0xFF333333),
                                CircleShape
                            )
                            .clickable(enabled = canGoNext) {
                                if (selectedWeekIndex < calendarUi.weeks.lastIndex) selectedWeekIndex++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "›",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canGoNext) Color(0xFFFFD54F) else Color(0xFF555555)
                        )
                    }
                }
            }

            items(
                items = currentWeek.days,
                key = { day -> "day_${day.dateStr}" }
            ) { day ->
                WearScheduleDayCard(day = day)
            }
        } else {
            item(key = "calendar_empty") {
                Text(
                    text = WearTranslationProvider.getString(context, "CALENDAR_EMPTY"),
                    fontSize = 10.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                )
            }
        }

        item(key = "calendar_back") {
            Spacer(modifier = Modifier.height(8.dp))
            EdgeButton(
                onClick = onBack,
                colors = Material3ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = WearTranslationProvider.getString(context, "VOLVER"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WearScheduleDayCard(day: WearCalendarDayUi) {
    val context = LocalContext.current
    val bgColor = when {
        day.isToday && day.isClosed -> Color(0xFF211616)
        day.isToday -> Color(0xFF1F1D14)
        day.isClosed -> Color(0xFF161313)
        else -> Color(0xFF181818)
    }
    val borderColor = when {
        day.isToday && day.isClosed -> Color(0xFFEF9A9A).copy(alpha = 0.55f)
        day.isToday -> Color(0xFFFFD54F).copy(alpha = 0.65f)
        day.holidayLabel != null -> Color(0xFFFFD54F).copy(alpha = 0.32f)
        day.isClosed -> Color(0xFF332626)
        else -> Color(0xFF2E2E2E)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(14.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (day.isToday) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFFD54F))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = WearTranslationProvider.getString(context, "CALENDAR_TODAY_BADGE"),
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                            style = WEAR_TIGHT_TEXT_STYLE
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = day.dateLabel,
                    fontSize = 10.sp,
                    lineHeight = 11.5.sp,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (day.isClosed && !day.isToday) Color(0xFFB0B0B0) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = WEAR_TIGHT_TEXT_STYLE
                )
                if (day.isHighlyRecommended) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "★",
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = Color(0xFFFFD54F),
                        style = WEAR_TIGHT_TEXT_STYLE
                    )
                }
            }

            if (day.badge != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(day.badge.bgColor)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = day.badge.text,
                        fontSize = 7.5.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = day.badge.textColor,
                        maxLines = 1,
                        style = WEAR_TIGHT_TEXT_STYLE
                    )
                }
            }
        }

        day.scheduleLines.forEach { line ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(line.barColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = line.text,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = line.textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = WEAR_TIGHT_TEXT_STYLE
                )
            }
        }

        if (day.holidayLabel != null) {
            Text(
                text = "🎉 ${day.holidayLabel}",
                fontSize = 8.sp,
                lineHeight = 9.5.sp,
                color = Color(0xFFFFE082),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = WEAR_TIGHT_TEXT_STYLE
            )
        }
    }
}
