package com.ljcf.weather.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.ljcf.weather.ui.components.RollerCoasterLoader
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ljcf.weather.api.*
import com.ljcf.weather.data.WeatherTranslationProvider
import com.ljcf.weather.ui.map.MapMode
import com.ljcf.weather.ui.map.WeatherMapOverlay
import com.ljcf.weather.ui.map.WeatherMapPoint
import com.ljcf.weather.utils.WeatherUtils
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.infowindow.MarkerInfoWindow
import android.view.View
import android.widget.TextView
import com.ljcf.weather.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WeatherScreen(
    lat: Double,
    lon: Double,
    parkName: String,
    locationText: String,
    logoRes: Int,
    fontFamily: FontFamily? = null,
    currentLangCode: String = "es",
    onDismiss: () -> Unit,
    isVisible: Boolean,
    tempUnit: String = "C",
    distUnit: String = "KM"
) {
    if (!isVisible) return

    val viewModel: WeatherViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    // Estado local para controlar las animaciones de entrada/salida
    var isClosing by remember { mutableStateOf(false) }
    var hasStartedAnimation by remember { mutableStateOf(false) }
    var isMapFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasStartedAnimation = true
    }

    val expansionProgress by animateFloatAsState(
        targetValue = if (isMapFullscreen) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "expansionProgress"
    )

    LaunchedEffect(isMapFullscreen) {
        val activity = context as? android.app.Activity
        activity?.requestedOrientation = if (isMapFullscreen) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val dialogScale by animateFloatAsState(
        targetValue = if (hasStartedAnimation && !isClosing) 1f else 0.85f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "DialogScale"
    )

    val dialogAlpha by animateFloatAsState(
        targetValue = if (hasStartedAnimation && !isClosing) 1f else 0f,
        animationSpec = tween(durationMillis = 800), // Aumentado para que no se borre antes del rebote
        label = "DialogAlpha"
    )

    val dismissWithAnimation = {
        if (!isClosing) {
            isClosing = true
            scope.launch {
                delay(850.milliseconds) // Tiempo exacto para que el spring de StiffnessLow termine
                onDismiss()
            }
        }
    }

    LaunchedEffect(lat, lon) {
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", 0))
        Configuration.getInstance().userAgentValue = context.packageName
        viewModel.loadWeather(lat, lon)
    }

    Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f * dialogAlpha))
                .clickable(enabled = !isMapFullscreen) { dismissWithAnimation() },
            contentAlignment = Alignment.Center
        ) {
            val animatedWidth = if (isMapFullscreen) 1f else (0.99f + (0.01f * expansionProgress))
            val animatedHeightFraction = if (isMapFullscreen) 1f else (0.90f + (0.10f * expansionProgress))
            val animatedCornerRadius = 28.dp * (1f - expansionProgress)
            val animatedCardPadding = 16.dp * (1f - expansionProgress)
            val cardBgColor by animateColorAsState(
                targetValue = if (isMapFullscreen) Color.Black else Color(0xFF131524),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "cardColor"
            )

            Box(
                modifier = (if (isMapFullscreen) Modifier.fillMaxSize() else Modifier
                    .fillMaxWidth(animatedWidth)
                    .fillMaxHeight(animatedHeightFraction))
                    .graphicsLayer {
                        scaleX = dialogScale
                        scaleY = dialogScale
                        alpha = dialogAlpha
                    }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = false) {},
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    shape = RoundedCornerShape(animatedCornerRadius),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f * (1f - expansionProgress)))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isMapFullscreen) Modifier.fillMaxHeight() else Modifier)
                            .padding(animatedCardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        // Header
                        AnimatedVisibility(
                            visible = !isMapFullscreen,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .background(Color.White, CircleShape)
                                            .clip(CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = logoRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(54.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = parkName.uppercase(),
                                            color = Color(0xFFFFD54F),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            fontFamily = fontFamily
                                        )
                                        Text(
                                            text = locationText,
                                            color = Color(0xFF989DB0),
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp,
                                            fontFamily = fontFamily
                                        )
                                    }
                                }
                            }
                        }

                    if (!isMapFullscreen) {
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    AnimatedContent(
                        targetState = uiState.isLoading,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(400)).togetherWith(
                                fadeOut(animationSpec = tween(400))
                            )
                        },
                        modifier = if (isMapFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                        label = "LoadingToContentTransition"
                    ) { isLoading ->
                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp), 
                                contentAlignment = Alignment.Center
                            ) {
                                RollerCoasterLoader(
                                    modifier = Modifier.width(100.dp).height(50.dp),
                                    color = Color(0xFFFFD54F)
                                )
                            }
                        } else {
                            if (uiState.weather == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Default.CloudOff,
                                            null,
                                            tint = Color(0xFF989DB0),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = uiState.error ?: "No se pudieron cargar los datos",
                                            color = Color(0xFF989DB0),
                                            fontSize = 14.sp,
                                            fontFamily = fontFamily,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = { viewModel.loadWeather(lat, lon) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Reintentar", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                uiState.weather?.let { weather ->
                                val scrollState = rememberScrollState()
                                
                                // Resetear scroll cuando se abre el diálogo o cambia el parque
                                LaunchedEffect(lat, lon) {
                                    scrollState.scrollTo(0)
                                }
                                
                                val interactionSource = remember { MutableInteractionSource() }
                                
                                val animatedIndex by animateFloatAsState(
                                    targetValue = uiState.selectedHourIndex,
                                    animationSpec = tween(durationMillis = 500),
                                    label = "SliderIndexAnimation"
                                )

                                val interpolatedPoints = remember(animatedIndex, uiState.mapMode, uiState.precipitationGrid, uiState.cloudGrid) {
                                    val grid = if (uiState.mapMode == MapMode.RAIN) uiState.precipitationGrid else uiState.cloudGrid
                                    if (grid.isEmpty()) return@remember emptyList()
                                    
                                    val index = animatedIndex
                                    val floorIdx = index.toInt().coerceIn(0, grid.size - 1)
                                    val ceilIdx = (floorIdx + 1).coerceAtMost(grid.size - 1)
                                    val fraction = index - floorIdx
                                    
                                    val frame1 = grid[floorIdx]
                                    val frame2 = grid[ceilIdx]
                                    
                                    if (frame1.size != frame2.size || fraction == 0f) return@remember frame1
                                    
                                    frame1.zip(frame2) { p1, p2 ->
                                        WeatherMapPoint(
                                            lat = p1.lat * (1 - fraction) + p2.lat * fraction,
                                            lon = p1.lon * (1 - fraction) + p2.lon * fraction,
                                            value = p1.value * (1 - fraction) + p2.value * fraction
                                        )
                                    }
                                }

                                val hourLabels = remember(weather, currentLangCode) {
                                    val allTimes = weather.hourly?.time ?: emptyList()
                                    val currentTime = weather.current?.time
                                    
                                    val currentIndex = if (currentTime != null) {
                                        val currentHourPrefix = currentTime.take(13)
                                        allTimes.indexOfFirst { it.startsWith(currentHourPrefix) }
                                    } else -1
                                    
                                    val selectedTimes = if (currentIndex != -1) {
                                        val start = (currentIndex - 9).coerceAtLeast(0)
                                        allTimes.subList(start, currentIndex + 1)
                                    } else {
                                        allTimes.take(10)
                                    }
                                    
                                    val labels = selectedTimes.map { it.substringAfter("T").take(2) + "h" }.toMutableList()
                                    labels
                                }

                                WeatherScrollableContent(
                                    scrollState = scrollState,
                                    modifier = if (isMapFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                                    isScrollEnabled = !isMapFullscreen
                                ) {
                                    AnimatedVisibility(
                                        visible = !isMapFullscreen,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CurrentWeatherInfo(
                                                weather = weather, 
                                                airQuality = uiState.airQuality, 
                                                fontFamily = fontFamily,
                                                langCode = currentLangCode,
                                                tempUnit = tempUnit,
                                                distUnit = distUnit,
                                                onMetricClick = { viewModel.toggleSelectedMetric(it) }
                                            )
                                            
                                            Spacer(modifier = Modifier.height(16.dp))

                                            val pollenDays = (uiState.airQuality?.hourly?.time?.size ?: 0) / 24
                                            DailyForecastBar(
                                                daily = weather.daily,
                                                selectedIndex = uiState.selectedDayIndex,
                                                langCode = currentLangCode,
                                                tempUnit = tempUnit,
                                                fontFamily = fontFamily,
                                                onDayClick = { viewModel.toggleSelectedDay(it) },
                                                maxDays = if (uiState.selectedMetric == WeatherMetric.POLEN) pollenDays.coerceIn(1, 10) else 10
                                            )

                                            Spacer(modifier = Modifier.height(12.dp))
                                            
                                            AnimatedContent(
                                                targetState = uiState.selectedMetric,
                                                transitionSpec = {
                                                    (fadeIn(animationSpec = tween(400, delayMillis = 100)) + 
                                                     expandVertically(animationSpec = tween(500))).togetherWith(
                                                     fadeOut(animationSpec = tween(150)) + 
                                                     shrinkVertically(animationSpec = tween(500)))
                                                },
                                                label = "MetricForecastTransition"
                                            ) { metric ->
                                                if (metric != null) {
                                                    if (metric == WeatherMetric.POLEN) {
                                                        PollenDetailPager(
                                                            airQuality = uiState.airQuality,
                                                            selectedDayIndex = uiState.selectedDayIndex ?: 0,
                                                            onDayChange = { viewModel.toggleSelectedDay(it) },
                                                            langCode = currentLangCode,
                                                            fontFamily = fontFamily
                                                        )
                                                    } else {
                                                        HourlyMetricBar(
                                                            metric = metric,
                                                            hourly = weather.hourly,
                                                            dayIndex = uiState.selectedDayIndex ?: 0,
                                                            langCode = currentLangCode,
                                                            tempUnit = tempUnit,
                                                            distUnit = distUnit,
                                                            fontFamily = fontFamily
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            AnimatedContent(
                                                targetState = uiState.selectedDayIndex,
                                                transitionSpec = {
                                                    (fadeIn(animationSpec = tween(400, delayMillis = 100)) + 
                                                     expandVertically(animationSpec = tween(500))).togetherWith(
                                                     fadeOut(animationSpec = tween(150)) + 
                                                     shrinkVertically(animationSpec = tween(500)))
                                                },
                                                label = "HourlyForecastTransition"
                                            ) { dayIdx ->
                                                if (dayIdx != null) {
                                                    HourlyForecastBar(
                                                        hourly = weather.hourly,
                                                        dayIndex = dayIdx,
                                                        langCode = currentLangCode,
                                                        tempUnit = tempUnit,
                                                        fontFamily = fontFamily
                                                    )
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.height(16.dp))
                                        }
                                    }

                                    val mapHeight by animateDpAsState(
                                        targetValue = 300.dp,
                                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                                        label = "mapHeight"
                                    )

                                    WeatherMapContainer(
                                        lat = lat,
                                        lon = lon,
                                        parkName = parkName,
                                        mapMode = uiState.mapMode,
                                        weatherPoints = interpolatedPoints,
                                        langCode = currentLangCode,
                                        fontFamily = fontFamily,
                                        isFullscreen = isMapFullscreen,
                                        onFullscreenToggle = { isMapFullscreen = !isMapFullscreen },
                                        onModeToggle = { viewModel.toggleMapMode(it) },
                                        modifier = if (isMapFullscreen) {
                                            Modifier.weight(1f).fillMaxWidth()
                                        } else {
                                            Modifier.fillMaxWidth().height(mapHeight)
                                        }
                                    )
                                    
                                    AnimatedVisibility(
                                        visible = !isMapFullscreen,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Spacer(modifier = Modifier.height(8.dp))

                                            PrecipitationTimeline(
                                                selectedIndex = animatedIndex,
                                                hourLabels = hourLabels,
                                                interactionSource = interactionSource,
                                                fontFamily = fontFamily,
                                                onIndexChange = { viewModel.updateSelectedHour(it) }
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = WeatherTranslationProvider.translate("OSM_ATTRIBUTION", currentLangCode),
                                                color = Color(0xFF989DB0),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Normal,
                                                fontFamily = fontFamily,
                                                modifier = Modifier.clickable {
                                                    uriHandler.openUri("https://www.openstreetmap.org/copyright")
                                                }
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

        // Botón flotante circular de cerrar (X) (desaparece en fullscreen)
        if (!isMapFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF131524), CircleShape)
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable { dismissWithAnimation() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
}
}

@Composable
fun CurrentWeatherInfo(
    weather: FullWeatherResponse, 
    airQuality: AirQualityResponse?, 
    fontFamily: FontFamily? = null,
    langCode: String = "es",
    tempUnit: String = "C",
    distUnit: String = "KM",
    onMetricClick: (WeatherMetric) -> Unit
) {
    val current = weather.current ?: return
    val daily = weather.daily
    
    val tempSuffix = if (tempUnit == "F") "°F" else "°C"
    val windSuffix = if (distUnit == "MI") "mph" else "km/h"
    
    val airHourly = airQuality?.hourly
    
    // Calculamos el polen predominante del día de HOY para el icono principal
    val todayPollen = remember(airHourly) {
        val grassMax = airHourly?.grassPollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        val birchMax = airHourly?.birchPollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        val ragweedMax = airHourly?.ragweedPollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        val alderMax = airHourly?.alderPollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        val mugwortMax = airHourly?.mugwortPollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        val oliveMax = airHourly?.olivePollen?.take(24)?.filterNotNull()?.maxOrNull() ?: 0.0
        
        listOf(
            "POLLEN_GRASS" to grassMax,
            "POLLEN_BIRCH" to birchMax,
            "POLLEN_RAGWEED" to ragweedMax,
            "POLLEN_ALDER" to alderMax,
            "POLLEN_MUGWORT" to mugwortMax,
            "POLLEN_OLIVE" to oliveMax
        ).maxByOrNull { it.second } ?: ("POLLEN_GRASS" to 0.0)
    }

    val currentAirIndex = remember(current.time, airHourly) {
        val prefix = current.time.take(13) // "YYYY-MM-DDTHH"
        airHourly?.time?.indexOfFirst { it.startsWith(prefix) } ?: -1
    }
    
    val sunrise = daily?.sunrise?.firstOrNull()?.substringAfter("T") ?: "--:--"
    val sunset = daily?.sunset?.firstOrNull()?.substringAfter("T") ?: "--:--"
    
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIconDisplay(
                    icon = WeatherUtils.getWeatherIcon(current.weatherCode, current.isDay == 1, current.windSpeed10m),
                    fontSize = 48.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${WeatherUtils.formatTemp(current.temperature2m, tempUnit)}$tempSuffix",
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = fontFamily
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.WbSunny, 
                        null, 
                        tint = Color(0xFFFFD54F), 
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sunrise, 
                        color = Color.White, 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.WbTwilight, 
                        null, 
                        tint = Color(0xFFFFD54F), 
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sunset, 
                        color = Color.White, 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Box(modifier = Modifier.fillMaxWidth()) {
            val listState = rememberLazyListState()
            val canScrollForward by remember { derivedStateOf { listState.canScrollForward } }
            val canScrollBackward by remember { derivedStateOf { listState.canScrollBackward } }

            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // items ...
            item {
                WeatherDetailItem(
                    icon = Icons.Default.Thermostat, 
                    value = "${WeatherUtils.formatTemp(current.apparentTemperature, tempUnit)}°", 
                    label = WeatherTranslationProvider.translate("WEATHER_FEELS_LIKE", langCode), 
                    fontFamily = fontFamily,
                    onClick = { onMetricClick(WeatherMetric.SENSACION) }
                )
            }
            item {
                WeatherDetailItem(
                    icon = Icons.Default.WbSunny, 
                    value = current.uvIndex?.toString() ?: "-", 
                    label = WeatherTranslationProvider.translate("WEATHER_UV_RAYS", langCode), 
                    fontFamily = fontFamily,
                    valueColor = WeatherUtils.getUvColor(current.uvIndex),
                    onClick = { onMetricClick(WeatherMetric.UV) }
                )
            }
            item {
                WeatherDetailItem(
                    icon = Icons.Default.Air, 
                    value = "${WeatherUtils.formatWind(current.windSpeed10m, distUnit)} $windSuffix", 
                    label = WeatherTranslationProvider.translate("WEATHER_WIND", langCode), 
                    fontFamily = fontFamily,
                    onClick = { onMetricClick(WeatherMetric.VIENTO) },
                    extraContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier
                                    .size(10.dp)
                                    .rotate(current.windDirection10m.toFloat())
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = getWindDirectionLabel(current.windDirection10m, langCode),
                                color = Color(0xFFFFD54F),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                        }
                    }
                )
            }
            item {
                WeatherDetailItem(
                    icon = Icons.Default.WaterDrop, 
                    value = "${current.relativeHumidity2m}%", 
                    label = WeatherTranslationProvider.translate("WEATHER_HUMIDITY", langCode), 
                    fontFamily = fontFamily,
                    onClick = { onMetricClick(WeatherMetric.HUMEDAD) }
                )
            }
            item {
                val aqi = if (currentAirIndex != -1) airHourly?.europeanAqi?.getOrNull(currentAirIndex) else airHourly?.europeanAqi?.lastOrNull()
                WeatherDetailItem(
                    icon = Icons.Default.FilterHdr, 
                    value = aqi?.toString() ?: "-", 
                    label = WeatherTranslationProvider.translate("WEATHER_AQI", langCode), 
                    fontFamily = fontFamily,
                    valueColor = if (aqi != null) WeatherUtils.getAqiColor(aqi) else Color.White,
                    onClick = { onMetricClick(WeatherMetric.AQI) }
                )
            }
            item {
                WeatherDetailItem(
                    icon = Icons.Default.Opacity, 
                    value = "${WeatherUtils.formatTemp(current.dewpoint2m, tempUnit)}°", 
                    label = WeatherTranslationProvider.translate("WEATHER_DEW_POINT", langCode), 
                    fontFamily = fontFamily,
                    onClick = { onMetricClick(WeatherMetric.ROCIO) }
                )
            }
            item {
                WeatherDetailItem(
                    icon = Icons.Default.LocalFlorist,
                    value = "${todayPollen.second.toInt()}",
                    label = WeatherTranslationProvider.translate("WEATHER_POLLEN", langCode),
                    fontFamily = fontFamily,
                    onClick = { onMetricClick(WeatherMetric.POLEN) },
                    extraContent = {
                        if (todayPollen.second > 0) {
                            Text(
                                text = WeatherTranslationProvider.translate(todayPollen.first, langCode),
                                color = Color(0xFFFFD54F),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily,
                                maxLines = 1
                            )
                        }
                    }
                )
            }
        }
            
            // Indicador Izquierdo
            if (canScrollBackward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(32.dp)
                        .matchParentSize()
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(Color(0xFF131524).copy(alpha = 0.8f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(20.dp)
                    )
                }
            }

            // Indicador Derecho
            if (canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(32.dp)
                        .matchParentSize()
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0xFF131524).copy(alpha = 0.8f))
                            )
                        ),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherDetailItem(
    icon: ImageVector, 
    value: String, 
    label: String, 
    fontFamily: FontFamily? = null,
    valueColor: Color = Color.White,
    extraContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Icon(icon, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (valueColor != Color.White && valueColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(valueColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = value, 
                color = Color.White, 
                fontWeight = FontWeight.Bold, 
                fontSize = 14.sp, 
                fontFamily = fontFamily,
                maxLines = 1,
                softWrap = false
            )
            
            extraContent?.let {
                Spacer(modifier = Modifier.width(4.dp))
                it()
            }
        }
        Text(text = label, color = Color(0xFF989DB0), fontSize = 10.sp, fontFamily = fontFamily)
    }
}

private fun getWindDirectionLabel(degrees: Int, langCode: String): String {
    val directions = listOf(
        WeatherTranslationProvider.translate("WEATHER_DIR_N", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_NE", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_E", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_SE", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_S", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_SO", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_O", langCode),
        WeatherTranslationProvider.translate("WEATHER_DIR_NO", langCode)
    )
    val index = ((degrees.toDouble() + 22.5) / 45.0).toInt() % 8
    return directions[index]
}

@Composable
fun DailyForecastBar(
    daily: DailyForecast?,
    selectedIndex: Int?,
    langCode: String,
    tempUnit: String = "C",
    fontFamily: FontFamily? = null,
    onDayClick: (Int) -> Unit,
    maxDays: Int = 10
) {
    if (daily == null) return
    
    val locale = Locale.forLanguageTag(langCode)
    
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        val daysCount = daily.time.size.coerceAtMost(maxDays)
        items(daysCount) { index ->
            val dateStr = daily.time[index]
            val isSelected = selectedIndex == index
            val weatherCode = daily.weatherCode.getOrNull(index)
            val dayNum = dateStr.substring(8, 10)
            val dayName = if (index == 0) WeatherTranslationProvider.translate("WEATHER_TODAY", langCode) else {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", locale)
                    val date = sdf.parse(dateStr)
                    val dayFormat = SimpleDateFormat("EEEE", locale)
                    dayFormat.format(date!!)
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                } catch (_: Exception) {
                    ""
                }
            }
            
            val displayTitle = if (dayName.isEmpty()) dayNum else "$dayName $dayNum"
            
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                    .border(
                        width = 2.dp,
                        color = if (isSelected) Color(0xFFFFD54F) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onDayClick(index) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayTitle, 
                    color = if (isSelected) Color(0xFFFFD54F) else Color.White, 
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, 
                    fontFamily = fontFamily
                )
                WeatherIconDisplay(
                    icon = WeatherUtils.getWeatherIcon(
                        code = weatherCode, 
                        isDay = true, 
                        windSpeed = daily.windSpeed10mMax?.getOrNull(index)
                    ),
                    fontSize = 24.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Text(
                    text = "${WeatherUtils.formatTemp(daily.temperature2mMax[index], tempUnit)}° / ${WeatherUtils.formatTemp(daily.temperature2mMin[index], tempUnit)}°", 
                    color = Color.White, 
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
fun HourlyForecastBar(
    hourly: HourlyForecast?,
    dayIndex: Int,
    langCode: String = "es",
    tempUnit: String = "C",
    fontFamily: FontFamily? = null
) {
    if (hourly == null) return
    
    // Extraemos las 24 horas correspondientes al día seleccionado
    val startIndex = dayIndex * 24
    val endIndex = (startIndex + 24).coerceAtMost(hourly.time.size)
    
    if (startIndex >= hourly.time.size) return
    
    val dayHours = hourly.time.subList(startIndex, endIndex)
    val dayTemps = hourly.temperature2m?.subList(startIndex, endIndex) ?: emptyList()
    val dayCodes = hourly.weatherCode?.subList(startIndex, endIndex) ?: emptyList()

    Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(
            text = WeatherTranslationProvider.translate("WEATHER_HOURLY_DETAIL", langCode),
            color = Color(0xFF989DB0),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            fontFamily = fontFamily
        )
        
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.2f))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            itemsIndexed(dayHours) { index, timeStr ->
                val hour = timeStr.substringAfter("T")
                val temp = dayTemps.getOrNull(index)
                val code = dayCodes.getOrNull(index)
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = hour, color = Color(0xFF989DB0), fontSize = 11.sp, fontFamily = fontFamily)
                    WeatherIconDisplay(
                        icon = WeatherUtils.getWeatherIcon(
                            code = code, 
                            isDay = hour.substring(0, 2).toInt() in 7..20,
                            windSpeed = hourly.windSpeed10m?.getOrNull(index)
                        ),
                        fontSize = 18.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Text(
                        text = "${WeatherUtils.formatTemp(temp, tempUnit)}°",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFamily = fontFamily
                    )
                    val prob = hourly.precipitationProbability?.getOrNull(index)
                    if (prob != null && prob > 0) {
                        Text(
                            text = "$prob%",
                            color = Color(0xFF64B5F6),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HourlyMetricBar(
    metric: WeatherMetric,
    hourly: HourlyForecast?,
    dayIndex: Int,
    langCode: String = "es",
    tempUnit: String = "C",
    distUnit: String = "KM",
    fontFamily: FontFamily? = null
) {
    if (hourly == null) return
    
    val startIndex = dayIndex * 24
    val endIndex = (startIndex + 24).coerceAtMost(hourly.time.size)
    
    if (startIndex >= hourly.time.size) return
    
    val dayHours = hourly.time.subList(startIndex, endIndex)
    
    val title = when(metric) {
        WeatherMetric.SENSACION -> WeatherTranslationProvider.translate("WEATHER_FEELS_LIKE_TITLE", langCode)
        WeatherMetric.UV -> WeatherTranslationProvider.translate("WEATHER_UV_INDEX_TITLE", langCode)
        WeatherMetric.VIENTO -> WeatherTranslationProvider.translate("WEATHER_WIND_GUSTS_TITLE", langCode)
        WeatherMetric.HUMEDAD -> WeatherTranslationProvider.translate("WEATHER_HUMIDITY_TITLE", langCode)
        WeatherMetric.AQI -> WeatherTranslationProvider.translate("WEATHER_AQI_TITLE", langCode)
        WeatherMetric.PRESION -> WeatherTranslationProvider.translate("WEATHER_PRESSURE_TITLE", langCode)
        WeatherMetric.ROCIO -> WeatherTranslationProvider.translate("WEATHER_DEW_POINT_TITLE", langCode)
        WeatherMetric.POLEN -> WeatherTranslationProvider.translate("WEATHER_POLLEN_TITLE", langCode)
    }

    Column(modifier = Modifier.padding(top = 0.dp)) {
        Text(
            text = title,
            color = Color(0xFF989DB0),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            fontFamily = fontFamily
        )
        
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.2f))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            itemsIndexed(dayHours) { index, timeStr ->
                val hour = timeStr.substringAfter("T")
                val realIdx = startIndex + index
                
                val valueText: String
                val windSuffix = if (distUnit == "MI") "mph" else "km/h"
                
                when(metric) {
                    WeatherMetric.SENSACION -> {
                        valueText = "${WeatherUtils.formatTemp(hourly.apparentTemperature?.getOrNull(realIdx), tempUnit)}°"
                    }
                    WeatherMetric.UV -> {
                        valueText = hourly.uvIndex?.getOrNull(realIdx)?.toString() ?: "--"
                    }
                    WeatherMetric.VIENTO -> {
                        val speed = hourly.windSpeed10m?.getOrNull(realIdx)
                        valueText = "${WeatherUtils.formatWind(speed, distUnit)} $windSuffix"
                    }
                    WeatherMetric.HUMEDAD -> {
                        valueText = "${hourly.relativeHumidity2m?.getOrNull(realIdx) ?: "--"}%"
                    }
                    WeatherMetric.AQI -> {
                        valueText = "--" 
                    }
                    WeatherMetric.PRESION -> {
                        valueText = "${hourly.pressureMsl?.getOrNull(realIdx)?.toInt() ?: "--"}"
                    }
                    WeatherMetric.ROCIO -> {
                        valueText = "${WeatherUtils.formatTemp(hourly.dewpoint2m?.getOrNull(realIdx), tempUnit)}°"
                    }
                    WeatherMetric.POLEN -> {
                        valueText = "--"
                    }
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = hour, color = Color(0xFF989DB0), fontSize = 11.sp, fontFamily = fontFamily)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = valueText,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFamily = fontFamily
                    )
                    if (metric == WeatherMetric.VIENTO) {
                        val windSuffix = if (distUnit == "MI") "mph" else "km/h"
                        val gust = hourly.windGusts10m?.getOrNull(realIdx)
                        if (gust != null) {
                            Text(
                                text = "${WeatherUtils.formatWind(gust, distUnit)} $windSuffix ${WeatherTranslationProvider.translate("WEATHER_GUST", langCode)}", 
                                color = Color(0xFFFFD54F), 
                                fontSize = 9.sp, 
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherMapContainer(
    lat: Double,
    lon: Double,
    parkName: String,
    mapMode: MapMode,
    weatherPoints: List<WeatherMapPoint>,
    modifier: Modifier = Modifier,
    langCode: String = "es",
    fontFamily: FontFamily? = null,
    isFullscreen: Boolean = false,
    onFullscreenToggle: () -> Unit = {},
    onModeToggle: (MapMode) -> Unit = {}
) {
    val overlay = remember { WeatherMapOverlay() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val markerIcon = remember(context) { ContextCompat.getDrawable(context, R.drawable.ic_marker_red) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    // Pausar y reanudar el MapView con el ciclo de vida para liberar recursos en segundo plano
    DisposableEffect(lifecycleOwner, mapViewRef) {
        val mapView = mapViewRef
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sincronizar overlay con el estado de Compose
    LaunchedEffect(weatherPoints, mapMode) {
        overlay.points = weatherPoints
        overlay.mode = mapMode
        mapViewRef?.invalidate()
    }

    // Efecto para animar el zoom al cambiar de modo
    LaunchedEffect(mapMode) {
        mapViewRef?.let { mapView ->
            val targetZoom = if (mapMode == MapMode.CLOUDS) 8.5 else 10.0
            mapView.controller.animateTo(GeoPoint(lat, lon), targetZoom, 1000L)
        }
    }

    Box(modifier = modifier
        .fillMaxWidth()
        .then(if (!isFullscreen) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier)
        .then(if (!isFullscreen) Modifier.border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)) else Modifier)
    ) {
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(10.0)
                    controller.setCenter(GeoPoint(lat, lon))
                    
                    val currentMapView = this
                    mapViewRef = this
                    val marker = Marker(currentMapView).apply {
                        position = GeoPoint(lat, lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = parkName
                        icon = markerIcon
                        infoWindow = WeatherInfoWindow(this, currentMapView)
                    }
                    
                    marker.setOnMarkerClickListener { m, _ ->
                        if (m.isInfoWindowOpen) {
                            (m.infoWindow as? WeatherInfoWindow)?.closeAnimated()
                        } else {
                            m.showInfoWindow()
                        }
                        true
                    }

                    overlays.add(overlay)
                    overlays.add(marker)
                }
            },
            update = { _ -> },
            modifier = Modifier.fillMaxSize(),
            onRelease = { mapView ->
                mapView.onPause()
                mapView.onDetach()
                if (mapViewRef === mapView) {
                    mapViewRef = null
                }
            }
        )

        // Título del Mapa (Arriba Izquierda)
        Text(
            text = if (mapMode == MapMode.RAIN) 
                WeatherTranslationProvider.translate("WEATHER_RAIN_MAP", langCode)
            else 
                WeatherTranslationProvider.translate("WEATHER_CLOUD_MAP", langCode),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = if (isFullscreen) 12.dp else 8.dp, start = 8.dp)
                .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = fontFamily
        )

        // Selector de Modo (Arriba Derecha)
        MapModeSelector(
            currentMode = mapMode,
            onModeChange = onModeToggle,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = if (isFullscreen) 12.dp else 8.dp, end = 8.dp)
                .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
        )

        // Botones de Navegación del Mapa (Abajo Derecha)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = if (isFullscreen) 16.dp else 16.dp, end = 16.dp)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            NavButton(
                icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = if (isFullscreen) 
                    WeatherTranslationProvider.translate("MAP_EXIT_FULLSCREEN", langCode) 
                else 
                    WeatherTranslationProvider.translate("MAP_FULLSCREEN", langCode),
                onClick = onFullscreenToggle
            )
            
            NavButton(
                icon = Icons.Default.LocationOn,
                contentDescription = WeatherTranslationProvider.translate("MAP_RECENTER", langCode),
                onClick = {
                    val zoom = if (mapMode == MapMode.CLOUDS) 8.5 else 10.0
                    mapViewRef?.controller?.animateTo(GeoPoint(lat, lon), zoom, 500L)
                }
            )
        }

        // Leyendas (Abajo Izquierda)
        AnimatedContent(
            targetState = mapMode,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = if (isFullscreen) 16.dp else 12.dp)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier),
            transitionSpec = { fadeIn().togetherWith(fadeOut()) },
            label = "LegendTransition"
        ) { mode ->
            if (mode == MapMode.RAIN) {
                RainIntensityLegend(langCode = langCode, fontFamily = fontFamily)
            } else {
                CloudIntensityLegend(langCode = langCode, fontFamily = fontFamily)
            }
        }
    }
}

@Composable
fun MapModeSelector(
    currentMode: MapMode,
    onModeChange: (MapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF131524).copy(alpha = 0.8f))
            .padding(4.dp)
    ) {
        val indicatorOffset by animateDpAsState(
            targetValue = if (currentMode == MapMode.RAIN) 0.dp else 36.dp, // 32dp size + 4dp spacer
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "mapModeIndicator"
        )

        // Indicador Deslizante
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x = indicatorOffset.roundToPx(), y = 0) }
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFFD54F))
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            val rainIconColor by animateColorAsState(
                targetValue = if (currentMode == MapMode.RAIN) Color.Black else Color.White.copy(alpha = 0.6f),
                animationSpec = tween(200),
                label = "rainIconColor"
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onModeChange(MapMode.RAIN) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = rainIconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(4.dp))

            val cloudIconColor by animateColorAsState(
                targetValue = if (currentMode == MapMode.CLOUDS) Color.Black else Color.White.copy(alpha = 0.6f),
                animationSpec = tween(200),
                label = "cloudIconColor"
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onModeChange(MapMode.CLOUDS) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Cloud,
                    contentDescription = null,
                    tint = cloudIconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RainIntensityLegend(
    modifier: Modifier = Modifier,
    langCode: String,
    fontFamily: FontFamily? = null
) {
    val gradientColors = remember {
        listOf(
            Color(WeatherMapOverlay.getPrecipitationColor(15.0, 255)), // Extrema (Púrpura)
            Color(WeatherMapOverlay.getPrecipitationColor(10.0, 255)), // Torrencial (Rojo)
            Color(WeatherMapOverlay.getPrecipitationColor(5.0, 255)),  // Muy fuerte (Naranja)
            Color(WeatherMapOverlay.getPrecipitationColor(2.5, 255)),  // Fuerte (Amarillo)
            Color(WeatherMapOverlay.getPrecipitationColor(1.2, 255)),  // Moderada (Verde)
            Color(WeatherMapOverlay.getPrecipitationColor(0.6, 255)),  // Débil (Azul)
            Color(WeatherMapOverlay.getPrecipitationColor(0.2, 255))   // Muy débil (Cian)
        )
    }

    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = gradientColors
                        )
                    )
            )

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier.height(100.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val labels = listOf(
                    WeatherTranslationProvider.translate("WEATHER_RAIN_EXTREME", langCode),
                    WeatherTranslationProvider.translate("WEATHER_RAIN_STRONG", langCode),
                    WeatherTranslationProvider.translate("WEATHER_RAIN_MODERATE", langCode),
                    WeatherTranslationProvider.translate("WEATHER_RAIN_LIGHT", langCode)
                )

                Column(modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Leyenda de lluvia: " + labels.joinToString(", ")
                }) {
                    labels.forEach { label ->
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = fontFamily
                        )
                        if (label != labels.last()) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloudIntensityLegend(
    modifier: Modifier = Modifier,
    langCode: String,
    fontFamily: FontFamily? = null
) {
    val cloudGradient = remember {
        listOf(
            Color(WeatherMapOverlay.getCloudColor(100.0, 255)), // Cubierto
            Color(WeatherMapOverlay.getCloudColor(75.0, 255)),  // Muy nuboso
            Color(WeatherMapOverlay.getCloudColor(50.0, 255)),  // Nuboso
            Color(WeatherMapOverlay.getCloudColor(25.0, 255)),  // Nubes dispersas
            Color(WeatherMapOverlay.getCloudColor(0.0, 255))    // Despejado
        )
    }

    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = cloudGradient
                        )
                    )
            )

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier.height(100.dp).semantics(mergeDescendants = true) {
                    contentDescription = "Leyenda de nubes: ${WeatherTranslationProvider.translate("WEATHER_CLOUD_HIGH", langCode)} a ${WeatherTranslationProvider.translate("WEATHER_CLOUD_LOW", langCode)}"
                },
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = WeatherTranslationProvider.translate("WEATHER_CLOUD_HIGH", langCode),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = fontFamily
                )
                Text(
                    text = WeatherTranslationProvider.translate("WEATHER_CLOUD_LOW", langCode),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

class WeatherInfoWindow(val marker: Marker, mapView: MapView) : MarkerInfoWindow(R.layout.weather_info_window, mapView) {
    override fun onOpen(item: Any?) {
        val title = mView.findViewById<TextView>(R.id.bubble_title)
        title?.text = marker.title
        
        mView.animate().cancel()
        mView.alpha = 0f
        mView.scaleX = 0.8f
        mView.scaleY = 0.8f
        mView.visibility = View.VISIBLE
        
        mView.post {
            mView.pivotX = mView.width / 2f
            mView.pivotY = mView.height.toFloat()
            mView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
    }

    override fun onClose() {
        super.onClose()
        mView.animate().cancel()
    }

    fun closeAnimated(onEnd: (() -> Unit)? = null) {
        if (!isOpen) {
            onEnd?.invoke()
            return
        }
        mView.animate().cancel()
        mView.animate()
            .alpha(0f)
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(150)
            .setInterpolator(android.view.animation.AccelerateInterpolator())
            .withEndAction { 
                close() 
                onEnd?.invoke()
            }
            .start()
    }
}

@Composable
fun PrecipitationTimeline(
    selectedIndex: Float,
    hourLabels: List<String>,
    interactionSource: MutableInteractionSource,
    fontFamily: FontFamily? = null,
    onIndexChange: (Float) -> Unit
) {
    val sliderState = remember {
        SliderState(
            value = selectedIndex,
            trackRange = 0f..9f,
        )
    }
    sliderState.value = selectedIndex

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Slider(
            state = sliderState,
            onValueChange = { onIndexChange(it) },
            interactionSource = interactionSource,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFFFD54F),
                activeTrackColor = Color(0xFFFFD54F),
                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
            ),
            thumb = { _ ->
                Box(
                    modifier = Modifier
                        .size(width = 8.dp, height = 32.dp)
                        .background(Color(0xFFFFD54F), RoundedCornerShape(4.dp))
                )
            },
            track = { sliderState ->
                Box(contentAlignment = Alignment.CenterStart) {
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        drawStopIndicator = null,
                        colors = SliderDefaults.colors(
                            activeTrackColor = Color(0xFFFFD54F),
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(10) { index ->
                            // Añadimos un pequeño margen (0.1) para que el primer punto sea dorado 
                            // cuando el selector está al inicio (0.0)
                            val isPast = index.toFloat() <= selectedIndex - 0.1f
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        color = if (isPast) Color.Black else Color(0xFFFFD54F),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            hourLabels.forEach { label ->
                Text(
                    text = label,
                    color = Color(0xFF989DB0),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
fun PollenDetailPager(
    airQuality: AirQualityResponse?,
    selectedDayIndex: Int,
    onDayChange: (Int) -> Unit,
    langCode: String,
    fontFamily: FontFamily? = null
) {
    val hourly = airQuality?.hourly ?: return
    val pageCount = (hourly.time.size / 24).coerceIn(1, 10)
    
    val pagerState = rememberPagerState(
        initialPage = selectedDayIndex.coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )

    // Sincronizar el pager con el estado global cuando cambia el día desde fuera (DailyForecastBar)
    LaunchedEffect(selectedDayIndex) {
        if (pagerState.currentPage != selectedDayIndex && selectedDayIndex < pageCount) {
            pagerState.animateScrollToPage(selectedDayIndex)
        }
    }

    // Sincronizar el estado global cuando se hace slide en el pager
    LaunchedEffect(pagerState.currentPage) {
        onDayChange(pagerState.currentPage)
    }

    Column(modifier = Modifier.semantics(mergeDescendants = true) {
        heading()
    }) {
        Text(
            text = WeatherTranslationProvider.translate("WEATHER_POLLEN_TITLE", langCode),
            color = Color(0xFF989DB0),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            fontFamily = fontFamily
        )
        
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 16.dp
        ) { pageIndex ->
            PollenDetailCardsContent(
                hourly = hourly,
                dayIndex = pageIndex,
                langCode = langCode,
                fontFamily = fontFamily
            )
        }
        
        // Indicador de puntos para el pager
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(pageCount) { iteration ->
                val color = if (pagerState.currentPage == iteration) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.2f)
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(color)
                        .size(6.dp)
                )
            }
        }
    }
}

@Composable
fun PollenDetailCardsContent(
    hourly: AirQualityHourly,
    dayIndex: Int,
    langCode: String,
    fontFamily: FontFamily? = null
) {
    val startIndex = dayIndex * 24
    val endIndex = (startIndex + 24).coerceAtMost(hourly.time.size)
    
    if (startIndex >= hourly.time.size) return

    val dayAlder = hourly.alderPollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()
    val dayBirch = hourly.birchPollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()
    val dayGrass = hourly.grassPollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()
    val dayMugwort = hourly.mugwortPollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()
    val dayOlive = hourly.olivePollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()
    val dayRagweed = hourly.ragweedPollen?.subList(startIndex, endIndex)?.filterNotNull() ?: emptyList()

    val pollenData = listOf(
        "POLLEN_GRASS" to (dayGrass.maxOrNull() ?: 0.0),
        "POLLEN_BIRCH" to (dayBirch.maxOrNull() ?: 0.0),
        "POLLEN_OLIVE" to (dayOlive.maxOrNull() ?: 0.0),
        "POLLEN_ALDER" to (dayAlder.maxOrNull() ?: 0.0),
        "POLLEN_MUGWORT" to (dayMugwort.maxOrNull() ?: 0.0),
        "POLLEN_RAGWEED" to (dayRagweed.maxOrNull() ?: 0.0)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pollenData.take(3).forEach { [key, value] ->
                PollenCard(
                    name = WeatherTranslationProvider.translate(key, langCode),
                    value = value,
                    color = WeatherUtils.getPollenColor(value),
                    fontFamily = fontFamily,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pollenData.drop(3).forEach { [key, value] ->
                PollenCard(
                    name = WeatherTranslationProvider.translate(key, langCode),
                    value = value,
                    color = WeatherUtils.getPollenColor(value),
                    fontFamily = fontFamily,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun PollenCard(name: String, value: Double, color: Color, fontFamily: FontFamily?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = name.uppercase(), 
            color = Color(0xFF989DB0), 
            fontSize = 8.sp, 
            fontWeight = FontWeight.Bold, 
            fontFamily = fontFamily,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (color != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(color, CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(text = "${value.toInt()}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, fontFamily = fontFamily)
        }
        Text(text = "gr/m³", color = Color(0xFF989DB0), fontSize = 7.sp, fontFamily = fontFamily)
    }
}

@Composable
fun WeatherIconDisplay(
    icon: WeatherUtils.WeatherIcon,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val displayIcon = if (icon is WeatherUtils.WeatherIcon.Emoji && icon.value == "🌫️") {
        WeatherUtils.WeatherIcon.Resource(R.drawable.icono_niebla)
    } else {
        icon
    }

    when (displayIcon) {
        is WeatherUtils.WeatherIcon.Emoji -> {
            Text(
                text = displayIcon.value,
                fontSize = fontSize,
                modifier = modifier
            )
        }
        is WeatherUtils.WeatherIcon.Resource -> {
            Image(
                painter = painterResource(id = displayIcon.resId),
                contentDescription = null,
                modifier = modifier.size(with(LocalDensity.current) { fontSize.toDp() * 1.2f })
            )
        }
        is WeatherUtils.WeatherIcon.Vector -> {
            Icon(
                imageVector = displayIcon.imageVector,
                contentDescription = null,
                tint = Color(0xFFFFD54F),
                modifier = modifier.size(with(LocalDensity.current) { fontSize.toDp() * 1.2f })
            )
        }
    }
}

@Composable
fun WeatherScrollableContent(
    modifier: Modifier = Modifier,
    scrollState: ScrollState,
    isScrollEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = if (!isScrollEnabled) modifier.fillMaxSize() else modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!isScrollEnabled) Modifier.fillMaxHeight() else Modifier)
                .verticalScroll(scrollState, enabled = isScrollEnabled),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
private fun NavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color(0xFFFFD54F),
    content: @Composable (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.88f else 1f, label = "navButtonScale")
    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color(0xFF131524).copy(alpha = 0.8f))
            .clickable(interactionSource = interactionSource, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (content != null) content() else Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}
