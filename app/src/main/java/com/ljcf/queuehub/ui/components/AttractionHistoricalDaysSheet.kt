package com.ljcf.queuehub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.QueueHubDecoratedDivider
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.AttractionDetailRepository
import com.ljcf.queuehub.data.AttractionSpecs
import com.ljcf.queuehub.data.CountdownCalculator
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.RideAvailabilityInterval
import com.ljcf.queuehub.data.RideAvailabilityIssueType
import com.ljcf.queuehub.data.RideAvailabilitySummary
import com.ljcf.queuehub.data.RideDailySample
import com.ljcf.queuehub.data.RideSampleStatus
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.parseHHmmToMinutes
import com.ljcf.queuehub.ui.theme.Outfit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val MORPH_CURVE_POINTS = 48

private data class HistoricalDayDisplayState(
    val dateIso: String,
    val summary: RideAvailabilitySummary?,
)

private data class HistoricalKpiContent(
    val dateIso: String,
    val value: String,
    val subLabel: String?,
    val valueColor: Color,
    val subLabelColor: Color,
)

private data class NormalizedChartPoint(
    val u: Float,
    val v: Float,
)

private data class HistoricalChartSnapshot(
    val dateKey: String,
    val parsedSamples: List<Pair<Int, RideDailySample>>,
    val parsedIntervals: List<Triple<Int, Int, RideAvailabilityInterval>>,
    val minMinute: Int,
    val maxMinute: Int,
    val spanInt: Int,
    val maxWait: Int,
    val segments: List<List<NormalizedChartPoint>>,
    val allPoints: List<NormalizedChartPoint>,
    val resampledCurve: List<NormalizedChartPoint>,
) {
    val hasVisualData: Boolean
        get() = allPoints.isNotEmpty() || parsedIntervals.isNotEmpty()
}

