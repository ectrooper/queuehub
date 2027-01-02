package com.ljcf.queuehub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ljcf.queuehub.R
import com.ljcf.queuehub.ScrollableContentWithIndicators
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.AttractionDetailBundle
import com.ljcf.queuehub.data.AttractionDetailRepository
import com.ljcf.queuehub.data.AttractionGoogleRating
import com.ljcf.queuehub.data.AttractionSpecs
import com.ljcf.queuehub.data.AttractionTechnicalStats
import com.ljcf.queuehub.data.AttractionTrainInfo
import com.ljcf.queuehub.data.BestVisitSlot
import com.ljcf.queuehub.data.CurrentStopNotice
import com.ljcf.queuehub.data.HourlyForecastPoint
import com.ljcf.queuehub.data.LongTermReliabilitySource
import com.ljcf.queuehub.data.LongTermReliabilitySummary
import com.ljcf.queuehub.data.ParkFanAttractionStats
import com.ljcf.queuehub.data.ParkScheduleDay
import com.ljcf.queuehub.data.Reliability30dSummary
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.RideAvailabilityInterval
import com.ljcf.queuehub.data.RideAvailabilityIssueType
import com.ljcf.queuehub.data.RideAvailabilitySummary
import com.ljcf.queuehub.data.RideDailySample
import com.ljcf.queuehub.data.RideFilterHelper
import com.ljcf.queuehub.data.RideSampleStatus
import com.ljcf.queuehub.data.RideStatus
import com.ljcf.queuehub.data.RideWaitTrend
import com.ljcf.queuehub.data.RopeDropAdvice
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TypicalWaitsSummary
import com.ljcf.queuehub.data.extractTodayClosingTimeHHmm
import com.ljcf.queuehub.data.formatParkLocalDate
import com.ljcf.queuehub.data.parseHHmmToMinutes
import com.ljcf.queuehub.data.parseIsoToLocalDateTime
import com.ljcf.queuehub.data.simplifyRideName
import com.ljcf.queuehub.ui.theme.Outfit
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

internal val SheetBgColor = Color(0xFF131524)
internal val CardBgColor = Color(0xFF1C1E30)
internal val CardSubtleBgColor = Color(0xFF23263B)
internal val CardBorderColor = Color.White.copy(alpha = 0.08f)
internal val GoldAccent = Color(0xFFFFD54F)
internal val CyanAccent = Color(0xFF4DD0E1)
internal val GreenOk = Color(0xFF66BB6A)
internal val AmberWarn = Color(0xFFFFCA68)
internal val TempClosureCoral = Color(0xFFFF7043)
internal val RedDown = Color(0xFFEF5350)
internal val RedDownText = Color(0xFFFF8A80)
internal val SlateClosed = Color(0xFFB0BEC5)
internal val TextPrimary = Color.White
internal val TextSecondary = Color(0xFFD6DBEE)
internal val TextMuted = Color(0xFFB4BCD6)

private const val WIKIMEDIA_USER_AGENT = "QueueHub/2.2 (Android; AttractionDetail)"

private fun tr(key: String, lang: AppLanguage): String = TranslationProvider.translate(key, lang)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttractionDetailBottomSheet(
    onDismissRequest: () -> Unit,
    park: ThemePark,
    ride: Ride,
    currentLang: AppLanguage,
    onCreateAlert: (Ride) -> Unit,
    onViewOnMap: (Ride) -> Unit,
    isParkOpen: Boolean? = null,
    parkSchedule: List<ParkScheduleDay> = emptyList(),
    initialBundle: AttractionDetailBundle? = null,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val context = LocalContext.current
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    var bundle by remember(park.id, ride.name, initialBundle) {
        mutableStateOf(
            initialBundle ?: AttractionDetailBundle(
                parkTodayDate = formatParkLocalDate(park.timeZone),
                isLoading = true,
            )
        )
    }
    var showHistoricalDaysSheet by remember(park.id, ride.name) { mutableStateOf(false) }

    LaunchedEffect(park.id, ride.name, ride.waitTime, ride.status, ride.lastUpdated, isParkOpen, initialBundle) {
        if (initialBundle != null) {
            bundle = initialBundle
            return@LaunchedEffect
        }
        val todayDate = formatParkLocalDate(park.timeZone)
        val closingHHmm = extractTodayClosingTimeHHmm(parkSchedule, todayDate, park.timeZone)
        bundle = bundle.copy(isLoading = true)
        bundle = try {
            AttractionDetailRepository.instance.loadAttractionDetail(
                park = park,
                ride = ride,
                context = context,
                isParkOpen = isParkOpen,
                parkClosingTimeHHmm = closingHHmm,
            )
        } catch (_: Exception) {
            bundle.copy(isLoading = false)
        }
    }

    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "attractionOverscroll",
    )

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y < 0f) {
                    overscrollOffset = (overscrollOffset + available.y * 0.1f).coerceAtLeast(-56f)
                    return Offset(0f, available.y)
                }
                if (available.y > 0f) {
                    if (overscrollOffset < 0f) {
                        overscrollOffset = (overscrollOffset + available.y).coerceAtMost(0f)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                overscrollOffset = 0f
                return if (available.y < 0f) available else Velocity.Zero
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.62f),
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
            AttractionDetailSheetContent(
                park = park,
                ride = ride,
                bundle = bundle,
                currentLang = currentLang,
                onCreateAlert = { onCreateAlert(ride) },
                onViewOnMap = { onViewOnMap(ride) },
                onOpenHistoricalDays = if (bundle.availablePastDates.isNotEmpty()) {
                    { showHistoricalDaysSheet = true }
                } else {
                    null
                },
                isParkOpen = isParkOpen,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.88f)
                    .graphicsLayer { translationY = animatedOverscroll }
                    .nestedScroll(nestedScrollConnection),
            )

            // Botón flotante circular de cerrar (X) idéntico a ParkStatisticsBottomSheet y el resto de tarjetas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SheetBgColor, CircleShape)
                    .border(1.5.dp, GoldAccent, CircleShape)
                    .clickable {
                        scope.launch {
                            sheetState.hide()
                            onDismissRequest()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = tr("CERRAR", currentLang).ifBlank { "Cerrar" },
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }

    if (showHistoricalDaysSheet && bundle.availablePastDates.isNotEmpty()) {
        AttractionHistoricalDaysSheet(
            park = park,
            ride = ride,
            rideTitle = remember(ride.name, park) { simplifyRideName(ride.name, park) },
            specs = bundle.specs,
            availablePastDates = bundle.availablePastDates,
            todayDate = bundle.parkTodayDate.ifBlank { formatParkLocalDate(park.timeZone) },
            currentLang = currentLang,
            onDismissRequest = { showHistoricalDaysSheet = false },
        )
    }
}

@Composable
internal fun AttractionDetailSheetContent(
    park: ThemePark,
    ride: Ride,
    bundle: AttractionDetailBundle,
    currentLang: AppLanguage,
    onCreateAlert: () -> Unit,
    onViewOnMap: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHistoricalDays: (() -> Unit)? = null,
    isParkOpen: Boolean? = null,
    defaultSpecsExpanded: Boolean = false,
    initialHeaderCollapseFraction: Float = 0f,
) {
    val scrollState = rememberScrollState()
    val collapseState = remember(park.id, ride.name, initialHeaderCollapseFraction) {
        SheetHeaderCollapseState(initialFraction = initialHeaderCollapseFraction)
    }
    val isPreview = LocalInspectionMode.current
    val cleanTitle = remember(ride.name, park) { simplifyRideName(ride.name, park) }
    val categoryInfo = remember(ride.name, park, bundle.specs?.category, currentLang, isPreview) {
        resolveRideCategoryVisual(ride.name, park, bundle.specs?.category, currentLang, isPreview)
    }

    val imageUrl = bundle.specs?.imageUrl?.takeIf { it.isNotBlank() }
    var imageLoadFailed by remember(imageUrl) { mutableStateOf(false) }
    val showHeroImage = imageUrl != null && !imageLoadFailed

    val localForecastPoints = remember(bundle.parkFanStats?.hourlyForecast, park.timeZone, bundle.parkTodayDate) {
        mapForecastPointsToParkLocal(
            points = bundle.parkFanStats?.hourlyForecast.orEmpty(),
            parkTimeZoneId = park.timeZone,
            todayDate = bundle.parkTodayDate,
        )
    }

    val headerCollapseConnection = rememberSheetHeaderCollapseConnection(
        scrollState = scrollState,
        collapseState = collapseState,
    )

    // Permite hacer scroll también arrastrando directamente sobre la cabecera fija/foto
    val headerScrollableState = rememberScrollableState { delta ->
        if (delta == 0f) 0f else -scrollState.dispatchRawDelta(-delta)
    }

    val specs = bundle.specs
    val filterHeightSpecs = remember(park, ride.name, isPreview) {
        if (isPreview) null else RideFilterHelper.getRideSpecs(park, ride.name)
    }
    val hasCoasterSpecs = specs != null && specs.hasTechnicalContent()
    val hasFilterHeightData = filterHeightSpecs != null && (
        filterHeightSpecs.minAcc > 0 ||
            filterHeightSpecs.minSolo > 0 ||
            filterHeightSpecs.max != null
        )
    val hasSpecsCard = hasCoasterSpecs || hasFilterHeightData
    val resolvedArea = bundle.resolvedArea
        ?: filterHeightSpecs?.zone?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(SheetBgColor)
            .nestedScroll(headerCollapseConnection),
    ) {
        // 1. Cabecera colapsable y fija al llegar arriba (nombre + espera + tendencia + valoración)
        AttractionHeaderSection(
            title = cleanTitle,
            area = resolvedArea,
            category = categoryInfo,
            showCategoryAndAreaChips = !hasSpecsCard,
            park = park,
            ride = ride,
            trend = bundle.availability.trend,
            googleRating = bundle.googleRating,
            imageUrl = if (showHeroImage) imageUrl else null,
            currentLang = currentLang,
            onImageError = { imageLoadFailed = true },
            collapseState = collapseState,
            modifier = Modifier
                .fillMaxWidth()
                .scrollable(
                    state = headerScrollableState,
                    orientation = Orientation.Vertical,
                ),
        )

        // Cuerpo desplazable por debajo de la cabecera fija
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
        ) {
            ScrollableContentWithIndicators(
                scrollState = scrollState,
                horizontalPadding = 0.dp,
                topIndicatorPadding = 6.dp,
                bottomIndicatorPadding = 10.dp,
                endIndicatorPadding = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val stopNotice = bundle.availability.currentStopNotice
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (stopNotice != null) 2.dp else 6.dp,
                            bottom = 24.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Aviso honesto de "Parada/Cerrada desde..." cuando la atracción no opera
                    if (stopNotice != null) {
                        StopSinceNoticeBanner(
                            notice = stopNotice,
                            currentLang = currentLang,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // 2. Barra rápida de acciones (Crear alerta · Ver en mapa)
                    QuickActionsRow(
                        currentLang = currentLang,
                        onCreateAlert = onCreateAlert,
                        onViewOnMap = onViewOnMap,
                    )

                    if (bundle.isLoading) {
                        LoadingIndicatorCard(currentLang = currentLang)
                    }

                    // 3. Ficha técnica unificada (identidad + métricas clave + expansor "Ver más datos")
                    if (hasSpecsCard) {
                        TechnicalSpecsCard(
                            specs = specs,
                            filterHeightSpecs = filterHeightSpecs,
                            rideKey = ride.name,
                            category = categoryInfo,
                            area = resolvedArea,
                            currentLang = currentLang,
                            initialExpanded = defaultSpecsExpanded,
                        )
                    }

                    // 4. Evolución de hoy y Disponibilidad
                    val isInactiveAllDay = (
                        ride.status == RideStatus.NOT_OPERATING ||
                            ride.status == RideStatus.CLOSED_TODAY ||
                            ride.status == RideStatus.REFURBISHMENT
                        ) && bundle.availability.operatingSamplesCount == 0
                    val visibleForecastPoints = if (isInactiveAllDay) emptyList() else localForecastPoints
                    val resolvedReliability30d = bundle.mergedReliability30d
                    val resolvedLongTermReliability = bundle.longTermReliability
                    val showAvailabilityCard = !bundle.isLoading ||
                        bundle.availability.hasChartData() ||
                        visibleForecastPoints.isNotEmpty() ||
                        (resolvedReliability30d?.hasMeaningfulData() == true) ||
                        (resolvedLongTermReliability?.hasMeaningfulData() == true) ||
                        bundle.availablePastDates.isNotEmpty()
                    if (showAvailabilityCard) {
                        AvailabilityAndChartCard(
                            rideTitle = cleanTitle,
                            rideStatus = ride.status,
                            isParkOpen = isParkOpen,
                            availability = bundle.availability,
                            forecastPoints = visibleForecastPoints,
                            reliability30d = resolvedReliability30d,
                            longTermReliability = resolvedLongTermReliability,
                            onOpenHistoricalDays = onOpenHistoricalDays,
                            currentLang = currentLang,
                        )
                    }

                    // 5. Cuándo subir hoy (park.fan)
                    val parkFanStats = bundle.parkFanStats
                    val showWhenToRideCard = parkFanStats != null && (
                        if (isInactiveAllDay) {
                            parkFanStats.typicalWaits?.hasAnyValue() == true
                        } else {
                            parkFanStats.hasRecommendations()
                        }
                        )
                    if (showWhenToRideCard) {
                        WhenToRideCard(
                            stats = parkFanStats,
                            parkTimeZoneId = park.timeZone,
                            currentLang = currentLang,
                            hideTodayTips = isInactiveAllDay,
                        )
                    }

                    // 6. Estado vacío elegante (solo estado en vivo)
                    if (!bundle.isLoading && !hasSpecsCard && !showAvailabilityCard && !bundle.hasAnyExtraContent) {
                        EmptyAttractionInfoCard(currentLang = currentLang)
                    }

                    // 7. Pie de atribución dinámico (solo fuentes efectivamente mostradas)
                    DynamicAttributionFooter(
                        bundle = bundle,
                        imageShown = showHeroImage,
                        currentLang = currentLang,
                    )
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
                            colors = listOf(SheetBgColor, Color.Transparent),
                        )
                    ),
            )
        }
    }
}

