package com.ljcf.queuehub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.ljcf.queuehub.data.RideAvailabilityIssueType
import com.ljcf.queuehub.data.RideAvailabilitySummary
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.ui.theme.Outfit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Duration.Companion.milliseconds

/**
 * Tarjeta modal independiente para consultar la evolución, KPIs y paradas de días anteriores
 * de una atracción, con selector direccional `< Fecha >` estilo Shows y calendario a pasado
 * con selección directa de un solo toque.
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

    val sortedDates = remember(availablePastDates) { availablePastDates.distinct().sorted() }
    var selectedDate by remember(sortedDates) { mutableStateOf(sortedDates.last()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val loadedSummaries = remember(park.id, ride.name) {
        mutableStateMapOf<String, RideAvailabilitySummary>()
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
                                            initialOffsetX = { width -> width },
                                        ) + fadeIn(tween(300))) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                                targetOffsetX = { width -> -width },
                                            ) + fadeOut(tween(300)))
                                    } else {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            initialOffsetX = { width -> -width },
                                        ) + fadeIn(tween(300))) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                                targetOffsetX = { width -> width },
                                            ) + fadeOut(tween(300)))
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

                // Contenido del día seleccionado con transición lateral direccional sincronizada
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    AnimatedContent(
                        targetState = selectedDate,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                    initialOffsetX = { width -> width },
                                ) + fadeIn(tween(300))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        targetOffsetX = { width -> -width },
                                    ) + fadeOut(tween(300)))
                            } else {
                                (slideInHorizontally(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                    initialOffsetX = { width -> -width },
                                ) + fadeIn(tween(300))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        targetOffsetX = { width -> width },
                                    ) + fadeOut(tween(300)))
                            }
                        },
                        label = "historicalContentDateTransition",
                    ) { activeDate ->
                        val summary = loadedSummaries[activeDate]
                        Crossfade(
                            targetState = summary,
                            animationSpec = tween(durationMillis = 200),
                            label = "historicalDayLoadCrossfade",
                        ) { resolvedSummary ->
                            when {
                                resolvedSummary == null -> {
                                    DetailSectionCard {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 36.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = GoldAccent,
                                            )
                                            Text(
                                                text = TranslationProvider.translate("RIDE_DETAIL_PAST_DAY_LOADING", currentLang),
                                                fontFamily = Outfit,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }

                                !resolvedSummary.hasChartData() && resolvedSummary.operatingSamplesCount == 0 -> {
                                    DetailSectionCard {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 26.dp, horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EventBusy,
                                                contentDescription = null,
                                                tint = SlateClosed,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = TranslationProvider.translate("RIDE_DETAIL_PAST_DAY_EMPTY", currentLang),
                                                fontFamily = Outfit,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = TextSecondary,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    HistoricalDayMetricsCard(
                                        summary = resolvedSummary,
                                        minSuffix = minSuffix,
                                        currentLang = currentLang,
                                    )
                                }
                            }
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
private fun HistoricalDayMetricsCard(
    summary: RideAvailabilitySummary,
    minSuffix: String,
    currentLang: AppLanguage,
) {
    val availPct = summary.availabilityPercentage
    val availColor = when {
        availPct == null -> TextMuted
        availPct >= 90 -> GreenOk
        availPct >= 70 -> AmberWarn
        else -> RedDownText
    }
    val availStopsSub: Pair<String, Color>? = if (availPct != null) {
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

    DetailSectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KpiMiniTile(
                label = TranslationProvider.translate("RIDE_DETAIL_MIN_DAY", currentLang),
                value = summary.minWaitToday?.let { "$it $minSuffix" } ?: "--",
                subLabel = summary.minWaitTimeToday,
                valueColor = if (summary.minWaitToday != null) GreenOk else TextMuted,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            KpiMiniTile(
                label = TranslationProvider.translate("RIDE_DETAIL_AVG_DAY", currentLang),
                value = summary.avgWaitToday?.let { "$it $minSuffix" } ?: "--",
                subLabel = if (summary.avgWaitToday != null) {
                    TranslationProvider.translate("RIDE_DETAIL_DAY_SUBLABEL", currentLang)
                } else {
                    null
                },
                valueColor = if (summary.avgWaitToday != null) GoldAccent else TextMuted,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            KpiMiniTile(
                label = TranslationProvider.translate("RIDE_DETAIL_MAX_DAY", currentLang),
                value = summary.maxWaitToday?.let { "$it $minSuffix" } ?: "--",
                subLabel = summary.maxWaitTimeToday,
                valueColor = if (summary.maxWaitToday != null) AmberWarn else TextMuted,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            KpiMiniTile(
                label = TranslationProvider.translate("RIDE_DETAIL_AVAILABILITY_PCT", currentLang),
                value = availPct?.let { "$it%" } ?: "--",
                subLabel = availStopsSub?.first,
                subLabelColor = availStopsSub?.second ?: TextSecondary.copy(alpha = 0.85f),
                valueColor = availColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        if (summary.hasChartData()) {
            RideWaitEvolutionChart(
                samples = summary.samples,
                intervals = summary.intervals,
                forecastPoints = emptyList(),
                currentLang = currentLang,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (summary.samples.any { it.waitTime != null }) {
                    ChartLegendDot(
                        color = GoldAccent,
                        label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_REAL", currentLang),
                    )
                }
                if (summary.intervals.any { it.type == RideAvailabilityIssueType.CONFIRMED_DOWN }) {
                    ChartLegendDot(
                        color = RedDown,
                        label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_DOWN", currentLang),
                    )
                }
                if (summary.intervals.any { it.type == RideAvailabilityIssueType.TEMP_CLOSURE }) {
                    ChartLegendDot(
                        color = TempClosureCoral,
                        label = TranslationProvider.translate("RIDE_DETAIL_LEGEND_TEMP_CLOSED", currentLang),
                    )
                }
            }
        }

        if (summary.intervals.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                summary.intervals.forEach { interval ->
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
        } else if (summary.operatingSamplesCount > 0) {
            Row(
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
    }
}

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