/**
 * Tarjeta modal independiente para consultar la evolución, KPIs y paradas de días anteriores
 * de una atracción, manteniendo los contenedores fijos mientras deslizan los datos internos
 * y la gráfica realiza morphing fluido entre jornadas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttractionHistoricalDaysSheet(
    park: ThemePark,
    ride: Ride,
    rideTitle: String,
    specs: AttractionSpecs?,
    availablePastDates: List<String>,
    todayDate: String,
    currentLang: AppLanguage,
    onDismissRequest: () -> Unit,
) {
    if (availablePastDates.isEmpty()) {
        onDismissRequest()
        return
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    var isClosing by remember { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 1f,
        animationSpec = tween(durationMillis = 240),
        label = "historicalSheetAlpha",
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 90f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "historicalSheetTranslationY",
    )

    fun animateAndDismiss() {
        if (isClosing) return
        scope.launch {
            isClosing = true
            delay(80.milliseconds)
            sheetState.hide()
            delay(120.milliseconds)
            onDismissRequest()
        }
    }

    val sortedDates = remember(availablePastDates) { availablePastDates.asSequence().distinct().sorted().toList() }
    var selectedDate by remember(sortedDates) { mutableStateOf(sortedDates.last()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val loadedSummaries = remember(park.id, ride.name) {
        mutableStateMapOf<String, RideAvailabilitySummary>()
    }

    // Precarga síncrona desde caché para evitar incluso la barra sutil si el día ya estaba en memoria
    var displayedState by remember(park.id, ride.name, sortedDates) {
        val initialDate = sortedDates.last()
        val cached = AttractionDetailRepository.instance.getCachedHistoricalRideDay(
            park = park,
            ride = ride,
            dateIso = initialDate,
            specs = specs,
        )
        if (cached != null) {
            loadedSummaries[initialDate] = cached
        }
        mutableStateOf(HistoricalDayDisplayState(dateIso = initialDate, summary = cached))
    }

    fun requestDateLoad(dateIso: String) {
        if (loadedSummaries.containsKey(dateIso)) return
        val cached = AttractionDetailRepository.instance.getCachedHistoricalRideDay(
            park = park,
            ride = ride,
            dateIso = dateIso,
            specs = specs,
        )
        if (cached != null) {
            loadedSummaries[dateIso] = cached
            return
        }
        scope.launch {
            val summary = AttractionDetailRepository.instance.loadHistoricalRideDay(
                park = park,
                ride = ride,
                dateIso = dateIso,
                specs = specs,
            )
            loadedSummaries[dateIso] = summary
        }
    }

    LaunchedEffect(selectedDate) {
        requestDateLoad(selectedDate)
    }

    // En cuanto llegan los datos del día seleccionado, actualiza el estado mostrado disparando
    // el deslizamiento interno de KPIs/leyenda/incidencias y el morphing fluido de la gráfica.
    val loadedForSelected = loadedSummaries[selectedDate]
    LaunchedEffect(selectedDate, loadedForSelected) {
        if (loadedForSelected != null) {
            displayedState = HistoricalDayDisplayState(
                dateIso = selectedDate,
                summary = loadedForSelected,
            )
        }
    }

    val isFetchingSelectedDate = loadedForSelected == null
    val loadingBarAlpha by animateFloatAsState(
        targetValue = if (isFetchingSelectedDate) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "historicalTopLoadingAlpha",
    )

    val currentIndex = sortedDates.indexOf(selectedDate).coerceAtLeast(0)
    val canGoPrevious = currentIndex > 0
    val canGoNext = currentIndex < sortedDates.lastIndex
    val minSuffix = TranslationProvider.translate("NOTIF_MINUTES", currentLang).ifBlank { "min" }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.86f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SheetBgColor)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    }
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Tirador superior estándar Queue Hub
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                )

                Text(
                    text = TranslationProvider.translate("RIDE_DETAIL_PAST_DAYS_TITLE", currentLang),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GoldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = rideTitle,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                )

                QueueHubDecoratedDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )

                // Barra selectora de fecha estilo Shows con acceso directo al calendario
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardBgColor)
                        .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (canGoPrevious) {
                                selectedDate = sortedDates[currentIndex - 1]
                            }
                        },
                        enabled = canGoPrevious,
                        modifier = Modifier
                            .size(38.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = if (canGoPrevious) GoldAccent else Color.White.copy(alpha = 0.2f),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clipToBounds(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardSubtleBgColor.copy(alpha = 0.72f))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            AnimatedContent(
                                targetState = selectedDate,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        ) { width -> width } + fadeIn(tween(300))) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            ) { width -> -width } + fadeOut(tween(300)))
                                    } else {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        ) { width -> -width } + fadeIn(tween(300))) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            ) { width -> width } + fadeOut(tween(300)))
                                    }.using(SizeTransform(clip = true))
                                },
                                label = "historicalDateHeaderTransition",
                            ) { dateStr ->
                                Text(
                                    text = formatHistoricalDateHeaderLabel(dateStr, todayDate, currentLang),
                                    fontFamily = Outfit,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (canGoNext) {
                                selectedDate = sortedDates[currentIndex + 1]
                            }
                        },
                        enabled = canGoNext,
                        modifier = Modifier
                            .size(38.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (canGoNext) GoldAccent else Color.White.copy(alpha = 0.2f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tarjeta fija: contenedores estables, solo deslizan los valores internos y hace morphing la gráfica
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HistoricalDayFixedMetricsCard(
                            displayState = displayedState,
                            minSuffix = minSuffix,
                            currentLang = currentLang,
                        )

                        // Indicador sutil en el borde superior de la tarjeta solo mientras descarga un día no cacheado
                        if (loadingBarAlpha > 0.01f) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .graphicsLayer { alpha = loadingBarAlpha },
                                color = GoldAccent,
                                trackColor = GoldAccent.copy(alpha = 0.14f),
                            )
                        }
                    }
                }
            }

            // Botón X dorado flotante superior derecha (estética estándar Queue Hub)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SheetBgColor, CircleShape)
                    .border(1.5.dp, GoldAccent, CircleShape)
                    .clickable { animateAndDismiss() }
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = TranslationProvider.translate("CERRAR", currentLang).ifBlank { "Cerrar" },
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }

    if (showDatePicker) {
        HistoricalDatePickerSheet(
            initialDateIso = selectedDate,
            availablePastDates = sortedDates,
            currentLang = currentLang,
            onDismissRequest = { showDatePicker = false },
            onPreloadDate = { dateIso -> requestDateLoad(dateIso) },
            onDateSelected = { pickedIso ->
                selectedDate = pickedIso
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun HistoricalDayFixedMetricsCard(
    displayState: HistoricalDayDisplayState,
    minSuffix: String,
    currentLang: AppLanguage,
) {
    val summary = displayState.summary
    val dateIso = displayState.dateIso

    val availPct = summary?.availabilityPercentage
    val availColor = when {
        availPct == null -> TextMuted
        availPct >= 90 -> GreenOk
        availPct >= 70 -> AmberWarn
        else -> RedDownText
    }
    val availStopsSub: Pair<String, Color>? = if (summary != null && availPct != null) {
        when (summary.interruptionCount) {
            0 -> TranslationProvider.translate("RIDE_DETAIL_KPI_NO_STOPS", currentLang) to TextSecondary.copy(alpha = 0.85f)
            1 -> TranslationProvider.translate("RIDE_DETAIL_KPI_ONE_STOP", currentLang) to AmberWarn
            else -> safeFormat(
                TranslationProvider.translate("RIDE_DETAIL_KPI_MULTI_STOPS", currentLang),
                summary.interruptionCount,
            ) to AmberWarn
        }
    } else {
        null
    }

    val minKpi = HistoricalKpiContent(
        dateIso = dateIso,
        value = summary?.minWaitToday?.let { "$it $minSuffix" } ?: "--",
        subLabel = summary?.minWaitTimeToday,
        valueColor = if (summary?.minWaitToday != null) GreenOk else TextMuted,
        subLabelColor = TextSecondary.copy(alpha = 0.85f),
    )
    val avgKpi = HistoricalKpiContent(
        dateIso = dateIso,
        value = summary?.avgWaitToday?.let { "$it $minSuffix" } ?: "--",
        subLabel = if (summary?.avgWaitToday != null) {
            TranslationProvider.translate("RIDE_DETAIL_DAY_SUBLABEL", currentLang)
        } else {
            null
        },
        valueColor = if (summary?.avgWaitToday != null) GoldAccent else TextMuted,
        subLabelColor = TextSecondary.copy(alpha = 0.85f),
    )
    val maxKpi = HistoricalKpiContent(
        dateIso = dateIso,
        value = summary?.maxWaitToday?.let { "$it $minSuffix" } ?: "--",
        subLabel = summary?.maxWaitTimeToday,
        valueColor = if (summary?.maxWaitToday != null) AmberWarn else TextMuted,
        subLabelColor = TextSecondary.copy(alpha = 0.85f),
    )
    val availKpi = HistoricalKpiContent(
        dateIso = dateIso,
        value = availPct?.let { "$it%" } ?: "--",
        subLabel = availStopsSub?.first,
        valueColor = availColor,
        subLabelColor = availStopsSub?.second ?: TextSecondary.copy(alpha = 0.85f),
    )

    DetailSectionCard(
        modifier = Modifier.animateContentSize(
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        ),
    ) {
        // 4 recuadros KPI fijos: solo desliza el valor + subetiqueta en su interior
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AnimatedHistoricalKpiTile(
                label = TranslationProvider.translate("RIDE_DETAIL_MIN_DAY", currentLang),
                content = minKpi,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            AnimatedHistoricalKpiTile(
                label = TranslationProvider.translate("RIDE_DETAIL_AVG_DAY", currentLang),
                content = avgKpi,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            AnimatedHistoricalKpiTile(
                label = TranslationProvider.translate("RIDE_DETAIL_MAX_DAY", currentLang),
                content = maxKpi,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            AnimatedHistoricalKpiTile(
                label = TranslationProvider.translate("RIDE_DETAIL_AVAILABILITY_PCT", currentLang),
                content = availKpi,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Gráfica en contenedor fijo con morphing fluido de curva, área, puntos y bandas
        MorphingHistoricalWaitChart(
            dateKey = dateIso,
            summary = summary,
            currentLang = currentLang,
        )

        // Leyenda con deslizamiento lateral direccional
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            AnimatedContent(
                targetState = displayState,
                transitionSpec = {
                    directionalSlideSpec(isForward = targetState.dateIso > initialState.dateIso)
                },
                contentKey = { it.dateIso + "_" + (it.summary != null) },
                label = "historicalLegendSlide",
            ) { state ->
                val s = state.summary
                val hasReal = s?.samples?.any { it.waitTime != null } == true
                val hasDown = s?.intervals?.any { it.type == RideAvailabilityIssueType.CONFIRMED_DOWN } == true
                val hasTemp = s?.intervals?.any { it.type == RideAvailabilityIssueType.TEMP_CLOSURE } == true

                if (hasReal || hasDown || hasTemp) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (hasReal) {
                            ChartLegendDot(
                                color = GoldAccent,
                                label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_REAL", currentLang),
                            )
                        }
                        if (hasDown) {
                            ChartLegendDot(
                                color = RedDown,
                                label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_DOWN", currentLang),
                            )
                        }
                        if (hasTemp) {
                            ChartLegendDot(
                                color = TempClosureCoral,
                                label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_TEMP_CLOSED", currentLang),
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(0.dp))
                }
            }
        }

        // Bloque inferior de incidencias / sin paradas con deslizamiento lateral direccional
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            AnimatedContent(
                targetState = displayState,
                transitionSpec = {
                    directionalSlideSpec(isForward = targetState.dateIso > initialState.dateIso)
                },
                contentKey = { it.dateIso + "_" + (it.summary != null) },
                label = "historicalIncidentsSlide",
            ) { state ->
                val s = state.summary
                when {
                    s == null -> Spacer(modifier = Modifier.height(0.dp))

                    s.intervals.isNotEmpty() -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            s.intervals.forEach { interval ->
                                val isDown = interval.type == RideAvailabilityIssueType.CONFIRMED_DOWN
                                val badgeColor = if (isDown) RedDown else TempClosureCoral
                                val label = TranslationProvider.translate(
                                    if (isDown) "RIDE_DETAIL_INCIDENT_CONFIRMED" else "RIDE_DETAIL_INCIDENT_TEMP_CLOSURE",
                                    currentLang,
                                )
                                val range = "${interval.startTime}–${interval.endTime}"
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor.copy(alpha = 0.14f))
                                        .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor),
                                    )
                                    val approxPrefix = if (interval.isDurationApproximate) "~" else ""
                                    Text(
                                        text = "$label · $range ($approxPrefix${formatDurationShort(interval.estimatedMinutes)})",
                                        fontFamily = Outfit,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                    }

                    s.operatingSamplesCount > 0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = GreenOk,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = TranslationProvider.translate("RIDE_DETAIL_NO_INCIDENTS_DAY", currentLang),
                                fontFamily = Outfit,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
                        }
                    }

                    else -> Spacer(modifier = Modifier.height(0.dp))
                }
            }
        }
    }
}

@Composable
private fun AnimatedHistoricalKpiTile(
    label: String,
    content: HistoricalKpiContent,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(CardSubtleBgColor)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = label,
            fontFamily = Outfit,
            fontWeight = FontWeight.Normal,
            fontSize = 10.sp,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = content,
                transitionSpec = {
                    val isForward = targetState.dateIso > initialState.dateIso
                    if (isForward) {
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        ) { w -> (w * 0.65f).roundToInt() } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                            ) { w -> -(w * 0.65f).roundToInt() } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        ) { w -> -(w * 0.65f).roundToInt() } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                            ) { w -> (w * 0.65f).roundToInt() } + fadeOut(tween(200)))
                    }.using(SizeTransform(clip = true))
                },
                label = "kpiValueSlide",
            ) { item ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.value,
                        fontFamily = Outfit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = item.valueColor,
                        maxLines = 1,
                    )
                    Text(
                        text = item.subLabel.orEmpty(),
                        fontFamily = Outfit,
                        fontWeight = FontWeight.Normal,
                        fontSize = 9.5.sp,
                        color = item.subLabelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun AnimatedContentTransitionScope<*>.directionalSlideSpec(
    isForward: Boolean,
): ContentTransform {
    val durationMillis = 280
    val transform = if (isForward) {
        (slideInHorizontally(
            animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
        ) { w -> (w * 0.45f).roundToInt() } + fadeIn(tween(durationMillis))) togetherWith
            (slideOutHorizontally(
                animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
            ) { w -> -(w * 0.45f).roundToInt() } + fadeOut(tween(durationMillis - 40)))
    } else {
        (slideInHorizontally(
            animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
        ) { w -> -(w * 0.45f).roundToInt() } + fadeIn(tween(durationMillis))) togetherWith
            (slideOutHorizontally(
                animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
            ) { w -> (w * 0.45f).roundToInt() } + fadeOut(tween(durationMillis - 40)))
    }
    return transform.using(SizeTransform(clip = true))
}

/**
 * Gráfica histórica en contenedor fijo con morphing fluido entre días:
 * - Remuestrea la curva origen y destino a 48 puntos normalizados para interpolar suavemente
 *   la forma de la línea dorada y su relleno degradado.
 * - Desliza los puntos dorados hacia su nueva disposición y realiza crossfade en las bandas de paradas.
 * - Al finalizar la transición (t == 1), dibuja exactamente los segmentos reales y mantiene scrub táctil.
 */