// =========================================================================
// 1. CABECERA HERO / COMPACTA + ESTADO EN VIVO
// =========================================================================

private data class RideCategoryVisual(
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
)

private fun resolveRideCategoryVisual(
    rideName: String,
    park: ThemePark,
    specCategory: String?,
    lang: AppLanguage,
    isPreview: Boolean = false,
): RideCategoryVisual {
    val cat = specCategory?.lowercase(Locale.ROOT)?.trim().orEmpty()
    return when {
        cat.contains("coaster") || isCoasterRide(rideName) -> RideCategoryVisual(
            label = tr("RIDE_CAT_COASTER", lang),
            icon = Icons.Rounded.Speed,
            accentColor = GoldAccent,
            gradientStart = Color(0xFF2B2446),
            gradientEnd = Color(0xFF171A2F),
        )
        cat.contains("water") || isWaterRide(rideName, if (isPreview) null else park) -> RideCategoryVisual(
            label = tr("RIDE_CAT_WATER", lang),
            icon = Icons.Rounded.WaterDrop,
            accentColor = CyanAccent,
            gradientStart = Color(0xFF17354A),
            gradientEnd = Color(0xFF151B30),
        )
        cat.contains("terror") || cat.contains("haunt") || isTerrorPassage(rideName, park) -> RideCategoryVisual(
            label = tr("RIDE_CAT_TERROR", lang),
            icon = Icons.Rounded.WarningAmber,
            accentColor = Color(0xFFFF8A65),
            gradientStart = Color(0xFF3A1D2B),
            gradientEnd = Color(0xFF17182B),
        )
        cat.contains("dark") -> RideCategoryVisual(
            label = tr("RIDE_CAT_DARK_RIDE", lang),
            icon = Icons.Rounded.NightsStay,
            accentColor = Color(0xFFB39DDB),
            gradientStart = Color(0xFF271F44),
            gradientEnd = Color(0xFF16182C),
        )
        cat.contains("thrill") || cat.contains("drop") || cat.contains("tower") -> RideCategoryVisual(
            label = tr("RIDE_CAT_THRILL", lang),
            icon = Icons.Rounded.Speed,
            accentColor = Color(0xFFFFB74D),
            gradientStart = Color(0xFF362439),
            gradientEnd = Color(0xFF17192D),
        )
        else -> RideCategoryVisual(
            label = tr("RIDE_CAT_FAMILY", lang),
            icon = Icons.Rounded.Route,
            accentColor = Color(0xFF81C784),
            gradientStart = Color(0xFF1E2D3B),
            gradientEnd = Color(0xFF16192C),
        )
    }
}

internal class SheetHeaderCollapseState(initialFraction: Float = 0f) {
    var collapsePx by mutableFloatStateOf(0f)
    var maxCollapsePx: Float = 0f
    private val initialFraction: Float = initialFraction.coerceIn(0f, 1f)
    private var initialApplied: Boolean = initialFraction <= 0f

    fun resolvedCollapsePx(maxPx: Float): Float {
        maxCollapsePx = maxPx.coerceAtLeast(0f)
        if (!initialApplied && maxCollapsePx > 0f) {
            collapsePx = maxCollapsePx * initialFraction
            initialApplied = true
        }
        return collapsePx.coerceIn(0f, maxCollapsePx)
    }

    val collapseFraction: Float
        get() = if (maxCollapsePx > 0.5f) (collapsePx / maxCollapsePx).coerceIn(0f, 1f) else 0f
}

@Composable
internal fun rememberSheetHeaderCollapseConnection(
    scrollState: ScrollState,
    collapseState: SheetHeaderCollapseState,
): NestedScrollConnection = remember(scrollState, collapseState) {
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val deltaY = available.y
            if (deltaY >= 0f) return Offset.Zero
            val maxPossible = collapseState.maxCollapsePx
            if (maxPossible <= 0.5f) return Offset.Zero
            val totalOverflow = scrollState.maxValue.toFloat() + collapseState.collapsePx
            val effectiveMax = minOf(maxPossible, totalOverflow)
            if (collapseState.collapsePx >= effectiveMax - 0.5f) return Offset.Zero
            val newCollapse = (collapseState.collapsePx - deltaY).coerceIn(0f, effectiveMax)
            val consumedY = collapseState.collapsePx - newCollapse
            collapseState.collapsePx = newCollapse
            return Offset(0f, consumedY)
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val deltaY = available.y
            if (deltaY <= 0f) return Offset.Zero
            if (collapseState.collapsePx <= 0.5f) return Offset.Zero
            val newCollapse = (collapseState.collapsePx - deltaY).coerceAtLeast(0f)
            val consumedY = collapseState.collapsePx - newCollapse
            collapseState.collapsePx = newCollapse
            return Offset(0f, consumedY)
        }
    }
}

