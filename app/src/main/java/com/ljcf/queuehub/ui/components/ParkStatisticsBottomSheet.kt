package com.ljcf.queuehub.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import com.ljcf.queuehub.QueueHubMiniLogo
import com.ljcf.queuehub.R
import com.ljcf.queuehub.ScrollableContentWithIndicators
import com.ljcf.queuehub.data.*
import com.ljcf.queuehub.ui.theme.Outfit
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.roundToInt

data class ParkStatisticsData(
    val park: ThemePark,
    val metadata: ParkMetadata,
    val totalRidesCount: Int,
    val totalCoastersCount: Int,
    val totalWaterRidesCount: Int,
    val totalFamilyRidesCount: Int,
    val totalPassagesCount: Int,
    val coastersOpenCount: Int = 0,
    val familyOpenCount: Int = 0,
    val waterOpenCount: Int = 0,
    val operatingRidesCount: Int,
    val downRidesCount: Int,
    val operatingPercentage: Int,
    val averageWaitTime: Int,
    val medianWaitTime: Int,
    val maxWaitRide: Pair<String, Int>?,
    val minWaitRide: Pair<String, Int>?,
    val criticalWaitRidesCount: Int,
    val coastersAvgWait: Int?,
    val coastersMinWait: Int?,
    val coastersMaxWait: Int?,
    val familyAvgWait: Int?,
    val familyMinWait: Int?,
    val familyMaxWait: Int?,
    val waterAvgWait: Int?,
    val waterMinWait: Int?,
    val waterMaxWait: Int?,
    val parkForecast: ParkForecast?,
    val todayPrediction: DayPrediction?
)

fun isCoasterRide(rideName: String): Boolean {
    val upper = rideName.uppercase()
    return upper.contains("COASTER") || upper.contains("BATMAN") || upper.contains("SUPERMAN") ||
           upper.contains("STUNT") || upper.contains("ARKHAM") || upper.contains("TARANTULA") ||
           upper.contains("ABISMO") || upper.contains("SHAMBHALA") || upper.contains("DRAGON KHAN") ||
           upper.contains("STAMPIDA") || upper.contains("RED FORCE") || upper.contains("BARON 1898") ||
           upper.contains("FLY") || upper.contains("TARON") || upper.contains("BLUE FIRE") ||
           upper.contains("SILVER STAR") || upper.contains("TOUTATIS") || upper.contains("KONDAA") ||
           upper.contains("KATUN") || upper.contains("BIP BIP") || upper.contains("CORRECAMINOS") ||
           upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("JERRY") ||
           upper.contains("TREN DE LA MINA") || upper.contains("VERTIGO") || upper.contains("VÉRTIGO") ||
           upper.contains("VAGONETA") || upper.contains("STARDUST") || upper.contains("GLIDERS") ||
           upper.contains("MINE-CART") || upper.contains("WEREWOLF")
}

fun isWaterRide(rideName: String, park: ThemePark? = null): Boolean {
    if (park != null && RideFilterHelper.isWaterRide(rideName, park)) return true
    val upper = rideName.uppercase()
    val isWater = upper.contains("BRAVO") || upper.contains("CATARATAS") || upper.contains("RAPIDOS") ||
            upper.contains("RÁPIDOS") || upper.contains("SPLASH") || upper.contains("RIVER") ||
            upper.contains("FLUME") || upper.contains("IGUAZU") || upper.contains("IGUAZÚ") ||
            upper.contains("YOGUI") || upper.contains("FYRE") || upper.contains("DRILL") ||
            upper.contains("WATER")
    val isAcmeExclusion = upper.contains("ACME") && !upper.contains("RÁPIDOS ACME") && !upper.contains("RAPIDOS ACME")
    return isWater && !isAcmeExclusion
}

fun isTerrorPassage(rideName: String, @Suppress("UNUSED_PARAMETER") park: ThemePark? = null): Boolean {
    val upper = rideName.uppercase()
    val isKidTricked = upper.contains("TRUCO") || upper.contains("TRATO")
    val isTerror = upper.contains("IT EXPERIENCE") || upper.contains("CRIME ALLEY") ||
            upper.contains("LA MONJA") || (upper.contains("MONJA") && !upper.contains("MONJAS")) ||
            upper.contains("WARREN") || upper.contains("EXPEDIENTES") ||
            upper.contains("LLORONA") || upper.contains("HUNT CLUB") ||
            upper.contains("SLASHER") || upper.contains("GHOST TOWN") ||
            upper.contains("DIONESIUM") || upper.contains("CASERÓN") ||
            upper.contains("CASERON") || upper.contains("ASYLUM")
    return isTerror && !isKidTricked
}