@Composable
private fun MorphingHistoricalWaitChart(
    dateKey: String,
    summary: RideAvailabilitySummary?,
    currentLang: AppLanguage,
) {
    val targetSnapshot = remember(dateKey, summary) {
        buildHistoricalChartSnapshot(dateKey = dateKey, summary = summary)
    }

    var fromSnapshot by remember { mutableStateOf<HistoricalChartSnapshot?>(null) }
    var currentSnapshot by remember { mutableStateOf(targetSnapshot) }
    val morphProgress = remember { Animatable(1f) }

    LaunchedEffect(targetSnapshot) {
        if (targetSnapshot != currentSnapshot) {
            fromSnapshot = currentSnapshot
            currentSnapshot = targetSnapshot
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
            fromSnapshot = null
        }
    }

    var selectedMinute by remember(dateKey, summary) { mutableStateOf<Int?>(null) }

    val selectedTooltipText = remember(selectedMinute, currentSnapshot, currentLang) {
        val targetMin = selectedMinute ?: return@remember null
        if (!currentSnapshot.hasVisualData) return@remember null
        val nearSample = currentSnapshot.parsedSamples
            .minByOrNull { abs(it.first - targetMin) }
            ?.takeIf { abs(it.first - targetMin) <= 35 }
        val minSuffix = TranslationProvider.translate("NOTIF_MINUTES", currentLang).ifBlank { "min" }
        val timeLabel = nearSample?.second?.time ?: formatMinutesToHHmm(targetMin)
        val parts = buildList {
            add(timeLabel)
            nearSample?.second?.let { s ->
                when (s.status) {
                    RideSampleStatus.OPERATING -> s.waitTime?.let {
                        add("${TranslationProvider.translate("RIDE_DETAIL_LEGEND_REAL", currentLang)} $it $minSuffix")
                    }
                    RideSampleStatus.DOWN -> add(TranslationProvider.translate("RIDE_DETAIL_LEGEND_DOWN", currentLang))
                    RideSampleStatus.REFURBISHMENT -> add(TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang))
                    RideSampleStatus.CLOSED -> add(TranslationProvider.translate("CERRADO_LOWER", currentLang))
                }
            }
        }
        parts.joinToString(" · ")
    }

    val isEmptyLoadedDay = summary != null && !targetSnapshot.hasVisualData
    val emptyOverlayAlpha by animateFloatAsState(
        targetValue = if (isEmptyLoadedDay) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "historicalEmptyOverlayAlpha",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selectedTooltipText != null) {
            Text(
                text = selectedTooltipText,
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = GoldAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSubtleBgColor)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }

        val activeMaxWait = currentSnapshot.maxWait
        val midWait = activeMaxWait / 2
        val minMinute = currentSnapshot.minMinute
        val maxMinute = currentSnapshot.maxMinute
        val midMinute = (minMinute + maxMinute) / 2
        val spanMin = currentSnapshot.spanInt.toFloat()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF151829))
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                .padding(start = 8.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Columna fija del eje Y con Crossfade sutil al cambiar la escala
                Column(
                    modifier = Modifier
                        .width(30.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Crossfade(
                        targetState = if (currentSnapshot.hasVisualData) "${activeMaxWait}m" else "--",
                        animationSpec = tween(220),
                        label = "yAxisMax",
                    ) { lbl ->
                        Text(lbl, fontFamily = Outfit, fontSize = 10.sp, color = TextMuted, maxLines = 1)
                    }
                    Crossfade(
                        targetState = if (currentSnapshot.hasVisualData) "${midWait}m" else "",
                        animationSpec = tween(220),
                        label = "yAxisMid",
                    ) { lbl ->
                        Text(lbl, fontFamily = Outfit, fontSize = 10.sp, color = TextMuted, maxLines = 1)
                    }
                    Text(
                        text = "0m",
                        fontFamily = Outfit,
                        fontSize = 10.sp,
                        color = TextMuted,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(minMinute, maxMinute, currentSnapshot.hasVisualData) {
                                if (!currentSnapshot.hasVisualData) return@pointerInput
                                detectTapGestures { offset ->
                                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    selectedMinute = minMinute + (ratio * spanMin).roundToInt()
                                }
                            }
                            .pointerInput(minMinute, maxMinute, currentSnapshot.hasVisualData) {
                                if (!currentSnapshot.hasVisualData) return@pointerInput
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, _ ->
                                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        selectedMinute = minMinute + (ratio * spanMin).roundToInt()
                                    },
                                )
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@Canvas

                        val t = morphProgress.value.coerceIn(0f, 1f)
                        val prevSnap = fromSnapshot

                        // 1. Líneas guía horizontales fijas
                        listOf(0f, 0.5f).forEach { frac ->
                            val y = h * frac
                            drawLine(
                                color = Color.White.copy(alpha = 0.07f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // 2. Bandas verticales de paradas con crossfade suave
                        fun drawIntervals(snap: HistoricalChartSnapshot, alphaScale: Float) {
                            if (alphaScale <= 0.01f) return
                            val snapSpan = snap.spanInt.toFloat()
                            snap.parsedIntervals.forEach { [startMin, endMin, interval] ->
                                val x1 = ((startMin - snap.minMinute) / snapSpan).coerceIn(0f, 1f) * w
                                val x2 = maxOf(
                                    ((endMin - snap.minMinute) / snapSpan).coerceIn(0f, 1f) * w,
                                    x1 + 6.dp.toPx(),
                                ).coerceAtMost(w)
                                val bandColor = if (interval.type == RideAvailabilityIssueType.CONFIRMED_DOWN) {
                                    RedDown
                                } else {
                                    TempClosureCoral
                                }
                                drawRect(
                                    color = bandColor.copy(alpha = 0.24f * alphaScale),
                                    topLeft = Offset(x1, 0f),
                                    size = Size(x2 - x1, h),
                                )
                                drawRect(
                                    color = bandColor.copy(alpha = 0.90f * alphaScale),
                                    topLeft = Offset(x1, 0f),
                                    size = Size(x2 - x1, 3.dp.toPx()),
                                )
                            }
                        }

                        if (prevSnap != null && t < 0.999f) {
                            drawIntervals(prevSnap, 1f - t)
                            drawIntervals(currentSnapshot, t)
                        } else {
                            drawIntervals(currentSnapshot, 1f)
                        }

                        // 3. Curva dorada + degradado + puntos (morphing fluido o segmentos exactos finales)
                        if (prevSnap != null && t < 0.999f) {
                            val fromCurve = prevSnap.resampledCurve
                            val toCurve = currentSnapshot.resampledCurve

                            if (fromCurve.isNotEmpty() || toCurve.isNotEmpty()) {
                                val curveAlpha = when {
                                    fromCurve.isEmpty() -> t
                                    toCurve.isEmpty() -> 1f - t
                                    else -> 1f
                                }
                                val interpOffsets = buildList(MORPH_CURVE_POINTS) {
                                    for (i in 0 until MORPH_CURVE_POINTS) {
                                        val fp = fromCurve.getOrNull(i) ?: toCurve.getOrNull(i)?.copy(v = 0f) ?: continue
                                        val tp = toCurve.getOrNull(i) ?: fromCurve.getOrNull(i)?.copy(v = 0f) ?: continue
                                        val u = lerpFloat(fp.u, tp.u, t)
                                        val v = lerpFloat(fp.v, tp.v, t)
                                        add(Offset(u * w, h * (1f - v)))
                                    }
                                }
                                if (interpOffsets.size >= 2 && curveAlpha > 0.01f) {
                                    val linePath = Path().apply {
                                        moveTo(interpOffsets.first().x, interpOffsets.first().y)
                                        for (i in 1 until interpOffsets.size) {
                                            lineTo(interpOffsets[i].x, interpOffsets[i].y)
                                        }
                                    }
                                    val fillPath = Path().apply {
                                        addPath(linePath)
                                        lineTo(interpOffsets.last().x, h)
                                        lineTo(interpOffsets.first().x, h)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                GoldAccent.copy(alpha = 0.24f * curveAlpha),
                                                Color.Transparent,
                                            ),
                                        ),
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = GoldAccent.copy(alpha = curveAlpha),
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                            }

                            // Puntos dorados deslizándose fluidamente hacia su nueva disposición
                            val fromPts = prevSnap.allPoints
                            val toPts = currentSnapshot.allPoints
                            val maxDots = maxOf(fromPts.size, toPts.size)
                            if (maxDots > 0) {
                                val dotAlpha = when {
                                    fromPts.isEmpty() -> t
                                    toPts.isEmpty() -> 1f - t
                                    else -> 1f
                                }
                                val dotRadius = when {
                                    fromPts.isEmpty() -> lerpFloat(0.6f, 2.5f, t)
                                    toPts.isEmpty() -> lerpFloat(2.5f, 0.6f, t)
                                    else -> 2.5f
                                }.dp.toPx()

                                if (dotAlpha > 0.01f) {
                                    for (i in 0 until maxDots) {
                                        val fp = samplePointAtProportionalIndex(fromPts, i, maxDots)
                                            ?: samplePointAtProportionalIndex(toPts, i, maxDots)?.copy(v = 0f)
                                            ?: continue
                                        val tp = samplePointAtProportionalIndex(toPts, i, maxDots)
                                            ?: samplePointAtProportionalIndex(fromPts, i, maxDots)?.copy(v = 0f)
                                            ?: continue
                                        val u = lerpFloat(fp.u, tp.u, t)
                                        val v = lerpFloat(fp.v, tp.v, t)
                                        drawCircle(
                                            color = GoldAccent.copy(alpha = dotAlpha),
                                            radius = dotRadius,
                                            center = Offset(u * w, h * (1f - v)),
                                        )
                                    }
                                }
                            }
                        } else {
                            // Estado estable: segmentos reales respetando cortes sobre paradas
                            currentSnapshot.segments.forEach { seg ->
                                val offsets = seg.map { Offset(it.u * w, h * (1f - it.v)) }
                                if (offsets.size == 1) {
                                    drawCircle(
                                        color = GoldAccent,
                                        radius = 3.5.dp.toPx(),
                                        center = offsets.first(),
                                    )
                                } else if (offsets.size >= 2) {
                                    val linePath = Path().apply {
                                        moveTo(offsets.first().x, offsets.first().y)
                                        for (i in 1 until offsets.size) {
                                            lineTo(offsets[i].x, offsets[i].y)
                                        }
                                    }
                                    val fillPath = Path().apply {
                                        addPath(linePath)
                                        lineTo(offsets.last().x, h)
                                        lineTo(offsets.first().x, h)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(GoldAccent.copy(alpha = 0.24f), Color.Transparent),
                                        ),
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = GoldAccent,
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                    offsets.forEach { pt ->
                                        drawCircle(
                                            color = GoldAccent,
                                            radius = 2.5.dp.toPx(),
                                            center = pt,
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Línea base del eje X y marcas horarias
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, h),
                            end = Offset(w, h),
                            strokeWidth = 1.dp.toPx(),
                        )
                        val [minorStep, majorStep] = when {
                            currentSnapshot.spanInt <= 240 -> 15 to 60
                            currentSnapshot.spanInt <= 780 -> 30 to 60
                            else -> 60 to 120
                        }
                        val majorTickH = 5.dp.toPx()
                        val minorTickH = 2.5.dp.toPx()
                        var tickMin = minMinute
                        while (tickMin <= maxMinute) {
                            val x = ((tickMin - minMinute) / spanMin).coerceIn(0f, 1f) * w
                            val isMajor = (tickMin - minMinute) % majorStep == 0
                            drawLine(
                                color = Color.White.copy(alpha = if (isMajor) 0.34f else 0.14f),
                                start = Offset(x, h),
                                end = Offset(x, h - if (isMajor) majorTickH else minorTickH),
                                strokeWidth = 1.dp.toPx(),
                            )
                            tickMin += minorStep
                        }

                        // 5. Guía vertical de selección interactiva
                        selectedMinute?.let { selMin ->
                            val sx = ((selMin - minMinute) / spanMin).coerceIn(0f, 1f) * w
                            drawLine(
                                color = GoldAccent.copy(alpha = 0.7f),
                                start = Offset(sx, 0f),
                                end = Offset(sx, h),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                        }
                    }

                    // Aviso discreto sobre el propio recuadro fijo si ese día (>30d) no hubo datos para esta atracción
                    if (emptyOverlayAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 12.dp)
                                .graphicsLayer { alpha = emptyOverlayAlpha },
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventBusy,
                                contentDescription = null,
                                tint = SlateClosed,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = TranslationProvider.translate("RIDE_DETAIL_PAST_DAY_EMPTY", currentLang),
                                fontFamily = Outfit,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Etiquetas fijas del eje X con Crossfade sutil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Crossfade(
                    targetState = if (currentSnapshot.hasVisualData) formatMinutesToHHmm(minMinute) else "--:--",
                    animationSpec = tween(220),
                    label = "xAxisStart",
                ) { lbl ->
                    Text(lbl, fontFamily = Outfit, fontSize = 10.sp, color = TextMuted)
                }
                Crossfade(
                    targetState = if (currentSnapshot.hasVisualData) formatMinutesToHHmm(midMinute) else "",
                    animationSpec = tween(220),
                    label = "xAxisMid",
                ) { lbl ->
                    Text(lbl, fontFamily = Outfit, fontSize = 10.sp, color = TextMuted)
                }
                Crossfade(
                    targetState = if (currentSnapshot.hasVisualData) formatMinutesToHHmm(maxMinute) else "--:--",
                    animationSpec = tween(220),
                    label = "xAxisEnd",
                ) { lbl ->
                    Text(lbl, fontFamily = Outfit, fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }
}

private fun buildHistoricalChartSnapshot(
    dateKey: String,
    summary: RideAvailabilitySummary?,
): HistoricalChartSnapshot {
    if (summary == null) {
        return HistoricalChartSnapshot(
            dateKey = dateKey,
            parsedSamples = emptyList(),
            parsedIntervals = emptyList(),
            minMinute = 10 * 60,
            maxMinute = 20 * 60,
            spanInt = 10 * 60,
            maxWait = 60,
            segments = emptyList(),
            allPoints = emptyList(),
            resampledCurve = emptyList(),
        )
    }

    val parsedSamples = summary.samples.mapNotNull { s ->
        val m = parseHHmmToMinutes(s.time) ?: return@mapNotNull null
        m to s
    }.sortedBy { it.first }

    val parsedIntervals = summary.intervals.mapNotNull { iv ->
        val start = parseHHmmToMinutes(iv.startTime) ?: return@mapNotNull null
        val rawEnd = parseHHmmToMinutes(iv.endTime) ?: (start + iv.estimatedMinutes)
        val end = if (rawEnd <= start) start + iv.estimatedMinutes.coerceAtLeast(15) else rawEnd
        Triple(start, end, iv)
    }

    val visibleMinutes = buildList {
        parsedSamples.forEach { [minute, sample] ->
            if ((sample.status == RideSampleStatus.OPERATING && sample.waitTime != null) ||
                sample.status == RideSampleStatus.DOWN
            ) {
                add(minute)
            }
        }
        parsedIntervals.forEach { add(it.first); add(it.second) }
    }
    val allMinutes = visibleMinutes.ifEmpty { parsedSamples.map { it.first } }
    if (allMinutes.isEmpty()) {
        return HistoricalChartSnapshot(
            dateKey = dateKey,
            parsedSamples = emptyList(),
            parsedIntervals = emptyList(),
            minMinute = 10 * 60,
            maxMinute = 20 * 60,
            spanInt = 10 * 60,
            maxWait = 60,
            segments = emptyList(),
            allPoints = emptyList(),
            resampledCurve = emptyList(),
        )
    }

    val minMinute = (allMinutes.min() / 60) * 60
    val maxMinute = maxOf(((allMinutes.max() + 59) / 60) * 60, minMinute + 120)
    val spanInt = (maxMinute - minMinute).coerceAtLeast(60)
    val spanMin = spanInt.toFloat()

    val peakReal = parsedSamples.mapNotNull { it.second.waitTime }.maxOrNull() ?: 0
    val rawMax = maxOf(peakReal, 25)
    val maxWait = (ceil(rawMax / 15.0).toInt() * 15).coerceAtLeast(30)

    val segments = mutableListOf<MutableList<NormalizedChartPoint>>()
    var currentSegment = mutableListOf<NormalizedChartPoint>()
    val allPoints = mutableListOf<NormalizedChartPoint>()

    parsedSamples.forEach { [minute, sample] ->
        if (sample.status == RideSampleStatus.OPERATING && sample.waitTime != null) {
            val pt = NormalizedChartPoint(
                u = ((minute - minMinute) / spanMin).coerceIn(0f, 1f),
                v = (sample.waitTime.coerceIn(0, maxWait) / maxWait.toFloat()),
            )
            currentSegment.add(pt)
            allPoints.add(pt)
        } else if (currentSegment.isNotEmpty()) {
            segments.add(currentSegment)
            currentSegment = mutableListOf()
        }
    }
    if (currentSegment.isNotEmpty()) {
        segments.add(currentSegment)
    }

    val resampledCurve = resamplePolylineNormalized(allPoints)

    return HistoricalChartSnapshot(
        dateKey = dateKey,
        parsedSamples = parsedSamples,
        parsedIntervals = parsedIntervals,
        minMinute = minMinute,
        maxMinute = maxMinute,
        spanInt = spanInt,
        maxWait = maxWait,
        segments = segments,
        allPoints = allPoints,
        resampledCurve = resampledCurve,
    )
}

private fun resamplePolylineNormalized(
    points: List<NormalizedChartPoint>,
): List<NormalizedChartPoint> {
    if (points.isEmpty()) return emptyList()
    if (points.size == 1) return List(MORPH_CURVE_POINTS) { points.first() }

    val startU = points.first().u
    val endU = points.last().u
    if (endU <= startU) return List(MORPH_CURVE_POINTS) { points.first() }

    val out = ArrayList<NormalizedChartPoint>(MORPH_CURVE_POINTS)
    var segIdx = 0
    for (i in 0 until MORPH_CURVE_POINTS) {
        val frac = i.toFloat() / (MORPH_CURVE_POINTS - 1).toFloat()
        val u = lerpFloat(startU, endU, frac)
        while (segIdx < points.lastIndex - 1 && points[segIdx + 1].u < u) {
            segIdx++
        }
        val a = points[segIdx]
        val b = points[(segIdx + 1).coerceAtMost(points.lastIndex)]
        val du = (b.u - a.u)
        val localT = if (du > 1e-5f) ((u - a.u) / du).coerceIn(0f, 1f) else 0f
        out.add(NormalizedChartPoint(u = u, v = lerpFloat(a.v, b.v, localT)))
    }
    return out
}

private fun samplePointAtProportionalIndex(
    points: List<NormalizedChartPoint>,
    index: Int,
    totalSlots: Int,
): NormalizedChartPoint? {
    if (points.isEmpty()) return null
    if (points.size == 1 || totalSlots <= 1) return points.first()
    val mapped = ((index.toFloat() / (totalSlots - 1).toFloat()) * points.lastIndex.toFloat())
        .roundToInt()
        .coerceIn(0, points.lastIndex)
    return points[mapped]
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Calendario modal a pasado con estética Queue Hub (idéntica a Cuenta Atrás) pero selección directa:
 * al pulsar un día habilitado, muestra confirmación visual breve, precarga el día en paralelo y cierra
 * automáticamente sin botones extra de Cancelar/Aceptar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoricalDatePickerSheet(
    initialDateIso: String,
    availablePastDates: List<String>,
    currentLang: AppLanguage,
    onDismissRequest: () -> Unit,
    onPreloadDate: (String) -> Unit,
    onDateSelected: (String) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    var isClosing by remember { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "histDatePickerAlpha",
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 90f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "histDatePickerTranslationY",
    )

    fun animateAndDismiss(afterClose: () -> Unit = onDismissRequest) {
        if (isClosing) return
        scope.launch {
            isClosing = true
            delay(80.milliseconds)
            sheetState.hide()
            delay(120.milliseconds)
            afterClose()
        }
    }

    val enabledDatesSet = remember(availablePastDates) { availablePastDates.toHashSet() }
    val enabledYearsSet = remember(availablePastDates) {
        availablePastDates.mapNotNull { it.take(4).toIntOrNull() }.toHashSet()
    }
    val initialMillis = remember(initialDateIso) {
        CountdownCalculator.isoToUtcMidnightMillis(initialDateIso)
    }

    val yearRange = remember(enabledYearsSet) {
        val minY = enabledYearsSet.minOrNull() ?: 2026
        val maxY = enabledYearsSet.maxOrNull() ?: minY
        minY..maxY
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        initialDisplayedMonthMillis = initialMillis,
        yearRange = yearRange,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val iso = CountdownCalculator.utcMillisToIso(utcTimeMillis)
                return enabledDatesSet.contains(iso)
            }

            override fun isSelectableYear(year: Int): Boolean {
                return enabledYearsSet.isEmpty() || enabledYearsSet.contains(year)
            }
        },
    )

    // Selección directa al tocar un día distinto del inicial:
    // precarga en paralelo + ~120ms de feedback visual dorado + cierre suave.
    LaunchedEffect(datePickerState.selectedDateMillis) {
        val pickedMillis = datePickerState.selectedDateMillis ?: return@LaunchedEffect
        if (pickedMillis == initialMillis) return@LaunchedEffect
        val pickedIso = CountdownCalculator.utcMillisToIso(pickedMillis)
        if (!enabledDatesSet.contains(pickedIso)) return@LaunchedEffect
        onPreloadDate(pickedIso)
        delay(120.milliseconds)
        animateAndDismiss { onDateSelected(pickedIso) }
    }

    val previewSelectedIso = remember(datePickerState.selectedDateMillis, initialDateIso) {
        datePickerState.selectedDateMillis?.let { CountdownCalculator.utcMillisToIso(it) } ?: initialDateIso
    }
    val previewFormattedDate = remember(previewSelectedIso, currentLang) {
        CountdownCalculator.formatDisplayDate(previewSelectedIso, currentLang, shortMonth = false)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.85f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SheetBgColor)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    }
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                )

                Text(
                    text = TranslationProvider.translate("RIDE_DETAIL_SELECT_PAST_DATE", currentLang),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = GoldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 44.dp, vertical = 4.dp),
                )

                QueueHubDecoratedDivider(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = CardBgColor,
                    contentColor = GoldAccent,
                ) {
                    MaterialTheme(
                        colorScheme = darkColorScheme(
                            primary = GoldAccent,
                            onPrimary = Color.Black,
                            surface = CardBgColor,
                            onSurface = Color.White,
                            surfaceVariant = CardSubtleBgColor,
                            onSurfaceVariant = Color(0xFFE6E1E5),
                            outlineVariant = Color.White.copy(alpha = 0.08f),
                        ),
                        typography = MaterialTheme.typography,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides GoldAccent) {
                            DatePicker(
                                state = datePickerState,
                                title = null,
                                headline = {
                                    Text(
                                        text = previewFormattedDate,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 8.dp),
                                    )
                                },
                                showModeToggle = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = DatePickerDefaults.colors(
                                    containerColor = CardBgColor,
                                    headlineContentColor = GoldAccent,
                                    navigationContentColor = GoldAccent,
                                    weekdayContentColor = GoldAccent.copy(alpha = 0.85f),
                                    subheadContentColor = Color.White,
                                    yearContentColor = Color.White,
                                    currentYearContentColor = GoldAccent,
                                    selectedYearContentColor = Color.Black,
                                    selectedYearContainerColor = GoldAccent,
                                    dayContentColor = Color.White,
                                    disabledDayContentColor = Color.White.copy(alpha = 0.22f),
                                    selectedDayContentColor = Color.Black,
                                    selectedDayContainerColor = GoldAccent,
                                    todayContentColor = GoldAccent,
                                    todayDateBorderColor = GoldAccent.copy(alpha = 0.45f),
                                    dividerColor = Color.White.copy(alpha = 0.08f),
                                ),
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SheetBgColor, CircleShape)
                    .border(1.5.dp, GoldAccent, CircleShape)
                    .clickable { animateAndDismiss() }
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = TranslationProvider.translate("CERRAR", currentLang).ifBlank { "Cerrar" },
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatHistoricalDateHeaderLabel(
    isoDate: String,
    todayDate: String,
    lang: AppLanguage,
): String {
    val utcMillis = CountdownCalculator.isoToUtcMidnightMillis(isoDate) ?: return isoDate
    val locale = Locale.forLanguageTag(lang.code)
    val sameYear = isoDate.length >= 4 && todayDate.length >= 4 && isoDate.take(4) == todayDate.take(4)
    val pattern = when (lang) {
        AppLanguage.ES, AppLanguage.PT -> if (sameYear) "EEEE, d 'de' MMMM" else "EEEE, d 'de' MMMM 'de' yyyy"
        AppLanguage.DE -> if (sameYear) "EEEE, d'.' MMMM" else "EEEE, d'.' MMMM yyyy"
        else -> if (sameYear) "EEEE, d MMMM" else "EEEE, d MMMM yyyy"
    }
    return try {
        val sdf = SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val formatted = sdf.format(utcMillis)
        formatted.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
    } catch (_: Exception) {
        isoDate
    }
}