@Composable
private fun AttractionHeaderSection(
    title: String,
    area: String?,
    category: RideCategoryVisual,
    showCategoryAndAreaChips: Boolean,
    park: ThemePark,
    ride: Ride,
    trend: RideWaitTrend?,
    googleRating: AttractionGoogleRating?,
    imageUrl: String?,
    currentLang: AppLanguage,
    onImageError: () -> Unit,
    collapseState: SheetHeaderCollapseState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hasHero = imageUrl != null

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
        content = {
            // Slot 0: Imagen / fondo FIJO en la parte superior (no hace scroll; el resto sube por encima)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!hasHero) {
                            Modifier.background(
                                Brush.linearGradient(
                                    colors = listOf(category.gradientStart, category.gradientEnd, SheetBgColor),
                                )
                            )
                        } else {
                            Modifier
                        }
                    ),
            ) {
                if (hasHero) {
                    // Fondo degradado visible mientras carga la foto
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(category.gradientStart, category.gradientEnd),
                                )
                            )
                    )
                    AsyncImage(
                        model = remember(imageUrl) {
                            ImageRequest.Builder(context)
                                .data(imageUrl)
                                .addHeader("User-Agent", WIKIMEDIA_USER_AGENT)
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        onError = { onImageError() },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    // Emblema decorativo discreto en la cabecera compacta sin foto
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = category.accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 18.dp, top = 12.dp)
                            .size(74.dp),
                    )
                }
            }

            // Slot 1: Overlays adaptados a la altura visible (scrim superior + degradado inferior + handle + divisor)
            Box(modifier = Modifier.fillMaxSize()) {
                if (hasHero) {
                    // Scrim superior fijo para garantizar contraste del borde superior y el botón cerrar (X)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.48f), Color.Transparent),
                                )
                            ),
                    )
                    // Scrim inferior que sube junto con el título sobre la foto fija fundiéndose en SheetBgColor
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.38f to SheetBgColor.copy(alpha = 0.30f),
                                        0.76f to SheetBgColor.copy(alpha = 0.88f),
                                        1.0f to SheetBgColor,
                                    )
                                )
                            ),
                    )
                    // Ligero oscurecimiento progresivo al fijarse para mantener nitidez del título sobre la foto fija
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = collapseState.collapseFraction * 0.22f }
                            .background(SheetBgColor),
                    )
                }

                // Drag handle centrado que se desvanece suavemente al empezar a hacer scroll
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .graphicsLayer {
                            alpha = (1f - collapseState.collapseFraction * 1.8f).coerceIn(0f, 1f)
                        }
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (hasHero) 0.55f else 0.2f)),
                )

                // Línea divisoria muy sutil que aparece al fijarse la cabecera
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer { alpha = collapseState.collapseFraction }
                        .background(Color.White.copy(alpha = 0.08f)),
                )
            }

            // Slot 2: Título + categoría + área + estado en vivo (sube por encima de la foto fija y se frena bajo la X)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showCategoryAndAreaChips) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HeaderTagChip(
                            text = category.label,
                            icon = category.icon,
                            tint = category.accentColor,
                        )
                        if (!area.isNullOrBlank()) {
                            HeaderTagChip(
                                text = area,
                                icon = null,
                                tint = TextSecondary,
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                LiveStatusRow(
                    park = park,
                    ride = ride,
                    trend = trend,
                    googleRating = googleRating,
                    currentLang = currentLang,
                )
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val foregroundPlaceable = measurables[2].measure(
            constraints.copy(minWidth = width, maxWidth = width, minHeight = 0)
        )
        val fgHeight = foregroundPlaceable.height

        val topCollapsedPx = 24.dp.roundToPx()
        val topExpandedMinPx = if (hasHero) 24.dp.roundToPx() else 28.dp.roundToPx()
        val baseExpandedPx = if (hasHero) 206.dp.roundToPx() else 122.dp.roundToPx()

        val collapsedHeightPx = fgHeight + topCollapsedPx
        val expandedHeightPx = maxOf(baseExpandedPx, fgHeight + topExpandedMinPx, collapsedHeightPx)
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
private fun HeaderTagChip(
    text: String,
    icon: ImageVector?,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC1E2135))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = text,
            fontFamily = Outfit,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStatusRow(
    park: ThemePark,
    ride: Ride,
    trend: RideWaitTrend?,
    googleRating: AttractionGoogleRating?,
    currentLang: AppLanguage,
) {
    val uriHandler = LocalUriHandler.current
    val (statusText, statusColor) = when {
        ride.isOpen || ride.status == RideStatus.OPERATING -> {
            val waitColor = when {
                ride.waitTime <= 15 -> GreenOk
                ride.waitTime <= 40 -> AmberWarn
                else -> RedDown
            }
            val minSuffix = tr("NOTIF_MINUTES", currentLang).ifBlank { "min" }
            "${ride.waitTime} $minSuffix" to waitColor
        }
        ride.status == RideStatus.DOWN -> tr("STATUS_DOWN", currentLang) to RedDown
        ride.status == RideStatus.REFURBISHMENT -> tr("STATUS_REFURBISHMENT", currentLang) to AmberWarn
        ride.status == RideStatus.CLOSED_TODAY -> tr("STATUS_CLOSED_TODAY", currentLang) to SlateClosed
        ride.status == RideStatus.NOT_OPERATING -> tr("STATUS_NOT_OPERATING", currentLang) to SlateClosed
        ride.status == RideStatus.NO_DATA -> tr("STATUS_NO_TIME", currentLang) to SlateClosed
        else -> tr("CERRADO_LOWER", currentLang) to SlateClosed
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(statusColor.copy(alpha = 0.18f))
                .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Text(
                text = statusText,
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = TextPrimary,
            )
        }

        if (trend != null && (ride.isOpen || ride.status == RideStatus.OPERATING)) {
            val (trendIcon, trendLabel, trendColor) = when (trend) {
                RideWaitTrend.UP -> Triple(
                    Icons.AutoMirrored.Rounded.TrendingUp,
                    tr("RIDE_DETAIL_TREND_UP", currentLang),
                    AmberWarn,
                )
                RideWaitTrend.DOWN -> Triple(
                    Icons.AutoMirrored.Rounded.TrendingDown,
                    tr("RIDE_DETAIL_TREND_DOWN", currentLang),
                    GreenOk,
                )
                RideWaitTrend.STABLE -> Triple(
                    Icons.AutoMirrored.Rounded.TrendingFlat,
                    tr("RIDE_DETAIL_TREND_STABLE", currentLang),
                    TextSecondary,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E2135))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = trendIcon,
                    contentDescription = null,
                    tint = trendColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = trendLabel,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }

        if (googleRating != null && googleRating.rating >= 1f) {
            val ratingText = remember(googleRating.rating) {
                String.format(Locale.US, "%.1f", googleRating.rating)
            }
            val countText = remember(googleRating.userRatingCount) {
                if (googleRating.userRatingCount > 0) {
                    "(${formatRatingCountCompact(googleRating.userRatingCount)})"
                } else {
                    null
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E2135))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .clickable {
                        try {
                            val targetUrl = googleRating.googleMapsUri?.takeIf { it.isNotBlank() }
                                ?: run {
                                    val query = URLEncoder.encode(
                                        "${googleRating.googlePlaceName ?: ride.name} ${park.displayName}",
                                        "UTF-8",
                                    )
                                    "https://www.google.com/maps/search/?api=1&query=$query"
                                }
                            uriHandler.openUri(targetUrl)
                        } catch (_: Exception) {
                            // Ignorar si no hay navegador o Maps instalado
                        }
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = ratingText,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = TextPrimary,
                )
                Icon(
                    painter = painterResource(id = R.drawable.iconoestrella),
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(12.dp),
                )
                if (countText != null) {
                    Text(
                        text = countText,
                        fontFamily = Outfit,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

private fun formatRatingCountCompact(count: Int): String {
    return when {
        count >= 10_000 -> "${count / 1000}k"
        count >= 1_000 -> {
            val k = count / 1000.0
            val rounded = String.format(Locale.US, "%.1f", k).removeSuffix(".0")
            "${rounded}k"
        }
        else -> count.toString()
    }
}

@Composable
private fun StopSinceNoticeBanner(
    notice: CurrentStopNotice,
    currentLang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        notice.isUnobservedOrigin && notice.status != RideSampleStatus.REFURBISHMENT -> SlateClosed
        notice.status == RideSampleStatus.DOWN -> RedDown
        notice.status == RideSampleStatus.REFURBISHMENT -> AmberWarn
        else -> SlateClosed
    }
    val icon = when {
        notice.isUnobservedOrigin && notice.status != RideSampleStatus.REFURBISHMENT -> Icons.Rounded.Schedule
        notice.status == RideSampleStatus.DOWN -> Icons.Rounded.WarningAmber
        notice.status == RideSampleStatus.REFURBISHMENT -> Icons.Rounded.Build
        else -> Icons.Rounded.Schedule
    }
    val text = formatStopNoticeText(notice, currentLang)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            fontFamily = Outfit,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            color = TextPrimary,
        )
    }
}

private fun formatStopNoticeText(notice: CurrentStopNotice, lang: AppLanguage): String {
    val prefix = if (notice.isApproximate) "~" else ""
    val timeText = notice.sinceTime?.let { "$prefix$it" }
    val dateText = notice.sinceDate?.let { formatShortLocalizedDate(it, lang) }

    val base = when {
        notice.isUnobservedOrigin && dateText != null -> {
            safeFormat(tr("RIDE_DETAIL_UNAVAILABLE_AT_LEAST_SINCE", lang), dateText)
        }
        notice.status == RideSampleStatus.REFURBISHMENT && dateText != null -> {
            safeFormat(tr("RIDE_DETAIL_REFURB_SINCE_DATE", lang), dateText)
        }
        notice.status == RideSampleStatus.DOWN && notice.isMultiDay && timeText != null && dateText != null -> {
            safeFormat(tr("RIDE_DETAIL_DOWN_SINCE_DATETIME", lang), timeText, dateText)
        }
        notice.status == RideSampleStatus.DOWN && timeText != null -> {
            safeFormat(tr("RIDE_DETAIL_DOWN_SINCE_TIME", lang), timeText)
        }
        notice.isMultiDay && timeText != null && dateText != null -> {
            safeFormat(tr("RIDE_DETAIL_CLOSED_SINCE_DATETIME", lang), timeText, dateText)
        }
        timeText != null -> {
            safeFormat(tr("RIDE_DETAIL_CLOSED_SINCE_TIME", lang), timeText)
        }
        dateText != null -> {
            safeFormat(tr("RIDE_DETAIL_UNAVAILABLE_AT_LEAST_SINCE", lang), dateText)
        }
        else -> tr("STATUS_DOWN", lang)
    }

    val elapsed = notice.elapsedMinutesToday
    return if (!notice.isMultiDay && elapsed != null && elapsed > 0) {
        "$base (${formatDurationShort(elapsed)})"
    } else {
        base
    }
}

// =========================================================================
// 2. ACCIONES RÁPIDAS (Crear alerta · Ver en mapa)
// =========================================================================

@Composable
private fun QuickActionsRow(
    currentLang: AppLanguage,
    onCreateAlert: () -> Unit,
    onViewOnMap: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onCreateAlert,
            modifier = Modifier
                .weight(1f)
                .height(38.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldAccent,
                contentColor = Color(0xFF131524),
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr("RIDE_DETAIL_CREATE_ALERT", currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        OutlinedButton(
            onClick = onViewOnMap,
            modifier = Modifier
                .weight(1f)
                .height(38.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0xFF1E2135),
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr("RIDE_DETAIL_VIEW_ON_MAP", currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoadingIndicatorCard(currentLang: AppLanguage) {
    DetailSectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                color = GoldAccent,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = tr("RIDE_DETAIL_LOADING", currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = TextSecondary,
            )
        }
    }
}

// =========================================================================
// 3. FICHA TÉCNICA UNIFICADA + EXPANSOR "VER MÁS DATOS"
// =========================================================================

private data class SpecMetricCell(
    val label: String,
    val value: String,
    val icon: ImageVector? = null,
    val iconTint: Color = TextMuted,
    val valueColor: Color = TextPrimary,
    val borderColor: Color = CardBorderColor,
    val trailingHeader: AnnotatedString? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TechnicalSpecsCard(
    specs: AttractionSpecs?,
    filterHeightSpecs: RideFilterHelper.RideSpecs?,
    rideKey: String,
    category: RideCategoryVisual,
    area: String?,
    currentLang: AppLanguage,
    initialExpanded: Boolean = false,
) {
    var expanded by remember(specs?.canonicalKey ?: rideKey, initialExpanded) {
        mutableStateOf(initialExpanded)
    }

    val hasCoasterSpecs = specs != null && specs.hasTechnicalContent()
    val openedYear = remember(specs?.opened) {
        specs?.opened?.takeIf { it.isNotBlank() }?.let { extractOpenedYearOrDate(it) }
    }
    val manufacturer = remember(specs?.manufacturer) {
        specs?.manufacturer?.takeIf { it.isNotBlank() }
    }
    val model = remember(specs?.model) {
        specs?.model?.takeIf { it.isNotBlank() }
    }

    val topPairSpecs = remember(manufacturer, openedYear, currentLang) {
        buildList {
            manufacturer?.let {
                add(
                    SpecMetricCell(
                        label = tr("SPEC_MANUFACTURER", currentLang),
                        value = it,
                    )
                )
            }
            openedYear?.let {
                add(
                    SpecMetricCell(
                        label = tr("SPEC_OPENED", currentLang),
                        value = it,
                        valueColor = Color(0xFFFFE082),
                    )
                )
            }
        }
    }

    val modelTotalCount = specs?.modelTotalCount?.takeIf { it > 0 }
    val modelOperatingCount = specs?.modelOperatingCount?.takeIf { it >= 0 }

    val fullWidthSpecs = remember(model, modelTotalCount, modelOperatingCount, area, currentLang) {
        buildList {
            model?.let {
                val countsHeader = modelTotalCount?.let { total ->
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Normal)) {
                            append("${tr("SPEC_MODEL_TOTAL", currentLang)}: ")
                        }
                        withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.SemiBold)) {
                            append(total.toString())
                        }
                        if (modelOperatingCount != null) {
                            withStyle(SpanStyle(color = TextMuted.copy(alpha = 0.45f), fontWeight = FontWeight.Normal)) {
                                append("  |  ")
                            }
                            withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Normal)) {
                                append("${tr("SPEC_MODEL_OPERATING", currentLang)}: ")
                            }
                            withStyle(SpanStyle(color = GreenOk, fontWeight = FontWeight.SemiBold)) {
                                append(modelOperatingCount.toString())
                            }
                        }
                    }
                }
                add(
                    SpecMetricCell(
                        label = tr("SPEC_MODEL", currentLang),
                        value = it,
                        trailingHeader = countsHeader,
                    )
                )
            }
            area?.takeIf { it.isNotBlank() }?.let {
                add(
                    SpecMetricCell(
                        label = tr("SPEC_AREA", currentLang),
                        value = it,
                        icon = Icons.Rounded.LocationOn,
                        iconTint = TextMuted,
                    )
                )
            }
        }
    }

    val heightMetrics = remember(filterHeightSpecs, specs?.minHeightCm, specs?.maxHeightCm, currentLang) {
        val noMinAccompaniedOnlySolo = filterHeightSpecs != null &&
            filterHeightSpecs.minAcc == 0 &&
            filterHeightSpecs.minSolo > 0
        val resolvedMinAcc = filterHeightSpecs?.minAcc?.takeIf { it > 0 } ?: specs?.minHeightCm
        val resolvedMinSolo = filterHeightSpecs?.minSolo?.takeIf { it > 0 }
        val resolvedMaxHeight = filterHeightSpecs?.max ?: specs?.maxHeightCm

        buildList {
            if (noMinAccompaniedOnlySolo) {
                add(SpecMetricCell(tr("SPEC_MIN_HEIGHT_ACCOMPANIED", currentLang), tr("SPEC_NO_MIN_HEIGHT", currentLang)))
                add(SpecMetricCell(tr("SPEC_MIN_HEIGHT_SOLO", currentLang), "${filterHeightSpecs.minSolo} cm"))
            } else if (resolvedMinAcc != null && resolvedMinSolo != null && resolvedMinSolo > resolvedMinAcc) {
                add(SpecMetricCell(tr("SPEC_MIN_HEIGHT_ACCOMPANIED", currentLang), "$resolvedMinAcc cm"))
                add(SpecMetricCell(tr("SPEC_MIN_HEIGHT_SOLO", currentLang), "$resolvedMinSolo cm"))
            } else {
                val singleMin = resolvedMinAcc ?: resolvedMinSolo
                singleMin?.let {
                    add(SpecMetricCell(tr("SPEC_MIN_HEIGHT", currentLang), "$it cm"))
                }
            }
            resolvedMaxHeight?.let {
                add(SpecMetricCell(tr("SPEC_MAX_HEIGHT", currentLang), "$it cm"))
            }
        }
    }

    val primaryMetrics = remember(specs, hasCoasterSpecs, heightMetrics, category, currentLang) {
        buildList {
            add(
                SpecMetricCell(
                    label = tr("SPEC_TYPE", currentLang),
                    value = category.label,
                    icon = category.icon,
                    iconTint = category.accentColor,
                )
            )
            specs?.stats?.speedKmh?.let { add(SpecMetricCell(tr("SPEC_SPEED", currentLang), "${formatNumber(it)} km/h")) }
            specs?.stats?.heightM?.let { add(SpecMetricCell(tr("SPEC_HEIGHT", currentLang), "${formatNumber(it)} m")) }
            specs?.stats?.lengthM?.let { add(SpecMetricCell(tr("SPEC_LENGTH", currentLang), "${formatNumber(it)} m")) }
            specs?.stats?.inversions?.let { add(SpecMetricCell(tr("SPEC_INVERSIONS", currentLang), it.toString())) }
            specs?.stats?.durationSec?.let { add(SpecMetricCell(tr("SPEC_DURATION", currentLang), formatRideDuration(it))) }
            if (!hasCoasterSpecs) {
                addAll(heightMetrics)
            }
        }
    }

    val secondaryMetrics = remember(specs, hasCoasterSpecs, heightMetrics, currentLang) {
        buildList {
            if (hasCoasterSpecs) {
                addAll(heightMetrics)
            }
            specs?.stats?.dropM?.let { add(SpecMetricCell(tr("SPEC_DROP", currentLang), "${formatNumber(it)} m")) }
            specs?.stats?.maxAngleDeg?.let { add(SpecMetricCell(tr("SPEC_MAX_ANGLE", currentLang), "${formatNumber(it)}°")) }
            specs?.stats?.gForce?.let { add(SpecMetricCell(tr("SPEC_G_FORCE", currentLang), "${formatNumber(it)} G")) }
            specs?.stats?.capacityPerHour?.let { add(SpecMetricCell(tr("SPEC_CAPACITY", currentLang), "${formatIntGrouped(it)} /h")) }
            specs?.propulsion?.takeIf { it.isNotBlank() }?.let { add(SpecMetricCell(tr("SPEC_PROPULSION", currentLang), it)) }
            specs?.trackMaterial?.takeIf { it.isNotBlank() }?.let { add(SpecMetricCell(tr("SPEC_TRACK_MATERIAL", currentLang), it)) }
            specs?.restraints?.takeIf { it.isNotBlank() }?.let { add(SpecMetricCell(tr("SPEC_RESTRAINTS", currentLang), it)) }
        }
    }

    val trainMetrics = remember(specs?.trains, currentLang) {
        val t = specs?.trains ?: return@remember emptyList()
        buildList {
            t.count?.let { add(SpecMetricCell(tr("SPEC_TRAINS_COUNT", currentLang), it.toString())) }
            t.carsPerTrain?.let { add(SpecMetricCell(tr("SPEC_CARS_PER_TRAIN", currentLang), it.toString())) }
            t.ridersPerTrain?.let { add(SpecMetricCell(tr("SPEC_RIDERS_PER_TRAIN", currentLang), it.toString())) }
            if (t.rowsPerCar != null && t.ridersPerRow != null) {
                add(SpecMetricCell(tr("SPEC_TRAIN_LAYOUT", currentLang), "${t.rowsPerCar}×${t.ridersPerRow}"))
            }
            t.trainManufacturer?.takeIf { it.isNotBlank() }?.let {
                add(SpecMetricCell(tr("SPEC_TRAIN_MANUFACTURER", currentLang), it))
            }
        }
    }

    val elements = specs?.elements.orEmpty()
    val hasExpandableContent = secondaryMetrics.isNotEmpty() || trainMetrics.isNotEmpty() || elements.isNotEmpty()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QueueHubSectionHeaderDivider(
            title = tr("RIDE_DETAIL_SPECS_TITLE", currentLang),
            icon = Icons.Rounded.Speed,
            iconTint = GoldAccent,
        )

        DetailSectionCard {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (topPairSpecs.isNotEmpty()) {
                SpecsMetricGrid(metrics = topPairSpecs)
            }

            fullWidthSpecs.forEach { cell ->
                SpecMetricBox(
                    item = cell,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (primaryMetrics.isNotEmpty()) {
                SpecsMetricGrid(metrics = primaryMetrics)
            }
        }

        if (hasExpandableContent) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (secondaryMetrics.isNotEmpty()) {
                        QueueHubSectionHeaderDivider(
                            title = tr("RIDE_DETAIL_MORE_DATA_TITLE", currentLang),
                        )
                        SpecsMetricGrid(metrics = secondaryMetrics)
                    }

                    if (trainMetrics.isNotEmpty()) {
                        QueueHubSectionHeaderDivider(
                            title = tr("RIDE_DETAIL_TRAINS_TITLE", currentLang),
                            icon = Icons.Rounded.DirectionsTransit,
                            iconTint = GoldAccent,
                        )
                        SpecsMetricGrid(metrics = trainMetrics)
                    }

                    if (elements.isNotEmpty()) {
                        QueueHubSectionHeaderDivider(
                            title = tr("RIDE_DETAIL_ELEMENTS_TITLE", currentLang),
                            icon = Icons.Rounded.Route,
                            iconTint = CyanAccent,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            elements.forEachIndexed { idx, element ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSubtleBgColor)
                                        .border(1.dp, CardBorderColor, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontFamily = Outfit,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = GoldAccent,
                                    )
                                    Text(
                                        text = element,
                                        fontFamily = Outfit,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSubtleBgColor.copy(alpha = 0.72f))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = tr(
                        if (expanded) "RIDE_DETAIL_SHOW_LESS" else "RIDE_DETAIL_SHOW_MORE",
                        currentLang,
                    ),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = GoldAccent,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        }
    }
}

@Composable
private fun SpecMetricBox(
    item: SpecMetricCell,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardSubtleBgColor)
            .border(1.dp, item.borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        if (item.trailingHeader != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.label,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.trailingHeader,
                    fontFamily = Outfit,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                text = item.label,
                fontFamily = Outfit,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.icon != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.iconTint,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = item.value,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = item.valueColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                text = item.value,
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = item.valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SpecsMetricGrid(
    metrics: List<SpecMetricCell>,
    columns: Int = 2,
) {
    val rows = remember(metrics, columns) { metrics.chunked(columns) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowItems.forEach { item ->
                    SpecMetricBox(
                        item = item,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                val emptySlots = columns - rowItems.size
                if (emptySlots > 0) {
                    repeat(emptySlots) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. EVOLUCIÓN DE HOY Y DISPONIBILIDAD (KPIs + Gráfica Canvas + Incidencias)
// =========================================================================

internal data class LocalForecastChartPoint(
    val minutesOfDay: Int,
    val labelHHmm: String,
    val waitMinutes: Int,
)

private fun mapForecastPointsToParkLocal(
    points: List<HourlyForecastPoint>,
    parkTimeZoneId: String,
    todayDate: String,
): List<LocalForecastChartPoint> {
    if (points.isEmpty()) return emptyList()
    val parsed = points.mapNotNull { pt ->
        val local = parseIsoToLocalDateTime(pt.predictedTimeUtc, parkTimeZoneId) ?: return@mapNotNull null
        val mins = parseHHmmToMinutes(local.second) ?: return@mapNotNull null
        Triple(local.first, mins, LocalForecastChartPoint(mins, local.second, pt.predictedWaitTime))
    }
    val filtered = if (todayDate.isNotBlank() && parsed.any { it.first == todayDate }) {
        parsed.filter { it.first == todayDate }
    } else {
        parsed
    }
    return filtered.map { it.third }.sortedBy { it.minutesOfDay }.distinctBy { it.minutesOfDay }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvailabilityAndChartCard(
    rideTitle: String,
    rideStatus: RideStatus,
    isParkOpen: Boolean?,
    availability: RideAvailabilitySummary,
    forecastPoints: List<LocalForecastChartPoint>,
    reliability30d: Reliability30dSummary?,
    longTermReliability: LongTermReliabilitySummary? = null,
    onOpenHistoricalDays: (() -> Unit)? = null,
    currentLang: AppLanguage,
) {
    val minSuffix = tr("NOTIF_MINUTES", currentLang).ifBlank { "min" }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QueueHubSectionHeaderDivider(
            title = tr("RIDE_DETAIL_AVAILABILITY_TITLE", currentLang),
            icon = Icons.AutoMirrored.Rounded.ShowChart,
            iconTint = CyanAccent,
        )

        DetailSectionCard {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Medium)) {
                        append(tr("RIDE_DETAIL_TODAY_KPI_SUBTITLE_PREFIX", currentLang))
                        append(" · ")
                    }
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold)) {
                        append(rideTitle)
                    }
                },
                fontFamily = Outfit,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val avgTrendSub = when (availability.trend) {
                RideWaitTrend.UP -> tr("RIDE_DETAIL_TREND_UP", currentLang) to AmberWarn
                RideWaitTrend.DOWN -> tr("RIDE_DETAIL_TREND_DOWN", currentLang) to GreenOk
                RideWaitTrend.STABLE -> tr("RIDE_DETAIL_TREND_STABLE", currentLang) to TextSecondary.copy(alpha = 0.85f)
                null -> null
            }

            val availPct = availability.availabilityPercentage
            val availColor = when {
                availPct == null -> TextMuted
                availPct >= 90 -> GreenOk
                availPct >= 70 -> AmberWarn
                else -> RedDownText
            }
            val availStopsSub: Pair<String, Color>? = if (availPct != null) {
                when (availability.interruptionCount) {
                    0 -> tr("RIDE_DETAIL_KPI_NO_STOPS", currentLang) to TextSecondary.copy(alpha = 0.85f)
                    1 -> tr("RIDE_DETAIL_KPI_ONE_STOP", currentLang) to AmberWarn
                    else -> safeFormat(
                        tr("RIDE_DETAIL_KPI_MULTI_STOPS", currentLang),
                        availability.interruptionCount,
                    ) to AmberWarn
                }
            } else {
                null
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                KpiMiniTile(
                    label = tr("RIDE_DETAIL_MIN_TODAY", currentLang),
                    value = availability.minWaitToday?.let { "$it $minSuffix" } ?: "--",
                    subLabel = availability.minWaitTimeToday,
                    valueColor = if (availability.minWaitToday != null) GreenOk else TextMuted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                KpiMiniTile(
                    label = tr("RIDE_DETAIL_AVG_TODAY", currentLang),
                    value = availability.avgWaitToday?.let { "$it $minSuffix" } ?: "--",
                    subLabel = avgTrendSub?.first,
                    subLabelColor = avgTrendSub?.second ?: TextSecondary.copy(alpha = 0.85f),
                    valueColor = if (availability.avgWaitToday != null) GoldAccent else TextMuted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                KpiMiniTile(
                    label = tr("RIDE_DETAIL_MAX_TODAY", currentLang),
                    value = availability.maxWaitToday?.let { "$it $minSuffix" } ?: "--",
                    subLabel = availability.maxWaitTimeToday,
                    valueColor = if (availability.maxWaitToday != null) AmberWarn else TextMuted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                KpiMiniTile(
                    label = tr("RIDE_DETAIL_AVAILABILITY_PCT", currentLang),
                    value = availPct?.let { "$it%" } ?: "--",
                    subLabel = availStopsSub?.first,
                    subLabelColor = availStopsSub?.second ?: TextSecondary.copy(alpha = 0.85f),
                    valueColor = availColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            if (availability.hasChartData() || forecastPoints.isNotEmpty()) {
                RideWaitEvolutionChart(
                    samples = availability.samples,
                    intervals = availability.intervals,
                    forecastPoints = forecastPoints,
                    currentLang = currentLang,
                )

                // Leyenda compacta centrada horizontalmente
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (availability.samples.any { it.waitTime != null }) {
                        ChartLegendDot(color = GoldAccent, label = tr("RIDE_DETAIL_LEGEND_REAL", currentLang))
                    }
                    if (forecastPoints.isNotEmpty()) {
                        ChartLegendDot(color = CyanAccent, label = tr("RIDE_DETAIL_LEGEND_FORECAST", currentLang), dashed = true)
                    }
                    if (availability.intervals.any { it.type == RideAvailabilityIssueType.CONFIRMED_DOWN }) {
                        ChartLegendDot(color = RedDown, label = tr("RIDE_DETAIL_LEGEND_DOWN", currentLang))
                    }
                    if (availability.intervals.any { it.type == RideAvailabilityIssueType.TEMP_CLOSURE }) {
                        ChartLegendDot(color = TempClosureCoral, label = tr("RIDE_DETAIL_LEGEND_TEMP_CLOSED", currentLang))
                    }
                }
            } else {
                EmptyRideEvolutionChart(
                    rideStatus = rideStatus,
                    isParkOpen = isParkOpen,
                    currentLang = currentLang,
                )
            }

            // Resumen de incidencias de hoy
            if (availability.intervals.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availability.intervals.forEach { interval ->
                        val isDown = interval.type == RideAvailabilityIssueType.CONFIRMED_DOWN
                        val badgeColor = if (isDown) RedDown else TempClosureCoral
                        val label = tr(
                            if (isDown) "RIDE_DETAIL_INCIDENT_CONFIRMED" else "RIDE_DETAIL_INCIDENT_TEMP_CLOSURE",
                            currentLang,
                        )
                        val range = if (interval.isOngoing) {
                            "${interval.startTime} (${tr("RIDE_DETAIL_ONGOING", currentLang)})"
                        } else {
                            "${interval.startTime}–${interval.endTime}"
                        }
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
            } else if (availability.operatingSamplesCount > 0) {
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
                        text = tr("RIDE_DETAIL_NO_INCIDENTS_TODAY", currentLang),
                        fontFamily = Outfit,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }

            // Fiabilidad 30 días (fusión Queue Hub + park.fan), duración media por parada
            // e histórico de largo plazo (híbrido: propios 2-12m / park.fan 90d)
            val hasReliability30d = reliability30d != null && reliability30d.hasMeaningfulData()
            val hasLongTermReliability = longTermReliability != null && longTermReliability.hasMeaningfulData()
            if (hasReliability30d || hasLongTermReliability) {
                QueueHubSectionHeaderDivider()
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (hasReliability30d) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(14.dp),
                            )
                            val reliabilityText = reliability30d.availabilityPercentage?.let { pct ->
                                safeFormat(
                                    tr("RIDE_DETAIL_RELIABILITY_30D_WITH_AVAIL", currentLang),
                                    reliability30d.windowDays,
                                    reliability30d.totalDownCount,
                                    pct,
                                )
                            } ?: safeFormat(
                                tr("RIDE_DETAIL_RELIABILITY_30D", currentLang),
                                reliability30d.windowDays,
                                reliability30d.totalDownCount,
                            )
                            val (prefix30d, body30d) = splitLabelPrefix(reliabilityText)
                            ReliabilityFooterLabelledText(prefix = prefix30d, body = body30d)
                        }

                        reliability30d.avgDownDurationMinutes?.let { avgMin ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = AmberWarn,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(14.dp),
                                )
                                val avgText = safeFormat(
                                    tr("RIDE_DETAIL_AVG_DOWN_DURATION", currentLang),
                                    formatDurationShort(avgMin),
                                )
                                val (prefixAvg, bodyAvg) = splitLabelPrefix(avgText)
                                ReliabilityFooterLabelledText(prefix = prefixAvg, body = bodyAvg)
                            }
                        }
                    }

                    if (hasLongTermReliability) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(14.dp),
                            )
                            val (longTermPrefix, longTermBody) = when (longTermReliability.source) {
                                LongTermReliabilitySource.OWN_TRACKER -> {
                                    val months = (longTermReliability.windowMonths ?: 2).coerceIn(2, 12)
                                    val prefix = safeFormat(
                                        tr("RIDE_DETAIL_LONG_TERM_MONTHS_PREFIX", currentLang),
                                        months,
                                    )
                                    val avgPerDay = formatDailyDowntimeShort(
                                        longTermReliability.avgDownMinutesPerDay ?: 0,
                                    )
                                    val body = longTermReliability.availabilityPercentage?.let { pct ->
                                        safeFormat(
                                            tr("RIDE_DETAIL_LONG_TERM_OWN_METRICS", currentLang),
                                            avgPerDay,
                                            pct,
                                            longTermReliability.totalStops,
                                        )
                                    } ?: safeFormat(
                                        tr("RIDE_DETAIL_LONG_TERM_OWN_METRICS_NO_AVAIL", currentLang),
                                        avgPerDay,
                                        longTermReliability.totalStops,
                                    )
                                    prefix to body
                                }

                                LongTermReliabilitySource.PARK_FAN_90D -> {
                                    val days = (longTermReliability.windowDays ?: 90).coerceAtLeast(1)
                                    val prefix = safeFormat(
                                        tr("RIDE_DETAIL_LONG_TERM_DAYS_PREFIX", currentLang),
                                        days,
                                    )
                                    val pct = longTermReliability.availabilityPercentage ?: 100
                                    val body = longTermReliability.medianDownMinutes?.let { medMin ->
                                        safeFormat(
                                            tr("RIDE_DETAIL_LONG_TERM_PF_METRICS_MEDIAN", currentLang),
                                            pct,
                                            longTermReliability.totalStops,
                                            formatDurationShort(medMin).replace(" ", "\u00A0"),
                                        )
                                    } ?: safeFormat(
                                        tr("RIDE_DETAIL_LONG_TERM_PF_METRICS", currentLang),
                                        pct,
                                        longTermReliability.totalStops,
                                    )
                                    prefix to body
                                }
                            }
                            ReliabilityFooterLabelledText(prefix = longTermPrefix, body = longTermBody)
                        }
                    }
                }
            }

            // Botón discreto idéntico a "Ver más datos" para abrir la tarjeta modal de días anteriores
            if (onOpenHistoricalDays != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardSubtleBgColor.copy(alpha = 0.72f))
                        .clickable { onOpenHistoricalDays() }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("RIDE_DETAIL_VIEW_PAST_DAYS", currentLang),
                        fontFamily = Outfit,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = GoldAccent,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReliabilityFooterLabelledText(
    prefix: String,
    body: String,
) {
    Text(
        text = buildAnnotatedString {
            if (prefix.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        color = TextPrimary.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Medium,
                    ),
                ) {
                    append(prefix)
                }
                if (body.isNotEmpty()) append(" ")
            }
            withStyle(
                SpanStyle(
                    color = TextSecondary,
                    fontWeight = FontWeight.Normal,
                ),
            ) {
                append(body)
            }
        },
        fontFamily = Outfit,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
}

private fun splitLabelPrefix(text: String): Pair<String, String> {
    val colonIdx = text.indexOf(':')
    if (colonIdx <= 0) return "" to text
    return text.substring(0, colonIdx + 1) to text.substring(colonIdx + 1).trimStart()
}

@Composable
private fun EmptyRideEvolutionChart(
    rideStatus: RideStatus,
    isParkOpen: Boolean?,
    currentLang: AppLanguage,
) {
    val (reasonKey, icon, tint) = when (rideStatus) {
        RideStatus.NOT_OPERATING -> Triple("RIDE_DETAIL_CHART_EMPTY_NOT_OPERATING", Icons.Rounded.Schedule, SlateClosed)
        RideStatus.CLOSED_TODAY -> Triple("RIDE_DETAIL_CHART_EMPTY_CLOSED_TODAY", Icons.Rounded.Schedule, SlateClosed)
        RideStatus.REFURBISHMENT -> Triple("RIDE_DETAIL_CHART_EMPTY_REFURBISHMENT", Icons.Rounded.Build, AmberWarn)
        RideStatus.DOWN -> Triple("RIDE_DETAIL_CHART_EMPTY_DOWN", Icons.Rounded.WarningAmber, RedDown)
        RideStatus.CLOSED -> if (isParkOpen == false) {
            Triple("RIDE_DETAIL_CHART_EMPTY_PARK_CLOSED", Icons.Rounded.Schedule, SlateClosed)
        } else {
            Triple("RIDE_DETAIL_CHART_EMPTY_NOT_OPENED_YET", Icons.Rounded.Schedule, SlateClosed)
        }
        else -> Triple("RIDE_DETAIL_CHART_EMPTY_GENERIC", Icons.AutoMirrored.Rounded.ShowChart, TextMuted)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF151829))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 18.dp),
        ) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = size.height * frac
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f))
                    .border(1.dp, tint.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = tr(reasonKey, currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun KpiMiniTile(
    label: String,
    value: String,
    subLabel: String?,
    valueColor: Color,
    modifier: Modifier = Modifier,
    subLabelColor: Color = TextSecondary.copy(alpha = 0.85f),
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
        Text(
            text = value,
            fontFamily = Outfit,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = valueColor,
            maxLines = 1,
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                fontFamily = Outfit,
                fontWeight = FontWeight.Normal,
                fontSize = 9.5.sp,
                color = subLabelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ChartLegendDot(
    color: Color,
    label: String,
    dashed: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dashed) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(modifier = Modifier.size(width = 5.dp, height = 2.5.dp).background(color, CircleShape))
                Box(modifier = Modifier.size(width = 5.dp, height = 2.5.dp).background(color, CircleShape))
            }
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = label,
            fontFamily = Outfit,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = TextSecondary,
        )
    }
}