fun computeParkStatistics(park: ThemePark, rides: List<Ride>, parkForecast: ParkForecast?): ParkStatisticsData {
    val metadata = ParkMetadataProvider.getMetadata(park)
    val operatingRides = rides.filter { it.isOpen }
    val totalCount = if (rides.isNotEmpty()) rides.size else metadata.totalAttractionsCount
    val operatingCount = operatingRides.size
    val downCount = rides.count { it.status == RideStatus.DOWN }
    val operatingPct = if (totalCount > 0) (operatingCount * 100 / totalCount) else 0

    val totalCoasters = if (metadata.coastersCount > 0) metadata.coastersCount else (if (rides.isNotEmpty()) rides.count { isCoasterRide(it.name) } else 0)
    val totalWater = if (rides.isNotEmpty()) rides.count { isWaterRide(it.name, park) } else metadata.waterRidesCount
    val totalPassages = if (rides.isNotEmpty()) rides.count { isTerrorPassage(it.name, park) } else 0
    val totalFamily = if (rides.isNotEmpty()) (totalCount - totalCoasters - totalWater - totalPassages).coerceAtLeast(0) else metadata.familyRidesCount

    val waitTimes = operatingRides.map { it.waitTime }.sorted()
    val avgWait = if (operatingRides.isNotEmpty()) waitTimes.average().toInt() else 0
    val medianWait = if (waitTimes.isNotEmpty()) {
        if (waitTimes.size % 2 == 1) waitTimes[waitTimes.size / 2]
        else (waitTimes[waitTimes.size / 2 - 1] + waitTimes[waitTimes.size / 2]) / 2
    } else 0

    val maxRide = operatingRides.maxByOrNull { it.waitTime }?.let { it.name to it.waitTime }
    val minRide = operatingRides.filter { it.waitTime >= 0 }.minByOrNull { it.waitTime }?.let { it.name to it.waitTime }
    val criticalCount = operatingRides.count { it.waitTime >= 45 }

    val coasterRides = operatingRides.filter { isCoasterRide(it.name) }
    val waterRides = operatingRides.filter { isWaterRide(it.name, park) }
    val passageRides = operatingRides.filter { isTerrorPassage(it.name, park) }
    val familyRides = operatingRides.filter { it !in coasterRides && it !in waterRides && it !in passageRides }

    val coastersOpen = coasterRides.count { it.isOpen }
    val waterOpen = waterRides.count { it.isOpen }
    val familyOpen = familyRides.count { it.isOpen }

    val coastersAvg = if (coasterRides.isNotEmpty()) coasterRides.map { it.waitTime }.average().toInt() else null
    val coastersMin = coasterRides.filter { it.waitTime >= 0 }.minOfOrNull { it.waitTime }
    val coastersMax = coasterRides.filter { it.waitTime >= 0 }.maxOfOrNull { it.waitTime }

    val waterAvg = if (waterRides.isNotEmpty()) waterRides.map { it.waitTime }.average().toInt() else null
    val waterMin = waterRides.filter { it.waitTime >= 0 }.minOfOrNull { it.waitTime }
    val waterMax = waterRides.filter { it.waitTime >= 0 }.maxOfOrNull { it.waitTime }

    val familyAvg = if (familyRides.isNotEmpty()) familyRides.map { it.waitTime }.average().toInt() else null
    val familyMin = familyRides.filter { it.waitTime >= 0 }.minOfOrNull { it.waitTime }
    val familyMax = familyRides.filter { it.waitTime >= 0 }.maxOfOrNull { it.waitTime }

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val todayPred = parkForecast?.predictions?.find { it.date == todayStr }

    return ParkStatisticsData(
        park = park,
        metadata = metadata,
        totalRidesCount = totalCount,
        totalCoastersCount = totalCoasters,
        totalWaterRidesCount = totalWater,
        totalFamilyRidesCount = totalFamily,
        totalPassagesCount = totalPassages,
        coastersOpenCount = coastersOpen,
        familyOpenCount = familyOpen,
        waterOpenCount = waterOpen,
        operatingRidesCount = operatingCount,
        downRidesCount = downCount,
        operatingPercentage = operatingPct,
        averageWaitTime = avgWait,
        medianWaitTime = medianWait,
        maxWaitRide = maxRide,
        minWaitRide = minRide,
        criticalWaitRidesCount = criticalCount,
        coastersAvgWait = coastersAvg,
        coastersMinWait = coastersMin,
        coastersMaxWait = coastersMax,
        familyAvgWait = familyAvg,
        familyMinWait = familyMin,
        familyMaxWait = familyMax,
        waterAvgWait = waterAvg,
        waterMinWait = waterMin,
        waterMaxWait = waterMax,
        parkForecast = parkForecast,
        todayPrediction = todayPred
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkStatisticsBottomSheet(
    onDismissRequest: () -> Unit,
    park: ThemePark,
    rides: List<Ride>,
    parkForecast: ParkForecast?,
    crowdLevel: String?,
    isParkOpen: Boolean = true,
    currentLang: AppLanguage,
    parkSchedule: List<ParkScheduleDay> = emptyList()
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()
    var fetchedSchedule by remember(park) { mutableStateOf(parkSchedule) }
    var rawForecastMap by remember(park) { mutableStateOf<Map<String, Any>?>(null) }
    var loadedForecast by remember(park) { mutableStateOf(parkForecast) }
    var selectedForecastIndex by remember(park) { mutableIntStateOf(0) }
    var rawDailyHistoryMap by remember(park) { mutableStateOf<Map<String, Any>?>(null) }

    val todayIsoStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LaunchedEffect(park) {
        if (fetchedSchedule.isEmpty()) {
            try {
                fetchedSchedule = QueueTimesApi.instance.getParkSchedule(park)
            } catch (_: Exception) {}
        }
        try {
            val fc = QueueTimesApi.instance.getParkForecast(park)
            if (fc != null) {
                loadedForecast = fc
            }
        } catch (_: Exception) {}
        try {
            val snap = FirebaseFirestore.getInstance().collection("park_forecasts").document(park.name).get().await()
            rawForecastMap = snap.data
        } catch (_: Exception) {}
        try {
            val docId = "${park.id}_${todayIsoStr}"
            val histSnap = FirebaseFirestore.getInstance().collection("park_daily_history").document(docId).get().await()
            rawDailyHistoryMap = histSnap.data
        } catch (_: Exception) {}
    }

    val todayRealSamples = remember(rawDailyHistoryMap) {
        @Suppress("UNCHECKED_CAST")
        (rawDailyHistoryMap?.get("samples") as? List<Map<String, Any>>) ?: emptyList()
    }

    val rawTodayPredMap = remember(rawForecastMap, todayIsoStr) {
        @Suppress("UNCHECKED_CAST")
        val preds = rawForecastMap?.get("predictions") as? List<Map<String, Any>>
        preds?.find { (it["date"] as? String) == todayIsoStr }
    }
    val effectiveForecast = loadedForecast ?: parkForecast
    val statsData = remember(park, rides, effectiveForecast) { computeParkStatistics(park, rides, effectiveForecast) }
    val metadata = statsData.metadata

    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "overscrollAnimation"
    )

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0) {
                    overscrollOffset = (overscrollOffset + available.y * 0.1f).coerceAtLeast(-60f)
                    return Offset(0f, available.y)
                }
                if (available.y > 0) {
                    if (overscrollOffset < 0f) {
                        overscrollOffset = (overscrollOffset + available.y).coerceAtMost(0f)
                    }
                    // Consumir el scroll descendente en el cuerpo para evitar cierres accidentales al deslizar la tarjeta
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                overscrollOffset = 0f
                return if (available.y < 0) available else Velocity.Zero
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true, shouldDismissOnClickOutside = true)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            val sheetScrollState = rememberScrollState()
            val collapseState = remember(park.id) { SheetHeaderCollapseState() }
            val headerCollapseConnection = rememberSheetHeaderCollapseConnection(
                scrollState = sheetScrollState,
                collapseState = collapseState
            )
            val headerScrollableState = rememberScrollableState { delta ->
                if (delta == 0f) 0f else -sheetScrollState.dispatchRawDelta(-delta)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF131524))
                    .graphicsLayer { translationY = animatedOverscroll }
                    .nestedScroll(nestedScrollConnection)
                    .nestedScroll(headerCollapseConnection)
            ) {
                // 1. Cabecera con imagen fija hasta el borde superior y título/logo/valoración fijables al hacer scroll
                ParkStatsStickyHeader(
                    park = park,
                    metadata = metadata,
                    collapseState = collapseState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollable(
                            state = headerScrollableState,
                            orientation = Orientation.Vertical
                        )
                )

                // 2. Cuerpo del Sheet desplazable por debajo de la cabecera fija
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    ScrollableContentWithIndicators(
                        scrollState = sheetScrollState,
                        horizontalPadding = 0.dp,
                        topIndicatorPadding = 6.dp,
                        bottomIndicatorPadding = 10.dp,
                        endIndicatorPadding = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF131524))
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Separador / Ficha Técnica
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                QueueHubSectionHeaderDivider(
                                    title = TranslationProvider.translate("STATS_INFO_HEADER", currentLang).uppercase()
                                )
                            }

                    // Ubicación e Inauguración
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = metadata.flagEmoji, fontSize = 16.sp)
                                Text(
                                    text = metadata.city,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }

                            metadata.surfaceAreaHectares?.let { ha ->
                                Text(
                                    text = "📐 $ha Ha",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFF1E2135),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                            ) {
                                Text(
                                    text = String.format(TranslationProvider.translate("STATS_OPENING_YEAR", currentLang), metadata.openingYear),
                                    color = Color(0xFFFFE082),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            metadata.operatorOwner?.let { op ->
                                Surface(
                                    color = Color(0xFF1E2135),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                                ) {
                                    Text(
                                        text = "🏢 $op",
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Desglose de atracciones por tipo y datos generales con espaciado promediado
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎡 ${String.format(TranslationProvider.translate("STATS_TOTAL_RIDES", currentLang), statsData.totalRidesCount)}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "🎢 ${String.format(TranslationProvider.translate("STATS_COASTERS_COUNT", currentLang), statsData.totalCoastersCount)}",
                                color = Color(0xFFFFE082),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🌊 ${String.format(TranslationProvider.translate("STATS_WATER_COUNT", currentLang), statsData.totalWaterRidesCount)}",
                                color = Color(0xFF64B5F6),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "🧸 ${String.format(TranslationProvider.translate("STATS_FAMILY_COUNT", currentLang), statsData.totalFamilyRidesCount)}",
                                color = Color(0xFFAED581),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (statsData.totalPassagesCount > 0) {
                                Text(
                                    text = "👻 ${String.format(TranslationProvider.translate("STATS_PASSAGES_COUNT", currentLang), statsData.totalPassagesCount)}",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "🏰 ${String.format(TranslationProvider.translate("STATS_ZONES", currentLang), metadata.totalZonesCount)}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (statsData.totalPassagesCount <= 0) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Listado de Zonas Temáticas en pequeñas píldoras
                    if (metadata.zonesList.isNotEmpty()) {
                        OptInZoneChipsRow(zonesList = metadata.zonesList, currentLang = currentLang)
                    }

                    // SECCIÓN 1: ESTADO EN TIEMPO REAL
                    QueueHubSectionHeaderDivider(
                        title = TranslationProvider.translate("STATS_LIVE_HEADER", currentLang).uppercase()
                    )

                    val uptimeColor = when {
                        statsData.operatingPercentage >= 80 -> Color(0xFF00C853) // Verde Intenso
                        statsData.operatingPercentage >= 60 -> Color(0xFFFFD54F) // Amarillo
                        statsData.operatingPercentage >= 40 -> Color(0xFFFF9100) // Naranja
                        else -> Color(0xFFFF5252)                               // Rojo
                    }

                    // Operatividad
                    Surface(
                        color = Color(0xFF1E2135),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(uptimeColor)
                                )
                                Text(
                                    text = TranslationProvider.translate("STATS_UPTIME", currentLang),
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${statsData.operatingPercentage}%",
                                    color = uptimeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = String.format(TranslationProvider.translate("STATS_OPEN_FORMAT", currentLang), statsData.operatingRidesCount, statsData.totalRidesCount),
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    val context = LocalContext.current
                    val todayPred = statsData.todayPrediction
                    val isParkClosed = statsData.operatingRidesCount == 0
                    val intradayStats = remember(statsData, todayRealSamples, isParkClosed) {
                        if (todayRealSamples.isNotEmpty()) {
                            buildIntradayStatsFromFirestore(todayRealSamples, statsData)
                        } else {
                            IntradayStatsTracker.updateAndGet(
                                context = context,
                                park = park,
                                currentAvg = statsData.averageWaitTime,
                                currentMedian = statsData.medianWaitTime,
                                coastersAvg = statsData.coastersAvgWait,
                                familyAvg = statsData.familyAvgWait,
                                waterAvg = statsData.waterAvgWait,
                                isParkClosed = isParkClosed
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Card 1: Media de espera
                        StatKpiCard(
                            modifier = Modifier.weight(1f),
                            title = TranslationProvider.translate("STATS_AVG_WAIT", currentLang),
                            value = "${statsData.averageWaitTime} min",
                            accentColor = Color(0xFF64B5F6),
                            minWait = intradayStats.minAvg,
                            avgWaitOfDay = intradayStats.dailyAvg,
                            maxWait = intradayStats.maxAvg,
                            currentLang = currentLang
                        )

                        // Card 2: Mediana de espera
                        StatKpiCard(
                            modifier = Modifier.weight(1f),
                            title = TranslationProvider.translate("STATS_MEDIAN_WAIT", currentLang),
                            value = "${statsData.medianWaitTime} min",
                            accentColor = Color(0xFF81C784),
                            minWait = intradayStats.minMedian,
                            avgWaitOfDay = intradayStats.dailyMedian,
                            maxWait = intradayStats.maxMedian,
                            currentLang = currentLang
                        )

                        // Card 3: Afluencia Live + Afluencia Prevista + Fecha SO
                        val predCrowdStr = todayPred?.let { TranslationProvider.translateCrowdLevel(it.crowdLevel, currentLang) } ?: "--"
                        val predCrowdColor = todayPred?.let { getCrowdColor(it.crowdLevel) } ?: Color.White
                        val osDateStr = remember {
                            try {
                                android.text.format.DateFormat.getDateFormat(context).format(Date())
                            } catch (_: Exception) {
                                SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
                            }
                        }

                        val liveCrowdValue = if (isParkOpen) TranslationProvider.translateCrowdLevel(crowdLevel ?: "MODERATE", currentLang) else TranslationProvider.translate("CERRADO_LOWER", currentLang)
                        val liveCrowdColor = if (isParkOpen) getCrowdColor(crowdLevel) else Color(0xFFFF5252)

                        StatKpiCard(
                            modifier = Modifier.weight(1f),
                            title = TranslationProvider.translate("STATS_LIVE_CROWD", currentLang),
                            value = liveCrowdValue,
                            accentColor = liveCrowdColor,
                            bottomLabel1 = TranslationProvider.translate("STATS_PREDICTED_CROWD_SHORT", currentLang),
                            bottomColor1 = Color.White.copy(alpha = 0.85f),
                            bottomLabelMid = predCrowdStr,
                            bottomColorMid = predCrowdColor,
                            bottomLabel2 = "📅 $osDateStr",
                            bottomColor2 = Color.White.copy(alpha = 0.7f),
                            currentLang = currentLang
                        )
                    }

                    // Gráfica de tendencia en tiempo real (Media de espera / Mediana de espera)
                    val liveChartPages = remember(intradayStats.points) {
                        listOf(
                            ChartPageData(
                                title = TranslationProvider.translate("STATS_AVG_WAIT", currentLang),
                                accentColor = Color(0xFF64B5F6),
                                points = intradayStats.points.map { it.timeLabel to it.avg }
                            ),
                            ChartPageData(
                                title = TranslationProvider.translate("STATS_MEDIAN_WAIT", currentLang),
                                accentColor = Color(0xFF81C784),
                                points = intradayStats.points.map { it.timeLabel to it.median }
                            )
                        )
                    }

                    IntradayLineChartCard(
                        pages = liveChartPages,
                        initialPageIndex = 0,
                        currentLang = currentLang
                    )

                    // Atracciones en espera crítica (>45 min)
                    if (statsData.criticalWaitRidesCount > 0) {
                        Surface(
                            color = Color(0xFFFF5252).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, Color(0xFFFF5252).copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "⚠️ Espera crítica (>45 min)", color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                val count = statsData.criticalWaitRidesCount
                                val countLabel = if (count == 1) "1 atracción" else "$count atracciones"
                                Text(text = countLabel, color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Mayor cola (Siempre visible)
                    val maxRide = statsData.maxWaitRide
                    StatPeakRow(
                        emoji = "📈",
                        label = TranslationProvider.translate("STATS_MAX_WAIT", currentLang),
                        rideName = maxRide?.first ?: "--",
                        waitTimeMinutes = maxRide?.second,
                        valueColor = Color(0xFFFF8A80)
                    )

                    // Menor cola (Siempre visible)
                    val minRide = statsData.minWaitRide
                    StatPeakRow(
                        emoji = "📉",
                        label = TranslationProvider.translate("STATS_MIN_WAIT", currentLang),
                        rideName = minRide?.first ?: "--",
                        waitTimeMinutes = minRide?.second,
                        valueColor = Color(0xFFAED581)
                    )

                    // Atracciones en avería
                    if (statsData.downRidesCount > 0) {
                        StatDetailRow(
                            emoji = "🛠️",
                            label = TranslationProvider.translate("STATS_DOWN_COUNT", currentLang),
                            value = String.format(TranslationProvider.translate("STATS_RIDES_COUNT_FORMAT", currentLang), statsData.downRidesCount),
                            valueColor = Color(0xFFFFB74D)
                        )
                    }

                    // Mensaje explicativo si el parque está cerrado
                    if (statsData.maxWaitRide == null && statsData.minWaitRide == null && statsData.downRidesCount == 0) {
                        Text(
                            text = TranslationProvider.translate("STATS_NO_LIVE_WAITS", currentLang),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.5.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    QueueHubSectionHeaderDivider(
                        title = TranslationProvider.translate("STATS_CATEGORIES_HEADER", currentLang).uppercase()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryBadge(
                            modifier = Modifier.weight(1f),
                            emoji = "🎢",
                            label = TranslationProvider.translate("STATS_COASTERS_AVG", currentLang),
                            avgWait = statsData.coastersAvgWait,
                            openCount = statsData.coastersOpenCount,
                            totalCount = statsData.totalCoastersCount,
                            minWait = intradayStats.minCoasters,
                            dailyAvgWait = intradayStats.dailyCoasters,
                            maxWait = intradayStats.maxCoasters,
                            accentColor = Color(0xFFFFE082),
                            currentLang = currentLang
                        )
                        CategoryBadge(
                            modifier = Modifier.weight(1f),
                            emoji = "👨‍👩‍👧",
                            label = TranslationProvider.translate("STATS_FAMILY_AVG", currentLang),
                            avgWait = statsData.familyAvgWait,
                            openCount = statsData.familyOpenCount,
                            totalCount = statsData.totalFamilyRidesCount,
                            minWait = intradayStats.minFamily,
                            dailyAvgWait = intradayStats.dailyFamily,
                            maxWait = intradayStats.maxFamily,
                            accentColor = Color(0xFFAED581),
                            currentLang = currentLang
                        )
                        CategoryBadge(
                            modifier = Modifier.weight(1f),
                            emoji = "🌊",
                            label = TranslationProvider.translate("STATS_WATER_AVG", currentLang),
                            avgWait = statsData.waterAvgWait,
                            openCount = statsData.waterOpenCount,
                            totalCount = statsData.totalWaterRidesCount,
                            minWait = intradayStats.minWater,
                            dailyAvgWait = intradayStats.dailyWater,
                            maxWait = intradayStats.maxWater,
                            accentColor = Color(0xFF64B5F6),
                            currentLang = currentLang
                        )
                    }

                    // Gráfica de tendencia por categorías principales (Coasters / Familiares / Acuáticas)
                    val categoryChartPages = remember(intradayStats.points) {
                        listOf(
                            ChartPageData(
                                title = TranslationProvider.translate("STATS_COASTERS_AVG", currentLang),
                                accentColor = Color(0xFFFFE082),
                                points = intradayStats.points.mapNotNull { pt -> pt.coastersAvg?.let { pt.timeLabel to it } }
                            ),
                            ChartPageData(
                                title = TranslationProvider.translate("STATS_FAMILY_AVG", currentLang),
                                accentColor = Color(0xFFAED581),
                                points = intradayStats.points.mapNotNull { pt -> pt.familyAvg?.let { pt.timeLabel to it } }
                            ),
                            ChartPageData(
                                title = TranslationProvider.translate("STATS_WATER_AVG", currentLang),
                                accentColor = Color(0xFF64B5F6),
                                points = intradayStats.points.mapNotNull { pt -> pt.waterAvg?.let { pt.timeLabel to it } }
                            )
                        )
                    }

                    IntradayLineChartCard(
                        pages = categoryChartPages,
                        initialPageIndex = 0,
                        currentLang = currentLang
                    )

                    // SECCIÓN 3: PREVISIÓN PARK.FAN
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QueueHubSectionHeaderDivider(
                            title = TranslationProvider.translate("STATS_PARK_FAN_HEADER", currentLang).uppercase(),
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        val statsUriHandler = LocalUriHandler.current
                        Surface(
                            onClick = {
                                try {
                                    statsUriHandler.openUri("https://park.fan")
                                } catch (_: Exception) {
                                    // Ignorar si no hay navegador disponible
                                }
                            },
                            color = Color(0xFF1E2135),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Almanac AI · park.fan",
                                    color = Color(0xFFFFD54F),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "park.fan",
                                    tint = Color(0xFFFFD54F).copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    val upcomingPredictionsList = remember(effectiveForecast, rawForecastMap, todayIsoStr) {
                        val typedPreds = effectiveForecast?.predictions
                        if (!typedPreds.isNullOrEmpty()) {
                            typedPreds.filter { it.date >= todayIsoStr }.sortedBy { it.date }.take(7)
                        } else {
                            @Suppress("UNCHECKED_CAST")
                            val rawPreds = rawForecastMap?.get("predictions") as? List<Map<String, Any>>
                            rawPreds?.filter { (it["date"] as? String ?: "") >= todayIsoStr }
                                ?.sortedBy { it["date"] as? String }
                                ?.take(7)
                                ?.map { p ->
                                    DayPrediction(
                                        date = p["date"] as? String ?: "",
                                        crowdLevel = p["crowdLevel"] as? String ?: "",
                                        status = p["status"] as? String ?: "",
                                        confidencePercentage = (p["confidencePercentage"] as? Number)?.toDouble() ?: 0.0,
                                        recommendation = p["recommendation"] as? String ?: "",
                                        avgWaitTime = (p["avgWaitTime"] as? Number)?.toInt() ?: 0,
                                        operatingHours = p["operatingHours"] as? String ?: "",
                                        minWaitPredictedTime = p["minWaitPredictedTime"] as? String ?: "",
                                        maxWaitPredictedTime = p["maxWaitPredictedTime"] as? String ?: ""
                                    )
                                } ?: emptyList()
                        }
                    }

                    var displayedForecastIndex by remember(park) { mutableIntStateOf(selectedForecastIndex) }
                    var isExitingPhase by remember(park) { mutableStateOf(false) }
                    var slideNavDirection by remember(park) { mutableIntStateOf(1) }

                    LaunchedEffect(selectedForecastIndex) {
                        if (selectedForecastIndex != displayedForecastIndex) {
                            slideNavDirection = if (selectedForecastIndex > displayedForecastIndex) 1 else -1
                            isExitingPhase = true
                            kotlinx.coroutines.delay(480.milliseconds)
                            displayedForecastIndex = selectedForecastIndex
                            isExitingPhase = false
                        }
                    }

                    val activePred = upcomingPredictionsList.getOrNull(displayedForecastIndex) ?: statsData.todayPrediction

                    if (upcomingPredictionsList.isNotEmpty()) {
                        val activeDateStr = activePred?.date ?: todayIsoStr
                        val formattedDateHeader = remember(activeDateStr, currentLang) {
                            try {
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                val date = sdf.parse(activeDateStr)
                                val outFmt = SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag(currentLang.code))
                                date?.let { outFmt.format(it).replaceFirstChar { char -> char.uppercase() } } ?: activeDateStr
                            } catch (_: Exception) { activeDateStr }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { if (selectedForecastIndex > 0) selectedForecastIndex-- },
                                enabled = selectedForecastIndex > 0 && !isExitingPhase,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Anterior",
                                    tint = if (selectedForecastIndex > 0 && !isExitingPhase) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.2f)
                                )
                            }

                            TwoPhaseStaggeredCard(
                                cardKey = "header_date_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = formattedDateHeader,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            IconButton(
                                onClick = { if (selectedForecastIndex < upcomingPredictionsList.size - 1) selectedForecastIndex++ },
                                enabled = selectedForecastIndex < upcomingPredictionsList.size - 1 && !isExitingPhase,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Siguiente",
                                    tint = if (selectedForecastIndex < upcomingPredictionsList.size - 1 && !isExitingPhase) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.2f)
                                )
                            }
                        }
                    }

                    if (activePred != null) {
                        val liveCrowdStr = if (isParkOpen) TranslationProvider.translateCrowdLevel(crowdLevel ?: "MODERATE", currentLang) else TranslationProvider.translate("CERRADO_LOWER", currentLang)
                        val liveCrowdColor = if (isParkOpen) getCrowdColor(crowdLevel) else Color(0xFFFF5252)
                        val predCrowdStr = TranslationProvider.translateCrowdLevel(activePred.crowdLevel, currentLang)

                        val isClosedDay = activePred.status.equals("CLOSED", ignoreCase = true) ||
                                          activePred.crowdLevel.equals("CLOSED", ignoreCase = true) ||
                                          (activePred.operatingHours.isEmpty() && activePred.avgWaitTime == 0 && !activePred.status.equals("OPERATING", ignoreCase = true))

                        val closedText = TranslationProvider.translate("CERRADO_LOWER", currentLang)
                        val closedColor = Color(0xFFFF5252)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TwoPhaseStaggeredCard(
                                cardKey = "card_crowd_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Text(text = "🔮", fontSize = 13.sp)
                                            Text(
                                                text = if (displayedForecastIndex == 0) TranslationProvider.translate("STATS_PREDICTED_VS_REAL", currentLang) else TranslationProvider.translate("STATS_PREDICTED_CROWD", currentLang),
                                                color = Color.White.copy(alpha = 0.8f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                            modifier = Modifier.padding(start = 8.dp)
                                        ) {
                                            Text(
                                                text = if (isClosedDay) closedText else (if (displayedForecastIndex == 0) String.format(TranslationProvider.translate("STATS_PREDICTED_PREFIX", currentLang), predCrowdStr) else predCrowdStr),
                                                color = if (isClosedDay) closedColor else getCrowdColor(activePred.crowdLevel),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                textAlign = TextAlign.End
                                            )
                                            if (displayedForecastIndex == 0) {
                                                Text(
                                                    text = String.format(TranslationProvider.translate("STATS_LIVE_PREFIX", currentLang), liveCrowdStr),
                                                    color = liveCrowdColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val rawOperatingHours = rawTodayPredMap?.get("operatingHours") as? String
                            val operatingDurationStr = remember(rawOperatingHours, activePred, fetchedSchedule) {
                                val h = if (displayedForecastIndex == 0 && !rawOperatingHours.isNullOrEmpty()) rawOperatingHours else activePred.operatingHours
                                h.takeIf { it.isNotEmpty() } ?: calculateOperatingHoursDuration(fetchedSchedule)
                            }
                            TwoPhaseStaggeredCard(
                                cardKey = "card_hours_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    StatDetailRow(
                                        emoji = "🕒",
                                        label = TranslationProvider.translate("STATS_OPERATING_HOURS_LABEL", currentLang),
                                        value = if (isClosedDay) closedText else (operatingDurationStr ?: closedText),
                                        valueColor = if (isClosedDay) closedColor else Color.White
                                    )
                                }
                            }

                            TwoPhaseStaggeredCard(
                                cardKey = "card_avg_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    StatDetailRow(
                                        emoji = "⏱️",
                                        label = TranslationProvider.translate("STATS_PREDICTED_WAIT", currentLang),
                                        value = if (isClosedDay) closedText else "${activePred.avgWaitTime} min",
                                        valueColor = if (isClosedDay) closedColor else Color.White
                                    )
                                }
                            }

                            val closedText = TranslationProvider.translate("CERRADO_LOWER", currentLang)
                            val closedColor = Color(0xFFFF5252)
                            val noDataText = TranslationProvider.translate("NO_DATA_SHORT", currentLang)
                            val noDataColor = Color.White.copy(alpha = 0.5f)

                            val tzOffset = remember(park, activePred.date) { getParkTimeZoneOffsetHours(park.timeZone, activePred.date) }

                            val rawMinWaitStr = if (displayedForecastIndex == 0) (rawTodayPredMap?.get("minWaitPredictedTime") as? String ?: activePred.minWaitPredictedTime) else activePred.minWaitPredictedTime
                            val minWaitStr = remember(rawMinWaitStr, tzOffset) { formatLocalTimeString(rawMinWaitStr, tzOffset) }

                            TwoPhaseStaggeredCard(
                                cardKey = "card_min_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    StatDetailRow(
                                        emoji = "📉",
                                        label = TranslationProvider.translate("STATS_MIN_PREDICTED_WAIT_LABEL", currentLang),
                                        value = if (isClosedDay) closedText else minWaitStr.ifEmpty { noDataText },
                                        valueColor = if (isClosedDay) closedColor else (if (minWaitStr.isNotEmpty()) Color(0xFFAED581) else noDataColor)
                                    )
                                }
                            }

                            val rawMaxWaitStr = if (displayedForecastIndex == 0) (rawTodayPredMap?.get("maxWaitPredictedTime") as? String ?: activePred.maxWaitPredictedTime) else activePred.maxWaitPredictedTime
                            val maxWaitStr = remember(rawMaxWaitStr, tzOffset) { formatLocalTimeString(rawMaxWaitStr, tzOffset) }

                            TwoPhaseStaggeredCard(
                                cardKey = "card_max_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    StatDetailRow(
                                        emoji = "📈",
                                        label = TranslationProvider.translate("STATS_MAX_PREDICTED_WAIT_LABEL", currentLang),
                                        value = if (isClosedDay) closedText else maxWaitStr.ifEmpty { noDataText },
                                        valueColor = if (isClosedDay) closedColor else (if (maxWaitStr.isNotEmpty()) Color(0xFFFF8A80) else noDataColor)
                                    )
                                }
                            }

                            val activeDateForWeekly = activePred.date.takeIf { it.isNotEmpty() } ?: todayIsoStr

                            val bestWeekDayStr = remember(rawForecastMap, statsData.parkForecast, activeDateForWeekly, currentLang) {
                                try {
                                    @Suppress("UNCHECKED_CAST")
                                    val rawPreds = rawForecastMap?.get("predictions") as? List<Map<String, Any>>
                                    val typedPreds = statsData.parkForecast?.predictions

                                    val openNext7 = if (!typedPreds.isNullOrEmpty()) {
                                        typedPreds.asSequence()
                                            .filter { it.date >= activeDateForWeekly }
                                            .sortedBy { it.date }
                                            .take(7)
                                            .filter { p ->
                                                val status = p.status.uppercase()
                                                val crowd = p.crowdLevel.uppercase()
                                                val hours = p.operatingHours
                                                status != "CLOSED" && crowd != "CLOSED" && (hours.isNotEmpty() || status == "OPERATING")
                                            }
                                            .map { mapOf("date" to it.date, "avgWaitTime" to it.avgWaitTime) }
                                            .toList()
                                    } else rawPreds?.asSequence()
                                        ?.filter { (it["date"] as? String ?: "") >= activeDateForWeekly }
                                        ?.sortedBy { it["date"] as? String }
                                        ?.take(7)
                                        ?.filter { p ->
                                            val status = (p["status"] as? String)?.uppercase() ?: ""
                                            val crowd = (p["crowdLevel"] as? String)?.uppercase() ?: ""
                                            val hours = (p["operatingHours"] as? String) ?: ""
                                            status != "CLOSED" && crowd != "CLOSED" && (hours.isNotEmpty() || status == "OPERATING")
                                        }
                                        ?.toList()

                                    val bestDay = openNext7?.minByOrNull { (it["avgWaitTime"] as? Number)?.toInt() ?: 999 }
                                    val bestDateStr = bestDay?.get("date") as? String
                                    if (!bestDateStr.isNullOrEmpty()) {
                                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                        val date = sdf.parse(bestDateStr)
                                        val dayNameFormat = SimpleDateFormat("EEEE d", Locale.forLanguageTag(currentLang.code))
                                        val formatted = date?.let { dayNameFormat.format(it) }?.replaceFirstChar { it.uppercase() }
                                        val avgWait = (bestDay["avgWaitTime"] as? Number)?.toInt() ?: 0
                                        if (formatted != null) {
                                            if (avgWait > 0) "$formatted (~$avgWait min)" else formatted
                                        } else null
                                    } else null
                                } catch (_: Exception) { null }
                            }
                            if (bestWeekDayStr != null) {
                                TwoPhaseStaggeredCard(
                                    cardKey = "card_bestweek_${displayedForecastIndex}",
                                    isExiting = isExitingPhase,
                                    direction = slideNavDirection
                                ) {
                                    StatDetailCard {
                                        StatDetailRow(
                                            emoji = "💡",
                                            label = TranslationProvider.translate("STATS_BEST_WEEK_DAY_LABEL", currentLang),
                                            value = bestWeekDayStr,
                                            valueColor = Color(0xFFFFD54F)
                                        )
                                    }
                                }
                            }

                            val bestTypicalDayStr = remember(rawForecastMap, statsData.parkForecast, currentLang) {
                                try {
                                    val byWeekTyped = statsData.parkForecast?.byDayOfWeek
                                    @Suppress("UNCHECKED_CAST")
                                    val byWeekRaw = rawForecastMap?.get("byDayOfWeek") as? List<Map<String, Any>>
                                    
                                    val bestDayTyped = if (!byWeekTyped.isNullOrEmpty()) {
                                        byWeekTyped.minByOrNull { it.avgCrowdScore }
                                    } else null

                                    val bestDayRaw = if (bestDayTyped == null && byWeekRaw != null) {
                                        byWeekRaw.minByOrNull { (it["avgCrowdScore"] as? Number)?.toDouble() ?: 99.0 }
                                    } else null

                                    val dayIdx = bestDayTyped?.dayOfWeek ?: (bestDayRaw?.get("dayOfWeek") as? Number)?.toInt()
                                    val avgWait = bestDayTyped?.avgWaitTime ?: (bestDayRaw?.get("avgWaitTime") as? Number)?.toInt() ?: 0

                                    if (dayIdx != null && dayIdx in 0..6) {
                                        val cal = Calendar.getInstance()
                                        cal.set(Calendar.DAY_OF_WEEK, if (dayIdx == 0) Calendar.SUNDAY else dayIdx + 1)
                                        val dayNameFormat = SimpleDateFormat("EEEE", Locale.forLanguageTag(currentLang.code))
                                        val dayName = dayNameFormat.format(cal.time).replaceFirstChar { it.uppercase() }
                                        if (avgWait > 0) "$dayName (~$avgWait min)" else dayName
                                    } else null
                                } catch (_: Exception) { null }
                            }
                            if (bestTypicalDayStr != null) {
                                TwoPhaseStaggeredCard(
                                    cardKey = "card_besttypical_${displayedForecastIndex}",
                                    isExiting = isExitingPhase,
                                    direction = slideNavDirection
                                ) {
                                    StatDetailCard {
                                        StatDetailRow(
                                            emoji = "💡",
                                            label = TranslationProvider.translate("STATS_BEST_TYPICAL_DAY_LABEL", currentLang),
                                            value = bestTypicalDayStr,
                                            valueColor = Color(0xFFFFE082)
                                        )
                                    }
                                }
                            }

                            TwoPhaseStaggeredCard(
                                cardKey = "card_rec_${displayedForecastIndex}",
                                isExiting = isExitingPhase,
                                direction = slideNavDirection
                            ) {
                                StatDetailCard {
                                    StatDetailRow(
                                        emoji = "💡",
                                        label = TranslationProvider.translate("STATS_RECOMMENDATION", currentLang),
                                        value = if (isClosedDay) closedText else TranslationProvider.translateRecommendation(activePred.recommendation, currentLang),
                                        valueColor = if (isClosedDay) closedColor else Color(0xFFFFE082)
                                    )
                                }
                            }

                            if (!isClosedDay && activePred.confidencePercentage > 0) {
                                TwoPhaseStaggeredCard(
                                    cardKey = "card_conf_${displayedForecastIndex}",
                                    isExiting = isExitingPhase,
                                    direction = slideNavDirection
                                ) {
                                    StatDetailCard {
                                        StatDetailRow(
                                            emoji = "🎯",
                                            label = TranslationProvider.translate("STATS_CONFIDENCE", currentLang),
                                            value = "${activePred.confidencePercentage.toInt()}%",
                                            valueColor = Color(0xFF81C784)
                                        )
                                    }
                                }
                            }

                            val headlinerRides = remember(activePred, rawTodayPredMap, displayedForecastIndex) {
                                val typedRides = activePred.headlinerForecast?.rides
                                if (!typedRides.isNullOrEmpty()) {
                                    typedRides
                                } else {
                                    try {
                                        @Suppress("UNCHECKED_CAST")
                                        val rawHeadliner = (if (displayedForecastIndex == 0) rawTodayPredMap?.get("headlinerForecast") else null) as? Map<String, Any>
                                        @Suppress("UNCHECKED_CAST")
                                        val ridesList = rawHeadliner?.get("rides") as? List<Map<String, Any>>
                                        ridesList?.map {
                                            HeadlinerRide(
                                                name = it["name"] as? String ?: "",
                                                waitTime = (it["waitTime"] as? Number)?.toInt() ?: 0
                                            )
                                        }?.filter { it.name.isNotEmpty() }
                                    } catch (_: Exception) { null }
                                }
                            }

                            val headlinerAvgWait = activePred.headlinerForecast?.avgWait ?: 0

                            if (!isClosedDay && !headlinerRides.isNullOrEmpty()) {
                                TwoPhaseStaggeredCard(
                                    cardKey = "card_headliners_${displayedForecastIndex}",
                                    isExiting = isExitingPhase,
                                    direction = slideNavDirection
                                ) {
                                    HeadlinerForecastCard(
                                        rides = headlinerRides,
                                        avgWait = headlinerAvgWait,
                                        currentLang = currentLang
                                    )
                                }
                            }

                            if (!isClosedDay && activePred.hourly.isNotEmpty()) {
                                TwoPhaseStaggeredCard(
                                    cardKey = "card_hourly_chart_${displayedForecastIndex}",
                                    isExiting = isExitingPhase,
                                    direction = slideNavDirection
                                ) {
                                    HourlyForecastChartCard(
                                        hourlyList = activePred.hourly,
                                        isToday = displayedForecastIndex == 0,
                                        park = park,
                                        activeDateStr = activePred.date,
                                        currentLang = currentLang
                                    )
                                }
                            }

                            val lastUpdatedTimeStr = remember(rawForecastMap, park) {
                                try {
                                    val genAt = rawForecastMap?.get("generatedAt") as? String
                                    if (!genAt.isNullOrEmpty()) {
                                        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                                        sdf.timeZone = TimeZone.getTimeZone("UTC")
                                        val date = sdf.parse(genAt)
                                        val timeFormat = SimpleDateFormat("HH:mm'h'", Locale.getDefault())
                                        timeFormat.timeZone = TimeZone.getTimeZone(park.timeZone)
                                        date?.let { timeFormat.format(it) }
                                    } else null
                                } catch (_: Exception) { null }
                            }
                            if (lastUpdatedTimeStr != null) {
                                Text(
                                    text = "${TranslationProvider.translate("STATS_LAST_UPDATED_LABEL", currentLang)}: $lastUpdatedTimeStr",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, end = 2.dp)
                                )
                            }
                        }
                    } else {
                        val hasAnyPredictions = remember(statsData.parkForecast, rawForecastMap) {
                            !statsData.parkForecast?.predictions.isNullOrEmpty() ||
                            @Suppress("UNCHECKED_CAST")
                            !((rawForecastMap?.get("predictions") as? List<Map<String, Any>>).isNullOrEmpty())
                        }

                        val noPredictionMsgKey = if (hasAnyPredictions) "STATS_NO_PREDICTION_TODAY" else "SIN_PREVISION_AFLUENCIA"

                        Text(
                            text = TranslationProvider.translate(noPredictionMsgKey, currentLang),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }

                    // Tendencia Semanal para los próximos días
                    statsData.parkForecast?.predictions?.let { preds ->
                        WeeklyTrendSection(
                            predictions = preds,
                            rawForecastMap = rawForecastMap,
                            currentLang = currentLang
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    // Degradado sutil en el borde superior del área scrollable para suavizar el paso bajo la cabecera fija
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(10.dp)
                            .graphicsLayer { alpha = collapseState.collapseFraction }
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF131524), Color.Transparent)
                                )
                            )
                    )
                }
            }

            // Botón de cierre (X) flotante dorado idéntico al resto de tarjetas de la app
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF131524), CircleShape)
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable {
                        scope.launch {
                            sheetState.hide()
                            onDismissRequest()
                        }
                    },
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

@Composable
private fun ParkStatsStickyHeader(
    park: ThemePark,
    metadata: ParkMetadata,
    collapseState: SheetHeaderCollapseState,
    modifier: Modifier = Modifier
) {
    val bannerRes = park.getStatsBannerRes()
    val isCustomHeroImage = bannerRes != park.logoRes
    val sheetBg = Color(0xFF131524)

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
        content = {
            // Slot 0: Imagen de cabecera FIJA hasta arriba del todo (no hace scroll; los elementos suben por encima)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(sheetBg)
            ) {
                if (isCustomHeroImage) {
                    Image(
                        painter = painterResource(id = bannerRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = bannerRes),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 22.dp, bottom = 58.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            // Slot 1: Overlays adaptados a la altura visible (scrim superior + degradado inferior + handle + divisor)
            Box(modifier = Modifier.fillMaxSize()) {
                // Scrim superior fijo para garantizar contraste del borde superior y del botón cerrar (X)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
                // Scrim inferior que sube con logo/nombre sobre la foto fija fundiéndose con el fondo oscuro
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.38f to sheetBg.copy(alpha = 0.30f),
                                    0.76f to sheetBg.copy(alpha = 0.88f),
                                    1.0f to sheetBg
                                )
                            )
                        )
                )
                // Ligero oscurecimiento progresivo al fijarse para mantener máxima legibilidad
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = collapseState.collapseFraction * 0.22f }
                        .background(sheetBg)
                )
                // Drag handle centrado sobre la imagen que se desvanece suavemente al empezar a hacer scroll
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .graphicsLayer {
                            alpha = (1f - collapseState.collapseFraction * 1.8f).coerceIn(0f, 1f)
                        }
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isCustomHeroImage) 0.55f else 0.25f))
                )
                // Línea divisoria muy sutil al quedar fijada la cabecera
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer { alpha = collapseState.collapseFraction }
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }

            // Slot 2: Logo circular + Nombre del Parque + Valoración Google (sube sobre la foto fija y se frena bajo la X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = park.logoRes),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = park.displayName,
                        color = Color.White,
                        fontFamily = Outfit,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    metadata.googleRating?.let { rating ->
                        val context = LocalContext.current
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    try {
                                        val query = Uri.encode("${park.displayName} ${metadata.city}")
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            "https://www.google.com/maps/search/?api=1&query=$query".toUri()
                                        )
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.iconoestrella),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                            metadata.userRatingsTotal?.let { count ->
                                val formattedCount = if (count >= 1000) "${count / 1000}k" else count.toString()
                                Text(
                                    text = "($formattedCount)",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val foregroundPlaceable = measurables[2].measure(
            constraints.copy(minWidth = width, maxWidth = width, minHeight = 0)
        )
        val fgHeight = foregroundPlaceable.height

        val topCollapsedPx = 24.dp.roundToPx()
        val baseExpandedPx = 206.dp.roundToPx()

        val collapsedHeightPx = fgHeight + topCollapsedPx
        val expandedHeightPx = maxOf(baseExpandedPx, collapsedHeightPx)
        val maxCollapsePx = (expandedHeightPx - collapsedHeightPx).coerceAtLeast(0)

        val collapsePx = collapseState.resolvedCollapsePx(maxCollapsePx.toFloat())
        val currentHeightPx = (expandedHeightPx - collapsePx.roundToInt())
            .coerceIn(collapsedHeightPx, expandedHeightPx)

        val backgroundPlaceable = measurables[0].measure(
            Constraints.fixed(width, expandedHeightPx)
        )
        val pinnedOverlayPlaceable = measurables[1].measure(
            Constraints.fixed(width, currentHeightPx)
        )

        layout(width, currentHeightPx) {
            backgroundPlaceable.placeRelative(0, 0)
            pinnedOverlayPlaceable.placeRelative(0, 0)
            foregroundPlaceable.placeRelative(0, currentHeightPx - fgHeight)
        }
    }
}