@Composable
internal fun RideWaitEvolutionChart(
    samples: List<RideDailySample>,
    intervals: List<RideAvailabilityInterval>,
    forecastPoints: List<LocalForecastChartPoint>,
    currentLang: AppLanguage,
) {
    val parsedSamples = remember(samples) {
        samples.mapNotNull { s ->
            val m = parseHHmmToMinutes(s.time) ?: return@mapNotNull null
            m to s
        }.sortedBy { it.first }
    }
    val parsedIntervals = remember(intervals) {
        intervals.mapNotNull { iv ->
            val start = parseHHmmToMinutes(iv.startTime) ?: return@mapNotNull null
            val rawEnd = parseHHmmToMinutes(iv.endTime) ?: (start + iv.estimatedMinutes)
            val end = if (rawEnd <= start) start + iv.estimatedMinutes.coerceAtLeast(15) else rawEnd
            Triple(start, end, iv)
        }
    }

    val visibleMinutes = remember(parsedSamples, parsedIntervals, forecastPoints) {
        buildList {
            parsedSamples.forEach { (minute, sample) ->
                if ((sample.status == RideSampleStatus.OPERATING && sample.waitTime != null) ||
                    sample.status == RideSampleStatus.DOWN
                ) {
                    add(minute)
                }
            }
            parsedIntervals.forEach { add(it.first); add(it.second) }
            forecastPoints.forEach { add(it.minutesOfDay) }
        }
    }
    val allMinutes = remember(visibleMinutes, parsedSamples) {
        visibleMinutes.ifEmpty { parsedSamples.map { it.first } }
    }
    if (allMinutes.isEmpty()) return

    val minMinute = remember(allMinutes) {
        val rawMin = allMinutes.min()
        (rawMin / 60) * 60
    }
    val maxMinute = remember(allMinutes, minMinute) {
        val rawMax = allMinutes.max()
        val rounded = ((rawMax + 59) / 60) * 60
        maxOf(rounded, minMinute + 120)
    }
    val maxWait = remember(parsedSamples, forecastPoints) {
        val peakReal = parsedSamples.mapNotNull { it.second.waitTime }.maxOrNull() ?: 0
        val peakFc = forecastPoints.maxOfOrNull { it.waitMinutes } ?: 0
        val rawMax = maxOf(peakReal, peakFc, 25)
        (ceil(rawMax / 15.0).toInt() * 15).coerceAtLeast(30)
    }

    var selectedMinute by remember(parsedSamples, forecastPoints) { mutableStateOf<Int?>(null) }

    val selectedTooltipText = remember(selectedMinute, parsedSamples, forecastPoints, currentLang) {
        val targetMin = selectedMinute ?: return@remember null
        val nearSample = parsedSamples.minByOrNull { abs(it.first - targetMin) }?.takeIf { abs(it.first - targetMin) <= 35 }
        val nearFc = forecastPoints.minByOrNull { abs(it.minutesOfDay - targetMin) }?.takeIf { abs(it.minutesOfDay - targetMin) <= 45 }
        val minSuffix = tr("NOTIF_MINUTES", currentLang).ifBlank { "min" }
        val timeLabel = nearSample?.second?.time ?: nearFc?.labelHHmm ?: formatMinutesToHHmm(targetMin)
        val parts = buildList {
            add(timeLabel)
            nearSample?.second?.let { s ->
                when (s.status) {
                    RideSampleStatus.OPERATING -> s.waitTime?.let {
                        add("${tr("RIDE_DETAIL_LEGEND_REAL", currentLang)} $it $minSuffix")
                    }
                    RideSampleStatus.DOWN -> add(tr("RIDE_DETAIL_LEGEND_DOWN", currentLang))
                    RideSampleStatus.REFURBISHMENT -> add(tr("STATUS_REFURBISHMENT", currentLang))
                    RideSampleStatus.CLOSED -> add(tr("CERRADO_LOWER", currentLang))
                }
            }
            nearFc?.let { fc ->
                add("${tr("RIDE_DETAIL_LEGEND_FORECAST", currentLang)} ~${fc.waitMinutes} $minSuffix")
            }
        }
        parts.joinToString(" · ")
    }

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

        val spanInt = (maxMinute - minMinute).coerceAtLeast(60)
        val spanMin = spanInt.toFloat()
        val midWait = maxWait / 2
        val midMinute = (minMinute + maxMinute) / 2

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
                // Etiquetas del eje Y (0, mitad, máx) dentro de su propia columna sin desbordar
                Column(
                    modifier = Modifier
                        .width(30.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "${maxWait}m",
                        fontFamily = Outfit,
                        fontSize = 10.sp,
                        color = TextMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = "${midWait}m",
                        fontFamily = Outfit,
                        fontSize = 10.sp,
                        color = TextMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = "0m",
                        fontFamily = Outfit,
                        fontSize = 10.sp,
                        color = TextMuted,
                        maxLines = 1,
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .pointerInput(minMinute, maxMinute) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                selectedMinute = minMinute + (ratio * spanMin).roundToInt()
                            }
                        }
                        .pointerInput(minMinute, maxMinute) {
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

                    fun xFor(minute: Int): Float = ((minute - minMinute) / spanMin).coerceIn(0f, 1f) * w
                    fun yFor(wait: Int): Float = h - (wait.coerceIn(0, maxWait) / maxWait.toFloat()) * h

                    // 1. Líneas guía horizontales (superior y media)
                    listOf(0f, 0.5f).forEach { frac ->
                        val y = h * frac
                        drawLine(
                            color = Color.White.copy(alpha = 0.07f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // 2. Bandas verticales de disponibilidad (Parada = rojo, Cierre temporal = naranja coral)
                    parsedIntervals.forEach { (startMin, endMin, interval) ->
                        val x1 = xFor(startMin)
                        val x2 = maxOf(xFor(endMin), x1 + 6.dp.toPx()).coerceAtMost(w)
                        val bandColor = if (interval.type == RideAvailabilityIssueType.CONFIRMED_DOWN) {
                            RedDown
                        } else {
                            TempClosureCoral
                        }
                        drawRect(
                            color = bandColor.copy(alpha = 0.24f),
                            topLeft = Offset(x1, 0f),
                            size = Size(x2 - x1, h),
                        )
                        drawRect(
                            color = bandColor.copy(alpha = 0.90f),
                            topLeft = Offset(x1, 0f),
                            size = Size(x2 - x1, 3.dp.toPx()),
                        )
                    }

                    // 3. Curva de previsión (discontinua cian)
                    if (forecastPoints.size >= 2) {
                        val fcPath = Path()
                        forecastPoints.forEachIndexed { idx, pt ->
                            val x = xFor(pt.minutesOfDay)
                            val y = yFor(pt.waitMinutes)
                            if (idx == 0) fcPath.moveTo(x, y) else fcPath.lineTo(x, y)
                        }
                        drawPath(
                            path = fcPath,
                            color = CyanAccent.copy(alpha = 0.78f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                            ),
                        )
                    }

                    // 4. Curva real (segmentada por bloques operativos, sin inventar datos sobre paradas)
                    val segments = mutableListOf<MutableList<Offset>>()
                    var currentSegment = mutableListOf<Offset>()
                    parsedSamples.forEach { (minute, sample) ->
                        if (sample.status == RideSampleStatus.OPERATING && sample.waitTime != null) {
                            currentSegment.add(Offset(xFor(minute), yFor(sample.waitTime)))
                        } else if (currentSegment.isNotEmpty()) {
                            segments.add(currentSegment)
                            currentSegment = mutableListOf()
                        }
                    }
                    if (currentSegment.isNotEmpty()) {
                        segments.add(currentSegment)
                    }

                    segments.forEach { seg ->
                        if (seg.size == 1) {
                            drawCircle(
                                color = GoldAccent,
                                radius = 3.5.dp.toPx(),
                                center = seg.first(),
                            )
                        } else {
                            val linePath = Path().apply {
                                moveTo(seg.first().x, seg.first().y)
                                for (i in 1 until seg.size) {
                                    lineTo(seg[i].x, seg[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(seg.last().x, h)
                                lineTo(seg.first().x, h)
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
                            seg.forEach { pt ->
                                drawCircle(
                                    color = GoldAccent,
                                    radius = 2.5.dp.toPx(),
                                    center = pt,
                                )
                            }
                        }
                    }

                    // Destacar con un halo suave el punto actual en tiempo real si la atracción está operativa
                    val liveOperatingPoint = parsedSamples.lastOrNull()?.takeIf {
                        it.second.isLocalOrLive &&
                            it.second.status == RideSampleStatus.OPERATING &&
                            it.second.waitTime != null
                    }
                    if (liveOperatingPoint != null) {
                        val liveOffset = Offset(xFor(liveOperatingPoint.first), yFor(liveOperatingPoint.second.waitTime!!))
                        drawCircle(
                            color = GoldAccent.copy(alpha = 0.28f),
                            radius = 6.dp.toPx(),
                            center = liveOffset,
                        )
                        drawCircle(
                            color = GoldAccent,
                            radius = 3.2.dp.toPx(),
                            center = liveOffset,
                        )
                    }

                    // 5. Línea base del eje X y rayitas jerárquicas de segmentos de tiempo
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(0f, h),
                        end = Offset(w, h),
                        strokeWidth = 1.dp.toPx(),
                    )
                    val (minorStep, majorStep) = when {
                        spanInt <= 240 -> 15 to 60
                        spanInt <= 780 -> 30 to 60
                        else -> 60 to 120
                    }
                    val majorTickH = 5.dp.toPx()
                    val minorTickH = 2.5.dp.toPx()
                    val tickStroke = 1.dp.toPx()
                    var tickMinute = minMinute
                    while (tickMinute <= maxMinute) {
                        val tx = xFor(tickMinute)
                        val isMajor = (tickMinute % majorStep) == 0
                        drawLine(
                            color = Color.White.copy(alpha = if (isMajor) 0.34f else 0.18f),
                            start = Offset(tx, h),
                            end = Offset(tx, h - if (isMajor) majorTickH else minorTickH),
                            strokeWidth = tickStroke,
                        )
                        tickMinute += minorStep
                    }

                    // 6. Línea de cursor seleccionado
                    selectedMinute?.let { sel ->
                        val sx = xFor(sel)
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(sx, 0f),
                            end = Offset(sx, h),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Etiquetas eje X (inicio, centro, fin) integradas dentro del rectángulo de la gráfica
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatMinutesToHHmm(minMinute),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.62f),
                )
                Text(
                    text = formatMinutesToHHmm(midMinute),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.62f),
                )
                Text(
                    text = formatMinutesToHHmm(maxMinute),
                    fontFamily = Outfit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }
    }
}

// =========================================================================
// 5. CUÁNDO SUBIR HOY (park.fan)
// =========================================================================

@Composable
private fun WhenToRideCard(
    stats: ParkFanAttractionStats,
    parkTimeZoneId: String,
    currentLang: AppLanguage,
    hideTodayTips: Boolean = false,
) {
    val minSuffix = tr("NOTIF_MINUTES", currentLang).ifBlank { "min" }
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QueueHubSectionHeaderDivider(
                title = tr("RIDE_DETAIL_WHEN_TO_RIDE_TITLE", currentLang),
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.AccessTime,
                iconTint = GoldAccent,
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                onClick = {
                    try {
                        uriHandler.openUri("https://park.fan")
                    } catch (_: Exception) {
                        // Ignorar si no hay navegador disponible
                    }
                },
                color = Color(0xFF1E2135),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Almanac AI · park.fan",
                        fontFamily = Outfit,
                        color = GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "park.fan",
                        tint = GoldAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        DetailSectionCard {

        // Mejores momentos para subir hoy (oculto si la atracción está no operativa / cerrada todo el día)
        if (!hideTodayTips && stats.bestVisitTimes.isNotEmpty()) {
            Text(
                text = tr("RIDE_DETAIL_BEST_TIMES", currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = TextMuted,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                stats.bestVisitTimes.take(4).forEach { slot ->
                    val localTime = parseIsoToLocalDateTime(slot.timeUtc, parkTimeZoneId)?.second
                        ?: slot.timeUtc.take(5)
                    val isOptimal = slot.rating.equals("optimal", ignoreCase = true)
                    val accent = if (isOptimal) GreenOk else CyanAccent
                    val badge = tr(
                        if (isOptimal) "RIDE_DETAIL_OPTIMAL" else "RIDE_DETAIL_GOOD",
                        currentLang,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Text(
                            text = localTime,
                            fontFamily = Outfit,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "~${slot.predictedWaitTime} $minSuffix",
                            fontFamily = Outfit,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = accent,
                            maxLines = 1,
                        )
                        Text(
                            text = badge,
                            fontFamily = Outfit,
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp,
                            color = accent.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Consejos Rope Drop y Cierre (ocultos si la atracción no opera hoy)
        val ropeDrop = if (hideTodayTips) null else stats.ropeDrop
        if (ropeDrop != null) {
            if (ropeDrop.worth && (ropeDrop.savings ?: 0) > 0) {
                AdviceBannerRow(
                    icon = Icons.Rounded.WbSunny,
                    accent = GoldAccent,
                    text = safeFormat(tr("RIDE_DETAIL_ROPE_DROP_WORTH", currentLang), ropeDrop.savings ?: 0),
                )
            }
            if (ropeDrop.endOfDayWorth && (ropeDrop.endOfDaySavings ?: 0) > 0) {
                AdviceBannerRow(
                    icon = Icons.Rounded.NightsStay,
                    accent = CyanAccent,
                    text = safeFormat(tr("RIDE_DETAIL_END_OF_DAY_WORTH", currentLang), ropeDrop.endOfDaySavings ?: 0),
                )
            }
        }

        // Esperas típicas (entre semana vs fin de semana vs pico anual)
        val typical = stats.typicalWaits
        val hasTipsAbove = (!hideTodayTips && stats.bestVisitTimes.isNotEmpty()) ||
            (ropeDrop != null && (
                (ropeDrop.worth && (ropeDrop.savings ?: 0) > 0) ||
                    (ropeDrop.endOfDayWorth && (ropeDrop.endOfDaySavings ?: 0) > 0)
                ))
        if (typical != null && typical.hasAnyValue()) {
            if (hasTipsAbove) {
                QueueHubSectionHeaderDivider()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                typical.weekdayTypical?.let { wd ->
                    KpiMiniTile(
                        label = tr("RIDE_DETAIL_WEEKDAY_AVG", currentLang),
                        value = "$wd $minSuffix",
                        subLabel = null,
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                typical.weekendTypical?.let { we ->
                    KpiMiniTile(
                        label = tr("RIDE_DETAIL_WEEKEND_AVG", currentLang),
                        value = "$we $minSuffix",
                        subLabel = null,
                        valueColor = AmberWarn,
                        modifier = Modifier.weight(1f),
                    )
                }
                typical.peakValue?.let { pk ->
                    KpiMiniTile(
                        label = tr("RIDE_DETAIL_HISTORICAL_PEAK", currentLang),
                        value = "$pk $minSuffix",
                        subLabel = null,
                        valueColor = RedDownText,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AdviceBannerRow(
    icon: ImageVector,
    accent: Color,
    text: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = 0.11f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            fontFamily = Outfit,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = TextPrimary,
        )
    }
}

// =========================================================================
// 6. ESTADO VACÍO Y PIE DE ATRIBUCIÓN DINÁMICO
// =========================================================================

@Composable
private fun EmptyAttractionInfoCard(currentLang: AppLanguage) {
    DetailSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = tr("RIDE_DETAIL_EMPTY_INFO", currentLang),
                fontFamily = Outfit,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun DynamicAttributionFooter(
    bundle: AttractionDetailBundle,
    imageShown: Boolean,
    currentLang: AppLanguage,
) {
    val sources = remember(bundle, imageShown) {
        buildList<Pair<String, String?>> {
            if (bundle.specs?.hasTechnicalContent() == true) {
                val label = bundle.specsAttribution?.takeIf { it.isNotBlank() } ?: "Coasterpedia (CC BY-SA 4.0)"
                add(label to "https://coasterpedia.net")
            }
            if (imageShown) {
                val label = bundle.specs?.imageAttribution?.takeIf { it.isNotBlank() } ?: "Wikimedia Commons"
                add(label to "https://commons.wikimedia.org")
            }
            val pf = bundle.parkFanStats
            val parkFanLongTermShown = bundle.longTermReliability?.source == LongTermReliabilitySource.PARK_FAN_90D &&
                bundle.longTermReliability.hasMeaningfulData()
            if (pf != null && (pf.hourlyForecast.isNotEmpty() || pf.hasRecommendations() || pf.reliability30d?.hasMeaningfulData() == true || parkFanLongTermShown)) {
                add("Park.fan" to "https://park.fan")
            }
            if (bundle.googleRating != null) {
                add("Google" to "https://maps.google.com")
            }
        }.distinctBy { it.first }
    }
    if (sources.isEmpty()) return

    val prefix = tr("RIDE_DETAIL_ATTRIBUTION_PREFIX", currentLang)
    val linkStyles = remember {
        TextLinkStyles(
            style = SpanStyle(
                color = CyanAccent,
                textDecoration = TextDecoration.Underline,
            ),
            pressedStyle = SpanStyle(
                color = TextPrimary,
                textDecoration = TextDecoration.Underline,
            ),
        )
    }

    val annotatedText = remember(prefix, sources, linkStyles) {
        buildAnnotatedString {
            append(prefix)
            append(" ")
            sources.forEachIndexed { index, (label, url) ->
                if (index > 0) append(" · ")
                if (url != null) {
                    withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
                        append(label)
                    }
                } else {
                    append(label)
                }
            }
        }
    }

    Text(
        text = annotatedText,
        fontFamily = Outfit,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = TextMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

// =========================================================================
// COMPONENTES BASE Y FORMATEADORES
// =========================================================================

@Composable
internal fun DetailSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBgColor)
            .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

private fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        formatIntGrouped(value.toInt())
    } else {
        DecimalFormat("#,##0.#", DecimalFormatSymbols.getInstance(Locale.getDefault())).format(value)
    }
}

private fun formatIntGrouped(value: Int): String {
    return DecimalFormat("#,###", DecimalFormatSymbols.getInstance(Locale.getDefault())).format(value)
}

private fun formatRideDuration(seconds: Int): String {
    if (seconds < 60) return "$seconds s"
    val mins = seconds / 60
    val rem = seconds % 60
    return if (rem == 0) "$mins min" else "$mins:${rem.toString().padStart(2, '0')} min"
}

internal fun formatDurationShort(minutes: Int): String {
    val safe = minutes.coerceAtLeast(1)
    if (safe < 60) return "$safe min"
    val h = safe / 60
    val m = safe % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

private fun formatDailyDowntimeShort(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    if (safe < 60) return "$safe\u00A0min"
    val h = safe / 60
    val m = safe % 60
    return if (m == 0) "${h}h" else "${h}h\u00A0${m}m"
}

internal fun formatMinutesToHHmm(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

private fun extractOpenedYearOrDate(raw: String): String {
    val trimmed = raw.trim()
    val yearMatch = Regex("\\b(19|20)\\d{2}\\b").find(trimmed)
    return yearMatch?.value ?: trimmed
}

private fun formatShortLocalizedDate(isoDate: String, lang: AppLanguage): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parser.parse(isoDate) ?: return isoDate
        val locale = Locale.forLanguageTag(lang.code)
        SimpleDateFormat("d MMM", locale).format(parsed)
    } catch (_: Exception) {
        isoDate
    }
}

internal fun safeFormat(template: String, vararg args: Any): String {
    return try {
        String.format(Locale.getDefault(), template, *args)
    } catch (_: Exception) {
        template
    }
}

// =========================================================================
// PREVIEWS DE VERIFICACIÓN VISUAL (4 ESCENARIOS CLAVE)
// =========================================================================

@Preview(name = "1. Ficha Completa + Gráfica + Recomendaciones", widthDp = 390, heightDp = 1280)
@Composable
private fun PreviewAttractionDetailFull() {
    val ride = Ride(
        id = 101,
        name = "Batman Gotham City Escape",
        isOpen = true,
        waitTime = 45,
        status = RideStatus.OPERATING,
    )
    val bundle = AttractionDetailBundle(
        googleRating = AttractionGoogleRating(
            canonicalKey = "batman gotham city escape",
            name = "Batman Gotham City Escape",
            googlePlaceName = "Batman Gotham City Escape",
            rating = 4.8f,
            userRatingCount = 1842,
            googleMapsUri = "https://maps.google.com",
        ),
        specs = AttractionSpecs(
            canonicalKey = "batman gotham city escape",
            name = "Batman Gotham City Escape",
            category = "Roller Coaster",
            area = "DC Super Heroes World",
            opened = "2023-05-13",
            manufacturer = "Intamin",
            model = "LSM Launch Coaster",
            propulsion = "LSM (3 lanzamientos)",
            trackMaterial = "Acero",
            restraints = "Barra de regazo",
            minHeightCm = 130,
            maxHeightCm = 195,
            stats = AttractionTechnicalStats(
                speedKmh = 104.0,
                heightM = 45.0,
                dropM = 44.0,
                lengthM = 1010.0,
                inversions = 4,
                maxAngleDeg = 98.0,
                gForce = 4.5,
                durationSec = 111,
                capacityPerHour = 1200,
            ),
            trains = AttractionTrainInfo(
                count = 3,
                carsPerTrain = 3,
                rowsPerCar = 2,
                ridersPerRow = 2,
                ridersPerTrain = 12,
                trainManufacturer = "Intamin",
            ),
            elements = listOf("LSM Launch", "Top Hat", "Zero-G Stall", "Corkscrew", "Airtime Hill"),
        ),
        specsAttribution = "Coasterpedia (CC BY-SA 4.0)",
        parkFanStats = ParkFanAttractionStats(
            canonicalKey = "batman gotham city escape",
            slug = "batman-gotham-city-escape",
            name = "Batman Gotham City Escape",
            land = "DC Super Heroes World",
            hourlyForecast = listOf(
                HourlyForecastPoint("2026-12-24T11:00:00Z", 25),
                HourlyForecastPoint("2026-12-24T12:00:00Z", 40),
                HourlyForecastPoint("2026-12-24T13:00:00Z", 55),
                HourlyForecastPoint("2026-12-24T14:00:00Z", 50),
                HourlyForecastPoint("2026-12-24T15:00:00Z", 45),
                HourlyForecastPoint("2026-12-24T16:00:00Z", 35),
                HourlyForecastPoint("2026-12-24T17:00:00Z", 20),
            ),
            bestVisitTimes = listOf(
                BestVisitSlot("2026-12-24T11:00:00Z", 25, "optimal"),
                BestVisitSlot("2026-12-24T17:00:00Z", 20, "optimal"),
                BestVisitSlot("2026-12-24T16:00:00Z", 35, "good"),
            ),
            ropeDrop = RopeDropAdvice(
                worth = true,
                savings = 30,
                endOfDayWorth = true,
                endOfDaySavings = 25,
            ),
            typicalWaits = TypicalWaitsSummary(
                weekdayTypical = 30,
                weekendTypical = 60,
                peakValue = 120,
            ),
            reliability30d = Reliability30dSummary(
                daysTracked = 28,
                operatingDays = 27,
                totalDownCount = 4,
            ),
        ),
        availability = RideAvailabilitySummary(
            samples = listOf(
                RideDailySample("12:00", 20, RideSampleStatus.OPERATING),
                RideDailySample("12:30", 35, RideSampleStatus.OPERATING),
                RideDailySample("13:00", 50, RideSampleStatus.OPERATING),
                RideDailySample("13:30", null, RideSampleStatus.DOWN),
                RideDailySample("14:00", 60, RideSampleStatus.OPERATING),
                RideDailySample("14:30", 55, RideSampleStatus.OPERATING),
                RideDailySample("15:00", 45, RideSampleStatus.OPERATING),
            ),
            minWaitToday = 20,
            minWaitTimeToday = "12:00",
            avgWaitToday = 44,
            maxWaitToday = 60,
            maxWaitTimeToday = "14:00",
            availabilityPercentage = 86,
            confirmedDownMinutes = 30,
            interruptionCount = 1,
            intervals = listOf(
                RideAvailabilityInterval(
                    startTime = "13:30",
                    endTime = "14:00",
                    estimatedMinutes = 30,
                    type = RideAvailabilityIssueType.CONFIRMED_DOWN,
                )
            ),
            trend = RideWaitTrend.DOWN,
        ),
        parkTodayDate = "2026-12-24",
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(color = Color.Transparent) {
            AttractionDetailSheetContent(
                park = ThemePark.WARNER,
                ride = ride,
                bundle = bundle,
                currentLang = AppLanguage.ES,
                onCreateAlert = {},
                onViewOnMap = {},
                defaultSpecsExpanded = false,
            )
        }
    }
}

@Preview(name = "2. Ficha Técnica Expandida (Trenes y Elementos)", widthDp = 390, heightDp = 1040)
@Composable
private fun PreviewAttractionDetailSpecsOnly() {
    val ride = Ride(
        id = 102,
        name = "Superman: La Atracción de Acero",
        isOpen = true,
        waitTime = 15,
        status = RideStatus.OPERATING,
    )
    val bundle = AttractionDetailBundle(
        specs = AttractionSpecs(
            canonicalKey = "superman la atraccion de acero",
            name = "Superman: La Atracción de Acero",
            category = "Roller Coaster",
            area = "DC Super Heroes World",
            opened = "2002",
            manufacturer = "Bolliger & Mabillard",
            model = "Floorless Coaster",
            propulsion = "Cadena",
            trackMaterial = "Acero",
            restraints = "Arnés sobre hombros",
            minHeightCm = 132,
            stats = AttractionTechnicalStats(
                speedKmh = 100.0,
                heightM = 50.0,
                dropM = 48.0,
                lengthM = 1100.0,
                inversions = 7,
                durationSec = 130,
                capacityPerHour = 1300,
            ),
            trains = AttractionTrainInfo(
                count = 3,
                carsPerTrain = 7,
                rowsPerCar = 1,
                ridersPerRow = 4,
                ridersPerTrain = 28,
                trainManufacturer = "Bolliger & Mabillard",
            ),
            elements = listOf("Vertical Loop", "Immelmann", "Zero-G Roll", "Cobra Roll", "Interlocking Corkscrews"),
        ),
        parkTodayDate = "2026-12-24",
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(color = Color.Transparent) {
            AttractionDetailSheetContent(
                park = ThemePark.WARNER,
                ride = ride,
                bundle = bundle,
                currentLang = AppLanguage.ES,
                onCreateAlert = {},
                onViewOnMap = {},
                defaultSpecsExpanded = true,
            )
        }
    }
}

@Preview(name = "3. Parada Multidía + Bandas de Disponibilidad", widthDp = 390, heightDp = 860)
@Composable
private fun PreviewAttractionDetailDownMultiDay() {
    val ride = Ride(
        id = 103,
        name = "Stunt Fall",
        isOpen = false,
        waitTime = 0,
        status = RideStatus.DOWN,
    )
    val bundle = AttractionDetailBundle(
        specs = AttractionSpecs(
            canonicalKey = "stunt fall",
            name = "Stunt Fall",
            category = "Roller Coaster",
            area = "Movie World Studios",
            opened = "2002",
            manufacturer = "Vekoma",
            model = "Giant Inverted Boomerang",
            stats = AttractionTechnicalStats(
                speedKmh = 105.6,
                heightM = 58.4,
                inversions = 3,
            ),
        ),
        availability = RideAvailabilitySummary(
            samples = listOf(
                RideDailySample("12:00", null, RideSampleStatus.DOWN),
                RideDailySample("12:30", null, RideSampleStatus.DOWN),
                RideDailySample("13:00", null, RideSampleStatus.DOWN),
            ),
            availabilityPercentage = 0,
            confirmedDownMinutes = 90,
            interruptionCount = 1,
            intervals = listOf(
                RideAvailabilityInterval(
                    startTime = "12:00",
                    endTime = "13:30",
                    estimatedMinutes = 90,
                    type = RideAvailabilityIssueType.CONFIRMED_DOWN,
                    isOngoing = true,
                )
            ),
            currentStopNotice = CurrentStopNotice(
                status = RideSampleStatus.DOWN,
                sinceDate = "2026-12-20",
                sinceTime = "18:12",
                isMultiDay = true,
                isApproximate = true,
                isUnobservedOrigin = false,
            ),
        ),
        parkTodayDate = "2026-12-24",
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(color = Color.Transparent) {
            AttractionDetailSheetContent(
                park = ThemePark.WARNER,
                ride = ride,
                bundle = bundle,
                currentLang = AppLanguage.ES,
                onCreateAlert = {},
                onViewOnMap = {},
            )
        }
    }
}

@Preview(name = "4. Mínimo (Solo Estado en Vivo)", widthDp = 390, heightDp = 340)
@Composable
private fun PreviewAttractionDetailMinimal() {
    val ride = Ride(
        id = 104,
        name = "Tazas de Té de Scooby-Doo",
        isOpen = true,
        waitTime = 10,
        status = RideStatus.OPERATING,
    )
    val bundle = AttractionDetailBundle(
        parkTodayDate = "2026-12-24",
        isLoading = false,
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(color = Color.Transparent) {
            AttractionDetailSheetContent(
                park = ThemePark.WARNER,
                ride = ride,
                bundle = bundle,
                currentLang = AppLanguage.ES,
                onCreateAlert = {},
                onViewOnMap = {},
            )
        }
    }
}