@Composable
private fun OptInZoneChipsRow(zonesList: List<String>, currentLang: AppLanguage) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        QueueHubSectionHeaderDivider(
            title = TranslationProvider.translate("STATS_THEMED_ZONES_HEADER", currentLang).uppercase()
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            zonesList.forEach { zone ->
                Surface(
                    color = Color(0xFF1E2135),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Text(
                        text = zone,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun buildIntradayStatsFromFirestore(
    samples: List<Map<String, Any>>,
    currentStats: ParkStatisticsData
): IntradayStats {
    val localTimeSdf = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getDefault()
    }
    val utcIsoSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    val points = samples.mapNotNull { sample ->
        val rawTime = sample["time"] as? String ?: return@mapNotNull null
        val timestampIso = sample["timestamp"] as? String

        val displayTime = if (!timestampIso.isNullOrEmpty()) {
            try {
                val cleanIso = if (timestampIso.endsWith("Z")) timestampIso.substring(0, timestampIso.length - 1) else timestampIso
                val date = utcIsoSdf.parse(cleanIso)
                if (date != null) localTimeSdf.format(date) else rawTime
            } catch (_: Exception) {
                rawTime
            }
        } else {
            rawTime
        }

        val avg = (sample["avgWait"] as? Number)?.toInt() ?: 0
        val median = (sample["medianWait"] as? Number)?.toInt() ?: avg
        val coastersAvg = (sample["coastersAvg"] as? Number)?.toInt() ?: currentStats.coastersAvgWait
        val familyAvg = (sample["familyAvg"] as? Number)?.toInt() ?: currentStats.familyAvgWait
        val waterAvg = (sample["waterAvg"] as? Number)?.toInt() ?: currentStats.waterAvgWait

        IntradayPoint(
            timeLabel = displayTime,
            avg = avg,
            median = median,
            coastersAvg = coastersAvg,
            familyAvg = familyAvg,
            waterAvg = waterAvg
        )
    }

    if (points.isEmpty()) {
        return IntradayStats(
            minAvg = currentStats.averageWaitTime,
            dailyAvg = currentStats.averageWaitTime,
            maxAvg = currentStats.averageWaitTime,
            minMedian = currentStats.medianWaitTime,
            dailyMedian = currentStats.medianWaitTime,
            maxMedian = currentStats.medianWaitTime,
            minCoasters = currentStats.coastersAvgWait,
            dailyCoasters = currentStats.coastersAvgWait,
            maxCoasters = currentStats.coastersAvgWait,
            minFamily = currentStats.familyAvgWait,
            dailyFamily = currentStats.familyAvgWait,
            maxFamily = currentStats.familyAvgWait,
            minWater = currentStats.waterAvgWait,
            dailyWater = currentStats.waterAvgWait,
            maxWater = currentStats.waterAvgWait,
            points = emptyList()
        )
    }

    val minWaitFromSamples = samples.mapNotNull { (it["minWait"] as? Number)?.toInt() }.filter { it >= 0 }.minOrNull()
    val maxWaitFromSamples = samples.mapNotNull { (it["maxWait"] as? Number)?.toInt() }.filter { it >= 0 }.maxOrNull()

    val avgList = points.map { it.avg }.filter { it > 0 }
    val minAvg = minWaitFromSamples ?: (if (avgList.isNotEmpty()) avgList.minOrNull() ?: currentStats.averageWaitTime else currentStats.averageWaitTime)
    val maxAvg = maxWaitFromSamples ?: (if (avgList.isNotEmpty()) avgList.maxOrNull() ?: currentStats.averageWaitTime else currentStats.averageWaitTime)
    val dailyAvg = if (avgList.isNotEmpty()) avgList.average().toInt() else currentStats.averageWaitTime

    val medianList = points.map { it.median }.filter { it > 0 }
    val minMedian = if (medianList.isNotEmpty()) medianList.minOrNull() ?: currentStats.medianWaitTime else currentStats.medianWaitTime
    val maxMedian = if (medianList.isNotEmpty()) medianList.maxOrNull() ?: currentStats.medianWaitTime else currentStats.medianWaitTime
    val dailyMedian = if (medianList.isNotEmpty()) medianList.average().toInt() else currentStats.medianWaitTime

    val coastersList = points.mapNotNull { it.coastersAvg }.filter { it > 0 }
    val minCoasters = if (coastersList.isNotEmpty()) coastersList.minOrNull() else currentStats.coastersAvgWait
    val maxCoasters = if (coastersList.isNotEmpty()) coastersList.maxOrNull() else currentStats.coastersAvgWait
    val dailyCoasters = if (coastersList.isNotEmpty()) coastersList.average().toInt() else currentStats.coastersAvgWait

    val familyList = points.mapNotNull { it.familyAvg }.filter { it > 0 }
    val minFamily = if (familyList.isNotEmpty()) familyList.minOrNull() else currentStats.familyAvgWait
    val maxFamily = if (familyList.isNotEmpty()) familyList.maxOrNull() else currentStats.familyAvgWait
    val dailyFamily = if (familyList.isNotEmpty()) familyList.average().toInt() else currentStats.familyAvgWait

    val waterList = points.mapNotNull { it.waterAvg }.filter { it > 0 }
    val minWater = if (waterList.isNotEmpty()) waterList.minOrNull() else currentStats.waterAvgWait
    val maxWater = if (waterList.isNotEmpty()) waterList.maxOrNull() else currentStats.waterAvgWait
    val dailyWater = if (waterList.isNotEmpty()) waterList.average().toInt() else currentStats.waterAvgWait

    return IntradayStats(
        minAvg = minAvg,
        dailyAvg = dailyAvg,
        maxAvg = maxAvg,
        minMedian = minMedian,
        dailyMedian = dailyMedian,
        maxMedian = maxMedian,
        minCoasters = minCoasters,
        dailyCoasters = dailyCoasters,
        maxCoasters = maxCoasters,
        minFamily = minFamily,
        dailyFamily = dailyFamily,
        maxFamily = maxFamily,
        minWater = minWater,
        dailyWater = dailyWater,
        maxWater = maxWater,
        points = points
    )
}

object IntradayStatsTracker {
    fun updateAndGet(
        context: Context,
        park: ThemePark,
        currentAvg: Int,
        currentMedian: Int,
        coastersAvg: Int?,
        familyAvg: Int?,
        waterAvg: Int?,
        isParkClosed: Boolean = false
    ): IntradayStats {
        val prefs = context.getSharedPreferences("queuehub_intraday_stats", Context.MODE_PRIVATE)

        val parkTimeZone = try {
            TimeZone.getTimeZone(park.timeZone)
        } catch (_: Exception) {
            TimeZone.getTimeZone("Europe/Madrid")
        }

        val parkCalendar = Calendar.getInstance(parkTimeZone)
        if (parkCalendar.get(Calendar.HOUR_OF_DAY) < 1) {
            parkCalendar.add(Calendar.DAY_OF_MONTH, -1)
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = parkTimeZone
        val operatingDateStr = sdf.format(parkCalendar.time)

        val parkId = park.id
        val dateKey = "date_$parkId"
        val savedDate = prefs.getString(dateKey, null)

        val kMinAvg = "min_avg_$parkId"
        val kMaxAvg = "max_avg_$parkId"
        val kSumAvg = "sum_avg_$parkId"
        val kCntAvg = "cnt_avg_$parkId"

        val kMinMed = "min_med_$parkId"
        val kMaxMed = "max_med_$parkId"
        val kSumMed = "sum_med_$parkId"
        val kCntMed = "cnt_med_$parkId"

        val kMinCoast = "min_coast_$parkId"
        val kMaxCoast = "max_coast_$parkId"
        val kSumCoast = "sum_coast_$parkId"
        val kCntCoast = "cnt_coast_$parkId"

        val kMinFam = "min_fam_$parkId"
        val kMaxFam = "max_fam_$parkId"
        val kSumFam = "sum_fam_$parkId"
        val kCntFam = "cnt_fam_$parkId"

        val kMinWat = "min_wat_$parkId"
        val kMaxWat = "max_wat_$parkId"
        val kSumWat = "sum_wat_$parkId"
        val kCntWat = "cnt_wat_$parkId"

        var minAvg = prefs.getInt(kMinAvg, currentAvg)
        var maxAvg = prefs.getInt(kMaxAvg, currentAvg)
        var sumAvg = prefs.getInt(kSumAvg, currentAvg)
        var cntAvg = prefs.getInt(kCntAvg, if (currentAvg > 0) 1 else 0)

        var minMed = prefs.getInt(kMinMed, currentMedian)
        var maxMed = prefs.getInt(kMaxMed, currentMedian)
        var sumMed = prefs.getInt(kSumMed, currentMedian)
        var cntMed = prefs.getInt(kCntMed, if (currentMedian > 0) 1 else 0)

        var minCoast = prefs.getInt(kMinCoast, coastersAvg ?: -1)
        var maxCoast = prefs.getInt(kMaxCoast, coastersAvg ?: -1)
        var sumCoast = prefs.getInt(kSumCoast, coastersAvg ?: 0)
        var cntCoast = prefs.getInt(kCntCoast, if ((coastersAvg ?: 0) > 0) 1 else 0)

        var minFam = prefs.getInt(kMinFam, familyAvg ?: -1)
        var maxFam = prefs.getInt(kMaxFam, familyAvg ?: -1)
        var sumFam = prefs.getInt(kSumFam, familyAvg ?: 0)
        var cntFam = prefs.getInt(kCntFam, if ((familyAvg ?: 0) > 0) 1 else 0)

        var minWat = prefs.getInt(kMinWat, waterAvg ?: -1)
        var maxWat = prefs.getInt(kMaxWat, waterAvg ?: -1)
        var sumWat = prefs.getInt(kSumWat, waterAvg ?: 0)
        var cntWat = prefs.getInt(kCntWat, if ((waterAvg ?: 0) > 0) 1 else 0)

        if (savedDate != operatingDateStr) {
            minAvg = currentAvg; maxAvg = currentAvg; sumAvg = currentAvg; cntAvg = if (currentAvg > 0) 1 else 0
            minMed = currentMedian; maxMed = currentMedian; sumMed = currentMedian; cntMed = if (currentMedian > 0) 1 else 0
            minCoast = coastersAvg ?: -1; maxCoast = coastersAvg ?: -1; sumCoast = coastersAvg ?: 0; cntCoast = if ((coastersAvg ?: 0) > 0) 1 else 0
            minFam = familyAvg ?: -1; maxFam = familyAvg ?: -1; sumFam = familyAvg ?: 0; cntFam = if ((familyAvg ?: 0) > 0) 1 else 0
            minWat = waterAvg ?: -1; maxWat = waterAvg ?: -1; sumWat = waterAvg ?: 0; cntWat = if ((waterAvg ?: 0) > 0) 1 else 0

            prefs.edit {
                putString(dateKey, operatingDateStr)
                putInt(kMinAvg, minAvg); putInt(kMaxAvg, maxAvg); putInt(kSumAvg, sumAvg); putInt(kCntAvg, cntAvg)
                putInt(kMinMed, minMed); putInt(kMaxMed, maxMed); putInt(kSumMed, sumMed); putInt(kCntMed, cntMed)
                putInt(kMinCoast, minCoast); putInt(kMaxCoast, maxCoast); putInt(kSumCoast, sumCoast); putInt(kCntCoast, cntCoast)
                putInt(kMinFam, minFam); putInt(kMaxFam, maxFam); putInt(kSumFam, sumFam); putInt(kCntFam, cntFam)
                putInt(kMinWat, minWat); putInt(kMaxWat, maxWat); putInt(kSumWat, sumWat); putInt(kCntWat, cntWat)
            }
        } else {
            if (currentAvg > 0) {
                minAvg = if (minAvg <= 0) currentAvg else minOf(minAvg, currentAvg)
                maxAvg = maxOf(maxAvg, currentAvg)
                sumAvg += currentAvg
                cntAvg += 1
            }
            if (currentMedian > 0) {
                minMed = if (minMed <= 0) currentMedian else minOf(minMed, currentMedian)
                maxMed = maxOf(maxMed, currentMedian)
                sumMed += currentMedian
                cntMed += 1
            }
            coastersAvg?.let { c ->
                if (c > 0) {
                    minCoast = if (minCoast <= 0) c else minOf(minCoast, c)
                    maxCoast = maxOf(maxCoast, c)
                    sumCoast += c
                    cntCoast += 1
                }
            }
            familyAvg?.let { f ->
                if (f > 0) {
                    minFam = if (minFam <= 0) f else minOf(minFam, f)
                    maxFam = maxOf(maxFam, f)
                    sumFam += f
                    cntFam += 1
                }
            }
            waterAvg?.let { w ->
                if (w > 0) {
                    minWat = if (minWat <= 0) w else minOf(minWat, w)
                    maxWat = maxOf(maxWat, w)
                    sumWat += w
                    cntWat += 1
                }
            }

            prefs.edit {
                putInt(kMinAvg, minAvg); putInt(kMaxAvg, maxAvg); putInt(kSumAvg, sumAvg); putInt(kCntAvg, cntAvg)
                putInt(kMinMed, minMed); putInt(kMaxMed, maxMed); putInt(kSumMed, sumMed); putInt(kCntMed, cntMed)
                putInt(kMinCoast, minCoast); putInt(kMaxCoast, maxCoast); putInt(kSumCoast, sumCoast); putInt(kCntCoast, cntCoast)
                putInt(kMinFam, minFam); putInt(kMaxFam, maxFam); putInt(kSumFam, sumFam); putInt(kCntFam, cntFam)
                putInt(kMinWat, minWat); putInt(kMaxWat, maxWat); putInt(kSumWat, sumWat); putInt(kCntWat, cntWat)
            }
        }

        val kPoints = "points_raw_$parkId"
        val timeSdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = parkTimeZone }
        val currentTimeLabel = timeSdf.format(parkCalendar.time)

        val rawPointsStr = if (savedDate == operatingDateStr) prefs.getString(kPoints, "") ?: "" else ""
        val pointsList = mutableListOf<IntradayPoint>()

        if (rawPointsStr.isNotEmpty()) {
            try {
                rawPointsStr.split("|").forEach { ptStr ->
                    val parts = ptStr.split(",")
                    if (parts.size >= 6) {
                        pointsList.add(
                            IntradayPoint(
                                timeLabel = parts[0],
                                avg = parts[1].toIntOrNull() ?: 0,
                                median = parts[2].toIntOrNull() ?: 0,
                                coastersAvg = parts[3].toIntOrNull()?.takeIf { it >= 0 },
                                familyAvg = parts[4].toIntOrNull()?.takeIf { it >= 0 },
                                waterAvg = parts[5].toIntOrNull()?.takeIf { it >= 0 }
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }

        val isClosedState = isParkClosed || (currentAvg == 0 && currentMedian == 0 && coastersAvg == null && familyAvg == null && waterAvg == null)

        val shouldAddPoint = (pointsList.isEmpty() || pointsList.last().timeLabel != currentTimeLabel) && (!isClosedState || pointsList.isEmpty())
        if (shouldAddPoint) {
            val newPt = IntradayPoint(
                timeLabel = currentTimeLabel,
                avg = currentAvg,
                median = currentMedian,
                coastersAvg = coastersAvg,
                familyAvg = familyAvg,
                waterAvg = waterAvg
            )
            pointsList.add(newPt)
            if (pointsList.size > 48) {
                pointsList.removeAt(0)
            }

            val newRawStr = pointsList.joinToString("|") { pt ->
                "${pt.timeLabel},${pt.avg},${pt.median},${pt.coastersAvg ?: -1},${pt.familyAvg ?: -1},${pt.waterAvg ?: -1}"
            }
            prefs.edit { putString(kPoints, newRawStr) }
        }

        return IntradayStats(
            minAvg = minAvg,
            dailyAvg = if (cntAvg > 0) sumAvg / cntAvg else currentAvg,
            maxAvg = maxAvg,
            minMedian = minMed,
            dailyMedian = if (cntMed > 0) sumMed / cntMed else currentMedian,
            maxMedian = maxMed,
            minCoasters = if (minCoast > 0) minCoast else null,
            dailyCoasters = if (cntCoast > 0) sumCoast / cntCoast else coastersAvg,
            maxCoasters = if (maxCoast > 0) maxCoast else null,
            minFamily = if (minFam > 0) minFam else null,
            dailyFamily = if (cntFam > 0) sumFam / cntFam else familyAvg,
            maxFamily = if (maxFam > 0) maxFam else null,
            minWater = if (minWat > 0) minWat else null,
            dailyWater = if (cntWat > 0) sumWat / cntWat else waterAvg,
            maxWater = if (maxWat > 0) maxWat else null,
            points = pointsList
        )
    }
}

data class IntradayPoint(
    val timeLabel: String,
    val avg: Int,
    val median: Int,
    val coastersAvg: Int?,
    val familyAvg: Int?,
    val waterAvg: Int?
)

data class IntradayStats(
    val minAvg: Int,
    val dailyAvg: Int,
    val maxAvg: Int,
    val minMedian: Int,
    val dailyMedian: Int,
    val maxMedian: Int,
    val minCoasters: Int?,
    val dailyCoasters: Int?,
    val maxCoasters: Int?,
    val minFamily: Int?,
    val dailyFamily: Int?,
    val maxFamily: Int?,
    val minWater: Int?,
    val dailyWater: Int?,
    val maxWater: Int?,
    val points: List<IntradayPoint> = emptyList()
)

data class ChartPageData(
    val title: String,
    val unitLabel: String = "min",
    val accentColor: Color = Color(0xFFFFD54F),
    val points: List<Pair<String, Int>>
)

@Composable
fun IntradayLineChartCard(
    pages: List<ChartPageData>,
    modifier: Modifier = Modifier,
    initialPageIndex: Int = 0,
    currentLang: AppLanguage = AppLanguage.ES
) {
    if (pages.isEmpty()) return

    var currentPage by remember(pages) { mutableIntStateOf(initialPageIndex.coerceIn(0, pages.size - 1)) }
    val pageData = pages[currentPage]

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Fila 1: Flecha Izquierda | Cajón de la Gráfica (Animado en Slide) | Flecha Derecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = { if (currentPage > 0) currentPage-- },
                enabled = currentPage > 0,
                modifier = Modifier.size(32.dp).semantics { role = Role.Button }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Página anterior",
                    tint = if (currentPage > 0) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.size(26.dp)
                )
            }

            var offsetX by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(pages.size) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (offsetX < -40f && currentPage < pages.size - 1) {
                                    currentPage++
                                } else if (offsetX > 40f && currentPage > 0) {
                                    currentPage--
                                }
                                offsetX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                offsetX += dragAmount
                            }
                        )
                    }
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                                initialOffsetX = { width -> width }
                            ) + fadeIn(tween(350))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                                targetOffsetX = { width -> -width }
                            ) + fadeOut(tween(350)))
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                                initialOffsetX = { width -> -width }
                            ) + fadeIn(tween(350))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                                targetOffsetX = { width -> width }
                            ) + fadeOut(tween(350)))
                        }.using(SizeTransform(clip = false))
                    },
                    label = "chartPageTransition"
                ) { targetPage ->
                    val targetPageData = pages[targetPage]

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF1E2135),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        LineChartCanvas(
                            points = targetPageData.points,
                            accentColor = targetPageData.accentColor,
                            unitLabel = targetPageData.unitLabel,
                            currentLang = currentLang
                        )
                    }
                }
            }

            IconButton(
                onClick = { if (currentPage < pages.size - 1) currentPage++ },
                enabled = currentPage < pages.size - 1,
                modifier = Modifier.size(32.dp).semantics { role = Role.Button }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Página siguiente",
                    tint = if (currentPage < pages.size - 1) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Título e indicador centrados DEBAJO del cajón de la gráfica
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = String.format(TranslationProvider.translate("STATS_EVOLUTION_TODAY", currentLang), pageData.title),
                color = Color.White.copy(alpha = 0.9f),
                fontFamily = Outfit,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "(${currentPage + 1}/${pages.size})",
                color = Color(0xFFFFD54F).copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LineChartCanvas(
    points: List<Pair<String, Int>>,
    accentColor: Color,
    unitLabel: String,
    currentLang: AppLanguage = AppLanguage.ES
) {
    if (points.size < 2) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = TranslationProvider.translate("STATS_COLLECTING_TREND", currentLang),
                    fontFamily = Outfit,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                if (points.isNotEmpty()) {
                    Text(
                        text = String.format(
                            TranslationProvider.translate("STATS_LAST_RECORD", currentLang),
                            points.last().second,
                            unitLabel,
                            points.last().first
                        ),
                        fontFamily = Outfit,
                        color = accentColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    val peakVal = remember(points) { points.maxOfOrNull { it.second } ?: 0 }
    val maxY = remember(peakVal) { (ceil(maxOf(peakVal, 20) / 10.0).toInt() * 10).coerceAtLeast(20) }
    val midY = maxY / 2
    val ySuffix = if (unitLabel == "%") "%" else "m"

    // Intentar posicionar sobre minutos reales del día para dibujar rayitas jerárquicas exactas
    val parsedMinutes = remember(points) {
        val raw = points.map { parseHHmmToMinutes(it.first) }
        if (raw.any { it == null }) {
            null
        } else {
            val base = raw.first()!!
            val normalized = raw.map { m ->
                val v = m!!
                if (v < base - 120) v + 1440 else v
            }
            if (normalized.last() > normalized.first()) normalized else null
        }
    }

    val firstLabel = points.first().first
    val lastLabel = points.last().first
    val midLabel = remember(points, parsedMinutes) {
        if (parsedMinutes != null) {
            val midMin = ((parsedMinutes.first() + parsedMinutes.last()) / 2) % 1440
            String.format(Locale.US, "%02d:%02d", midMin / 60, midMin % 60)
        } else {
            points[points.size / 2].first
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$maxY$ySuffix",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
                Text(
                    text = "$midY$ySuffix",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
                Text(
                    text = "0$ySuffix",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .semantics {
                        val description = points.joinToString(", ") { "${it.first}, ${it.second} $unitLabel" }
                        contentDescription = "Gráfico lineal mostrando datos históricos. Valores: $description"
                    }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                fun yFor(value: Int): Float = h - (value.coerceIn(0, maxY) / maxY.toFloat()) * h

                // 1. Guías horizontales superior y media
                listOf(0f, 0.5f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 2. Curva principal + relleno degradado
                val linePath = Path()
                val fillPath = Path()
                val minMinute = parsedMinutes?.first() ?: 0
                val maxMinute = parsedMinutes?.last() ?: 0
                val spanMin = (maxMinute - minMinute).coerceAtLeast(1).toFloat()
                val stepX = w / (points.size - 1).coerceAtLeast(1)

                var lastX = 0f
                var lastY = h

                points.forEachIndexed { i, pair ->
                    val x = if (parsedMinutes != null) {
                        ((parsedMinutes[i] - minMinute) / spanMin).coerceIn(0f, 1f) * w
                    } else {
                        i * stepX
                    }
                    val y = yFor(pair.second)
                    lastX = x
                    lastY = y

                    if (i == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (i == points.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // 3. Halo suave en el punto actual en vivo
                val lastOffset = Offset(lastX, lastY)
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f),
                    radius = 5.5.dp.toPx(),
                    center = lastOffset
                )
                drawCircle(
                    color = accentColor,
                    radius = 2.8.dp.toPx(),
                    center = lastOffset
                )

                // 4. Línea base del eje X + rayitas jerárquicas de tiempo
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 1.dp.toPx()
                )
                val majorTickH = 5.dp.toPx()
                val minorTickH = 2.5.dp.toPx()
                val tickStroke = 1.dp.toPx()

                if (parsedMinutes != null) {
                    val spanInt = (maxMinute - minMinute).coerceAtLeast(1)
                    val [minorStep, majorStep] = when {
                        spanInt <= 240 -> 15 to 60
                        spanInt <= 780 -> 30 to 60
                        else -> 60 to 120
                    }
                    var tickM = ((minMinute + minorStep - 1) / minorStep) * minorStep
                    while (tickM <= maxMinute) {
                        val tx = ((tickM - minMinute) / spanMin).coerceIn(0f, 1f) * w
                        val isMajor = (tickM % majorStep) == 0
                        drawLine(
                            color = Color.White.copy(alpha = if (isMajor) 0.34f else 0.18f),
                            start = Offset(tx, h),
                            end = Offset(tx, h - if (isMajor) majorTickH else minorTickH),
                            strokeWidth = tickStroke
                        )
                        tickM += minorStep
                    }
                } else {
                    val tickCount = points.size.coerceIn(2, 17)
                    val tickStepX = w / (tickCount - 1)
                    for (i in 0 until tickCount) {
                        val tx = i * tickStepX
                        val isMajor = (i % 2) == 0
                        drawLine(
                            color = Color.White.copy(alpha = if (isMajor) 0.34f else 0.18f),
                            start = Offset(tx, h),
                            end = Offset(tx, h - if (isMajor) majorTickH else minorTickH),
                            strokeWidth = tickStroke
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = firstLabel,
                fontFamily = Outfit,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = midLabel,
                fontFamily = Outfit,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = lastLabel,
                fontFamily = Outfit,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StatKpiCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    accentColor: Color,
    minWait: Int? = null,
    avgWaitOfDay: Int? = null,
    maxWait: Int? = null,
    bottomLabel1: String? = null,
    bottomColor1: Color = Color(0xFFAED581),
    bottomLabelMid: String? = null,
    bottomColorMid: Color = Color(0xFFFFD54F),
    bottomLabel2: String? = null,
    bottomColor2: Color = Color(0xFFFF8A80),
    currentLang: AppLanguage = AppLanguage.ES
) {
    Surface(
        modifier = modifier,
        color = Color(0xFF1E2135),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    lineHeight = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = value,
                color = accentColor,
                fontFamily = Outfit,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            val minLabel = TranslationProvider.translate("STATS_MIN_LABEL", currentLang)
            val dayLabel = TranslationProvider.translate("STATS_DAY_LABEL", currentLang)
            val maxLabel = TranslationProvider.translate("STATS_MAX_LABEL", currentLang)

            val line1 = bottomLabel1 ?: (minWait?.let { "📉 $minLabel: $it min" })
            val lineMid = bottomLabelMid ?: (avgWaitOfDay?.let { "⏱️ $dayLabel: $it min" })
            val line2 = bottomLabel2 ?: (maxWait?.let { "📈 $maxLabel: $it min" })

            if (line1 != null || lineMid != null || line2 != null) {
                HorizontalDivider(
                    color = Color(0xFFFFD54F).copy(alpha = 0.35f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    line1?.let {
                        Text(
                            text = it,
                            color = bottomColor1,
                            fontSize = if (bottomLabel1 != null) 11.5.sp else 12.sp,
                            fontWeight = if (bottomLabel1 != null) FontWeight.SemiBold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    lineMid?.let {
                        Text(
                            text = it,
                            color = bottomColorMid,
                            fontFamily = if (bottomLabelMid != null) Outfit else null,
                            fontWeight = if (bottomLabelMid != null) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = if (bottomLabelMid != null) 15.sp else 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    line2?.let {
                        Text(
                            text = it,
                            color = bottomColor2,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoPhaseStaggeredCard(
    cardKey: Any,
    isExiting: Boolean,
    direction: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animOffset = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1f) }

    // Retardo 100% aleatorio e independiente por cada tarjeta con mayor rango de salida
    val exitDelay = remember(cardKey, isExiting) { (20..260).random().milliseconds }
    val entryDelay = remember(cardKey, isExiting) { (20..220).random().milliseconds }

    LaunchedEffect(cardKey, isExiting, direction) {
        if (isExiting) {
            kotlinx.coroutines.delay(exitDelay)
            val exitTargetX = if (direction >= 0) -240f else 240f
            kotlinx.coroutines.coroutineScope {
                launch {
                    animOffset.animateTo(
                        targetValue = exitTargetX,
                        animationSpec = tween(durationMillis = 260, easing = FastOutLinearInEasing)
                    )
                }
                launch {
                    animAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = LinearEasing)
                    )
                }
            }
        } else {
            val entryStartX = if (direction >= 0) 240f else -240f
            animOffset.snapTo(entryStartX)
            animAlpha.snapTo(0f)

            kotlinx.coroutines.delay(entryDelay)
            kotlinx.coroutines.coroutineScope {
                launch {
                    animOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                }
                launch {
                    animAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 240, easing = LinearEasing)
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationX = animOffset.value
            alpha = animAlpha.value
        }
    ) {
        content()
    }
}

private fun getParkTimeZoneOffsetHours(timeZoneId: String, dateStr: String): Int {
    return try {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = tz
        val parsedDate = sdf.parse(dateStr) ?: Date()
        tz.getOffset(parsedDate.time) / (1000 * 60 * 60)
    } catch (_: Exception) {
        if (timeZoneId.contains("Madrid") || timeZoneId.contains("Paris") || timeZoneId.contains("Berlin")) 1 else 0
    }
}

private fun formatLocalTimeString(timeStr: String, tzOffset: Int): String {
    if (timeStr.isEmpty() || !timeStr.contains(":00h")) return timeStr
    return try {
        val parts = timeStr.split(":00h")
        val hourUtc = parts[0].trim().toIntOrNull() ?: return timeStr
        val localHour = (hourUtc + tzOffset + 24) % 24
        val rest = if (parts.size > 1) parts[1] else ""
        "${localHour}:00h$rest"
    } catch (_: Exception) {
        timeStr
    }
}

@Composable
private fun HeadlinerForecastCard(
    rides: List<HeadlinerRide>,
    avgWait: Int = 0,
    currentLang: AppLanguage
) {
    var isExpanded by remember { mutableStateOf(false) }

    val calculatedAvg = remember(rides, avgWait) {
        if (avgWait > 0) avgWait
        else if (rides.isNotEmpty()) rides.map { it.waitTime }.average().toInt()
        else 0
    }

    val avgColor = when {
        calculatedAvg >= 90 -> Color(0xFFE040FB)
        calculatedAvg >= 60 -> Color(0xFFFF8A80)
        calculatedAvg >= 30 -> Color(0xFFFFD54F)
        else -> Color(0xFFAED581)
    }

    StatDetailCard(
        modifier = Modifier.clickable { isExpanded = !isExpanded }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(text = "🎢", fontSize = 13.sp)
                    Text(
                        text = TranslationProvider.translate("STATS_HEADLINERS_TITLE", currentLang),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (calculatedAvg > 0) {
                        Text(
                            text = "~$calculatedAvg min",
                            color = avgColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Plegar" else "Desplegar",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    thickness = 1.dp
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    rides.forEach { ride ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ride.name,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            val waitColor = when {
                                ride.waitTime >= 90 -> Color(0xFFE040FB)
                                ride.waitTime >= 60 -> Color(0xFFFF8A80)
                                ride.waitTime >= 30 -> Color(0xFFFFD54F)
                                else -> Color(0xFFAED581)
                            }

                            Text(
                                text = "${ride.waitTime} min",
                                color = waitColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastChartCard(
    hourlyList: List<HourlyPrediction>,
    isToday: Boolean,
    park: ThemePark,
    activeDateStr: String,
    currentLang: AppLanguage
) {
    StatDetailCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tzOffset = remember(park, activeDateStr) { getParkTimeZoneOffsetHours(park.timeZone, activeDateStr) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "🔮", fontSize = 13.sp)
                    Text(
                        text = TranslationProvider.translate("STATS_HOURLY_FORECAST_TITLE", currentLang),
                        fontFamily = Outfit,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                val maxHourObj = hourlyList.maxByOrNull { it.predictedWaitTime }
                if (maxHourObj != null && maxHourObj.predictedWaitTime > 0) {
                    val localPeakHour = (maxHourObj.hour + tzOffset + 24) % 24
                    Text(
                        text = String.format(
                            TranslationProvider.translate("STATS_PEAK_PREFIX", currentLang),
                            localPeakHour.toString(),
                            maxHourObj.predictedWaitTime
                        ),
                        fontFamily = Outfit,
                        color = getCrowdColor(maxHourObj.crowdLevel),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HourlyForecastCanvas(
                hourlyList = hourlyList,
                isToday = isToday,
                timeZoneId = park.timeZone,
                activeDateStr = activeDateStr
            )
        }
    }
}

@Composable
private fun HourlyForecastCanvas(
    hourlyList: List<HourlyPrediction>,
    isToday: Boolean,
    timeZoneId: String,
    activeDateStr: String
) {
    if (hourlyList.isEmpty()) return

    val maxWait = remember(hourlyList) { hourlyList.maxOfOrNull { it.predictedWaitTime } ?: 0 }
    val minWait = remember(hourlyList) { hourlyList.minOfOrNull { it.predictedWaitTime } ?: 0 }
    val maxY = remember(maxWait) { (ceil(maxOf(maxWait, 20) / 10.0).toInt() * 10).coerceAtLeast(20) }
    val midY = maxY / 2

    val tzOffset = remember(timeZoneId, activeDateStr) { getParkTimeZoneOffsetHours(timeZoneId, activeDateStr) }
    val currentLocalHour = remember(timeZoneId) {
        try {
            Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).get(Calendar.HOUR_OF_DAY)
        } catch (_: Exception) {
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    val gold = Color(0xFFFFD54F)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF151829))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
            .padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${maxY}m",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
                Text(
                    text = "${midY}m",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
                Text(
                    text = "0m",
                    fontFamily = Outfit,
                    fontSize = 9.5.sp,
                    color = Color(0xFFB4BCD6),
                    maxLines = 1
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .semantics {
                        val forecastDesc = hourlyList.joinToString(", ") {
                            "A las ${it.hour}:00 horas, espera estimada de ${it.predictedWaitTime} minutos"
                        }
                        contentDescription = "Gráfica de previsión por horas para la atracción. Valores: $forecastDesc"
                    }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val stepX = w / (hourlyList.size - 1).coerceAtLeast(1)
                fun yFor(wait: Int): Float = h - (wait.coerceIn(0, maxY) / maxY.toFloat()) * h

                // 1. Líneas guía horizontales
                listOf(0f, 0.5f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 2. Curva + relleno + línea vertical de hora actual
                val path = Path()
                val fillPath = Path()

                hourlyList.forEachIndexed { i, item ->
                    val x = i * stepX
                    val y = yFor(item.predictedWaitTime)
                    val localHour = (item.hour + tzOffset + 24) % 24

                    if (i == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }

                    if (i == hourlyList.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }

                    if (isToday && localHour == currentLocalHour) {
                        drawLine(
                            color = gold.copy(alpha = 0.85f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                        )
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(gold.copy(alpha = 0.24f), Color.Transparent)
                    )
                )

                drawPath(
                    path = path,
                    color = gold,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // 3. Puntos destacados de mínimo y máximo
                hourlyList.forEachIndexed { i, item ->
                    if (item.predictedWaitTime == maxWait || item.predictedWaitTime == minWait) {
                        val x = i * stepX
                        val y = yFor(item.predictedWaitTime)
                        drawCircle(
                            color = if (item.predictedWaitTime == maxWait) Color(0xFFFF8A80) else Color(0xFFAED581),
                            radius = 3.2.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }

                // 4. Línea base del eje X + rayitas jerárquicas
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 1.dp.toPx()
                )
                val majorTickH = 5.dp.toPx()
                val minorTickH = 2.5.dp.toPx()
                val tickStroke = 1.dp.toPx()
                val denseHours = hourlyList.size > 14

                hourlyList.forEachIndexed { i, _ ->
                    val x = i * stepX
                    val isMajor = !denseHours || (i % 2 == 0)
                    drawLine(
                        color = Color.White.copy(alpha = if (isMajor) 0.34f else 0.18f),
                        start = Offset(x, h),
                        end = Offset(x, h - if (isMajor) majorTickH else minorTickH),
                        strokeWidth = tickStroke
                    )
                    if (!denseHours && i < hourlyList.lastIndex) {
                        val midX = x + stepX / 2f
                        drawLine(
                            color = Color.White.copy(alpha = 0.18f),
                            start = Offset(midX, h),
                            end = Offset(midX, h - minorTickH),
                            strokeWidth = tickStroke
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val first = hourlyList.firstOrNull()
            val mid = hourlyList.getOrNull(hourlyList.size / 2)
            val last = hourlyList.lastOrNull()

            first?.let {
                val h = (it.hour + tzOffset + 24) % 24
                Text(
                    text = "${h}:00h",
                    fontFamily = Outfit,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            mid?.let {
                val h = (it.hour + tzOffset + 24) % 24
                Text(
                    text = "${h}:00h",
                    fontFamily = Outfit,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            last?.let {
                val h = (it.hour + tzOffset + 24) % 24
                Text(
                    text = "${h}:00h",
                    fontFamily = Outfit,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun StatDetailCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = Color(0xFF1E2135),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            content()
        }
    }
}

@Composable
private fun StatDetailRow(
    emoji: String,
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(text = emoji, fontSize = 13.sp)
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun CategoryBadge(
    modifier: Modifier = Modifier,
    emoji: String,
    label: String,
    avgWait: Int?,
    openCount: Int,
    totalCount: Int,
    minWait: Int?,
    dailyAvgWait: Int?,
    maxWait: Int?,
    accentColor: Color = Color.White,
    currentLang: AppLanguage = AppLanguage.ES
) {
    val isOpen = openCount > 0
    val statusColor = if (isOpen) Color(0xFFAED581) else Color(0xFFFF8A80)

    Surface(
        modifier = modifier,
        color = Color(0xFF1E2135),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    lineHeight = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "$emoji ${avgWait?.let { "$it min" } ?: "--"}",
                color = accentColor,
                fontFamily = Outfit,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            HorizontalDivider(
                color = Color(0xFFFFD54F).copy(alpha = 0.35f),
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
            )

            val minLabel = TranslationProvider.translate("STATS_MIN_LABEL", currentLang)
            val dayLabel = TranslationProvider.translate("STATS_DAY_LABEL", currentLang)
            val maxLabel = TranslationProvider.translate("STATS_MAX_LABEL", currentLang)
            val openText = String.format(TranslationProvider.translate("STATS_OPEN_OF_TOTAL", currentLang), openCount, totalCount)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                if (totalCount > 0) {
                    Text(
                        text = openText,
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Text(
                    text = "📉 $minLabel: ${minWait?.let { "$it min" } ?: "--"}",
                    color = Color(0xFFAED581),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = "⏱️ $dayLabel: ${dailyAvgWait?.let { "$it min" } ?: "--"}",
                    color = Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = "📈 $maxLabel: ${maxWait?.let { "$it min" } ?: "--"}",
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

private fun getCrowdColor(level: String?): Color {
    return when (level?.uppercase()) {
        "CLOSED", "CERRADO" -> Color.White.copy(alpha = 0.2f)
        "VERY_LOW", "BAJA", "VERY LOW" -> Color(0xFF4CAF50)
        "LOW" -> Color(0xFF8BC34A)
        "MODERATE", "MODERADA" -> Color(0xFFFFC107)
        "HIGH", "ALTA" -> Color(0xFFFF9800)
        "VERY_HIGH", "MUY ALTA", "VERY HIGH" -> Color(0xFFFF5722)
        "EXTREME", "EXTREMA" -> Color(0xFFE91E63)
        else -> Color(0xFFFFC107)
    }
}

fun calculateOperatingHoursDuration(schedule: List<ParkScheduleDay>): String? {
    if (schedule.isEmpty()) return null
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val todayDay = schedule.find { it.date == todayStr || it.date.startsWith(todayStr) } ?: schedule.firstOrNull() ?: return null
    val open = todayDay.openingTime ?: return null
    val close = todayDay.closingTime ?: return null

    return try {
        val openDate = parseScheduleTime(open)
        val closeDate = parseScheduleTime(close)
        if (openDate != null && closeDate != null) {
            var diffMs = closeDate.time - openDate.time
            if (diffMs < 0) {
                diffMs += 24 * 60 * 60 * 1000
            }
            val diffHours = (diffMs / (1000 * 60 * 60)).toInt()
            if (diffHours in 1..24) "${diffHours}h" else null
        } else null
    } catch (_: Exception) {
        null
    }
}

private fun parseScheduleTime(timeStr: String): Date? {
    val formats = listOf(
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US),
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
        SimpleDateFormat("HH:mm:ss", Locale.US),
        SimpleDateFormat("HH:mm", Locale.US)
    )
    for (fmt in formats) {
        try {
            return fmt.parse(timeStr)
        } catch (_: Exception) {}
    }
    return null
}

@Composable
private fun StatPeakRow(
    emoji: String,
    label: String,
    rideName: String,
    waitTimeMinutes: Int?,
    valueColor: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Línea 1: Emoji + Etiqueta (ej. 📈 Mayor cola)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = emoji, fontSize = 13.sp)
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Línea 2: Recuadro de tiempo de ancho fijo centrado + Recuadro con el nombre de la atracción
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 4.dp)
        ) {
            // Módulo de tiempo con ancho fijo (68.dp) centrado
            Surface(
                modifier = Modifier.width(68.dp),
                color = Color(0xFF1E2135),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Text(
                    text = if (waitTimeMinutes != null) "$waitTimeMinutes min" else "-- min",
                    color = if (waitTimeMinutes != null) valueColor else Color.White.copy(alpha = 0.4f),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                )
            }

            // Nombre de la atracción
            Surface(
                modifier = Modifier.weight(1f, fill = false),
                color = Color(0xFF1E2135),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Text(
                    text = rideName,
                    color = if (waitTimeMinutes != null) Color.White else Color.White.copy(alpha = 0.4f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun WeeklyTrendSection(
    predictions: List<DayPrediction>,
    rawForecastMap: Map<String, Any>?,
    currentLang: AppLanguage
) {
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val upcomingPredictions = remember(predictions, todayStr) {
        predictions.filter { it.date >= todayStr }
            .sortedBy { it.date }
            .take(7)
    }

    data class LegendItem(val index: Int, val dateFormatted: String, val description: String)

    val legendItems = remember { mutableListOf<LegendItem>() }
    val dayIndices = remember(upcomingPredictions, rawForecastMap, currentLang) {
        legendItems.clear()
        val indexMap = mutableMapOf<String, Int>()
        @Suppress("UNCHECKED_CAST")
        val rawPreds = rawForecastMap?.get("predictions") as? List<Map<String, Any>>

        val predWithDesc = upcomingPredictions.mapNotNull { pred ->
            val rawDay = rawPreds?.find { (it["date"] as? String) == pred.date }
            val isHoliday = pred.isHoliday || rawDay?.get("isHoliday") as? Boolean == true
            val isBridgeDay = pred.isBridgeDay || rawDay?.get("isBridgeDay") as? Boolean == true
            val isSchoolVacation = pred.isSchoolVacation || rawDay?.get("isSchoolVacation") as? Boolean == true || pred.holidayName.equals("Festivo", ignoreCase = true)
            val holidayName = pred.holidayName ?: (rawDay?.get("holidayName") as? String)

            if (isHoliday || isBridgeDay || isSchoolVacation || !holidayName.isNullOrEmpty()) {
                val desc = when {
                    !holidayName.isNullOrEmpty() && !holidayName.equals("Festivo", ignoreCase = true) -> holidayName
                    isSchoolVacation -> TranslationProvider.translate("HOLIDAY_SCHOOL_VACATION", currentLang)
                    isBridgeDay -> TranslationProvider.translate("HOLIDAY_BRIDGE", currentLang)
                    isHoliday -> TranslationProvider.translate("HOLIDAY_PUBLIC", currentLang)
                    else -> TranslationProvider.translate("HOLIDAY_SPECIAL", currentLang)
                }
                Pair(pred.date, desc)
            } else null
        }

        val groupedByDesc = predWithDesc.groupBy { it.second }
        var counter = 1

        groupedByDesc.forEach { entry ->
            val desc = entry.key
            val items = entry.value
            val idx = counter++
            val dateList = items.map { it.first }.sorted()

            dateList.forEach { dateStr ->
                indexMap[dateStr] = idx
            }

            val dateFmt = formatGroupedHolidayDates(dateList, currentLang.code)
            legendItems.add(LegendItem(idx, dateFmt, desc))
        }

        indexMap
    }

    if (upcomingPredictions.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QueueHubSectionHeaderDivider(
                title = TranslationProvider.translate("STATS_WEEKLY_TREND", currentLang).uppercase()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                upcomingPredictions.forEach { pred ->
                    val dayName = remember(pred.date, currentLang) {
                        try {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            val date = sdf.parse(pred.date)
                            val dayFormat = SimpleDateFormat("EEE", Locale.forLanguageTag(currentLang.code))
                            date?.let { dayFormat.format(it).take(3).uppercase() } ?: ""
                        } catch (_: Exception) { "" }
                    }

                    val badgeIdx = dayIndices[pred.date]

                    val isClosedDay = pred.status.equals("CLOSED", ignoreCase = true) ||
                                      pred.crowdLevel.equals("CLOSED", ignoreCase = true) ||
                                      (pred.operatingHours.isEmpty() && pred.avgWaitTime == 0 && !pred.status.equals("OPERATING", ignoreCase = true))

                    val pillColor = if (isClosedDay) Color.White.copy(alpha = 0.2f) else getCrowdColor(pred.crowdLevel)

                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2135)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (badgeIdx != null) Color(0xFFFFD54F).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.05f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp, horizontal = 1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = dayName,
                                    color = if (isClosedDay) Color.White.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                                Text(
                                    text = if (!isClosedDay && pred.avgWaitTime > 0) "${pred.avgWaitTime}m" else "--",
                                    color = if (isClosedDay) Color.White.copy(alpha = 0.35f) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (badgeIdx != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFD54F))
                                    .border(1.dp, Color(0xFF131524), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeIdx.toString(),
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Leyenda explicativa de días especiales marcados
            if (legendItems.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, start = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    legendItems.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "(${item.index})",
                                color = Color(0xFFFFD54F),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.dateFormatted}: ${item.description}",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueHubSectionHeaderDivider(
    modifier: Modifier = Modifier,
    title: String = "",
    icon: ImageVector? = null,
    iconTint: Color = Color(0xFFFFD54F),
) {
    val solidGold = Color(0xFFFFD54F)
    if (title.isBlank() && icon == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp)
                .graphicsLayer {
                    alpha = 0.30f
                    compositingStrategy = CompositingStrategy.Offscreen
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            QueueHubMiniLogo(
                tint = solidGold,
                modifier = Modifier.size(12.dp).offset(x = 0.8.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.6.dp)
                    .background(solidGold)
            )
            QueueHubMiniLogo(
                tint = solidGold,
                modifier = Modifier.size(12.dp).offset(x = (-0.8).dp)
            )
        }
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = 0.30f
                    compositingStrategy = CompositingStrategy.Offscreen
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            QueueHubMiniLogo(
                tint = solidGold,
                modifier = Modifier.size(12.dp).offset(x = 0.8.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.6.dp)
                    .background(solidGold)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint.copy(alpha = 0.9f),
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = title.uppercase(),
                fontSize = 9.5.sp,
                fontFamily = Outfit,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD54F).copy(alpha = 0.65f),
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = 0.30f
                    compositingStrategy = CompositingStrategy.Offscreen
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.6.dp)
                    .background(solidGold)
            )

            QueueHubMiniLogo(
                tint = solidGold,
                modifier = Modifier.size(12.dp).offset(x = (-0.8).dp)
            )
        }
    }
}
